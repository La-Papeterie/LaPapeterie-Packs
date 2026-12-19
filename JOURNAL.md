# Journal des modifications - Packs

Entrées les plus récentes en haut. Voir `CLAUDE.md` : lire après chaque pull, compléter après chaque push.

- 19/12/2026 - Yahiito (+Claude) : pièces et billets redessinés d'après les vrais euros (bords, carte d'Europe, globe, fenêtres/portails, holo ; 1 € = centre argent, 2 € = centre or). Redessinés à la main dans tools/MoneyGen.java, aucune image officielle utilisée. Dans build/ seulement, pas installé ni testé.
- 19/12/2026 - Yahiito (+Claude) : lot Économie/Casino (tools/MoneyGen.java : 8 pièces, 7 billets, 8 jetons avec valeur). Copiés dans build/ avec la télécommande, pas encore zippés ni installés (en attente de « installe »). Pas testé en jeu. ComfyUI non démarré, Blockbench indisponible : rendu logiciel.
- 19/12/2026 - Yahiito (+Claude) : télécommande 512 (tools/RemoteGen.java, pour Multimédia 1.0.20 : façade dans les 192 px de gauche). Aperçu dans pilote-multimedia/remote/, pas encore dans le pack (à valider), pas testé. Cartes : positions déjà compatibles avec 1.0.20, rien changé.
- 19/12/2026 - Yahiito (+Claude) : enceinte Bluetooth redessinée d'après les UV du modèle 1.0.19 (tools/EnceinteGen.java + enceinte_faces.js, avec rendu logiciel de contrôle). Zip Réaliste 512x512 installé dans Minecolonie-test. Les modèles allumé/éteint sont identiques (pas de rendu « allumé » distinct). Pas testé en jeu.
- 19/12/2026 - Yahiito (+Claude) : Réaliste 512x512 rezippé et installé dans Minecolonie-test (avec Multimédia 1.0.18) : tranche/dos/écran iPhone, dalle LED, néon, or et cuir rouge, imprimante, face du stroboscope. Retiré du pack les models/item/iphone_*.json qui écrasaient ceux du mod. Pas testé en jeu. Les autres packs (build/) surchargent encore les anciens modèles d'iPhone. CD (dj_cd.png, textures/block) ajouté au zip ensuite ; le mod ne l'utilise pas encore.
- 19/12/2026 - Yahiito (+Claude) : DiscGen (dj_cd.png des platines DJ, 32 à 512 + réaliste, dans pilote-multimedia/cd/). Pas dans les packs ni l'instance, pas testé ; le rendu côté mod est à faire par Multimédia.
- 19/12/2026 - Yahiito (+Claude) : DeviceGen (imprimante : façade, côtés, dessus, papier ; face du stroboscope). Aperçu dans pilote-multimedia/appareils/, pas dans le pack, pas testé. strobe_tube pas refait.
- 19/12/2026 - Yahiito (+Claude) : Réaliste 512x512, travail en cours poussé. Fait : ToolGen (5 outils, dans build/ et zip de Minecolonie-test), LedGen (dalle LED, néon), IphoneGen (tranche mate sombre, bord du dos adouci, sans liseré d'écran), MatGen (or et cuir rouge assagis). Pas fini : corrections LED/iPhone/matières pas copiées dans le pack ; reste micro, imprimante, boîtier, stroboscope, bouteilles, écrans, scène. Pas testé : rendu 3D/en jeu (Blockbench indisponible). Télécommande et enceinte Bluetooth : bugs de modèle (voir REPRISE.md).
- 19/12/2026 - Yahiito (+Claude) : pack Réaliste 512x512, lot 3 : cartes (identité, permis, abonnement, billet d'entrée, SIM) via tools/CardGen.java. Identité/permis : champs laissés vides (le nom est écrit par le mod, Multimédia 1.0.16, quand le pack est « realiste »). Abonnement sans numéro ni nom. Copiées dans build/, pas dans les zips ni l'instance. Rendu en jeu non vérifié.
- 19/12/2026 - Yahiito (+Claude) : pack Réaliste 512x512, lot 2 : 5 iPhone (dos 512x1024 avec plaque caméra et logo de l'OS en relief, tranche alu, écran de verrouillage, lentille) via tools/IphoneGen.java. Copiés dans build/ (pas dans les zips ni l'instance). Pas testé en jeu (coins arrondis, raccord plaque/dos à vérifier).
- 19/12/2026 - Yahiito (+Claude) : nouveau pack « Réaliste 512x512 » (sans PBR, séparé du pack PBR). Lot 1 Multimédia refait en rendu procédural (tools/PilotGen.java, MatGen.java) : dessus de table DJ, AirPods en main, cuir, feutre, velours, bois, béton ciré, glace, feuille d'or, peinture poudrée. Membranes d'enceinte aux 6 tailles (tools/SpeakerGen.java). Pas encore dans les zips ni l'instance (en attente de validation). Reste : objets à mise en page précise (téléphones, cartes, outils, imprimante, boîtier, stroboscope…) puis les autres mods.

## Reprise du journal (historique récent tiré de git)

- 18/12/2026 - Yahiito : Packs 1.2.0 : icônes d'items refaites pour chaque pack
- 16/12/2026 - Yahiito : Shader façon Complementary : ombres, reflet du soleil, AO, rayons, eau
- 16/12/2026 - Yahiito : Shader : brume beaucoup plus légère
- 15/12/2026 - Yahiito : Ultra = textures d'origine en 512 ; pack Réaliste (PBR) ; shader Réaliste
- 15/12/2026 - Yahiito : Générateur des packs La Papeterie (Low, High, Very High, Ultra)
