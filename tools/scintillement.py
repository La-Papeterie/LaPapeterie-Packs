"""Faces superposées qui scintillent vraiment : même plan, même sens, et images différentes (modèles remplacés par le pack)."""
import sys, os, glob, json; sys.path.insert(0, 'tools/modeles'); from lib import *
AXE = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}

def point(e, d, a, b, p, q):
    """Coordonnée de texture de la face au point (p, q) du plan."""
    f = e["faces"][d]; uv = f.get("uv") or auto_uv(d, e["from"], e["to"])
    ref = auto_uv(d, e["from"], e["to"]); at = auto_uv(d, [p if k == a else q if k == b else e["from"][k] for k in range(3)], [p if k == a else q if k == b else e["to"][k] for k in range(3)])
    s = (at[0] - ref[0]) / ((ref[2] - ref[0]) or 1); t = (at[1] - ref[1]) / ((ref[3] - ref[1]) or 1)
    return uv[0] + s * (uv[2] - uv[0]), uv[1] + t * (uv[3] - uv[1])

total = 0
FIX = "corriger" in sys.argv
def aire(e, a, b): return (e["to"][a] - e["from"][a]) * (e["to"][b] - e["from"][b])
for f in sorted(glob.glob(PACK + '/*/models/**/*.json', recursive=True)):
    ref = os.path.relpath(f, PACK).replace(os.sep, '/').replace('/models/', ':')[:-5]
    try: m = load(ref, False)
    except BaseException: continue
    brut = json.load(open(f, encoding='utf-8-sig'))
    es = [e for e in m.get('elements', []) if 'rotation' not in e]
    bad = []
    for i, x in enumerate(es):
        for y in es[i + 1:]:
            for d, (k, side) in AXE.items():
                if d not in x['faces'] or d not in y['faces']: continue
                v = x['to' if side else 'from'][k]
                if abs(v - y['to' if side else 'from'][k]) > 0.001 or v in (0, 16) and d == 'down': continue
                a, b = [j for j in range(3) if j != k]
                lo = [max(x['from'][j], y['from'][j]) for j in (a, b)]; hi = [min(x['to'][j], y['to'][j]) for j in (a, b)]
                if hi[0] - lo[0] < 0.2 or hi[1] - lo[1] < 0.2: continue
                p, q = (lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2
                tx, ty = x['faces'][d]['texture'], y['faces'][d]['texture']
                ux, uy = point(x, d, a, b, p, q), point(y, d, a, b, p, q)
                if m['textures'].get(tx[1:], tx) != m['textures'].get(ty[1:], ty) or max(abs(ux[0] - uy[0]), abs(ux[1] - uy[1])) > 0.3:
                    bad.append((d, v))
                    if FIX and 'elements' in brut:                       # la plus petite face (le détail) sort de 0,02
                        e = x if aire(x, a, b) < aire(y, a, b) else y
                        e['faces'][d].setdefault('uv', auto_uv(d, e['from'], e['to']))
                        e['to' if side else 'from'][k] = round(v + (0.02 if side else -0.02), 3)
    if bad: total += 1; print(ref, len(bad), bad[:3])
    if bad and FIX and 'elements' in brut:
        brut['elements'] = m['elements']
        json.dump(brut, open(f, 'w', encoding='utf-8'), separators=(',', ':'))
print(total, 'modèles à corriger')
