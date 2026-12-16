#!/usr/bin/env bash
# Package only a verified Mobile release. Private signing inputs stay outside the project.
set -euo pipefail
cd "$(dirname "$0")/.."
src="$PWD"
dir=build/export
mkdir -p "$dir"
apk=build/SYNBIOS-Android-v2.4.5.apk
unset EXPECTED_CERT
python3 scripts/verify_apk.py "$apk"
grep -qx 'No issues found.' build/lint.txt
cp "$apk" "$dir/"
digest=$(sha256sum "$apk" | cut -d' ' -f1)
sed "s/APK_SHA_256/$digest/g" scripts/Install-A36.ps1.in > "$dir/Install-A36.ps1"
base=SYNBIOS-Android-v2.4.5
scratch=$(mktemp -d)
trap 'rm -rf "$scratch"' EXIT
mkdir "$scratch/$base"
cp -a app assets native tests device-tests desktop scripts *.md *.sh LICENSE-* LLAMA-LICENSE "$scratch/$base/"
if find "$scratch/$base" \( -type l -o -name '*.jks' -o -name '*.keystore' -o -name '*.p12' -o -name '*.pem' -o -name '*.key' -o -name '*.gguf' -o -name '*.apk' \) -print | grep -q .;then
  echo "Unexpected file in project export" >&2
  exit 1
fi
(cd "$scratch";zip -X -qr "$base-source.zip" "$base" -x '*/__pycache__/*' '*.pyc')
mv "$scratch/$base-source.zip" "$src/$dir/"
(cd "$dir";sha256sum "$base.apk" "$base-source.zip" Install-A36.ps1 > SHA256SUMS.txt;sha256sum -c SHA256SUMS.txt)
