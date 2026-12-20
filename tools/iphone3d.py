"""Téléphone en main : faces avant/arrière lisses à coins découpés (tools/IphoneCoins.java), chant inscrit dans la courbe,
plaque caméra arrondie, objectifs ronds. python tools/iphone3d.py"""
import json, math
P = 'build/La Papeterie - Réaliste/assets/multimedia/models/item/'

def face(tex, uv): return {"texture": "#" + tex, "uv": [round(v, 3) for v in uv]}
def plan(x0, y0, x1, y1, z, sens, tex, uv=(0, 0, 16, 16)):
    return {"from": [x0, y0, z], "to": [x1, y1, z], "faces": {sens: face(tex, uv)}}

def chant(x0, y0, x1, y1, r, z0, z1, n):
    """Parois d'un rectangle arrondi (rayon r), par tranches inscrites dans la courbe."""
    def boite(a, b, y, yy, bouts):
        if b - a < 0.01: return None
        f = {d: face("side", [0, 0, 16, 1] if d in ("up", "down") else [0, 0, 1, 16]) for d in ("west", "east") + bouts}
        return {"from": [round(a, 3), round(y, 3), z0], "to": [round(b, 3), round(yy, 3), z1], "faces": f}
    out = [boite(x0, x1, y0 + r, y1 - r, ())] if y1 - y0 > 2 * r + 0.01 else []
    for i in range(n):
        a, b = r * math.sin(i * math.pi / 2 / n), r * math.sin((i + 1) * math.pi / 2 / n)   # pas réguliers en angle
        dx = r - math.sqrt(max(0, r * r - ((a + b) / 2) ** 2))
        out.append(boite(x0 + dx, x1 - dx, y1 - r + a, y1 - r + b, ("up",)))
        out.append(boite(x0 + dx, x1 - dx, y0 + r - b, y0 + r - a, ("down",)))
    return [e for e in out if e]

for c in ("argent", "bleu", "bordeaux", "noir", "rose"):
    m = json.load(open(P + 'iphone_%s.json' % c, encoding='utf-8'))
    m["textures"]["plate"] = "multimedia:item/iphone_%s_plate" % c
    es = [plan(4.8, 1.5, 11.2, 14.5, 7.6, "north", "back"), plan(4.8, 1.5, 11.2, 14.5, 8.4, "south", "screen")]
    es += chant(4.8, 1.5, 11.2, 14.5, 1.3, 7.6, 8.4, 12)
    # plaque et objectifs calés sur le dessin du dos (512x1024 sur 6,4 x 13 ; u=0 côté +x)
    X = lambda px: round(11.2 - px / 512 * 6.4, 3)
    Y = lambda py: round(14.5 - py / 1024 * 13, 3)
    pl = (X(272), Y(272), X(16), Y(16))
    es += [plan(*pl, 7.35, "north", "plate")] + chant(*pl, 0.65, 7.35, 7.6, 5)
    for px, py in ((85, 82), (85, 199), (195, 140)):
        x, y = X(px), Y(py)
        es += [plan(round(x - 0.77, 3), round(y - 0.77, 3), round(x + 0.77, 3), round(y + 0.77, 3), 7.0, "north", "lens")]
        es += chant(x - 0.63, y - 0.63, x + 0.63, y + 0.63, 0.63, 7.0, 7.35, 5)
    m["elements"] = es
    json.dump(m, open(P + 'iphone_%s.json' % c, 'w', encoding='utf-8'), separators=(',', ':'))
    print(c, len(es))
