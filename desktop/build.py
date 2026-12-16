#!/usr/bin/env python3
"""Pinned, no-Gradle desktop compile, host test and optional Linux-inclusive bundle."""
from pathlib import Path
import argparse, hashlib, os, shutil, subprocess, zipfile

ROOT=Path(__file__).resolve().parent.parent
DESKTOP=ROOT/"desktop"
BUILD=ROOT/"build"/"desktop-dist"
PIN_ECJ="97c566b120009c203a2fc8b291f4a9adbc171cf1ccb70f06f6b4e1828c00ce8e"
PIN_JSON="dfb7bae2f404cfe0b72b4d23944698cb716b7665171812a0a4d0f5926c0fac79"
PIN_MODEL="2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d"
def sha(p):
    h=hashlib.sha256()
    with p.open("rb") as f:
        for part in iter(lambda:f.read(1024*1024),b""):h.update(part)
    return h.hexdigest()
def check(p,digest):
    if sha(p)!=digest:raise RuntimeError("SHA-256 mismatch: "+p.name)
def run(*args,env=None):
    subprocess.run([str(v) for v in args],cwd=ROOT,check=True,env=env)
def build():
    parser=argparse.ArgumentParser()
    parser.add_argument("--test",action="store_true")
    parser.add_argument("--bundle",action="store_true")
    parser.add_argument("--preview",type=Path)
    args=parser.parse_args()
    work=Path(os.environ["WORK"]).resolve()
    compiler=work/"ecj-3.38.0.jar";android_json=ROOT/"tests/lib/android-json.jar"
    check(compiler,PIN_ECJ);check(android_json,PIN_JSON)
    BUILD.mkdir(parents=True,exist_ok=True)
    classes=BUILD/"classes";testclasses=BUILD/"test-classes"
    for d in [classes,testclasses]:
        if d.exists():shutil.rmtree(d)
        d.mkdir()
    shared=[p for p in sorted((ROOT/"app/src/main/java").rglob("*.java")) if p.name not in {"MainActivity.java","CompanionView.java","WorldShell.java","FloatingCompanion.java"}]
    src=sorted((DESKTOP/"src").rglob("*.java"))
    run("java","-jar",compiler,"-17","-proc:none","-failOnWarning","-encoding","UTF-8","-cp",android_json,"-d",classes,*shared,*src)
    jar=BUILD/"SYNBIOS-Desktop.jar"
    with zipfile.ZipFile(jar,"w",zipfile.ZIP_DEFLATED) as z:
        z.writestr("META-INF/MANIFEST.MF","Manifest-Version: 1.0\r\nMain-Class: com.synbios.desktop.DesktopPanel\r\n\r\n")
        for p in sorted(classes.rglob("*.class")):z.write(p,p.relative_to(classes))
        with zipfile.ZipFile(android_json) as j:
            for name in j.namelist():
                if name.startswith("org/json/") and name.endswith(".class"):z.writestr(name,j.read(name))
        z.write(ROOT/"tests/lib/APACHE-2.0.txt","META-INF/ANDROID-JSON-LICENSE.txt")
        z.write(ROOT/"tests/lib/NOTICE.txt","META-INF/ANDROID-JSON-NOTICE.txt")
    with zipfile.ZipFile(jar) as z:
        assert z.testzip() is None and not any("Test.class" in n for n in z.namelist())
    print("PASS executable desktop JAR",sha(jar),flush=True)
    if args.test:
        worker=Path(os.environ["CORTEX_HOST"]).resolve()
        if not worker.is_file():raise RuntimeError("Native worker required for all desktop tests")
        check(work/"starter.gguf",PIN_MODEL)
        cp=os.pathsep.join([str(classes),str(android_json)])
        run("java","-jar",compiler,"-17","-proc:none","-failOnWarning","-encoding","UTF-8","-cp",cp,"-d",testclasses,*sorted((DESKTOP/"tests").glob("*.java")))
        # tests execute the *packaged* classes on the classpath, not loose production classes
        testcp=os.pathsep.join([str(testclasses),str(jar)])
        run("java","-cp",testcp,"DesktopIntegrationTest")
        preview=[str(args.preview.resolve())] if args.preview else []
        run("java","-Djava.awt.headless=true","-cp",testcp,"com.synbios.desktop.DesktopPanelTest",*preview)
    if args.bundle:
        worker=Path(os.environ["CORTEX_HOST"]).resolve()
        check(work/"starter.gguf",PIN_MODEL)
        if worker.read_bytes()[:4]!=b"\x7fELF":raise RuntimeError("Bundle expects a trusted Linux native worker")
        out=BUILD/"SYNBIOS-Desktop-v2.4.5.zip"
        with zipfile.ZipFile(out,"w",zipfile.ZIP_DEFLATED,compresslevel=6) as z:
            z.write(jar,jar.name)
            for name in ["README.md","Modelfile","run-windows.cmd","run-linux.sh","setup-ollama.cmd"]:z.write(DESKTOP/name,name)
            for name in ["LLAMA-LICENSE","LICENSE-curl","LICENSE-httplib","LICENSE-jsonhpp","LICENSE-linenoise","THIRD-PARTY.md"]:z.write(ROOT/name,name)
            z.write(ROOT/"tests/lib/APACHE-2.0.txt","APACHE-2.0.txt")
            for example in sorted((ROOT/"assets/examples").glob("*.obj")):z.write(example,"examples/"+example.name)
            z.write(worker,"cortex-host");z.write(work/"starter.gguf","starter.gguf",compress_type=zipfile.ZIP_STORED)
            z.writestr("native-SHA256SUMS.txt",f"{sha(worker)}  cortex-host\n{PIN_MODEL}  starter.gguf\n")
        with zipfile.ZipFile(out) as z:
            if z.testzip() is not None:raise RuntimeError("Bundle validation failed")
        print("PASS desktop distribution ZIP",sha(out),flush=True)
if __name__=="__main__":build()
