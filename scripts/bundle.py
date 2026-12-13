"""Append pinned model assets before v2 signing. Stay within Android ZIP32 limits."""
import os, hashlib, shutil, sys, zipfile
from pathlib import Path

zipfile.ZIP64_LIMIT = (1 << 32) - 1
parts = 256 * 1024**2
weights = {
    'gemma3.gguf': (2489894016, '04a43a22e8d2003deda5acc262f68ec1005fa76c735a9962a8c77042a74a7d19'),
    'gemma3vision.gguf': (851251328, '731199e016ec5f227b8293fef839899472e0ee4c51adf5f9e5cb66f6558fa142'),
    'ses.onnx': (247289667, '35e02cb65cf5b3007d84c0d9e21f8f1d424430521a3f8328c2e8037a5c111eea'),
    'metin.onnx': (78259392, 'f89d8a62c4274788105badcdbecf170a2a91a308f4cf3774beff550b85c2548c'),
    'dfki.onnx': (63221984, '2a1eeca0c95bbd0b941544c78f2e70403c12498f6f19a6b61c3f95aa2fed8e25'),
}

def append(z, name, path):
    length, expected = weights[name]
    if path.stat().st_size != length:
        raise ValueError(name)
    digest = hashlib.sha256()
    with path.open('rb') as source:
        for i, start in enumerate(range(0, length, parts)):
            entry = zipfile.ZipInfo('assets/offline/' + name + '.' + str(i))
            pad = (-(z.fp.tell()+30+len(entry.filename))) % 4
            if pad:
                entry.extra = b'\xff\xff' + bytes([pad, 0]) + bytes(pad)
            remaining = min(length-start, parts)
            with z.open(entry, 'w') as out:
                while remaining:
                    data = source.read(min(remaining, 1024**2))
                    if not data:
                        raise EOFError(name)
                    out.write(data)
                    digest.update(data)
                    remaining -= len(data)
    if digest.hexdigest() != expected:
        raise ValueError('Wrong SHA-256 for ' + name)

if __name__ == '__main__':
    base, model, voice, dest = map(Path, sys.argv[1:])
    shutil.copyfile(base, dest)
    with zipfile.ZipFile(dest, 'a', allowZip64=False) as apk:
        append(apk, 'gemma3.gguf', model)
        append(apk, 'gemma3vision.gguf', model.parent/'gemma3vision.gguf')
        append(apk, 'dfki.onnx', voice)
        append(apk, 'metin.onnx', Path(os.environ['SESLEN_DIR'])/'metin.onnx')
        append(apk, 'ses.onnx', Path(os.environ['SESLEN_DIR'])/'ses.onnx')
