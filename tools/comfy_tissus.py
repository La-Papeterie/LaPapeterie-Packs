"""Matières textiles neutres (ComfyUI local, Qwen Image 2.1) pour tools/VetementGen.java -> source/comfy_tissus/."""
import json, os, shutil, time, urllib.request
HOST = "http://127.0.0.1:8188"
OUT = os.path.expandvars(r"%LOCALAPPDATA%\Comfy-Desktop\ComfyUI-Installs\ComfyUI\ComfyUI\output")
P = "Top-down macro photograph of {}, neutral light grey, completely flat, even diffuse light, filling the whole frame, uniform seamless texture, no folds, no objects, no text."
M = {"jersey": "plain cotton jersey t-shirt fabric", "maille": "chunky knitted wool sweater fabric with vertical ribs",
     "molleton": "brushed cotton fleece sweatshirt fabric", "jean": "denim twill jeans fabric", "cuir": "fine grain leather",
     "toile": "cotton canvas fabric", "lin": "natural linen woven fabric", "popeline": "fine cotton poplin shirt fabric",
     "nylon": "ripstop nylon jacket fabric", "laine": "thick wool coat fabric", "paille": "woven straw hat material",
     "maillesport": "polyester sports mesh knit fabric", "pique": "cotton pique polo shirt fabric",
     "cheveux": "long straight human hair strands hanging vertically from top to bottom, silver grey hair, thousands of fine individual strands grouped in locks, soft glossy highlights, dense hair filling everything"}
os.makedirs("source/comfy_tissus", exist_ok=True)
for i, (name, desc) in enumerate(M.items()):
    dst = "source/comfy_tissus/%s.png" % name
    if os.path.exists(dst):
        continue
    g = json.load(open("tools/comfy_tissus_api.json", encoding="utf-8"))
    g["459:474"]["inputs"]["on_false"] = P.format(desc)
    g["459:458"]["inputs"]["seed"] = 2000 + i
    g["461"]["inputs"]["filename_prefix"] = "rt_tissu_" + name
    req = urllib.request.Request(HOST + "/prompt", json.dumps({"prompt": g}).encode(), {"Content-Type": "application/json"})
    pid = json.load(urllib.request.urlopen(req))["prompt_id"]
    while True:
        time.sleep(2)
        h = json.load(urllib.request.urlopen(HOST + "/history/" + pid))
        if pid in h:
            o = h[pid]["outputs"]["461"]["images"][0]
            shutil.copy(os.path.join(OUT, o["subfolder"], o["filename"]), dst)
            print(name, flush=True)
            break
