"""Modèles 3D du pack Réaliste : chargement fidèle des modèles JSON, aide à la construction, contrôle 1.20.1, planches."""
import copy, glob, json, math, os, subprocess

PACK = r"build\La Papeterie - Réaliste 512x512\assets"
JDK = r"C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot\bin"
MODS = {}
for base in ("src/main/resources/assets", "fabric/src/main/resources/assets"):
    for d in glob.glob("../Repos/LaPapeterie-*-main/%s/*" % base):
        MODS.setdefault(os.path.basename(d), []).append(d)
KEEP = ("render_type", "ambientocclusion", "gui_light")
DIRS = ("down", "up", "north", "south", "west", "east")

def split(ref):
    return ref.split(":", 1) if ":" in ref else ("minecraft", ref)

def find(ref, kind, ext, original=False):
    ns, p = split(ref)
    for d in ([] if original else [PACK + "/" + ns]) + MODS.get(ns, []):
        f = "%s/%s/%s.%s" % (d, kind, p, ext)
        if os.path.exists(f):
            return f

def cube(t):
    return [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"texture": t[d], "cullface": d} for d in DIRS}}]

def load(ref, original=True):
    """Modèle résolu (parents, textures, éléments, display). original=True : celui du mod, sans le pack."""
    ns, p = split(ref)
    if ns == "minecraft":
        name = p.split("/")[-1]
        if name == "orientable":
            return {"textures": {}, "elements": cube({d: "#front" if d == "north" else "#top" if d in ("up", "down") else "#side" for d in DIRS})}
        if name == "cube_all":
            return {"textures": {}, "elements": cube({d: "#all" for d in DIRS})}
        if name in ("cube_column", "cube_bottom_top"):
            return {"textures": {}, "elements": cube({d: "#top" if d == "up" else ("#bottom" if name == "cube_bottom_top" else "#end") if d == "down" else "#side" for d in DIRS})}
        if name == "block":
            return {"textures": {}}
        raise SystemExit("parent vanilla non géré : " + ref)
    f = find(ref, "models", "json", original)
    m = json.load(open(f, encoding="utf-8-sig"))
    if "parent" in m:
        up = load(m["parent"], original)
        m = {"textures": {**up.get("textures", {}), **m.get("textures", {})},
             "elements": m.get("elements", up.get("elements", [])),
             "display": {**up.get("display", {}), **m.get("display", {})}, "parent": m["parent"],
             **{k: x[k] for x in (up, m) for k in KEEP if k in x}}
    return m

