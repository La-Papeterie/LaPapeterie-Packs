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
        if forme == "_inner":                                                    # angle rentrant : modèle du mod
            m.save(M + "bar_counter%s%s" % (style, forme))
            continue
        d = 0
        for y in (5.5, 12.6):
            m.add(bois, [0, y, 1.6 + d], [x1, y + 0.6, 2 + d], skip="south")
        for x in (0.2, 5.4, 10.6):
            m.add(bois, [x, 6.1, 1.7 + d], [x + 0.4, 12.6, 2 + d], skip="south")
        m.save(M + "bar_counter%s%s" % (style, forme))

# table DJ : deux platines et un mixeur posés sur le plateau (texture tools/PlatineGen.java)
m, corps = bloc("dj_booth")
del m.m["elements"][2]                                                          # ancien pupitre central
m.m["textures"]["dj"] = M + "dj_platine"

def dessus(a, b, x0, z0, zone):
    """Pièce dont le dessus reprend la texture à sa position : (x0, z0) du bloc = coin (zone) de l'image."""
    u, v = zone
    m.box(a, b, "dj", [13, 0, 15, 2], per={"up": ("dj", [u + a[0] - x0, v + a[2] - z0, u + b[0] - x0, v + b[2] - z0])}, skip="down")

for x0 in (0.3, 9.7):
    dessus([x0, 14, 4], [x0 + 6, 14.6, 12], x0, 4, (0, 0))                        # châssis
    for dx, dz in ((2.4, 1.3), (1.3, 2.4), (2.0, 2.0)):                          # disque rond en relief
        dessus([x0 + 2.7 - dx, 14.6, 7.3 - dz], [x0 + 2.7 + dx, 14.85 + dz / 200, 7.3 + dz], x0, 4, (0, 0))
    m.box([x0 + 2.55, 14.85, 7.15], [x0 + 2.85, 15.2, 7.45], "dj", [10, 0, 11, 1], skip="down")  # axe
    m.box([x0 + 4.6, 14.6, 4.4], [x0 + 5.4, 15.3, 5.2], "dj", [10, 0, 12, 2], skip="down")       # pivot du bras
    m.box([x0 + 4.85, 15.0, 4.8], [x0 + 5.15, 15.25, 8.4], "dj", [10, 0, 11, 1], rot=([x0 + 5, 15.1, 4.8], "y", -22.5))
    m.box([x0 + 3.3, 14.85, 7.8], [x0 + 3.9, 15.2, 8.7], "dj", [13, 0, 14, 1])                   # cellule
dessus([6.5, 14, 4], [9.5, 15, 12], 6, 4, (6, 0))                               # mixeur
for x in (7, 9):
    for z in (4.9, 6.2, 7.5):
        m.box([x - 0.3, 15, z - 0.3], [x + 0.3, 15.5, z + 0.3], "dj", [12, 0, 13, 1], skip="down")

def demi_tour(e):
    """Commandes côté DJ (façade nord, celle qui regarde le joueur qui pose) : demi-tour autour du centre."""
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
    e["from"], e["to"] = [round(16 - x1, 3), y0, round(16 - z1, 3)], [round(16 - x0, 3), y1, round(16 - z0, 3)]
    f = e["faces"]
    for a, b in (("north", "south"), ("east", "west")):
        va, vb = f.pop(a, None), f.pop(b, None)
        if vb: f[a] = vb
        if va: f[b] = va
    f["up"]["rotation"] = 180
    if "rotation" in e:
        o = e["rotation"]["origin"]
        e["rotation"]["origin"] = [16 - o[0], o[1], 16 - o[2]]

for e in m.m["elements"][2:]:
    demi_tour(e)
m.save(M + "dj_booth")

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

m, corps = bloc("sink"); chrome = m.mat(3)
for x in (2.6, 8.4):
    m.add(chrome, [x + 3.6 if x < 8 else x, 6, 6.6], [x + 4.6 if x < 8 else x + 1, 9, 7], skip="south")
for a, b in (([2, 7], [14, 7.8]), ([2, 13.2], [14, 14]), ([2, 7.8], [2.8, 13.2]), ([13.2, 7.8], [14, 13.2])):
    m.add(m.mat(1), [a[0], 14, a[1]], [b[0], 14.6, b[1]])                        # rebord de la vasque
