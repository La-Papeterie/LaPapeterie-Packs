"""MTR (gare et aéroport) : détails ajoutés. Les écrans (tableaux de départs) restent plats ; rien devant les textes,
le cadran et les inscriptions dessinés par le mod. Usage : python tools/modeles/mtr.py"""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, sheet

M = "lapapeterie_mtr:block/"
NOMS = []
def bloc(n):
    NOMS.append(n)
    return Model.extend(M + n, True)

def bolts(m, mat, pts, y):
    for x, z in pts:
        m.add(mat, [x, y, z], [x + 0.6, y + 0.4, z + 0.6], skip="down")

def cadre(m, mat, x0, x1, y0, y1, e=0.6):
    """Cadre en relief autour d'un panneau (z 7..9), à l'extérieur de sa surface."""
    for a, b in (([x0 - e, y0 - e], [x1 + e, y0]), ([x0 - e, y1], [x1 + e, y1 + e]), ([x0 - e, y0], [x0, y1]), ([x1, y0], [x1 + e, y1])):
        m.add(mat, [a[0], a[1], 6.6], [b[0], b[1], 9.4])

m = bloc("abri_quai"); f = m.mat(0)
for x in (0, 14.6):
    m.add(f, [x - 0.2 if x else x, 0, 12.6], [x + 1.4, 0.6, 14.4])
    m.add(f, [x + 0.3, 12, 6], [x + 1.1, 15, 7], rot=None)
    m.add(f, [x + 0.3, 13, 7], [x + 1.1, 14, 13])
m.add(f, [0, 14.4, 1.6], [16, 15.2, 2.6])
m.add(f, [1, 7.5, 12.8], [15, 8.1, 13.2])
for x in (3.5, 8, 12.5):
    m.add(f, [x - 0.3, 16, 2], [x + 0.3, 16.4, 16])
m.save(M + "abri_quai")

m = bloc("banc_quai"); fer, bois = m.mat(0), m.mat(2)
for x in (0.6, 13):
    m.add(fer, [x + 0.6, 0, 3.4], [x + 1.8, 0.6, 12.6])
    m.add(fer, [x + 0.2, 10.5, 7], [x + 2.2, 11.3, 11.8])                     # accoudoirs
    m.add(fer, [x + 0.6, 8.5, 7.4], [x + 1.4, 10.5, 8.2])
m.add(fer, [3, 2.5, 7.5], [13, 3.2, 8.5])
m.save(M + "banc_quai")

m = bloc("barriere_quai"); f = m.mat(0)
for x in (0.5, 14):
    m.add(f, [x - 0.4, 0, 6], [x + 1.9, 0.7, 10])
    m.add(f, [x - 0.2, 14, 6.8], [x + 1.7, 14.8, 9.2])
for y in (6, 9.5):
    m.add(m.mat(2), [2, y, 7.7], [14, y + 0.5, 8.3])
m.save(M + "barriere_quai")

m = bloc("composteur"); metal, f = m.mat(0), m.mat(1)
m.add(metal, [5, 0, 5.5], [11, 0.8, 11.5])
bolts(m, metal, [(5.3, 5.8), (10.1, 5.8), (5.3, 10.6), (10.1, 10.6)], 0.8)
m.add(metal, [4.3, 18, 4.8], [11.7, 18.8, 11.2])                               # capot
m.add(metal, [6, 12.5, 4.4], [10, 13.1, 5], skip="south")                      # fente à billets
m.add(metal, [6.6, 15, 4.6], [9.4, 17, 5], skip="south")
m.save(M + "composteur")

m = bloc("comptoir_enregistrement"); f, dessus, metal = m.mat(0), m.mat(1), m.mat(2)
m.add(metal, [0, 0, 5.4], [16, 1.2, 6], skip="south")                          # plinthe
m.add(metal, [0, 12.6, 5.4], [10, 13.2, 6], skip="south")
for x in (0, 9.6):
    m.add(metal, [x, 1.2, 5.6], [x + 0.4, 12.6, 6], skip="south")
m.add(dessus, [1.5, 15, 8], [6.5, 15.5, 11])                                   # clavier
m.add(metal, [9.5, 15, 7], [12, 16, 8.5])
m.save(M + "comptoir_enregistrement")

m = bloc("distributeur"); s, metal = m.mat(0), m.mat(2)
m.add(metal, [1.6, 0, 3.6], [14.4, 1, 12.4])
for x in (1.4, 14):
    m.add(metal, [x, 8, 3.4], [x + 0.6, 23, 4.4])
