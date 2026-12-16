# SYNBIOS ⟐ Mobile 2.4.5 · EMBODIMENT

Build 36 runs on ARM64 and x86-64 from Android 8.0 (API 26) and targets API 35. This cumulative edition builds on v2.2.1 Worlds. The manifest requests INTERNET and optional SYSTEM_ALERT_WINDOW for the owner-approved floating launcher. Android overlay access is off unless explicitly granted.

## Start on your Galaxy A36

1. Keep SYNBIOS Worlds and RC installed if you have them. Their previous signing keys were unavailable for this build. Android installs **SYNBIOS ⟐ Mobile** separately, under `com.synbios.companion.mobile`. App data stays in each edition until you transfer a backup.
2. Install the signed APK and open **VITA**. Send a short greeting. The first LOCAL or AUTO request prepares the included SmolLM2 135M model on the device, using about 101 MiB beyond the app. The first reply can be slow. This small English model can give inaccurate or unrelated answers.
3. For a stronger model, use **NEXUS → Import local GGUF**. Keep the original file. Changing the model affects all identities. **Built-in model** restores the included weights. Choose a mode and tap **Save model settings**. LINK requires an Ollama URL and an installed model name.
4. Open **NOESIS → Context notes → Add contextual note**. Save `Garden flower = Blue Iris`, then send `/recall garden flower` from VITA. That command looks up the actual saved field independently of model output.
5. Save a second note such as `The sea is calm`. Send `/find ocean`, open the matching note and select **Add link** to connect it to the first. Open **Memory map** and run a blank search to browse. Use **Links** on a connected record to open or remove a connection.

## Transfer a previous identity

1. In Worlds go to **GENESIS → Encrypted backup → Save encrypted file**. Use a unique password of at least 12 characters. Keep it separate from the file. Older RC editions can use their encrypted export option.
2. In Mobile go to **GENESIS → Encrypted backup → Restore encrypted file**, select the file and use the same password. If the old app supplied an encrypted text backup instead, use **Restore from pasted backup**.
3. Restore adds a different identity with a fresh key and permissions off. In **GENESIS → Permissions**, enable **chat** and any other capabilities you want. Check a known fact and your conversation before relying on the new copy. Repeat per identity. Keep the original installation and backup.
4. A backup can only contain what its source edition exported. It omits model files, device keys, server details, device reports, permission grants, automatic memory consent, pending operations and shared inboxes. Modules return as drafts. The garden clock starts paused.

## Five worlds

| World | What you can do |
| --- | --- |
| VITA | Talk, dictate, listen, cancel a reply, play with Nyx or tap **Review reply** to inspect the generation route and context. Exclude an exchange to keep it visible while omitting both messages from later model prompts. |
| NEXUS | Configure inference, check model and storage integrity, run local diagnostics and manage approved actions. |
| GENESIS | Choose or create an identity, tune tone, manage permissions, configure voice, stage prompt modules and transfer encrypted data. |
| NOESIS | Look up facts, search by meaning, link records, log experiences, compare claims and track evidence revisions. |
| EDEN | Tend, play, explore, change habitats, manage residents offer knowledge to another identity on this installation and exchange a public habitat snapshot via CIVITAS. |

## Desktop NOESIS
The desktop now uses the shared deterministic RECALL and belief-review engine. Save notes as label = value, then enter /recall label in VITA. Exact stored matches, missing and conflicting labels, protected lookups and /belief queries go to NOESIS Local lookup without sending a model prompt or modifying chat history. Potentially protected values are not echoed in lookup output or selected as automatic model context. Review such values directly in the unlocked vault. In NOESIS Evidence & beliefs, enter a hypothesis, optionally mark recorded source observations as reviewed, retract a row when necessary, then preview and approve an immutable revision. Review states reflect the owner's reviewed source labels, not established facts. Older revisions stay intact and current portable backups include them. Full Mobile engine parity remains unfinished.

## Memory and review

