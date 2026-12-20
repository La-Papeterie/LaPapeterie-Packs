"""Modèle 3D détaillé de la caisse du casino (pack). Usage : python tools/caisse_modele.py [faces.txt]"""
import json, os, sys
M = "lapapeterie_casino:"
TEX = {"particle": M+"block/caisse_cote", "side": M+"block/caisse_cote", "top": M+"block/caisse_dessus",
       "front": M+"block/caisse_face", "j5": M+"item/jeton_5", "j25": M+"item/jeton_25", "j100": M+"item/jeton_100", "j500": M+"item/jeton_500"}
GOLD, FELT, BLACK, GREEN = [0, 0, 16, 0.8], [2, 2, 14, 14], [6, 8.4, 10, 9], [6, 2, 10, 2.9]   # zones des textures 16x16
els = []
def box(name, a, b, tex="side", uv=None, per=None, skip=()):
    faces = {}
    for d in ("north", "south", "east", "west", "up", "down"):
        if d in skip: continue
        t, u = (per or {}).get(d, (tex, uv))
        w, h = (b[0]-a[0], b[1]-a[1]) if d in ("north", "south") else (b[2]-a[2], b[1]-a[1]) if d in ("east", "west") else (b[0]-a[0], b[2]-a[2])
        faces[d] = {"texture": "#"+t, "uv": u or [0, 0, round(min(16, w), 2), round(min(16, h), 2)]}
    els.append({"__comment": name, "from": a, "to": b, "faces": faces})

def gold(n, a, b): box(n, a, b, "side", GOLD)

gold("socle", [0, 0, 0], [16, 1, 16])
box("plinthe", [0.75, 1, 0.75], [15.25, 1.75, 15.25], "front", BLACK)
box("meuble", [0.5, 1.75, 0.5], [15.5, 10.5, 15.5], uv=FELT, per={"north": ("front", [0, 3.3, 16, 15.6])})
for x in (0, 15):                                                        # montants dorés des angles
    for z in (0, 15):
        gold("montant", [x, 1, z], [x+1, 10.5, z+1])
gold("corniche", [0, 10.5, 0], [16, 11.2, 16])
box("plateau", [0.25, 11.2, 0.25], [15.75, 12, 15.75], uv=GOLD, per={"up": ("top", [0, 0, 16, 16])})
gold("main courante", [1, 4.5, -0.0], [15, 5.2, 0.5])
# caisse enregistreuse : écran incliné vers le client, derrière le plateau
box("socle ecran", [6.5, 12, 11], [9.5, 12.6, 13], "front", BLACK)
box("ecran", [3, 12.6, 11], [13, 15.4, 12.6], uv=BLACK, per={"north": ("front", BLACK)})
box("affichage", [3.8, 13.2, 10.9], [12.2, 14.8, 11], "front", GREEN, skip=("south", "up", "down", "east", "west"))
gold("liseret ecran", [2.8, 15.4, 10.8], [13.2, 15.8, 12.8])
# plateau à jetons et piles
box("plateau jetons", [2.5, 12, 3], [13.5, 12.3, 7.5], "front", BLACK)
for n, a, b in (("av", [2.5, 12, 2.6], [13.5, 12.7, 3]), ("ar", [2.5, 12, 7.5], [13.5, 12.7, 7.9]),
                ("g", [2.1, 12, 2.6], [2.5, 12.7, 7.9]), ("d", [13.5, 12, 2.6], [13.9, 12.7, 7.9])):
    gold("bord " + n, a, b)
for i, (t, h) in enumerate((("j5", 1.6), ("j25", 2.4), ("j100", 1.2), ("j500", 2.0))):
    x = 3.1 + i*2.6
    chip = [3.2, 3.2, 12.8, 12.8]
    box("pile "+t, [x, 12.3, 4.2], [x+1.9, 12.3+h, 6.1], t, [1, 7, 15, 9], per={"up": (t, chip)})
# grille du guichet
for x in (0.6, 14.6):
    gold("poteau", [x, 12, 13.8], [x+0.8, 15.4, 14.6])
for x in (3.3, 5.6, 10, 12.3):
    gold("barreau", [x, 12, 14], [x+0.4, 15.4, 14.4])
gold("linteau", [0.3, 15.4, 13.6], [15.7, 16, 14.8])

model = {"parent": "minecraft:block/block", "textures": TEX, "elements": els}
out = r"build\La Papeterie - Réaliste 512x512\assets\lapapeterie_casino\models\block"
os.makedirs(out, exist_ok=True)
json.dump(model, open(os.path.join(out, "caisse_casino.json"), "w"), indent=1)
def faces(m):
    for e in m["elements"]:
        for d, f in e["faces"].items():
            t = m["textures"][f["texture"][1:]].split(":")[1]
            uv = f.get("uv") or [0, 0, 16, 16]
            yield " ".join(map(str, [t, *e["from"], *e["to"], d, *uv]))
if len(sys.argv) > 2:                                                    # avant, après : listes de faces pour le rendu
    open(sys.argv[1], "w").write("\n".join(faces(json.load(open(sys.argv[2])))))
    open(sys.argv[1] + ".apres", "w").write("\n".join(faces(model)))
print(len(els), "éléments")
