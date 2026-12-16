# SYNBIOS v2.4.1 UNIFICATION — continuous-build tracker
Date: 16 December 2026 (Sydney). Target: Samsung Galaxy A36, 12 GB RAM. Source package com.synbios.companion.mobile; API 26–35; version code 32. Single cumulative active edition. The prior archives were left unchanged.

## Verified milestones
- [x] Recover v2.4.0 source and compare against OpenCode recovery: no post-handoff application source divergence.
- [x] Recover pinned ECJ compiler, llama.cpp b6500, stories260K fixture and SmolLM2 starter model; all four original SHA-256 pins match.
- [x] Provision Linux SDK command-line tools, Android 35 platform, build-tools 34.0.0 and platform-tools. SDK-manager network failed; downloaded the SDK components from the official repository and matched its listed SHA-1 values.
- [x] Install CMake 3.31.6 and Ninja 1.11.1.4 (initial Ninja 1.12.1 pip selection absent); compile the actual Linux CORTEX worker.
- [x] Full original v2.4.0 build: 32 host suites, 415 assertions; actual tiny model and bundled starter inference; compile app, sign disposable test APK, check APK and lint, compile matching instrumentation APK.
- [x] Implement v2.4.1 canonical JSON backup replay signature alongside historical exact-byte digest. Preserve ordering in arrays, all fields, legacy exact ledger and the existing atomic identity/ledger commit. No fuzzy matching or merging; older imports have no canonical signature.
- [x] Add nine host assertions and expand synthetic Worlds device migration scenario to check reformatted encrypted archive replay. Device scenario compiled; not executed.
- [x] Add Windows/Linux Python packaging path using installed Android SDK, existing Android payloads, pinned dependency cache, signer preflight and lint; Linux pathway executed successfully; Windows execution outstanding.
- [x] Increment version to 2.4.1/32 and update verifier, installer, export and build documentation. Retain original package and certificate gate.
- [x] Final Linux verify.sh --test-key and portable build commands exited 0: 32 host suites, 424 assertions, no compiler warnings, lint no issues, verified Android app and instrumentation APKs with matching disposable signer.
- [ ] Run all instrumentation phases in an actual Android emulator; attempt failed because ADB had no emulator. /dev/kvm absent in this environment. No phone connected.
- [ ] Verify on actual Windows 11 SDK and Galaxy A36, including cold launch, offline operation, recovery, voice, persistence and migration.
- [ ] Recover original Mobile signing key. Disposable test key is not a production signer, and cannot update installed Mobile release.
- [ ] Migrate actual RC/Worlds backups. Some old exports omit cognition revisions and other data; only the actual original installations can supply those records. Do not uninstall or erase original apps.
- [ ] Recover complete approved requirements specification and finish outstanding 3D embodiment, networked societies, OS overlay and Windows companion functionality. They are not complete; current source implements local simulations and other limited capabilities.
- [ ] Release production-signed, device-tested APK only after these gates pass.

## Decisions and verification policy
Preserve the Android Java/native design, five Worlds, data stores, existing package ID and release signer. No new release identity; no new production signing key. Test signing is disposable, intended for fresh emulator only. No proprietary signing key or personal memory backups included. Portable packaging is not a replacement for all native host and device tests. The original reports and original v2.4 host results are historical; final logs record this run separately. No skipped test counts as passed.
