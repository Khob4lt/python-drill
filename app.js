// Interface de Python Drill. Le moteur de répétition est dans engine.js.
const KEY = "pydrill.v1";
const SESSION_SIZE = 10;
const app = document.getElementById("app");

let themes = [];     // [{theme, title, questions}]
let byId = {};       // id -> question
let lessons = {};    // theme -> [sections]
let sectionOf = {};  // id de question -> {theme, section}
let save = load();   // { cards: {id: cardState}, days: ["YYYY-MM-DD", ...] }

// ---------- stockage ----------
function load() {
  try { return JSON.parse(localStorage.getItem(KEY)) || { cards: {}, days: [] }; }
  catch { return { cards: {}, days: [] }; }
}
function persist() { localStorage.setItem(KEY, JSON.stringify(save)); }

function today() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}
function streak() {
  // jours consécutifs jusqu'à aujourd'hui (ou hier si on n'a pas encore joué aujourd'hui)
  const days = new Set(save.days);
  const d = new Date();
  if (!days.has(today())) d.setDate(d.getDate() - 1);
  let n = 0;
  for (;;) {
    const k = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    if (!days.has(k)) return n;
    n++;
    d.setDate(d.getDate() - 1);
  }
}

// ---------- utilitaires ----------
const esc = (s) => s.replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));
const rich = (s) => esc(s).replace(/`([^`]+)`/g, "<code>$1</code>");
function shuffled(a) { return a.map((v) => [Math.random(), v]).sort((x, y) => x[0] - y[0]).map((x) => x[1]); }

// ---------- accueil ----------
// Thèmes abordés : cours ouvert, ou au moins une question déjà répondue.
function seenThemes() {
  const seen = new Set(save.opened || []);
  themes.forEach((t) => { if (t.questions.some((q) => save.cards[q.id])) seen.add(t.theme); });
  return themes.filter((t) => seen.has(t.theme));
}
function markOpened(name) {
  save.opened = save.opened || [];
  if (!save.opened.includes(name)) { save.opened.push(name); persist(); }
}

function home() {
  const now = Date.now();
  const seen = seenThemes();
  const total = Object.keys(byId).length;
  const rows = themes.map((t) => {
    const m = t.questions.reduce((s, q) => s + Engine.mastery(save.cards[q.id], now), 0) / t.questions.length;
    return `<button class="theme" data-theme="${t.theme}">
      <b>${esc(t.title)}</b><small>${t.questions.length} questions</small>
      <div class="bar"><i style="width:${Math.round(m * 100)}%"></i></div></button>`;
  }).join("");
  app.innerHTML = `
    <h1>Python Drill</h1>
    <p class="sub">${total} questions · série : ${streak()} jour(s)</p>
    ${seen.length
      ? `<button class="btn" id="quick">Séance rapide (${SESSION_SIZE})</button>
         <p class="center">sur les thèmes abordés : ${seen.length}/${themes.length}</p>`
      : '<p class="center">Commence par un thème : la séance rapide portera ensuite sur les thèmes abordés.</p>'}
    <p class="prompt">Ou un thème :</p>${rows}`;
  if (seen.length) document.getElementById("quick").onclick = () => start(seen.flatMap((t) => t.questions.map((q) => q.id)));
  app.querySelectorAll(".theme").forEach((b) => {
    b.onclick = () => themePage(b.dataset.theme);
  });
}

// ---------- page d'un thème ----------
function themePage(name) {
  markOpened(name);
  const t = themes.find((x) => x.theme === name);
  const secs = lessons[name] || [];
  app.innerHTML = `
    <div class="top"><button id="back" aria-label="Retour">←</button><span></span></div>
    <h1>${esc(t.title)}</h1>
    <p class="sub">${secs.length} sections de cours · ${t.questions.length} questions</p>
    ${secs.length ? '<button class="btn" id="course">Lire le cours</button>' : ""}
    <button class="btn ${secs.length ? "ghost" : ""}" id="drill">S'exercer (${SESSION_SIZE})</button>`;
  document.getElementById("back").onclick = home;
  if (secs.length) document.getElementById("course").onclick = () => course(name);
  document.getElementById("drill").onclick = () => start(t.questions.map((q) => q.id));
}

