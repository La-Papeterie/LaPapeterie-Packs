"""Contrôle de tous les modèles utilisés par le jeu (blockstates des mods, objets en volume) : face, biais, dessus.
Signale aussi textures introuvables et faces d'UV nulle. Planches : pilote-autres/planches/controle_N.png."""
import sys, os, glob, json, subprocess, hashlib
sys.path.insert(0, 'tools/modeles'); from lib import *

def walk(o):
    if isinstance(o, dict):
        if 'model' in o and isinstance(o['model'], str): yield o['model']
        for v in o.values(): yield from walk(v)
    elif isinstance(o, list):
        for v in o: yield from walk(v)

refs = set()
for ns, dirs in MODS.items():
    if ns in ('electricity', 'minecraft'): continue
    for d in dirs:
        for f in glob.glob(d + '/blockstates/*.json'):
            refs |= set(walk(json.load(open(f, encoding='utf-8-sig'))))
        for f in glob.glob(d + '/models/item/*.json'):
            refs.add(ns + ':item/' + os.path.basename(f)[:-5])
vus, liste, soucis = set(), [], []
for r in sorted(refs):
    if 'airpods' in r or r.endswith('_upper'): continue
    try:
        m = load(r, False)
        if not m.get('elements'): continue
        q = list(quads(m, 'B'))
        up = r.replace('_lower', '_upper')
        if up != r: q += list(quads(load(up, False), 'B', (0, 16, 0)))
    except (SystemExit, Exception) as e:
        soucis.append('%s : %s' % (r, str(e)[:120])); continue
    nul = sum(1 for e in m['elements'] for f in e['faces'].values() if 'uv' in f and (f['uv'][0] == f['uv'][2] or f['uv'][1] == f['uv'][3]))
    if nul: soucis.append('%s : %d faces UV nulle' % (r, nul))
    cle = json.dumps([[e['from'], e['to'], e.get('rotation')] for e in m['elements']])
    if cle in vus: continue
    vus.add(cle); liste.append((r, q))

src = open('tools/modeles/Rendu.java', encoding='utf-8').read().replace('static final int C = 300;', 'static final int C = 220;')
src = src.replace('view < 2; view++', 'view < 3; view++')
src = src.replace('int ox = (q[0].equals("A") ? 0 : C * 2 + 20) + view * C, oy = b * C;', 'int ox = view * C + (b % 2) * (C * 3 + 20), oy = (b / 2) * C;')
src = src.replace('view == 0 ? new double[]{1, -0.65, 1.25} : new double[]{-1, -0.65, -1.25}',
                  'view == 0 ? new double[]{0.001, -0.001, 1} : view == 1 ? new double[]{1, -0.65, 1.25} : new double[]{0.001, -1, 0.02}')
src = src.replace('new BufferedImage(C * 4 + 20, C * blocks.size(), 1)', 'new BufferedImage(C * 6 + 20, C * ((blocks.size() + 1) / 2), 1)')
src = src.replace('g.drawString(titles.get(b) + " : avant", 6, b * C + 14);\n            g.drawString("après", C * 2 + 26, b * C + 14);',
                  'g.drawString(titles.get(b), 6 + (b % 2) * (C * 3 + 20), (b / 2) * C + 14);')
T = 'tools/out_retouche/ctl'; os.makedirs(T, exist_ok=True)
open(T + '/Rendu.java', 'w', encoding='utf-8').write(src)
subprocess.run([os.path.join(JDK, 'javac'), '-encoding', 'UTF-8', '-d', T, T + '/Rendu.java'], check=True)
for f in glob.glob('pilote-autres/planches/controle_*.png'): os.remove(f)
for i in range(0, len(liste), 24):
    lines = []
    for r, q in liste[i:i + 24]: lines += ['# ' + r] + q
    open(T + '/l.txt', 'w', encoding='utf-8').write('\n'.join(lines))
    subprocess.run([os.path.join(JDK, 'java'), '-cp', T, 'Rendu', T + '/l.txt', 'pilote-autres/planches/controle_%02d.png' % (i // 24)], check=True)
print(len(refs), 'références,', len(liste), 'formes,', (len(liste) + 23) // 24, 'planches')
print('\n'.join(soucis[:30])); print(len(soucis), 'soucis')
