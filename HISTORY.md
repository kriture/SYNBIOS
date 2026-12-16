# SYNBIOS ⟐ · Release history

## 2.4.5 · EMBODIMENT · build 36

- Independent owner-selected data-only OBJ geometry for companion and familiar, strict vertex/triangle/file bounds, normalized coordinates, procedural group animation and pointer interaction.
- Actual custom geometry rendered on shared CPU depth renderer. Mobile and desktop import/reset, encrypted per-identity persistence, optional backward-compatible portable archive record, original example models.
- Desktop deterministic RECALL and belief commands, protected-note filtering, hypotheses, reviewed evidence, retraction and immutable review snapshots.
- No full skeleton rig, textures, arbitrary Blender projects or automated cross-identity sharing. Physical Android and Windows acceptance still outstanding.

## 2.4.4 · CIVITAS · build 35

- One-use, encrypted, explicitly owner-approved private IPv4 habitat snapshot exchange; private memory excluded, receipts encrypted and backward-compatible.
- Desktop five World tabs, persistent EDEN controls, hosting and connecting; Mobile EDEN connects and reviews received snapshots.
- No full society simulation across devices, identity merge, peer commands or background network service. Existing product gates remain.

## 2.4.3 · Mobile and desktop · build 34

- Added a desktop Java Swing companion with encrypted identity vaults and compatible Mobile backup import/export, local model chat, notes, and procedural avatar.
- Added a private loopback Ollama route and a Linux native starter route using the existing pinned GGUF and CORTEX worker.
- Optional floating Android companion launcher, with explicit owner and Android overlay access, no screen reading/recording/control, and no background service.
- Single cumulative tree and original Mobile package/signing certificate retained. Desktop is another platform, not a replacement Android app.

## 2.4.2 · Mobile · build 33

- Optional procedural depth-buffered 3D companion and feline familiar, integrated with existing speech, gaze and habitat animation.
- Backward-compatible identity-scoped avatar settings retain existing accent and unknown fields.
- Original Mobile package and production signature gate retained.

## 2.4.1 · Mobile · build 32

Adds canonical authenticated backup replay detection alongside the historical exact digest, and a Python Android packaging route that avoids WSL. No identity merging or data overwrite.

## 2.3.0 · Mobile · build 30

Added built-in local inference, a semantic search dictionary, typed links across notes and experiences, feedback on individual exchanges, responsive gaze and a local three-resident garden simulation. The separate Mobile package imports encrypted Worlds and RC data. See README.md for current installation steps.

## 2.2.1 · Worlds · build 29

Restored a visible chat field after imports, diagnostics and backup operations. This was the final input source for Mobile.

## Archived instructions

The following section describes earlier builds. Follow README.md for this release.

# SYNBIOS ⟐ RECALL for Android

## v2.0.1 • versionCode 26

This cumulative update uses the same RC package as AWAKENING and keeps the existing data format. Install it over v2.0.0. A failed update is a reason to stop and check the package and certificate. Keep both the RC app and any separate v0.x install intact.

### Check an exact answer

1. Under **Companion engines → CONVERGENCE runtime → Context memory notes → Add contextual note**, save `garden flower = Blue Iris`. Use a harmless example. You can open a context note and select **Edit** to correct its text.
2. Type `/recall garden flower` in the main message field and tap **Send**. Expect **Blue Iris** with its context note number. The command checks saved fields on this device even without a GGUF or endpoint. A missing label stays local. A conflict shows a count and withholds both answers.
3. Ask `What is my garden flower?` as a separate test. A matching field uses the same direct lookup. An ordinary question with no matching label can still go to the selected model, including LINK when configured. Use the slash command when only local lookup is desired.
4. To check persistence after editing, choose **Device checks → Save a new restart baseline**, fully stop and relaunch SYNBIOS, then select **Check restart only**. Repeat the command and check the source and exact text.

