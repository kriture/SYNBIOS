# SYNBIOS v2.4.1 UNIFICATION — verification report
The provided v2.4.0 source and older recovery archives are preserved. This is a real cumulative build, not a simulated UI.

- Linux SDK, ECJ 3.38.0 / Java 21 runtime; Android compile API 35, build tools 34.0.0.
- Downloaded and matched all four source-pinned SHA-256 dependencies; rebuilt Linux CORTEX worker from pinned llama.cpp b6500.
- Baseline 2.4.0: full verify.sh --test-key exited 0, 32 suites, 415 assertions.
- Final 2.4.1: full verify.sh --test-key exited 0, 32 suites, 424 assertions. Fresh Linux native inference with fixture and SmolLM2 model; the starter model answered “The capital of France is Paris.” Synthetic/fault-injection tests remain synthetic. Test suite includes nine new canonical backup assertions.
- First final candidate ECJ showed a raw Iterator warning; fixed using Iterator<?> with checked string keys. Rebuilt and reran full verification. Final full-build-clean.log and portable-clean.log have no compiler warning/error entries.
- Android lint: No issues found. Verified APK v2/v3 signatures, alignment, package/version, only INTERNET permission, launcher, pinned bundled model and vector assets, identical native payloads and 16 KiB ELF LOAD segment alignment. App and instrumentation APKs share the same test certificate.
- Portable packaging: built on Linux and linted, exit 0. Windows support implemented but not yet run on Windows. Full verification uses Linux native toolchain; portable route is packaging only.
- Device test run exited 2, no emulator available. Device instrumentation compiled, not executed. No physical device testing. Existing Android native payloads were reused (not rebuilt in this run), and host inference isn't proof of Android inference.
- Test signer is disposable, not the original Mobile release key. Production update and release are NOT verified; do not install over any existing phone app, and do not uninstall for migration.
- Full project scope is still unfinished: actual data migration, device acceptance, original key recovery, and all remaining specification features. Full approved requirements register not recovered.
