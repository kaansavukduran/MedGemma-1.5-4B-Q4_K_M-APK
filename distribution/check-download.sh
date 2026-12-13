#!/usr/bin/env bash
# Public download regression check. No credentials or GitHub session required.
set -euo pipefail
file=Saglik-Dostum-0.19.1-beta.13-arm64-v8a.apk
for host in saglik-dostum-apk.pages.dev saglik-dostum-indir.kaan-savukduran.workers.dev; do
  page=$(curl -q -fsS "https://$host/")
  grep -Fq "href=\"/indir\" download=\"$file\"" <<<"$page"
  test "$(curl -q -fsS -r 0-3 "https://$host/indir" | od -An -tx1 | tr -d ' \n')" = 504b0304
done
url="https://saglik-dostum-apk.pages.dev/indir"
expected=543fa87901bdd4ee4fa40e7f44f92408738dce0322fdae2458870eb2f9ab31f0
headers="$(curl -q -fsSI "$url" | tr -d '\r')"
grep -Fqi "Content-Disposition: attachment; filename=\"$file\"" <<<"$headers"
grep -Fqi 'Content-Length: 3973044132' <<<"$headers"
grep -Fqi 'Content-Type: application/vnd.android.package-archive' <<<"$headers"
test "$(curl -q -fsS -r 3973044124-3973044131 "$url" | od -An -tx1 | tr -d ' \n')" = 00000070cfec0000
if [[ "${1:-}" == "--full" ]]; then
  test "$(curl -q -fsS "$url" | sha256sum | cut -d' ' -f1)" = "$expected"
fi
echo 'OK'
