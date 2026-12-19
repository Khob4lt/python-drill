# Python Drill

Révision éclair du langage Python sur téléphone (PWA, hors ligne).

- `questions/*.json` et `lessons/*.json` : le contenu (7 thèmes : str, list, dict, set, loop, err, flow). Types `output` (que s'affiche-t-il ?) et `blank` (compléter `___`).
- `python3 tools/verify.py` : exécute chaque question dans un vrai Python et refuse toute réponse fausse, et toute fonction utilisée par une question sans être expliquée dans sa section de cours (bloc « Rappels »). **À lancer après toute modification des questions.**
- `engine.js` : moteur de répétition espacée (à écrire, voir `ENGINE.md`).
- `app.js` / `style.css` / `index.html` : interface.
- `sw.js` : cache hors ligne. **Incrémenter `VERSION` et ajouter tout nouveau fichier à `FILES`** à chaque modification, sinon le téléphone garde l'ancienne version.

Test local : `python3 -m http.server 8000 --bind 0.0.0.0` puis `http://<IP du PC>:8000` sur le téléphone (même Wi-Fi).
