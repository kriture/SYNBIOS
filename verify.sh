#!/usr/bin/env bash
# Compile, sign, check the APK, lint and execute every host suite.
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK}"
: "${WORK:?Set WORK to an external absolute working directory}"
export ANDROID_JAR="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
export BUILD_TOOLS="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/34.0.0}"
export ECJ_JAR="$WORK/ecj-3.38.0.jar"
export CORTEX_HOST="$WORK/cortex-host"
export CORTEX_GGUF="$WORK/stories260K.gguf"
case "${1:-}" in
  --test-key)
    # Disposable test signing only. This install cannot upgrade an RC on a phone.
    temp=$(mktemp -d)
    trap 'rm -rf "$temp"' EXIT
    export SIGNING_KEYSTORE="$temp/local-test.p12" SIGNING_ALIAS=localtest SIGNING_PASSWORD_FILE="$temp/pass"
    python3 -c 'import secrets; print(secrets.token_hex(24))' > "$SIGNING_PASSWORD_FILE"
    keytool -genkeypair -alias "$SIGNING_ALIAS" -keyalg RSA -keysize 2048 -validity 7 \
      -storetype PKCS12 -keystore "$SIGNING_KEYSTORE" -storepass:file "$SIGNING_PASSWORD_FILE" \
      -dname 'CN=SYNBIOS Disposable Emulator Test' -noprompt
    keytool -exportcert -keystore "$SIGNING_KEYSTORE" -storepass:file "$SIGNING_PASSWORD_FILE" \
      -alias "$SIGNING_ALIAS" -file "$temp/test.der"
    EXPECTED_CERT=$(sha256sum "$temp/test.der" | cut -d' ' -f1)
    export EXPECTED_CERT
    echo 'TEST ONLY. Use this build only on a disposable emulator.'
    ;;
  --release)
    : "${SIGNING_KEYSTORE:?Supply the external release keystore}"
    : "${SIGNING_ALIAS:?Set SIGNING_ALIAS}"
    : "${SIGNING_PASSWORD_FILE:?Supply the credential file outside this source tree}"
    unset EXPECTED_CERT
    ;;
  *) echo "Use bash verify.sh --test-key or bash verify.sh --release" >&2; exit 2 ;;
esac
bash scripts/prepare.sh
if [[ ! -x "$CORTEX_HOST" || native/cortex.cpp -nt "$CORTEX_HOST" || native/build-cortex.sh -nt "$CORTEX_HOST" ]]; then
  bash native/rebuild.sh host
fi
bash build.sh --ks-pass "file:$SIGNING_PASSWORD_FILE"
python3 scripts/verify_apk.py build/SYNBIOS-Android-v2.4.5.apk
bash lint.sh
bash test.sh
bash device-tests/build.sh
python3 desktop/build.py --test --bundle
echo 'Built the separate instrumentation APK. Device runs require an emulator.'
