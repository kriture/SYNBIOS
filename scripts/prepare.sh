#!/usr/bin/env bash
# Cache only dependencies with a known hash. Keep the cache outside this project.
set -euo pipefail
: "${WORK:?Set WORK to an external absolute directory}"
case "$WORK" in /*) ;; *) echo "WORK must be absolute" >&2; exit 2 ;; esac
mkdir -p "$WORK"
fetch_checked() {
  local name=$1 digest=$2 url=$3 file="$WORK/$1"
  if [[ ! -f "$file" ]]; then
    local tmp
    tmp=$(mktemp "$WORK/.download.XXXXXX")
    if ! curl -fsSL --retry 2 --proto '=https' --proto-redir '=https' "$url" -o "$tmp" ||
       ! printf '%s  %s\n' "$digest" "$tmp" | sha256sum -c - >/dev/null; then
      rm -f "$tmp"
      echo "Could not obtain a matching $name" >&2
      return 1
    fi
    mv "$tmp" "$file"
  fi
  printf '%s  %s\n' "$digest" "$file" | sha256sum -c -
}
fetch_checked ecj-3.38.0.jar 97c566b120009c203a2fc8b291f4a9adbc171cf1ccb70f06f6b4e1828c00ce8e \
  https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar
fetch_checked stories260K.gguf 270cba1bd5109f42d03350f60406024560464db173c0e387d91f0426d3bd256d \
  https://huggingface.co/ggml-org/models/resolve/main/tinyllamas/stories260K.gguf
fetch_checked b6500.tar.gz f2a188b194f25178460eecda7a7619b34d0b53421588faa2e6f0287a96674f28 \
  https://codeload.github.com/ggml-org/llama.cpp/tar.gz/refs/tags/b6500
fetch_checked starter.gguf 2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d https://huggingface.co/bartowski/SmolLM2-135M-Instruct-GGUF/resolve/main/SmolLM2-135M-Instruct-Q4_K_M.gguf
