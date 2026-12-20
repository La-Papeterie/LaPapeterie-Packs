"""Économie : détails ajoutés aux 14 blocs (le mod dessine écrans et marchandises : faces d'écran et étagères inchangées).
Usage : python tools/modeles/economie.py"""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, load, sheet

E = "lapapeterie_economie:block/"

def keys(m, mat, x, y, z, nx, nz, step=1.1, size=0.8):
    for i in range(nx):
        for j in range(nz):
            m.add(mat, [x + i * step, y, z + j * step], [x + i * step + size, y + 0.25, z + j * step + size], skip="down")

def feet(m, mat, x0, x1, z0, z1, h=0.4):
    for x in (x0, x1 - 1):
        for z in (z0, z1 - 1):
            m.add(mat, [x, 0, z], [x + 1, h, z + 1], skip="up")

# borne DAB : joues de confidentialité, auvent, cadre d'écran, fentes en relief, socle
m = Model.extend(E + "borne_dab", True)
sombre, clair = m.mat("bandeau", "west"), m.mat("caisson", "west")
m.add(sombre, [1.5, 0, 2.5], [14.5, 1, 13.5])
for x in (1.2, 14):
    m.add(clair, [x, 15.5, 1], [x + 0.8, 30, 3])
    m.add(sombre, [x, 30, 1], [x + 0.8, 32, 3])
m.add(sombre, [2, 30.6, 0.8], [14, 31.6, 2])
m.add(sombre, [2, 29.8, 2.6], [14, 30.2, 3], skip="south")
m.add(sombre, [2, 22.1, 2.4], [14, 22.6, 3], skip="south")
for a, b in (([3, 16.5, 2.5], [8, 17.2, 3]), ([10, 17, 2.5], [13, 18.4, 3]), ([4, 19.6, 2.5], [12, 20.2, 3])):
    m.add(sombre, a, b, skip="south")
m.add(clair, [3, 3, 2.7], [13, 12, 3], skip="south")                              # porte du coffre
m.add(sombre, [11.5, 7, 2.3], [12.2, 9, 2.7], skip="south")
m.save(E + "borne_dab")

# caisses : pieds, clavier en relief, lèvre du tiroir, support d'écran
for n in ("caisse", "caisse_tpe"):
    m = Model.extend(E + n)
    sombre, touche, papier = m.mat("screen_panel", "west"), m.mat("keypad", "up"), m.mat("receipt")
    feet(m, sombre, 2.5, 13.5, 3, 13)
    keys(m, m.mat("drawer_handle"), 4.3, 4.5, 4.3, 4, 3)
    m.add(sombre, [6.5, 4, 10.2], [9.5, 4.8, 11.8], skip="down")
    m.add(sombre, [3, 12, 9.8], [13, 12.5, 12.2])
    m.add(papier, [10.6, 7.5, 5.8], [12.4, 8.6, 6.1])
    z = (1.6, 2) if n == "caisse" else (14, 14.4)
    m.add(sombre, [3, 3, z[0]], [13, 3.5, z[1]])
    m.save(E + n)

# caisse automatique : cadre d'écran, douchette, sacs, terminal
m = Model.extend(E + "caisse_auto", True)
noir, alu = m.mat("dos_ecran", "south"), m.mat("socle", "up")
for x in (0.6, 14.9):
    m.add(noir, [x, 22.5, 5.6], [x + 0.5, 31, 6])
m.add(noir, [0.6, 31, 5.6], [15.4, 31.5, 6], skip="")
m.add(noir, [0.6, 22.2, 5.6], [15.4, 22.6, 6])
m.add(noir, [6.5, 10, 6.4], [9.5, 11, 6.9], skip="south")
keys(m, alu, 6.4, 19.5, 3.7, 3, 1)
for x in (12.5, 15):
    m.add(alu, [x, 12, 2], [x + 0.4, 14.5, 9])
m.add(alu, [12.5, 14.5, 5], [15.4, 14.9, 5.6])
for x, z in ((0.8, 1.3), (14.4, 1.3), (0.8, 11.9), (14.4, 11.9)):
    m.add(noir, [x, 0.5, z], [x + 0.8, 0.9, z + 0.8], skip="down")
m.save(E + "caisse_auto")

# distributeur (bloc opaque : le cube reste plein)
t = load(E + "distributeur")["textures"]
m = Model({"particle": t["side"], "front": t["front"], "side": t["side"], "top": t["top"]})
alu, bleu, noir = ("side", [0.4, 5, 2, 11]), ("top", [1, 1, 15, 3]), ("side", [3, 9, 13, 9.5])
m.box([0, 0, 0], [16, 16, 16], "side", [0, 0, 16, 16], per={"north": ("front", [0, 0, 16, 16]), "up": ("top", [0, 0, 16, 16])})
m.add(bleu, [-0.3, 16, -1.4], [16.3, 17, 16.3])
for x in (-0.3, 15.5):
    m.add(alu, [x, 0, -1], [x + 0.8, 16, 0], skip="south")
m.add(alu, [0.5, 4.6, -1], [15.5, 5.2, 0], skip="south")
m.add(noir, [0.5, 12.8, -0.5], [15.5, 13.3, 0], skip="south")
m.add(noir, [-0.3, -0.01, -0.3], [16.3, 0.8, 16.3], skip="down")
m.save(E + "distributeur")

# monnayeur : fentes, sébile, boutons
m = Model.extend(E + "monnayeur", True)
sombre, corps = m.mat("mon_cap"), m.mat("mon_body", "west")
m.add(sombre, [5, 2, 3], [11, 2.5, 4], skip="south")
for x in (5, 10.5):
    m.add(sombre, [x, 2.5, 3.2], [x + 0.5, 4, 4], skip="south")
