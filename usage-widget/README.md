# Claude Usage — widget Android

Widget 2 cases (5 heures / Hebdo) : un cercle qui se remplit avec l'utilisation, % restant au centre, heure de reset en dessous.

## Installer
1. Télécharger `ClaudeUsage.apk` sur le téléphone et l'ouvrir (autoriser « sources inconnues » pour le navigateur/gestionnaire de fichiers).
2. Ouvrir **Claude Usage** → « Se connecter à claude.ai » (ou coller le cookie `sessionKey`).
3. Écran d'accueil : appui long → Widgets → Claude Usage.

Toucher le widget = mise à jour. Sinon Android le met à jour toutes les 30 min.

## Limites
Les données viennent de `claude.ai/api/organizations/{org}/usage`, une adresse **non documentée** : elle peut changer ou être bloquée sans préavis.

## Compiler
`gradle assembleDebug` (SDK Android 34, `local.properties` avec `sdk.dir`).
