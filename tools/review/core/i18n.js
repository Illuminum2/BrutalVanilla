// The page's texts in English and German, and the language switch. The core's texts are here; a pipeline adds its
// own (addTexts: the mob's stages, tabs, concept and sign-off) and parts.js and editor.js theirs. German content
// of what is reviewed comes from its review/de.json (English text -> German) where it has an entry. The page tells
// the server its language.

import { state } from "./state.js";
import { $, api, setStatus } from "./helpers.js";

export const TEXT = {
  en: {
    model: "Model", beside: "Beside it", nothing: "(nothing)",
    working: "Loading…",
    references: "References",
    enlarge: "Enlarge", close: "Close", grid: "Texel grid", flat: "Flat grey", rotation: "Rotation",
    rot_pitch: "pitch +", rot_yaw: "yaw +", rot_roll: "roll +",
    rot_legend: "Turns about the part's pivot, in degrees as rot(x, y, z): pitch + nose up, yaw + nose to the mob's left, roll + right side up.",
    rot_legend2: "Positive is counter-clockwise seen from the mob's right (pitch), from above (yaw) and from behind (roll). A click on the model (a note's point) puts the rings on that part's pivot.",
    model_hint: "Drag to turn · scroll to zoom · click the model to write a note",
    front_mark: "front", axis_front: "FRONT", axis_left: "LEFT", axis_up: "UP", axis_toward: "(at you)",
    axis_away: "(away)", from_agent: "From the agent", agent_waiting: "The agent is waiting for you",
    agent_working: "The agent is working", open_short: "{0} open",
    animation: "Animation", rest_pose: "(rest pose)", play: "Play", pause: "Pause", notes: "Notes",
    general_note: "General note", no_notes: "No notes yet.",
    refs_none: "None yet.", refs_beside: "Click one to see it beside the model.",
    save_note: "Save note", cancel: "Cancel", yes: "Yes", note_placeholder: "What should change?",
    gallery_hint: "Click an image to enlarge it; in the large image, click a point to write a note on it.",
    pill_open: "Open", pill_resolved: "Answered", pill_accepted: "Accepted",
    pill_revert: "Revert requested", pill_reverted: "Reverted",
    agent: "Agent:", earlier: "Earlier answer, reopened:", not_verified: "Not verified:",
    before: "before", after: "after", no_image: "no {0} image",
    accept: "Accept", delete: "Delete", ask_delete: "Delete note #{0}?",
    add_instructions: "Add instructions", instruct_where: "Further instructions for note #{0}",
    round_instruction: "Further instructions:", round_revert: "Revert requested:", round_revert_plain: "Revert requested.",
    revert: "Revert", revert_yes: "Revert", revert_reason: "Why? (optional)",
    revert_ask: "Revert note #{0}? The agent undoes what it changed for its latest answer to this note, rebuilds and answers again; what later notes changed stays.",
    accept_all: "Accept all ({0})", accept_all_ask: "Accept all {0} answered notes?", accept_all_yes: "Accept all",
    compare_title: "Note #{0}: before and after", compare_round: "Round {0} of {1}",
    earlier_round: "Earlier round", later_round: "Later round", show_on_model: "Show on the model",
    cmp_pair: "Side by side", cmp_swipe: "Swipe", cmp_flip: "Flip", cmp_marks: "Mark changes",
    cmp_change: "Zoom to the change", cmp_whole: "Whole picture", cmp_split: "The line between before and after: drag it, or move it with ← →",
    cmp_changed: "{0} px differ.", cmp_same: "No pixel differs.",
    cmp_hint_pair: "Scroll to zoom, drag to pan: both pictures move together.",
    cmp_hint_swipe: "Before left of the line, after right of it: drag the line. Scroll to zoom, drag to pan.",
    cmp_hint_flip: "Space or a click switches between before and after in the same place. Scroll to zoom, drag to pan.",
    where_general: "General note", where_ref: "Reference {0}, pixel {1}", where_heading: "{0}: “{1}”",
    where_point: "{0} › {1} › {2} face › texel {3}", looking_up: "Looking up the point…",
    nothing_here: "Nothing of the model here: a general note", lookup_failed: "Could not look up the point: {0}",
    evidence: "Changed: {0} of {1} px ({2}) around the point, {3} of the whole view",
    err_save: "The note was not saved: {0}", err_notes: "The notes could not be read: {0}",
    err_server: "The review server does not answer: {0}",
    err_render: "The server could not render this view",
    view_front: "front", view_back: "back", view_left: "left", view_right: "right", view_top: "top",
    view_three_quarter: "three-quarter",
    sheet: "Texture sheet", uv_layout: "UV layout", sheet_cap: "{0} × {1} texels", reset_view: "Reset view",
    reset_view_hint: "Scroll to zoom, drag to pan; this puts the image back",
    tiles_reset: "Reset layout: every window in one tile right of the model", tiles_close: "Close",
    accepted_title: "Closed notes: accepted or reverted", show_accepted: "Closed ({0})", stage_tag: "{0} stage",
    status_working: "The agent is working", status_waiting: "The agent is waiting for you",
    status_choice: "The agent asks you to choose", show_choice: "Show the choice",
    doing_notes: "On note {0}.", doing_stage_ok: "Going on after your approval of the {0} stage.",
    doing_ship: "Finishing the pull request.", doing_reopen: "Redoing the {0} stage.",
    doing_confirm: "Going back to {0}.", doing_none: "Stage: {0}.", doing_since: "since {0}",
    your_turn: "Your turn: write notes, or approve when it is right.", detour_now: "The {0} stage is reopened; back to {1} with one confirm.",
    choice_title: "Choose one", take: "Take {0}", take_none: "Neither", choice_minimise: "Minimise",
    choice_note: "A note to go with your answer (optional)", choice_sent: "Answer sent.",
    choice_pill: "Choose: {0} or {1}", choice_split: "The line between the two options: drag it, or move it with ← →",
    choice_hint_pair: "Drag to turn, scroll to zoom: both options turn together.",
    choice_hint_swipe: "{0} left of the line, {1} right of it: drag the line. Drag elsewhere to turn, scroll to zoom.",
    choice_hint_flip: "Space or a click switches between {0} and {1} in the same place. Drag to turn, scroll to zoom.",
    where_shipped: "shipped",
    q_title: "The agent asks you", q_hint: "Answer here. Minimise to look at the model; the questions wait for you.",
    q_minimise: "Minimise", q_send: "Send answers", q_keys: "Shift+Enter sends · Esc minimises",
    q_one: "Choose one", q_many: "Choose any", q_free: "Write your answer", q_other: "Other",
    q_other_ph: "Your own answer", q_text_ph: "Your answer", q_recommended: "Recommended",
    q_pill: "{0} question(s) from the agent: answer", q_sent: "Answers sent.", q_note: "Questions",
    attach_image: "Attach image", attach_hint: "or drop or paste images here", attach_remove: "Remove",
    attach_type: "{0}: only PNG, JPEG, GIF and WebP images can be attached.",
    attach_size: "{0} has {1} MB; at most {2} MB per image.", attach_count: "At most {0} images per note.",
    attach_failed: "The image {0} was not uploaded: {1}", attached: "attached image {0}",
    send_hint: "Shift+Enter sends · Shift+click adds a point",
    n_points: "{0} points", n_texels: "{0} texels", where_sheet: "Texture sheet ({0}): {1}", sheet_no_face: "no face uses it",
    selected_with: "selected: {0}", points_one_view: "Several points go in one view: turn back to the note's view to add more, or click once to start a new note",
    withdrawn: "The agent took back your approval of the {0} stage: {1}",
    withdrawn_ship: "The agent took back your Ship: {0}",
  },
  de: {
    model: "Modell", beside: "Daneben", nothing: "(nichts)",
    working: "Lädt…",
    references: "Referenzen",
    enlarge: "Vergrößern", close: "Schließen", grid: "Texel-Raster", flat: "Flach grau", rotation: "Drehung",
    rot_pitch: "pitch +", rot_yaw: "yaw +", rot_roll: "roll +",
    rot_legend: "Dreht um den Drehpunkt des Teils, in Grad wie rot(x, y, z): pitch + (Nicken) Nase hoch, yaw + (Gieren) Nase zur linken Seite des Tiers, roll + (Rollen) rechte Seite hoch.",
    rot_legend2: "Positiv ist gegen den Uhrzeigersinn, gesehen von der rechten Seite des Tiers (pitch), von oben (yaw) und von hinten (roll). Ein Klick aufs Modell (der Punkt einer Notiz) setzt die Ringe an den Drehpunkt dieses Teils.",
    model_hint: "Ziehen zum Drehen · Scrollen zum Zoomen · aufs Modell klicken für eine Notiz",
    front_mark: "vorne", axis_front: "VORNE", axis_left: "LINKS", axis_up: "OBEN", axis_toward: "(zu dir)",
    axis_away: "(weg)", from_agent: "Vom Agenten", agent_waiting: "Der Agent wartet auf dich",
    agent_working: "Der Agent arbeitet", open_short: "{0} offen",
    animation: "Animation", rest_pose: "(Ruhepose)", play: "Abspielen", pause: "Pause", notes: "Notizen",
    general_note: "Allgemeine Notiz", no_notes: "Noch keine Notizen.",
    refs_none: "Noch keine.", refs_beside: "Anklicken, um sie neben dem Modell zu sehen.",
    save_note: "Notiz speichern", cancel: "Abbrechen", yes: "Ja", note_placeholder: "Was soll sich ändern?",
    gallery_hint: "Bild anklicken zum Vergrößern; im großen Bild auf einen Punkt klicken für eine Notiz.",
    pill_open: "Offen", pill_resolved: "Beantwortet", pill_accepted: "Angenommen",
    pill_revert: "Rückgängig verlangt", pill_reverted: "Rückgängig gemacht",
    agent: "Agent:", earlier: "Frühere Antwort, wieder geöffnet:", not_verified: "Nicht geprüft:",
    before: "vorher", after: "nachher", no_image: "kein Bild ({0})",
    accept: "Annehmen", delete: "Löschen", ask_delete: "Notiz #{0} löschen?",
    add_instructions: "Weitere Anweisungen", instruct_where: "Weitere Anweisungen zu Notiz #{0}",
    round_instruction: "Weitere Anweisungen:", round_revert: "Rückgängig verlangt:", round_revert_plain: "Rückgängig verlangt.",
    revert: "Rückgängig machen", revert_yes: "Rückgängig machen", revert_reason: "Warum? (freiwillig)",
    revert_ask: "Notiz #{0} rückgängig machen? Der Agent nimmt zurück, was er für seine letzte Antwort auf diese Notiz geändert hat, baut neu und antwortet wieder; was spätere Notizen geändert haben, bleibt.",
    accept_all: "Alle annehmen ({0})", accept_all_ask: "Alle {0} beantworteten Notizen annehmen?", accept_all_yes: "Alle annehmen",
    compare_title: "Notiz #{0}: vorher und nachher", compare_round: "Runde {0} von {1}",
    earlier_round: "Frühere Runde", later_round: "Spätere Runde", show_on_model: "Am Modell zeigen",
    cmp_pair: "Nebeneinander", cmp_swipe: "Schieber", cmp_flip: "Umschalten", cmp_marks: "Änderungen markieren",
    cmp_change: "Auf die Änderung zoomen", cmp_whole: "Ganzes Bild", cmp_split: "Die Linie zwischen vorher und nachher: ziehen oder mit ← → verschieben",
    cmp_changed: "{0} px unterscheiden sich.", cmp_same: "Kein Pixel unterscheidet sich.",
    cmp_hint_pair: "Scrollen zoomt, Ziehen verschiebt: beide Bilder bewegen sich zusammen.",
    cmp_hint_swipe: "Links der Linie vorher, rechts nachher: die Linie ziehen. Scrollen zoomt, Ziehen verschiebt.",
    cmp_hint_flip: "Leertaste oder ein Klick wechselt am selben Ort zwischen vorher und nachher. Scrollen zoomt, Ziehen verschiebt.",
    where_general: "Allgemeine Notiz", where_ref: "Referenz {0}, Pixel {1}", where_heading: "{0}: „{1}“",
    where_point: "{0} › {1} › Seite {2} › Texel {3}", looking_up: "Suche den Punkt…",
    nothing_here: "Hier ist nichts vom Modell: eine allgemeine Notiz", lookup_failed: "Punkt nicht gefunden: {0}",
    evidence: "Geändert: {0} von {1} px ({2}) um den Punkt, {3} der ganzen Ansicht",
    err_save: "Die Notiz wurde nicht gespeichert: {0}", err_notes: "Die Notizen konnten nicht gelesen werden: {0}",
    err_server: "Der Review-Server antwortet nicht: {0}",
    err_render: "Der Server konnte diese Ansicht nicht zeichnen",
    view_front: "vorne", view_back: "hinten", view_left: "links", view_right: "rechts", view_top: "oben",
    view_three_quarter: "schräg",
    sheet: "Texturbild", uv_layout: "UV-Aufteilung", sheet_cap: "{0} × {1} Texel", reset_view: "Ansicht zurücksetzen",
    reset_view_hint: "Scrollen zoomt, Ziehen verschiebt; dies setzt das Bild zurück",
    tiles_reset: "Anordnung zurücksetzen: alle Fenster in einer Kachel rechts vom Modell", tiles_close: "Schließen",
    accepted_title: "Erledigte Notizen: angenommen oder rückgängig gemacht", show_accepted: "Erledigt ({0})", stage_tag: "Stufe {0}",
    status_working: "Der Agent arbeitet", status_waiting: "Der Agent wartet auf dich",
    status_choice: "Der Agent bittet dich um eine Wahl", show_choice: "Zur Auswahl",
    doing_notes: "An Notiz {0}.", doing_stage_ok: "Macht nach deiner Freigabe der Stufe {0} weiter.",
    doing_ship: "Stellt den Pull Request fertig.", doing_reopen: "Überarbeitet die Stufe {0}.",
    doing_confirm: "Geht zurück zu {0}.", doing_none: "Stufe: {0}.", doing_since: "seit {0}",
    your_turn: "Du bist dran: Notizen schreiben oder freigeben, wenn es passt.", detour_now: "Die Stufe {0} ist wieder offen; mit einer Bestätigung zurück zu {1}.",
    choice_title: "Wähle eins", take: "{0} nehmen", take_none: "Keins", choice_minimise: "Minimieren",
    choice_note: "Eine Notiz zu deiner Antwort (freiwillig)", choice_sent: "Antwort gesendet.",
    choice_pill: "Wähle: {0} oder {1}", choice_split: "Die Linie zwischen den beiden Optionen: ziehen, oder mit ← → verschieben",
    choice_hint_pair: "Ziehen dreht, Scrollen zoomt: beide Optionen drehen sich mit.",
    choice_hint_swipe: "{0} links der Linie, {1} rechts davon: die Linie ziehen. Daneben ziehen dreht, Scrollen zoomt.",
    choice_hint_flip: "Leertaste oder ein Klick wechselt zwischen {0} und {1} an derselben Stelle. Ziehen dreht, Scrollen zoomt.",
    where_shipped: "abgeschlossen",
    q_title: "Der Agent fragt dich", q_hint: "Antworte hier. Minimieren, um das Modell anzusehen; die Fragen warten auf dich.",
    q_minimise: "Minimieren", q_send: "Antworten senden", q_keys: "Umschalt+Enter sendet · Esc minimiert",
    q_one: "Eins wählen", q_many: "Beliebig viele wählen", q_free: "Deine Antwort schreiben", q_other: "Anderes",
    q_other_ph: "Eigene Antwort", q_text_ph: "Deine Antwort", q_recommended: "Empfohlen",
    q_pill: "{0} Frage(n) vom Agenten: antworten", q_sent: "Antworten gesendet.", q_note: "Fragen",
    attach_image: "Bild anhängen", attach_hint: "oder Bilder hierher ziehen oder einfügen", attach_remove: "Entfernen",
    attach_type: "{0}: nur PNG-, JPEG-, GIF- und WebP-Bilder können angehängt werden.",
    attach_size: "{0} hat {1} MB; höchstens {2} MB pro Bild.", attach_count: "Höchstens {0} Bilder pro Notiz.",
    attach_failed: "Das Bild {0} wurde nicht hochgeladen: {1}", attached: "angehängtes Bild {0}",
    send_hint: "Umschalt+Enter sendet · Umschalt+Klick fügt einen Punkt hinzu",
    n_points: "{0} Punkte", n_texels: "{0} Texel", where_sheet: "Texturbild ({0}): {1}", sheet_no_face: "keine Fläche nutzt es",
    selected_with: "ausgewählt: {0}", points_one_view: "Mehrere Punkte gehören in eine Ansicht: zurück zur Ansicht der Notiz drehen, oder einmal klicken für eine neue Notiz",
    withdrawn: "Der Agent hat deine Freigabe der Stufe {0} zurückgenommen: {1}",
    withdrawn_ship: "Der Agent hat dein Abschließen zurückgenommen: {0}",
  },
};

