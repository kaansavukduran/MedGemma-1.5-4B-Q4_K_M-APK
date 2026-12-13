#!/usr/bin/env bash
set -euo pipefail
apk=${1:-app/build/outputs/apk/release/app-release.apk}
tools="${ANDROID_HOME:?}/build-tools/35.0.0"
"$tools/apksigner" verify --verbose --print-certs "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"
"$tools/aapt" dump badging "$apk" | grep -E "^(package:|application-label:|launchable-activity:|native-code:)"
permissions=$("$tools/aapt" dump permissions "$apk")
echo "$permissions"
grep -q 'android.permission.RECORD_AUDIO' <<<"$permissions"
! grep -q 'android.permission.INTERNET' <<<"$permissions" || exit 1
python3 - "$apk" <<'PY'
import hashlib, sys, zipfile
sys.path.insert(0,'scripts')
from bundle import weights, parts
with zipfile.ZipFile(sys.argv[1]) as z:
    assert z.testzip() is None
    files = z.namelist()
    assert not any(name.startswith(('assets/offline/medgemma.', 'assets/offline/medvision.')) for name in files)
    for key in ('gemma3','gemma3vision'):
        with z.open('assets/offline/'+key+'.gguf.0') as src:
            header=src.read(4096)
            assert header.startswith(b'GGUF') and b'Gemma-3-4B-It' in header, key
    for lib in ['sdllm','sdasr','sdvoice','vosk','captions','onnxruntime','onnxruntime4j_jni']:
        assert 'lib/arm64-v8a/lib'+lib+'.so' in files, lib
    assert not any(x.endswith(('.jks','.keystore')) for x in files)
    for name,(length,digest) in weights.items():
        sha=hashlib.sha256()
        for i in range((length+parts-1)//parts):
            with z.open(f'assets/offline/{name}.{i}') as f:
                for piece in iter(lambda:f.read(1024*1024),b''):
                    sha.update(piece)
        assert sha.hexdigest()==digest,name
        print(name,digest)
    for asset in ['Notice.txt','licenses/gemma-terms.txt','licenses/gemma-policy.txt','licenses/qwen35.txt','licenses/dfki.txt','licenses/seslen.txt','seslen/ege.dat','seslen/serdar.dat','seslen/ayse.dat','seslen/symbols.tsv','voice/espeak-ng-data/tr_dict','voice/espeak-ng-data/voices/!v/m3','voice/ipa.tsv','licenses/llama.txt','licenses/voice.txt']:
        assert len(z.read('assets/'+asset))>0,asset
    assert hashlib.sha256(z.read('assets/live-tr.zip')).hexdigest()=='8c8d07cec1bce31add14967c16891c84152cdf76d391e33c08278119b9ea96e5'
    assert hashlib.sha256(z.read('assets/ggml-base.bin')).hexdigest()=='60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe'
PY
sha256sum "$apk"
