"""Véhicules : pompe à essence, radar fixe, borne préfecture. Usage : python tools/modeles/vehicules.py
Pompe : le mod dessine écran, prix et pistolets sur la façade (z=4, x 2.4..13.6, y 3.5..30) : rien ne doit la dépasser."""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, load, sheet

V = "lapapeterie_vehicules:block/"
# --------------------------------------------------------------- pompe à essence
t = {"particle": V + "pompe_cote", "face": V + "pompe_face", "cote": V + "pompe_cote", "dessus": V + "pompe_dessus"}
p = Model(t, load(V + "pompe_a_essence"))
ALU, ROUGE, NOIR = [1, 14.2, 15, 15.8], [1, 0.2, 15, 1.8], [6.3, 6.3, 7.7, 13]   # zones de pompe_cote
p.box([0.5, 0, 2.5], [15.5, 1, 13.5], "dessus", [0, 0, 16, 1.5])
p.box([1, 1, 3], [15, 2, 13], "cote", ALU)
p.box([2.4, 2, 4], [13.6, 30, 12], "cote", [0, 0, 16, 16], per={"north": ("face", [0, 0, 16, 16])}, skip="down")
for x in (1.6, 13.6):                                                            # joues rouges arrondies
    p.box([x, 2, 4.4], [x + 0.8, 30, 5.6], "cote", ROUGE)
    p.box([x, 2, 10.4], [x + 0.8, 30, 11.6], "cote", ROUGE)
    p.box([x + 0.15, 2, 4], [x + 0.65, 30, 4.4], "cote", ALU)
    p.box([x + 0.15, 2, 11.6], [x + 0.65, 30, 12], "cote", ALU)
for y in (4, 5.2, 6.4, 7.6):                                                     # ouïes d'aération au dos
    p.box([4, y, 12], [12, y + 0.5, 12.25], "cote", NOIR, skip="north")
p.box([3.2, 10, 12], [12.8, 27, 12.3], "cote", ALU, skip="north")                # trappe de service
p.box([11.6, 18, 12.3], [12.2, 20, 12.6], "cote", NOIR, skip="north")
p.box([1.2, 30, 3.4], [14.8, 30.6, 12.6], "cote", ALU)                           # auvent
p.box([0.8, 30.6, 3], [15.2, 31.6, 13], "cote", ROUGE, per={"up": ("dessus", [0, 0, 16, 16])})
p.box([1.6, 31.6, 4], [14.4, 32, 12], "dessus", [0, 0, 16, 16])
p.box([14.4, 14, 6], [15.4, 20, 10], "cote", NOIR)                               # support du pistolet latéral
p.box([15, 18.5, 7], [15.9, 22, 8.6], "cote", ALU)
p.box([15.2, 21.5, 7.3], [15.7, 22.6, 8.3], "cote", ROUGE)
p.box([14.8, 17, 7.6], [15.3, 18.6, 8.2], "cote", NOIR)
p.box([15.1, 3, 7.4], [15.6, 14, 8.4], "cote", NOIR)                             # flexible
p.box([13.8, 2.6, 7.4], [15.6, 3.2, 8.4], "cote", NOIR)
p.save(V + "pompe_a_essence")

# --------------------------------------------------------------- radar fixe (cabine sur mât)
t = {"particle": V + "radar_cote", "face": V + "radar_face", "cote": V + "radar_cote"}
r = Model(t)
GRIS, SOMBRE, JAUNE = [1, 1, 6, 6], [8.6, 2.2, 9.4, 8.8], [1.2, 11.6, 4.2, 14.8]
r.box([3, 0, 3], [13, 0.8, 13], "cote", GRIS)
for x in (3.6, 11.4):                                                            # boulons
    for z in (3.6, 11.4):
        r.box([x, 0.8, z], [x + 1, 1.3, z + 1], "cote", SOMBRE, skip="down")
r.box([5.5, 0.8, 5.5], [10.5, 2, 10.5], "cote", GRIS, skip="down")
r.box([5.8, 2, 5.8], [10.2, 5, 10.2], "cote", GRIS)
r.box([5.5, 2.6, 5.5], [10.5, 3.6, 10.5], "cote", JAUNE)
r.box([2, 5, 3], [14, 15, 13], "cote", [0, 0, 16, 16], per={"north": ("face", [0, 0, 16, 16])})
r.box([1.5, 15, 2.2], [14.5, 16, 13.5], "cote", SOMBRE)                          # casquette
for x in (1.5, 14):
    r.box([x, 5, 2.6], [x + 0.5, 15, 3.4], "cote", SOMBRE)
r.box([1.5, 4.4, 2.6], [14.5, 5, 3.4], "cote", SOMBRE)
for x, y in ((3.2, 9.6), (7.2, 9.6)):                                            # pare-soleil des objectifs
    r.box([x, y + 2.9, 2.2], [x + 3.4, y + 3.3, 3], "cote", SOMBRE, skip="south")
for x in (1.7, 14):
    r.box([x, 7, 5], [x + 0.3, 13, 11], "cote", SOMBRE)
r.box([5, 16, 6], [11, 16.4, 10], "cote", GRIS)
r.save(V + "radar_fixe")

# --------------------------------------------------------------- borne préfecture
t = {"particle": V + "prefecture_cote", "face": V + "prefecture_face", "cote": V + "prefecture_cote"}
b = Model(t)
METAL, BLEU, NOIR = [0.4, 4.4, 3, 11], [1, 14.4, 7, 15.6], [4, 5.2, 9, 5.8]
b.box([1, 0, 2], [15, 1, 14], "cote", BLEU)
b.box([2, 1, 3.5], [14, 4, 13], "cote", [0, 11, 16, 16], skip="down")
b.box([0, 4, 3], [16, 16, 13], "cote", [0, 0, 16, 12], per={"north": ("face", [0, 0, 16, 16])})
b.box([0, 16, 2.2], [16, 16.8, 13], "cote", BLEU)                                 # casquette au-dessus de l'écran
for x in (0, 15.3):
    b.box([x, 4, 2.2], [x + 0.7, 16, 3], "cote", BLEU)
b.box([0.7, 3.2, 1.6], [15.3, 4, 3], "cote", METAL)                            # tablette
b.box([9.8, 2.2, 2.6], [13.8, 3, 3.5], "cote", NOIR)                           # fente à documents
for y in (6, 7.2, 8.4):
    b.box([4, y, 13], [12, y + 0.5, 13.25], "cote", NOIR, skip="north")
b.save(V + "borne_prefecture")

sheet([("pompe à essence", [(V + "pompe_a_essence", (0, 0, 0))]), ("radar fixe", [(V + "radar_fixe", (0, 0, 0))]),
       ("borne préfecture", [(V + "borne_prefecture", (0, 0, 0))])], "pilote-autres/planches/lapapeterie_vehicules_3d.png")