// ---------- cours ----------
// Fiche d'une fonction ou méthode : ce qu'elle fait, attend, renvoie, modifie, et ses erreurs.
function apiCard(a) {
  const row = (label, t) => (t ? `<dt>${label}</dt><dd>${rich(t)}</dd>` : "");
  return `<div class="card"><code class="sig">${esc(a.sig)}</code><p>${rich(a.does)}</p><dl>
    ${row("Attend", a.takes)}${row("Renvoie", a.returns)}${row("Effet", a.effect)}${row("Erreurs", a.raises)}</dl></div>`;
}

// Une section = un mini-cours : but, fonctionnement, exemples commentés, pièges, à retenir.
function sectionHTML(sec) {
  const block = (cls, label, body) => `<div class="blk ${cls}"><h3>${label}</h3>${body}</div>`;
  const exs = sec.examples.map((e) =>
    `<pre>${esc(e.code)}</pre><p class="out">→ ${esc(e.out)}</p>` +
    (e.note ? `<p class="note">${rich(e.note)}</p>` : "")).join("");
  const traps = (sec.pitfalls || []).map((t) => `<li>${rich(t)}</li>`).join("");
  return `<section id="sec-${sec.id}"><h2>${esc(sec.title)}</h2>
    ${block("goal", "🎯 À quoi ça sert", `<p>${rich(sec.goal)}</p>`)}
    ${block("how", "⚙️ Comment ça marche", sec.how.map((t) => `<p>${rich(t)}</p>`).join(""))}
    ${sec.api ? block("api", "🧰 Fonctions et méthodes", sec.api.map(apiCard).join("")) : ""}
    ${sec.reminders ? block("remind", "🔁 Rappels", `<ul>${sec.reminders.map((t) => `<li>${rich(t)}</li>`).join("")}</ul>`) : ""}
    ${block("ex", "💡 Exemples commentés", exs)}
    ${traps ? block("trap", "⚠️ Pièges", `<ul>${traps}</ul>`) : ""}
    ${block("keep", "📌 À retenir", `<p>${rich(sec.remember)}</p>`)}</section>`;
}

function course(name) {
  const t = themes.find((x) => x.theme === name);
  app.innerHTML = `
    <div class="top"><button id="back" aria-label="Retour">←</button><span>${esc(t.title)}</span></div>
    ${lessons[name].map(sectionHTML).join("")}
    <button class="btn" id="drill">S'exercer (${SESSION_SIZE})</button>`;
  document.getElementById("back").onclick = () => themePage(name);
  document.getElementById("drill").onclick = () => start(t.questions.map((q) => q.id));
  window.scrollTo(0, 0);
}

// Fiche de cours affichée par-dessus la question en cours (l'état de la séance est conservé)
function openSheet(qid) {
  const ref = sectionOf[qid];
  if (!ref) return;
  const sec = lessons[ref.theme].find((s) => s.id === ref.section);
  const d = document.createElement("div");
  d.className = "sheet";
  d.innerHTML = `<div class="top"><button aria-label="Fermer">✕</button><span>Cours</span></div>${sectionHTML(sec)}
    <button class="btn ghost">Retour à la question</button>`;
  d.querySelectorAll("button").forEach((b) => { b.onclick = () => d.remove(); });
  document.body.appendChild(d);
}

// ---------- séance ----------
function start(pool) {
  const ids = Engine.pickSession(pool, save.cards, SESSION_SIZE, Date.now());
  if (!ids.length) return home();
  const s = { queue: ids.slice(), total: ids.length, done: 0, firstTry: {}, retried: new Set() };
  next(s);
}

function next(s) {
  if (!s.queue.length) return finish(s);
  ask(s, byId[s.queue.shift()]);
}