Lookup reads one-line context notes and saved experiences for the selected identity. Use `label = value` or `label: value` for literal punctuation. In `My label is value.` a final sentence period is removed. Labels ignore case, extra spaces, leading “my” or “the” and typographic apostrophes. The value keeps internal spacing, case, leading zeros and punctuation after trimming outer whitespace. Distinct values count as a conflict. Plain chat history and free-form paragraphs are outside the direct lookup.

Direct results appear in a separate dialog. They do not use the model, automatic speech or the chat log. A direct result proves a field was read. It says nothing about model understanding or free-form recall. The app requests screenshot protection on result dialogs and asks before revealing values that look private. The filter checks common credential labels and digit sequences, can miss sensitive text and can hide harmless values. It is not an authentication control. Keep real credentials out of notes and messages. Earlier history, profiles, exports and other screens are unchanged. Ordinary model chat may include up to three related snippets and skips entries flagged by this filter. LINK uses unencrypted HTTP.

### Check the phone offline

Keep the imported GGUF. Turn on airplane mode and confirm Wi-Fi and mobile data are off. In **Device checks → RECALL and offline LOCAL**, tick the radio confirmation only if true, then tap **Run checks**. The app tests an isolated temporary encrypted sample, a conflict and the owner filter. It separately verifies the model hash and requests a short LOCAL reply with a synthetic prompt. This resets the LOCAL worker. No LINK or speech is needed. Review **View last RECALL report** or use **Copy report**. The two airplane-setting readings and your observation are the evidence for offline conditions. The app cannot independently prove isolation. A successful short generation checks output presence, not answer quality.

All v2.0.1 phone results are pending owner testing. The v2.0.0 restart report covers identity and unchanged saved memory in that release. It cannot verify this update. The package remains ARM64, API 26+, target 35, with INTERNET as its sole requested permission. No GGUF or signing credentials are bundled. The release kit includes the host build and verification script in `Build/release.sh` and separate test logs.

## AWAKENING release notes

## v2.0.0 • versionCode 25

Update com.synbios.companion.rc in place. Never remove an earlier app to resolve a signature error. No model or signing credentials ship in these files. The package keeps the INTERNET permission and needs ARM64 Android API 26 or newer. The separate v0.x app stays separate.

**Device checks → Run local suite** exercises isolated encrypted records, cross-key rejection, a synthetic portable vault round trip and tamper check, plus a cold, warm, interrupted and recovered LOCAL request. It deliberately unloads the current worker before testing. It uses only synthetic prompts, hashes the imported GGUF before each turn and never uses LINK. Allow several minutes for a large model. Cancel is available. An airplane-mode flag cannot prove complete network isolation. Use CONTINUUM for a single short reply or an optional owner-requested LINK listing.

The first suite stores an encrypted fingerprint of the selected identity name, notes and experiences. After fully stopping and reopening the app, select **Device checks → Check restart only**. A pending or changed result is not a pass. Unchanged existing notes are required to claim memory persistence. Reset the baseline if you edit notes in between. No private memory text, prompts or generated content are included in the suite report. Copy report is explicit. The per-identity owner checklist stores pass, partial, fail or untested and observations. Previous owner checkmarks can be viewed separately.

CORTEX is the default LOCAL path. The native worker holds weights for up to two idle minutes and drops per-turn inference state. The compatibility CLI, now also built with 16 KiB ELF LOAD alignment, is selectable in worker controls. Automatic voice remains off until enabled by the owner. Dictation and playback use Android providers which can access the network. The host tests exercise real inference with a small fixture and simulated error paths. The new APK, native ABI execution, performance, TTS, visual behavior, restart and acceptance still require a phone run.

See NATIVE-BUILD.md for the two native binaries. For a clean APK build use build.sh with ECJ, Android platform 35 and Android build tools and provide your own key externally. Only the matching original signing certificate can upgrade an installed RC. Use the release pipeline in the four-build bundle to run all tests. Python 3 is needed for the simulated pipe faults. Use an external work directory for native dependencies, outside the source archive.

