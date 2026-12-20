"""Véhicules : borne préfecture. Usage : python tools/modeles/vehicules.py"""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, load, sheet

V = "lapapeterie_vehicules:block/"
# Depuis Véhicules 1.7.0 : la pompe posée est dessinée par le code, le radar a son propre modèle (radar_fixe_cabine) :
# le pack ne surcharge que leurs textures (tools/comfy_meubles.py). Seule la borne est remodelée ici.
# --------------------------------------------------------------- borne préfecture
t = {"particle": V + "prefecture_cote", "face": V + "prefecture_face", "cote": V + "prefecture_cote"}
b = Model(t, open=True)
METAL, BLEU, NOIR = [0.4, 4.4, 3, 11], [1, 14.4, 7, 15.6], [4, 5.2, 9, 5.8]
b.box([1, 0, 2], [15, 1, 14], "cote", BLEU)                                      # socle
b.box([2, 1, 3.5], [14, 4, 13], "cote", [0, 11, 16, 16], skip="down")            # pied en retrait
b.box([0.5, 4, 3], [15.5, 15.2, 13], "cote", [0, 0, 16, 12], per={"north": ("face", [0, 0, 16, 16])})
b.box([0, 15.2, 1.4], [16, 16, 13.5], "cote", BLEU)                              # casquette
for x in (0.5, 14.8):
    b.box([x, 4, 2.3], [x + 0.7, 15.2, 3], "cote", BLEU, skip="south")           # joues
for y in (6, 7.2, 8.4):
    b.box([4, y, 13], [12, y + 0.5, 13.25], "cote", NOIR, skip="north")          # ouïes au dos
b.save(V + "borne_prefecture")

for m in (b,):
    assert all(0 <= v <= 16 for e in m.m["elements"] for v in e["from"] + e["to"]), "hors du cube"

sheet([("radar en cabine (textures)", [(V + "radar_fixe_cabine", (0, 0, 0))]), ("borne préfecture", [(V + "borne_prefecture", (0, 0, 0))])],
      "pilote-autres/planches/lapapeterie_vehicules_3d.png")