- **Memory map** uses a compact 50,000-word English GloVe dictionary, exact terms, tags, marked importance and direct record links. Similarity can be wrong. It is a search hint. Records flagged by the app’s sensitive-text filter are excluded. Filters can miss secrets. Avoid saving credentials.
- Search uses the first 80 distinct significant terms per record and up to 500 query characters. It displays up to 30 results. Links refer to the original fact. Editing a note removes links to its former text unless an identical note still exists.
- **Enable for LOCAL** in Memory map lets local chat draw on up to three matching or linked records. It starts off and is cleared by chat revocation. **Local learning** separately permits up to two relevant claims from saved evidence reviews. These choices adjust prompt context. Model weights remain unchanged.
- For a claim, add the topic `Garden` and claim `Iris blooms` under **Hypotheses**. Record a reviewed source under **HERETIC evidence** for the same claim. Choose **Review beliefs → Save revision**. Send `/belief garden` to read the result. Change or retract evidence and save another revision to see the difference. A review summarises your evidence, including conflicts.
- Search, exact recall and belief commands stay on the device and outside chat history. **Review reply** reports what entered a prompt. It cannot determine how much a model relied on a particular fact. **Shorter replies** or **More detail** changes the selected identity’s preferences.

## Privacy and boundaries

AUTO and LOCAL use the shared on-device model. LINK transmits the current message, identity profile, matching keyword notes and recent eligible LINK exchanges to the configured server. HTTP is unencrypted. Choose a trusted server and network. Automatic semantic suggestions, reviewed claims and LOCAL exchanges stay out of LINK. Android dictation and speech engines can have separate network behaviour.

EDEN residents are three simulated characters who choose actions based on energy and shared supplies. The optional clock calculates half-hour turns on return, capped at 48 turns. You can advance one round manually. The simulation requires no background service. Sharing between identities requires an offer and acceptance. Revoking an offer cannot erase a copy already taken by a recipient.

The animated avatar uses a projected face mesh and a drawn familiar. Full skeletal-rigged/textured 3D embodiment and autonomous networked societies remain roadmap work; custom low-poly mesh imports and procedural animation are now supported. CIVITAS is limited to manual snapshots. NEXUS Device controls includes an optional floating launcher (no screen capture or control). The launcher is activity-owned and not an always-running service. The v2.4.5 desktop companion provides five World tabs, encrypted identity vaults, portable backup import/export, notes, animated procedural avatar, local chat, EDEN garden controls and one-use CIVITAS hosting and connecting. Actual Windows acceptance remains outstanding. Use the included device checks to collect results specific to your phone.

## Custom 3D companion and familiar
On Mobile, enable the selected identity’s avatar permission, then open **GENESIS → Avatar and familiar → Custom models → Manage**. Choose Import companion OBJ or Import familiar OBJ. Select a local, owned triangulated Wavefront OBJ file. Import enables 3D mode; switch that mode off to temporarily show the built-in 2D embodiment without deleting imported geometry. Reset a slot to restore its built-in model. Desktop has the same independent import/reset slots under **GENESIS → Custom 3D models**. Move the pointer or touch the avatar to turn it toward you.

The supported format is deliberately a data-only subset: UTF-8 comments beginning with #, finite XYZ vertex rows (v), triangular vertex-only index faces (f, positive or relative negative indices), and optional group rows (g body, eyes, mouth, tail, accent, trim). Y is up and +Z is forward. Mesh coordinates are centered and scaled into a bounded box; no unreferenced vertices or degenerate triangles. Maximum 128 KiB, 512 vertices and 384 triangles per model. Export without UVs, normals, materials, textures, external references or extra OBJ record types. This is a geometry importer, not skeletal animation or full Blender scene support. Eye and mouth groups are procedurally scaled; tail groups sway. Accent and trim use the existing identity palette; raw colors from files are not imported.

