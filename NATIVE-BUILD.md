# Local inference

SYNBIOS uses [llama.cpp b6500](https://github.com/ggml-org/llama.cpp/tree/b6500) with a statically linked C++17 CORTEX worker and a separate compatibility CLI. Both Android payloads are checked into this release for ARM64 and x86-64. See LLAMA-LICENSE and LICENSE-* for the included notices.

## Rebuild

Use Linux x86-64, CMake 3.31, Ninja and a C++17 host toolchain. Set WORK to an external absolute directory. Android builds additionally use the Linux Android NDK r27c. Start with an empty work directory when changing toolchains. The source archive is verified before extraction. Run from the project root.

```bash
export WORK="$HOME/synbios-deps"
export NDK="$ANDROID_HOME/ndk/27.2.12479018"
bash scripts/prepare.sh
bash native/rebuild.sh host
bash native/rebuild.sh arm64-v8a
bash native/rebuild.sh x86_64
bash verify.sh --test-key
```

The platform builds target API 26 with the static C++ runtime and support 16 KiB page alignment. The worker avoids unused Android system library dependencies during startup. It uses one inference thread on x86-64 Android to avoid oversubscribing emulated CPUs, and four on ARM64 and Linux. The host binary is written to `$WORK/cortex-host`. The packaged APK uses only the Android executables in `native/lib/`.

## Protocol and testing

CORTEX runs as a child process with the app’s UID. The app owns the process and the identity-specific session. The transport uses big-endian 32-bit words. Ready is 0x53594231 followed by the worker PID. Each request carries the token cap, byte count and a UTF-8 transcript. Responses are length-prefixed pieces followed by zero, input token count, output token count and completed request number. The worker uses -1 for excess context and -2 for an inference error. Each turn creates a fresh sampler and context. A model can remain loaded until idle expiry or interruption.

The synthetic fixture [stories260K.gguf](https://huggingface.co/ggml-org/models/resolve/main/tinyllamas/stories260K.gguf) is used for transport, decoding and cancellation tests. Its SHA-256 is `270cba1bd5109f42d03350f60406024560464db173c0e387d91f0426d3bd256d`. It is unsuitable for assessing conversation quality. The test APK embeds it separately. The release APK includes the pinned SmolLM2 instruction model. Its SHA-256 selects the ChatML template in CORTEX. ChatML control delimiters inside messages are escaped. Other models use the general transcript format. See THIRD-PARTY.md.

Linux host inference and x86-64 Android 9 native generation were exercised. ARM64 payloads were compiled and statically checked. Physical A36 execution is pending.
