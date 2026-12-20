"""MultimediaAndMore : détails ajoutés aux modèles du mod (façade = petits z). Les surfaces d'écran dessinées par le mod
ne sont pas touchées (détails au dos). Usage : python tools/modeles/multimedia.py"""
import sys
sys.path.insert(0, "tools/modeles")
from lib import Model, load, sheet

M = "multimedia:block/"
NOMS = []

def bloc(n, i=0):
    """Modèle étendu + matière de l'élément i."""
    NOMS.append(n)
    m = Model.extend(M + n, True)
    return m, m.mat(i)

def vis(m, mat, x0, x1, z0, z1, y, t=0.6):
    for x in (x0, x1 - t):
        for z in (z0, z1 - t):
            m.add(mat, [x, y, z], [x + t, y + 0.3, z + t], skip="down")

def pieds(m, mat, x0, x1, z0, z1, h=0.6):
    for x in (x0, x1 - 1.2):
        for z in (z0, z1 - 1.2):
            m.add(mat, [x, 0, z], [x + 1.2, h, z + 1.2], skip="up")

def fentes(m, mat, face, x0, x1, y0, n, pas=1.2):
    """Ouïes au dos (face = z du dos)."""
    for i in range(n):
        m.add(mat, [x0, y0 + i * pas, face], [x1, y0 + i * pas + 0.45, face + 0.25], skip="north")

# comptoirs de bar (6 styles x droit, angle rentrant, angle sortant) : repose-pieds sur consoles, moulures
for style in ("", "_industrial", "_light", "_lounge", "_marble", "_marble_black"):
    for forme in ("", "_inner", "_outer"):
        m, bois = bloc("bar_counter%s%s" % (style, forme), 0)
        chrome = m.mat(len(m.m["elements"]) - 1 if not forme else 2 if forme == "_outer" else 3)
        x1 = 13.5 if forme == "_outer" else 14 if forme == "_inner" else 16
        x0 = 0
        m.add(chrome, [x0, 3, 0.4], [x1, 3.7, 1.1])
        for x in (1.5, 7.5, min(x1 - 1.5, 13.5)):
            m.add(chrome, [x, 3.1, 1.1], [x + 0.6, 3.6, 2], skip="south")
        for y in (5.5, 12.6):
            m.add(bois, [x0, y, 1.6], [x1, y + 0.6, 2], skip="south")
        for x in (0.2, 5.4, 10.6):
            if x + 0.4 < x1:
                m.add(bois, [x, 6.1, 1.7], [x + 0.4, 12.6, 2], skip="south")
        m.save(M + "bar_counter%s%s" % (style, forme))

m, corps = bloc("box_internet"); ant = m.mat(1)
pieds(m, ant, 3.3, 12.7, 5.3, 10.7, 0.4)
for i in range(5):
    m.add(ant, [5 + i * 1.3, 1.6, 4.75], [5.5 + i * 1.3, 2.1, 5], skip="south")
for x in (4, 11):
    m.add(ant, [x - 0.15, 10.5, 9.35], [x + 1.15, 11, 10.65])
fentes(m, ant, 11, 5, 11, 1, 2, 0.9)
m.save(M + "box_internet")

m, corps = bloc("dj_booth"); metal = m.mat(1)
for x in (1.2, 10.2):                                                          # platines
    m.add(metal, [x, 14, 3.5], [x + 4.6, 14.5, 9.5])
    m.add(corps, [x + 0.8, 14.5, 4.2], [x + 3.8, 14.8, 8.2])
    m.add(metal, [x + 2, 14.8, 5.9], [x + 2.6, 15.1, 6.5])
for i in range(3):
    for j in range(3):
        m.add(metal, [7 + i * 0.9, 14.5, 4 + j * 1.6], [7.5 + i * 0.9, 15.1, 4.5 + j * 1.6], skip="down")
for x in (0, 15.4):
    m.add(metal, [x, 0, 0.5], [x + 0.6, 12, 1], skip="south")
m.add(metal, [0.6, 8, 0.6], [15.4, 8.6, 1], skip="south")
m.save(M + "dj_booth")

m, corps = bloc("imprimante"); papier = m.mat(1)
m.add(corps, [2.5, 6, 4], [8, 6.5, 8])                                          # pupitre
for i in range(3):
    m.add(papier, [3 + i * 1.4, 6.5, 5], [4 + i * 1.4, 6.8, 6], skip="down")
m.add(corps, [3, 6, 12.2], [13, 11, 13], skip="")
fentes(m, corps, 13, 4, 12, 1.5, 3)
pieds(m, corps, 2.3, 13.7, 3.3, 12.7, 0.3)
m.save(M + "imprimante")

m, corps = bloc("ticket_machine"); metal = m.mat(1)
m.add(metal, [1.6, 15.6, 1], [14.4, 16.8, 14.4])                                # casquette
for x in (1.6, 13.8):
    m.add(metal, [x, 1, 1.4], [x + 0.6, 15.6, 2], skip="south")
