# CitizenNuit

Mod serveur pour Minecraft 1.21.1 / NeoForge 21.1.215.

## Dépendance
- Serene Seasons 10.1.0.8 ou version 1.21.1 compatible.
- GlitchCore, requis par Serene Seasons.

## Commandes administrateur
- `/citizennuit stade 1` : active l'événement, force l'hiver Serene Seasons et la nuit permanente.
- `/citizennuit stade 2` : autorise environ 70 % des tentatives naturelles d'apparition des animaux.
- `/citizennuit stade 3` : environ 45 %.
- `/citizennuit stade 4` : environ 20 %.
- `/citizennuit stade 5` : environ 5 %.
- `/citizennuit status` : affiche l'état.
- `/citizennuit stop` : restaure l'heure, la règle du cycle jour/nuit et la saison précédentes.

L'événement agit sur l'Overworld. Les animaux déjà présents ne sont pas supprimés. Les tentatives d'apparition naturelles sont filtrées ; les œufs, les spawners et les apparitions non naturelles ne sont pas concernés.

L'état et le stade sont sauvegardés dans les données du monde et réappliqués après redémarrage.
