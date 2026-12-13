"""Rebuild a signed offline APK byte-for-byte for CI, keeping upstream weights out of git."""
from pathlib import Path
import hashlib, json, struct, subprocess, sys, zipfile

assets = {
    "huihui": ("mradermacher/Huihui-Qwen3.5-0.8B-abliterated-GGUF/resolve/a8afb4737641a05ee0d02b0cef43ac3b6404db28/Huihui-Qwen3.5-0.8B-abliterated.Q4_K_M.gguf","411e0f945a5d57c63f33bcb5bfa4d5c2711d1ce28cb7635201ac0c311a7dfdf0"),
    "fast": ("unsloth/Qwen3.5-0.8B-GGUF/resolve/6ab461498e2023f6e3c1baea90a8f0fe38ab64d0/Qwen3.5-0.8B-Q4_K_M.gguf","bd258782e35f7f458f8aced1adc053e6e92e89bc735ba3be89d38a06121dc517"),
    "mmproj": ("unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/mmproj-F16.gguf","7035e9cb8d7c6a9681d07eef9a364783e86ea4cd73faab2eabb4f43a101830c7"),
    "qwen35": ("unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/Qwen3.5-2B-Q4_K_M.gguf", "aaf42c8b7c3cab2bf3d69c355048d4a0ee9973d48f16c731c0520ee914699223"),
    "ses": ("seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/ses.onnx","35e02cb65cf5b3007d84c0d9e21f8f1d424430521a3f8328c2e8037a5c111eea"),
    "metin": ("seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/metin.onnx","f89d8a62c4274788105badcdbecf170a2a91a308f4cf3774beff550b85c2548c"),
    "whisper": ("ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-base.bin", "60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe"),
    "gemma3vision": ("unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/mmproj-F16.gguf", "731199e016ec5f227b8293fef839899472e0ee4c51adf5f9e5cb66f6558fa142"),
    "gemma3": ("unsloth/gemma-3-4b-it-GGUF/resolve/5a3566e716d80f709ed7b79817eaf7733d2a1fce/gemma-3-4b-it-Q4_K_M.gguf", "04a43a22e8d2003deda5acc262f68ec1005fa76c735a9962a8c77042a74a7d19"),
    "medvision": ("unsloth/medgemma-1.5-4b-it-GGUF/resolve/3855f948626b7ae42bccd082757f15078c53e758/mmproj-F16.gguf", "f45f0f750587494e8f976d952cb396dfaa3158662120e2f9c224fc11f3882c83"),
    "medgemma": ("unsloth/medgemma-1.5-4b-it-GGUF/resolve/3855f948626b7ae42bccd082757f15078c53e758/medgemma-1.5-4b-it-Q4_K_M.gguf", "b31becdf4f39561800505514cce67681604fe449d04dd35c8c92fd7848c6d7bd"),
    "dfki": ("rhasspy/piper-voices/resolve/787e2bde51f316fdd6727dbe37b765f37c766413/tr/tr_TR/dfki/medium/tr_TR-dfki-medium.onnx", "2a1eeca0c95bbd0b941544c78f2e70403c12498f6f19a6b61c3f95aa2fed8e25"),
}

def sha(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()

def stage(apk):
    layout = []
    with zipfile.ZipFile(apk) as z, apk.open('rb') as src, Path('signed/base').open('wb') as out:
        pos = 0
        for item in sorted(z.infolist(), key=lambda i:i.header_offset):
            if item.filename=='assets/ggml-base.bin':
                key='whisper'
            elif item.filename.startswith('assets/offline/'):
                key=item.filename.split('/')[-1].split('.')[0]
            else:
                continue
            assert key in assets and item.compress_type==zipfile.ZIP_STORED
            src.seek(item.header_offset+26)
            offset=item.header_offset+30+sum(struct.unpack('<HH',src.read(4)))
            src.seek(pos)
            out.write(src.read(offset-pos))
            layout.extend([['base',offset-pos],[key,item.file_size]])
            pos=offset+item.file_size
        src.seek(pos)
        layout.append(['base',out.write(src.read())])
    Path('signed/layout.json').write_text(json.dumps([layout,sha(apk)]))

def restore(apk):
    layout, expected=json.loads(Path('signed/layout.json').read_text())
    sources={'base':open('signed/base','rb')}
    for name,(url,digest) in assets.items():
        path=Path('signed',name)
        if name not in {row[0] for row in layout}: continue
        if not path.exists():
            subprocess.run(['curl','-fsSL','--retry','4','https://huggingface.co/'+url,'-o',str(path)],check=True)
        if sha(path)!=digest:
            raise ValueError(name)
        sources[name]=path.open('rb')
    with apk.open('wb') as out:
        for name,count in layout:
            while count:
                data=sources[name].read(min(count,1024**2))
                if not data:
                    raise EOFError(name)
                out.write(data)
                count-=len(data)
    if sha(apk)!=expected:
        raise ValueError('APK SHA-256 mismatch')
    print(expected,apk)

if __name__=='__main__':
    {'stage':stage,'restore':restore}[sys.argv[1]](Path(sys.argv[2]))
