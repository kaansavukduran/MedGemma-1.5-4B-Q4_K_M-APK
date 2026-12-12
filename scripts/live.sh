#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
cache=app/build/live
assets=app/src/main/assets
libs=app/src/main/jniLibs/arm64-v8a
mkdir -p "$cache" "$libs"
fetch() {
    if ! echo "$2  $1" | sha256sum --status -c; then
        curl -fLsS --retry 3 "$3" -o "$1"
        echo "$2  $1" | sha256sum -c
    fi
}
fetch "$cache/vosk.aar" ab2f8b91ac8051561aa325546b35fed9a68b36b8121bac5c6fb927525c4adfad https://repo.maven.apache.org/maven2/com/alphacephei/vosk-android/0.3.75/vosk-android-0.3.75.aar
fetch "$assets/live-tr.zip" 8c8d07cec1bce31add14967c16891c84152cdf76d391e33c08278119b9ea96e5 https://alphacephei.com/vosk/models/vosk-model-small-tr-0.3.zip
unzip -p "$cache/vosk.aar" jni/arm64-v8a/libvosk.so > "$libs/libvosk.so"
ndk="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/27.2.12479018}"
"$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android28-clang" -shared -O2 -fPIC -Wl,-z,max-page-size=16384 -Wl,--no-undefined app/src/main/cpp/live/captions.c -L"$libs" -lvosk -o "$libs/libcaptions.so"
