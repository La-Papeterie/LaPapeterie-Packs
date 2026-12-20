"""Inventaire des blocs des mods La Papeterie : forme des modèles et état dans le pack. Usage : python tools/inventaire_blocs.py"""
import json, os, re, glob, collections
PACK = r"build\La Papeterie - Réaliste 512x512\assets"
roots = {}
for repo in glob.glob("../Repos/LaPapeterie-*-main"):
    for base in ("src/main/resources/assets", "fabric/src/main/resources/assets", "src/generated/resources/assets"):
        for ns in glob.glob(repo + "/" + base + "/*"):
            if os.path.isdir(ns + "/blockstates"):
                roots.setdefault(os.path.basename(ns), [repo.split("LaPapeterie-")[1][:-5], []])[1].append(ns)
def find(ns, rel):
    for d in [PACK + "/" + ns] + roots.get(ns, [None, []])[1]:
        p = d + "/" + rel
        if os.path.exists(p): return p
def models(o):
    if isinstance(o, dict):
        if "model" in o and isinstance(o["model"], str): yield o["model"]
        for v in o.values(): yield from models(v)
    elif isinstance(o, list):
        for v in o: yield from models(v)
def shape(ref, depth=0):
    ns, p = ref.split(":") if ":" in ref else ("minecraft", ref)
    if ns == "minecraft":
        return "cube" if re.search(r"cube|block/block$|leaves", p) else "vanilla " + p.split("/")[-1]
    f = find(ns, "models/%s.json" % p)
    if not f or depth > 6: return "modèle absent"
    m = json.load(open(f, encoding="utf-8-sig"))
    if "loader" in m: return "loader " + m["loader"].split(":")[-1]
    if "elements" in m:
        e = m["elements"]
        if len(e) == 1 and e[0]["from"] == [0, 0, 0] and e[0]["to"] == [16, 16, 16]: return "cube"
        return "JSON %d él." % len(e)
    if "parent" in m: return shape(m["parent"], depth + 1)
    return "vide (code)"
tot = collections.defaultdict(lambda: collections.defaultdict(list))
for ns, (mod, dirs) in sorted(roots.items()):
    seen = set()
    for d in dirs:
        for f in sorted(glob.glob(d + "/blockstates/*.json")):
            name = os.path.basename(f)[:-5]
            if name in seen: continue
            seen.add(name)
            ms = list(dict.fromkeys(models(json.load(open(f, encoding="utf-8-sig")))))
            s = sorted({shape(x) for x in ms}) or ["vide (code)"]
            s0 = shape(ms[0]) if ms else ""
            k = "cube" if s == ["cube"] or all(x.startswith("cube") for x in s) else "vide (code)" if s == ["vide (code)"] else "JSON" if any(x.startswith("JSON") for x in s) else s[0]
            tot[mod][k].append((name, s0))
os.makedirs("pilote-autres", exist_ok=True)
out = ["# Inventaire des blocs", ""]
for mod, kinds in sorted(tot.items()):
    n = sum(map(len, kinds.values()))
    out.append("## %s (%d blocs)" % (mod, n))
    for k, l in sorted(kinds.items()):
        out.append("- **%s** (%d) : %s" % (k, len(l), ", ".join(x[0] for x in l) if len(l) <= 40 else ", ".join(x[0] for x in l[:12]) + "…"))
    print(mod, n, {k: len(v) for k, v in kinds.items()})
open("pilote-autres/inventaire_blocs.md", "w", encoding="utf-8").write("\n".join(out) + "\n")
for mod, kinds in sorted(tot.items()):
    if "JSON" in kinds:
        print(mod, " ".join("%s:%s" % (a, "".join(c for c in b if c.isdigit()) or "?") for a, b in kinds["JSON"]))