// A pipeline's text tables ({en, de}) beside the core's.
export function addTexts(tables) {
  for (const lang of ["en", "de"]) Object.assign(TEXT[lang], tables[lang]);
}

// A text of the page in the chosen language, with {0}, {1}... filled in.
export function t(key, ...args) {
  const text = TEXT[state.lang][key] ?? TEXT.en[key] ?? key;
  return text.replace(/\{(\d)\}/g, (_, i) => String(args[Number(i)]));
}

// A text of what is reviewed (card, behaviour.md, the agent's answers) in German where review/de.json has it.
export function tr(text) {
  return state.lang === "de" && typeof state.de[text] === "string" ? state.de[text] : text;
}

// A stage's name, from the pipeline's texts (stage_<id>).
export function stageName(stage) { return t("stage_" + stage); }

export function setLanguage(lang) {
  state.lang = lang;
  try { localStorage.setItem("review-lang", lang); } catch { /* the choice is just not remembered */ }
  applyLanguage();
  tellLanguage();
}

// The agent must know the language the reviewer reads: the page tells the server when it loads, when the switch
// changes and when its window gets the focus (of two windows in different languages, the one in use wins).
export function tellLanguage() {
  api("POST", "/api/language", {}).catch((err) => setStatus(t("err_server", err.message)));
}
window.addEventListener("focus", tellLanguage);

