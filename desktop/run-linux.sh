#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [[ $(uname -s) == Linux && $(uname -m) == x86_64 && -x cortex-host ]]; then
  sha256sum -c native-SHA256SUMS.txt
  exec java -jar SYNBIOS-Desktop.jar "$PWD/cortex-host" "$PWD/starter.gguf"
fi
exec java -jar SYNBIOS-Desktop.jar
