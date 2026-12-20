"""Retire les barres posées devant une face (repérées avec tools/barres.py, choisies à l'œil). À lancer après les scripts de tools/modeles."""
import sys, os, json; sys.path.insert(0, 'tools/modeles'); from lib import *
def taille(e): return [round(e['to'][k] - e['from'][k], 2) for k in range(3)]
def fente(e): return taille(e) == [6, 0.4, 0.25]                       # aérations au dos des écrans
def en(*boites): return lambda e: [e['from'], e['to']] in [list(b) for b in boites]
RETIRER = {
    **{'multimedia:block/' + n: fente for n in ('tv', 'tv_small', 'tv_large', 'tv_flat', 'monitor')},
    'multimedia:block/sink': en(([2, 4, 6.9], [14, 5, 7])),                          # porte-serviette
    'multimedia:block/ticket_machine': en(([4, 6, 1.5], [12, 6.5, 2])),
    'multimedia:block/cinema_seat': lambda e: taille(e) == [0.6, 10, 0.4],           # nervures du dossier
    'lapapeterie_casino:block/caisse_casino': en(([1, 4.5, 0], [15, 5.2, 0.5])),
}
for ref, test in RETIRER.items():
    ns, p = split(ref); f = os.path.join(PACK, ns, 'models', p + '.json')
    m = json.load(open(f, encoding='utf-8')) if os.path.exists(f) else load(ref, False)
    es = m.get('elements') or load(ref, False)['elements']
    reste = [e for e in es if not test(e)]
    if len(reste) < len(es):
        m['elements'] = reste; os.makedirs(os.path.dirname(f), exist_ok=True)
        json.dump(m, open(f, 'w', encoding='utf-8'), separators=(',', ':'))
    print(ref, len(es) - len(reste))

# Casier à vin : sans UV, chaque bouteille ne montrait qu'un coin de la texture du fond de bouteille
m = load('multimedia:block/wine_rack', False)
for e in m['elements']:
    for d, f in e['faces'].items():
        if f['texture'] == '#end' and d in ('north', 'south'): f['uv'] = [2.7, 2.7, 13.4, 13.4]
f = os.path.join(PACK, 'multimedia/models/block/wine_rack.json')
json.dump(m, open(f, 'w', encoding='utf-8'), separators=(',', ':')); print('wine_rack')
