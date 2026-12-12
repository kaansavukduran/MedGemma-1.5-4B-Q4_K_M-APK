"""Append pinned model assets before v2 signing. Stay within Android ZIP32 limits."""
import hashlib, shutil, sys, zipfile
from pathlib import Path

zipfile.ZIP64_LIMIT = (1 << 32) - 1
parts = 128 * 1024**2
weights = {
    'medgemma.gguf': (2489894976, 'b31becdf4f39561800505514cce67681604fe449d04dd35c8c92fd7848c6d7bd'),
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
        append(apk, 'medgemma.gguf', model)
        append(apk, 'dfki.onnx', voice)
