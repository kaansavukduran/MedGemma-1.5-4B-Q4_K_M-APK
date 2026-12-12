// An Android browser gets one APK even though the release host limits each asset to 2 GiB.
const file = "Saglik-Dostum-0.10.0-beta.3-arm64-v8a.apk";
const origin = "https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/releases/download/v0.10.0-beta.3/origin-";
const part = 1372980344;
const size = 2 * part;
const etag = '"a0e4827f8b5818967f27a2795c5a89637c36eec0fe13de6de548dd9949c50efb"';

function bounds(header) {
  const match = /^bytes=(\d*)-(\d*)$/.exec(header);
  if (!match || !(match[1] || match[2])) return null;
  const start = match[1] ? Number(match[1]) : Math.max(0, size - Number(match[2]));
  const end = match[1] && match[2] ? Math.min(size - 1, Number(match[2])) : size - 1;
  return start <= end ? [start, end] : null;
}

async function source(index, start, end) {
  const range = start !== 0 || end !== part - 1;
  const headers = { "Accept-Encoding": "identity", "User-Agent": "Saglik-Dostum-Downloads/1.0" };
  if (range) headers.Range = "bytes=" + start + "-" + end;
  const r = await fetch(origin + index, { headers, redirect: "follow", cache: "no-store" });
  if (r.status !== (range ? 206 : 200) ||
      Number(r.headers.get("Content-Length")) !== end - start + 1 ||
      (range && r.headers.get("Content-Range") !== "bytes " + start + "-" + end + "/" + part)) {
    await r.body?.cancel();
    throw new Error("Incomplete origin response");
  }
  return r.body;
}

export default {
  async fetch(request, env, ctx) {
    const path = new URL(request.url).pathname;
    if (path !== "/" && path !== "/" + file) return new Response(null, { status: 404 });
    if (!["GET", "HEAD"].includes(request.method))
      return new Response(null, { status: 405, headers: {Allow: "GET, HEAD"} });
    const ifRange = request.headers.get("If-Range");
    const range = (!ifRange || ifRange === etag) && request.headers.get("Range");
    const segment = range ? bounds(range) : [0, size - 1];
    if (!segment) return new Response(null, { status: 416, headers: {"Content-Range": "bytes */" + size} });
    const [first, last] = segment;
    const length = last - first + 1;
    const headers = {
      "Accept-Ranges": "bytes", "Content-Length": String(length),
      "Content-Type": "application/vnd.android.package-archive",
      "Content-Disposition": 'attachment; filename="' + file + '"',
      "Cache-Control": "no-store, no-transform", "X-Content-Type-Options": "nosniff", ETag: etag
    };
    if (range) headers["Content-Range"] = "bytes " + first + "-" + last + "/" + size;
    const init = { headers, status: range ? 206 : 200 };
    if (request.method === "HEAD") return new Response(null, init);
    const i = Math.floor(first / part);
    const j = Math.floor(last / part);
    try {
      const data = await source(i, first % part, i === j ? last % part : part - 1);
      if (i === j) return new Response(data, init);
      const { readable, writable } = new FixedLengthStream(length);
      // Open the second connection only when needed. Keep bytes out of the JS heap.
      ctx.waitUntil((async () => {
        try {
          await data.pipeTo(writable, { preventClose: true });
          const next = await source(j, 0, last % part);
          await next.pipeTo(writable);
        } catch {
          await writable.abort().catch(() => {});
        }
      })());
      return new Response(readable, init);
    } catch {
      return new Response("İndirme başlatılamadı. Lütfen tekrar deneyin.", { status: 502 });
    }
  }
};
