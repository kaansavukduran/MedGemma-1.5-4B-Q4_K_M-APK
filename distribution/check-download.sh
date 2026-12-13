#!/usr/bin/env bash
# Public download regression check. No credentials or GitHub session required.
set -euo pipefail
file=Saglik-Dostum-0.15.0-beta.8-arm64-v8a.apk
for host in saglik-dostum-apk.pages.dev saglik-dostum-indir.kaan-savukduran.workers.dev; do
  page=$(curl -q -fsS "https://$host/")
  grep -Fq "href=\"/indir\" download=\"$file\"" <<<"$page"
  test "$(curl -q -fsS -r 0-3 "https://$host/indir" | od -An -tx1 | tr -d ' \n')" = 504b0304
done
url="https://saglik-dostum-apk.pages.dev/indir"
expected=1f81fe79cba12235fff061cef8b38b8788bdeea9c961d4dc8ab7b11839cc5943
headers="$(curl -q -fsSI "$url" | tr -d '\r')"
grep -Fqi "Content-Disposition: attachment; filename=\"$file\"" <<<"$headers"
grep -Fqi 'Content-Length: 3110349218' <<<"$headers"
grep -Fqi 'Content-Type: application/vnd.android.package-archive' <<<"$headers"
test "$(curl -q -fsS -r 3110349210-3110349217 "$url" | od -An -tx1 | tr -d ' \n')" = 000000f063b90000
if [[ "${1:-}" == "--full" ]]; then
  test "$(curl -q -fsS "$url" | sha256sum | cut -d' ' -f1)" = "$expected"
fi
echo 'OK'
