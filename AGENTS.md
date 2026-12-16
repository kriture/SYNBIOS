# SYNBIOS engineering directive
Continue v2.4.5 EMBODIMENT from this cumulative tree; Mobile is sole active release.
Preserve VITA, NEXUS, GENESIS, NOESIS and EDEN, all existing identity-scoped records and permissions.
Read PROGRESS.md, README.md, BUILD.md, NATIVE-BUILD.md, HISTORY.md and verification/current/VERIFICATION.md.
Run actual tests continuously, fix errors and warnings, log exit codes. Linux full gate: bash verify.sh --test-key. Desktop gate: python desktop/build.py --test --bundle (requires Linux host worker). Windows Android packaging: python scripts/build_portable.py --test-key (use installed Android SDK; see BUILD.md); not a substitute for full native and device tests.
Do not report old results as new or skipped tests as passed. Do not uninstall existing apps, bypass signing checks, change package ID or expose private signing credentials. Test with synthetic data on a fresh disposable emulator. Recover the approved requirements register before claiming complete specification coverage.