## Historical development log
# SYNBIOS Android v0.2.0 NEURAL HYBRID
Native ARM64 companion. Update the installed v0.1.0 with the same signing certificate.
LINK uses an owner-configured Ollama endpoint and installed model. HTTP is unencrypted in transit.
LOCAL imports a compatible GGUF file using Android's file picker, then launches bundled llama.cpp b6500.
AUTO chooses LOCAL if an imported model exists; otherwise LINK. It does not silently transmit local prompts after inference failure.
Use a small instruct GGUF model compatible with llama.cpp b6500. No model bundled.
The local backend uses a plain transcript prompt, not a model-specific chat template.
Cancellation terminates the local process or disconnects the network request.
Android Keystore protects identity-scoped chat values; identity names are plaintext.
TTS depends on installed device speech engine/voice; no speech input or avatar yet.
Build and signature verified; actual Android inference, update installation, TTS and memory persistence require a device test.

## v0.3.0 engine integration
Companion engines menu provides encrypted personality seed, reviewed evidence
recording and four-valued status, task proposals and owner-recorded transitions,
and Android speech recognizer intent. Offline speech is only a preference;
recognizer implementation may use network. No task execution occurs.
Host JVM assertions exercise the pure reasoning and transition functions.
Device behavior remains untested. No animated avatar, full capability system,
multi-agent collaboration, native OS automation or complete Python parity.

## v0.4.0 EMBODIMENT
Adds original procedural 2D companion face and feline familiar, blinking and
gaze motion, mood states tied to inference and speech callbacks, encrypted
identity-specific familiar name, collapsible settings and compact chat controls.
No 3D avatar, phoneme-level lip sync, autonomous familiar or real emotion model.
Host state tests passed; device display, TTS callbacks, update and inference
still require physical-device verification.

## v0.5.0 GENESIS VITAE
Adds an encrypted UUID identity registry and owner UI for independent/child
identity creation and selection. Migration re-encrypts legacy name-scoped chat,
profile, avatar, evidence and task records under UUID scopes in one preferences
commit. New identities receive no copied private data. Parent reference is lineage
only, not permissions inheritance. Portable manifest copies name and persona as
plaintext JSON with explicit user action; import creates a new UUID. No signing
or authenticated cross-device manifest transport. All identities still share the
Android Keystore key; logical isolation is not an authenticated multi-user boundary.
Host test assertions passed; actual migration and UI must be tested on Android.

## v0.6.0 EVOLUTION
Owner approval changes allowlisted chat, evidence, tasks, voice and avatar
operation grants. Encrypted version history supports rollback as a new version.
Existing identities retain access; new identities default to no grants. Child
creation optionally copies only the parent's enabled capabilities, not data.
Owner can still inspect stored history and manage identity/profile records.
This is not an OS-level permission sandbox, executable module installer or
self-modifying code engine. Host policy assertions pass; Android UI, migration
and runtime enforcement require device tests. Inheritance is a separate commit
after identity creation; if it fails, the new identity remains default-deny.

## v0.7.0 SYMBIOSIS
Owner-mediated encrypted offers between UUID identities. Recipient explicitly
accepts before reading; sender may revoke future inbox access. No automatic
copy of private memory or AI execution. Users can exchange text knowledge,
questions and task proposals, not autonomous joint reasoning. Single app key
and owner access boundary; revocation cannot undo prior reading.

## v0.8.0 NEXUS
Encrypted per-identity backend configuration, device RAM/storage/model
diagnostics, bounded activity log and owner-confirmed Android settings intents.
No privileged system changes, unrestricted OS control, background automation
or autonomous task execution. Host policy assertions pass; device actions
and runtime behavior are not yet tested on the phone.

## v0.9.0 CONVERGENCE
Encrypted per-identity contextual notes, bounded keyword relevance retrieval,
owner-mediated accepted-share reasoning prompts, runtime health and persistent
generation recovery records. Successful chat and completion state are committed
together; interrupted drafts can be restored manually. No automatic replay.
Notes may be sent to the selected configured remote backend in context.
No automatic multi-agent execution or end-to-end Android inference verification.