function ask(s, q) {
  const order = shuffled(q.choices.map((c, i) => ({ c, ok: i === q.answer })));
  const prompt = q.type === "blank" ? "Complète le code (___) :" : "Que s'affiche-t-il ? (ou quelle erreur ?)";
  app.innerHTML = `
    <div class="top"><span>${s.done}/${s.total}</span><button id="quit" aria-label="Quitter">✕</button></div>
    <p class="prompt">${prompt}</p>
    <pre>${esc(q.code)}</pre>
    ${q.type === "blank" ? `<p class="prompt">Ce code doit afficher :</p><pre class="expect">${esc(q.result)}</pre>` : ""}
    <div id="choices">${order.map((o, i) => `<button class="choice" data-i="${i}">${esc(o.c)}</button>`).join("")}</div>
    <div id="after"></div>`;
  document.getElementById("quit").onclick = home;
  app.querySelectorAll(".choice").forEach((b) => {
    b.onclick = () => answer(s, q, order, +b.dataset.i);
  });
}

function answer(s, q, order, picked) {
  const good = order[picked].ok;
  if (!(q.id in s.firstTry)) s.firstTry[q.id] = good;
  app.querySelectorAll(".choice").forEach((b, i) => {
    b.disabled = true;
    if (order[i].ok) b.classList.add("ok");
    else if (i === picked) b.classList.add("ko");
  });
  if (q.type === "blank") {
    app.querySelector("pre").textContent = q.code.replace("___", q.choices[q.answer]);
  }
  // une erreur au 1er essai remet la question en fin de séance (une seule fois)
  const requeued = !good && !s.retried.has(q.id);
  if (requeued) { s.retried.add(q.id); s.queue.push(q.id); } else s.done++;
  document.getElementById("after").innerHTML = `
    <div class="why ${good ? "ok" : "ko"}">
      <p><b>${good ? "Juste." : "Faux."}</b>${good ? "" : ` Bonne réponse : <code>${esc(q.choices[q.answer])}</code>`}</p>
      ${q.why.split("\n").map((t) => `<p>${rich(t)}</p>`).join("")}</div>
    ${sectionOf[q.id] ? '<button class="btn ghost" id="lesson">📖 Revoir le cours</button>' : ""}
    <button class="btn" id="next">Suivant</button>`;
  if (sectionOf[q.id]) document.getElementById("lesson").onclick = () => openSheet(q.id);
  document.getElementById("next").onclick = () => next(s);
}

function finish(s) {
  const now = Date.now();
  const ids = Object.keys(s.firstTry);
  ids.forEach((id) => { save.cards[id] = Engine.review(save.cards[id], s.firstTry[id], now); });
  if (!save.days.includes(today())) save.days.push(today());
  persist();
  const ok = ids.filter((id) => s.firstTry[id]).length;
  app.innerHTML = `
    <p class="score">${ok}/${ids.length}</p>
    <p class="center">réussies du premier coup · série : ${streak()} jour(s)</p>
    <button class="btn" id="again">Une autre séance</button>
    <button class="btn ghost" id="home">Accueil</button>`;
  document.getElementById("again").onclick = () => start(seenThemes().flatMap((t) => t.questions.map((q) => q.id)));
  document.getElementById("home").onclick = home;
}

// ---------- démarrage ----------
async function init() {
  const files = await (await fetch("questions/index.json")).json();
  themes = await Promise.all(files.map(async (f) => (await fetch("questions/" + f)).json()));
  themes.forEach((t) => t.questions.forEach((q) => { byId[q.id] = q; }));
  await Promise.all(themes.map(async (t) => {
    try {
      const r = await fetch(`lessons/${t.theme}.json`);
      if (!r.ok) return;
      lessons[t.theme] = (await r.json()).sections;
      lessons[t.theme].forEach((sec) => sec.questions.forEach((id) => {
        sectionOf[id] = { theme: t.theme, section: sec.id };
      }));
    } catch { /* pas de cours pour ce thème : l'appli marche quand même */ }
  }));
  home();
  if ("serviceWorker" in navigator) navigator.serviceWorker.register("sw.js");
}
init();
