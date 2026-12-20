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

m = Model.extend(D + "doorbell", True)
plaque, bouton = m.m["elements"][0]["faces"]["east"], m.m["elements"][1]["faces"]["north"]
P, B = ("bell", plaque["uv"]), ("bell", bouton["uv"])
m.add(P, [5, 3.5, 15.6], [11, 4, 16], skip="south")
m.add(P, [5, 12, 15.6], [11, 12.5, 16], skip="south")
for x in (5, 10.5):
    m.add(P, [x, 4, 15.6], [x + 0.5, 12, 16], skip="south")
for y in (4.5, 11):
    m.add(P, [7.7, y, 14.8], [8.3, y + 0.5, 15], skip="south")
for a, b in (([6.5, 7.5, 14.6], [9.5, 8, 15]), ([6.5, 10, 14.6], [9.5, 10.5, 15]),
             ([6.5, 8, 14.6], [7, 10, 15]), ([9, 8, 14.6], [9.5, 10, 15])):
    m.add(P, a, b, skip="south")
m.save(D + "doorbell")

# atelier de portes : bloc opaque, le cube reste plein
t = load(D + "door_factory")["textures"]
m = Model({"particle": t["side"], "front": t["front"], "side": t["side"], "top": t["top"]})
m.box([0, 0, 0], [16, 16, 16], "side", [0, 0, 16, 16], per={"north": ("front", [0, 0, 16, 16])})
BORD = ("side", [0, 0, 16, 1.5])
m.add(BORD, [-0.4, 16, -1], [16.4, 17, 16.4])                            # plateau d'établi
for x in (-0.4, 15.4):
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