## v1.0.0 RC1 DIGITAL SYMBIOSIS
Model SHA-256 recorded at import and checked before each local generation.
Owner-confirmed acceptance checklist is not an automated device test.
The previous signing key was unavailable after environment reset. This RC
uses package com.synbios.companion.rc and a new certificate; it installs
alongside the old app, without access to its Android Keystore or data.
No migration from the old package is implemented. Do not uninstall the old app.
Host assertions passed; device installation and actual inference unverified.
Source can be rebuilt with original package and signing key if recovered.

## v1.0.1 STABILIS (RC2)
Model import now computes SHA-256 in a single bounded stream and checks
cancellation before replacement. Model verification is cancellable, and remote
response reads check cancellation and reject empty output. These are host-tested
stream/policy changes, not Android instrumentation tests. Package and signing
certificate match RC1, not the original v0.x app. Keep that old app installed.

## v1.1.0 AUTOGENESIS
Owner-staged versioned prompt templates, deterministic bounded substitution test,
explicit activation/rejection, transition history and rollback (deactivation).
Modules cannot execute code or acquire permissions; using a module fills the
chat draft for owner review. This is a declarative template sandbox, not
autonomous code generation or an Android execution sandbox. Device tests pending.

## v1.2.0 ALETHEIA PRIME
Encrypted identity-scoped research journals, competing hypotheses grouped by
topic, manual evidence-linked revisions retaining snapshots, four-valued
classification and overlapping-source checks. Confidence labels describe
reviewed evidence patterns, not truth probabilities or independent verification.
No automated external research or real-device verification.

## v1.3.0 MNEMOSYNE PRIME
Encrypted per-identity experience records with tags, importance, lexical search,
manual related-record links, duplicate archival and relevant prompt recall.
Consolidation preserves important/linked records and archives original records.
No semantic embeddings or automatic knowledge inference; remote backend prompts
can include matching notes. Android device tests remain pending.

## v1.4.0 ANIMA
Bounded per-identity owner feedback adjusts response warmth and detail;
preferences feed model prompts. Encrypted interaction history and familiar
visit counts persist, with visible simulated happy expression on interaction.
No actual emotion, consciousness or autonomously learned personality.
Device tests remain pending.

## v1.5.0 SANCTUM PRIME
UUID-scoped Android Keystore AES-GCM keys and tagged ciphertext; migration of
legacy UUID records in one preferences commit. Global registry and collaboration
ledger retain the app key. Password-encrypted clipboard backups use PBKDF2-SHA256
(600000 iterations), random salt and AES-GCM. Export limited to 400000 characters;
restore creates new identity with default-deny permissions. Backup covers chat
and selected memory/profile/research records, not all app data or models.
Cryptographic host tests exercise wrong passwords and ciphertext tamper detection.
Android Keystore migration, hardware backing and clipboard restore remain
device-test requirements. No protection against compromised app/OS or rollback.

## v1.6.0 DOMINION
Persistent encrypted local diagnostic proposals, due times, explicit approval,
permission checks, stop/resume gate and execution results. Execution is manually
triggered when due; no Android background scheduling or arbitrary actions.
A running record is marked interrupted on identity selection after restart. Host policy tests pass;
device execution remains unverified.

## v1.7.0 EXPLORER
Encrypted per-identity research queue, owner-entered citations and observations,
review flags, evidence-pattern evaluation and draft prompt integration. No
autonomous web retrieval, source verification or background research execution.
Host rule tests pass; Android UI and inference remain device-test requirements.

## v1.8.0 CONTINUUM
Companion Engines > CONTINUUM diagnostics runs synthetic encrypted storage and cross-identity rejection checks, verifies imported GGUF SHA-256 and executes a bounded real LOCAL generation. Optional LINK checks only the configured Ollama model listing, not remote inference. Reports are stored encrypted and can be copied explicitly. Normal generation now displays hashing and loading/generation phases. No existing app data is intentionally replaced. Same RC package and signing key, versionCode 19. Android device execution of this release is pending; host rule tests are not phone acceptance tests. Restart persistence, offline network state, voice, animation, backup/restore, sharing and cancellation recovery still need device verification.

