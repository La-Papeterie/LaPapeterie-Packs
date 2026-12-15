# La Papeterie - Packs de ressources

Les mods **La Papeterie** livrent leurs textures en **64x64**. Les autres définitions sont des packs de ressources à part (onglet *Releases*) :

| Pack | Définition |
|---|---|
| La Papeterie - Low 32x32 | 32x32 |
| La Papeterie - High 128x128 | 128x128 |
| La Papeterie - Very High 256x256 | 256x256 |
| La Papeterie - Ultra 512x512 | 512x512 (textures « réalistes » redessinées) |

Un seul de ces quatre packs à la fois, placé en haut de la liste dans *Options > Packs de ressources*. FlenixRoads s'arrête à 256x256 (son Ultra = son Very High). ArchitectureCraft n'a que le Low.

## Générer les packs

Les textures dessinées à la main sont dans `source/<mod>/lapapeterie_quality/` (non versionné : copies des anciens dossiers des mods, toujours dans leur historique git).

```bash
javac -d tools/out tools/PackGen.java tools/fr/lapapeterie/qualite/client/realistic/*.java
java -Xmx8G -cp tools/out PackGen ../Repos build            # tous les packs
node tools/verify.js ../Repos build                          # vérifie la complétude
```
