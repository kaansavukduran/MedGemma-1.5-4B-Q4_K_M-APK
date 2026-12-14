#!/usr/bin/env bash
# Public download regression check. No credentials or GitHub session required.
set -euo pipefail
file=Saglik-Dostum-0.20.0-beta.14-arm64-v8a.apk
for host in saglik-dostum-apk.pages.dev saglik-dostum-indir.kaan-savukduran.workers.dev; do
  page=$(curl -q -fsS "https://$host/")
  grep -Fq "href=\"/indir\" download=\"$file\"" <<<"$page"
  test "$(curl -q -fsS -r 0-3 "https://$host/indir" | od -An -tx1 | tr -d ' \n')" = 504b0304
done
url="https://saglik-dostum-apk.pages.dev/indir"
expected=79577549f96c729cc98c0979599f914e9581dec24f9907f0bba73e543f56dc4d
headers="$(curl -q -fsSI "$url" | tr -d '\r')"
grep -Fqi "Content-Disposition: attachment; filename=\"$file\"" <<<"$headers"
grep -Fqi 'Content-Length: 3973060516' <<<"$headers"
grep -Fqi 'Content-Type: application/vnd.android.package-archive' <<<"$headers"
test "$(curl -q -fsS -r 3973060508-3973060515 "$url" | od -An -tx1 | tr -d ' \n')" = 000000b0cfec0000
if [[ "${1:-}" == "--full" ]]; then
  test "$(curl -q -fsS "$url" | sha256sum | cut -d' ' -f1)" = "$expected"
fi
echo 'OK'