m.add(metal, [3, 3, 1.2], [13, 3.6, 2], skip="south")                           # réceptacle
fentes(m, metal, 14, 4, 12, 3, 4)
m.save(M + "ticket_machine")

m, corps = bloc("urinal"); chrome = m.mat(2)
m.add(corps, [3, 13.6, 8.4], [13, 14.6, 16])
m.add(corps, [3, 2, 8], [4, 13.6, 9], skip="south")
m.add(corps, [12, 2, 8], [13, 13.6, 9], skip="south")
m.add(chrome, [7, 14.6, 12], [9, 15.4, 13])
m.add(chrome, [7.3, 0, 13.8], [8.7, 2, 15.2])                                   # siphon
m.save(M + "urinal")

m, chrome = bloc("vip_table"); or_ = m.mat(2)
m.add(chrome, [5.5, 1, 5.5], [10.5, 1.6, 10.5])
m.add(chrome, [6, 5, 6], [10, 6, 10])
for a, b in (([0.6, 0.6], [15.4, 1]), ([0.6, 15], [15.4, 15.4]), ([0.6, 1], [1, 15]), ([15, 1], [15.4, 15])):
    m.add(or_, [a[0], 6, a[1]], [b[0], 7.3, b[1]])
m.save(M + "vip_table")

m, chrome = bloc("champagne_bucket")
for y in (0, 7.4):
    m.add(chrome, [3.6, y, 3.6], [12.4, y + 0.8, 4.2])
    m.add(chrome, [3.6, y, 11.8], [12.4, y + 0.8, 12.4])
    m.add(chrome, [3.6, y, 4.2], [4.2, y + 0.8, 11.8])
    m.add(chrome, [11.8, y, 4.2], [12.4, y + 0.8, 11.8])
for x, y, z in ((4.6, 8, 5), (9.6, 8, 4.8), (5, 8, 9.6), (10, 8, 9.2)):          # glaçons
    m.add(chrome, [x, y, z], [x + 1.6, y + 1.3, z + 1.6], rot=([x + 0.8, y, z + 0.8], "y", 22.5))
m.save(M + "champagne_bucket")

for n, haut in (("flame_machine", 9), ("co2_jet", None), ("pyro_fountain", None)):
    m, a = bloc(n); metal = m.mat(1)
    vis(m, metal, 2.8, 13.2, 2.8, 13.2, 1)
    for x in (1.8, 13.4):
        m.add(metal, [x, 2.5, 6], [x + 0.8, 5.5, 10])                            # poignées
    fentes(m, metal, 13, 5, 11, 2, 3)
    m.save(M + n)

m, corps = bloc("laser"); metal = m.mat(3)
pieds(m, metal, 3.3, 12.7, 3.3, 12.7, 0.3)
m.add(metal, [5, 1, 1.4], [11, 1.5, 3], skip="south")
m.add(metal, [5, 4.5, 1.4], [11, 5, 3], skip="south")
fentes(m, metal, 13, 4.5, 11.5, 1, 4, 1.1)
m.save(M + "laser")

m, corps = bloc("stage_light"); metal = m.mat(3)
for x in (2.8, 12.2):
    m.add(metal, [x, 2, 6.5], [x + 1, 8, 9.5])                                   # lyre
    m.add(metal, [x - 0.2, 6.5, 7], [x + 1.2, 8, 9])
vis(m, metal, 3.2, 12.8, 3.2, 12.8, 2)
m.save(M + "stage_light")

m, fume = bloc("smoke_machine"); metal = m.mat(2)
m.add(metal, [5.8, 1.8, 0], [10.2, 6.2, 0.5])
for x in (1.2, 14):
    m.add(metal, [x, 4, 4], [x + 0.8, 5, 12])
fentes(m, metal, 14, 4, 12, 2, 4, 1.1)
m.save(M + "smoke_machine")

m, corps = bloc("strobe"); metal = m.mat(1)
for a, b in (([2.2, 4.2], [13.8, 4.8]), ([2.2, 11.2], [13.8, 11.8])):
    m.add(metal, [a[0], 3, a[1]], [b[0], 6.2, b[1]])
vis(m, metal, 2.2, 13.8, 2.2, 13.8, 3)
m.save(M + "strobe")

m, corps = bloc("sink"); chrome = m.mat(3)
for x in (2.6, 8.4):
    m.add(chrome, [x + 3.6 if x < 8 else x, 6, 6.6], [x + 4.6 if x < 8 else x + 1, 9, 7], skip="south")
for a, b in (([2, 7], [14, 7.8]), ([2, 13.2], [14, 14]), ([2, 7.8], [2.8, 13.2]), ([13.2, 7.8], [14, 13.2])):
    m.add(m.mat(1), [a[0], 15, a[1]], [b[0], 15.6, b[1]])                        # rebord de la vasque
for x in (5.8, 9.4):
    m.add(chrome, [x, 15, 14], [x + 0.8, 16, 15])
m.save(M + "sink")

m, porc = bloc("toilet"); chrome = m.mat(4)
for x in (5, 10):
    m.add(porc, [x, 5, 0.6], [x + 1, 6.5, 1.5])
