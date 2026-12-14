// An Android browser gets one APK even though the release host limits each asset to 2 GiB.
function release(version, part, hash) {
  return {
    file: "Saglik-Dostum-" + version + "-arm64-v8a.apk",
    origin: "https://github.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/releases/download/v" + version + "/origin-",
    part, size: part * 2, etag: '"' + hash + '"'
  };
}
const legacy = release("0.10.0-beta.3", 1372980344, "a0e4827f8b5818967f27a2795c5a89637c36eec0fe13de6de548dd9949c50efb");
const previous = release("0.11.0-beta.4", 1396323587, "a2402b1c4c53019939d83b558e575c9ce51cb3bd95c76df5fd05a73e3d531f31");

const beta5 = release("0.12.0-beta.5", 1559133733, "a00633c645de2bd58259239bc79f74af3ee6561695f99f9d97874b7b471db704");

// Beta 6 fits in one release asset. Keep the older two-part download links valid.
const beta6 = release("0.13.1-beta.6", 1909213638, "5df3daf3c7031eb838f62357ebd8e12b44101fbcbb5dd1a806157ce68f8deaff");
beta6.size = beta6.part;
beta6.origin = beta6.origin.replace(/origin-$/, beta6.file);

const beta7 = release("0.14.0-beta.7", 2577832846, "0673b2f4506d1c456434db554b460b402ab66daea847083d6dc8f7da282e41ea");
beta7.size = beta7.part;

const beta8 = release("0.15.0-beta.8", 3110349218, "1f81fe79cba12235fff061cef8b38b8788bdeea9c961d4dc8ab7b11839cc5943");
beta8.size = beta8.part;

const beta81 = release("0.15.1-beta.8", 3110365602, "59c0b07c72916eca8545d5d310bf3d9f54fcaf83e33cc97158592e144ae2b516");
beta81.size = beta81.part;

const beta9 = release("0.16.1-beta.9", 3637869122, "e353757e7811548f0ba298db7a3f11cd4ffcc6b0e234dc1478c4ffca59184219");
beta9.size = beta9.part;

const beta10 = release("0.17.0-beta.10", 3969936090, "7ae493699646eb0a61a44d2b90a12b5db776aa7d198ad2a47cf9e93c98385888");
beta10.size = beta10.part;

const beta11 = release("0.18.0-beta.11", 3969932022, "e62db94a645f950f6b012d7440260111c7d3e358f002e3d1af5c8b8fd6c545a4");
beta11.size = beta11.part;

const beta12 = release("0.19.0-beta.12", 3969981174, "97704cdfb405a77255ddde8a58b682b9b72de459fb503f7a695dcb3dc1ac45c4");
beta12.size = beta12.part;

const beta13 = release("0.19.1-beta.13", 3973044132, "543fa87901bdd4ee4fa40e7f44f92408738dce0322fdae2458870eb2f9ab31f0");
beta13.size = beta13.part;

const current = release("0.20.0-beta.14", 3973060516, "79577549f96c729cc98c0979599f914e9581dec24f9907f0bba73e543f56dc4d");
current.size = current.part;

function bounds(header, size) {
  const match = /^bytes=(\d*)-(\d*)$/.exec(header);
  if (!match || !(match[1] || match[2])) return null;
  const start = match[1] ? Number(match[1]) : Math.max(0, size - Number(match[2]));
  const end = match[1] && match[2] ? Math.min(size - 1, Number(match[2])) : size - 1;
  return start <= end ? [start, end] : null;
}

async function source({origin, part, size}, index, start, end) {
  const range = start !== 0 || end !== part - 1;
  const headers = { "Accept-Encoding": "identity", "User-Agent": "Saglik-Dostum-Downloads/1.0" };
  if (range) headers.Range = "bytes=" + start + "-" + end;
  const r = await fetch(size === part ? origin : origin + index, { headers, redirect: "follow", cache: "no-store" });
  if (r.status !== (range ? 206 : 200) ||
      Number(r.headers.get("Content-Length")) !== end - start + 1 ||
      (range && r.headers.get("Content-Range") !== "bytes " + start + "-" + end + "/" + part)) {
    await r.body?.cancel();
    throw new Error("Incomplete origin response");
  }
  return r.body;
}


