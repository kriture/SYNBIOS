#!/usr/bin/env bash
# Same corrected Java code for the original RC package, kept in its own output tree.
set -euo pipefail
cd "$(dirname "$0")/.."
case "${1:-}" in
  --test-key|--release) ;;
  *) echo 'Use bash scripts/build-rc.sh --test-key or --release' >&2; exit 2 ;;
esac
mkdir -p build
dir=$(mktemp -d "$PWD/build/rc.XXXXXX")
cp -a app native tests device-tests scripts build.sh lint.sh test.sh verify.sh "$dir/"
cd "$dir"
python3 - <<'PY'
from pathlib import Path
for f in ['app/src/main/AndroidManifest.xml','app/src/main/java/com/synbios/companion/MainActivity.java',
          'app/src/main/res/values/strings.xml','scripts/verify_apk.py','device-tests/AndroidManifest.xml']:
    p=Path(f)
    p.write_text(p.read_text().replace('com.synbios.companion.mobile','com.synbios.companion.rc')
       .replace('com.synbios.verification.mobile','com.synbios.verification')
       .replace('SYNBIOS ⟐ Mobile','SYNBIOS ⟐ RC')
       .replace('dbc403ae0dad5287cbda1c0ae84a69742106d5035a25af4fabaa5df88f2c0f8e',
                'deaf1089e0e68fca148060905fecfbca68cdab30d476e7f9658781bd1d1f79ce'))
PY
bash verify.sh "$1"
printf 'RC build directory %s/build\n' "$dir"