for x in (5.8, 9.4):
    m.add(chrome, [x, 14, 14], [x + 0.8, 15, 15])
m.save(M + "sink")

m, porc = bloc("toilet"); chrome = m.mat(4)
m.add(porc, [2.8, 15, 11.8], [13.2, 15.8, 16])                                   # couvercle du réservoir
m.add(chrome, [12.2, 13, 11.4], [13.2, 13.6, 12])
m.save(M + "toilet")

m, velours = bloc("cinema_seat"); corps, or_ = m.mat(4), m.mat(7)
for x in (-0.1, 14):
    m.add(velours, [x, 10, 1.5], [x + 2.1, 10.8, 13])                            # accoudoirs rembourrés
for x in (4.4, 7.7, 11):
    m.add(velours, [x, 5, 12.6], [x + 0.6, 15, 13], skip="south")                # capitonnage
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

# --- reste des blocs : boîtiers de scène, mobilier et objets
def box_de(m, i):
    e = m.m["elements"][i]
    return e["from"] + e["to"]

def fini(m, n):
    m.save(M + n)

for n in ("pole_shaft",):                                             # bagues de la barre
    m, mat = bloc(n)
    x0, y0, z0, x1, y1, z1 = box_de(m, 0)
    cx, cz, r = (x0 + x1) / 2, (z0 + z1) / 2, (x1 - x0) / 2 + 0.3
    for y in (y0, (y0 + y1) / 2, y1 - 0.6):
        m.add(mat, [cx - r, y, cz - r], [cx + r, y + 0.6, cz + r])
    fini(m, n)

m, mat = bloc("pole_top")                                                        # vis de la platine
x0, y0, z0, x1, y1, z1 = box_de(m, 0)
for x in (x0 + 0.4, x1 - 1):
    for z in (z0 + 0.4, z1 - 1):
        m.add(mat, [x, y0 - 0.3, z], [x + 0.6, y0, z + 0.6], skip="up")
fini(m, "pole_top")

for n in ("vip_sofa_arm_left", "vip_sofa_arm_right", "vip_sofa_back_left", "vip_sofa_back_right"):   # bourrelets
    m, mat = bloc(n)
    e = max(m.m["elements"], key=lambda e: e["to"][1])
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
    mat = e["faces"].get("up", next(iter(e["faces"].values())))["texture"][1:], [2, 2, 14, 6]
    if y1 <= 16:
        m.add(mat, [x0 + 0.3, y1, z0 + 0.3], [x1 - 0.3, min(y1 + 0.6, 16.6), z1 - 0.3])
    fini(m, n)

m, mat = bloc("vent_duct")                                                       # brides et rivets
x0, y0, z0, x1, y1, z1 = box_de(m, 0)
for y in (y0 + 0.1, y1 - 0.9):                              # 0,1 en retrait : pas de scintillement
    m.add(mat, [x0 - 0.4, y, z0 - 0.4], [x1 + 0.4, y + 0.8, z1 + 0.4])
fini(m, "vent_duct")

m, mat = bloc("disco_ball")
x0, y0, z0, x1, y1, z1 = box_de(m, 0)
m.add(mat, [7.4, y1, 7.4], [8.6, min(16, y1 + 3), 8.6])
fini(m, "disco_ball")

for n in ("camera_wall", "neon_sign", "neon_logo"):                              # fixations murales
    m, mat = bloc(n)
    e = max(m.m["elements"], key=lambda e: e["to"][2])
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
    for x in (x0 + 0.3, x1 - 1.1):
        for y in (y0 + 0.3, y1 - 1.1):
            m.add(mat, [x, y, z1], [x + 0.8, y + 0.8, min(16, z1 + 0.6) if z1 < 16 else 16.3], skip="north")
    fini(m, n)

sheet([(n, [(M + n, (0, 0, 0))]) for n in NOMS if not (n.startswith("bar_counter_") and not n.startswith("bar_counter_marble"))],
      "pilote-autres/planches/multimedia_3d.png")