function landing(method, file) {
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
summary{cursor:pointer;font-weight:650;padding:12px 0;color:#ffab80}
audio{display:block;width:100%;margin:4px 0 14px}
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
<p><b>Gemma 3 4B IT</b> ile internetsiz sohbet edin, fotoğrafları karşılaştırın ve belgeleri özetleyin. Konuşurken <b>Dur</b> ile gönderin, <b>İptal</b> ile kaydı silin. Model ve Türkçe sesler tek pakette. Sohbetlerinizi korumak için uygulamayı kaldırmadan güncelleyin.</p>
<a id="apk" href="/indir" download="${file}"><svg width="25" height="25" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3v12m-5-5 5 5 5-5M4 16v4h16v-4"/></svg>APK’yı indir</a>
<p class="small">Android · 3,97 GB · Beta 14<br>İndirmeden önce 14 GB boş alan önerilir.</p><p class="small"><a style="display:inline;color:inherit;text-decoration:underline;padding:0;border:0" href="https://gemma.ai/resources/terms">Google Gemma koşulları</a> ve bölüm 3.2 geçerlidir.</p>
<p id="msg" role="status"></p>
<details><summary>Yeni yapay sesleri dinle</summary>
<div>Ege<audio aria-label="Ege" preload="none" controls src="https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/v0.12.0-beta.5/docs/audio/ege.mp3"></audio></div>
<div>Serdar<audio aria-label="Serdar" preload="none" controls src="https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/v0.12.0-beta.5/docs/audio/serdar.mp3"></audio></div>
<div>Ayşe<audio aria-label="Ayşe" preload="none" controls src="https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/v0.12.0-beta.5/docs/audio/ayse.mp3"></audio></div>
<p class="small">Seslen örnekleri · CC BY-SA 4.0. Uygulamaya dahil olan bu sesler internetsiz çalışır.</p></details>
<div id="help"><strong>İndirme başlamadı mı?</strong>
<p>Bağlantıyı kopyalayın. Chrome’u açıp adres çubuğuna yapıştırın ve Git’e dokunun.</p>
<button id="copy" type="button" hidden>İndirme bağlantısını kopyala</button>
<input id="url" readonly aria-label="İndirme bağlantısı" hidden>
</div>
<p class="small">Önceki sürümü kaldırmayın. İndirilenler’den APK’yı açıp Güncelle’ye dokunun. İlk kez kuruyorsanız Yükle’yi seçin. Qwen3.5 2B ve Türkçe sesler pakete dahildir.</p>
<p class="small">Yanıtlar hatalı olabilir. Önemli bilgileri kontrol edin.</p>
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
    "Content-Security-Policy":"default-src 'none'; media-src https://raw.githubusercontent.com; script-src 'unsafe-inline'; style-src 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'",
    "Referrer-Policy":"no-referrer", "X-Content-Type-Options":"nosniff"
  }});
}