m.add(metal, [2, 8, 3], [14, 8.8, 4], skip="south")                            # tablette
m.add(metal, [4, 3, 3.6], [12, 6, 4], skip="south")                            # trappe
m.add(metal, [5, 4, 3.3], [11, 4.5, 3.6], skip="south")
m.add(metal, [3, 24.5, 5], [13, 25.2, 11])
m.save(M + "distributeur")

m = bloc("haut_parleur"); metal, h = m.mat(0), m.mat(1)
m.add(metal, [6, 15.4, 6], [10, 16, 10])
for y in (6.8, 8.2, 9.6, 11):
    m.add(metal, [4.5, y, 4.6], [11.5, y + 0.5, 5], skip="south")
for x in (3.6, 12):
    m.add(metal, [x, 8, 7], [x + 0.4, 14, 9])
m.add(metal, [3.6, 13.6, 7.6], [12.4, 14, 8.4])
m.save(M + "haut_parleur")

m = bloc("horloge_quai"); metal = m.mat(0)
m.add(metal, [6, 15.4, 6], [10, 16, 10])
for a, b in (([5.8, 0.4], [10.2, 1]), ([5.8, 11], [10.2, 11.6]), ([2.4, 4.4], [3, 7.6]), ([13, 4.4], [13.6, 7.6])):
    m.add(metal, [a[0], a[1], 6.6], [b[0], b[1], 9.4])
for a in (-45, 45):
    m.add(metal, [7.5, 11.6, 7.4], [8.5, 13, 8.6], rot=([8, 13, 8], "z", a))
m.save(M + "horloge_quai")

for n, x0, x1, y0, y1 in (("panneau_porte", 2, 14, 2, 14), ("panneau_quai", 2, 14, 10, 22), ("panneau_sortie", 1, 15, 2, 14)):
    m = bloc(n); metal = m.mat(0)
    cadre(m, metal, x0, x1, y0, y1)
    if n == "panneau_quai":
        m.add(metal, [6, 0, 6], [10, 0.8, 10])
    else:
        m.add(metal, [6, 15.4, 6], [10, 16, 10])
    m.save(M + n)

m = bloc("pilier"); p = m.mat(0)
for y0, y1 in ((0, 1), (1, 1.8), (14.2, 15), (15, 16)):
    e = 1 if y0 in (0, 15) else 0.5
    m.add(p, [4 - e, y0, 4 - e], [12 + e, y1, 12 + e])
m.save(M + "pilier")

m = bloc("potelet"); f = m.mat(0)
m.add(f, [5.8, 1, 5.8], [10.2, 1.8, 10.2])
m.add(f, [7.2, 15, 7.2], [8.8, 16, 8.8])
for y in (4, 11):
    m.add(f, [6.7, y - 1, 6.7], [9.3, y - 0.4, 9.3])
m.save(M + "potelet")

m = bloc("poubelle_quai"); metal, s = m.mat(0), m.mat(1)
for y in (3, 12):
    m.add(metal, [4.2, y, 4.2], [11.8, y + 0.6, 11.8])
for x, z in ((4, 4), (11.2, 4), (4, 11.2), (11.2, 11.2)):
    m.add(metal, [x, 13, z], [x + 0.8, 15, z + 0.8])
m.add(metal, [3.6, 15, 3.6], [12.4, 16, 12.4])                                  # couvercle
m.save(M + "poubelle_quai")

m = bloc("sieges_attente"); fer = m.mat(0)
for x in (0.4, 7.7, 15):
    m.add(fer, [x, 8, 4], [x + 0.6, 8.6, 10])
    m.add(fer, [x, 6, 4], [x + 0.6, 8, 4.8])
for x in (1, 13):
    m.add(fer, [x - 0.5, 0, 5.5], [x + 2.5, 0.6, 10.5])
m.save(M + "sieges_attente")

m = bloc("tapis_bagages"); metal = m.mat(1, "up")
for z in (1, 4.2, 7.4, 10.6, 13.8):
    m.add(metal, [0, 7, z], [16, 7.3, z + 1.2], skip="down")                    # lamelles du tapis
m.save(M + "tapis_bagages")

m = bloc("garde_corps"); f = m.mat(0)
for x in (0, 14.2):
    m.add(f, [x, 0, 6], [x + 1.8, 0.6, 10])
    bolts(m, f, [(x + 0.6, 6.3), (x + 0.6, 9.1)], 0.6)
m.add(f, [0, 16, 7], [16, 16.8, 9])
m.save(M + "garde_corps")

sheet([(n, [(M + n, (0, 0, 0))]) for n in NOMS], "pilote-autres/planches/lapapeterie_mtr_3d.png")
