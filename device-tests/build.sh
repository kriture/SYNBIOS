#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
test -r "$CORTEX_GGUF"
printf '%s  %s\n' 270cba1bd5109f42d03350f60406024560464db173c0e387d91f0426d3bd256d "$CORTEX_GGUF" | sha256sum -c -
d=build/instrumentation
rm -rf "$d"
mkdir -p "$d"/{classes,dex,assets}
cp device-tests/worlds.sv1 "$d/assets/worlds.sv1"
cp assets/examples/*.obj "$d/assets/"
cp "$CORTEX_GGUF" "$d/assets/small.gguf"
java -jar "$ECJ_JAR" -1.8 -proc:none -cp "$ANDROID_JAR" -d "$d/classes" device-tests/DeviceFlow.java
"$BUILD_TOOLS/d8" --min-api 26 --lib "$ANDROID_JAR" --output "$d/dex" $(find "$d/classes" -name '*.class')
"$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest device-tests/AndroidManifest.xml -A "$d/assets" -o "$d/base.apk"
(cd "$d/dex" && zip -q ../base.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$d/base.apk" "$d/aligned.apk"
"$BUILD_TOOLS/apksigner" sign --ks "$SIGNING_KEYSTORE" --ks-pass "file:$SIGNING_PASSWORD_FILE" --ks-key-alias "$SIGNING_ALIAS" --out "$d/test.apk" "$d/aligned.apk"
"$BUILD_TOOLS/apksigner" verify "$d/test.apk"
