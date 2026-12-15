# La Papeterie - Packs de ressources et shader

Les mods **La Papeterie** livrent leurs textures en **64x64**. Les autres définitions sont des packs de ressources à part (onglet *Releases*) :

| Pack | Contenu |
|---|---|
| La Papeterie - Low 32x32 | textures d'origine en 32x32 |
| La Papeterie - High 128x128 | 128x128 |
| La Papeterie - Very High 256x256 | 256x256 |
| La Papeterie - Ultra 512x512 | les textures d'origine en 512x512 |
| La Papeterie - Réaliste | textures **redessinées de façon réaliste** en 512x512 + cartes LabPBR (normales, reflets, lumières) |
| La Papeterie - Réaliste Shader | shader Iris/OptiFine : lumières colorées, reflets, halo des lumières et écrans, sol mouillé sous la pluie |

Un seul pack de définition à la fois (Low, High, Very High, Ultra **ou** Réaliste), en haut de la liste dans *Options > Packs de ressources*. Le pack Réaliste se combine avec « La Papeterie - Réaliste PBR 512x » (jeu de base) et avec le shader (Iris + Sodium). FlenixRoads s'arrête à 256x256 (son Ultra et son Réaliste = son Very High). ArchitectureCraft n'a que le Low.

Le shader se pose dans `shaderpacks/` (dézippé ou en .zip) et s'active dans Iris. Il n'a pas d'ombres portées (pas de shadow map) : ciel, soleil, lumière des blocs et émission sont calculés d'après les cartes du pack Réaliste.

## Générer

Les textures dessinées à la main sont dans `source/<mod>/lapapeterie_quality/` (non versionné : copies des anciens dossiers des mods, toujours dans leur historique git).

```bash
javac -d tools/out tools/PackGen.java tools/RealisteGen.java tools/fr/lapapeterie/qualite/client/realistic/*.java
java -Xmx8G -cp tools/out PackGen ../Repos build                                  # Low, High, Very High, Ultra, Réaliste
java -Xmx6G -cp tools/out RealisteGen "build/La Papeterie - Réaliste" "build/La Papeterie - Réaliste"   # + cartes PBR
node tools/verify.js ../Repos build                                                # complétude
```
Le shader est dans `shader/`.
