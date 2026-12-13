# Citizen Starter (`citizenstarter`)

Kit de bienvenue du royaume pour le serveur Citizen — NeoForge 21.1.215 / Minecraft 1.21.1 / Java 21.

Dès qu'un joueur est **recensé** (fiche validée dans Citizen Economy par un employé de la couronne ou un admin), il reçoit **une seule fois** :

- **500 écus** sur son compte en banque (transaction officielle visible dans son historique : « Prime de bienvenue du royaume ») ;
- **5 lettres vierges** et **5 beuglantes vierges** (Hibou Postal) dans son inventaire (au sol si l'inventaire est plein).

Un joueur recensé pendant qu'il est hors ligne reçoit son kit à sa prochaine connexion (vérification toutes les 5 secondes).
L'identifiant de la transaction est fixe par joueur : même si la sauvegarde du mod était perdue, les 500 écus ne peuvent pas être versés deux fois.

## Installation
Mettre `citizenstarter-x.y.z.jar` dans `mods/` du serveur, à côté de `citizeneconomy` et `hiboupostal`. Côté joueur, il est inoffensif (aucun contenu client).

## Réglages — `world/serverconfig/citizenstarter-server.toml`
| Clé | Défaut | Rôle |
|---|---|---|
| `actif` | `true` | Active le kit |
| `po` | `500` | Écus versés (0 = aucun) |
| `sourceArgent` | `CREATION` | `CREATION` = argent neuf ; `TRESORERIE` = prélevé dans la trésorerie royale (si vide, nouvel essai toutes les 5 min) |
| `objets` | `["hiboupostal:blank_letter=5", "hiboupostal:blank_beuglante=5"]` | Objets donnés |
| `recompenserDejaRecenses` | `true` | `false` = les joueurs recensés avant l'installation ne reçoivent rien |

## Commandes (OP)
- `/citizenstarter info <joueur>` — a-t-il reçu son kit ?
- `/citizenstarter reset <joueur>` — il pourra recevoir un nouveau kit (argent compris)
- `/citizenstarter donner <joueur>` — donne le kit tout de suite, même sans recensement

## Compilation
GitHub Actions compile Citizen Economy depuis son dépôt (pour la liaison seulement), puis ce mod, et publie le `.jar` en Release.