m.add(porc, [2.8, 16, 11.8], [13.2, 16.8, 16])                                   # couvercle du réservoir
m.add(chrome, [12.2, 13, 11.4], [13.2, 13.6, 12])
for x in (4.4, 10.8):
    m.add(chrome, [x, 0, 7], [x + 0.8, 0.5, 8])
m.save(M + "toilet")

m, sfront = bloc("speaker"); metal = m.mat(1)
for y in (2, 14.8):
    for x in (1.7, 13.3):
        m.add(metal, [x, y - 0.2 if y > 5 else y, 1.5], [x + 1, y + 1, 2.5])      # coins
        m.add(metal, [x, y - 0.2 if y > 5 else y, 13.5], [x + 1, y + 1, 14.5])
for x in (1.6, 14):
    m.add(metal, [x, 7, 6], [x + 0.4, 10, 10])
m.save(M + "speaker")

m, velours = bloc("cinema_seat"); corps, or_ = m.mat(4), m.mat(7)
for x in (-0.1, 14):
    m.add(velours, [x, 10, 1.5], [x + 2.1, 10.8, 13])                            # accoudoirs rembourrés
for x in (4.4, 7.7, 11):
    m.add(velours, [x, 5, 12.6], [x + 0.6, 15, 13], skip="south")                # capitonnage
m.add(or_, [6.5, 12, 16], [9.5, 13.5, 16.3])
for x in (0.3, 14.5):
    m.add(corps, [x, 0, 0.5], [x + 1.2, 0.6, 15.5])
m.save(M + "cinema_seat")

m, chrome = bloc("bar_stool"); cuir = m.mat(6)
m.add(chrome, [5, 0.5, 5], [11, 1.2, 11])
m.add(chrome, [6.5, 9.8, 6.5], [9.5, 11, 9.5])
for a, b in (([3.3, 3.3], [12.7, 3.8]), ([3.3, 12.2], [12.7, 12.7]), ([3.3, 3.8], [3.8, 12.2]), ([12.2, 3.8], [12.7, 12.2])):
    m.add(chrome, [a[0], 11.2, a[1]], [b[0], 11.8, b[1]])
m.add(cuir, [5, 13.5, 5], [11, 14, 11])
m.save(M + "bar_stool")

for n in ("bar_shelf", "glass_shelf"):
    m, bois = bloc(n)
    m.add(bois, [-0.0, 15.6, 8.4], [16, 16, 9])                                  # corniche et chants
    m.add(bois, [1, 7.6, 8.6], [15, 9.4, 9], skip="south")
    m.add(bois, [1, 0, 8.6], [15, 2, 9], skip="south")
    for x in (0.2, 15.2):
        m.add(bois, [x, 0, 8.5], [x + 0.6, 16, 9], skip="south")
    m.save(M + n)

m, sofa = bloc("vip_sofa_base"); velours, or_ = m.mat(1), m.mat(3)
for x in (0.3, 8.1):                                                             # coussins
    m.add(velours, [x, 7, 1], [x + 7.6, 7.8, 12])
    m.add(velours, [x + 0.2, 8.5, 11], [x + 7.4, 15, 12])
for x in (3.5, 11.5):
    m.add(or_, [x, 12, 10.7], [x + 0.8, 12.8, 11], skip="south")
m.save(M + "vip_sofa_base")

for n in ("camera", "mic_stand", "pole_base", "ticket_scanner", "beer_tap"):
    m, a = bloc(n)
    pied = m.m["elements"][0]
    (x0, _, z0), (x1, h, z1) = pied["from"], pied["to"]
    vis(m, a, x0 + 0.3, x1 - 0.3, z0 + 0.3, z1 - 0.3, h)
    cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
    if n != "beer_tap":
        m.add(a, [cx - 1.6, h, cz - 1.6], [cx + 1.6, h + 0.8, cz + 1.6])          # embase du mât
    m.save(M + n)

for n in ("tv", "tv_flat", "tv_small", "tv_large", "monitor"):
    m, metal = bloc(n)
    dos = max((e for e in m.m["elements"] if e["to"][0] - e["from"][0] > 8 and e["to"][1] - e["from"][1] > 6), key=lambda e: e["to"][2])
    (x0, y0, _), (x1, y1, z) = dos["from"], dos["to"]
    cx, h = (x0 + x1) / 2, y1 - y0
    m.add(metal, [cx - 4, y0 + h * 0.2, z], [cx + 4, y0 + h * 0.75, z + 0.6], skip="north")   # capot électronique
    for i in range(4):
        y = y0 + h * (0.28 + i * 0.11)
        m.add(metal, [cx - 3, y, z + 0.6], [cx + 3, y + 0.4, z + 0.85], skip="north")
    m.save(M + n)

sheet([(n, [(M + n, (0, 0, 0))]) for n in NOMS if not (n.startswith("bar_counter_") and not n.startswith("bar_counter_marble"))],
      "pilote-autres/planches/multimedia_3d.png")
