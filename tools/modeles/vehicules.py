"""Véhicules : pompe à essence, radar fixe, borne préfecture. Usage : python tools/modeles/vehicules.py
Pompe : le mod dessine écran, prix et pistolets sur la façade (z=4, x 2.4..13.6, y 3.5..30) : rien ne doit la dépasser."""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, load, sheet

V = "lapapeterie_vehicules:block/"
# --------------------------------------------------------------- pompe à essence
t = {"particle": V + "pompe_cote", "face": V + "pompe_face", "cote": V + "pompe_cote", "dessus": V + "pompe_dessus"}
p = Model(t, load(V + "pompe_a_essence"), open=True)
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
# bloc opaque dans le mod : le cube reste plein, le relief est ajouté autour
SOMBRE, JAUNE, GRIS = [8.6, 2.2, 9.4, 8.8], [1.2, 11.6, 4.2, 14.8], [1, 1, 6, 6]
r.box([0, 0, 0], [16, 16, 16], "cote", [0, 0, 16, 16], per={"north": ("face", [0, 0, 16, 16])})
for x, y, x2, y2 in ((2, 6.6, 7.6, 12.2), (6.8, 6.6, 12.4, 12.2)):              # bagues et pare-soleil des objectifs
    r.box([x, y2 - 0.5, -1.2], [x2, y2, 0], "cote", SOMBRE, skip="south")
    r.box([x, y, -0.5], [x + 0.5, y2 - 0.5, 0], "cote", SOMBRE, skip="south")
    r.box([x2 - 0.5, y, -0.5], [x2, y2 - 0.5, 0], "cote", SOMBRE, skip="south")
    r.box([x, y - 0.5, -0.5], [x2, y, 0], "cote", SOMBRE, skip="south")
for x, x2 in ((-0.4, 0.6), (15.4, 16.4)):                                        # cornières
    r.box([x, 0, -0.4], [x2, 16, 0.6], "cote", SOMBRE)
    r.box([x, 0, 15.4], [x2, 16, 16.4], "cote", SOMBRE)
r.box([-0.6, 16, -1.6], [16.6, 16.8, 16.6], "cote", GRIS)                        # casquette
r.box([-0.4, -0.01, -0.4], [16.4, 0.8, 16.4], "cote", SOMBRE, skip="down")       # plinthe
r.box([6, 16.8, 6], [10, 17.6, 10], "cote", JAUNE)
r.save(V + "radar_fixe")

# --------------------------------------------------------------- borne préfecture
t = {"particle": V + "prefecture_cote", "face": V + "prefecture_face", "cote": V + "prefecture_cote"}
b = Model(t)
METAL, BLEU, NOIR = [0.4, 4.4, 3, 11], [1, 14.4, 7, 15.6], [4, 5.2, 9, 5.8]
b.box([0, 0, 0], [16, 16, 16], "cote", [0, 0, 16, 16], per={"north": ("face", [0, 0, 16, 16])})
b.box([-0.3, 16, -1.2], [16.3, 16.8, 16.3], "cote", BLEU)                        # casquette
for x, x2 in ((-0.3, 0.5), (15.5, 16.3)):
    b.box([x, 1, -0.5], [x2, 16, 0], "cote", BLEU, skip="south")
b.box([-0.3, 0, -0.5], [16.3, 1, 16.3], "cote", BLEU, skip="down")               # plinthe
b.box([8.8, 0.9, -1], [14.8, 1.6, 0], "cote", METAL, skip="south")               # tablette du clavier
b.box([1, 5.6, -0.5], [15, 6.1, 0], "cote", METAL, skip="south")                 # rebord de l'écran
b.box([1.2, 1.2, -0.6], [7.8, 1.8, 0], "cote", NOIR, skip="south")               # bac à documents
b.save(V + "borne_prefecture")

sheet([("pompe à essence", [(V + "pompe_a_essence", (0, 0, 0))]), ("radar fixe", [(V + "radar_fixe", (0, 0, 0))]),
       ("borne préfecture", [(V + "borne_prefecture", (0, 0, 0))])], "pilote-autres/planches/lapapeterie_vehicules_3d.png")
