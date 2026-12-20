"""MalisisDoors : rideaux plissés (8 gabarits, 16 couleurs), sonnette, atelier de portes. Usage : python tools/modeles/malisisdoors.py"""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, load, sheet

D = "malisisdoors:block/"
C = D + "curtain_panel/"
for side in ("left", "right"):
    for stage in range(4):
        ref = C + "template_%s_%d" % (side, stage)
        src = load(ref)
        cloth, rod = src["elements"][0], src["elements"][1]
        (x0, _, z0), (x1, h, z1) = cloth["from"], cloth["to"]
        w = x1 - x0
        n = max(2, round(w / 2))
        m = Model(dict(src["textures"]), src, open=True)
        fond = max(z1 - z0, 1.6)                                      # profondeur des plis
        for i in range(n):
            a, b = x0 + w * i / n, x0 + w * (i + 1) / n
            za, zb = (z1 - fond, z1 - 0.7) if i % 2 == 0 else (z1 - fond + 0.7, z1)
            u0, u1 = (a - x0) / w * 16, (b - x0) / w * 16
            face = {"north": ("cloth", [16 - u1, 0, 16 - u0, 16]), "south": ("cloth", [u0, 0, u1, 16])}
            m.box([a, 0, za], [b, h, zb], "cloth", [u0, 0, u1, 1], per=face)
            m.box([(a + b) / 2 - 0.35, h, 15], [(a + b) / 2 + 0.35, 15.9, 16], "rod", [0, 0, 1, 1])   # anneau
        m.m["elements"].append(rod)
        m.save(ref)

# sonnette murale : platine fine à coins arrondis, bouton rond saillant avec anneau, porte-nom, vis (dos au mur : z=16)
m = Model({"particle": D + "doorbell", "s": D + "doorbell"}, load(D + "doorbell"), open=True)
PLATE, BOUTON, ANNEAU, NOM, BORD, VIS = [0, 0, 8, 14], [8, 0, 12, 4], [12, 0, 16, 4], [8, 4, 16, 7], [8, 8, 12, 12], [12, 8, 14, 10]

def face(a, b, avant, cote=BORD):
    """Pièce saillante : la zone `avant` sur la face visible (nord), la tranche ailleurs."""
    m.box(a, b, "s", cote, per={"north": ("s", avant)}, skip="south")

def disque(cx, cy, r, z0, z1, avant, cote):
    for dx, dy, dz in ((r, r * 0.55, 0), (r * 0.55, r, 0.01), (r * 0.83, r * 0.83, 0.02)):
        face([cx - dx, cy - dy, z0 + dz], [cx + dx, cy + dy, z1], avant, cote)

# platine 4 x 7 px, coins arrondis en trois marches
face([6.6, 4.5, 15.45], [9.4, 11.5, 16], PLATE)
face([6, 5.1, 15.46], [10, 10.9, 16], PLATE)
face([6.25, 4.75, 15.47], [9.75, 11.25, 16], PLATE)
disque(8, 8.9, 1.25, 15.05, 15.5, ANNEAU, ANNEAU)                                # anneau
disque(8, 8.9, 0.8, 14.6, 15.1, BOUTON, BOUTON)                                  # bouton bombé
face([6.5, 5.6, 15.25], [9.5, 6.9, 15.5], ANNEAU, ANNEAU)                        # cadre du porte-nom
face([6.7, 5.75, 15.2], [9.3, 6.75, 15.3], NOM, ANNEAU)
for x, y in ((6.45, 10.45), (9.05, 10.45), (6.45, 5.0), (9.05, 5.0)):            # vis
    face([x, y, 15.3], [x + 0.5, y + 0.5, 15.5], VIS, ANNEAU)
m.save(D + "doorbell")

# atelier de portes : bloc opaque, le cube reste plein
t = load(D + "door_factory")["textures"]
m = Model({"particle": t["side"], "front": t["front"], "side": t["side"], "top": t["top"]})
m.box([0, 0, 0], [16, 16, 16], "side", [0, 0, 16, 16], per={"north": ("front", [0, 0, 16, 16])})
BORD = ("side", [0, 0, 16, 1.5])
m.add(BORD, [0, 16, -1], [16, 17, 16])                            # plateau d'établi
for x in (0.05, 14.95):
    for z in (-0.4, 15.4):
        m.add(BORD, [x, 0, z], [x + 1, 16, z + 1])                       # montants
m.add(BORD, [0.6, 0, -0.4], [15.4, 1, 0], skip="south")
m.add(BORD, [0.6, 8, -0.5], [15.4, 8.6, 0], skip="south")
for x in (4, 10):
    m.add(BORD, [x, 6.4, -0.8], [x + 2, 7, 0], skip="south")             # poignées
m.add(BORD, [2, 17, 3], [5, 18.6, 8])                                    # étau
m.add(BORD, [2.6, 17.4, 1.6], [4.4, 18.2, 3])
m.add(BORD, [9, 17, 9], [14, 17.5, 14])                                  # porte en cours de montage
m.save(D + "door_factory")

sheet([("rideau %s %d" % (s, i), [(C + "white_%s_%d" % (s, i), (0, 0, 0))]) for s in ("left", "right") for i in (0, 2)]
      + [("sonnette", [(D + "doorbell", (0, 0, 0))]), ("atelier de portes", [(D + "door_factory", (0, 0, 0))])],
      "pilote-autres/planches/malisisdoors_3d.png")
