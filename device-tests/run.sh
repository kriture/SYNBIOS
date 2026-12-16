#!/usr/bin/env bash
# Requires a fresh disposable Android emulator with no user profiles or previous app data.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ "$(adb -e shell getprop ro.kernel.qemu | tr -d '\r')" != 1 ]]; then
  echo "No unique emulator available" >&2
  exit 2
fi
package=$(python3 -c 'from xml.etree.ElementTree import parse; print(parse("app/src/main/AndroidManifest.xml").getroot().get("package"))')
instrumentation=$(python3 -c 'from xml.etree.ElementTree import parse; print(parse("device-tests/AndroidManifest.xml").getroot().get("package"))')
app=build/SYNBIOS-Android-v2.4.5.apk
if adb -e shell pm path "$package" | grep -q '^package:'; then
  echo 'Use a new disposable emulator without the target app. This script preserves existing data.' >&2
  exit 2
fi
phases=(starter first avatar map generation review restart sharing vault update)
if [[ "$#" == 1 && "$1" == --with-ollama ]]; then
  adb -e reverse tcp:11434 tcp:11434
  trap 'adb -e reverse --remove tcp:11434' EXIT
  phases+=(link)
elif [[ "$#" != 0 ]]; then
  echo 'Optional argument --with-ollama requires a local server with model test-local' >&2
  exit 2
else
  echo 'SKIP LINK. Use --with-ollama for the complete suite.'
fi
phases+=(worlds legacy privacy)
adb -e install --no-incremental "$app"
adb -e install --no-incremental -t build/instrumentation/test.apk
mkdir -p build/device-logs
for phase in "${phases[@]}";do
  if [[ "$phase" == update ]];then adb -e install --no-incremental -r "$app";fi
  adb -e shell am force-stop "$package"
  log="build/device-logs/$phase.log"
  adb -e shell am instrument -w -e phase "$phase" "$instrumentation/com.synbios.verification.DeviceFlow" | tee "$log"
  grep -q "PASS $phase (" "$log"
done
echo 'All selected emulator phases passed.'
