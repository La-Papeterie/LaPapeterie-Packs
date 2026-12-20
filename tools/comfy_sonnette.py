"""Métal brossé de la sonnette (ComfyUI local) -> source/comfy_tissus/inox.png, lu par tools/SonnetteGen.java."""
import json, os, shutil, time, urllib.request
HOST = "http://127.0.0.1:8188"
OUT = os.path.expandvars(r"%LOCALAPPDATA%\Comfy-Desktop\ComfyUI-Installs\ComfyUI\ComfyUI\output")
g = json.load(open("tools/comfy_tissus_api.json", encoding="utf-8"))
g["459:474"]["inputs"]["on_false"] = ("Macro photograph of vertically brushed stainless steel plate, seen straight on, completely flat, "
    "even soft studio light, fine crisp brush lines, filling the whole frame, no objects, no text, no screws.")
g["459:458"]["inputs"]["seed"] = 3001
g["461"]["inputs"]["filename_prefix"] = "rt_inox"
req = urllib.request.Request(HOST + "/prompt", json.dumps({"prompt": g}).encode(), {"Content-Type": "application/json"})
pid = json.load(urllib.request.urlopen(req))["prompt_id"]
for _ in range(900):
    time.sleep(2)
    h = json.load(urllib.request.urlopen(HOST + "/history/" + pid))
    if pid in h:
        o = h[pid]["outputs"]["461"]["images"][0]
        os.makedirs("source/comfy_tissus", exist_ok=True)
        shutil.copy(os.path.join(OUT, o["subfolder"], o["filename"]), "source/comfy_tissus/inox.png")
        break
else:
    raise SystemExit("délai dépassé")