## v1.8.1 STABILIS
Removes redundant full-model hashing in CONTINUUM diagnostics (one complete integrity check remains for each LOCAL generation). Records hash, preparation, launch-to-first decoded stdout and first-output-to-exit timings; these are not isolated model loading or token throughput measurements. Shows received character counts during generation using UTF-8 decoding; does not claim token streaming or persistent model process. Cancellation checks during output reading and retains draft. Device performance, cancellation and persistence remain pending verification. Same RC package and signing identity, versionCode 20.

## v1.9.0 NEURALIS (partial)
LOCAL decoded stdout is displayed incrementally as an explicitly unsaved, bounded preview; it is cleared on cancellation/failure and replaced by encrypted conversation only after successful completion. Diagnostics never display synthetic replies in chat. The bundled pinned CLI remains a per-request process; persistent model loading requires a verified native server or JNI protocol and is NOT implemented. CLI buffering may limit preview granularity; this is stdout streaming, not guaranteed token streaming. LINK remains unchanged. Device testing is pending. Same RC package, signing certificate, versionCode 21.

## v1.9.1 CORTEX • versionCode 22
The LOCAL path uses a new ARM64 worker. A full SHA-256 check precedes each turn. Weights stay available for up to two idle minutes with an independent context on every turn. The worker stops on cancellation, owner change, model replacement, idle memory pressure or activity teardown. The settings are under Companion engines > CORTEX local runtime, with an unload control and legacy CLI option. CONTINUUM shows worker start, first piece, decoded token counts and total time. The old command-line option continues to pass its prompt on argv. CORTEX sends prompts only through the child pipe. See NATIVE-BUILD.md for rebuild steps. Actual on-device performance and lifecycle behavior are unverified.

## v1.9.2 SYNAPSE • versionCode 23
LOCAL plans complete recent user/assistant pairs, with bounded profile and note excerpts. On a real tokenizer overflow, it reduces old pairs first, then the optional excerpts. The current user message is kept intact. If it cannot fit, shorten it and retry. The encrypted history is unchanged. A child that closes before any reply piece can restart once. No automatic retry follows partial output, timeout or cancellation. Request IDs protect the active draft and reply from stale completions. Under Companion engines > CONVERGENCE runtime > Runtime recovery / health, inspect the last CORTEX metrics or recover a failed, cancelled or interrupted draft without sending it. LINK behavior is unchanged. Fault-injection and host GGUF tests are distinct from Galaxy verification.

## v1.9.3 RESONANCE • versionCode 24
Companion engines > RESONANCE voice can test Android speech, speak the latest saved reply, and enable per-identity automatic speech of new replies. Automatic speech is off by default. Voice input requests the system recognizer with an offline preference and adds an editable draft. Review before Send. External recognizers or TTS engines can use a network. No microphone or accessibility permission is added to SYNBIOS. STOP VOICE, cancellation, owner change, voice revocation and leaving the foreground invalidate stale TTS callbacks. On engines that deliver playback range events, each event drives an animated mouth pulse, with timed animation during playback on other engines. This is not phoneme matching. Android audio, recognizer behavior and visual synchronization require owner verification.

## v2.1.0 COGNITIVE EVOLUTION
Companion engines → COGNITIVE EVOLUTION integrates existing evidence, hypotheses,
capability grants and staged prompt modules with a new encrypted identity-scoped
revision ledger. Review computes four-valued evidence states, deduplicates normalized
source labels, detects overlapping support/opposition and counts distinct competing
claims on the same normalized topic. Saving is explicit; snapshots retain source
labels and prior states. It does not claim external source verification, autonomous
training, consciousness or logical exclusivity of competing hypotheses. Existing
memory retrieval adds tag relevance. The new ledger is not included in portable vault
exports. The package and signing identity are unchanged. Android runtime remains
pending device acceptance.
