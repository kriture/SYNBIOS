# SYNBIOS Desktop 2.4.5
A companion client for the same SYNBIOS Digital Life Protocol. It is not a second Android edition. It has local conversation, encrypted contextual notes, the procedural avatar/familiar, and portable Mobile archive interchange. The five World tabs are present; EDEN includes local habitat controls and one-use encrypted public snapshot exchange. Full Mobile feature parity, live sync, device control, Windows-native CORTEX, speech and network societies are not implemented. Windows installation/graphical acceptance must still be verified.

## Windows 11
Install Java/JDK 17 or later and Ollama. The included GGUF model can be registered entirely locally: launch Ollama, then run `setup-ollama.cmd`. It runs `ollama create synbios-starter -f Modelfile` using the pinned provided weights, no model pull. Run `run-windows.cmd`. Alternatively select a model already installed in Ollama, and its loopback port. No API key is required. The Ollama model route connects only to 127.0.0.1; it does not connect to cloud model services. CIVITAS separately supports direct owner-approved connections to literal private LAN addresses. The model server is separate software; its settings and behavior are not controlled by this application.

## Linux x86-64
Run `bash run-linux.sh` to use the included Linux CORTEX worker and bundled starter weights; Java 17+ and compatible x86-64 glibc are required. The launcher verifies the worker/model hashes. The default route is Offline starter; Local Ollama is also available. If using another platform, run `java -jar SYNBIOS-Desktop.jar` with a local Ollama instance.

The starter model is small and can give wrong or unrelated answers. The GUI is not a claim of consciousness or independent intelligence.

## Identity, memory and backups
- New identity creates a new file. Choose a new filename ending in .syd. Use a unique passphrase of 12+ characters.
- Open vault unlocks the desktop file, not a Mobile backup. One identity is open at a time; lock it before switching.
- Import Mobile backup reads an authenticated SV1 archive and creates a separate encrypted desktop .syd file; it cannot overwrite the input or an existing destination. Original phone data stays intact. Existing permissions, endpoints, pending work, keys, and active modules are not copied. Modules are drafts under the original Mobile restore rules.
- Export Mobile backup creates a new SV1 file readable by the existing Mobile restore workflow. It is NOT a live merge: Mobile restores a new separate identity, with execution permissions off. Store backup passphrases safely; losing them means the application cannot recover the encrypted data.
- Conversations commit as a complete user/assistant exchange only after inference and the encrypted file save succeed. Failures retain the draft. NOESIS notes are encrypted. Relevant notes reach the local model only when the user selects the option for that unlocked session. Recent conversation context is bounded; historical records remain in the vault.
- File locking and revision checks prevent cooperating processes from overwriting simultaneous modifications. Keep vault files on a local disk supporting atomic replacement; do not use file-sync tools to edit an unlocked identity.

## NOESIS review and recall
Enter context notes as label = value. Send /recall label (or a natural exact question when recognized) or /belief topic in VITA; handled requests use deterministic local lookup, appear in NOESIS Local lookup, and never enter model context or conversation history. Protected values are not automatically revealed and protected notes are excluded from model context. In NOESIS Evidence & beliefs, add hypotheses, record supporting or opposing evidence with explicit reviewed checkbox, retract by row number, and preview/approve a saved revision. Reviewed source labels determine four-valued states using the same Mobile engine. A stale or foreign review cannot be saved. No automatic model-based source verification, and no evidence is appended to inference context.

## Custom original models
Unlock an identity, open GENESIS and choose Import companion OBJ or Import familiar OBJ. The application reads a local file only after you approve it. The embedded renderer uses validated low-poly mesh data, no external materials. Use the original examples in the examples folder to test. The supported OBJ subset is comments (#), v x y z, triangular f vertex-only indices and g body/eyes/mouth/tail/accent/trim. Y up, +Z forward, at most 128 KiB, 512 vertices and 384 triangles with every vertex referenced. Group eyes/mouth/tail are procedurally animated. No textures, material libraries, UVs, normals, skinned bones or external files. Pointer movement turns the companion. Reset companion or familiar removes only that slot. Models remain encrypted with that identity and travel in current portable backups. The older format remains readable without models. Actual Windows rendering has not been tested.

## EDEN and CIVITAS
Choose a scene and press Set scene. Tend, Play and Explore change local habitat growth; Start / pause controls the simulated resident clock; Refresh clock computes bounded catch-up; Advance round takes one manual turn. Changes are saved atomically to the encrypted vault. Host exchange requests a public alias and a private bind address, then displays a random one-use code and ephemeral port. Use 127.0.0.1 for same-machine testing only. Connect on another client with those details before the two-minute expiry. The invitation holder sees only simulated habitat statistics and a public alias, never private chat or memory. Review an incoming snapshot before accepting it into the encrypted receipt ledger. Receipts do not modify resident state. Public aliases must be non-sensitive; no account-based identity verification. Actual Windows and cross-device LAN acceptance still require testing.

## Build from source
With the pinned full project dependencies and Linux native worker available:
```bash
export WORK=/absolute/path/to/synbios-deps
export CORTEX_HOST="$WORK/cortex-host"
python3 desktop/build.py --test --bundle
```
`--test` runs host UI, encrypted vault, actual native inference and loopback HTTP fixture tests. A real Ollama installation is not exercised by the fixture. `--bundle` creates a platform distribution ZIP including model and Linux worker. The script can create a JAR on Windows or Linux using the pinned ECJ compiler and Java; use `python desktop/build.py` without the Linux bundle/test flags on Windows. No Android signing key is needed.
