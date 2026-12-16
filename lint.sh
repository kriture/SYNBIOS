#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Android SDK including command-line tools required}"
lint_bin=${LINT_BIN:-$ANDROID_HOME/cmdline-tools/latest/bin/lint}
[[ -f build/classes/com/synbios/companion/MainActivity.class ]] || { echo 'Build the app before lint.'; exit 1; }
"$lint_bin" --exitcode -Werror --compile-sdk-version 35 --sdk-home "$ANDROID_HOME" \
 --classpath "$PWD/build/classes" --sources "$PWD/app/src/main/java" --resources "$PWD/app/src/main/res" --text "$PWD/build/lint.txt" app/src/main || { cat build/lint.txt; exit 1; }
cat build/lint.txt
