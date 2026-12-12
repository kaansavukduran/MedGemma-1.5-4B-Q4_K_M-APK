#!/usr/bin/env bash
# Build a local Turkish voice. No network requests are made by the application.
set -euo pipefail
cd "$(dirname "$0")/.."
ndk=${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-${ANDROID_HOME:?}/ndk/27.2.12479018}}
build="$PWD/app/build/voice"
assets="$PWD/app/src/main/assets/voice"
jni="$PWD/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$build/src" "$assets" "$jni"
fetch() {
  if ! echo "$1  $2" | sha256sum --check --status 2>/dev/null; then
    curl --retry 3 --fail --location --silent --show-error "$3" -o "$2.tmp"
    echo "$1  $2.tmp" | sha256sum --check
    mv "$2.tmp" "$2"
  fi
}
revision=212928b394a96e8fd2096616bfd54e17845c48f6
fetch 1f201cabc73e569a7cb434d40d3b30980f923010f8ecd4d1c4ae94691ac2888a "$build/source.tar.gz" \
  "https://codeload.github.com/espeak-ng/espeak-ng/tar.gz/$revision"
tar xzf "$build/source.tar.gz" -C "$build/src" --strip-components=1
# espeak probes for Sonic and otherwise downloads it even when disabled. Disable
# the probe too. The synchronous engine writes PCM without device or async I/O.
common=(-G Ninja -DCMAKE_BUILD_TYPE=Release -DUSE_ASYNC=OFF -DUSE_MBROLA=OFF
  -DUSE_KLATT=OFF -DUSE_SPEECHPLAYER=OFF -DUSE_LIBPCAUDIO=OFF -DUSE_LIBSONIC=OFF
  -DSONIC_LIB=unused -DSONIC_INC=unused -DENABLE_TESTS=OFF)
cmake -S "$build/src" -B "$build/host" "${common[@]}"
cmake --build "$build/host" --parallel 2 --target espeak-ng-data/tr_dict espeak-ng-data/en_dict
for file in intonations phontab phondata phonindex tr_dict en_dict lang/trk/tr lang/gmw/en voices/!v/m3; do
  install -Dm644 "$build/host/espeak-ng-data/$file" "$assets/espeak-ng-data/$file"
done
# Install a compact mapping from Unicode IPA tokens to numeric model inputs.
# The user-selected optional model itself is never downloaded or distributed.
fetch 78a1d043af1f005527a76cccdde27bd628264db66069f179631288cfc7c92094 "$build/config.json" \
  https://huggingface.co/rhasspy/piper-voices/raw/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx.json
python3 - "$build/config.json" > "$assets/ipa.tsv" <<'PY'
import json, sys
mapping = json.load(open(sys.argv[1], encoding="utf-8"))["phoneme_id_map"]
for key, (value,) in mapping.items():
    assert len(key) <= 2 and not any(c in key for c in "\t\n\r")
    print(f"{key}\t{value}")
PY
cmake -S app/src/main/cpp/voice -B "$build/android" "${common[@]}" \
  -DESPEAK_ROOT="$build/src" -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static \
  -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON
cmake --build "$build/android" --parallel 2 --target sdvoice
install -m644 "$build/android/libsdvoice.so" "$jni/libsdvoice.so"
