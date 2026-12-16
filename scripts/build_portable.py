#!/usr/bin/env python3
"""Windows/Linux Android packaging without WSL or a native host compiler.

Uses the existing pinned Android native payloads. This is a packaging/lint
gate, not a replacement for the full inference or Android device test suite.
"""
import argparse
import hashlib
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import urllib.request
import xml.etree.ElementTree as ET
from zipfile import ZipFile, ZIP_DEFLATED, ZIP_STORED

ROOT = Path(__file__).resolve().parent.parent
MOBILE_CERT = "dbc403ae0dad5287cbda1c0ae84a69742106d5035a25af4fabaa5df88f2c0f8e"
PINNED = {
    "ecj-3.38.0.jar": ("97c566b120009c203a2fc8b291f4a9adbc171cf1ccb70f06f6b4e1828c00ce8e",
        "https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar"),
    "stories260K.gguf": ("270cba1bd5109f42d03350f60406024560464db173c0e387d91f0426d3bd256d",
        "https://huggingface.co/ggml-org/models/resolve/main/tinyllamas/stories260K.gguf"),
    "starter.gguf": ("2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d",
        "https://huggingface.co/bartowski/SmolLM2-135M-Instruct-GGUF/resolve/main/SmolLM2-135M-Instruct-Q4_K_M.gguf"),
}

def sha256(path):
    h = hashlib.sha256()
    with Path(path).open("rb") as f:
        for data in iter(lambda: f.read(1024 * 1024), b""):
            h.update(data)
    return h.hexdigest()

def fetch(work, name):
    expected, url = PINNED[name]
    dest = work / name
    if not dest.exists():
        with tempfile.NamedTemporaryFile(dir=work, delete=False) as tmp:
            path = Path(tmp.name)
            try:
                with urllib.request.urlopen(url, timeout=120) as response:
                    if not response.geturl().startswith("https://"):
                        raise ValueError("Refusing non-HTTPS dependency")
                    shutil.copyfileobj(response, tmp)
            except BaseException:
                tmp.close()
                path.unlink(missing_ok=True)
                raise
        try:
            if sha256(path) != expected:
                raise ValueError("Downloaded digest mismatch: " + name)
            path.replace(dest)
        finally:
            path.unlink(missing_ok=True)
    if sha256(dest) != expected:
        raise ValueError("Cached digest mismatch: " + name)
    print("PASS dependency", name, flush=True)
    return dest

def tool(directory, name):
    path = directory / (name + (".exe" if os.name == "nt" else ""))
    if not path.is_file():
        raise FileNotFoundError(path)
    return path

def call(*args, env=None):
    subprocess.run([str(a) for a in args], cwd=ROOT, check=True, env=env)

def need(path):
    if not path.is_file():
        raise FileNotFoundError(path)
    return path

