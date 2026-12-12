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


function landing(method) {
  const html = `<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="theme-color" content="#15161b">
<title>Sağlık Dostum • Android için indir</title>
<style>
*{box-sizing:border-box}
body{margin:0;font:18px/1.45 system-ui,sans-serif;color:#f7f7fa;background:#15161b;min-height:100svh;display:grid;place-items:center}
main{width:min(100%,490px);padding:34px 23px}
header{display:flex;gap:13px;align-items:center}
svg{flex:none}
h1{font-size:clamp(24px,7vw,34px);letter-spacing:-.7px;margin:0;line-height:1.2}
p{margin:16px 0;color:#d0d1d8}
.small{font-size:16px;color:#c6c7d0}
a,button{font:inherit;text-decoration:none;cursor:pointer;display:flex;align-items:center;justify-content:center;text-align:center;gap:9px;border-radius:14px;min-height:58px;width:100%;padding:13px 10px;background:transparent;color:#fafafa;border:1px solid #737581;font-weight:650}
a:focus-visible,button:focus-visible{outline:3px solid white;outline-offset:4px}
#apk{margin-top:23px;background:#ff8147;color:#231309;border:0;font-size:23px;min-height:74px}
#apk:active{background:#fa996f}
#help{margin:18px 0 0;border-top:1px solid #444652;padding-top:18px;font-size:17px}
#msg{margin:12px 0 0;color:#ffd5bd}
#msg:empty{display:none}
input{width:100%;padding:12px;margin-top:14px;font-size:16px}
[hidden]{display:none}
</style>
</head>
<body>
<main>
<header>
<svg width="46" height="46" viewBox="0 0 48 48" aria-hidden="true"><path fill="#ff8147" d="M24 44C20 39 2 27 2 15A12 12 0 0 1 24 9A12 12 0 0 1 46 15C46 27 28 39 24 44Z"/><path fill="none" stroke="#15161b" stroke-width="3.1" stroke-linecap="round" d="M12 18v3m6-8v13m6-10v16m6-20v14m6-9v4"/></svg>
<h1>Sağlık Dostum</h1>
</header>
<p>MedGemma ve Türkçe erkek sesi tek dosyada. Kurulumdan sonra internet gerekmez.</p>
<a id="apk" href="/indir" download="${file}"><svg width="25" height="25" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3v12m-5-5 5 5 5-5M4 16v4h16v-4"/></svg>APK’yı indir</a>
<p class="small">Android · 2,75 GB · Beta 3<br>İndirmeden önce 9 GB boş alan ayırın.</p>
<p id="msg" role="status"></p>
<div id="help"><strong>İndirme başlamadı mı?</strong>
<p>Bağlantıyı kopyalayın. Chrome’u açıp adres çubuğuna yapıştırın ve Git’e dokunun.</p>
<button id="copy" type="button" hidden>İndirme bağlantısını kopyala</button>
<input id="url" readonly aria-label="İndirme bağlantısı" hidden>
</div>
<p class="small">Dosya inince İndirilenler’den açıp Yükle’ye dokunun. İlk açılışta koşulları inceleyin ve mikrofon iznini verin.</p>
<p class="small">Yalnızca genel bilgi içindir. Yanıtlar hatalı olabilir. Acil durumda 112’yi arayın.</p>
</main>
<script>
const apk=document.getElementById('apk'), msg=document.getElementById('msg'), copy=document.getElementById('copy'), url=document.getElementById('url');
copy.hidden=false;
url.value=apk.href;
copy.onclick=async()=>{
  try {
    await navigator.clipboard.writeText(url.value);
    copy.textContent='Kopyalandı. Chrome’a yapıştırın.';
  } catch {
    url.hidden=false;
    url.focus();
    url.select();
    copy.textContent='Adresi basılı tutup kopyalayın';
  }
};
apk.addEventListener('click',()=>{
  msg.textContent='Tarayıcı onay isterse İndir’e dokunun. İlerlemeyi İndirilenler bölümünden takip edebilirsiniz.';
});
</script>
</body>
</html>`;
  return new Response(method === "HEAD" ? null : html, {headers:{
    "Content-Type":"text/html; charset=utf-8", "Cache-Control":"no-store",
    "Content-Security-Policy":"default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'",
    "Referrer-Policy":"no-referrer", "X-Content-Type-Options":"nosniff"
  }});
}

export default {
  async fetch(request, env, ctx) {
    const path = new URL(request.url).pathname;
    if (!["GET", "HEAD"].includes(request.method))
      return new Response(null, { status: 405, headers: {Allow: "GET, HEAD"} });
    if (path === "/") return landing(request.method);
    if (path !== "/indir" && path !== "/" + file) return new Response(null, { status: 404 });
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