def auto_uv(d, a, b):
    (x0, y0, z0), (x1, y1, z1) = a, b
    uv = {"down": [x0, 16 - z1, x1, 16 - z0], "up": [x0, z0, x1, z1], "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0],
          "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0]}[d]
    return uv

def texture(m, name):
    seen = 0
    while name.startswith("#") and seen < 10:
        name = m["textures"].get(name[1:], "?")
        seen += 1
    f = find(name, "textures", "png")
    if not f and name.startswith("minecraft:"):                 # textures vanilla extraites du jar du jeu, pour le rendu
        v = "tools/out_retouche/vanilla/assets/minecraft/textures/%s.png" % split(name)[1]
        f = v if os.path.exists(v) else None
    if not f:
        raise SystemExit("texture introuvable : " + name)
    return f

CORNERS = {"north": "110 010 000 100", "south": "011 111 101 001", "west": "010 011 001 000",
           "east": "111 110 100 101", "up": "010 110 111 011", "down": "001 101 100 000"}
SHADE = {"up": 1.0, "down": 0.55, "north": 0.85, "south": 0.85, "west": 0.65, "east": 0.65}

def check(m, name):
    for e in m.get("elements", []):
        for v in e["from"] + e["to"]:
            if not -16 <= v <= 32:
                raise SystemExit("%s : coordonnée hors [-16,32] : %s" % (name, v))
        r = e.get("rotation")
        if r and (r["angle"] not in (-45, -22.5, 0, 22.5, 45) or r["axis"] not in "xyz"):
            raise SystemExit("%s : rotation refusée par 1.20.1 : %s" % (name, r))

def covered(m, d):
    """La face d du bloc (bord 0 ou 16) est-elle entièrement couverte par le modèle ?"""
    ax = {"west": 0, "east": 0, "down": 1, "up": 1, "north": 2, "south": 2}[d]
    edge = 0 if d in ("west", "down", "north") else 16
    i, j = [k for k in range(3) if k != ax]
    r = [(e["from"][i], e["to"][i], e["from"][j], e["to"][j]) for e in m.get("elements", [])
         if not e.get("rotation") and d in e["faces"] and e["from" if edge == 0 else "to"][ax] == edge]
    return all(any(a <= x / 2 + .25 <= b and c <= y / 2 + .25 <= e for a, b, c, e in r) for x in range(32) for y in range(32))

def rotate(p, origin, axis, angle, rescale):
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    a = math.radians(angle)
    q = list(p)
    u, v = p[i] - origin[i], p[j] - origin[j]
    k = 1 / math.cos(a) if rescale else 1
    q[i] = origin[i] + (u * math.cos(a) - v * math.sin(a)) * k
    q[j] = origin[j] + (u * math.sin(a) + v * math.cos(a)) * k
    return q

def quads(m, tag, offset=(0, 0, 0)):
    for e in m.get("elements", []):
        a, b, r = e["from"], e["to"], e.get("rotation")
        for d, f in e["faces"].items():
            uv = f.get("uv") or auto_uv(d, a, b)
            st = [(uv[0], uv[1]), (uv[2], uv[1]), (uv[2], uv[3]), (uv[0], uv[3])]
            n = f.get("rotation", 0) // 90
            st = st[-n:] + st[:-n] if n else st
            line = [tag, texture(m, f["texture"])]
            for c, (u, v) in zip(CORNERS[d].split(), st):
                p = [b[k] if c[k] == "1" else a[k] for k in range(3)]
                if r:
                    p = rotate(p, r["origin"], r["axis"], r["angle"], r.get("rescale", False))
                line += [round(p[k] + offset[k], 4) for k in range(3)] + [u, v]
            yield "\t".join(map(str, line + [SHADE[d]]))

class Model:
    """Construction d'un modèle : les UV sont calculés d'après la position et ramenés dans 0..16."""
    def __init__(self, textures, base=None, open=False):
        self.open = open                                   # True : le bloc est déclaré noOcclusion dans le mod
        self.m = {"parent": "minecraft:block/block", "textures": textures, "elements": []}
        if base and base.get("display"):
            self.m["display"] = base["display"]

    @classmethod
    def extend(cls, ref, open=False):
        """Part du modèle du mod : on ajoute des détails par-dessus, rien n'est déplacé."""
        m = load(ref)
        o = cls(dict(m["textures"]), m, open)
        o.m["elements"] = copy.deepcopy(m["elements"])
        o.m.update({k: m[k] for k in KEEP if k in m})
        return o

    def mat(self, name, face="north"):
        """(texture, uv) de la face d'un élément d'origine, pour réutiliser sa matière."""
        e = self.m["elements"][name] if isinstance(name, int) else next(e for e in self.m["elements"] if e.get("name") == name)
        f = e["faces"].get(face) or next(iter(e["faces"].values()))
        return f["texture"][1:], f.get("uv") or auto_uv(face, e["from"], e["to"])

    def add(self, mat, a, b, skip="", rot=None):
        self.box(a, b, mat[0], mat[1], skip=skip, rot=rot)

    def box(self, a, b, tex, uv=None, per=None, skip="", rot=None, turn=None):
        faces = {}
        for d in DIRS:
            if d[0] in skip.split() or d in skip.split():
                continue
            t, u = (per or {}).get(d, (tex, uv))
            if u is None:
                u = auto_uv(d, a, b)
                for i, j in ((0, 2), (1, 3)):
                    w = min(16, abs(u[j] - u[i]))
                    lo = max(0, min(16 - w, min(u[i], u[j])))
                    u[i], u[j] = lo, lo + w
            faces[d] = {"texture": "#" + t, "uv": [round(x, 3) for x in u]}
            k = {"west": 0, "east": 0, "down": 1, "up": 1, "north": 2, "south": 2}[d]
            if not rot and (a[k] == 0 if d in ("west", "down", "north") else b[k] == 16):
                faces[d]["cullface"] = d
        e = {"from": [round(x, 3) for x in a], "to": [round(x, 3) for x in b], "faces": faces}
        if rot:
            e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
        self.m["elements"].append(e)

    def save(self, ref):
        ns, p = split(ref)
        check(self.m, ref)
        base = load(ref).get("elements", [])
        # un détail ajouté entièrement noyé dans un volume d'origine conservé ne se voit pas : on le retire
        keep = [o for o in base if o in self.m["elements"] and not o.get("rotation")]
        self.m["elements"] = [e for e in self.m["elements"] if e in base or not any(all(
            o["from"][k] <= e["from"][k] and e["to"][k] <= o["to"][k] for k in range(3)) for o in keep)]
        # une face pleine du modèle d'origine doit le rester, sinon on voit à travers le bloc voisin
        lost = [d for d in DIRS if covered(load(ref), d) and not covered(self.m, d)]
        if lost and not self.open:
            raise SystemExit("%s : faces pleines perdues %s (bloc opaque ?)" % (ref, lost))
        f = "%s/%s/models/%s.json" % (PACK, ns, p)
        os.makedirs(os.path.dirname(f), exist_ok=True)
        json.dump(self.m, open(f, "w", encoding="utf-8"), separators=(",", ":"))

def sheet(refs, out):
    """Planche avant (mod) / après (pack) pour une liste de (titre, [(ref, décalage)])."""
    lines = []
    for title, parts in refs:
        lines.append("# " + title)
        for ref, off in parts:
            for tag, orig in (("A", True), ("B", False)):
                m = load(ref, orig)
                check(m, ref)
                lines += list(quads(m, tag, off))
            print("%-28s %3d -> %3d éléments" % (title, len(load(ref).get("elements", [])), len(load(ref, False).get("elements", []))))
    os.makedirs("tools/out_retouche", exist_ok=True)
    open("tools/out_retouche/rendu.txt", "w", encoding="utf-8").write("\n".join(lines))
    subprocess.run([os.path.join(JDK, "javac"), "-encoding", "UTF-8", "-d", "tools/out_retouche", "tools/modeles/Rendu.java"], check=True)
    subprocess.run([os.path.join(JDK, "java"), "-cp", "tools/out_retouche", "Rendu", "tools/out_retouche/rendu.txt", out], check=True)
