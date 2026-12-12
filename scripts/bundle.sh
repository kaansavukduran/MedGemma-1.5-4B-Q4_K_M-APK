#!/usr/bin/env bash
set -euo pipefail
: "${SD_PASSWORD:?}" "${SD_KEYSTORE:?}" "${ANDROID_HOME:?}"
tmp=$(mktemp -d)
trap 'rm -f "$tmp/unsigned.apk"; rmdir "$tmp"' EXIT
python3 scripts/bundle.py "$1" "$2" "$3" "$tmp/unsigned.apk"
export JAVA_TOOL_OPTIONS="-Xmx2400m"
"$ANDROID_HOME/build-tools/35.0.0/apksigner" sign --ks "$SD_KEYSTORE" --ks-key-alias saglikdostum --ks-pass env:SD_PASSWORD --key-pass env:SD_PASSWORD --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled false --v4-signing-enabled false --min-sdk-version 28 --out "$4" "$tmp/unsigned.apk"
