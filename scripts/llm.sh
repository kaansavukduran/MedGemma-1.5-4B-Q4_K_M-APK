#!/usr/bin/env bash
# Build the CPU-only Android library with a pinned llama.cpp release (b8500).
set -euo pipefail
cd "$(dirname "$0")/.."
ndk="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/workspace/work/sdk}}/ndk/27.2.12479018}}"
if [[ -d /workspace/work/buildtools/bin ]]; then
    export PATH="/workspace/work/buildtools/bin:$PATH"
    export PYTHONPATH="/workspace/work/buildtools${PYTHONPATH:+:$PYTHONPATH}"
fi
[[ -f "$ndk/build/cmake/android.toolchain.cmake" ]] || { echo "Missing NDK at $ndk" >&2; exit 1; }
root="$PWD/app/build/engine"
revision=342d6125bcda31f8bbda5df4a74afcf4b2d8c681
checksum=318b07b0667594706c2043d6c5b0c0bd31a11948662ca6652a5d33c99d0b991d
mkdir -p "$root" app/src/main/assets/licenses app/src/main/jniLibs/arm64-v8a
if [[ ! -f "$root/llm.tar.gz" ]] || ! echo "$checksum  $root/llm.tar.gz" | sha256sum -c --status; then
    curl --retry 3 --connect-timeout 30 -fsSL "https://codeload.github.com/ggml-org/llama.cpp/tar.gz/$revision" -o "$root/llm.tar.gz"
fi
echo "$checksum  $root/llm.tar.gz" | sha256sum -c -
src="$root/llama-$revision"
if [[ ! -f "$src/.unpacked" ]]; then
    mkdir -p "$src"
    tar -xzf "$root/llm.tar.gz" --strip-components=1 -C "$src"
    touch "$src/.unpacked"
fi
cp "$src/LICENSE" app/src/main/assets/licenses/llama.txt
cmake -S app/src/main/cpp/llm -B "$root/build" -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 \
    -DANDROID_STL=c++_static -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON \
    -DCMAKE_BUILD_TYPE=Release -DLLAMA_SOURCE_DIR="$src"
cmake --build "$root/build" --target sdllm --parallel "${LLM_JOBS:-3}"
"$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded \
    "$root/build/libsdllm.so" -o app/src/main/jniLibs/arm64-v8a/libsdllm.so