// Stream exact slices of pinned public files from scripts/restore.py. Inline only
// tiny ZIP entry headers to keep redirects and subrequests below Worker limits.
const sources = {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "qwen35": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/Qwen3.5-2B-Q4_K_M.gguf", 1280835840], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/0e7afa92635e0f490f0d73a8de241454c6e09ec34a85242ef8c2ce7ec730acb4/signed/base", 91655290]};
const segments = [["base", 53526192, 0], ["whisper", 147951465, 0], ["base", 38105679, 53526192], ["qwen35", 134217728, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQCyB4W/AAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMTXZAgAEAA=="], ["qwen35", 134217728, 134217728], ["base", 64, "UEsDBBQAAAAAAAAAIQCo75luAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMjXZAgAEAA=="], ["qwen35", 134217728, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQDA/ogMAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMzXZAgAEAA=="], ["qwen35", 134217728, 402653184], ["base", 64, "UEsDBBQAAAAAAAAAIQBLXlOtAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNDXZAgAEAA=="], ["qwen35", 134217728, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQBxMPMWAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNTXZAgAEAA=="], ["qwen35", 134217728, 671088640], ["base", 64, "UEsDBBQAAAAAAAAAIQCtOn/cAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNjXZAgAEAA=="], ["qwen35", 134217728, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQCCwAy5AAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNzXZAgAEAA=="], ["qwen35", 134217728, 939524096], ["base", 64, "UEsDBBQAAAAAAAAAIQBZnWOkAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuODXZAgAEAA=="], ["qwen35", 134217728, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQDq3KWWAAFYBAABWAQcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuOTXZAgAEAA=="], ["qwen35", 72876288, 1207959552], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN09StAAAACAAAAAgZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 134217728, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBs/vCGQ1e9BkNXvQYZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMTXZBQAEAAAAAA=="], ["ses", 113071939, 134217728], ["base", 22587, 91632703]];
beta6.manifest = {sources,segments};
beta7.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "qwen35": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/Qwen3.5-2B-Q4_K_M.gguf", 1280835840], "mmproj": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/mmproj-F16.gguf", 668227264], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/82a442e7c0c0e4a812544a554e1ea22ee6a7ecfd345436a1eb5160dd81ab6f79/signed/base", 92047234]}, segments: [["base", 53919424, 0], ["whisper", 147951465, 0], ["base", 38106179, 53919424], ["qwen35", 134217728, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQCyB4W/AAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMTXZAgAEAA=="], ["qwen35", 134217728, 134217728], ["base", 64, "UEsDBBQAAAAAAAAAIQCo75luAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMjXZAgAEAA=="], ["qwen35", 134217728, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQDA/ogMAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMzXZAgAEAA=="], ["qwen35", 134217728, 402653184], ["base", 64, "UEsDBBQAAAAAAAAAIQBLXlOtAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNDXZAgAEAA=="], ["qwen35", 134217728, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQBxMPMWAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNTXZAgAEAA=="], ["qwen35", 134217728, 671088640], ["base", 64, "UEsDBBQAAAAAAAAAIQCtOn/cAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNjXZAgAEAA=="], ["qwen35", 134217728, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQCCwAy5AAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNzXZAgAEAA=="], ["qwen35", 134217728, 939524096], ["base", 64, "UEsDBBQAAAAAAAAAIQBZnWOkAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuODXZAgAEAA=="], ["qwen35", 134217728, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQDq3KWWAAFYBAABWAQcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuOTXZAgAEAA=="], ["qwen35", 72876288, 1207959552], ["base", 64, "UEsDBBQAAAAAAAAAIQCIm5SQAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMDXZAgAEAA=="], ["mmproj", 134217728, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBJxbT3AAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMTXZAgAEAA=="], ["mmproj", 134217728, 134217728], ["base", 64, "UEsDBBQAAAAAAAAAIQD3b5XZAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMjXZAgAEAA=="], ["mmproj", 134217728, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBBsRwPAAAACAAAAAgcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMzXZAgAEAA=="], ["mmproj", 134217728, 402653184], ["base", 64, "UEsDBBQAAAAAAAAAIQCQbcrpwFbUB8BW1AccAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuNDXZAgAEAA=="], ["mmproj", 131356352, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN09StAAAACAAAAAgZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 134217728, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBs/vCGQ1e9BkNXvQYZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMTXZBQAEAAAAAA=="], ["ses", 113071939, 134217728], ["base", 20479, 92026755]]};
beta8.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "fast": ["https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF/resolve/6ab461498e2023f6e3c1baea90a8f0fe38ab64d0/Qwen3.5-0.8B-Q4_K_M.gguf", 532517120], "qwen35": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/Qwen3.5-2B-Q4_K_M.gguf", 1280835840], "mmproj": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/mmproj-F16.gguf", 668227264], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/037ffa9cbabaf5bd9cf939ef9bcff2ebb82a5a1be131db32fcf9be8eb9827762/signed/base", 92046486]}, segments: [["base", 53919444, 0], ["whisper", 147951465, 0], ["base", 38106179, 53919444], ["fast", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQCCo3giAJG9DwCRvQ8aAAgAYXNzZXRzL29mZmxpbmUvZmFzdC5nZ3VmLjE12QQABAAAAA=="], ["fast", 264081664, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQAh03TGAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMDXZAgAEAA=="], ["qwen35", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQD08nEjAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMTXZAgAEAA=="], ["qwen35", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBnbmD6AAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMjXZAgAEAA=="], ["qwen35", 268435456, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQDGikYMAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMzXZAgAEAA=="], ["qwen35", 268435456, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDShKWFAAFYDAABWAwcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNDXZAgAEAA=="], ["qwen35", 207094016, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQCnDae9AAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMDXZAgAEAA=="], ["mmproj", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQAeXoVOAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMTXZAgAEAA=="], ["mmproj", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQCQbcrpwFbUB8BW1AccAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMjXZAgAEAA=="], ["mmproj", 131356352, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 20095, 92026391]]};
beta81.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "fast": ["https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF/resolve/6ab461498e2023f6e3c1baea90a8f0fe38ab64d0/Qwen3.5-0.8B-Q4_K_M.gguf", 532517120], "qwen35": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/Qwen3.5-2B-Q4_K_M.gguf", 1280835840], "mmproj": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/mmproj-F16.gguf", 668227264], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/35d1df70cf6dba7cdea9438333c1945acaff1d5f6899285964129f402c8e1435/signed/base", 92062870]}, segments: [["base", 53935828, 0], ["whisper", 147951465, 0], ["base", 38106179, 53935828], ["fast", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQCCo3giAJG9DwCRvQ8aAAgAYXNzZXRzL29mZmxpbmUvZmFzdC5nZ3VmLjE12QQABAAAAA=="], ["fast", 264081664, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQAh03TGAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMDXZAgAEAA=="], ["qwen35", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQD08nEjAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMTXZAgAEAA=="], ["qwen35", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBnbmD6AAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMjXZAgAEAA=="], ["qwen35", 268435456, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQDGikYMAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMzXZAgAEAA=="], ["qwen35", 268435456, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDShKWFAAFYDAABWAwcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNDXZAgAEAA=="], ["qwen35", 207094016, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQCnDae9AAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMDXZAgAEAA=="], ["mmproj", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQAeXoVOAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMTXZAgAEAA=="], ["mmproj", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQCQbcrpwFbUB8BW1AccAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMjXZAgAEAA=="], ["mmproj", 131356352, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 20095, 92042775]]};
beta9.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "huihui": ["https://huggingface.co/mradermacher/Huihui-Qwen3.5-0.8B-abliterated-GGUF/resolve/a8afb4737641a05ee0d02b0cef43ac3b6404db28/Huihui-Qwen3.5-0.8B-abliterated.Q4_K_M.gguf", 527503840], "fast": ["https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF/resolve/6ab461498e2023f6e3c1baea90a8f0fe38ab64d0/Qwen3.5-0.8B-Q4_K_M.gguf", 532517120], "qwen35": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/Qwen3.5-2B-Q4_K_M.gguf", 1280835840], "mmproj": ["https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/mmproj-F16.gguf", 668227264], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/b535d50231c061f2b54dcfddc54c58cc117411891a4bfc255ae41c182d0105b7/signed/base", 92062550]}, segments: [["base", 53935896, 0], ["whisper", 147951465, 0], ["base", 38106179, 53935896], ["huihui", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBk0dAz4BFxD+ARcQ8cAAYAYXNzZXRzL29mZmxpbmUvaHVpaHVpLmdndWYuMTXZAgAEAA=="], ["huihui", 259068384, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBLYhCQAAAAEAAAABAaAAgAYXNzZXRzL29mZmxpbmUvZmFzdC5nZ3VmLjA12QQABAAAAA=="], ["fast", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQCCo3giAJG9DwCRvQ8aAAgAYXNzZXRzL29mZmxpbmUvZmFzdC5nZ3VmLjE12QQABAAAAA=="], ["fast", 264081664, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQAh03TGAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMDXZAgAEAA=="], ["qwen35", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQD08nEjAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMTXZAgAEAA=="], ["qwen35", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBnbmD6AAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMjXZAgAEAA=="], ["qwen35", 268435456, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQDGikYMAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuMzXZAgAEAA=="], ["qwen35", 268435456, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDShKWFAAFYDAABWAwcAAYAYXNzZXRzL29mZmxpbmUvcXdlbjM1LmdndWYuNDXZAgAEAA=="], ["qwen35", 207094016, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQCnDae9AAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMDXZAgAEAA=="], ["mmproj", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQAeXoVOAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMTXZAgAEAA=="], ["mmproj", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQCQbcrpwFbUB8BW1AccAAYAYXNzZXRzL29mZmxpbmUvbW1wcm9qLmdndWYuMjXZAgAEAA=="], ["mmproj", 131356352, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 19579, 92042971]]};
beta10.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "medgemma": ["https://huggingface.co/unsloth/medgemma-1.5-4b-it-GGUF/resolve/3855f948626b7ae42bccd082757f15078c53e758/medgemma-1.5-4b-it-Q4_K_M.gguf", 2489894976], "medvision": ["https://huggingface.co/unsloth/medgemma-1.5-4b-it-GGUF/resolve/3855f948626b7ae42bccd082757f15078c53e758/mmproj-F16.gguf", 851252224], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/76536d14bb16190ce86065ea51a48ea0e6e1691afcfcbd322e30db5e1cbad44d/signed/base", 92066382]}, segments: [["base", 53936112, 0], ["whisper", 147951465, 0], ["base", 38106187, 53936112], ["medgemma", 268435456, 0], ["base", 68, "UEsDBBQAAAAAAAAAIQAKcu2xAAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi4xNdkEAAQAAAA="], ["medgemma", 268435456, 268435456], ["base", 68, "UEsDBBQAAAAAAAAAIQC7HE28AAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi4yNdkEAAQAAAA="], ["medgemma", 268435456, 536870912], ["base", 68, "UEsDBBQAAAAAAAAAIQDYmHDeAAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi4zNdkEAAQAAAA="], ["medgemma", 268435456, 805306368], ["base", 68, "UEsDBBQAAAAAAAAAIQB9r2/8AAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi40NdkEAAQAAAA="], ["medgemma", 268435456, 1073741824], ["base", 68, "UEsDBBQAAAAAAAAAIQCHnPIBAAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi41NdkEAAQAAAA="], ["medgemma", 268435456, 1342177280], ["base", 68, "UEsDBBQAAAAAAAAAIQDJia0AAAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi42NdkEAAQAAAA="], ["medgemma", 268435456, 1610612736], ["base", 68, "UEsDBBQAAAAAAAAAIQA16qApAAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi43NdkEAAQAAAA="], ["medgemma", 268435456, 1879048192], ["base", 68, "UEsDBBQAAAAAAAAAIQAVeuQ6AAAAEAAAABAeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi44NdkEAAQAAAA="], ["medgemma", 268435456, 2147483648], ["base", 68, "UEsDBBQAAAAAAAAAIQDtbKQTQMhoBEDIaAQeAAgAYXNzZXRzL29mZmxpbmUvbWVkZ2VtbWEuZ2d1Zi45NdkEAAQAAAA="], ["medgemma", 73975872, 2415919104], ["base", 68, "UEsDBBQAAAAAAAAAIQDJSZhIAAAAEAAAABAfAAcAYXNzZXRzL29mZmxpbmUvbWVkdmlzaW9uLmdndWYuMDXZAwAEAAA="], ["medvision", 268435456, 0], ["base", 68, "UEsDBBQAAAAAAAAAIQCWlcAEAAAAEAAAABAfAAcAYXNzZXRzL29mZmxpbmUvbWVkdmlzaW9uLmdndWYuMTXZAwAEAAA="], ["medvision", 268435456, 268435456], ["base", 68, "UEsDBBQAAAAAAAAAIQCfsrB4AAAAEAAAABAfAAcAYXNzZXRzL29mZmxpbmUvbWVkdmlzaW9uLmdndWYuMjXZAwAEAAA="], ["medvision", 268435456, 536870912], ["base", 68, "UEsDBBQAAAAAAAAAIQAaG7dzABS9AgAUvQIfAAcAYXNzZXRzL29mZmxpbmUvbWVkdmlzaW9uLmdndWYuMzXZAwAEAAA="], ["medvision", 45945856, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 23007, 92043375]]};
beta11.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "gemma3": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/gemma-3-4b-it-Q4_K_M.gguf", 2489894016], "gemma3vision": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/mmproj-F16.gguf", 851251328], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/35e51f958e0a746ad1e14e9228c35c3b2c629619bb0814d4dd46900c7b4db535/signed/base", 92064170]}, segments: [["base", 53936068, 0], ["whisper", 147951465, 0], ["base", 38105215, 53936068], ["gemma3", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQAKEp2iAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMTXZAgAEAA=="], ["gemma3", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBP5iTyAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMjXZAgAEAA=="], ["gemma3", 268435456, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQAaFrOzAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMzXZAgAEAA=="], ["gemma3", 268435456, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQBcxorkAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNDXZAgAEAA=="], ["gemma3", 268435456, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQCZWaeGAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNTXZAgAEAA=="], ["gemma3", 268435456, 1342177280], ["base", 64, "UEsDBBQAAAAAAAAAIQAEFzxtAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNjXZAgAEAA=="], ["gemma3", 268435456, 1610612736], ["base", 64, "UEsDBBQAAAAAAAAAIQDZG5FTAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNzXZAgAEAA=="], ["gemma3", 268435456, 1879048192], ["base", 64, "UEsDBBQAAAAAAAAAIQBBBJfqAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuODXZAgAEAA=="], ["gemma3", 268435456, 2147483648], ["base", 64, "UEsDBBQAAAAAAAAAIQDfGtKfgMRoBIDEaAQcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuOTXZAgAEAA=="], ["gemma3", 73974912, 2415919104], ["base", 72, "UEsDBBQAAAAAAAAAIQA95TvRAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMDXZBAAEAAAA"], ["gemma3vision", 268435456, 0], ["base", 72, "UEsDBBQAAAAAAAAAIQCEZRuMAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMTXZBAAEAAAA"], ["gemma3vision", 268435456, 268435456], ["base", 72, "UEsDBBQAAAAAAAAAIQAE03tdAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMjXZBAAEAAAA"], ["gemma3vision", 268435456, 536870912], ["base", 72, "UEsDBBQAAAAAAAAAIQDNeZ/agBC9AoAQvQIiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMzXZBAAEAAAA"], ["gemma3vision", 45944960, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 21831, 92042339]]};
beta12.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "gemma3": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/gemma-3-4b-it-Q4_K_M.gguf", 2489894016], "gemma3vision": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/mmproj-F16.gguf", 851251328], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/494ce811f32127f6cd9281ded2ae12515a9b0a795795535eaf2639ea704c8d5e/signed/base", 92113322]}, segments: [["base", 53985220, 0], ["whisper", 147951465, 0], ["base", 38105215, 53985220], ["gemma3", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQAKEp2iAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMTXZAgAEAA=="], ["gemma3", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBP5iTyAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMjXZAgAEAA=="], ["gemma3", 268435456, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQAaFrOzAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMzXZAgAEAA=="], ["gemma3", 268435456, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQBcxorkAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNDXZAgAEAA=="], ["gemma3", 268435456, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQCZWaeGAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNTXZAgAEAA=="], ["gemma3", 268435456, 1342177280], ["base", 64, "UEsDBBQAAAAAAAAAIQAEFzxtAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNjXZAgAEAA=="], ["gemma3", 268435456, 1610612736], ["base", 64, "UEsDBBQAAAAAAAAAIQDZG5FTAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNzXZAgAEAA=="], ["gemma3", 268435456, 1879048192], ["base", 64, "UEsDBBQAAAAAAAAAIQBBBJfqAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuODXZAgAEAA=="], ["gemma3", 268435456, 2147483648], ["base", 64, "UEsDBBQAAAAAAAAAIQDfGtKfgMRoBIDEaAQcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuOTXZAgAEAA=="], ["gemma3", 73974912, 2415919104], ["base", 72, "UEsDBBQAAAAAAAAAIQA95TvRAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMDXZBAAEAAAA"], ["gemma3vision", 268435456, 0], ["base", 72, "UEsDBBQAAAAAAAAAIQCEZRuMAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMTXZBAAEAAAA"], ["gemma3vision", 268435456, 268435456], ["base", 72, "UEsDBBQAAAAAAAAAIQAE03tdAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMjXZBAAEAAAA"], ["gemma3vision", 268435456, 536870912], ["base", 72, "UEsDBBQAAAAAAAAAIQDNeZ/agBC9AoAQvQIiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMzXZBAAEAAAA"], ["gemma3vision", 45944960, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 21831, 92091491]]};
beta13.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "gemma3": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/gemma-3-4b-it-Q4_K_M.gguf", 2489894016], "gemma3vision": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/mmproj-F16.gguf", 851251328], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/af603d64bd9888287e516d74f2303a49d52e8dedfaf65d68eb69163af831c909/signed/base", 95176280]}, segments: [["base", 57038960, 0], ["whisper", 147951465, 0], ["base", 38105215, 57038960], ["gemma3", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQAKEp2iAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMTXZAgAEAA=="], ["gemma3", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBP5iTyAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMjXZAgAEAA=="], ["gemma3", 268435456, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQAaFrOzAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMzXZAgAEAA=="], ["gemma3", 268435456, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQBcxorkAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNDXZAgAEAA=="], ["gemma3", 268435456, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQCZWaeGAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNTXZAgAEAA=="], ["gemma3", 268435456, 1342177280], ["base", 64, "UEsDBBQAAAAAAAAAIQAEFzxtAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNjXZAgAEAA=="], ["gemma3", 268435456, 1610612736], ["base", 64, "UEsDBBQAAAAAAAAAIQDZG5FTAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNzXZAgAEAA=="], ["gemma3", 268435456, 1879048192], ["base", 64, "UEsDBBQAAAAAAAAAIQBBBJfqAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuODXZAgAEAA=="], ["gemma3", 268435456, 2147483648], ["base", 64, "UEsDBBQAAAAAAAAAIQDfGtKfgMRoBIDEaAQcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuOTXZAgAEAA=="], ["gemma3", 73974912, 2415919104], ["base", 72, "UEsDBBQAAAAAAAAAIQA95TvRAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMDXZBAAEAAAA"], ["gemma3vision", 268435456, 0], ["base", 72, "UEsDBBQAAAAAAAAAIQCEZRuMAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMTXZBAAEAAAA"], ["gemma3vision", 268435456, 268435456], ["base", 72, "UEsDBBQAAAAAAAAAIQAE03tdAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMjXZBAAEAAAA"], ["gemma3vision", 268435456, 536870912], ["base", 72, "UEsDBBQAAAAAAAAAIQDNeZ/agBC9AoAQvQIiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMzXZBAAEAAAA"], ["gemma3vision", 45944960, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 31049, 95145231]]};
current.manifest = {sources: {"whisper": ["https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", 147951465], "gemma3": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/gemma-3-4b-it-Q4_K_M.gguf", 2489894016], "gemma3vision": ["https://huggingface.co/unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/mmproj-F16.gguf", 851251328], "dfki": ["https://huggingface.co/rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", 63221984], "metin": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx", 78259392], "ses": ["https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx", 247289667], "base": ["https://raw.githubusercontent.com/kaansavukduran/MedGemma-1.5-4B-Q4_K_M-APK/6a00b9b8c6b51170113d504bacb5fa06e041b8ef5a19b0818108d342dd71ccd8/signed/base", 95192664]}, segments: [["base", 57055344, 0], ["whisper", 147951465, 0], ["base", 38105215, 57055344], ["gemma3", 268435456, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQAKEp2iAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMTXZAgAEAA=="], ["gemma3", 268435456, 268435456], ["base", 64, "UEsDBBQAAAAAAAAAIQBP5iTyAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMjXZAgAEAA=="], ["gemma3", 268435456, 536870912], ["base", 64, "UEsDBBQAAAAAAAAAIQAaFrOzAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuMzXZAgAEAA=="], ["gemma3", 268435456, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQBcxorkAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNDXZAgAEAA=="], ["gemma3", 268435456, 1073741824], ["base", 64, "UEsDBBQAAAAAAAAAIQCZWaeGAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNTXZAgAEAA=="], ["gemma3", 268435456, 1342177280], ["base", 64, "UEsDBBQAAAAAAAAAIQAEFzxtAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNjXZAgAEAA=="], ["gemma3", 268435456, 1610612736], ["base", 64, "UEsDBBQAAAAAAAAAIQDZG5FTAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuNzXZAgAEAA=="], ["gemma3", 268435456, 1879048192], ["base", 64, "UEsDBBQAAAAAAAAAIQBBBJfqAAAAEAAAABAcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuODXZAgAEAA=="], ["gemma3", 268435456, 2147483648], ["base", 64, "UEsDBBQAAAAAAAAAIQDfGtKfgMRoBIDEaAQcAAYAYXNzZXRzL29mZmxpbmUvZ2VtbWEzLmdndWYuOTXZAgAEAA=="], ["gemma3", 73974912, 2415919104], ["base", 72, "UEsDBBQAAAAAAAAAIQA95TvRAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMDXZBAAEAAAA"], ["gemma3vision", 268435456, 0], ["base", 72, "UEsDBBQAAAAAAAAAIQCEZRuMAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMTXZBAAEAAAA"], ["gemma3vision", 268435456, 268435456], ["base", 72, "UEsDBBQAAAAAAAAAIQAE03tdAAAAEAAAABAiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMjXZBAAEAAAA"], ["gemma3vision", 268435456, 536870912], ["base", 72, "UEsDBBQAAAAAAAAAIQDNeZ/agBC9AoAQvQIiAAgAYXNzZXRzL29mZmxpbmUvZ2VtbWEzdmlzaW9uLmdndWYuMzXZBAAEAAAA"], ["gemma3vision", 45944960, 805306368], ["base", 64, "UEsDBBQAAAAAAAAAIQDsO3mZ4LDEA+CwxAMaAAgAYXNzZXRzL29mZmxpbmUvZGZraS5vbm54LjA12QQABAAAAA=="], ["dfki", 63221984, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQDpKROawCSqBMAkqgQbAAcAYXNzZXRzL29mZmxpbmUvbWV0aW4ub25ueC4wNdkDAAQAAA=="], ["metin", 78259392, 0], ["base", 64, "UEsDBBQAAAAAAAAAIQBN/C4VQ1e9DkNXvQ4ZAAkAYXNzZXRzL29mZmxpbmUvc2VzLm9ubnguMDXZBQAEAAAAAA=="], ["ses", 247289667, 0], ["base", 31049, 95161615]]};
async function transfer(first,last,writable,{sources,segments}) {
  let cursor=0;
  for(const [key,length,offset] of segments) {
    const start=Math.max(0,first-cursor), finish=Math.min(length-1,last-cursor);
    cursor+=length;
    if(start>finish)continue;
    if(typeof offset==="string") {
      const bytes=Uint8Array.from(atob(offset),c=>c.charCodeAt(0));
      const writer=writable.getWriter();
      try { await writer.write(bytes.slice(start,finish+1)); }
      finally { writer.releaseLock(); }
    } else {
      const [url,total]=sources[key];
      const stream=await source({origin:url,size:total,part:total},0,offset+start,offset+finish);
      await stream.pipeTo(writable,{preventClose:true});
    }
  }
  await writable.close();
}

export default {
  async fetch(request, env, ctx) {
    const path = new URL(request.url).pathname;
    if (!["GET", "HEAD"].includes(request.method))
      return new Response(null, { status: 405, headers: {Allow: "GET, HEAD"} });
    if (path === "/") return landing(request.method, current.file);
    const target = [legacy,previous,beta5,beta6,beta7,beta8,beta81,beta9,beta10,beta11,beta12,beta13,current].find(item => path === "/" + item.file) || current;
    const {file, size, part, etag} = target;
    if (path !== "/indir" && path !== "/" + file) return new Response(null, { status: 404 });
    const ifRange = request.headers.get("If-Range");
    const range = (!ifRange || ifRange === etag) && request.headers.get("Range");
    const segment = range ? bounds(range, size) : [0, size - 1];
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
    if (target.manifest) {
      const {readable,writable}=new FixedLengthStream(length);
      ctx.waitUntil(transfer(first,last,writable,target.manifest).catch(()=>writable.abort().catch(()=>{})));
      return new Response(readable,init);
    }
    const i = Math.floor(first / part);
    const j = Math.floor(last / part);
    try {
      const data = await source(target, i, first % part, i === j ? last % part : part - 1);
      if (i === j) return new Response(data, init);
      const { readable, writable } = new FixedLengthStream(length);
      // Open the second connection only when needed. Keep bytes out of the JS heap.
      ctx.waitUntil((async () => {
        try {
          await data.pipeTo(writable, { preventClose: true });
          const next = await source(target, j, 0, last % part);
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
