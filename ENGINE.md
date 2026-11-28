# Le moteur de répétition espacée (à écrire par toi dans `engine.js`)

## Le principe en 4 lignes
Une question que tu rates doit revenir vite. Une question que tu réussis doit revenir
de plus en plus tard. Pour ça, chaque question a un **état** (« boîte » + « prochaine date
de révision »), mis à jour après chaque séance.

## Méthode de Leitner (la plus simple)
- 5 boîtes numérotées de 1 à 5. Une question neuve est en boîte 1.
- Bonne réponse : elle monte d'une boîte. Mauvaise réponse : retour en boîte 1.
- Chaque boîte a un délai avant la prochaine révision, par ex. `[0, 1, 3, 7, 16]` jours.
- Une question est **échue** quand `now >= prochaine date`.

## Les 3 fonctions à écrire (contrat complet dans les commentaires de `engine.js`)
| Fonction | Reçoit | Doit renvoyer |
|---|---|---|
| `pickSession(ids, states, n, now)` | tous les ids, les états, nb voulu, l'heure | liste d'au plus `n` ids |
| `review(cardState, correct, now)` | ancien état (ou `undefined`), bon/faux, l'heure | le nouvel état (objet JSON) |
| `mastery(cardState, now)` | l'état (ou `undefined`), l'heure | un nombre entre 0 et 1 |

L'état est un simple objet, par ex. `{ box: 2, due: 1764400000000 }`. L'appli le stocke
telle quelle : tu choisis les champs.

## Étapes conseillées (une à la fois)
1. `review` : à partir de `{box, due}`, calculer la nouvelle boîte et la nouvelle date
   (1 jour = `24 * 3600 * 1000` ms).
2. `mastery` : `box / 5`, et 0 si la question est inconnue.
3. `pickSession` : d'abord les échues (les plus en retard en premier), puis les nouvelles
   pour compléter jusqu'à `n`.
4. Test : ouvre la console du navigateur (F12) sur le PC et appelle `Engine.review(undefined, true, Date.now())`.

Dis-moi quand tu veux que je relise ton code : je te montre les erreurs, je ne réécris pas.
