#!/usr/bin/env bash
# Rebuild the pinned inference worker and compatibility CLI from the source root.
set -euo pipefail
: "${WORK:?Use an absolute external dependency and build directory}"
target=${1:-arm64-v8a}
case "$target" in
  host) exec bash native/build-cortex.sh host ;;
  arm64-v8a) triple=aarch64-linux-android ;;
  x86_64) triple=x86_64-linux-android ;;
  *) echo "Choose arm64-v8a, x86_64 or host" >&2; exit 2 ;;
esac
: "${NDK:?Set NDK to the extracted Linux Android NDK r27c}"
mkdir -p "$WORK"
out="$PWD/native/lib/$target"
mkdir -p "$out"
sourcecpp="$PWD/native/cortex.cpp"
cd "$WORK"
if [[ ! -f b6500.tar.gz ]]; then
  curl -fsSL https://codeload.github.com/ggml-org/llama.cpp/tar.gz/refs/tags/b6500 -o b6500.tar.gz
fi
echo 'f2a188b194f25178460eecda7a7619b34d0b53421588faa2e6f0287a96674f28  b6500.tar.gz' | sha256sum -c -
[[ -d llama.cpp-b6500 ]] || tar -xzf b6500.tar.gz
b="android-$target"
bin="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
cmake -S llama.cpp-b6500 -B "$b" -G Ninja \
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI="$target" -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static \
  -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON -DCMAKE_BUILD_TYPE=Release \
  -DGGML_NATIVE=OFF -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF -DGGML_CPU_KLEIDIAI=OFF \
  -DGGML_CCACHE=OFF -DBUILD_SHARED_LIBS=OFF -DLLAMA_CURL=OFF -DLLAMA_BUILD_TESTS=OFF \
  -DLLAMA_BUILD_EXAMPLES=OFF -DLLAMA_BUILD_SERVER=OFF -DGGML_AVX=OFF -DGGML_AVX2=OFF \
  -DGGML_FMA=OFF -DGGML_F16C=OFF -DGGML_BMI2=OFF
cmake --build "$b" --target llama-cli -j "${JOBS:-4}"
"$bin/llvm-strip" -o "$out/libsynbios_llama.so" "$b/bin/llama-cli"
"$bin/${triple}26-clang++" -std=c++17 -fPIE -pie -O3 -Illama.cpp-b6500/include \
  -Illama.cpp-b6500/ggml/include "$sourcecpp" -Wl,--start-group "$b/src/libllama.a" \
  "$b"/ggml/src/libggml*.a -Wl,--end-group -static-libstdc++ -ldl -lm \
  -Wl,-z,max-page-size=16384 -Wl,-z,relro,-z,now -s -o "$out/libsynbios_cortex.so"
sha256sum "$out"/*.so
