# SYNBIOS v2.4.4 CIVITAS — continuous build tracker
16 December 2026 (Sydney). Continue the existing Mobile package com.synbios.companion.mobile and desktop client, preserving all records. Previous trackers and verification retained under verification/inherited-v2.4.0 through inherited-v2.4.3.

## This run
- [x] Preserve v2.4.3 and rerun its complete host, native, desktop, Android build and lint gate.
- [x] Implement restricted, authenticated one-use private-network habitat snapshot exchange, strict schema, encrypted receipt ledger and legacy backup compatibility.
- [x] Implement desktop EDEN habitat controls and owner-approved exchange; test desktop model and UI.
- [x] Implement Mobile EDEN exchange client, explicit consent and cancellation/lifecycle guards.
- [x] Run full clean build/test/lint and package source, APK pair, desktop and evidence.

## Product acceptance (must not claim passed unless exercised)
- [ ] Recover complete approved requirements register.
- [ ] Actual Galaxy A36 and Android instrumentation, including overlay and network behavior.
- [ ] Actual Windows 11 GUI, local Ollama and cross-platform networking.
- [ ] Original signing key and actual RC/Worlds data acceptance; production signing.
- [ ] Full interactive custom 3D avatars, persistent OS overlay/authorized controls, complete Worlds and society capabilities, further outstanding requirements.

## Engineering decisions
CIVITAS first increment is direct, owner-initiated exchange of synthetic habitat statistics only, not identity sharing, automatic society synchronization, or general remote control. No account, public relay, remote execution, automatic discovery or persistent peer credentials. Imported receipts do not alter habitat statistics. Desktop hosts one invitation at a time; Mobile and desktop clients can connect. Restrict to loopback or literal RFC1918 IPv4. Explicit alias must not be the identity's private name by default. Legacy archives lacking receipts restore with an empty ledger. No redefinition of "complete" based on compilation alone.

## Verification results
- v2.4.3 baseline passed again: 36 host/desktop suites, 522 assertions.
- v2.4.4 final full gate exit 0: 35 host suites/505 assertions, 2 desktop suites/72 assertions, 37 suites/577 assertions. Android build and lint passed; warning fixed and host compilation now fails on warnings. CIVITAS has 44 new assertions including bounded decoding and actual authenticated TCP loopback. Desktop UI integration executes event handlers in headless Swing.
- Portable packaging on Linux (Windows-compatible code path) exit 0; app and instrumentation APKs use the same disposable certificate. Previous release key unavailable.
- Device runner exit 2 (no emulator); no Android device acceptance reported. Windows, actual LAN between devices, modal GUI and real Ollama acceptance outstanding. Library search did not locate the approved complete specification.
- A snapshot receipt is retained solely as a read-only record. Invites authenticate code holders, not verified humans. The owner chooses a public alias and network address, then consents to sending and separately saving incoming stats. Receipt ledger cap is 128; no eviction. Full society/autonomy remains unfinished.
