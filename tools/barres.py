"""Barres posées devant une face : élément fin et long, en saillie sur l'intérieur d'une face plus grande (4 côtés).
python tools/barres.py  -> modèles suspects (pack ou mod), et lesquels viennent du pack."""
import sys, os, glob, json; sys.path.insert(0, 'tools/modeles'); from lib import *
def walk(o):
    if isinstance(o, dict):
        if isinstance(o.get('model'), str): yield o['model']
        for v in o.values(): yield from walk(v)
    elif isinstance(o, list):
        for v in o: yield from walk(v)
refs = set()
for ns, dirs in MODS.items():
    if ns in ('electricity', 'minecraft'): continue
    for d in dirs:
        for f in glob.glob(d + '/blockstates/*.json'): refs |= set(walk(json.load(open(f, encoding='utf-8-sig'))))
        for f in glob.glob(d + '/models/item/*.json'): refs.add(ns + ':item/' + os.path.basename(f)[:-5])
# (direction, axe de profondeur, sens, axe horizontal)
COTES = (('north', 2, -1, 0), ('south', 2, 1, 0), ('west', 0, -1, 2), ('east', 0, 1, 2))
def barres(es):
    es = [e for e in es if 'rotation' not in e]; out = []
    for d, k, s, h in COTES:
        av = lambda e: (e['to'][k] if s > 0 else -e['from'][k])          # plus grand = plus devant
        for e in es:
            if d not in e['faces']: continue
            w, t = e['to'][h] - e['from'][h], e['to'][1] - e['from'][1]
            if not (min(w, t) <= 1.6 and max(w, t) >= 5): continue
            cx, cy = (e['from'][h] + e['to'][h]) / 2, (e['from'][1] + e['to'][1]) / 2
            fonds = [f for f in es if f is not e and d in f['faces'] and 0.03 < av(e) - av(f) <= 3
                     and f['to'][h] - f['from'][h] >= 8 and f['to'][1] - f['from'][1] >= 8
                     and f['from'][h] + 1.5 < cx < f['to'][h] - 1.5 and f['from'][1] + 1.5 < cy < f['to'][1] - 1.5]
            if not fonds: continue
            # rien d'autre entre la barre et la face : sinon elle habille un autre volume
            out.append((d, e['from'], e['to']))
    return out
if __name__ == '__main__':
    res = {}
    for r in sorted(refs):
        if 'airpods' in r or 'iphone' in r: continue
        try: m = load(r, False)
        except BaseException: continue
        b = barres(m.get('elements', []))
        if b:
            ns, p = split(r)
            origine = 'pack' if os.path.exists(os.path.join(PACK, ns, 'models', p + '.json')) else 'mod'
            res.setdefault((origine, json.dumps(b)), []).append(r)
    for (o, b), rs in sorted(res.items(), key=lambda x: x[1]):
        print(o, rs[0], len(rs), len(json.loads(b)), json.loads(b)[0])
    print(len(res), 'formes suspectes')
    open('tools/out_retouche/suspects.txt', 'w').write('\n'.join(rs[0] for rs in res.values()))
