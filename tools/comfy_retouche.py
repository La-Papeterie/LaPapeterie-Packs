"""Retouche photoréaliste des textures du pack par ComfyUI local (Qwen Image Edit 2.1, gratuit).
Usage (depuis Packs/) : python tools/comfy_retouche.py <mod> [regex]   -> retouche + planche avant/après.
Les originaux sont sauvegardés dans pilote-autres/avant_comfy/<mod>/ : on repart toujours d'eux."""
import json, os, re, shutil, subprocess, sys, time, urllib.request

HOST = "http://127.0.0.1:8188"
COMFY = os.path.expandvars(r"%LOCALAPPDATA%\Comfy-Desktop\ComfyUI-Installs\ComfyUI\ComfyUI")
JDK = r"C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot\bin"
PACK = r"build\La Papeterie - Réaliste 512x512\assets"
CLS = "tools/out_retouche"
PROMPT = ("Turn this flat game texture into a photorealistic texture of the same real object, seen perfectly straight on: "
          "{mat}, fine surface detail, soft even studio light. Keep exactly the same layout, shapes, positions, colours "
          "and framing, filling the whole square, no perspective, no added objects, no background.")
MAT = "real materials, painted metal, glass, plastic"
# Règles par mod : tools/comfy_regles/<mod>.json, liste de {"re", "mat", "tile", "chroma", "keep", "skip"}.
def rules(mod):
    f = "tools/comfy_regles/%s.json" % mod
    return json.load(open(f, encoding="utf-8")) if os.path.exists(f) else []

def java(*args):
    subprocess.run([os.path.join(JDK, "java"), "-cp", CLS, "Retouche", *args], check=True)

def run(src, prompt, name):
    g = json.load(open("tools/comfy_retouche_api.json", encoding="utf-8"))
    g.pop("472", None)
    java("prep", src, os.path.join(COMFY, "input", name + ".png"))
    g["470"]["inputs"]["image"] = g["475"]["inputs"]["image"] = name + ".png"
    g["459:484"]["inputs"]["on_false"] = prompt
    g["461"]["inputs"]["filename_prefix"] = name
    req = urllib.request.Request(HOST + "/prompt", json.dumps({"prompt": g}).encode(), {"Content-Type": "application/json"})
    pid = json.load(urllib.request.urlopen(req))["prompt_id"]
    for _ in range(600):
        time.sleep(1)
        h = json.load(urllib.request.urlopen(HOST + "/history/" + pid))
        if pid in h:
            out = h[pid]["outputs"]["461"]["images"][0]
            return os.path.join(COMFY, "output", out["subfolder"], out["filename"])
    raise RuntimeError("délai dépassé : " + name)

def main():
    mod, flt = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else ""
    subprocess.run([os.path.join(JDK, "javac"), "-encoding", "UTF-8", "-d", CLS, "tools/Retouche.java"], check=True)
    cur = os.path.join(PACK, mod, "textures")
    bak = os.path.join("pilote-autres", "avant_comfy", mod)
    if not os.path.isdir(bak):
        shutil.copytree(cur, bak)
    rl, pairs = rules(mod), []
    for root, _, files in os.walk(bak):
        for f in sorted(files):
            if not f.endswith(".png"):
                continue
            src = os.path.join(root, f)
            rel = os.path.relpath(src, bak).replace("\\", "/")
            r = next((r for r in rl if re.search(r["re"], rel)), {})
            if r.get("skip"):
                shutil.copy(src, os.path.join(cur, rel))
                continue
            if os.path.exists(os.path.join(cur, rel) + ".mcmeta") or "__rv" in rel:
                continue
            dst = os.path.join(cur, rel)
            name = "rt_%s_%s" % (mod, rel[:-4].replace("/", "_"))
            if re.search(flt, rel):
                ai = run(src, PROMPT.format(mat=r.get("mat", MAT)), name)
                java("post", src, ai, dst, ("t" if r.get("tile") else "-") + ("c" if r.get("chroma") else ""), r.get("keep", ""))
                print(rel, flush=True)
            pairs.append("%s|%s|%s" % (src, dst, rel))
    os.makedirs("pilote-autres/planches", exist_ok=True)
    lst = "pilote-autres/avant_comfy/%s.txt" % mod
    open(lst, "w").write("\n".join(pairs))
    java("planche", "pilote-autres/planches/%s_comfy.png" % mod, lst)
    print("planche ok", len(pairs))

main()