Two original sample models are in assets/examples in the cumulative source (and examples in the desktop ZIP). Models are encrypted per identity, included in current portable backups and never included in CIVITAS or model prompts. Earlier app versions may omit imported geometry if they re-export an archive. Local import rejects non-regular/unknown-length documents; copy cloud files to local storage first. Actual Android and Windows rendering/latency acceptance still outstanding.

## CIVITAS — private habitat exchange
On a trusted private network, unlock a desktop identity and select **EDEN → Host exchange**. Enter a non-personal public alias and the actual private IPv4 address of the desktop (127.0.0.1 is only for same-computer testing). Share the displayed port and one-use code privately. The invitation expires after two minutes. On Mobile, enable the owner’s **avatar** and **device.settings** capabilities, open **EDEN → CIVITAS exchange**, then enter your public alias and the desktop address, port and code. Desktop also provides a Connect action. The owner explicitly sends and reviews the received snapshot before saving.

The exchange uses authenticated AES-256-GCM with a fresh random invitation key; the code authenticates its holder, not a verified person's identity. Only public alias, scene, round, simulated supplies and three resident energy values are shared. Invites never expose chat, model context, private identity IDs or device permissions. No auto discovery, WAN/public address, live synchronization, automatic merging or commands. A peer already sent data cannot be remotely erased. Up to 128 unique receipts are encrypted per identity and included in current portable backups; older backups without receipts still import, and earlier app releases may omit receipts when they re-export. Receipt limits fail closed; no automatic eviction. Network exchange was tested on Linux loopback, not on a physical Galaxy or Windows LAN. Device firewall and private network setup are owner-managed.

## Build and source

[BUILD.md](BUILD.md) covers Android builds and tests. See [NATIVE-BUILD.md](NATIVE-BUILD.md) for the inference worker and [THIRD-PARTY.md](THIRD-PARTY.md) for model and dictionary provenance. The UI and storage coordinator live in `MainActivity.java` with `WorldShell.java` and `CompanionView.java` under `app/src/main/java/com/synbios/companion/`. Host tests live in `tests/`. Device instrumentation lives in `device-tests/`. [HISTORY.md](HISTORY.md) contains version-specific historical notes.

## UNIFICATION migration guard
The app records SHA-256 fingerprints of successfully imported authenticated plaintext backups in an encrypted local ledger, committed together with the restored identity. Exact replay is rejected, even if the same plaintext was encrypted again with a different salt. Beginning with v2.4.1 an additional canonical JSON fingerprint rejects semantically identical object key order and whitespace changes. Existing exact-byte ledgers remain valid; earlier imports lack the canonical fingerprint. Different exports, changed content or older imports without a ledger entry can still create separate identities. No automatic merging or deletion is performed. This change has host tests; Android integration is not yet verified. RC and Worlds packaging scripts are recovery-only, not active product lines.

### Optional 3D embodiment
In SYNBIOS engines → Avatar and familiar, enable Live 3D avatar and familiar. An original procedural CPU mesh renderer provides perspective, depth occlusion, flat lighting, gaze, blinking, speech response and familiar movement in VITA and EDEN. It needs no model download, new permission or network. The default remains the previous low-cost avatar; the setting is stored with the selected identity and preserved by its encrypted backup. This is a procedural 3D bust and kitten, not an imported or fully rigged character system. Android frame rate and visual acceptance still require device testing.

### Optional floating companion (Android)
Open NEXUS → Device controls → Floating companion. Both avatar and device.settings identity grants must be enabled. In Android settings grant display-over-other-apps permission if desired, return to SYNBIOS, and explicitly choose Start. Drag the generic avatar, tap it or Open to return to SYNBIOS, or Close to dismiss. No memory, identity name, screen content, screenshots, accessibility service, or injected input is shared with other apps. Closing, identity changes, capability revocation, permission revocation, device locking, or activity destruction stops it. It is tied to the activity/process lifecycle; Android may hide or end the overlay, and it is never automatically restarted. No foreground service or boot receiver.
