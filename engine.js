// ============================================================================
// MOTEUR DE RÉPÉTITION ESPACÉE : C'EST TOI QUI L'ÉCRIS.
// ----------------------------------------------------------------------------
// Ce fichier contient une version PROVISOIRE (aucune planification : les
// questions jamais vues d'abord, puis le hasard) pour que l'appli tourne
// pendant que tu écris la vraie. Remplace le corps des 3 fonctions ci-dessous.
// Le contrat de chaque fonction est décrit dans ENGINE.md.
// ============================================================================

const Engine = {
  /**
   * Choisit les questions de la séance.
   * @param {string[]} ids      identifiants des questions disponibles
   * @param {Object}   states   { id: cardState } ; absent = question jamais vue
   * @param {number}   n        nombre de questions voulues
   * @param {number}   now      date actuelle en millisecondes (Date.now())
   * @returns {string[]}        au plus n identifiants, dans l'ordre de passage
   */
  pickSession(ids, states, n, now) {
    // TODO (toi) : priorité aux questions échues (date de révision dépassée),
    // puis aux nouvelles, en évitant d'enchaîner trop de nouvelles d'un coup.
    const unseen = ids.filter((id) => !states[id]);
    const seen = ids.filter((id) => states[id]);
    shuffle(unseen);
    shuffle(seen);
    return unseen.concat(seen).slice(0, n);
  },

  /**
   * Met à jour l'état d'une question après une réponse.
   * @param {Object|undefined} cardState  état précédent (undefined si 1re fois)
   * @param {boolean}          correct    true si la réponse du 1er essai était bonne
   * @param {number}           now        Date.now()
   * @returns {Object}                    nouvel état (sérialisable en JSON)
   */
  review(cardState, correct, now) {
    // TODO (toi) : boîtes de Leitner (boîte +1 si bon, retour à 1 si faux)
    // et calcul de la prochaine date de révision.
    const s = cardState || { seen: 0, right: 0 };
    return { seen: s.seen + 1, right: s.right + (correct ? 1 : 0), last: now };
  },

  /**
   * Niveau de maîtrise d'une question, pour la barre de progression.
   * @param {Object|undefined} cardState
   * @param {number}           now
   * @returns {number}  entre 0 (inconnue) et 1 (maîtrisée)
   */
  mastery(cardState, now) {
    // TODO (toi) : par ex. numéro de boîte / nombre de boîtes.
    if (!cardState) return 0;
    return Math.min(1, cardState.right / 3);
  },
};

function shuffle(a) {
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}
