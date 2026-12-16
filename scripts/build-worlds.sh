#!/usr/bin/env bash
# Same corrected Java code for the original Worlds package, kept in its own output tree.
set -euo pipefail
cd "$(dirname "$0")/.."
case "${1:-}" in
  --test-key|--release) ;;
  *) echo 'Use bash scripts/build-worlds.sh --test-key or --release' >&2; exit 2 ;;
esac
mkdir -p build
dir=$(mktemp -d "$PWD/build/worlds.XXXXXX")
cp -a app native tests device-tests scripts build.sh lint.sh test.sh verify.sh "$dir/"
cd "$dir"
python3 - <<'PY'
from pathlib import Path
for f in ['app/src/main/AndroidManifest.xml','app/src/main/java/com/synbios/companion/MainActivity.java',
          'app/src/main/res/values/strings.xml','scripts/verify_apk.py','device-tests/AndroidManifest.xml']:
    p=Path(f)
    p.write_text(p.read_text().replace('com.synbios.companion.mobile','com.synbios.companion.worlds')
       .replace('com.synbios.verification.mobile','com.synbios.verification.worlds')
       .replace('SYNBIOS ⟐ Mobile','SYNBIOS ⟐ Worlds')
       .replace('dbc403ae0dad5287cbda1c0ae84a69742106d5035a25af4fabaa5df88f2c0f8e',
                '10deea812ed471a6de03d120070c441117cb2a2a95928bd67dfb7b1803d45052'))
PY
bash verify.sh "$1"
printf 'Worlds build directory %s/build\n' "$dir"
