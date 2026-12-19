// Service worker : met l'appli en cache pour qu'elle marche sans réseau.
// À chaque modification de fichier, incrémenter VERSION pour que le téléphone recharge tout.
const VERSION = "v10";
const FILES = [
  "./", "index.html", "style.css", "app.js", "engine.js", "manifest.webmanifest",
  "icons/icon-192.png", "icons/icon-512.png",
  "questions/index.json", "questions/str.json", "questions/list.json",
  "questions/dict.json", "questions/set.json", "questions/loop.json",
  "questions/err.json", "questions/flow.json",
  "lessons/str.json", "lessons/list.json", "lessons/dict.json", "lessons/set.json", "lessons/loop.json",
  "lessons/err.json", "lessons/flow.json",
];

self.addEventListener("install", (e) => {
  e.waitUntil(caches.open(VERSION).then((c) => c.addAll(FILES)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (e) => {
  e.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== VERSION).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

// Cache d'abord, réseau en secours.
self.addEventListener("fetch", (e) => {
  e.respondWith(caches.match(e.request).then((hit) => hit || fetch(e.request)));
});
