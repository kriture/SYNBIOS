#!/usr/bin/env bash
# From the project root: NDK=/.../android-ndk-r27c WORK=/abs/path bash native/build-cortex.sh arm64|host
set -euo pipefail
: "${WORK:?Choose an absolute build directory outside of this project}"
target=${1:-arm64}
mkdir -p "$WORK"
project=$(pwd)
cd "$WORK"
if ! test -f b6500.tar.gz; then curl -fLSs https://codeload.github.com/ggml-org/llama.cpp/tar.gz/refs/tags/b6500 -o b6500.tar.gz; fi
echo 'f2a188b194f25178460eecda7a7619b34d0b53421588faa2e6f0287a96674f28  b6500.tar.gz' | sha256sum -c -
if ! test -d llama.cpp-b6500; then tar xzf b6500.tar.gz; fi
config=()
if [[ $target == arm64 ]]; then
  : "${NDK:?Android NDK r27c for Linux}"
  config+=(-DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON)
  cxx="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang++"
  linker=(-static-libstdc++ -ldl -lm -Wl,-z,max-page-size=16384 -Wl,-z,relro,-z,now -s)
  out="$project/native/lib/arm64-v8a/libsynbios_cortex.so"
elif [[ $target == host ]]; then
  cxx=g++
  linker=(-ldl -lpthread -lm)
  out="$WORK/cortex-host"
else exit 1; fi
b="out-$target"
cmake -S llama.cpp-b6500 -B "$b" -G Ninja -DGGML_NATIVE=OFF -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF -DGGML_CPU_KLEIDIAI=OFF -DGGML_CCACHE=OFF -DCMAKE_BUILD_TYPE=Release -DBUILD_SHARED_LIBS=OFF -DLLAMA_CURL=OFF -DLLAMA_BUILD_COMMON=OFF -DLLAMA_BUILD_TESTS=OFF -DLLAMA_BUILD_EXAMPLES=OFF -DLLAMA_BUILD_TOOLS=OFF -DLLAMA_BUILD_SERVER=OFF "${config[@]}"
cmake --build "$b" --target llama -j "${JOBS:-4}"
"$cxx" -std=c++17 -fPIE -pie -O3 -Illama.cpp-b6500/include -Illama.cpp-b6500/ggml/include "$project/native/cortex.cpp" \
  -Wl,--start-group "$b/src/libllama.a" "$b"/ggml/src/libggml*.a -Wl,--end-group "${linker[@]}" -o "$out"
sha256sum "$out"
