#!/usr/bin/env bash
# Public download regression check. No credentials or GitHub session required.
set -euo pipefail
file=Saglik-Dostum-0.13.0-beta.6-arm64-v8a.apk
for host in saglik-dostum-apk.pages.dev saglik-dostum-indir.kaan-savukduran.workers.dev; do
  page=$(curl -q -fsS "https://$host/")
  grep -Fq "href=\"/indir\" download=\"$file\"" <<<"$page"
  test "$(curl -q -fsS -r 0-3 "https://$host/indir" | od -An -tx1 | tr -d ' \n')" = 504b0304
done
url="https://saglik-dostum-apk.pages.dev/indir"
expected=4b4008e870f6a9f3562f38d8b0f5155a7b70d90e91a69340ebdb7aad39f45740
headers="$(curl -q -fsSI "$url" | tr -d '\r')"
grep -Fqi "Content-Disposition: attachment; filename=\"$file\"" <<<"$headers"
grep -Fqi 'Content-Length: 1909213638' <<<"$headers"
grep -Fqi 'Content-Type: application/vnd.android.package-archive' <<<"$headers"
test "$(curl -q -fsS -r 1909213630-1909213637 "$url" | od -An -tx1 | tr -d ' \n')" = 00000010cc710000
if [[ "${1:-}" == "--full" ]]; then
  test "$(curl -q -fsS "$url" | sha256sum | cut -d' ' -f1)" = "$expected"
fi
echo 'OK'
