#!/usr/bin/env bash
# All host suites, including real model inference. Fail closed if fixtures are absent.
set -euo pipefail
cd "$(dirname "$0")"
: "${ECJ_JAR:?Set ECJ_JAR}"
: "${CORTEX_HOST:?Build with bash native/rebuild.sh host}"
: "${CORTEX_GGUF:?Provide the pinned test fixture}"
[[ -x "$CORTEX_HOST" && -x tests/pipe-fixture.py ]]
printf '%s  %s\n' 270cba1bd5109f42d03350f60406024560464db173c0e387d91f0426d3bd256d "$CORTEX_GGUF" | sha256sum -c -
echo 'dfb7bae2f404cfe0b72b4d23944698cb716b7665171812a0a4d0f5926c0fac79  tests/lib/android-json.jar'|sha256sum -c -
rm -rf build/tests
mkdir -p build/tests
mapfile -t classes < <(find app/src/main/java -name '*.java' ! -name MainActivity.java ! -name CompanionView.java ! -name WorldShell.java ! -name FloatingCompanion.java |sort)
mapfile -t tests < <(find tests -name '*Test.java'|sort)
java -jar "$ECJ_JAR" -1.8 -proc:none -failOnWarning -cp tests/lib/android-json.jar -d build/tests "${classes[@]}" "${tests[@]}"
for test in "${tests[@]}";do
  package=$(sed -n 's/^package \([A-Za-z0-9_.]*\);$/\1./p' "$test")
  java -cp build/tests:tests/lib/android-json.jar "$package$(basename "$test" .java)"
done
echo "All ${#tests[@]} host suites passed."
