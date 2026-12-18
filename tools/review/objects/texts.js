// The page's texts in English and German, and the language switch; the language is kept under the same key as
// the asset review page's, so a reviewer's choice holds on both.

const TEXT = {
  en: {
    title: "Objects", definition: "Definition", age: "Age", count: "Count", regenerate: "Regenerate",
    age_young: "young (0.25)", age_mature: "mature (0.65)", age_old: "old (1.0)",
    selected: "Selected", blocks: "Blocks", hint: "Drag to turn · scroll to zoom · click an object to replay it",
    working: "Generating…", generated: "{0} objects", failed: "Failed: {0}", no_selection: "Click an object.",
    seed: "Seed", revision: "Revision", block_count: "Blocks", branches: "Branches", attachments: "Attachments",
    replay: "Replay", replay_same: "same as the grid", replay_differs: "differs from the grid", no_age: "–",
    no_definitions: "No definitions found.",
  },
  de: {
    title: "Objekte", definition: "Definition", age: "Alter", count: "Anzahl", regenerate: "Neu erzeugen",
    age_young: "jung (0.25)", age_mature: "ausgewachsen (0.65)", age_old: "alt (1.0)",
    selected: "Ausgewählt", blocks: "Blöcke",
    hint: "Ziehen zum Drehen · Scrollen zum Zoomen · ein Objekt anklicken, um es neu zu erzeugen",
    working: "Wird erzeugt…", generated: "{0} Objekte", failed: "Fehlgeschlagen: {0}",
    no_selection: "Ein Objekt anklicken.", seed: "Seed", revision: "Revision", block_count: "Blöcke",
    branches: "Äste", attachments: "Anhänge", replay: "Wiederholung", replay_same: "gleich wie im Raster",
    replay_differs: "anders als im Raster", no_age: "–", no_definitions: "Keine Definitionen gefunden.",
  },
};
const KEY = "review-lang";
let lang = "en";
try { lang = localStorage.getItem(KEY) === "de" ? "de" : "en"; } catch { /* the default stays */ }

export function t(key, ...args) {
  const text = TEXT[lang][key] ?? TEXT.en[key] ?? key;
  return text.replace(/\{(\d)\}/g, (_, i) => String(args[Number(i)]));
}

// Labels every element with data-t and marks the active language's button.
export function applyLanguage() {
  document.documentElement.lang = lang;
  for (const el of document.querySelectorAll("[data-t]")) el.textContent = t(el.dataset.t);
  for (const code of ["en", "de"]) document.getElementById("lang-" + code).classList.toggle("on", code === lang);
}

export function setLanguage(code) {
  lang = code;
  try { localStorage.setItem(KEY, code); } catch { /* the choice is just not remembered */ }
  applyLanguage();
}