m.add(sombre, [6, 6.2, 3.6], [10, 6.6, 4], skip="south")
for x in (3, 12):
    m.add(corps, [x, 1.05, 3.6], [x + 1, 14, 4], skip="south")
keys(m, corps, 5.5, 15, 6, 4, 3, 1.3, 0.9)
m.save(E + "monnayeur")

# TPE : écran en retrait, touches, lecteur
m = Model.extend(E + "tpe")
corps, clair = m.mat("tpe_body", "west"), m.mat("tpe_printer", "up")
for x in (5, 10.6):
    m.add(corps, [x, 0.5, 6.6], [x + 0.4, 5.6, 7], skip="south")
m.add(corps, [5, 3.4, 6.6], [11, 3.8, 7], skip="south")
for i in range(3):
    for j in range(3):
        m.add(clair, [6.3 + i * 1.3, 1.5 + j * 0.6, 6.6], [7.2 + i * 1.3, 1.9 + j * 0.6, 7], skip="south")
m.add(clair, [6.5, 6.5, 8], [9.5, 7.4, 8.4])
m.save(E + "tpe")

# étagère, gondole, rayonnage : équerres sous les tablettes et rebords (les hauteurs des tablettes ne bougent pas)
for n, mat, ys, x0, x1, front, back in (("etagere", "board_middle", (0, 7.5, 15), 1.3, 14.3, 2, 15),
                                        ("gondole", "board_mid", (5, 10), 1.3, 14.3, 2, 14.5),
                                        ("rayonnage_mural", "board_1", (5, 10), 1.6, 14.0, 2, 13)):
    m = Model.extend(E + n, True)
    bord = m.mat(mat, "north")
    for y in ys[1 if n == "etagere" else 0:]:
        for x in (x0, x1):
            m.add(bord, [x, y - 0.6, back - 8], [x + 0.4, y, back])
            m.add(bord, [x, y - 1.8, back - 3], [x + 0.4, y - 0.6, back])
    for y in ys:
        m.add(bord, [x0, y + 1, back - 0.4], [x1 + 0.4, y + 1.5, back])
    m.save(E + n)

# étal : chapeaux de pieds, chevrons, clous
m = Model.extend(E + "etal", True)
bois, fonce = m.mat("panier1_avant"), m.mat("pied_av_g")
for x in (0.3, 14.3):
    for z, h in ((0.8, 13), (13.8, 14)):
        m.add(fonce, [x, h, z], [x + 1.4, h + 0.5, z + 1.4])
        m.add(fonce, [x, 0, z], [x + 1.4, 0.6, z + 1.4])
for y, z in ((4.9, 1.6), (10.9, 8.1)):
    m.add(fonce, [1.5, y, z], [14.5, y + 0.4, z + 0.2])
    for x in (2, 7.8, 13.6):
        m.add(fonce, [x, y - 0.8, z], [x + 0.4, y + 1.2, z + 0.2])
m.save(E + "etal")

# frigo : grille de ventilation, charnières, éclairage, pieds
for n in ("frigo", "frigo_ouvert"):
    m = Model.extend(E + n, True)
    cadre, sombre = m.mat("handle"), m.mat("sign", "south")
    for y in (0.2, 0.7):
        m.add(cadre, [2, y, 0.6], [14, y + 0.25, 1], skip="south")
    z = (0.2, 1) if n == "frigo" else (0.2, 0.9)
    for y in (3, 27):
        m.add(cadre, [0.6, y, z[0]], [1.6, y + 1.6, z[1]])
    m.add(cadre, [1.2, 32 - 0.8, 2], [14.8, 32, 3])
    for x in (0.3, 14.5):
        for zz in (1.5, 14):
            m.add(cadre, [x, 0, zz], [x + 1.2, 0.3, zz + 1.2], skip="up")
    m.save(E + n)

# portant : montants et patins (extrémités seulement : les raccords restent ouverts)
for n, x in (("portant_gauche", 0), ("portant_droite", 15)):
    m = Model.extend(E + n, True)
    acier = m.mat("post_a" if x == 0 else m.m["elements"][0]["name"])
    for z in (2, 12.6):
        m.add(acier, [x, 0, z], [x + 1, 0.35, z + 1.4])
    m.add(acier, [x + 0.15, 24, 7.15], [x + 0.85, 24.8, 8.85])
    m.save(E + n)

# portique antivol : semelles, lampes, barrettes
m = Model.extend(E + "portique_antivol", True)
socle, lampe = m.mat("foot_l", "up"), m.mat("cap_l", "north")
for x in (0, 14):
    m.add(socle, [x - 0.3, 0, 4.2], [x + 2.3, 0.4, 11.8])
    m.add(lampe, [x + 0.4, 16.05, 7], [x + 1.6, 16.8, 9])
    for y in (3, 8, 13):
        m.add(socle, [x - 0.15, y, 6.3], [x + 2.15, y + 0.4, 9.7])
m.save(E + "portique_antivol")

NOMS = "borne_dab caisse caisse_tpe caisse_auto distributeur monnayeur tpe etagere gondole rayonnage_mural etal frigo portant portique_antivol".split()
def parts(n):
    extra = {"etagere": ["_gauche", "_droite"], "gondole": ["_gauche", "_droite"], "portant": ["_gauche", "_droite"]}.get(n, [])
    return [(E + n + s, (0, 0, 0)) for s in [""] + extra]
sheet([(n, parts(n)) for n in NOMS], "pilote-autres/planches/lapapeterie_economie_3d.png")