def build(args):
    sdk = Path(args.sdk).expanduser().resolve()
    work = Path(args.work).expanduser().resolve()
    if work == ROOT or ROOT in work.parents:
        raise ValueError("Dependency cache must be outside the project")
    tools = sdk / "build-tools" / "34.0.0"
    android = need(sdk / "platforms" / "android-35" / "android.jar")
    aapt2, align = tool(tools, "aapt2"), tool(tools, "zipalign")
    signer, d8 = need(tools / "lib/apksigner.jar"), need(tools / "lib/d8.jar")
    lint = need(sdk / "cmdline-tools/latest/lib/lint-classpath.jar")
    work.mkdir(parents=True, exist_ok=True)
    ecj, fixture, starter = [fetch(work, n) for n in PINNED]
    manifest = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
    version = manifest.get("{http://schemas.android.com/apk/res/android}versionName")
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version or ""):
        raise ValueError("Invalid version")
    out = ROOT / "build" / "portable"
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)
    with tempfile.TemporaryDirectory(prefix="synbios-sign-") as temp:
        temp = Path(temp)
        if args.test_key:
            ks, password, alias = temp / "test.p12", temp / "pass", "portabletest"
            password.write_text(secrets.token_hex(24), encoding="ascii")
            call("keytool", "-genkeypair", "-alias", alias, "-keyalg", "RSA",
                 "-keysize", "2048", "-validity", "7", "-storetype", "PKCS12",
                 "-keystore", ks, "-storepass:file", password, "-dname",
                 "CN=SYNBIOS Disposable Emulator Test", "-noprompt")
        else:
            ks = need(Path(os.environ["SIGNING_KEYSTORE"]).resolve())
            password = need(Path(os.environ["SIGNING_PASSWORD_FILE"]).resolve())
            alias = os.environ["SIGNING_ALIAS"]
            if ROOT in ks.parents or ROOT in password.parents:
                raise ValueError("Release secrets must live outside the project")
        cert = temp / "cert.der"
        call("keytool", "-exportcert", "-keystore", ks, "-storepass:file", password,
             "-alias", alias, "-file", cert)
        expected = sha256(cert)
        if not args.test_key and expected != MOBILE_CERT:
            raise ValueError("Release signer does not match the original Mobile certificate")
        env = dict(os.environ, BUILD_TOOLS=str(tools), EXPECTED_CERT=expected)

        def package(folder, mf, sources, app):
            folder.mkdir(parents=True, exist_ok=True)
            classes, dex, generated = [folder / d for d in ("classes", "dex", "generated")]
            for path in (classes, dex, generated):
                path.mkdir()
            base, unsigned, aligned = [folder / f for f in ("base.apk", "unsigned.apk", "aligned.apk")]
            if app:
                res = folder / "resources.zip"
                call(aapt2, "compile", "--dir", ROOT / "app/src/main/res", "-o", res)
                call(aapt2, "link", "-I", android, "--manifest", mf, "--java", generated, "-o", base, res)
                sources += sorted(generated.rglob("*.java"))
            else:
                assets = folder / "assets"
                assets.mkdir()
                shutil.copyfile(ROOT / "device-tests/worlds.sv1", assets / "worlds.sv1")
                shutil.copyfile(fixture, assets / "small.gguf")
                for example in sorted((ROOT / "assets/examples").glob("*.obj")):
                    shutil.copyfile(example, assets / example.name)
                call(aapt2, "link", "-I", android, "--manifest", mf, "-A", assets, "-o", base)
            call("java", "-jar", ecj, "-1.8", "-encoding", "UTF-8", "-proc:none",
                 "-cp", android, "-d", classes, *sources)
            call("java", "-cp", d8, "com.android.tools.r8.D8", "--min-api", "26",
                 "--lib", android, "--output", dex, *sorted(classes.rglob("*.class")))
            shutil.copyfile(base, unsigned)
            with ZipFile(unsigned, "a", ZIP_DEFLATED) as z:
                z.write(need(dex / "classes.dex"), "classes.dex")
                if app:
                    for abi in ("arm64-v8a", "x86_64"):
                        for lib in ("cortex", "llama"):
                            member = f"lib/{abi}/libsynbios_{lib}.so"
                            z.write(need(ROOT / "native" / member), member)
                    z.write(starter, "assets/starter.gguf", compress_type=ZIP_STORED)
            apk = folder / (f"SYNBIOS-Android-v{version}.apk" if app else "test.apk")
            call(align, "-f", "4", unsigned, aligned)
            call("java", "-jar", signer, "sign", "--ks", ks, "--ks-key-alias", alias,
                 "--ks-pass", "file:" + str(password), "--out", apk, aligned)
            call("java", "-jar", signer, "verify", "--verbose", "--print-certs", apk)
            return apk, classes

        apk, classes = package(out / "app", ROOT / "app/src/main/AndroidManifest.xml",
                               sorted((ROOT / "app/src/main/java").rglob("*.java")), True)
        call(sys.executable, ROOT / "scripts/verify_apk.py", apk, env=env)
        lint_log = out / "lint.txt"
        call("java", "-Xmx1024m", "-Dcom.android.tools.lint.bindir=" + str(lint.parent.parent),
             "-cp", lint, "com.android.tools.lint.Main", "--exitcode", "-Werror",
             "--compile-sdk-version", "35", "--sdk-home", sdk, "--classpath", classes,
             "--sources", ROOT / "app/src/main/java", "--resources", ROOT / "app/src/main/res",
             "--text", lint_log, ROOT / "app/src/main")
        print(lint_log.read_text(encoding="utf-8"), end="", flush=True)
        test, _ = package(out / "instrumentation", ROOT / "device-tests/AndroidManifest.xml",
                          [ROOT / "device-tests/DeviceFlow.java"], False)
        for path in (apk, test, lint_log):
            print(sha256(path), path)
        print("PASS portable packaging and lint. Host and device suites are separate.")
        if args.test_key:
            print("TEST ONLY — disposable signer; do not overwrite an existing Mobile installation.")

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--test-key", action="store_true")
    mode.add_argument("--release", action="store_true")
    parser.add_argument("--sdk", default=os.environ.get("ANDROID_HOME"))
    parser.add_argument("--work", default=os.environ.get("WORK"))
    args = parser.parse_args()
    if not args.sdk or not args.work:
        parser.error("Set --sdk and --work or ANDROID_HOME and WORK")
    build(args)

if __name__ == "__main__":
    main()
