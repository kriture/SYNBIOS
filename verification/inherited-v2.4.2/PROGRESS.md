# SYNBIOS v2.4.2 UNIFICATION / EMBODIMENT — continuous-build tracker
Date: 16 December 2026 (Sydney). Target: Galaxy A36, 12 GB RAM. Active package: com.synbios.companion.mobile, version 2.4.2/33, minimum API 26, target API 35. One cumulative Mobile source. Historical checklists and reports are preserved under verification/inherited-v2.4.1 and verification/inherited-v2.4.0.

## Completed and verified
- [x] Continue from the cumulative v2.4.1 source, retaining the five Worlds, identity-scoped records, permissions, encrypted backup replay guard, original package and signing certificate gate.
- [x] Add a procedural 3D mesh renderer: 5,664 triangles, perspective projection, reciprocal-depth visibility, flat lighting, animated attention/gaze, blinking, speech mouth shape and familiar tail/reward motion.
- [x] Add the optional per-identity 3D setting in the existing encrypted avatar array; old records default to the previous renderer. Retain the familiar name, prior accent and unknown trailing fields. Add 21 host assertions (geometry/profile) and one encrypted archive restoration assertion.
- [x] Connect 3D mode to the existing VITA and EDEN CompanionView, respect avatar permissions, avoid rendering allocations per frame, and retain the former low-cost avatar as the default.
- [x] Extend device instrumentation with owner setting, VITA frame draw and restart-persistence checks. Instrumentation compiles; execution is tracked separately below.
- [x] Run host tests immediately after renderer implementation: 33 suites passed.
- [x] Increment Mobile version, update all build, verification, installer, export and device-run references. No new package/signer.
- [x] Initial integrated build identified one lint error (untranslated checkbox). Move text into Android string resources and rerun.
- [x] Final Linux `bash verify.sh --test-key` exit 0: 33 suites, 446 reported assertions, real tiny GGUF and bundled SmolLM2 inference, clean compilation, Android lint no issues, verified APK, separate instrumentation APK.
- [x] Verify the app and instrumentation APK have the same disposable certificate. Production signer gate unchanged.
- [x] Execute Linux Windows-compatible Python packaging: exit 0, no compiler warnings or lint issues. Actual Windows execution pending.
- [x] Inspect host-rendered preview and run host rendering benchmark (0.562 ms/frame at 240×144 after warmup, diagnostic only; not a phone performance measure).
- [x] Attempt emulator provisioning: official repository SHA-1 checks passed, extracted emulator and system image, software boot attempts blocked by storage. Preserve boot failure and ADB logs; remove only temporary downloaded emulator/image to recover disk space.
- [x] Search the saved SYNBIOS folder and title metadata for a separate full requirements register; none found. This does not establish entire-spec compliance.

## Unfinished release gates — NOT PASSED
- [ ] Run every instrumentation phase on a fresh Android emulator; no KVM, boot failed twice because available 4,983.59 MB in the AVD location was below the emulator's 7,372.80 MB requirement. The ADB runner exited 2, no emulator. No device tests counted as passing.
- [ ] Verify on Windows 11 and physical Galaxy A36: cold launch, offline generation, picker, voice, memory, renderer appearance/thermal performance, update and recovery. No phone attached.
- [ ] Recover the original Mobile production signing key. The delivered test APK cannot upgrade the existing app. Do not uninstall the existing app.
- [ ] Migrate actual RC/Worlds encrypted backups without deleting the originals; only synthetic migration fixtures and host backup tests are available here.
- [ ] Recover the full approved product requirements/traceability register; advanced fully rigged/importable avatar, networked societies, OS-level overlay and desktop companion remain incomplete. A procedural avatar is not full 3D embodiment.
- [ ] Build with the original release signer and pass all device and migration acceptance gates before shipping as production.

## Decisions
Use a bounded CPU rasterizer with no external model, new network requirements or manifest permissions. Default to the earlier renderer for battery/performance and compatibility. Use the already encrypted avatar record (third field is a boolean; older absent/nonboolean values stay off) and preserve other fields. Do not alter the original signing identity, data format or installed phone apps. Existing Android native payloads remain unchanged; Linux test runs exercise the actual pinned worker and model. The optional renderer works in host tests and compiled Android code; on-device visual acceptance has not been executed. Do not call the project 100% complete on the basis of a host pass.
