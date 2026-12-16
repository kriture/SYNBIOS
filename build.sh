#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Android platform 35 android.jar required}"
: "${BUILD_TOOLS:?Android SDK build tools 34 or later required}"
: "${SIGNING_KEYSTORE:?Use an external signing keystore}"
: "${SIGNING_ALIAS:?Set SIGNING_ALIAS}"
: "${ECJ_JAR:?Set ECJ_JAR to Eclipse compiler jar}"
version=$(python3 -c "from xml.etree.ElementTree import parse; print(parse('app/src/main/AndroidManifest.xml').getroot().attrib['{http://schemas.android.com/apk/res/android}versionName'])")
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
apk="build/SYNBIOS-Android-v$version.apk"
rm -rf build/classes build/dex build/generated
mkdir -p build/classes build/dex build/generated
"$BUILD_TOOLS/aapt2" compile --dir app/src/main/res -o build/resources.zip
"$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest app/src/main/AndroidManifest.xml --java build/generated -o build/base.apk build/resources.zip
mapfile -t src < <(find app/src/main/java build/generated -name '*.java' | sort)
java -jar "$ECJ_JAR" -1.8 -proc:none -cp "$ANDROID_JAR" -d build/classes "${src[@]}"
mapfile -t classes < <(find build/classes -name '*.class'|sort)
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 26 --output build/dex "${classes[@]}"
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
(cd native && zip -q -X -D -9 ../build/unsigned.apk lib/{arm64-v8a,x86_64}/libsynbios_{cortex,llama}.so)
printf '%s  %s\n' 2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d "$WORK/starter.gguf" | sha256sum -c -
mkdir -p build/bundled/assets
cp "$WORK/starter.gguf" build/bundled/assets/starter.gguf
(cd build/bundled && zip -q -X -D -0 ../unsigned.apk assets/starter.gguf)
"$BUILD_TOOLS/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BUILD_TOOLS/apksigner" sign --ks "$SIGNING_KEYSTORE" --ks-key-alias "$SIGNING_ALIAS" "$@" --out "$apk" build/aligned.apk
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs "$apk"
"$BUILD_TOOLS/zipalign" -c -v 4 "$apk"
