# La Papeterie - Packs de ressources et shader

Les mods **La Papeterie** livrent leurs textures en **64x64**. Les autres définitions sont des packs de ressources à part (onglet *Releases*) :

| Pack | Contenu |
|---|---|
| La Papeterie - Low 32x32 | textures d'origine en 32x32 |
| La Papeterie - High 128x128 | 128x128 |
| La Papeterie - Very High 256x256 | 256x256 |
| La Papeterie - Ultra 512x512 | les textures d'origine en 512x512 |
| La Papeterie - Réaliste | textures **redessinées de façon réaliste** en 512x512, vêtements, modèles 3D + effets LabPBR (normales, reflets, lumières). À utiliser avec Iris |
| La Papeterie - Réaliste Shader | shader Iris/OptiFine : lumières colorées, reflets, halo des lumières et écrans, sol mouillé sous la pluie |

Un seul pack de définition à la fois (Low, High, Very High, Ultra **ou** Réaliste), en haut de la liste dans *Options > Packs de ressources*. Le pack Réaliste se combine avec « La Papeterie - Réaliste PBR 512x » (jeu de base) et avec le shader (Iris + Sodium). FlenixRoads s'arrête à 256x256 (son Ultra et son Réaliste = son Very High). ArchitectureCraft n'a que le Low.

Le shader se pose dans `shaderpacks/` (dézippé ou en .zip) et s'active dans Iris. Il n'a pas d'ombres portées (pas de shadow map) : ciel, soleil, lumière des blocs et émission sont calculés d'après les cartes du pack Réaliste.

## Version 1.4.0

Un seul pack pour les mods : **La Papeterie - Réaliste** (l'ancien « Réaliste 512x512 » et les effets du Réaliste d'origine réunis ; retirer « Réaliste 512x512 » de vos packs). Téléphone en main refait (coins arrondis, plaque caméra et objectifs en relief), barres retirées devant plusieurs modèles, casier à vin corrigé. La release contient aussi « Réaliste PBR 512 » (blocs Minecraft, inchangé).

Pas testé en jeu. Prévu pour Iris + le shader ; avec les cartes d'effets, la mémoire vidéo utilisée est bien plus élevée (zip d'environ 970 Mo).

## Version 1.3.0

Deux fichiers dans la release : « La Papeterie - Réaliste 512x512 » (mods : textures, vêtements, modèles 3D) et « Réaliste PBR 512 » (blocs Minecraft, 79 refaits en photos, le reste en cours). Activer les deux, celui des mods au-dessus. Connus : téléphone en main, barres sur certains modèles.

## Version 1.2.0

Icônes d'items de tous les mods refaites pour chaque pack (Low, High, Very High, Ultra, Réaliste). Les AirPods portés dans les oreilles sont intégrés au mod Multimédia (identiques pour tous).

## Générer

Les textures dessinées à la main sont dans `source/<mod>/lapapeterie_quality/` (non versionné : copies des anciens dossiers des mods, toujours dans leur historique git).

```bash
javac -d tools/out tools/PackGen.java tools/RealisteGen.java tools/fr/lapapeterie/qualite/client/realistic/*.java
java -Xmx8G -cp tools/out PackGen ../Repos build                                  # Low, High, Very High, Ultra, Réaliste
java -Xmx6G -cp tools/out RealisteGen "build/La Papeterie - Réaliste" "build/La Papeterie - Réaliste"   # + cartes PBR
node tools/verify.js ../Repos build                                                # complétude
```
Icônes d'items des mods (383, 5 packs) : refaites par `tools/ItemGen.java` (agrandissement lissé et affiné ; relief, reflets et bords creusés pour Réaliste ; réduction fidèle pour Low), puis copiées dans chaque pack :

```bash
javac -encoding UTF-8 -d tools/out2 tools/ItemGen.java
java -Xmx6G -cp tools/out2 ItemGen ../Repos items-nouveaux    # sortie : items-nouveaux/<pack>/assets/...
```

**Réaliste** (le pack n'est plus effacé par PackGen, sauf `PackGen ../Repos build realiste`). Après une modification, dans cet ordre : scripts de `tools/modeles/`, `sans_barres.py`, `scintillement.py corriger`, `FinitionGen`, `IphoneGen` puis `IphoneCoins` + `iphone3d.py`, et en dernier `RealisteGen` (cartes d'effets + zip).

Le shader est dans `shader/`.
