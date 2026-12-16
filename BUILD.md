# Build and test SYNBIOS Android

Use Bash on Linux x86-64 or a Linux environment in WSL2. This project builds directly with Android SDK tools, ECJ and D8. No Gradle, npm or subscription is needed. Use a short project path and preserve the executable bit on `tests/pipe-fixture.py`.

## Clean build with a disposable signing key

Use OpenJDK 21 with keytool, Python 3, zip, unzip, curl, GNU coreutils, tar, GCC and G++, CMake 3.31 and Ninja. Install Android SDK command-line tools 19.0 with the folder name `latest`. Set ANDROID_HOME to the SDK root. Run these commands from the extracted project directory.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export WORK="$HOME/synbios-deps"
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" \
  "platforms;android-35" "build-tools;34.0.0" "platform-tools"
chmod +x tests/pipe-fixture.py
bash verify.sh --test-key
```

The first run obtains the pinned ECJ 3.38.0 compiler, llama.cpp b6500 source, test fixture and the 105,454,432-byte SmolLM2 model in WORK. SHA-256 checks are in `scripts/prepare.sh`. A copy of Android JSON for the host tests is in `tests/lib/` with its licence. Cached downloads allow repeated runs without the network. Keep WORK outside the project and use a fresh directory if the compiler changes.

The script builds the host worker, compiles resources and Java, converts to DEX, packages both native ABIs, signs and verifies the APK, runs Android lint with warnings treated as errors, runs the host suites and compiles the separate emulator test APK. A disposable key is generated for this invocation only. Use a fresh emulator for each new disposable key. A different certificate cannot update an existing app with the same package ID.

| Output | Purpose |
| --- | --- |
| `build/SYNBIOS-Android-v2.4.5.apk` | App signed with the key chosen for this build |
| `build/lint.txt` | Android lint result |
| `build/instrumentation/test.apk` | Separate same-signer emulator tests with separate small test fixture |

## Release verification

For this Mobile signer supply SIGNING_KEYSTORE, SIGNING_ALIAS and SIGNING_PASSWORD_FILE externally. Run the following with matching credentials.

```bash
bash verify.sh --release
bash scripts/export-release.sh
```

The expected Mobile certificate SHA-256 is `dbc403ae0dad5287cbda1c0ae84a69742106d5035a25af4fabaa5df88f2c0f8e`. Keep your signing files outside the project. A disposable build changes certificates. It cannot update your installed release. Source-only compatibility targets `scripts/build-worlds.sh` and `scripts/build-rc.sh` take the same verification flags. Each release target requires its original signer. The old keys were unavailable.

To reuse the bundled model offline from a trusted signed Mobile release, extract `assets/starter.gguf` to `$WORK/starter.gguf`. The preparation script verifies the digest even when cached. The model is distributed inside the installable APK and retrieved by digest for a fresh source build. To regenerate the included GloVe dictionary use the gzipped source listed in THIRD-PARTY.md and run `python3 scripts/pack_embeddings.py /path/to/glove-wiki-gigaword-50.gz` from the project root.

## Run checks separately

```bash
export ECJ_JAR="$WORK/ecj-3.38.0.jar"
export CORTEX_HOST="$WORK/cortex-host"
export CORTEX_GGUF="$WORK/stories260K.gguf"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"
bash lint.sh
bash test.sh
python3 scripts/verify_apk.py build/SYNBIOS-Android-v2.4.5.apk
```

The last command expects the Mobile release certificate. For a disposable signer use the full `--test-key` workflow, which supplies the actual generated certificate to the same verifier. The export script writes the verified release APK, installer, project ZIP and checksums to `build/export/`.

## Android integration

The avatar phase supplies local synthetic OBJ picker results, checks owner isolation, encrypted persistence, invalid input and reset behavior, and draws both avatar views. The external DocumentsUI is not automated.

Use a fresh, disposable x86-64 Android emulator with an unlocked screen and default English locale. The test driver checks for an emulator and an empty target. It refuses to overwrite a pre-existing install. The release APK and the separate instrumented test APK must come from the same invocation of verify.sh. Do not install the test runner on a phone. Android tests use synthetic records. The encrypted v2.2.1 interoperability fixture under device-tests is a synthetic export created on an emulator, with a test-only password in the test code.

```bash
export PATH="$ANDROID_HOME/platform-tools:$PATH"
bash device-tests/run.sh
```

For the full suite start a local Ollama server with a short response limit on loopback port 11434. Create the model used by the test and run the following on a fresh emulator.

```bash
printf 'FROM %s/starter.gguf\nPARAMETER num_predict 16\nPARAMETER temperature 0\n' "$WORK" > "$WORK/Modelfile"
ollama create test-local -f "$WORK/Modelfile"
bash device-tests/run.sh --with-ollama
```

The runner reverses only the indicated emulator port and removes its mapping on exit. Logs appear under `build/device-logs`. The starter phase uses the actual model for a limited request. The separate tiny fixture exercises model replacement, worker behaviour and chat UI without benchmarking answer quality. The file-result callback is supplied by the harness. Check the actual Android picker, microphone, speech engine, offline mode, launch and memory continuity on the target handset as well.

## Native Windows packaging (no WSL needed)

The new Python 3.10+ packaging entry point uses the installed Windows Android
SDK and Java directly. It does not invoke Bash, a Linux NDK, or a native host
compiler. The existing Android native payloads remain unchanged. Install
Android platform 35, build-tools 34.0.0, command-line tools (latest), JDK 21,
and Python 3.10+; put java and keytool on PATH.

From the extracted project root in PowerShell:

```powershell
$env:ANDROID_HOME = "$env:USERPROFILE\Android\Sdk"
$env:WORK = "$env:USERPROFILE\synbios-deps"
python scripts/build_portable.py --test-key
```

Adjust the SDK path if Android Studio uses a different location. The script
hash-checks the compiler and both model downloads, compiles Android resources
and Java, dexes, packages both native ABIs and the bundled model, signs and
verifies the APK, runs lint, and produces the same-signer test APK. Outputs
are under build/portable/. On Windows this entry point is not yet
executed on actual Windows hardware; Linux execution of the same pipeline
was verified. A disposable test key cannot upgrade an existing Mobile
installation. Never uninstall an installed app to resolve a signer mismatch.

For a production build use --release with the three original external signing
variables described above. The signing certificate is checked before issuing
the APK. Neither portable packaging mode runs all host inference suites or
instrumentation: run the full Linux verify.sh workflow and device tests as
separate gates. Do not use the portable test APK as a production release.

## Desktop companion
For the same cumulative source, the Linux full verification gate also compiles and tests the desktop JAR and the Linux-inclusive desktop distribution. See desktop/README.md. Windows Java packaging is possible with the pinned ECJ and Java, but the actual Windows runtime and Ollama service were not tested on Windows.

### Floating overlay acceptance (physical device)
On a disposable test installation, verify Android permission denial leaves it hidden. Grant display-over-other-apps manually, return and choose Start. Drag the panel, open the app, close the panel, switch identity, revoke avatar/device.settings and Android permission, lock/unlock, rotate, and force-stop. Confirm it never automatically restarts and contains no private names or memory. The host policy suite and instrumentation compilation are not substitutes for this acceptance.
