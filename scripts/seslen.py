"""Prepare Seslen assets with Python 3.11 + NumPy. Pass the ONNX directory."""
import json, sys, subprocess, hashlib
from pathlib import Path
import numpy as np
folder = Path(sys.argv[1])
folder.mkdir(exist_ok=True, parents=True)
target = Path("app/src/main/assets/seslen")
target.mkdir(exist_ok=True)
url = "https://huggingface.co/seslen-tr/seslen-tts/resolve/1fcd8654817378f99ebcb79ca79e6187ea06404f/"
for file, digest in {
    "metin.onnx":"f89d8a62c4274788105badcdbecf170a2a91a308f4cf3774beff550b85c2548c",
    "ses.onnx":"35e02cb65cf5b3007d84c0d9e21f8f1d424430521a3f8328c2e8037a5c111eea",
    "semboller.json":"97dd4e1809503a998803d05ce54fa1fbec94a6d16b41e2f328213778902c2544",
    "stiller.npz":"67ec8b23ffa928ae00ad4f60356f5f1657411da7424b07b485b7d92f7c78ea45"
}.items():
    f = folder/file
    if not f.exists():
        subprocess.run(['curl','-fsSL','--retry','4',url+file,'-o',str(f)],check=True)
    with f.open("rb") as src:
        if hashlib.file_digest(src,"sha256").hexdigest()!=digest: raise ValueError(file)
symbols = json.loads((folder/"semboller.json").read_text())
(target/"symbols.tsv").write_text("".join(f"{k}\t{v}\n" for k,v in symbols.items()))
styles = np.load(folder/"stiller.npz")
for voice in ("ege","serdar","ayse"):
    styles[voice+"/notr"].astype(">f4").tofile(target/(voice+".dat"))