// What draws its texts again after the language or the German texts changed (page.js: the core's parts, then the
// pipeline's), in this order.
const relabels = [];
export function onRelabel(fn) { relabels.push(fn); }

// Every text on the page again, after the language or the German texts changed.
export function applyLanguage() {
  document.documentElement.lang = state.lang;
  for (const e of document.querySelectorAll("[data-i18n]")) e.textContent = t(e.dataset.i18n);
  for (const e of document.querySelectorAll("[data-i18n-title]")) e.title = t(e.dataset.i18nTitle);
  $("notetext").placeholder = t("note_placeholder");
  $("choicetext").placeholder = t("choice_note");
  $("revertreason").placeholder = t("revert_reason");
  $("lang-en").classList.toggle("active", state.lang === "en");
  $("lang-de").classList.toggle("active", state.lang === "de");
  for (const relabel of relabels) relabel();
}

// The switch's own listeners come first: the questions, the part tree and the sketch tools redraw on the same
// clicks, after the language changed.
$("lang-en").addEventListener("click", () => setLanguage("en"));
$("lang-de").addEventListener("click", () => setLanguage("de"));

let germanSeen = null;
export async function loadGerman() {
  const de = await api("GET", "/api/de");
  const seen = JSON.stringify(de);
  if (seen === germanSeen) return;
  germanSeen = seen;
  state.de = de;
  if (state.lang === "de") applyLanguage();
}
