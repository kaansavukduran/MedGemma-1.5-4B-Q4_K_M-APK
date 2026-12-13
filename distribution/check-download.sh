#!/usr/bin/env bash
# Public download regression check. No credentials or GitHub session required.
set -euo pipefail
file=Saglik-Dostum-0.17.0-beta.10-arm64-v8a.apk
for host in saglik-dostum-apk.pages.dev saglik-dostum-indir.kaan-savukduran.workers.dev; do
  page=$(curl -q -fsS "https://$host/")
  grep -Fq "href=\"/indir\" download=\"$file\"" <<<"$page"
  test "$(curl -q -fsS -r 0-3 "https://$host/indir" | od -An -tx1 | tr -d ' \n')" = 504b0304
done
url="https://saglik-dostum-apk.pages.dev/indir"
expected=7ae493699646eb0a61a44d2b90a12b5db776aa7d198ad2a47cf9e93c98385888
headers="$(curl -q -fsSI "$url" | tr -d '\r')"
grep -Fqi "Content-Disposition: attachment; filename=\"$file\"" <<<"$headers"
grep -Fqi 'Content-Length: 3969936090' <<<"$headers"
grep -Fqi 'Content-Type: application/vnd.android.package-archive' <<<"$headers"
test "$(curl -q -fsS -r 3969936082-3969936089 "$url" | od -An -tx1 | tr -d ' \n')" = 00000030a0ec0000
if [[ "${1:-}" == "--full" ]]; then
  test "$(curl -q -fsS "$url" | sha256sum | cut -d' ' -f1)" = "$expected"
fi
echo 'OK'
