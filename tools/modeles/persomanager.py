"""PersoManager 1.9.0 : armoire personnelle et 4 dressings (2 blocs de haut, noOcclusion). Portes, moulures, poignées,
miroir et enseigne en relief. Façade au nord (z=0), corps en retrait de 0,6 px. Usage : python tools/modeles/persomanager.py"""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, load, sheet

P = "persomanager:block/"
NOMS = ["armoire", "dressing_hauts", "dressing_bas", "dressing_chapeaux", "dressing_chaussures"]
Z = 0.7                                                       # face avant du corps

def avant(m, x0, y0, x1, y1, z=0.25):
    """Pièce en relief sur la façade : la texture de façade tombe à sa place (UV d'après la position)."""
    m.box([x0, y0, z], [x1, y1, Z], "side", per={"north": ("front", None)}, skip="south")

def cadre(m, x0, y0, x1, y1, e, z=0.25):
    avant(m, x0, y0, x1, y0 + e, z)
    avant(m, x0, y1 - e, x1, y1, z)
    avant(m, x0, y0 + e, x0 + e, y1 - e, z)
    avant(m, x1 - e, y0 + e, x1, y1 - e, z)

for nom in NOMS:
    for haut in (False, True):
        ref = P + nom + ("_upper" if haut else "_lower")
        t = load(ref)["textures"]
        m = Model({"particle": t["side"], "front": t["front"], "side": t["side"], "top": t["top"]}, open=True)
        m.box([0, 0, Z], [16, 16, 16], "side", per={"north": ("front", [0, 0, 16, 16]), "up": ("top", [0, 0, 16, 16])})
        y0, y1 = (0.6, 14.4) if haut else (2, 15.6)           # hauteur des portes
        for x0, x1 in ((0.8, 7.8), (8.2, 15.2)):
            if not (haut and nom == "armoire" and x0 < 8):    # porte à miroir : la moitié gauche de la face (x 1.5..7)
                cadre(m, x0, y0, x1, y1, 0.9)
        if haut:
            avant(m, 0, 14.6, 16, 15.4, 0.1)                  # corniche
            avant(m, 0, 15.4, 16, 16, 0)
            hy = (2.2, 4.6)
            if nom == "armoire":
                cadre(m, 1.4, 1.4, 7.2, 13.4, 0.6, 0)         # cadre du miroir
            else:
                avant(m, 3.4, 4.6, 12.6, 11.4, 0)             # enseigne en plaque pleine, devant les portes
        else:
            avant(m, 0, 0, 16, 1.6, 0.1)                      # plinthe
            hy = (10.8, 13.2)
        for x in (6.7, 8.6):                                  # poignées
            for y in (hy[0] + 0.1, hy[1] - 0.6):
                avant(m, x + 0.15, y, x + 0.65, y + 0.5, 0.15)
            m.box([x, hy[0], 0], [x + 0.8, hy[1], 0.25], "front", per={"north": ("front", None)}, skip="south")
        m.save(ref)

sheet([(n, [(P + n + "_lower", (0, 0, 0)), (P + n + "_upper", (0, 16, 0))]) for n in NOMS],
      "pilote-autres/planches/persomanager_3d.png")
