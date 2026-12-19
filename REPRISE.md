# Reprise du travail (état au 19/12/2026, Yahiito + Claude)

Lire aussi le `JOURNAL.md` de chaque dépôt.

## Fait et poussé
- **Multimedia** : 1.0.15 à 1.0.17 (table de DJ sans rectangles gris, membranes d'enceinte, titulaire écrit sur carte d'identité et permis avec le pack Réaliste). Jar 1.0.17 dans les modpacks Minecolonie et Fabric.
- **Packs** : nouveau pack « Réaliste 512x512 » sans PBR : lot 1 (matières, dessus DJ, AirPods), iPhone, cartes. Outils dans `tools/`. Les textures générées sont dans `build/` (non versionné, local au PC de Yahiito).
- **Site** : éditeur de règles par instance + envoi des mods, en ligne, testés sur « Test ArdaCraft ».
- **Launcher** : 1.0.32 publié (règles vérifier / ignorer).
- `CLAUDE.md` + `JOURNAL.md` dans chaque dépôt de mod et dans Packs.

## En cours (retours de test en jeu du 19/12, pas terminés)
Mod Multimedia (modèles et code) :
1. Télécommande en main : touches invisibles.
2. iPhone vu de dos moche (liserés blancs sur la tranche, bords en escalier).
3. Carte d'identité / permis : infos du titulaire invisibles (à revérifier avec 1.0.17, le test était sur 1.0.15).
4. AirPods : modèle 3D en main, invisibles dans les oreilles.
5. Enceinte buguée.
6. LED à refaire (rose/blanc plat, surexposé).
7. Lattes de bois : retirer le fond noir.
8. Points de permis : retirés seulement quand l'amende est payée ou prélevée (y compris après contestation) ; rien si annulée ; jamais si la plaque ne correspond à personne. Code : `com/minephone/server/ServerPermit.java`.

Textures (pack Réaliste 512x512) :
- Outils (`config_tool`, `sound_tool`, `outil_voirie`, `outil_adresse`, `zone_meteo`) : générés (`tools/ToolGen.java`), dans `build/` et dans le zip installé dans Minecolonie-test ; pas encore validés.
- Corrections après test (tranche/dos/écran iPhone, dalle LED, néon, or et cuir rouge) : générées dans `pilote-multimedia/{iphone,led,mat}/` seulement, pas dans `build/` ni l'instance, à valider.
- Télécommande (béton vanilla dans le modèle) et enceinte Bluetooth (UV jusqu'à 23 au lieu de 16) : à corriger côté mod, pas côté textures. Anneaux LED des enceintes : dessinés par le code.
- Imprimante et face du stroboscope : générées (`tools/DeviceGen.java`, `pilote-multimedia/appareils/`), à valider.
- Reste : microphone (atlas), boîtier, strobe_tube, bouteilles, écrans, appareils de scène, puis les autres mods (pas Electricity).
- Noms : quand le pack PBR (blocs vanilla) sera renommé « Réaliste PBR » par Yahiito, renommer « Réaliste 512x512 » en « Réaliste ».

## Pas testé
- Tout ce qui précède en jeu depuis Multimedia 1.0.3 (hors retours ci-dessus), Temps 1.0.4, MTS fusionné.
- Mise à jour du launcher 1.0.29 vers 1.0.32, et un vrai lancement avec des règles.
- Site : option « Remplacer l'ancienne version », affichage sur téléphone, suppression d'un utilisateur.

## Points d'attention
- L'instance « Minecolonie - Test » avait encore Multimedia 1.0.15 (jeu ouvert, jar verrouillé) : y mettre le 1.0.17 ou plus récent, un seul jar `lapapeterie_multimedia`.
- Casino, MTR, PersoManager : `fabric/build.gradle` modifié localement (chemins), ne pas pousser.
- Aucune instance réelle n'a de règles ; avec des règles, seul le « vérifié » est installé (lister les `blueprints` de Minecolonie).
- Les anciennes conversations de mods pointent vers un dossier supprimé ; les dépôts sont dans `La Papeterie/Repos/`.
