"""Meubles PersoManager et radar (Véhicules 1.7.0) : textures réalistes ComfyUI à partir de celles des mods.
Façades en 512, côtés en 256, radar en 128 (atlas des blocs presque plein). Usage : python tools/comfy_meubles.py"""
import glob, os, subprocess
src = open("tools/comfy_retouche.py", encoding="utf-8").read().rsplit("\nmain()", 1)[0]
exec(src)                                                    # run, java, PROMPT, PACK, JDK

def jdk(*a):
    subprocess.run([os.path.join(JDK, a[0]), *a[1:]], check=True)

jdk("javac", "-encoding", "UTF-8", "-d", CLS, "tools/Retouche.java", "tools/Agrandir.java")
P = "../Repos/LaPapeterie-PersoManager-main/src/main/resources/assets/persomanager/textures/block/"
V = "../Repos/LaPapeterie-Vehicules-main/src/main/resources/assets/lapapeterie_vehicules/textures/block/"
BOIS = "painted wooden wardrobe cabinet, visible wood grain, raised door panels, small brass handles"
JOBS = []
for f in sorted(glob.glob(P + "*.png")):
    n = os.path.basename(f)
    facade = n.endswith(("_upper.png", "_lower.png"))
    mat = BOIS + (", framed glass mirror" if n == "armoire_upper.png" else ", a framed dark sign with a cream clothing icon" if n.startswith("dressing") and n.endswith("upper.png") else "")
    if not facade:
        mat = "painted wooden planks, vertical boards with thin grooves, visible wood grain"
    JOBS.append((f, "persomanager", n, 512 if facade else 256, mat, "c"))
for n, mat in (("gris", "brushed light grey powder coated steel"), ("sombre", "dark grey powder coated steel"),
               ("pied", "galvanized steel pole metal"), ("vitre", "black smoked protective glass with one diagonal reflection"),
               ("flash", "white ribbed flash lamp diffuser glass")):
    JOBS.append((V + "radar_%s.png" % n, "lapapeterie_vehicules", "radar_%s.png" % n, 128, mat, "tc"))
pairs = []
for f, mod, n, size, mat, flags in JOBS:
    big = "%s/grand/%s_%s" % (CLS, mod, n)
    jdk("java", "-cp", CLS, "Agrandir", f, big, str(size))
    dst = os.path.join(PACK, mod, "textures", "block", n)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    ai = run(big, PROMPT.format(mat=mat), "rt_meuble_%s_%s" % (mod, n[:-4]))
    java("post", big, ai, dst, flags, "")
    pairs.append("%s|%s|%s" % (f, dst, n[:-4]))
    print(n, flush=True)
open(CLS + "/meubles.txt", "w").write("\n".join(pairs))
java("planche", "pilote-autres/planches/meubles_comfy.png", CLS + "/meubles.txt")
