#!/usr/bin/env bash
# Run from repository root. Requires CMake, Ninja, Android NDK r27c and sha256sum.
set -euo pipefail
cd "$(dirname "$0")/.."
root="$PWD"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/workspace/work/sdk}}"
ndk="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-$sdk/ndk/27.2.12479018}}"
if [[ -d /workspace/work/buildtools/bin ]]; then
  export PATH="/workspace/work/buildtools/bin:$PATH"
  export PYTHONPATH="/workspace/work/buildtools${PYTHONPATH:+:$PYTHONPATH}"
fi
[[ -f "$ndk/build/cmake/android.toolchain.cmake" ]] || { echo "Missing NDK at $ndk" >&2; exit 1; }
cache="$root/app/build/asr-download"
build="$root/app/build/asr-arm64"
assets="$root/app/src/main/assets"
dest="$root/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$cache" "$build" "$assets/licenses" "$dest"
verified() {
  local file="$1" digest="$2" url="$3"
  if [[ ! -f "$file" ]] || ! echo "$digest  $file" | sha256sum -c --status; then
    curl -fLSs --retry 3 --connect-timeout 30 "$url" -o "$file.part"
    echo "$digest  $file.part" | sha256sum -c
    mv "$file.part" "$file"
  fi
}
version=1.8.2
archive="$cache/whisper-$version.tar.gz"
src="$cache/whisper.cpp-$version"
verified "$archive" bcee25589bb8052d9e155369f6759a05729a2022d2a8085c1aa4345108523077 \
    "https://codeload.github.com/ggml-org/whisper.cpp/tar.gz/refs/tags/v$version"
if [[ ! -f "$src/.extracted" || "$archive" -nt "$src/.extracted" ]]; then
    tar -xzf "$archive" -C "$cache"
    touch "$src/.extracted"
fi
cp "$src/LICENSE" "$assets/licenses/whisper.cpp.txt"
verified "$assets/licenses/openai-whisper.txt" b5d65a59060e68c4ff940e1eddfa6f94b2d68fdf58ed7f4dd57721c997e35e9d \
    'https://raw.githubusercontent.com/openai/whisper/main/LICENSE'
verified "$assets/ggml-base.bin" 60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe \
    'https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin'
cmake -S app/src/main/cpp/asr -B "$build" -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 \
    -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON -DANDROID_STL=c++_static \
    -DCMAKE_POLICY_VERSION_MINIMUM=3.5 -DCMAKE_BUILD_TYPE=Release \
    -DWHISPER_SOURCE="$src"
cmake --build "$build" --target sdasr --parallel 2
strip_tool="$(find "$ndk/toolchains/llvm/prebuilt" -name llvm-strip -print -quit)"
"$strip_tool" --strip-unneeded -o "$dest/libsdasr.so" "$build/libsdasr.so"
