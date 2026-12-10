// The review page. The model is drawn in the browser by viewer.js from the scene the server computes,
// with the camera of `python tools/assets.py preview <id> --camera ...`, so a note's camera shows the
// agent the same view; the server looks up clicked points. Before there is a model, the page shows the
// concept: a summary of the card and behaviour.md, the references, and the full texts behind
// "Details". The page is in English or German; German content comes from the mob's review/de.json
// (English text -> German) where it has an entry. The agent's messages (`notes --ask`) show at the top
// of the sidebar, under a status card that says whether the agent works or waits for the reviewer
// (`notes --wait`) and on what; the bottom bar says it too. The stages are tabs: each shows its own view
// of the current model, and a note written on a tab belongs to that stage. A finished stage can be
// reopened (a detour: one confirm returns to where the mob was), and the agent can offer two options
// side by side for the reviewer to take one or neither. The agent's questions pop up over the page.
// An answered note takes further instructions or a revert request as further rounds of the same note, and
// shows each answered round's before and after side by side. The page tells the server its language.
"use strict";

const BUSY_MS = 200;            // a request slower than this shows the busy indicator
const STAGES = ["concept", "model", "texture", "animated"];
const LAST_STAGE = "animated";  // in this stage the primary button is Ship
const $ = (id) => document.getElementById(id);
const round2 = (v) => Math.round(v * 100) / 100;

// --- languages ---------------------------------------------------------------------------------

const TEXT = {
  en: {
    tab_concept: "Concept", tab_model: "Model", tab_texture: "Texture", tab_animated: "Animation", model: "Model", beside: "Beside it", nothing: "(nothing)",
    working: "Loading…", habitat: "Habitat", size: "Size", tier: "Tier", summary: "Summary",
    animations: "Animations", variants: "Variants", forms: "Forms", coats: "Coats", references: "References", add_note: "Note",
    details: "Details: behaviour.md and idea.md in full",
    no_model: "No model yet. This page shows it as soon as the agent builds",
    enlarge: "Enlarge", close: "Close", grid: "Texel grid", flat: "Flat grey", rotation: "Rotation",
    rot_pitch: "pitch +", rot_yaw: "yaw +", rot_roll: "roll +",
    rot_legend: "Turns about the part's pivot, in degrees as rot(x, y, z): pitch + nose up, yaw + nose to the mob's left, roll + right side up.",
    rot_legend2: "Positive is counter-clockwise seen from the mob's right (pitch), from above (yaw) and from behind (roll). A click on the model (a note's point) puts the rings on that part's pivot.",
    model_hint: "Drag to turn · scroll to zoom · click the model to write a note",
    front_mark: "front", axis_front: "FRONT", axis_left: "LEFT", axis_up: "UP", axis_toward: "(at you)",
    axis_away: "(away)", from_agent: "From the agent", agent_waiting: "The agent is waiting for you",
    agent_working: "The agent is working", open_short: "{0} open",
    animation: "Animation", rest_pose: "(rest pose)", play: "Play", pause: "Pause", notes: "Notes",
    kind_gait: "Gaits", kind_action: "Actions", kind_ambient: "Ambients", kind_gesture: "Gestures",
    kind_base: "Standing, the old way", kind_other: "Other", loop_section: "loop {0}–{1} s",
    hold: "Hold", hold_title: "Hold the action as the game does: the way in once, then the loop section again and again; released, it plays on to the section's end and through the way out. The band on the time bar is the loop section, and the time lights up each time it turns back at the seam.",
    over: "Over", over_nothing: "(nothing)", over_title: "Play it over what the game may have under it: a gait, or an action held in its loop section",
    ambients: "Ambients", ambients_title: "The ambients on, as while the mob stands: breathing and the sway, where no claim quiets them",
    heard: "with {0}", quiet: "quiet: {0}", layers_title: "What is added to the animation, and what a claim of a clip that plays quiets",
    general_note: "General note", no_notes: "No notes yet.",
    refs_none: "None yet.", refs_beside: "Click one to see it beside the model.",
    save_note: "Save note", cancel: "Cancel", yes: "Yes", note_placeholder: "What should change?",
    stage_concept: "concept", stage_model: "model", stage_texture: "texture", stage_animated: "animated",
    tier_ambient: "ambient", tier_common: "common", tier_signature: "signature",
    stage_badge: "Stage: {0}", approve: "Approve {0}", ship: "Ship",
    sign_hint: "To ask for changes, leave notes.", open_count: "Open notes: {0}.",
    ask_open: "{0} note(s) are still open. Continue anyway?",
    waiting: "Approved. Waiting for the agent to continue…",
    building: "Waiting for the agent to build the model…",
    shipped: "Shipped. The agent finishes the pull request.",
    now_stage: "Now: {0}", model_built: "Model built", model_updated: "Model updated", showing: "Showing {0}",
    not_written: "Not written yet.", none: "None.", no_summary: "No summary yet.",
    gallery_hint: "Click an image to enlarge it; in the large image, click a point to write a note on it.",
    size_value: "{0} × {1} × {2} blocks (length × height × width)",
    rig: "rig", neighbours: "next to",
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
    err_server: "The review server does not answer: {0}", err_start: "Could not start: {0}",
    err_render: "The server could not render this view",
    view_front: "front", view_back: "back", view_left: "left", view_right: "right", view_top: "top",
    view_three_quarter: "three-quarter",
    sheet: "Texture sheet", uv_layout: "UV layout", sheet_cap: "{0} × {1} texels", reset_view: "Reset view",
    reset_view_hint: "Scroll to zoom, drag to pan; this puts the image back",
    tiles_reset: "Reset layout: every window in one tile right of the model", tiles_close: "Close",
    tab_current: "the card's stage", tab_later: "not reached yet", tab_detour: "reopened, in work",
    accepted_title: "Closed notes: accepted or reverted", show_accepted: "Closed ({0})", stage_tag: "{0} stage",
    status_working: "The agent is working", status_waiting: "The agent is waiting for you",
    status_choice: "The agent asks you to choose", show_choice: "Show the choice",
    doing_notes: "On note {0}.", doing_stage_ok: "Going on after your approval of the {0} stage.",
    doing_ship: "Finishing the pull request.", doing_reopen: "Redoing the {0} stage.",
    doing_confirm: "Going back to {0}.", doing_none: "Stage: {0}.", doing_since: "since {0}",
    your_turn: "Your turn: write notes, or approve when it is right.", detour_now: "The {0} stage is reopened; back to {1} with one confirm.",
    choice_title: "Choose one", take_a: "Take A", take_b: "Take B", take_none: "Neither",
    choice_note: "A note to go with your answer (optional)", choice_sent: "Answer sent.",
    reopen_stage: "Reopen {0}", back_to_animation: "Back to animation",
    reopen_ask: "Reopen the {0} stage? The agent changes it and rebuilds what comes after; your approvals stay. When it looks right, one confirm brings you back to {1}.",
    reopen_note: "What should change? (optional)", reopen_yes: "Reopen",
    confirm_back: "Looks good, back to {0}", where_shipped: "shipped", detour: "The {0} stage is reopened. When it looks right:",
    ask_confirm_open: "{0} note(s) are still open. Go back anyway?",
    tab_variants: "Variants", main_model: "main", inset_swap: "Swap", inset_hide: "Hide", inset_show: "Show {0}",
    variant_tag: "variant {0}", variants_building: "Animation approved. Waiting for the agent to make the forms and coats…",
    form: "Form", coat: "Coat", main_coat: "main coat",
    q_title: "The agent asks you", q_hint: "Answer here. Minimise to look at the model; the questions wait for you.",
    q_minimise: "Minimise", q_send: "Send answers", q_keys: "Shift+Enter sends · Esc minimises",
    q_one: "Choose one", q_many: "Choose any", q_free: "Write your answer", q_other: "Other",
    q_other_ph: "Your own answer", q_text_ph: "Your answer", q_recommended: "Recommended",
    q_pill: "{0} question(s) from the agent: answer", q_sent: "Answers sent.", q_note: "Questions",
    busy: "The agent is working. Approve and reopen come back when it waits for you; notes are welcome any time.",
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
    tab_concept: "Konzept", tab_model: "Modell", tab_texture: "Textur", tab_animated: "Animation", model: "Modell", beside: "Daneben", nothing: "(nichts)",
    working: "Lädt…", habitat: "Lebensraum", size: "Größe", tier: "Stufe", summary: "Zusammenfassung",
    animations: "Animationen", variants: "Varianten", forms: "Formen", coats: "Färbungen", references: "Referenzen", add_note: "Notiz",
    details: "Details: behaviour.md und idea.md vollständig",
    no_model: "Noch kein Modell. Die Seite zeigt es, sobald der Agent es baut:",
    enlarge: "Vergrößern", close: "Schließen", grid: "Texel-Raster", flat: "Flach grau", rotation: "Drehung",
    rot_pitch: "pitch +", rot_yaw: "yaw +", rot_roll: "roll +",
    rot_legend: "Dreht um den Drehpunkt des Teils, in Grad wie rot(x, y, z): pitch + (Nicken) Nase hoch, yaw + (Gieren) Nase zur linken Seite des Tiers, roll + (Rollen) rechte Seite hoch.",
    rot_legend2: "Positiv ist gegen den Uhrzeigersinn, gesehen von der rechten Seite des Tiers (pitch), von oben (yaw) und von hinten (roll). Ein Klick aufs Modell (der Punkt einer Notiz) setzt die Ringe an den Drehpunkt dieses Teils.",
    model_hint: "Ziehen zum Drehen · Scrollen zum Zoomen · aufs Modell klicken für eine Notiz",
    front_mark: "vorne", axis_front: "VORNE", axis_left: "LINKS", axis_up: "OBEN", axis_toward: "(zu dir)",
    axis_away: "(weg)", from_agent: "Vom Agenten", agent_waiting: "Der Agent wartet auf dich",
    agent_working: "Der Agent arbeitet", open_short: "{0} offen",
    animation: "Animation", rest_pose: "(Ruhepose)", play: "Abspielen", pause: "Pause", notes: "Notizen",
    kind_gait: "Gangarten", kind_action: "Aktionen", kind_ambient: "Dauerbewegungen", kind_gesture: "Gesten",
    kind_base: "Stehen, alte Art", kind_other: "Sonstige", loop_section: "Schleife {0}–{1} s",
    hold: "Halten", hold_title: "Die Aktion halten, wie das Spiel es tut: der Einstieg einmal, dann der Schleifenabschnitt immer wieder; losgelassen läuft sie bis zum Ende des Abschnitts und durch den Ausstieg. Das Band auf der Zeitleiste ist der Schleifenabschnitt, und die Zeit leuchtet jedes Mal auf, wenn sie an der Naht zurückspringt.",
    over: "Über", over_nothing: "(nichts)", over_title: "Über dem abspielen, was das Spiel darunter haben kann: eine Gangart oder eine in ihrem Schleifenabschnitt gehaltene Aktion",
    ambients: "Dauerbewegungen", ambients_title: "Die Dauerbewegungen an, wie im Stehen: Atmen und Wiegen, wo kein Anspruch sie ruhigstellt",
    heard: "mit {0}", quiet: "ruhig: {0}", layers_title: "Was zur Animation addiert wird, und was ein Anspruch eines laufenden Clips ruhigstellt",
    general_note: "Allgemeine Notiz", no_notes: "Noch keine Notizen.",
    refs_none: "Noch keine.", refs_beside: "Anklicken, um sie neben dem Modell zu sehen.",
    save_note: "Notiz speichern", cancel: "Abbrechen", yes: "Ja", note_placeholder: "Was soll sich ändern?",
    stage_concept: "Konzept", stage_model: "Modell", stage_texture: "Textur", stage_animated: "Animation",
    tier_ambient: "Umgebung", tier_common: "gewöhnlich", tier_signature: "besonders",
    stage_badge: "Stufe: {0}", approve: "{0} freigeben", ship: "Abschließen",
    sign_hint: "Änderungswünsche als Notizen hinterlassen.", open_count: "Offene Notizen: {0}.",
    ask_open: "{0} Notiz(en) sind noch offen. Trotzdem weiter?",
    waiting: "Freigegeben. Warte auf den Agenten…",
    building: "Warte, bis der Agent das Modell baut…",
    shipped: "Abgeschlossen. Der Agent stellt den Pull Request fertig.",
    now_stage: "Jetzt: {0}", model_built: "Modell gebaut", model_updated: "Modell aktualisiert", showing: "Zeige {0}",
    not_written: "Noch nicht geschrieben.", none: "Keine.", no_summary: "Noch keine Zusammenfassung.",
    gallery_hint: "Bild anklicken zum Vergrößern; im großen Bild auf einen Punkt klicken für eine Notiz.",
    size_value: "{0} × {1} × {2} Blöcke (Länge × Höhe × Breite)",
    rig: "Rig", neighbours: "neben",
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
    err_server: "Der Review-Server antwortet nicht: {0}", err_start: "Start fehlgeschlagen: {0}",
    err_render: "Der Server konnte diese Ansicht nicht zeichnen",
    view_front: "vorne", view_back: "hinten", view_left: "links", view_right: "rechts", view_top: "oben",
    view_three_quarter: "schräg",
    sheet: "Texturbild", uv_layout: "UV-Aufteilung", sheet_cap: "{0} × {1} Texel", reset_view: "Ansicht zurücksetzen",
    reset_view_hint: "Scrollen zoomt, Ziehen verschiebt; dies setzt das Bild zurück",
    tiles_reset: "Anordnung zurücksetzen: alle Fenster in einer Kachel rechts vom Modell", tiles_close: "Schließen",
    tab_current: "Stufe der Karte", tab_later: "noch nicht erreicht", tab_detour: "wieder geöffnet, in Arbeit",
    accepted_title: "Erledigte Notizen: angenommen oder rückgängig gemacht", show_accepted: "Erledigt ({0})", stage_tag: "Stufe {0}",
    status_working: "Der Agent arbeitet", status_waiting: "Der Agent wartet auf dich",
    status_choice: "Der Agent bittet dich um eine Wahl", show_choice: "Zur Auswahl",
    doing_notes: "An Notiz {0}.", doing_stage_ok: "Macht nach deiner Freigabe der Stufe {0} weiter.",
    doing_ship: "Stellt den Pull Request fertig.", doing_reopen: "Überarbeitet die Stufe {0}.",
    doing_confirm: "Geht zurück zu {0}.", doing_none: "Stufe: {0}.", doing_since: "seit {0}",
    your_turn: "Du bist dran: Notizen schreiben oder freigeben, wenn es passt.", detour_now: "Die Stufe {0} ist wieder offen; mit einer Bestätigung zurück zu {1}.",
    choice_title: "Wähle eins", take_a: "A nehmen", take_b: "B nehmen", take_none: "Keins",
    choice_note: "Eine Notiz zu deiner Antwort (freiwillig)", choice_sent: "Antwort gesendet.",
    reopen_stage: "{0} wieder öffnen", back_to_animation: "Zurück zur Animation",
    reopen_ask: "Die Stufe {0} wieder öffnen? Der Agent ändert sie und baut alles Spätere neu; deine Freigaben bleiben. Wenn es passt, bringt dich eine Bestätigung zurück zu {1}.",
    reopen_note: "Was soll sich ändern? (freiwillig)", reopen_yes: "Wieder öffnen",
    confirm_back: "Passt, zurück zu {0}", where_shipped: "abgeschlossen", detour: "Die Stufe {0} ist wieder offen. Wenn es passt:",
    ask_confirm_open: "{0} Notiz(en) sind noch offen. Trotzdem zurück?",
    tab_variants: "Varianten", main_model: "Haupt", inset_swap: "Tauschen", inset_hide: "Ausblenden", inset_show: "{0} zeigen",
    variant_tag: "Variante {0}", variants_building: "Animation freigegeben. Warte, bis der Agent Formen und Färbungen baut…",
    form: "Form", coat: "Färbung", main_coat: "Grundfärbung",
    q_title: "Der Agent fragt dich", q_hint: "Antworte hier. Minimieren, um das Modell anzusehen; die Fragen warten auf dich.",
    q_minimise: "Minimieren", q_send: "Antworten senden", q_keys: "Umschalt+Enter sendet · Esc minimiert",
    q_one: "Eins wählen", q_many: "Beliebig viele wählen", q_free: "Deine Antwort schreiben", q_other: "Anderes",
    q_other_ph: "Eigene Antwort", q_text_ph: "Deine Antwort", q_recommended: "Empfohlen",
    q_pill: "{0} Frage(n) vom Agenten: antworten", q_sent: "Antworten gesendet.", q_note: "Fragen",
    busy: "Der Agent arbeitet. Freigeben und wieder öffnen geht wieder, sobald er auf dich wartet; Notizen gehen jederzeit.",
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

function storedLanguage() {
  try { return localStorage.getItem("review-lang"); } catch { return null; }
}

const state = {
  lang: storedLanguage() || ((navigator.language || "en").toLowerCase().startsWith("de") ? "de" : "en"),
  de: {},                       // the mob's review/de.json
  info: null,
  tab: "concept",
  model: new URLSearchParams(location.search).get("model") || "",
  compare: "",
  variant: "",                  // the variant chosen on the variants tab
  swapped: false,               // the variants tab shows the main model large and the variant in the inset
  inset: true,                  // the inset is shown (the reviewer may hide it)
  yaw: 45, pitch: 30, zoom: 1, grid: false, flat: false,
  rotation: false,              // the rotation notation's rings at the model's centre or the marked part's pivot
  animation: "", time: 0,
  playing: false,
  hold: false,                  // an action's loop section is held: playing turns back at its end
  over: "", standing: false,    // what the row adds to the animation: the clip under it, the ambients
  clock: 0,                     // seconds the added clips have run on beyond the time: they go on when playing turns back
  notes: null,
  refs: [],
  concept: null,
  sheet: false,                 // the texture sheet beside the model (texture tab)
  pending: null,                // what the open note box is about: {kind: model|ref|heading|card|general, ...}
  markNote: null,               // the note on the model whose point the marker shows
  shownNote: null,              // the note last opened from the list: its points on the sheet and references are marked
  agent: { waiting: false, messages: [] },
  saving: false,                // an approval or Ship is being sent
};

// A text of the page in the chosen language, with {0}, {1}... filled in.
function t(key, ...args) {
  const text = TEXT[state.lang][key] ?? TEXT.en[key] ?? key;
  return text.replace(/\{(\d)\}/g, (_, i) => String(args[Number(i)]));
}

// A text of the mob (card, behaviour.md, the agent's answers) in German where review/de.json has it.
function tr(text) {
  return state.lang === "de" && typeof state.de[text] === "string" ? state.de[text] : text;
}

function setLanguage(lang) {
  state.lang = lang;
  try { localStorage.setItem("review-lang", lang); } catch { /* the choice is just not remembered */ }
  applyLanguage();
  tellLanguage();
}

// The agent must know the language the reviewer reads: the page tells the server when it loads, when the switch
// changes and when its window gets the focus (of two windows in different languages, the one in use wins).
function tellLanguage() {
  api("POST", "/api/language", {}).catch((err) => setStatus(t("err_server", err.message)));
}
window.addEventListener("focus", tellLanguage);

// Every text on the page again, after the language or the German texts changed.
function applyLanguage() {
  document.documentElement.lang = state.lang;
  for (const e of document.querySelectorAll("[data-i18n]")) e.textContent = t(e.dataset.i18n);
  for (const e of document.querySelectorAll("[data-i18n-title]")) e.title = t(e.dataset.i18nTitle);
  $("notetext").placeholder = t("note_placeholder");
  $("choicetext").placeholder = t("choice_note");
  $("reopennote").placeholder = t("reopen_note");
  $("revertreason").placeholder = t("revert_reason");
  $("lang-en").classList.toggle("active", state.lang === "en");
  $("lang-de").classList.toggle("active", state.lang === "de");
  setPlayButton();
  if (state.info) { showStage(); buildViewButtons(); renderTabs(); fillAnimations(); renderChoice(); requestDraw(); }
  if (state.concept) renderConcept();
  if (state.notes) renderNotes();
  renderCompare();
  renderRefs();
  renderSign();
  renderAgent();
  Tiles.relabel();
  if (state.info) drawSheet();                      // its caption
}

$("lang-en").addEventListener("click", () => setLanguage("en"));
$("lang-de").addEventListener("click", () => setLanguage("de"));

// --- small helpers -----------------------------------------------------------------------------

// The busy indicator shows while a request or a render has taken longer than BUSY_MS.
let busyCount = 0;
let busyTimer = null;
function busyStart() {
  busyCount++;
  if (!busyTimer) busyTimer = setTimeout(() => { $("busy").hidden = busyCount === 0; }, BUSY_MS);
}
function busyEnd() {
  busyCount = Math.max(0, busyCount - 1);
  if (busyCount > 0) return;
  clearTimeout(busyTimer);
  busyTimer = null;
  $("busy").hidden = true;
}

// A request to the server; every POST says the page's language, so what it sends records the language it was
// sent in (and /api/language keeps it for the agent).
async function api(method, path, body) {
  const options = { method, headers: {} };
  if (body !== undefined || method !== "GET") {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(method === "POST" ? { ...body, lang: state.lang } : body ?? {});
  }
  busyStart();
  try {
    const r = await fetch(path, options);
    const data = await r.json();
    if (!r.ok) throw new Error(data.error || r.statusText);
    return data;
  } finally {
    busyEnd();
  }
}

function el(tag, props = {}, ...children) {
  const e = document.createElement(tag);
  for (const [k, v] of Object.entries(props)) {
    if (k === "class") e.className = v; else e[k] = v;
  }
  e.append(...children);
  return e;
}

function button(label, onClick) {
  const b = el("button", { type: "button", textContent: label });
  b.addEventListener("click", (e) => { e.stopPropagation(); onClick().catch((err) => setStatus(err.message)); });
  return b;
}

function setStatus(text) { $("status").textContent = text || ""; }

// A yes/no question in the page (a <dialog>, not window.confirm); Cancel has the focus, Escape cancels.
function ask(text, yes = t("yes")) {
  return new Promise((resolve) => {
    const d = $("ask");
    $("asktext").textContent = text;
    $("askyes").textContent = yes;
    d.returnValue = "";
    d.addEventListener("close", () => resolve(d.returnValue === "yes"), { once: true });
    d.showModal();
  });
}

function query(params, model) {
  const q = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) {
    if (v === null || v === undefined || v === "") continue;
    q.set(k, typeof v === "boolean" ? (v ? "1" : "0") : String(v));
  }
  if (model) q.set("model", model);
  return q.toString();
}

function refUrl(file) { return "/refs/" + encodeURIComponent(file); }

// The marker of a point on the model, at CSS pixels of the box.
function placeMarkerAt(box, x, y) {
  const m = $("marker");
  box.append(m);
  m.style.left = x + "px";
  m.style.top = y + "px";
  m.hidden = false;
}

// Hidden and parked in the body, so rebuilding a list that held it does not throw it away.
function hideMarker() {
  const m = $("marker");
  m.hidden = true;
  document.body.append(m);
  for (const extra of document.querySelectorAll(".marker.extra")) extra.remove();
}

// Image pixel under a click, for an <img> drawn at any size.
function imagePixel(img, e, w, h) {
  const r = img.getBoundingClientRect();
  return [Math.floor((e.clientX - r.left) * w / r.width), Math.floor((e.clientY - r.top) * h / r.height)];
}

function flash(e) {
  e.scrollIntoView({ block: "center" });
  e.classList.add("flash");
  setTimeout(() => e.classList.remove("flash"), 1200);
}

// --- the stage tabs ------------------------------------------------------------------------------

// Each stage is a tab with its own view of the current model: Model flat grey at rest, Texture textured
// (with the texture sheet), Animation textured with playback. A tab opens once its stage is reached
// (the model tab also as soon as a model exists); notes written on a tab belong to its stage.
function reached(stage) {
  if (!state.info) return stage === "concept";
  if (stage === "variants") {
    const done = progress();
    // shipped once counts: a mob shipped without forms or coats never had its last stage approved on its own,
    // and an update that adds its first ones starts as just before Ship
    const once = ((state.notes && state.notes.events) || []).some((e) => e.kind === "ship");
    return hasVariants() && state.info.stage === LAST_STAGE && Boolean(state.info.model)
      && (done.approved.includes(LAST_STAGE) || done.shipped || once);
  }
  if (stage === "model" && state.info.model) return true;
  return STAGES.indexOf(stage) <= STAGES.indexOf(state.info.stage) && (stage === "concept" || Boolean(state.info.model));
}

function progress() {
  return (state.notes && state.notes.progress) || { approved: [], shipped: false, detour: null };
}

function renderTabs() {
  const detour = progress().detour;
  for (const b of $("tabs").children) {
    const stage = b.dataset.tab;
    if (stage === "variants") b.hidden = !hasVariants();
    b.disabled = !reached(stage);
    b.classList.toggle("active", stage === state.tab);
    b.classList.toggle("current", Boolean(state.info) && stage === state.info.stage);
    b.classList.toggle("detour", Boolean(detour) && stage === detour.stage);
    b.title = b.disabled ? t("tab_later") : detour && stage === detour.stage ? t("tab_detour")
      : state.info && stage === state.info.stage ? t("tab_current") : "";
  }
}

function showTab(tab) {
  if (!reached(tab)) tab = "concept";
  const was = state.tab;
  state.tab = tab;
  const modelTab = tab !== "concept";
  $("conceptpane").hidden = modelTab;
  $("modelpane").hidden = !modelTab;
  renderTabs();
  const hasModel = Boolean(state.info && state.info.model);
  $("refsection").hidden = !modelTab;
  if (!PLAY_TABS.includes(tab)) {
    stop();
    if (state.animation && PLAY_TABS.includes(was)) setAnimation("").catch(() => {});
  }
  if (!sheetTab(tab)) state.sheet = false;
  fillModels();
  showSheet();
  renderChoice();
  renderSign();
  if (!modelTab || !hasModel) return Promise.resolve();
  // the variants tab shows the chosen variant (or the main model, swapped); the stage tabs the main model
  if (tab === "variants" && !state.info.models.includes(state.variant)) {
    state.variant = (state.info.variants.find((v) => v.built) || { file: "" }).file;
  }
  if (tab !== "variants") state.swapped = false;
  const want = tab === "variants" && state.variant && !state.swapped ? state.variant : mainFile();
  return (want !== state.model ? selectModel(want) : loadScenes()).catch((err) => setStatus(err.message));
}

// The tabs with playback: the animation and the variants, which keep the animation and its time between them.
const PLAY_TABS = ["animated", "variants"];

function mainFile() { return `${state.info.mob}.bbmodel`; }
function hasVariants() { return Boolean(state.info && state.info.variants && state.info.variants.length); }
function variantLabel(file) {
  if (file === mainFile()) return t("main_model");
  const v = (state.info.variants || []).find((x) => x.file === file);
  return v ? v.name : file.replace(/\.bbmodel/, "");          // an old variant the card no longer names
}
// A look is a model file, with ":coat" for one of the card's coats.
function splitLook(look) { const i = look.indexOf(":"); return i < 0 ? [look, ""] : [look.slice(0, i), look.slice(i + 1)]; }

// What a tab shows: Model is flat grey, the others textured unless Flat grey is on.
function flatShown() { return state.tab === "model" || state.flat; }

// The tab a stage is seen on: the concept, or the stage's own tab.
function tabOfStage(stage) { return stage; }

for (const b of $("tabs").children) b.addEventListener("click", () => showTab(b.dataset.tab));

function stageName(stage) { return t("stage_" + stage); }

function showStage() {
  $("stagelabel").textContent = t("stage_badge", stageName(state.info.stage));
}

// --- the model viewers ---------------------------------------------------------------------------

// One viewer per shown model: the main model and the one beside it, at the same camera.
const slots = [1, 2].map((n) => ({
  n,
  pane: $("pane" + n), stage: $("stage" + n), pins: $("pins" + n), gizmo: $("gizmo" + n), front: $("front" + n),
  rings: $("rings" + n),
  cap: $("cap" + n),
  model: () => (choiceShown() ? state.info.choice.options[n - 1].file : n === 1 ? state.model : state.compare),
  viewer: null, scene: null, frames: null, framesKey: "", fr: null,
}));

const WEBGL = Viewer.GLViewer.supported();

function renderUrl(model) {
  return (camera, options, width, height) => "/api/render?" + query({
    yaw: camera.yaw, pitch: camera.pitch, zoom: camera.zoom, width, height,
    animation: state.animation || null, time: state.animation ? frameTime() : 0, grid: options.grid, flat: options.flat,
    ...layerShot(),
  }, model());
}

for (const slot of slots) {
  slot.viewer = WEBGL ? new Viewer.GLViewer(slot.stage) : new Viewer.ImageViewer(slot.stage, renderUrl(slot.model));
  slot.viewer.onresize = WEBGL ? drawNow : requestDraw;       // a resized canvas is empty until drawn
}

// The reference inset on the variants tab: the main model, small, in a corner of the first viewer, at the same
// camera, animation and time (or the variant, swapped). Clicks in it write no note.
const inset = { n: 0, stage: $("insetview"), model: insetModel, viewer: null, scene: null, frames: null, framesKey: "" };
if (WEBGL) {
  inset.viewer = new Viewer.GLViewer(inset.stage);
  inset.viewer.onresize = drawNow;
}
for (const box of [$("inset"), $("insetshow")]) {
  for (const kind of ["pointerdown", "pointerup", "click"]) box.addEventListener(kind, (e) => e.stopPropagation());
}

// The model the inset shows, or "" when it is not shown: hidden, a choice open, or that model already beside.
function insetModel() {
  if (!state.info || state.tab !== "variants" || !WEBGL || !state.inset || choiceShown()) return "";
  const other = state.swapped ? state.variant : mainFile();
  return other && other !== state.model && other !== state.compare ? other : "";
}

function renderInset() {
  const name = insetModel();
  const could = !state.inset && state.tab === "variants" && WEBGL && !choiceShown() && state.model !== mainFile()
    && state.compare !== mainFile();
  $("inset").hidden = !name;
  $("insetshow").hidden = !could;
  $("insetshow").textContent = t("inset_show", t("main_model"));
  $("insetlabel").textContent = name ? variantLabel(name) : "";
}

$("insethide").addEventListener("click", () => { state.inset = false; renderInset(); });
$("insetshow").addEventListener("click", () => {
  state.inset = true;
  renderInset();
  loadScenes().catch((err) => setStatus(err.message));
});
$("insetswap").addEventListener("click", () => {
  state.swapped = !state.swapped;
  selectModel(state.swapped ? mainFile() : state.variant).catch((err) => setStatus(err.message));
});

function shownSlots() { return WEBGL ? [...slots, inset] : slots; }

// Scenes, textures and frames are kept per model file and its time, so switching between the main model and
// its variants is instant once each was shown.
const cache = new Map();
function cached(key, load) {
  if (!cache.has(key)) {
    const promise = load();
    promise.catch(() => cache.delete(key));
    cache.set(key, promise);
  }
  return cache.get(key);
}

let colors = null;
function readColors() {
  const s = slots[0].stage;
  colors = { plate: Viewer.cssColor(s, "--plate"), line: Viewer.cssColor(s, "--plate-line"),
    arrow: Viewer.cssColor(s, "--plate-arrow") };
}
matchMedia("(prefers-color-scheme: dark)").addEventListener("change", () => { readColors(); requestDraw(); });

function activeSlots() { return slots.filter((s) => s.model() && s.scene); }

// The scene of a slot's model, read again when the model file changed.
async function loadScene(slot) {
  const name = slot.model();
  if (!name) { slot.scene = null; return; }
  const stamp = stampOf(name);
  if (slot.scene && slot.scene.model === name && slot.scene.stamp === stamp) return;
  const { scene, image } = await cached(`scene|${name}|${stamp}`, async () => {
    const scene = await api("GET", "/api/scene?" + query({}, name));
    let image = null;
    if (scene.texture && WEBGL) {
      const r = await fetch("/api/texture?" + query({}, name));
      if (r.ok) image = await createImageBitmap(await r.blob(), { premultiplyAlpha: "none", colorSpaceConversion: "none" });
    }
    return { scene, image };
  });
  if (slot.model() !== name) return;               // another model was picked meanwhile
  slot.scene = scene;
  slot.viewer.setScene(scene, image);
  slot.framesKey = "";
  await loadFrames(slot);
}

// What /api/frames is asked for a slot's model: the chosen animation and what the row adds to it, the added
// clips `clock` seconds on. The key also follows the play data, which says what is added.
function framesRequest(slot, clock) {
  const { over, standing } = layers();
  const added = over || standing ? { over, standing, clock } : {};
  const params = query({ animation: state.animation, fps: FPS, ...added }, slot.scene.model);
  return { params, key: `${slot.scene.stamp}|${params}` + (over || standing ? `|${state.info.plays}` : "") };
}

function fetchFrames(slot, clock) {
  const { params, key } = framesRequest(slot, clock);
  return cached(`frames|${key}`, async () => {
    const f = await api("GET", "/api/frames?" + params);
    return { ...f, matrices: f.matrices.map((m) => new Float32Array(m)) };
  });
}

// The cubes' matrices per frame of the chosen animation, or none (the rest pose). keep: the frames shown stay
// until the new ones are there (the same animation, its added clips further on or changed).
async function loadFrames(slot, keep = false) {
  const key = slot.scene ? framesRequest(slot, state.clock).key : "";
  if (key === slot.framesKey) return;
  slot.framesKey = key;
  if (!keep) slot.frames = null;
  if (slot.scene && state.animation) {
    try {
      const f = await fetchFrames(slot, state.clock);
      if (slot.framesKey !== key) return;
      slot.frames = f;
      prefetch();
    } catch {
      if (slot.framesKey === key) slot.frames = null;      // a variant without this animation stays at rest
    }
  }
  requestDraw();
}

// The frames after the next turn of a playing that turns back, asked for ahead so that the turn does not wait.
function prefetch() {
  const a = currentAnimation(), f = slots[0].frames;
  const span = a && turnSpan(a);
  if (!span || !f || !f.period) return;
  const clock = turned(state.clock + span[1] - span[0], f.period);
  for (const slot of shownSlots()) if (slot.scene && slot.frames) fetchFrames(slot, clock).catch(() => {});
}

// A model file's time: the mob's own models, or an option of the open choice.
function stampOf(name) {
  const option = state.info.choice && state.info.choice.options.find((o) => o.file === name);
  return option ? option.stamp : state.info.stamps[name];
}

async function loadScenes() {
  await Promise.all(shownSlots().map(loadScene));
  requestDraw();
}

// The frame of the shown time: its index into the frames, and its time, which notes and picks use. In the last
// half frame of a loop it stays on the last frame: frame 0 of these frames has the added clips one turn behind,
// until play() turns back and takes the frames with their clock moved on.
function frameIndex(frames) {
  const count = frames.matrices.length;
  if (frames.loop !== "loop" && state.time >= frames.length) return count - 1;      // its last pose, between two frames or not
  return Math.min(Math.round(state.time * frames.fps), count - 1);
}

function frameTime() {
  const f = slots[0].frames;
  return f ? Math.round(f.times[frameIndex(f)] * 10000) / 10000 : round2(state.time);
}

// The next screen refresh, or after FALLBACK_MS where an embedded or hidden browser slows down
// requestAnimationFrame; whichever comes first.
const FALLBACK_MS = 40;
function nextFrame(then) {
  let done = false;
  const go = () => { if (!done) { done = true; then(performance.now()); } };
  requestAnimationFrame(go);
  setTimeout(go, FALLBACK_MS);
}

let drawQueued = false;
function requestDraw() {
  if (drawQueued) return;
  drawQueued = true;
  nextFrame(drawNow);
}

// How much larger the model beside is drawn than at the shown zoom: each model's camera fits that model
// alone, so the one beside gets the zoom that draws it at the main model's scale (a calf smaller than the
// adult). A note on it keeps that zoom, so the server's picture and pick are the view the reviewer saw.
function besideScale() {
  const main = slots[0].scene, beside = slots[1].scene;
  if (!state.compare || choiceShown() || !main || !beside || beside.model !== state.compare) return 1;
  return beside.frame.radius / main.frame.radius;
}

function cameraOf(slot) {
  const zoom = slot.n === 2 ? Math.round(state.zoom * besideScale() * 10000) / 10000 : state.zoom;
  return { yaw: state.yaw, pitch: state.pitch, zoom };
}

function drawNow() {
  drawQueued = false;
  if (!state.info || !(state.info.model || choiceShown()) || state.tab === "concept") return;
  if (!colors) readColors();
  const camera = cameraOf(slots[0]);
  for (const slot of slots) {
    if (!slot.model() || !slot.scene) continue;
    slot.viewer.setPose(slot.frames ? slot.frames.matrices[frameIndex(slot.frames)] : null);
    slot.fr = slot.viewer.draw(cameraOf(slot), { grid: state.grid, flat: flatShown(), colors });
    drawOverlays(slot);
  }
  renderInset();
  if (inset.model() && inset.scene && inset.scene.model === inset.model()) {
    inset.viewer.setPose(inset.frames ? inset.frames.matrices[frameIndex(inset.frames)] : null);
    inset.viewer.draw(camera, { grid: false, flat: flatShown(), colors, tight: true });
  }
  showControls();
}

// The camera of a slot as a note keeps it: its size in CSS pixels (at most 2000, as the server allows).
function shotOf(slot) {
  const [w, h] = slot.viewer.size;
  const s = Math.min(1, 2000 / w, 2000 / h);
  return {
    scale: s,
    camera: {
      ...cameraOf(slot),
      width: Math.max(64, Math.round(w * s)), height: Math.max(64, Math.round(h * s)),
      animation: state.animation || null, time: state.animation ? frameTime() : 0,
      part: null, grid: state.grid, flat: flatShown(), ...layerShot(),
    },
  };
}

// --- overlays: the axis gizmo, the front mark, the rotation rings, the notes' pins -------------------

const AXES = [["axis_up", [0, 1, 0], "--axis-up"], ["axis_left", [-1, 0, 0], "--axis-left"],
  ["axis_front", [0, 0, -1], "--axis-front"]];
const SIDE_DIRECTIONS = { north: [0, 0, -1], south: [0, 0, 1], east: [1, 0, 0], west: [-1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };

function drawGizmo(svg, basis) {
  const L = 36;
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  const parts = AXES.map(([key, d, color]) => {
    const dx = dot(d, basis.right) * L, dy = -dot(d, basis.up) * L, at = dot(d, basis.toward);
    return { key, color: `var(${color})`, dx, dy, at };
  }).sort((a, b) => a.at - b.at);                   // axes pointing at the viewer on top
  let out = "";
  for (const p of parts) {
    const len = Math.hypot(p.dx, p.dy);
    const fade = p.at < -0.2 ? ' opacity=".5"' : "";
    if (len < 0.35 * L) {
      const label = `${t(p.key)} ${t(p.at > 0 ? "axis_toward" : "axis_away")}`;
      out += `<g${fade}><circle r="7" fill="none" stroke="${p.color}" stroke-width="2.5"/>`
        + `<circle r="2.5" fill="${p.color}"/>`
        + `<text class="label" y="22" text-anchor="middle" fill="${p.color}" stroke="var(--surface)" stroke-width="3" paint-order="stroke">${label}</text></g>`;
      continue;
    }
    const ux = p.dx / len, uy = p.dy / len;
    const hx = p.dx - ux * 7, hy = p.dy - uy * 7;
    const head = `${p.dx},${p.dy} ${hx - uy * 4.5},${hy + ux * 4.5} ${hx + uy * 4.5},${hy - ux * 4.5}`;
    const lx = p.dx + ux * 14, ly = p.dy + uy * 14 + 4;
    out += `<g${fade}><line x1="0" y1="0" x2="${hx}" y2="${hy}" stroke="${p.color}" stroke-width="3" stroke-linecap="round"/>`
      + `<polygon points="${head}" fill="${p.color}"/>`
      + `<text class="label" x="${lx}" y="${ly}" text-anchor="middle" fill="${p.color}" stroke="var(--surface)" stroke-width="3" paint-order="stroke">${t(p.key)}</text></g>`;
  }
  svg.innerHTML = out + '<circle class="hub" r="4"/>';
}

// The rotation notation (geometry.NOTATION): per ring its text, colour (the axis it turns about, as the
// gizmo colours it) and plane (u, v), a positive turn taking u towards v, right-handed, as rot(x, y, z) in
// build.py; each arc ends at its own side so the arrows stay apart: pitch in front pointing up (nose up), yaw
// at the mob's right pointing forwards (nose to its left), roll on top pointing to its left (right side up).
const RINGS = [["rot_pitch", "--axis-left", [0, 1, 0], [0, 0, 1], 270],
  ["rot_yaw", "--axis-up", [0, 0, 1], [1, 0, 0], 90],
  ["rot_roll", "--axis-front", [1, 0, 0], [0, 1, 0], 90]];
const RING_PX = 72;             // the rings' radius on screen, whatever the zoom
const RING_SWEEP = 270;         // degrees of each ring drawn, up to its arrow

// Where the rings sit: the pivot of the marked point's part in the shown frame, else the model's centre.
function ringCentre(slot, marked) {
  const point = marked && marked.model === slot.model() ? marked.point : null;
  if (point && point.part) {
    const i = slot.scene.cubes.findIndex((c) => c.name === point.cube && c.part === point.part);
    const at = i >= 0 && slot.viewer.pivotOf(i);
    if (at) return { at, part: point.part.split("/").pop() };
  }
  return { at: slot.scene.frame.centre, part: "" };
}

function drawRings(svg, fr, centre) {
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  const { toward } = fr.basis;
  const r = RING_PX / fr.ppu;
  const [cx, cy] = Viewer.project(fr, centre.at);
  const halo = 'stroke="var(--surface)" stroke-width="3" paint-order="stroke"';
  let back = "", front = "";
  for (const [key, color, u, v, end] of RINGS) {
    const at = (deg) => {
      const a = deg * Math.PI / 180, c = Math.cos(a) * r, s = Math.sin(a) * r;
      const d = [0, 1, 2].map((k) => u[k] * c + v[k] * s);
      return { xy: Viewer.project(fr, d.map((x, k) => x + centre.at[k])), near: dot(d, toward) >= -1e-9 };
    };
    // the arc in runs on the near and the far side of the pivot; the far side fainter
    const runs = [];
    for (let deg = end - RING_SWEEP; deg <= end + 1e-9; deg += 6) {
      const p = at(deg);
      const last = runs[runs.length - 1];
      if (!last || last.near !== p.near) runs.push({ near: p.near, points: last ? [last.points[last.points.length - 1]] : [] });
      runs[runs.length - 1].points.push(p.xy);
    }
    for (const run of runs) {
      const d = "M" + run.points.map(([x, y]) => `${x.toFixed(1)},${y.toFixed(1)}`).join("L");
      const path = `<path d="${d}" fill="none" stroke="var(--surface)" stroke-width="6" stroke-linecap="round"/>`
        + `<path d="${d}" fill="none" stroke="var(${color})" stroke-width="2.5" stroke-linecap="round"/>`;
      if (run.near) front += path; else back += `<g opacity=".45">${path}</g>`;
    }
    // the arrowhead at the end, along the arc's direction on screen; a dot where that points at or away from you
    const tip = at(end);
    const tangent = [0, 1, 2].map((k) => v[k] * Math.cos(end * Math.PI / 180) - u[k] * Math.sin(end * Math.PI / 180));
    let tx = dot(tangent, fr.basis.right), ty = -dot(tangent, fr.basis.up);
    const len = Math.hypot(tx, ty);
    const [x, y] = tip.xy;
    let mark;
    if (len < 0.25) {
      mark = `<circle cx="${x}" cy="${y}" r="4.5" fill="var(${color})" stroke="var(--surface)" stroke-width="1.5"/>`;
    } else {
      tx /= len; ty /= len;
      const bx = x - tx * 11, by = y - ty * 11;
      mark = `<polygon points="${x + tx * 2},${y + ty * 2} ${bx - ty * 6},${by + tx * 6} ${bx + ty * 6},${by - tx * 6}" `
        + `fill="var(${color})" stroke="var(--surface)" stroke-width="1.5" stroke-linejoin="round"/>`;
    }
    // the label beyond the tip, away from the pivot on screen
    let ox = x - cx, oy = y - cy;
    const away = Math.hypot(ox, oy);
    if (away < 8) { ox = len < 0.25 ? 0 : tx; oy = len < 0.25 ? -1 : ty; } else { ox /= away; oy /= away; }
    const label = `<text class="label" x="${x + ox * 22}" y="${y + oy * 22 + 4}" text-anchor="middle" fill="var(${color})" ${halo}>${t(key)}</text>`;
    const group = mark + label;
    if (tip.near) front += group; else back += `<g opacity=".6">${group}</g>`;
  }
  const hub = `<circle cx="${cx}" cy="${cy}" r="3.5" fill="var(--text)" stroke="var(--surface)" stroke-width="1.5"/>`
    + (centre.part ? `<text class="part" x="${cx}" y="${cy - 9}" text-anchor="middle" fill="var(--text)" ${halo}>${centre.part.replace(/[&<>]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;" })[c])}</text>` : "");
  svg.innerHTML = back + front + hub;
}

function poseMatches(camera) {
  if ((camera.animation || "") !== state.animation) return false;
  if (!state.animation) return true;
  const shown = layerShot();
  if ((camera.over || "") !== (shown.over || "") || Boolean(camera.standing) !== Boolean(shown.standing)
      || (camera.clock || 0) !== (shown.clock || 0)) return false;
  return Math.abs((camera.time || 0) - frameTime()) < 0.02;
}

function drawOverlays(slot) {
  const fr = slot.fr;
  if (!fr) return;
  drawGizmo(slot.gizmo, fr.basis);
  // the arrow's label, where the arrow is: not over the model where the model covers that point
  const frontAt = slot.viewer.frontPoint();
  const [fx, fy] = Viewer.project(fr, frontAt);
  slot.front.hidden = fx < 40 || fy < 60 || fx > fr.width - 40 || fy > fr.height - 30
    || slot.viewer.covers(frontAt, fr.basis.toward);
  Object.assign(slot.front.style, { left: fx + "px", top: fy + "px" });
  const choice = choiceShown();
  slot.cap.hidden = !state.compare && !choice && state.tab !== "variants";
  slot.cap.classList.toggle("option", choice);
  slot.cap.textContent = choice ? optionCaption(slot.n - 1) : variantLabel(slot.model());
  slot.pins.textContent = "";
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  for (const note of state.notes && !choice ? state.notes.notes : []) {
    if (note.status === "accepted" || !note.point || note.model !== slot.model() || !poseMatches(note.camera)) continue;
    for (const point of notePoints(note)) {
      const [x, y] = Viewer.project(fr, point.position);
      const pin = el("button", { type: "button", class: `pin ${note.status}`, title: `#${note.number} ${note.original || note.text}` },
        el("span", { textContent: String(note.number) }));
      if (dot(SIDE_DIRECTIONS[point.face] || [0, 0, 0], fr.basis.toward) < -0.1) pin.classList.add("behind");
      Object.assign(pin.style, { left: x + "px", top: y + "px" });
      pin.addEventListener("pointerdown", (e) => e.stopPropagation());
      pin.addEventListener("click", (e) => { e.stopPropagation(); restore(note); flashNote(note.number); });
      slot.pins.append(pin);
    }
  }
  // the point of the open note box, else the point of the note last clicked; it follows the camera
  const p = state.pending;
  const marked = p && p.kind === "model"
    ? (p.point ? { model: p.model, camera: p.camera, point: p.point, points: (p.points || []).filter((q) => q.point).map((q) => q.point) } : null)
    : state.markNote;
  slot.rings.toggleAttribute("hidden", !state.rotation || choice);       // an SVG element has no hidden property
  if (state.rotation && !choice) drawRings(slot.rings, fr, ringCentre(slot, marked));
  for (const extra of slot.stage.querySelectorAll(".marker.extra")) extra.remove();
  if (marked && marked.model === slot.model() && poseMatches(marked.camera)) {
    const [first, ...others] = notePoints(marked);
    const [x, y] = Viewer.project(fr, first.position);
    placeMarkerAt(slot.stage, x, y);
    for (const point of others) {
      const [ox, oy] = Viewer.project(fr, point.position);
      slot.stage.append(el("div", { class: "marker extra", style: `left: ${ox}px; top: ${oy}px` }));
    }
  } else if (marked && slot.n === 1 && $("marker").parentElement === slot.stage) {
    hideMarker();
  }
}

function showControls() {
  for (const b of $("viewbuttons").children) {
    const [yaw, pitch] = state.info.views[b.dataset.view];
    b.classList.toggle("active", yaw === state.yaw && pitch === state.pitch);
  }
  $("grid").setAttribute("aria-pressed", String(state.grid));
  $("flat").setAttribute("aria-pressed", String(state.flat));
  $("flat").hidden = state.tab === "model";
  $("rotation").setAttribute("aria-pressed", String(state.rotation));
  $("rotation").title = t("rot_legend") + "\n" + t("rot_legend2");
  $("sheet").hidden = !sheetTab(state.tab) || !slots[0].scene || !slots[0].scene.texture;
  $("sheet").setAttribute("aria-pressed", String(state.sheet));
  const a = currentAnimation();
  const time = $("time");
  if (a && document.activeElement !== time) time.value = state.time;
  time.style.setProperty("--fill", a ? (100 * state.time / a.length) + "%" : "0%");
  $("timelabel").textContent = a ? `${state.time.toFixed(2)} / ${a.length.toFixed(2)} s` : "";
  const f = slots[0].frames;
  const added = [f && f.heard && f.heard.length ? t("heard", f.heard.join(", ")) : "",
    f && f.quiet && f.quiet.length ? t("quiet", f.quiet.join(", ")) : ""].filter(Boolean).join(" · ");
  $("layers").hidden = !added;
  if ($("layers").textContent !== added) $("layers").textContent = added;
}

// The floating toolbars wrap onto more rows when the viewer is narrow; the sketch toolbar, its boxes and the
// part list sit below however many rows there are (--tools-bottom on the viewer panes).
{
  const tools = document.querySelector(".viewtools");
  new ResizeObserver(() => {
    tools.parentElement.style.setProperty("--tools-bottom", (tools.offsetTop + tools.offsetHeight + 8) + "px");
  }).observe(tools);
}

// --- orbit, zoom, views ------------------------------------------------------------------------

let drag = null;
let zoomRaw = 1;

for (const slot of slots) {
  const stage = slot.stage;
  stage.addEventListener("pointerdown", (e) => {
    if (e.button !== 0) return;
    drag = { x: e.clientX, y: e.clientY, yaw: state.yaw, pitch: state.pitch, moved: false };
    stage.setPointerCapture(e.pointerId);
  });
  stage.addEventListener("pointermove", (e) => {
    if (!drag) return;
    const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
    if (!drag.moved && Math.hypot(dx, dy) < 4) return;
    if (!drag.moved) { drag.moved = true; stage.classList.add("dragging"); }
    state.yaw = ((Math.round(drag.yaw - dx / 2) % 360) + 360) % 360;
    state.pitch = Math.max(-90, Math.min(90, Math.round(drag.pitch + dy / 2)));
    requestDraw();
  });
  stage.addEventListener("pointerup", (e) => {
    if (!drag) return;
    const wasDrag = drag.moved;
    drag = null;
    stage.classList.remove("dragging");
    if (wasDrag || !slot.scene || choiceShown()) return;     // the options take their note with the answer
    const r = stage.getBoundingClientRect();
    if (window.Editor && Editor.click(slot, e.clientX - r.left, e.clientY - r.top, e)) return;   // a sketch tool took it
    openModelNote(slot, e.clientX - r.left, e.clientY - r.top, e);
  });
  stage.addEventListener("pointercancel", () => { drag = null; stage.classList.remove("dragging"); });
  stage.addEventListener("wheel", (e) => {
    e.preventDefault();
    const pixels = e.deltaY * (e.deltaMode === 1 ? 16 : e.deltaMode === 2 ? 400 : 1);
    zoomRaw = Math.max(0.1, Math.min(20, zoomRaw * Math.exp(-pixels * 0.0015)));
    state.zoom = round2(zoomRaw);
    requestDraw();
  }, { passive: false });
}

function setCamera(yaw, pitch, zoom) {
  Object.assign(state, { yaw, pitch, zoom });
  zoomRaw = zoom;
  requestDraw();
}

$("grid").addEventListener("click", () => { state.grid = !state.grid; requestDraw(); });
$("flat").addEventListener("click", () => { state.flat = !state.flat; requestDraw(); });
$("rotation").addEventListener("click", () => { state.rotation = !state.rotation; requestDraw(); });
$("sheet").addEventListener("click", () => { state.sheet = !state.sheet; showSheet(); });
$("uvlines").addEventListener("change", () => showSheet());

function buildViewButtons() {
  const box = $("viewbuttons");
  box.textContent = "";
  for (const [name, [yaw, pitch]] of Object.entries(state.info.views)) {
    const b = el("button", { type: "button", textContent: t("view_" + name) });
    b.dataset.view = name;
    b.addEventListener("click", () => setCamera(yaw, pitch, 1));
    box.append(b);
  }
  if (state.tab !== "concept") showControls();
}

// --- animations --------------------------------------------------------------------------------

const FPS = 60;
const PLAY_PATH = "M4 2.5v11l9-5.5z", PAUSE_PATH = "M3.5 2.5h3.2v11H3.5zM9.3 2.5h3.2v11H9.3z";

// The animations of the shown model, or of option A while a choice is open.
function animations() { return choiceShown() ? state.info.choice.options[0].animations : state.info.animations; }

function currentAnimation() {
  return animations().find((a) => a.name === state.animation) || null;
}

// The kinds of clip the play data knows, in the dropdown's order (docs/animating.md#how-the-game-plays-a-clip).
const KINDS = ["gait", "action", "ambient", "gesture", "base"];

// The dropdown: the animations under their kind, where the play data says it, else as one list.
function fillAnimations() {
  const anims = $("animation");
  anims.replaceChildren(anims.options[0]);
  const all = animations();
  const text = (a) => `${a.name} · ${a.length} s${a.loop === "loop" ? " · loop" : ""}`
    + (a.section ? ` · ${t("loop_section", ...a.section)}` : "");
  for (const kind of all.some((a) => a.play) ? [...KINDS, "other"] : [""]) {
    const options = all.filter((a) => !kind || (KINDS.includes(a.play) ? a.play : "other") === kind)
      .map((a) => new Option(text(a), a.name));
    if (kind && options.length) anims.append(el("optgroup", { label: t("kind_" + kind) }, ...options));
    else anims.append(...options);
  }
  if (!currentAnimation()) { state.animation = ""; state.time = 0; stop(); }
  anims.value = state.animation;
  const a = currentAnimation();
  $("time").disabled = $("play").disabled = !a;
  $("time").max = a ? a.length : 1;
  $("time").step = 1 / FPS;
  $("time").value = state.time;
  showLayers();
}

// What the row adds to the chosen animation, as far as the play data allows it for that animation: the clip
// it plays over and whether the ambients are on.
function layers() {
  const a = currentAnimation();
  return { over: a && (a.over || []).includes(state.over) ? state.over : "",
    standing: Boolean(a && state.standing && (a.ambients || []).length) };
}

// The same as a shot keeps it (camera.Shot): nothing where the animation plays alone.
function layerShot() {
  const { over, standing } = layers();
  return over || standing ? { over: over || null, standing, clock: state.clock } : {};
}

// The row's controls for the chosen animation: Hold for an action with a loop section, which the time bar
// marks; Over with the clips it may play over; Ambients where the model has some.
function showLayers() {
  const a = currentAnimation();
  const { over, standing } = layers();
  const section = a && a.section;
  $("hold").hidden = !section;
  $("hold").setAttribute("aria-pressed", String(state.hold));
  $("time").style.setProperty("--from", section ? (100 * section[0] / a.length) + "%" : "0%");
  $("time").style.setProperty("--to", section ? (100 * section[1] / a.length) + "%" : "0%");
  const choices = a && a.over || [];
  $("over").replaceChildren($("over").options[0], ...choices.map((name) => new Option(name, name)));
  $("over").value = over;
  $("overfield").hidden = !choices.length;
  $("standing").hidden = !(a && (a.ambients || []).length);
  $("standing").setAttribute("aria-pressed", String(standing));
}

async function setAnimation(name, time = 0, clock = 0) {
  state.animation = name;
  state.time = time;
  state.clock = clock;
  stop();
  fillAnimations();
  await Promise.all(shownSlots().map((slot) => loadFrames(slot)));
  requestDraw();
}

// Another choice of what plays with the animation: its frames again, the added clips from their start.
function setLayers(change) {
  Object.assign(state, change, { clock: 0 });
  showLayers();
  Promise.all(shownSlots().map((slot) => loadFrames(slot, true))).then(requestDraw).catch((err) => setStatus(err.message));
}

$("hold").addEventListener("click", () => { state.hold = !state.hold; showLayers(); prefetch(); });
$("over").addEventListener("change", (e) => setLayers({ over: e.target.value }));
$("standing").addEventListener("click", () => setLayers({ standing: !layers().standing }));

$("animation").addEventListener("change", (e) => setAnimation(e.target.value).catch((err) => setStatus(err.message)));

$("time").addEventListener("input", (e) => {
  stop();
  state.time = Number(e.target.value);
  requestDraw();
});

$("play").addEventListener("click", () => (state.playing ? stop() : play()));

function setPlayButton() {
  $("playicon").setAttribute("d", state.playing ? PAUSE_PATH : PLAY_PATH);
  $("play").setAttribute("aria-label", t(state.playing ? "pause" : "play"));
  $("play").title = t(state.playing ? "pause" : "play");
}

// Where playing turns back, [to, from the end of]: an action's loop section while it is held, the whole of an
// animation that loops; null for one that plays to its end.
function turnSpan(a) {
  if (state.hold && a.section) return a.section;
  return a.loop === "loop" ? [0, a.length] : null;
}

// The added clips' clock after they ran on to `clock`: they show the same again after their period.
function turned(clock, period) {
  const c = Math.round((clock % period) * 1e4) / 1e4;
  return c >= period ? 0 : c;
}

// The seam of a held loop section, as it passes: the time lights up for a moment.
function markSeam() {
  $("timelabel").classList.add("seam");
  setTimeout(() => $("timelabel").classList.remove("seam"), 250);
}

let plays = 0;                  // counts the calls of play(), so that one that waits for frames ends when another began

// Plays in real time, one drawn frame per screen refresh; the frames come from the server already. Playing
// turns back at the end of a held loop section or of a looping animation (turnSpan), with no blend, as the
// game does; what the row adds to the animation runs on meanwhile, so its frames for the time after the turn
// are taken (asked for ahead by prefetch; if they are not there yet, the picture waits for them).
function play() {
  const a = currentAnimation();
  if (!a) return;
  if (a.loop !== "loop" && state.time >= a.length) state.time = 0;
  state.playing = true;
  setPlayButton();
  const run = ++plays;
  let last = performance.now();
  const tick = (now) => {
    if (!state.playing || run !== plays) return;
    const before = state.time;
    state.time += (now - last) / 1000;
    last = now;
    const span = turnSpan(a);
    if (span && before < span[1] && state.time >= span[1]) {
      state.time = span[0] + (state.time - span[1]) % (span[1] - span[0]);
      if (a.loop !== "loop") markSeam();
      const period = slots[0].frames && slots[0].frames.period;
      if (period) {
        state.clock = turned(state.clock + span[1] - span[0], period);
        Promise.all(shownSlots().map((slot) => loadFrames(slot, true))).then(() => {
          last = performance.now();
          drawNow();
          if (state.playing && run === plays) nextFrame(tick);
        }).catch((err) => { stop(); setStatus(err.message); });
        return;
      }
    } else if (state.time >= a.length) {
      state.time = a.length;
      stop();
    }
    drawNow();
    if (state.playing) nextFrame(tick);
  };
  nextFrame(tick);
}

// Stops on the frame shown, so a note written now is on exactly that frame.
function stop() {
  state.playing = false;
  setPlayButton();
  const f = slots[0].frames;
  if (f) state.time = f.times[frameIndex(f)];
  requestDraw();
}

// --- the note box ------------------------------------------------------------------------------

function describe(note) {
  const target = note.target;
  if (target && target.kind === "heading") {
    return target.heading === "Summary" && target.file === "behaviour.md" ? t("summary")
      : t("where_heading", target.file, tr(target.heading));
  }
  if (target && target.kind === "card") return t(target.table);
  if (note.choice) return t("choice_title");
  if (note.questions) return t("q_note");
  // the first of its points (on the model, then the texture sheet, then reference images) and how many it has
  const p = note.point, sheet = note.sheet || [], refs = refPoints(note);
  const where = p ? t("where_point", p.part || "(no group)", p.cube, p.face, p.texel.join(", "))
    : sheet.length ? sheetWhere(sheet[0].sheet, sheet[0].faces)
    : refs.length ? t("where_ref", refs[0].file, refs[0].pixel.join(", ")) : null;
  if (!where) return t("where_general") + selectedText(note);
  const n = notePoints(note).length + sheet.length + refs.length;
  return (n > 1 ? `${where} · ${t(n === sheet.length ? "n_texels" : "n_points", n)}` : where) + selectedText(note);
}

// The points of reference images a note is on: its target's, then the further ones (shift-clicks).
function refPoints(note) {
  return [...(note.target && note.target.kind === "ref" ? [note.target] : []), ...(note.refs || [])];
}

// The selection kept with a note, as a short tail of its description.
function selectedText(note) {
  return note.selection && note.selection.length && window.Parts ? ` · ${t("selected_with", Parts.summary(note.selection))}` : "";
}

// The points of the model a note is on: several when the reviewer shift-clicked, else its one point.
function notePoints(note) {
  return note.points && note.points.length ? note.points : note.point ? [note.point] : [];
}

// Whether two cameras show the model the same way, whatever the size of the viewer, its grid and its shading.
function samePose(a, b) {
  return Object.keys({ ...a, ...b }).every((k) => ["width", "height", "grid", "flat"].includes(k) || a[k] === b[k]);
}

// A texel of the texture sheet and the faces it lies on, in words.
function sheetWhere(texel, faces) {
  const names = faces.map((f) => `${f.part || "(no group)"}/${f.cube} ${f.face}`).join(", ");
  return t("where_sheet", texel.join(", "), names || t("sheet_no_face"));
}

// The note box's line saying what the note is on, with a counter when it is on several points or texels.
function showWhere(text, count, unit = "n_points") {
  const where = $("notewhere");
  where.replaceChildren(text);
  if (count > 1) where.append(" ", el("span", { class: "count", textContent: t(unit, count) }));
}

// The note box stays open, with its text, through turning, zooming, other views and tabs, playing and
// rebuilds, until it is saved or cancelled. Opened again while open (a click on the model, say), it keeps
// its text and place and only changes what the note is on. The same box takes further instructions for an
// answered note (kind instruct); while it does, a click elsewhere does not turn them into a new note.
function openNoteBox(pending, where, e) {
  if (instructing() && pending.kind !== "instruct") return;
  const box = $("notebox");
  const wasOpen = !box.hidden;
  hideMarker();
  state.markNote = null;
  state.shownNote = null;
  state.pending = pending;
  pending.view = noteView(pending);
  $("notewhere").textContent = where;
  if (!wasOpen) {
    const x = e ? e.clientX + 12 : 24, y = e ? e.clientY + 12 : 72;
    box.style.left = Math.max(8, Math.min(x, window.innerWidth - 360)) + "px";
    box.style.top = Math.max(8, Math.min(y, window.innerHeight - 260)) + "px";
  }
  box.hidden = false;
  if (!wasOpen) {                                    // all of it inside the window, at its real size
    box.style.left = Math.max(8, Math.min(box.offsetLeft, window.innerWidth - box.offsetWidth - 8)) + "px";
    box.style.top = Math.max(8, Math.min(box.offsetTop, window.innerHeight - box.offsetHeight - 8)) + "px";
  }
  $("notetext").focus();
}

// The box can be dragged by anything in it that is not a field, a button or a link (its line saying where the
// note is, its edges); it stays inside the window.
{
  const box = $("notebox");
  let drag = null;
  box.addEventListener("pointerdown", (e) => {
    if (e.button !== 0 || e.target.closest("textarea, input, button, a, select, label, img")) return;
    e.preventDefault();
    const r = box.getBoundingClientRect();
    drag = { dx: e.clientX - r.left, dy: e.clientY - r.top };
    box.setPointerCapture(e.pointerId);
    box.classList.add("moving");
  });
  box.addEventListener("pointermove", (e) => {
    if (!drag) return;
    const w = box.offsetWidth, h = box.offsetHeight;
    box.style.left = Math.max(0, Math.min(e.clientX - drag.dx, window.innerWidth - w)) + "px";
    box.style.top = Math.max(0, Math.min(e.clientY - drag.dy, window.innerHeight - h)) + "px";
  });
  const end = () => { drag = null; box.classList.remove("moving"); };
  box.addEventListener("pointerup", end);
  box.addEventListener("pointercancel", end);
}

function instructing() { return !$("notebox").hidden && Boolean(state.pending) && state.pending.kind === "instruct"; }

// Closes the box (saved or cancelled); its text goes with it.
function hideNoteBox() {
  $("notebox").hidden = true;
  $("notetext").value = "";
  noteImages.clear();
  hideMarker();
  state.pending = null;
  state.markNote = null;
  requestDraw();
  drawMarks();
}

// --- points of a note ---------------------------------------------------------------------------
// A plain click on the model, the texture sheet (Note tool) or a reference image starts a note on that point. A
// shift-click adds a point to the open note, wherever it is: on the model (all its points in one view), on the
// sheet or on any reference, beside the model or enlarged. Only clicks into the pictures count: tabs, bars and
// buttons around them change nothing, so another window's tab can be brought up between shift-clicks.

// The open note a shift-click adds to: one on the model or on a reference that already has a point; else null.
function addingTo(e, model = null) {
  const p = state.pending;
  if (!e || !e.shiftKey || $("notebox").hidden || !p || !["model", "ref"].includes(p.kind)) return null;
  Object.assign(p, { points: p.points || [], texels: p.texels || [], refs: p.refs || [] });
  if (!p.points.length && !p.texels.length && !p.refs.length) return null;
  return !model || !p.model || p.model === model ? p : null;
}
const MAX_PLACES = 20;                 // of each kind: as MAX_POINTS in review.py and sketch.MAX_SHEET

// What the open note is on, in its line: its first point and how many it has.
function showPending() {
  const p = state.pending;
  const found = p.points.filter((q) => q.point);
  const scene = slots.map((s) => s.scene).find((sc) => sc && sc.model === p.model);
  const [u, v] = p.texels[0] || [];
  const where = found.length ? `${p.model} › ${describe({ point: found[0].point })}`
    : p.texels.length ? `${p.model} › ${sheetWhere([u, v], scene ? sheetFaces(scene, u, v) : [])}`
    : p.refs.length ? describe({ target: { kind: "ref", ...p.refs[0] } }) : t("nothing_here");
  const n = found.length + p.texels.length + p.refs.length;
  showWhere(where, n, n === p.texels.length ? "n_texels" : "n_points");
  drawMarks();
}

// A click on the model at (x, y) CSS pixels of its viewer: the server's renderer looks up the point
// for the same camera at the same size.
async function openModelNote(slot, x, y, e) {
  if (instructing()) return;
  const playing = state.playing;                  // as it was when clicked; the click stops it
  stop();
  const model = slot.model();
  const { scale, camera } = shotOf(slot);
  const pixel = [Math.floor(x * scale), Math.floor(y * scale)];
  const adding = addingTo(e, model);
  if (adding && adding.points.length) {
    if (!samePose(adding.camera, camera)) {
      showWhere(t("points_one_view"), 0);
      return;
    }
    if (adding.camera.width !== camera.width || adding.camera.height !== camera.height) {
      // the same view at another size (the window changed): the earlier points' pixels at this size
      for (const q of adding.points) {
        if (!q.point) continue;
        const [px, py] = Viewer.project(slot.fr, q.point.position);
        q.pixel = [Math.floor(px * scale), Math.floor(py * scale)];
      }
      adding.camera = camera;
    }
    if (adding.points.length >= MAX_PLACES || adding.points.some((q) => q.pixel[0] === pixel[0] && q.pixel[1] === pixel[1])) return;
  } else if (adding) {
    Object.assign(adding, { kind: "model", model, camera, playing });     // its first point on the model
  } else {
    openNoteBox({ kind: "model", model, pixel, camera, playing, points: [], texels: [], refs: [] }, t("looking_up"), e);
    placeMarkerAt(slot.stage, x, y);
  }
  const pending = state.pending;
  const entry = { pixel, point: null };
  pending.points.push(entry);
  $("notetext").focus();
  try {
    const point = await api("GET", "/api/pick?" + query({ ...camera, x: pixel[0], y: pixel[1] }, model));
    if (state.pending !== pending) return;
    entry.point = point;
    if (!point) pending.points.splice(pending.points.indexOf(entry), 1);
    const found = pending.points.filter((q) => q.point);
    pending.pixel = found.length ? found[0].pixel : null;
    pending.point = found.length ? found[0].point : null;
    showPending();
    if (!found.length) hideMarker();
    requestDraw();
  } catch (err) {
    pending.points.splice(pending.points.indexOf(entry), 1);
    showWhere(t("lookup_failed", err.message), 0);
  }
}

// A click with the Note tool on texel (u, v) of the texture sheet: a note on the model at that texel, with the
// faces it lies on.
function openSheetNote(u, v, e) {
  if (instructing()) return;
  const scene = slots[0].scene;
  const camera = shotOf(slots[0]).camera;
  const adding = addingTo(e, scene.model);
  if (adding) {
    if (adding.texels.length >= MAX_PLACES || adding.texels.some(([a, b]) => a === u && b === v)) return;
    if (!adding.model) Object.assign(adding, { kind: "model", model: scene.model, pixel: null, camera });
    adding.texels.push([u, v]);
  } else {
    openNoteBox({ kind: "model", model: scene.model, pixel: null, camera, points: [], texels: [[u, v]], refs: [] }, "", e);
  }
  showPending();
  $("notetext").focus();
}

// The faces whose rectangle on the sheet holds texel (u, v).
function sheetFaces(scene, u, v) {
  const found = [];
  for (const cube of scene.cubes) {
    for (const f of cube.faces) {
      const [u0, v0, u1, v1] = f.rect;
      if (u >= u0 && u < u1 && v >= v0 && v < v1) found.push({ part: cube.part, cube: cube.name, face: f.face });
    }
  }
  return found;
}

// A click on a reference image, beside the model or enlarged.
function openRefNote(ref, img, e) {
  if (instructing()) return;
  const spot = { file: ref.file, pixel: imagePixel(img, e, img.naturalWidth, img.naturalHeight) };
  const adding = addingTo(e);
  if (adding) {
    if (adding.refs.length >= MAX_PLACES || adding.refs.some((r) => r.file === spot.file && r.pixel.join() === spot.pixel.join())) return;
    adding.refs.push(spot);
  } else {
    openNoteBox({ kind: "ref", points: [], texels: [], refs: [spot] }, "", e);
  }
  showPending();
  $("notetext").focus();
}

// The note button of a concept block: the summary is a heading of behaviour.md, the others card tables.
function blockNote(target, e) {
  openNoteBox(target, describe({ target }), e);
}
$("note-summary").addEventListener("click", (e) =>
  blockNote({ kind: "heading", file: "behaviour.md", heading: "Summary" }, e));
for (const table of ["animations", "forms", "coats", "variants"]) {
  $("note-" + table).addEventListener("click", (e) => blockNote({ kind: "card", table }, e));
}

$("general").addEventListener("click", () => {
  const general = state.info && state.info.model && state.tab !== "concept"
    ? { kind: "model", model: state.model, pixel: null, camera: shotOf(slots[0]).camera } : { kind: "general" };
  openNoteBox(general, t("where_general"), null);
});
$("notecancel").addEventListener("click", hideNoteBox);
document.addEventListener("keydown", (e) => {
  if (e.key !== "Escape" || document.querySelector("dialog[open]")) return;
  if (!$("notebox").hidden) hideNoteBox();
  else if (!$("lightbox").hidden) closeLightbox();
});

$("notebox").addEventListener("submit", async (e) => {
  e.preventDefault();
  const text = $("notetext").value.trim();
  const p = state.pending;
  if (!text || !p) return;
  if (p.kind === "instruct") {
    try {
      const attachments = await noteImages.upload();
      await api("POST", `/api/notes/${p.number}`, { status: "open", text, attachments });
      hideNoteBox();
      agentWoken();
      await loadNotes();
      setTimeout(loadAgent, 800);
    } catch (err) {
      setStatus(t("err_save", err.message));
    }
    return;
  }
  // a note on the model belongs to the stage of the tab it was written on; one on the concept to the concept
  const body = { text, stage: p.kind !== "model" ? "concept" : state.tab === "variants" ? LAST_STAGE : state.tab };
  if (p.kind === "model") Object.assign(body, { model: p.model, camera: p.camera, pixel: p.pixel });
  const picked = p.kind === "model" ? (p.points || []).filter((q) => q.point) : [];
  if (picked.length > 1) body.pixels = picked.map((q) => q.pixel);
  if (p.texels && p.texels.length) body.texels = p.texels;
  if (p.kind === "ref") body.target = { kind: "ref", ...p.refs[0] };
  const refs = p.kind === "ref" ? p.refs.slice(1) : p.refs || [];
  if (refs.length) body.refs = refs;
  if (p.kind === "heading") body.target = { kind: "heading", file: p.file, heading: p.heading };
  if (p.kind === "card") body.target = { kind: "card", table: p.table };
  if (p.view) body.view = p.view;
  if (window.Editor) Object.assign(body, Editor.noteFields(p));    // the sketch, if one goes with this note
  try {
    body.attachments = await noteImages.upload();
    await api("POST", "/api/notes", body);
    if (window.Editor) Editor.saved(body);
    hideNoteBox();
    agentWoken();
    await loadNotes();
    setTimeout(loadAgent, 800);                     // the agent stops waiting when it gets the note
  } catch (err) {
    setStatus(t("err_save", err.message));
  }
});

// --- where a note was written ---------------------------------------------------------------------

// Where the reviewer was when the note box opened, kept with the note: the tab, whether the animation played
// and the frame shown, whether its loop section was held, the texture sheet or a model beside, and whether a
// reference image was enlarged. What the animation was played over is in the note's camera (layerShot).
function noteView(pending) {
  const view = { tab: state.tab, playing: Boolean(pending.playing ?? state.playing),
    sheet: Boolean(state.sheet && sheetTab(state.tab)), compare: state.tab !== "concept" && state.compare || null };
  if (pending.kind === "ref") view.ref = $("lightbox").hidden ? "beside" : "enlarged";
  const frames = slots[0] && slots[0].frames;
  if (pending.kind === "model" && state.animation && frames) Object.assign(view, { frame: frameIndex(frames), fps: frames.fps });
  if (pending.kind === "model" && state.hold && currentAnimation() && currentAnimation().section) view.held = true;
  return view;
}

// --- images attached to a note ------------------------------------------------------------------

const ATTACH_TYPES = ["image/png", "image/jpeg", "image/gif", "image/webp"];
const ATTACH_MAX_MB = 10;                // as MAX_ATTACHMENT in review.py
const ATTACH_MAX_COUNT = 8;              // as MAX_ATTACHMENTS in review.py

function hasFiles(e) { return Boolean(e.dataTransfer && [...e.dataTransfer.types].includes("Files")); }

// Gives a text box an "Attach image" button, a drop zone (the box, or `zone` around it) and removable
// thumbnails of the chosen images; an image pasted into the box is attached too. The images reach the server
// only when the form is sent: upload() sends them and returns their names for the request's `attachments`,
// clear() empties the list.
function attachImages(textarea, zone = textarea) {
  const files = [];                      // {file, url}: the chosen images and their preview URLs
  const input = el("input", { type: "file", accept: ATTACH_TYPES.join(","), multiple: true, hidden: true });
  const pick = el("button", { type: "button", class: "attachbtn", textContent: t("attach_image") });
  const hint = el("span", { class: "attachhint", textContent: t("attach_hint") });
  pick.dataset.i18n = "attach_image";
  hint.dataset.i18n = "attach_hint";
  const thumbs = el("div", { class: "attachthumbs" });
  const problem = el("p", { class: "attachproblem", hidden: true });
  textarea.after(el("div", { class: "attachrow" }, pick, hint, input), thumbs, problem);

  function show(problems = []) {
    problem.hidden = problems.length === 0;
    problem.textContent = problems.join(" ");
    thumbs.replaceChildren(...files.map((f, i) => {
      const remove = el("button", { type: "button", class: "attachremove", textContent: "×", title: t("attach_remove") });
      remove.setAttribute("aria-label", t("attach_remove"));
      remove.addEventListener("click", () => { URL.revokeObjectURL(f.url); files.splice(i, 1); show(); });
      return el("figure", { class: "attachthumb" }, el("img", { src: f.url, alt: f.file.name }), remove);
    }));
  }
  function add(list) {
    const problems = [];
    for (const file of list) {
      if (files.length >= ATTACH_MAX_COUNT) { problems.push(t("attach_count", ATTACH_MAX_COUNT)); break; }
      if (!ATTACH_TYPES.includes(file.type)) problems.push(t("attach_type", file.name || file.type));
      else if (file.size > ATTACH_MAX_MB * 1024 * 1024) {
        problems.push(t("attach_size", file.name, (file.size / 1048576).toFixed(1), ATTACH_MAX_MB));
      } else files.push({ file, url: URL.createObjectURL(file) });
    }
    show(problems);
  }

  pick.addEventListener("click", () => input.click());
  input.addEventListener("change", () => { add([...input.files]); input.value = ""; });
  zone.addEventListener("dragover", (e) => {
    if (!hasFiles(e)) return;
    e.preventDefault();
    e.dataTransfer.dropEffect = "copy";
    zone.classList.add("dropping");
  });
  zone.addEventListener("dragleave", (e) => { if (!zone.contains(e.relatedTarget)) zone.classList.remove("dropping"); });
  zone.addEventListener("drop", (e) => {
    zone.classList.remove("dropping");
    if (!hasFiles(e)) return;
    e.preventDefault();
    add([...e.dataTransfer.files]);
  });
  textarea.addEventListener("paste", (e) => {
    const pasted = e.clipboardData ? [...e.clipboardData.files] : [];
    if (!pasted.length) return;
    if (!e.clipboardData.types.includes("text/plain")) e.preventDefault();    // an image alone: no text to paste
    add(pasted);
  });

  return {
    async upload() {
      const names = [];
      for (const { file } of files) {
        busyStart();
        try {
          const r = await fetch("/api/attachments", { method: "POST", headers: { "Content-Type": file.type }, body: file });
          const data = await r.json().catch(() => ({}));
          if (!r.ok) throw new Error(t("attach_failed", file.name, data.error || r.statusText));
          names.push(data.file);
        } finally {
          busyEnd();
        }
      }
      return names;
    },
    clear() {
      for (const f of files) URL.revokeObjectURL(f.url);
      files.length = 0;
      show();
    },
  };
}

// A file dropped beside a drop zone would make the browser leave the page, and the note with it.
document.addEventListener("dragover", (e) => {
  if (!hasFiles(e) || e.defaultPrevented) return;
  e.preventDefault();
  e.dataTransfer.dropEffect = "none";
});
document.addEventListener("drop", (e) => { if (hasFiles(e)) e.preventDefault(); });

// The images attached to a note (or to one of its rounds), as thumbnails; a click shows one large.
function attachedImages(note, names = note.attachments) {
  return el("div", { class: "attachthumbs" }, ...names.map((name, i) => {
    const img = el("img", { src: "/attachments/" + encodeURIComponent(name), alt: t("attached", i + 1), loading: "lazy" });
    const fig = el("figure", { class: "attachthumb" }, img);
    img.addEventListener("error", () => { fig.hidden = true; });      // written on another computer
    img.addEventListener("click", (e) => { e.stopPropagation(); showLightbox(img.src, `#${note.number} ${t("attached", i + 1)}`); });
    return fig;
  }));
}

const noteImages = attachImages($("notetext"), $("notebox"));

// Shift+Enter sends the note; Enter alone starts a new line.
$("notetext").addEventListener("keydown", (e) => {
  if (e.key !== "Enter" || !e.shiftKey || e.isComposing) return;
  e.preventDefault();
  $("notebox").requestSubmit();
});

// --- the notes list ----------------------------------------------------------------------------

$("showaccepted").addEventListener("click", () => { renderAccepted(); $("accepted").showModal(); });
$("acceptedclose").addEventListener("click", () => $("accepted").close());

async function loadNotes() {
  try {
    const notes = await api("GET", "/api/notes");
    const changed = JSON.stringify(notes) !== JSON.stringify(state.notes);
    state.notes = notes;
    if (changed) { renderNotes(); renderSign(); renderTabs(); renderStatus(); requestDraw(); }
    setStatus("");
  } catch (err) {
    setStatus(t("err_notes", err.message));
  }
}

// Notes in work: new or with further instructions (open), or with a revert requested (revert).
function openNotes() { return state.notes ? state.notes.notes.filter((n) => n.status === "open" || n.status === "revert") : []; }
function answeredNotes() { return state.notes ? state.notes.notes.filter((n) => n.status === "resolved") : []; }
const CLOSED = ["accepted", "reverted"];

function evidenceText(ev) {
  const pct = (a, b) => (100 * a / b).toFixed(1) + "%";
  return t("evidence", ev.region_changed, ev.region_pixels, pct(ev.region_changed, ev.region_pixels),
    pct(ev.view_changed, ev.view_pixels));
}

// A note as a thread, as review.py keeps it: the note itself (round 1), then each further instruction or revert
// request with the agent's answer to it.
function noteRounds(note) {
  const first = { kind: "note", text: note.text, original: note.original, attachments: note.attachments, reply: note.reply };
  return [first, ...(note.rounds || [])];
}

// A round's before or after view; round 1's are the note's own.
function shotUrl(note, round, which) {
  return `/shots/note_${note.number}${round === 1 ? "" : "_r" + round}_${which}.png`;
}

// The rounds that have before and after views: the answered rounds of a note on a point of the model.
function pictureRounds(note) {
  return note.point ? noteRounds(note).flatMap((r, i) => (r.reply ? [i + 1] : [])) : [];
}

// Before and after of a round, small, in the note's card; a click opens them side by side.
function beforeAfter(note, round) {
  const reply = noteRounds(note)[round - 1].reply;
  const pair = el("div", { class: "pair" });
  for (const which of ["before", "after"]) {
    const img = el("img", { src: `${shotUrl(note, round, which)}?v=${encodeURIComponent(reply.at)}`, alt: t(which), loading: "lazy" });
    const fig = el("figure", {}, img, el("figcaption", { textContent: t(which) }));
    img.addEventListener("error", () => { fig.replaceChildren(el("figcaption", { textContent: t("no_image", t(which)) })); });
    img.addEventListener("click", (e) => { e.stopPropagation(); openCompare(note, round); });
    pair.append(fig);
  }
  return pair;
}

// One round of a note: what the reviewer asked (the note, further instructions or a revert), then the answer.
function roundBlock(note, round, n, count) {
  const box = el("div", { class: "round" + (n === count && n > 1 && !round.reply ? " current" : "") });
  if (round.kind !== "note") {
    const head = round.kind === "instruction" ? "round_instruction" : round.text ? "round_revert" : "round_revert_plain";
    box.append(el("div", { class: "roundhead", textContent: t(head) }));
  }
  if (round.original || round.text) {
    box.append(el("div", { class: "text", textContent: round.original || round.text }));   // the reviewer's own words
  }
  if (round.attachments && round.attachments.length) box.append(attachedImages(note, round.attachments));
  for (const earlier of n === 1 ? note.earlier || [] : []) {         // answers of a note reopened without words (old)
    box.append(el("div", { class: "earlier", textContent: `${t("earlier")} ${tr(earlier.text)}` }));
  }
  if (round.reply) {
    box.append(el("div", { class: "reply" }, el("b", { textContent: t("agent") }), " " + tr(round.reply.text)));
    if (round.reply.evidence) box.append(el("div", { class: "evidence", textContent: evidenceText(round.reply.evidence) }));
    if (round.reply.unverified) box.append(el("div", { class: "unverified", textContent: `${t("not_verified")} ${round.reply.unverified}` }));
  }
  return box;
}

// One note as a card: what it is on, its stage, its rounds, before and after of the latest answer, and its
// buttons. An answered note is accepted, takes further instructions or is reverted; a closed one (in the
// dialog) takes further instructions, and an accepted one can still be reverted.
function noteCard(note, inDialog) {
  const li = el("li", { class: note.status });
  li.dataset.number = note.number;
  li.append(el("div", { class: "nhead" },
    el("span", { class: "pill " + note.status, textContent: t("pill_" + note.status) }),
    el("b", { textContent: "#" + note.number }), el("span", { textContent: describe(note) }),
    el("span", { class: "stagetag", textContent: t("stage_tag", stageName(note.stage)) }),
    ...(state.info && note.model && note.model !== mainFile()
      ? [el("span", { class: "stagetag", textContent: t("variant_tag", variantLabel(note.model)) })] : [])));
  if (note.choice) li.append(choiceSummary(note.choice));
  if (note.questions) li.append(questionsSummary(note.questions));
  const rounds = noteRounds(note);
  rounds.forEach((round, i) => li.append(roundBlock(note, round, i + 1, rounds.length)));
  const pictured = pictureRounds(note);
  if (pictured.length) li.append(beforeAfter(note, pictured[pictured.length - 1]));
  const row = el("div", { class: "row" });
  const change = (body) => async () => {
    await api("POST", `/api/notes/${note.number}`, body);
    agentWoken();                                   // an accepted answer or a note back in work ends the agent's wait
    await loadNotes();
    if (inDialog) renderAccepted();
  };
  if (note.status === "resolved") row.append(button(t("accept"), change({ status: "accepted" })));
  if (["resolved", ...CLOSED].includes(note.status)) {
    row.append(button(t("add_instructions"), async () => {
      if (inDialog) $("accepted").close();
      openNoteBox({ kind: "instruct", number: note.number }, t("instruct_where", note.number), null);
    }));
  }
  if (["resolved", "accepted"].includes(note.status)) {
    row.append(button(t("revert"), async () => {
      const reason = await askRevert(note);
      if (reason !== null) await change({ status: "revert", text: reason })();
    }));
  }
  if (!inDialog) {
    row.append(button(t("delete"), async () => {
      if (!await ask(t("ask_delete", note.number))) return;
      await api("DELETE", `/api/notes/${note.number}`);
      await loadNotes();
    }));
  }
  li.append(row);
  li.addEventListener("click", (e) => {
    if (e.target.closest("button, img")) return;
    if (pictured.length) { openCompare(note); return; }
    if (inDialog) $("accepted").close();
    restore(note);
  });
  return li;
}

// The reason for a revert, or null when cancelled; an empty reason is fine.
function askRevert(note) {
  return new Promise((resolve) => {
    const d = $("revertdialog");
    $("reverttext").textContent = t("revert_ask", note.number);
    $("revertreason").value = "";
    d.returnValue = "";
    d.addEventListener("close", () => resolve(d.returnValue === "yes" ? $("revertreason").value.trim() : null), { once: true });
    d.showModal();
  });
}

// The sidebar lists the notes in work and the answered ones; closed ones (accepted or reverted) are in their own
// dialog. Accept all accepts the answered ones, after asking.
function renderNotes() {
  const shown = state.notes.notes.filter((n) => !CLOSED.includes(n.status));
  $("notes").replaceChildren(...shown.map((n) => noteCard(n, false)));
  $("nonotes").hidden = shown.length > 0;
  const open = openNotes().length;
  $("notecount").textContent = open ? t("open_short", open) : "";
  const closed = state.notes.notes.length - shown.length;
  $("showaccepted").textContent = t("show_accepted", closed);
  $("showaccepted").disabled = closed === 0;
  const answered = answeredNotes().length;
  $("acceptall").hidden = answered === 0;
  $("acceptall").textContent = t("accept_all", answered);
  if ($("accepted").open) renderAccepted();
  if ($("compareview").open && comparing.note) {
    comparing.note = state.notes.notes.find((n) => n.number === comparing.note.number) || null;
    if (comparing.note) renderCompare(); else $("compareview").close();
  }
}

function renderAccepted() {
  const closed = state.notes.notes.filter((n) => CLOSED.includes(n.status));
  $("acceptedlist").replaceChildren(...closed.map((n) => noteCard(n, true)));
  if (!closed.length) $("accepted").close();
}

// Accept all answered notes in one request, all or none: the ones answered when the reviewer asked to; if one
// of them changed meanwhile (the agent, another window), the server accepts none and the list is read again.
$("acceptall").addEventListener("click", async () => {
  const numbers = answeredNotes().map((n) => n.number);
  if (!numbers.length || !await ask(t("accept_all_ask", numbers.length), t("accept_all_yes"))) return;
  try {
    await api("POST", "/api/notes/accept", { numbers });
    agentWoken();
  } catch (err) {
    setStatus(err.message);
  }
  await loadNotes();
});

// --- before and after ----------------------------------------------------------------------------

// One view with a round's before and after, the latest answered round first; a thread's earlier rounds are a
// step back. Three ways to look at them: side by side (stacked on a narrow window), swipe (the after picture
// over the before, cut at a line that is dragged) and flip (one picture at a time, in the same place). Both
// pictures zoom and pan together, and the view starts on the pixels that differ, found here from the two
// pictures (the note's points count too); Mark changes colours them over the faded picture.
const MIN_FRAME = 160;          // picture pixels the view on the change shows at least, across and down
const comparing = {
  note: null, round: 0,
  mode: "pair",                 // pair, swipe or flip; kept from note to note
  marks: false,                 // the pixels that differ are coloured
  flipped: false,               // flip shows the after picture
  split: 0.5,                   // where the swipe line is, of the view's width
  src: "",                      // the after picture's URL: the round whose pictures are loaded
  load: 0,                      // counts loads, so that a late one for another round is dropped
  missing: { before: false, after: false },
  found: null,                  // what comparePictures found, once both pictures are loaded
  view: null,                   // {cx, cy, s}: the picture pixel at the centre of each view, screen pixels per pixel
};

// The two views; the second shows the after picture beside the first's before, and is hidden otherwise. Each
// zooms and pans with panZoom, and the other follows.
const cmpPanes = [1, 2].map((n) => {
  const area = $("cmparea" + n), content = area.querySelector(".cmpcontent");
  const pane = { area, content, before: content.querySelector(".before"), after: content.querySelector(".after"),
    marks: content.querySelector(".marks"), left: area.querySelector(".left"), right: area.querySelector(".right"),
    missing: area.querySelector(".missing") };
  pane.zoom = panZoom(area, content, (v) => {
    comparing.view = { cx: (area.clientWidth / 2 - v.x) / v.s, cy: (area.clientHeight / 2 - v.y) / v.s, s: v.s };
    placeViews();
  });
  return pane;
});

function openCompare(note, round) {
  const rounds = pictureRounds(note);
  comparing.note = note;
  comparing.round = round || rounds[rounds.length - 1];
  comparing.flipped = false;
  if (!$("compareview").open) $("compareview").showModal();      // open first: the views are framed by their size
  renderCompare();
}

function renderCompare() {
  const { note } = comparing;
  if (!note) return;
  const rounds = pictureRounds(note), all = noteRounds(note);
  if (!rounds.length) { $("compareview").close(); return; }
  if (!rounds.includes(comparing.round)) comparing.round = rounds[rounds.length - 1];
  const round = all[comparing.round - 1], at = rounds.indexOf(comparing.round);
  $("comparetitle").textContent = t("compare_title", note.number);
  $("compareround").textContent = t("compare_round", comparing.round, all.length);
  $("compareprev").hidden = $("comparenext").hidden = $("compareround").hidden = rounds.length < 2;
  $("compareprev").disabled = at <= 0;
  $("comparenext").disabled = at >= rounds.length - 1;
  const url = (which) => `${shotUrl(note, comparing.round, which)}?v=${encodeURIComponent(round.reply.at)}`;
  if (comparing.src !== url("after")) loadPictures(url("before"), url("after"));
  for (const pane of cmpPanes) for (const which of ["before", "after"]) pane[which].alt = `#${note.number} ${t(which)}`;
  showComparison();
  const head = round.kind === "note" ? [] : [el("b", { textContent: t(round.kind === "instruction" ? "round_instruction"
    : round.text ? "round_revert" : "round_revert_plain") }), " "];
  const words = round.original || round.text;
  $("comparetext").replaceChildren(...head, words || "", ...(words || head.length ? [el("br")] : []),
    el("b", { textContent: t("agent") }), " " + tr(round.reply.text));
}

// The round's two pictures into both views; then what differs, and the view on it.
async function loadPictures(before, after) {
  const load = ++comparing.load;
  Object.assign(comparing, { src: after, found: null, missing: { before: false, after: false } });
  for (const pane of cmpPanes) { pane.before.src = before; pane.after.src = after; }
  const { before: a, after: b } = cmpPanes[0];
  const shown = await Promise.all([a, b].map((img) => img.decode().then(() => true, () => false)));
  if (load !== comparing.load) return;
  comparing.missing = { before: !shown[0], after: !shown[1] };       // written on another computer
  if (shown[0] || shown[1]) {
    const found = comparing.found = comparePictures(shown[0] && a, shown[1] && b);
    const [w, h] = found.size;
    for (const pane of cmpPanes) {
      Object.assign(pane.content.style, { width: w + "px", height: h + "px" });
      Object.assign(pane.marks, { width: w, height: h });
      if (found.marks) pane.marks.getContext("2d").putImageData(found.marks, 0, 0);
    }
    if (found.change) frame(found.change); else frameWhole();
  }
  showComparison();
}

// What differs between the pictures (either may be missing): how many pixels and their box ([x0, y0, x1, y1]
// in picture pixels, with the note's points), and the marks layer: the pixels that differ in the mark colour
// over the rest faded.
function comparePictures(before, after) {
  const w = (after || before).naturalWidth, h = (after || before).naturalHeight;
  const pixels = (img) => {
    const g = el("canvas", { width: w, height: h }).getContext("2d", { willReadFrequently: true });
    g.drawImage(img, 0, 0);
    return g.getImageData(0, 0, w, h).data;
  };
  const both = Boolean(before && after) && before.naturalWidth === w && before.naturalHeight === h;
  if (!both) return { size: [w, h], changed: 0, marks: null, change: null };
  const a = pixels(before), b = pixels(after);
  const style = getComputedStyle(document.documentElement);
  const rgb = (name) => [1, 3, 5].map((i) => parseInt(style.getPropertyValue(name).trim().slice(i, i + 2), 16));
  const mark = [...rgb("--mark"), 235], veil = [...rgb("--surface"), 170];
  const marks = new ImageData(w, h), change = [w, h, 0, 0];
  const grow = (x, y) => {
    change[0] = Math.min(change[0], x); change[1] = Math.min(change[1], y);
    change[2] = Math.max(change[2], x + 1); change[3] = Math.max(change[3], y + 1);
  };
  let changed = 0;
  for (let y = 0, i = 0; y < h; y++) {
    for (let x = 0; x < w; x++, i += 4) {
      const differs = a[i] !== b[i] || a[i + 1] !== b[i + 1] || a[i + 2] !== b[i + 2];
      if (differs) { changed++; grow(x, y); }
      marks.data.set(differs ? mark : veil, i);
    }
  }
  if (changed) for (const point of notePoints(comparing.note)) if (point.pixel) grow(...point.pixel);
  return { size: [w, h], changed, marks, change: changed ? change : null };
}

// The view on a box of the pictures, with a margin, at least MIN_FRAME across and down.
function frame(box, margin = 1.25) {
  const [x0, y0, x1, y1] = box, area = cmpPanes[0].area;
  const s = Math.min(area.clientWidth / (Math.max(MIN_FRAME, x1 - x0) * margin),
    area.clientHeight / (Math.max(MIN_FRAME, y1 - y0) * margin));
  comparing.view = { cx: (x0 + x1) / 2, cy: (y0 + y1) / 2, s };
  placeViews();
}

function frameWhole() { frame([0, 0, ...comparing.found.size], 1); }

// Both views on the same pixel at the same zoom, whatever their size.
function placeViews() {
  const v = comparing.view;
  if (!v) return;
  for (const pane of cmpPanes) {
    pane.zoom.set({ x: pane.area.clientWidth / 2 - v.cx * v.s, y: pane.area.clientHeight / 2 - v.cy * v.s, s: v.s });
  }
  placeSplit();
}

// The swipe line, and the after picture cut at it.
function placeSplit() {
  const pane = cmpPanes[0], v = comparing.view, swipe = shownMode() === "swipe";
  $("comparesplit").hidden = !swipe;
  pane.after.style.clipPath = "";
  if (!swipe || !v) return;
  const x = comparing.split * pane.area.clientWidth;
  $("comparesplit").style.left = x + "px";
  const cut = (x - (pane.area.clientWidth / 2 - v.cx * v.s)) / v.s;      // in picture pixels
  pane.after.style.clipPath = `inset(0 0 0 ${Math.max(0, cut)}px)`;
}

// Swipe and flip need both pictures; without one, they are side by side.
function shownMode() {
  return comparing.missing.before || comparing.missing.after ? "pair" : comparing.mode;
}

// What the views show in the chosen way of looking, their labels and the controls.
function showComparison() {
  const mode = shownMode(), { found, missing } = comparing;
  for (const b of $("comparemode").querySelectorAll("button")) {
    b.setAttribute("aria-pressed", String(b.dataset.mode === mode));
    b.disabled = b.dataset.mode !== "pair" && (missing.before || missing.after);
  }
  const shows = [mode === "pair" ? ["before"] : mode === "swipe" ? ["before", "after"]
    : [comparing.flipped ? "after" : "before"], ["after"]];
  cmpPanes.forEach((pane, n) => {
    const which = shows[n], gone = which.find((w) => missing[w]);
    pane.before.hidden = !which.includes("before");
    pane.after.hidden = !which.includes("after");
    pane.marks.hidden = !comparing.marks || !found || !found.marks;
    pane.content.hidden = Boolean(gone);
    pane.missing.hidden = !gone;
    pane.missing.textContent = gone ? t("no_image", t(gone)) : "";
    pane.left.className = `cmplabel left ${which[0]}`;
    pane.left.textContent = t(which[0]);
    pane.right.hidden = which.length < 2;
    pane.right.className = "cmplabel right after";
    pane.right.textContent = t("after");
  });
  cmpPanes[1].area.hidden = mode !== "pair";
  $("comparestage").classList.toggle("single", mode !== "pair");
  const diff = Boolean(found && found.marks);
  $("comparemarks").setAttribute("aria-pressed", String(comparing.marks));
  $("comparemarks").disabled = !diff;
  $("comparechange").disabled = !found || !found.change;
  $("comparewhole").disabled = !found;
  $("comparediff").textContent = !diff ? "" : found.changed ? t("cmp_changed", found.changed.toLocaleString(state.lang)) : t("cmp_same");
  $("comparehint").textContent = t("cmp_hint_" + mode);
  placeViews();
}

function flipCompare() {
  comparing.flipped = !comparing.flipped;
  showComparison();
}

function stepCompare(by) {
  const rounds = pictureRounds(comparing.note);
  const at = rounds.indexOf(comparing.round) + by;
  if (at < 0 || at >= rounds.length) return;
  comparing.round = rounds[at];
  renderCompare();
}

for (const b of $("comparemode").querySelectorAll("button")) {
  b.addEventListener("click", () => { comparing.mode = b.dataset.mode; showComparison(); });
}
$("comparemarks").addEventListener("click", () => { comparing.marks = !comparing.marks; showComparison(); });
$("comparechange").addEventListener("click", () => frame(comparing.found.change));
$("comparewhole").addEventListener("click", frameWhole);
$("cmparea1").addEventListener("click", () => { if (shownMode() === "flip") flipCompare(); });    // not after a pan
new ResizeObserver(placeViews).observe($("comparestage"));
// the swipe line follows the pointer while it is held, and the arrow keys while it has the focus
$("comparesplit").addEventListener("pointerdown", (e) => $("comparesplit").setPointerCapture(e.pointerId));
$("comparesplit").addEventListener("pointermove", (e) => {
  if (!$("comparesplit").hasPointerCapture(e.pointerId)) return;
  const r = $("cmparea1").getBoundingClientRect();
  comparing.split = Math.min(1, Math.max(0, (e.clientX - r.left) / r.width));
  placeSplit();
});
$("comparesplit").addEventListener("keydown", (e) => {
  if (e.key !== "ArrowLeft" && e.key !== "ArrowRight") return;
  e.preventDefault();
  e.stopPropagation();                                             // the arrows step the rounds elsewhere
  comparing.split = Math.min(1, Math.max(0, comparing.split + (e.key === "ArrowLeft" ? -0.05 : 0.05)));
  placeSplit();
});
$("compareprev").addEventListener("click", () => stepCompare(-1));
$("comparenext").addEventListener("click", () => stepCompare(1));
// on the document: a button that had the focus may have been disabled (another round), which leaves it to the body
document.addEventListener("keydown", (e) => {
  if (!$("compareview").open) return;
  if (e.key === "ArrowLeft") stepCompare(-1);
  if (e.key === "ArrowRight") stepCompare(1);
  if (e.key === " " && shownMode() === "flip") { e.preventDefault(); flipCompare(); }
});
$("compareclose").addEventListener("click", () => $("compareview").close());
$("compareview").addEventListener("close", () => {
  Object.assign(comparing, { note: null, src: "", found: null, view: null });
  comparing.load++;                                                // a load still under way is dropped
});
$("compareshow").addEventListener("click", () => {
  const note = comparing.note;
  $("compareview").close();
  if ($("accepted").open) $("accepted").close();
  restore(note);
});

function flashNote(number) {
  const li = $("notes").querySelector(`[data-number="${number}"]`);
  if (li) flash(li);
}

// Show what a note was written on: the model view, the reference image, the heading or the card block.
function restore(note) {
  stop();
  state.shownNote = note;
  if (window.Editor) Editor.showNote(note);         // the note's sketch on the model, if it has one
  const target = note.target;
  if (target && target.kind === "card") {
    showTab("concept");
    flash($("block-" + target.table));
    return;
  }
  if (target && target.kind === "heading") {
    showTab("concept");
    if (target.file === "behaviour.md" && target.heading === "Summary") { flash($("block-summary")); return; }
    $("details").open = true;
    const h = [...document.querySelectorAll("#docs [data-heading]")]
      .find((e) => e.dataset.file === target.file && e.dataset.heading === target.heading);
    if (h) flash(h);
    return;
  }
  if (target && target.kind === "ref") {
    if (state.tab !== "concept") showRefsBeside(note);
    else showLightbox(refUrl(target.file), caption(refOf(target.file)), refOf(target.file));
    drawMarks();
    return;
  }
  const c = note.camera;
  if (!c || !state.info.model || choiceShown()) return;
  // a note on a variant is seen on the variants tab, or beside the main model before that tab is reached
  const onVariant = note.model && note.model !== mainFile() && state.info.models.includes(note.model);
  const want = onVariant && reached("variants") ? note.model : mainFile();
  if (onVariant && want === mainFile() && state.compare !== note.model) {
    state.compare = note.model;
    fillModels();
    loadScenes().then(() => { if (state.compare === note.model) restore(note); }).catch((err) => setStatus(err.message));
    return;
  }
  const tab = want !== mainFile() ? "variants" : note.stage === "concept" || !reached(note.stage) ? "model" : note.stage;
  if (tab === "variants") { state.variant = want; state.swapped = false; }
  if (state.tab !== tab || state.model !== want) {
    showTab(tab).then(() => { if (state.tab === tab && state.model === want) restore(note); });
    return;
  }
  Object.assign(state, { grid: c.grid, flat: c.flat });
  const beside = note.model === state.compare && note.model !== state.model;     // its zoom is the one beside's
  setCamera(c.yaw, c.pitch, beside ? Math.round(c.zoom / besideScale() * 10000) / 10000 : c.zoom);
  const marked = note.point ? note : null;
  if (note.sheet && sheetTab(state.tab)) {
    state.sheet = true;
    showSheet();
  }
  showRefsBeside(note);
  const show = () => { if (!state.pending) state.markNote = marked; requestDraw(); drawSheet(); drawMarks(); };
  const shown = layerShot();
  const layered = (c.over || "") === (shown.over || "") && Boolean(c.standing) === Boolean(shown.standing)
    && (c.clock || 0) === (shown.clock || 0);
  if ((c.animation || "") !== state.animation || (c.animation && (Math.abs((c.time || 0) - state.time) > 1e-6 || !layered))) {
    if (c.animation) Object.assign(state, { over: c.over || "", standing: Boolean(c.standing) });
    setAnimation(c.animation || "", c.time || 0, c.clock || 0).then(show).catch((err) => setStatus(err.message));
  } else {
    show();
  }
}

// The references a note has points on, each beside the model; the first one's tab in front.
function showRefsBeside(note) {
  const files = [...new Set(refPoints(note).map((r) => r.file))];
  for (const file of files.reverse()) showRefBeside(refOf(file));
}

function refOf(file) { return state.refs.find((r) => r.file === file) || { file }; }

// --- the sign-off bar --------------------------------------------------------------------------

// What the bar shows, from the card's stage, the model and what the events say (progress on the server).
function signState() {
  if (!state.info || !state.notes) return null;
  if (state.saving) return "saving";
  const done = progress();
  if (done.detour) return "detour";
  if (done.shipped) return "shipped";
  if (state.info.stage !== "concept" && !state.info.model) return "building";
  if (hasVariants() && state.info.stage === LAST_STAGE && done.approved.includes(LAST_STAGE)) {
    return state.info.variants.every((v) => v.built) ? "ship" : "variants_building";
  }
  if (done.approved.includes(state.info.stage)) return "waiting";
  return shipNext() ? "ship" : "approve";
}

// Whether the primary button is Ship: in the last stage, and with variants after its approval (variants step).
function shipNext() {
  return state.info.stage === LAST_STAGE && (!hasVariants() || progress().approved.includes(LAST_STAGE));
}

// Where a detour returns to: the card's stage, or shipped.
function whereBack(back) {
  return back && back.shipped ? t("where_shipped") : stageName((back && back.stage) || state.info.stage);
}

// The stage the bar offers to reopen: the shown tab's, once that stage is finished; after Ship the animation.
function reopenable() {
  const done = progress();
  if (!state.info || done.detour || state.saving || !listening()) return null;
  const tab = state.tab;
  if (tab === "variants") return done.shipped ? LAST_STAGE : null;
  const finished = (stage) => done.shipped || done.approved.includes(stage)
    || STAGES.indexOf(stage) < STAGES.indexOf(state.info.stage);
  if (finished(tab)) return tab;
  return done.shipped ? LAST_STAGE : null;
}

function renderSign() {
  const s = gated(signState());
  $("signbar").hidden = s === null;
  if (s === null) return;
  const waiting = ["waiting", "building", "shipped", "variants_building", "busy"].includes(s);
  $("signbar").classList.toggle("waiting", waiting);
  $("signbar").classList.toggle("detour", s === "detour");
  $("signspin").hidden = !["waiting", "building", "variants_building"].includes(s);
  $("approve").hidden = waiting;
  $("approve").disabled = s === "saving";
  $("approvespin").hidden = s !== "saving";
  const shipping = shipNext();
  const detour = progress().detour;
  $("approvelabel").textContent = detour ? t("confirm_back", whereBack(detour.back))
    : shipping ? t("ship") : t("approve", stageName(state.info.stage));
  const again = reopenable();
  $("reopen").hidden = !again;
  if (again) {
    $("reopen").textContent = progress().shipped && again === LAST_STAGE
      ? t("back_to_animation") : t("reopen_stage", stageName(again));
    $("reopen").dataset.stage = again;
  }
  const text = $("signtext");
  if (s === "detour") {
    text.replaceChildren(el("b", { textContent: t("detour", stageName(detour.stage)) }));
  } else if (waiting) {
    text.textContent = t(s);
  } else {
    const open = openNotes().length;
    text.replaceChildren(t("sign_hint") + " ", open ? el("b", { textContent: t("open_count", open) }) : t("open_count", 0));
  }
}

async function sendEvent(body) {
  state.saving = true;
  renderSign();
  try {
    await api("POST", "/api/events", body);
    agentWoken();
    await loadNotes();
    setTimeout(loadAgent, 800);
  } catch (err) {
    setStatus(err.message);
    loadAgent();                                    // refused (409): the agent works; the bar follows
  } finally {
    state.saving = false;
    renderSign();
    renderTabs();
    renderStatus();
  }
}

$("approve").addEventListener("click", async () => {
  const open = openNotes();
  if (progress().detour) {
    if (open.length && !await ask(t("ask_confirm_open", open.length))) return;
    await sendEvent({ kind: "confirm" });
    return;
  }
  const kind = shipNext() ? "ship" : "stage_ok";
  if (open.length && !await ask(t("ask_open", open.length))) return;
  await sendEvent({ kind });
  if (kind === "stage_ok" && reached("variants")) showTab("variants");     // the variants step comes next
});

// Reopen a finished stage: a detour. The approvals stay; one confirm later returns to where the mob is now.
$("reopen").addEventListener("click", () => {
  const stage = $("reopen").dataset.stage;
  const d = $("reopendialog");
  $("reopentext").textContent = t("reopen_ask", stageName(stage), whereBack({ stage: state.info.stage, shipped: progress().shipped }));
  $("reopenyes").textContent = t("reopen_yes");
  $("reopennote").value = "";
  d.returnValue = "";
  d.addEventListener("close", async () => {
    if (d.returnValue !== "yes") return;
    await sendEvent({ kind: "reopen", stage, text: $("reopennote").value.trim() });
    if (reached(state.info.stage)) showTab(state.info.stage);     // the result with every later stage applied
  }, { once: true });
  d.showModal();
});

// --- sign-off only while the agent listens ------------------------------------------------------

// Approve, Ship, the confirm that ends a reopened stage and Reopen are offered only while the agent listens:
// `notes --wait` blocks with nothing to hand over. While it works, what it shows may still change, so the
// bar says so instead, and the server refuses them (409). Notes can be written any time; they wait for it.
function listening() { return Boolean(state.agent.waiting); }

// The bar's state with the agent's: a sign-off the bar would offer waits while the agent works.
function gated(s) {
  return ["approve", "ship", "detour"].includes(s) && !listening() ? "busy" : s;
}

// Something the reviewer sent (a note, an answer, an approval) ends the agent's wait at once: from now on it
// works, until the server says it listens again.
function agentWoken() {
  state.agent = { ...state.agent, waiting: false };
  agentSeen = null;
  renderAgent();
  renderSign();
}

// --- the agent: its messages, whether it waits for the reviewer and on what it works --------------

let agentSeen = null;
async function loadAgent() {
  try {
    const agent = await api("GET", "/api/agent");
    const seen = JSON.stringify(agent);
    if (seen === agentSeen) return;
    const newer = agentSeen !== null && agent.messages.length > state.agent.messages.length;
    agentSeen = seen;
    state.agent = agent;
    renderAgent();
    renderSign();
    if (newer) {
      const box = $("agentbox");
      box.classList.remove("fresh");
      void box.offsetWidth;                        // restart the highlight
      box.classList.add("fresh");
      box.scrollIntoView({ block: "nearest" });
    }
  } catch (err) {
    setStatus(t("err_server", err.message));
  }
}

// The messages of the current stage, newest first, the status card above them and the state in the bar.
function renderAgent() {
  const chip = $("agentstate");
  const waiting = state.agent.waiting;
  chip.classList.toggle("waiting", waiting);
  chip.classList.toggle("working", !waiting);
  $("agentstatetext").textContent = t(waiting ? "agent_waiting" : "agent_working");
  const stage = state.info ? state.info.stage : null;
  const messages = state.agent.messages.filter((m) => m.stage === stage);
  $("agentbox").hidden = messages.length === 0;
  $("messages").replaceChildren(...messages.map((m) => {
    return el("li", {}, el("time", { dateTime: m.at, textContent: clock(m.at, true) }), m.text);
  }));
  renderStatus();
}

function clock(at, withDay) {
  const when = new Date(at);
  if (isNaN(when)) return at;
  return when.toLocaleString(state.lang, withDay ? { hour: "2-digit", minute: "2-digit", day: "numeric", month: "short" }
    : { hour: "2-digit", minute: "2-digit" });
}

// What the agent is doing, as far as the page knows: what the last `notes --wait` handed it.
function doing() {
  const h = state.agent.handling;
  const stage = state.info ? stageName(state.info.stage) : "";
  if (!h) return t("doing_none", stage);
  const parts = [];
  const notes = (h.notes || []).filter((n) => openNotes().some((o) => o.number === n));
  if (notes.length) parts.push(t("doing_notes", notes.map((n) => "#" + n).join(", ")));
  const events = state.notes ? state.notes.events : [];
  const withdrawn = events.length && events[events.length - 1].kind === "withdraw";   // the status card says why
  for (const e of withdrawn ? [] : (h.events || []).slice(-1)) {        // the latest decides what comes next
    if (e.kind === "stage_ok") parts.push(t("doing_stage_ok", stageName(e.stage)));
    if (e.kind === "ship") parts.push(t("doing_ship"));
    if (e.kind === "reopen") parts.push(t("doing_reopen", stageName(e.stage)));
    if (e.kind === "confirm") parts.push(t("doing_confirm", whereBack(e.back)));
  }
  if (!parts.length) parts.push(t("doing_none", stage));
  return `${parts.join(" ")} (${t("doing_since", clock(h.at, false))})`;
}

// The live status card at the top of the sidebar: a choice to make, the agent waiting, or working on what.
function renderStatus() {
  if (!state.info) return;
  const card = $("statuscard");
  const choice = state.info.choice;
  const waiting = state.agent.waiting;
  const kind = choice ? "choice" : waiting ? "waiting" : "working";
  card.className = "statuscard " + kind;
  $("statustitle").textContent = t("status_" + kind);
  const detour = progress().detour;
  const lines = [];
  if (choice) lines.push(tr(choice.question));
  else if (waiting) lines.push(t("your_turn"));
  else lines.push(doing());
  if (detour) lines.push(t("detour_now", stageName(detour.stage), whereBack(detour.back)));
  const last = state.notes && state.notes.events.length ? state.notes.events[state.notes.events.length - 1] : null;
  if (last && last.kind === "withdraw") {
    lines.push(last.of === "ship" ? t("withdrawn_ship", tr(last.text)) : t("withdrawn", stageName(last.stage), tr(last.text)));
  }
  $("statusdetail").replaceChildren(...lines.map((line) => el("span", { textContent: line })));
  $("showchoice").hidden = !choice || choiceShown();
}

$("showchoice").addEventListener("click", () => {
  const tab = reached(state.info.choice.stage) && state.info.choice.stage !== "concept" ? state.info.choice.stage : "model";
  showTab(tab);
});

// --- two options side by side --------------------------------------------------------------------

// The open choice shows on the stage tabs of the model, instead of the model and anything beside it.
function choiceShown() {
  return Boolean(state.info && state.info.choice && state.tab !== "concept");
}

function optionCaption(i) {
  const option = state.info.choice.options[i];
  return "AB"[i] + (option.label ? " · " + tr(option.label) : "");
}

function renderChoice() {
  const shown = choiceShown();
  $("choicebar").hidden = !shown;
  document.querySelector(".hint").hidden = shown;                // a click on an option writes no note
  if (shown) {
    $("choicequestion").textContent = tr(state.info.choice.question);
    $("takea").textContent = t("take_a") + (state.info.choice.options[0].label ? ` · ${tr(state.info.choice.options[0].label)}` : "");
    $("takeb").textContent = t("take_b") + (state.info.choice.options[1].label ? ` · ${tr(state.info.choice.options[1].label)}` : "");
  }
  renderStatus();
}

function choiceSummary(choice) {
  const i = { A: 0, B: 1 }[choice.answer];
  const taken = i === undefined ? t("take_none") : `${"AB"[i]}${choice.options[i].label ? " · " + tr(choice.options[i].label) : ""}`;
  return el("div", { class: "choicesum" }, el("span", { textContent: tr(choice.question) }), el("b", { textContent: " → " + taken }));
}

async function answerChoice(answer) {
  for (const b of ["takea", "takeb", "takenone"]) $(b).disabled = true;
  try {
    await api("POST", "/api/choice", { answer, text: $("choicetext").value.trim() });
    agentWoken();
    $("choicetext").value = "";
    setStatus(t("choice_sent"));
    await loadInfo();
    await Promise.all([loadNotes(), loadScenes()]);
    setTimeout(loadAgent, 800);
  } catch (err) {
    setStatus(err.message);
  } finally {
    for (const b of ["takea", "takeb", "takenone"]) $(b).disabled = false;
  }
}
$("takea").addEventListener("click", () => answerChoice("A"));
$("takeb").addEventListener("click", () => answerChoice("B"));
$("takenone").addEventListener("click", () => answerChoice("none"));

// --- the agent's questions -----------------------------------------------------------------------

// The agent asks 1 to 4 questions at once (`notes --question` or `--questions-file`): single choice (radio
// buttons), multiple choice (checkboxes), each with an "Other" text, or free text. They pop up as a modal card
// over the page. The reviewer can minimise it to a floating pill to look at the model; it never goes away
// unanswered. Send posts all answers together; they reach the agent as a note. The page asks the server for
// them every two seconds, as it watches the model and the agent.
const questions = {
  open: null,                   // the open set from review/questions.json, or null
  seen: "",                     // the last answer of /api/questions, to render only on a change
  minimised: "",                // the set (its time) the reviewer minimised
  sending: false,
};

async function loadQuestions() {
  try {
    const { questions: open } = await api("GET", "/api/questions");
    const seen = JSON.stringify(open);
    if (seen === questions.seen) return;
    const fresh = open && (!questions.open || questions.open.at !== open.at);
    questions.seen = seen;
    questions.open = open;
    // a new set pops up, unless the reviewer is writing a note or answering another question of the page
    if (fresh && (!$("notebox").hidden || document.querySelector("dialog[open]"))) questions.minimised = open.at;
    renderQuestions(fresh);
  } catch (err) {
    setStatus(t("err_server", err.message));
  }
}

// The card (or the pill) for the open set; the reviewer's answers so far are kept when it is drawn again.
// Images that go with the answers: one set for all questions, kept while the list redraws.
const questionImages = attachImages($("qattach"), $("qform"));

function renderQuestions(fresh = false) {
  const open = questions.open;
  const d = $("questions");
  if (!open) {
    if (d.open) d.close();
    $("qpill").hidden = true;
    return;
  }
  if (fresh) questionImages.clear();                // images chosen for an earlier set do not carry over
  const draft = fresh ? null : questionsDraft();
  $("qlist").replaceChildren(...open.items.map(questionBlock));
  if (draft) restoreQuestionsDraft(draft);
  checkAnswers();
  const minimised = questions.minimised === open.at;
  $("qpilltext").textContent = t("q_pill", open.items.length);
  $("qpill").hidden = !minimised;
  $("qpill").classList.toggle("fresh", fresh);
  if (!minimised && !d.open) {
    d.showModal();
    const first = $("qlist").querySelector("input, textarea");
    if (first) first.focus();
  }
}

// One question: its header, its text and, as its kind asks, options with an "Other" text, or a text box.
function questionBlock(item, n) {
  const name = "q" + n;
  const box = el("fieldset", { class: "q" });
  box.dataset.kind = item.kind;
  box.append(el("legend", {}, el("span", { class: "qchip", textContent: tr(item.header) }),
    el("span", { class: "qtext", textContent: tr(item.question) })));
  box.append(el("p", { class: "qkind", textContent: t({ single: "q_one", multiple: "q_many", text: "q_free" }[item.kind]) }));
  if (item.kind === "text") {
    box.append(el("textarea", { class: "qanswer", rows: 3, placeholder: t("q_text_ph") }));
    return box;
  }
  const type = item.kind === "single" ? "radio" : "checkbox";
  item.options.forEach((option, i) => {
    const label = el("span", { class: "qlabel", textContent: tr(option.label) });
    if (option.recommended) label.append(" ", el("em", { class: "qrec", textContent: t("q_recommended") }));
    const text = el("span", { class: "qoptbody" }, label);
    if (option.description) text.append(el("span", { class: "qdesc", textContent: tr(option.description) }));
    box.append(el("label", { class: "qopt" }, el("input", { type, name, value: String(i) }), text));
  });
  const other = el("textarea", { class: "qothertext", rows: 1, placeholder: t("q_other_ph") });
  const pick = el("input", { type, name, value: "other" });
  other.addEventListener("input", () => {
    if (other.value.trim()) pick.checked = true;
    other.style.height = "auto";                       // one line high, growing with the text
    other.style.height = other.scrollHeight + 2 + "px";
  });
  box.append(el("label", { class: "qopt qother" }, pick,
    el("span", { class: "qoptbody" }, el("span", { class: "qlabel", textContent: t("q_other") }), other)));
  return box;
}

// What the form holds now: per question the checked inputs' values and the texts.
function questionsDraft() {
  return [...$("qlist").querySelectorAll("fieldset.q")].map((box) => ({
    checked: [...box.querySelectorAll("input:checked")].map((e) => e.value),
    other: box.querySelector(".qothertext")?.value ?? "",
    text: box.querySelector(".qanswer")?.value ?? "",
  }));
}

function restoreQuestionsDraft(draft) {
  [...$("qlist").querySelectorAll("fieldset.q")].forEach((box, n) => {
    const kept = draft[n];
    if (!kept) return;
    for (const input of box.querySelectorAll("input[type=radio], input[type=checkbox]")) {
      input.checked = kept.checked.includes(input.value);
    }
    if (box.querySelector(".qothertext")) box.querySelector(".qothertext").value = kept.other;
    if (box.querySelector(".qanswer")) box.querySelector(".qanswer").value = kept.text;
  });
}

// The answers as the server takes them ({picked: [labels], text}), or null while one is missing.
function collectAnswers() {
  if (!questions.open) return null;
  const answers = [];
  for (const [n, kept] of questionsDraft().entries()) {
    const item = questions.open.items[n];
    if (item.kind === "text") {
      if (!kept.text.trim()) return null;
      answers.push({ picked: [], text: kept.text.trim() });
      continue;
    }
    const other = kept.checked.includes("other");
    const picked = kept.checked.filter((v) => v !== "other").map((v) => item.options[Number(v)].label);
    if (other && !kept.other.trim()) return null;
    if (!picked.length && !other) return null;
    answers.push({ picked, text: other ? kept.other.trim() : "" });
  }
  return answers;
}

function checkAnswers() {
  $("qsend").disabled = questions.sending || collectAnswers() === null;
}

function minimiseQuestions() {
  if (!questions.open) return;
  questions.minimised = questions.open.at;
  if ($("questions").open) $("questions").close();
  renderQuestions();
}

async function sendAnswers() {
  const answers = collectAnswers();
  if (!answers || questions.sending) return;
  questions.sending = true;
  checkAnswers();
  try {
    const attachments = await questionImages.upload();
    await api("POST", "/api/questions", { asked: questions.open.at, answers, attachments });
    questionImages.clear();
    agentWoken();
    setStatus(t("q_sent"));
    questions.open = null;
    questions.seen = "null";
    renderQuestions();
    await loadNotes();
    setTimeout(loadAgent, 800);                     // the agent stops waiting when it gets the answers
  } catch (err) {
    setStatus(err.message);
    questions.seen = "";                            // perhaps the agent asked anew: read the questions again
    await loadQuestions();
  } finally {
    questions.sending = false;
    checkAnswers();
  }
}

// The answered questions in a note's card: per question its header, the question and what was answered.
function questionsSummary(asked) {
  return el("div", { class: "qsum" }, ...asked.items.map((item) => {
    const said = item.answer.picked.map(tr);
    if (item.answer.text) said.push(`“${item.answer.original || item.answer.text}”`);   // the reviewer's own words
    return el("div", {}, el("span", { class: "qchip", textContent: tr(item.header) }), " ",
      el("span", { textContent: tr(item.question) }), el("b", { textContent: " → " + said.join(", ") }));
  }));
}

$("qform").addEventListener("input", checkAnswers);
$("qform").addEventListener("change", checkAnswers);
$("qform").addEventListener("submit", (e) => { e.preventDefault(); sendAnswers(); });
// Shift+Enter sends from anywhere in the card, once every question has an answer. A plain Enter is a new line
// in a text box and does nothing on an option (no implicit submit).
$("qform").addEventListener("keydown", (e) => {
  if (e.key !== "Enter" || e.isComposing) return;
  if (e.shiftKey) {
    e.preventDefault();
    sendAnswers();
  } else if (e.target.matches("input")) {
    e.preventDefault();
  }
});
$("qminimise").addEventListener("click", minimiseQuestions);
// Escape minimises; however else the card closes, it stays as the pill while the questions are open.
$("questions").addEventListener("cancel", (e) => { e.preventDefault(); minimiseQuestions(); });
$("questions").addEventListener("close", () => { if (questions.open) minimiseQuestions(); });
$("qpill").addEventListener("click", () => {
  questions.minimised = "";
  renderQuestions();
});
// The language buttons redraw the page (applyLanguage); the questions follow, keeping the answers so far.
for (const lang of ["lang-en", "lang-de"]) $(lang).addEventListener("click", () => renderQuestions());
loadQuestions();
setInterval(loadQuestions, 2000);

// --- dividers and tiles --------------------------------------------------------------------------

// The windows beside the model (the texture sheet, the references) are tiles (tiles.js), with dividers between
// them. The model and a model beside it have a divider too, and so has the bar between the work area and the
// sidebar: its width, or in a narrow window, where everything is stacked, the height of the work area. Each
// keeps a minimum size. The sidebar's width and the work area's height are remembered in this browser.
const { dragDivider, stacked, MIN_PANE } = Tiles;
const MIN_SIDE = 260, MIN_WORK = 320;

function keptSize(key) {
  try { return Number(localStorage.getItem("review." + key)) || 0; } catch { return 0; }
}
function keepSize(key, value) {
  try { localStorage.setItem("review." + key, String(Math.round(value))); } catch { /* not kept */ }
}

function paneDividers(box, selector) {
  const panes = [...box.children].filter((c) => c.matches(selector));
  const place = () => {
    for (const d of box.querySelectorAll(":scope > .divider")) d.remove();
    const shown = panes.filter((c) => !c.hidden);
    for (const c of shown) c.style.flex = "";
    shown.slice(1).forEach((pane, i) => {
      const bar = el("div", { class: "divider", role: "separator" });
      const before = shown[i];
      let sizes = null, a0 = 0, b0 = 0;
      dragDivider(bar, () => {
        const column = stacked(box);
        bar.setAttribute("aria-orientation", column ? "horizontal" : "vertical");
        sizes = shown.map((c) => { const r = c.getBoundingClientRect(); return column ? r.height : r.width; });
        shown.forEach((c, k) => { c.style.flex = `${sizes[k]} 1 0px`; });       // the sizes as they are, as weights
        [a0, b0] = [sizes[i], sizes[i + 1]];
      }, (dx, dy) => {
        if (a0 + b0 < 2 * MIN_PANE) return;
        const a = Math.min(Math.max(a0 + (stacked(box) ? dy : dx), MIN_PANE), a0 + b0 - MIN_PANE);
        before.style.flex = `${a} 1 0px`;
        pane.style.flex = `${a0 + b0 - a} 1 0px`;
      });
      pane.before(bar);
    });
  };
  const watch = new MutationObserver(place);
  for (const c of panes) watch.observe(c, { attributes: true, attributeFilter: ["hidden"] });
  place();
}
paneDividers(document.querySelector(".modelpanes"), ".pane");
Tiles.init(document.querySelector(".panes"), document.querySelector(".modelpanes"), {
  text: t,
  onLayout: () => { drawNow(); drawSheet(); },        // a moved canvas is drawn again before the paint
});

{
  const shell = document.querySelector(".shell"), work = $("modelpane");
  const bar = el("div", { class: "divider shelldivider", role: "separator" });
  document.querySelector(".side").before(bar);
  const setSide = (w) => document.documentElement.style.setProperty("--side",
    Math.min(Math.max(w, MIN_SIDE), Math.max(MIN_SIDE, window.innerWidth * 0.6)) + "px");
  const setWork = (h) => shell.style.setProperty("--work-height", Math.max(h, MIN_WORK) + "px");
  if (keptSize("side")) setSide(keptSize("side"));
  if (keptSize("work")) setWork(keptSize("work"));
  let side0 = 0, work0 = 0;
  dragDivider(bar, () => {
    side0 = document.querySelector(".side").getBoundingClientRect().width;
    work0 = work.getBoundingClientRect().height;
    bar.setAttribute("aria-orientation", stacked(shell) ? "horizontal" : "vertical");
  }, (dx, dy) => {
    if (stacked(shell)) setWork(work0 + dy); else setSide(side0 - dx);
  }, () => {
    if (stacked(shell)) keepSize("work", work.getBoundingClientRect().height);
    else keepSize("side", document.querySelector(".side").getBoundingClientRect().width);
  });
}

// --- hover tips ---------------------------------------------------------------------------------

// An element with data-tip (a sketch tool, a box's buttons) shows its text beside it soon after the pointer
// rests on it, sooner than a browser's title; also on a disabled tool, which says on which tabs it works.
const hoverTip = el("div", { class: "tip", role: "tooltip", hidden: true });
document.body.append(hoverTip);
let tipFor = null, tipTimer = 0;
document.addEventListener("pointerover", (e) => {
  const target = e.target instanceof Element ? e.target.closest("[data-tip]") : null;
  if (target === tipFor) return;
  clearTimeout(tipTimer);
  hoverTip.hidden = true;
  tipFor = target;
  if (!target || !target.dataset.tip) return;
  tipTimer = setTimeout(() => {
    hoverTip.textContent = target.dataset.tip;
    hoverTip.hidden = false;
    const r = target.getBoundingClientRect(), w = hoverTip.offsetWidth, h = hoverTip.offsetHeight;
    const x = r.right + 8 + w <= window.innerWidth - 8 ? r.right + 8 : Math.max(8, r.left - 8 - w);
    hoverTip.style.left = x + "px";
    hoverTip.style.top = Math.max(8, Math.min(r.top + r.height / 2 - h / 2, window.innerHeight - h - 8)) + "px";
  }, 200);
});
document.addEventListener("pointerdown", () => { clearTimeout(tipTimer); hoverTip.hidden = true; });

// --- pan and zoom of an image (the texture sheet, a reference beside the model or enlarged) -----------------

// Scrolling (or a pinch) zooms at the pointer and dragging pans. A click that was not a drag still reaches the
// image (a note, a painted texel); reset() puts it back, set() puts it where the caller wants. onChange hears
// each zoom and pan by the pointer (the before and after view keeps its pictures together with it).
function panZoom(area, content, onChange = () => {}) {
  const v = { x: 0, y: 0, s: 1 };
  let drag = null, dragged = false;
  const apply = () => {
    content.style.transform = `translate(${v.x}px, ${v.y}px) scale(${v.s})`;
    content.style.setProperty("--zoom", v.s);        // marks on the picture divide their size by it
  };
  content.style.transformOrigin = "0 0";
  area.classList.add("panzoom");
  area.addEventListener("wheel", (e) => {
    e.preventDefault();
    const unit = e.deltaMode === 1 ? 16 : e.deltaMode === 2 ? 400 : 1;
    const r = content.getBoundingClientRect();
    const lx = (e.clientX - r.left) / v.s, ly = (e.clientY - r.top) / v.s;
    const left = r.left - v.x, top = r.top - v.y;
    const step = Math.max(-30, Math.min(30, e.deltaY * unit * (e.ctrlKey ? 3 : 1)));    // a pinch sends small steps
    const s = Math.min(40, Math.max(0.25, v.s * Math.exp(-step * 0.005)));
    Object.assign(v, { x: e.clientX - lx * s - left, y: e.clientY - ly * s - top, s });
    apply();
    onChange(v);
  }, { passive: false });
  area.addEventListener("pointerdown", (e) => {
    if (e.button !== 0 || e.target.closest("button, a, input")) return;
    drag = { x: e.clientX, y: e.clientY, vx: v.x, vy: v.y, moved: false };
    dragged = false;
  });
  window.addEventListener("pointermove", (e) => {
    if (!drag) return;
    const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
    if (!drag.moved && Math.hypot(dx, dy) < 4) return;
    drag.moved = true;
    area.classList.add("panning");
    Object.assign(v, { x: drag.vx + dx, y: drag.vy + dy });
    apply();
    onChange(v);
  });
  window.addEventListener("pointerup", () => {
    if (!drag) return;
    dragged = drag.moved;
    drag = null;
    area.classList.remove("panning");
  });
  area.addEventListener("click", (e) => {                 // the click that ends a drag is not a click on the image
    if (dragged) { e.stopPropagation(); e.preventDefault(); dragged = false; }
  }, true);
  return {
    reset() { Object.assign(v, { x: 0, y: 0, s: 1 }); apply(); },
    set(to) { Object.assign(v, to); apply(); },
  };
}

// --- the texture sheet ---------------------------------------------------------------------------

// The texture of the shown model, enlarged with whole pixels, and the faces' rectangles over it; the sketch's
// painted texels and the selection are drawn on it too (Editor.drawSheet), and the sketch tools work on it.
let sheetImage = null;                // {key, img}: the texture last loaded for the sheet
const sheetView = panZoom($("sheetpane").querySelector(".refbody"), $("sheetwrap"));
Tiles.define("sheet", {
  body: $("sheetpane"), icon: "sheet",
  label: () => {
    const scene = slots[0].scene;
    return scene ? `${t("sheet")} · ${scene.model.replace(/\.bbmodel$/, "")}` : t("sheet");
  },
  onClose: () => { state.sheet = false; showSheet(); },
  onShow: () => drawSheet(),
});

// The tabs after the model stage's, where the model has its texture: the sheet can be opened there.
function sheetTab(tab) { return !["concept", "model"].includes(tab); }

function showSheet() {
  const scene = slots[0].scene;
  const show = state.sheet && sheetTab(state.tab) && scene && scene.texture;
  const opening = show && !Tiles.isOpen("sheet");
  $("sheet").setAttribute("aria-pressed", String(Boolean(show)));
  if (!show) { if (Tiles.isOpen("sheet")) Tiles.close("sheet"); return; }
  if (opening) { sheetView.reset(); Tiles.open("sheet"); } else Tiles.relabel();
  const key = `${scene.model}@${scene.stamp}`;
  if (sheetImage && sheetImage.key === key) { drawSheet(); return; }
  const img = new Image();
  img.onload = () => { sheetImage = { key, img }; drawSheet(); drawMarks(); };     // marks too while it is behind a tab
  img.src = "/api/texture?" + query({ v: scene.stamp }, scene.model);
}

function drawSheet() {
  const scene = slots[0].scene;
  if (!Tiles.isOpen("sheet") || $("sheetpane").hidden || !sheetImage || !scene) return;
  const img = sheetImage.img;
  const canvas = $("sheetcanvas");
  const box = $("sheetpane").querySelector(".refbody").getBoundingClientRect();
  const fit = Math.min((box.width - 24) / img.width, (box.height - 24) / img.height);
  const scale = Math.max(4, Math.floor(fit));
  canvas.width = img.width * scale;
  canvas.height = img.height * scale;
  canvas.style.width = Math.max(1, img.width * Math.min(scale, fit)) + "px";     // fitted; whole pixels when it can
  canvas.style.height = Math.max(1, img.height * Math.min(scale, fit)) + "px";
  const g = canvas.getContext("2d");
  g.imageSmoothingEnabled = false;
  g.drawImage(img, 0, 0, canvas.width, canvas.height);
  if ($("uvlines").checked) {
    g.strokeStyle = getComputedStyle(document.body).getPropertyValue("--mark").trim() || "#d1237c";
    g.lineWidth = 1;
    for (const cube of scene.cubes) {
      for (const f of cube.faces) {
        const [u0, v0, u1, v1] = f.rect;
        g.strokeRect(u0 * scale + 0.5, v0 * scale + 0.5, (u1 - u0) * scale - 1, (v1 - v0) * scale - 1);
      }
    }
  }
  if (window.Editor) Editor.drawSheet(g, scene, scale);
  drawMarks();
  $("sheetcap").textContent = `${scene.model} · ${t("sheet_cap", img.width, img.height)}`;
}

// A click on the sheet: the texel under it, for the sketch tools (select, paint, erase) or a note.
$("sheetcanvas").addEventListener("click", (e) => {
  if (!sheetImage) return;
  const canvas = $("sheetcanvas"), r = canvas.getBoundingClientRect();
  const u = Math.floor((e.clientX - r.left) / r.width * sheetImage.img.width);
  const v = Math.floor((e.clientY - r.top) / r.height * sheetImage.img.height);
  if (!window.Editor || !Editor.sheetClick(slots[0], u, v, e)) openSheetNote(u, v, e);
});
$("sheetreset").addEventListener("click", () => sheetView.reset());

// --- marks on the pictures ---------------------------------------------------------------------

// The points of the open note, else of the note shown, on the texture sheet and the reference images: a ring
// each, in a layer over the picture inside what zooms and pans, so it stays on its point; it keeps its size on
// screen at every zoom (--zoom, set by panZoom). The model's points are drawn with its overlays (drawOverlays).
const refWindows = new Map();         // file -> {ref, body, wrap, img, cap, view}: the references beside the model
let lightRef = null;                  // the reference enlarged, if the large image is one

function drawMarks() {
  const p = state.pending && ["model", "ref"].includes(state.pending.kind) ? state.pending : null;
  const n = p ? null : state.shownNote;
  const model = p ? p.model : n && n.model;
  const texels = p ? p.texels || [] : n && n.sheet ? n.sheet.map((q) => q.sheet) : [];
  const refs = p ? p.refs || [] : n ? refPoints(n) : [];
  const scene = slots[0] && slots[0].scene;
  if (sheetImage) setMarks($("sheetwrap"), scene && scene.model === model ? texels : [], sheetImage.img);
  for (const [file, w] of refWindows) refMarks(w.wrap, w.img, file, refs);
  refMarks($("lightwrap"), $("lightimg"), lightRef && lightRef.file, refs);
}

function refMarks(wrap, img, file, refs) {
  const points = refs.filter((r) => r.file === file).map((r) => r.pixel);
  if (points.length && !(img.complete && img.naturalWidth)) img.addEventListener("load", drawMarks, { once: true });
  else setMarks(wrap, points, img);
}

// Rings at pixels (x, y) of a picture of w x h pixels (an image or the sheet's texture).
function setMarks(wrap, points, { naturalWidth: w, naturalHeight: h }) {
  let layer = wrap.querySelector(":scope > .marks");
  if (!layer) wrap.append(layer = el("div", { class: "marks" }));
  layer.replaceChildren(...points.map(([x, y]) =>
    el("div", { class: "marker", style: `left: ${(x + 0.5) * 100 / w}%; top: ${(y + 0.5) * 100 / h}%` })));
}

// --- references --------------------------------------------------------------------------------

function caption(ref) {
  const cap = el("span", { textContent: ref.file });
  if (ref.source) {
    cap.append(" · ");
    if (/^https?:\/\//.test(ref.source)) {
      const a = el("a", { href: ref.source, textContent: ref.source, target: "_blank", rel: "noopener noreferrer" });
      a.addEventListener("click", (e) => e.stopPropagation());
      cap.append(a);
    } else {
      cap.append(ref.source);
    }
  }
  if (ref.licence) cap.append(" · " + ref.licence);
  if (ref.note) cap.append(" · " + tr(ref.note));
  return cap;
}

async function loadRefs() {
  const refs = await api("GET", "/api/refs");
  if (JSON.stringify(refs) === JSON.stringify(state.refs)) return;
  state.refs = refs;
  for (const [file, w] of refWindows) {            // a reference that is gone closes; the others take its news
    const now = refs.find((r) => r.file === file);
    if (now) { w.ref = now; w.cap.replaceChildren(caption(now)); } else if (Tiles.isOpen("ref:" + file)) Tiles.close("ref:" + file, true);
  }
  Tiles.forget((id) => id === "sheet" || refs.some((r) => "ref:" + r.file === id));
  renderRefs();
  drawMarks();
}

// The thumbnails of the concept and of the model view.
function renderRefs() {
  const refs = state.refs;
  $("refsnone").hidden = refs.length > 0;
  $("refshint").hidden = refs.length === 0;
  $("galleryhint").textContent = refs.length ? t("gallery_hint") : t("refs_none");
  const thumbs = $("refs");
  const gallery = $("gallery");
  thumbs.textContent = gallery.textContent = "";
  for (const ref of refs) {
    const thumb = el("img", { src: refUrl(ref.file), alt: ref.file, title: ref.file });
    thumb.addEventListener("click", () => showRefBeside(ref));
    thumbs.append(thumb);
    const img = el("img", { src: refUrl(ref.file), alt: ref.file, loading: "lazy" });
    img.addEventListener("click", () => showLightbox(refUrl(ref.file), caption(ref), ref));
    gallery.append(el("figure", {}, img, el("figcaption", { textContent: ref.note ? tr(ref.note) : ref.file })));
  }
}

const lightView = panZoom($("lightbox"), $("lightwrap"));
$("lightreset").addEventListener("click", () => lightView.reset());

// Each reference opened beside the model is a window of its own (a tile's tab, tiles.js), made the first time:
// its caption, Enlarge and Reset view over the image, which zooms and pans; a click on the image writes a note.
function refWindow(ref) {
  if (refWindows.has(ref.file)) return refWindows.get(ref.file);
  const img = el("img", { alt: "", draggable: false });
  const wrap = el("div", { class: "refwrap" }, img);
  const cap = el("span", { class: "refcap" });
  const enlarge = el("button", { type: "button", class: "quiet", textContent: t("enlarge") });
  const reset = el("button", { type: "button", class: "quiet resetview", textContent: t("reset_view"), title: t("reset_view_hint") });
  for (const [b, key] of [[enlarge, "enlarge"], [reset, "reset_view"]]) b.dataset.i18n = key;
  reset.dataset.i18nTitle = "reset_view_hint";
  const body = el("div", {}, el("div", { class: "refhead" }, cap, enlarge, reset), el("div", { class: "refbody" }, wrap));
  const w = { ref, body, wrap, img, cap, view: panZoom(body.querySelector(".refbody"), wrap) };
  img.addEventListener("click", (e) => openRefNote(w.ref, img, e));
  enlarge.addEventListener("click", () => showLightbox(refUrl(w.ref.file), caption(w.ref)));
  reset.addEventListener("click", () => w.view.reset());
  const id = "ref:" + ref.file;
  Tiles.define(id, { body, icon: "ref", label: () => w.ref.file,
    onClose: () => Tiles.close(id, true) });
  refWindows.set(ref.file, w);
  return w;
}

// Opens a reference beside the model, or brings its tab to the front; its window, for marking a point.
function showRefBeside(ref) {
  const w = refWindow(ref);
  const opening = !Tiles.isOpen("ref:" + ref.file);
  w.ref = ref;
  if (opening) w.view.reset();
  if (!w.img.src.endsWith(refUrl(ref.file))) w.img.src = refUrl(ref.file);
  w.cap.replaceChildren(caption(ref));
  Tiles.open("ref:" + ref.file);
  return w;
}

// A large image; with a reference, a click on a point of it writes a note there.
function showLightbox(src, text, ref = null) {
  lightRef = ref;
  lightView.reset();
  $("lightimg").src = src;
  $("lightcap").replaceChildren(text);
  $("lightwrap").classList.toggle("pointable", Boolean(ref));
  $("lightbox").hidden = false;
  drawMarks();
}

function closeLightbox() {
  $("lightbox").hidden = true;
}

$("lightbox").addEventListener("click", (e) => {
  if (lightRef && e.target === $("lightimg")) openRefNote(lightRef, $("lightimg"), e);
  else if (!e.target.closest("a, button")) closeLightbox();
});

// --- the concept: summary blocks and the full texts --------------------------------------------

function fillLines(list, items, empty) {
  list.textContent = "";
  for (const item of items) list.append(el("li", {}, ...item));
  if (!items.length) list.append(el("li", { class: "empty", textContent: empty }));
}

function tableLines(table) {
  return Object.entries(table || {}).map(([k, v]) => [el("strong", { textContent: k }), " – " + tr(String(v))]);
}

function renderConcept() {
  const { card, docs, summary } = state.concept;
  $("cname").textContent = tr(card.name || card.id || "");
  $("canimal").textContent = tr(card.real_animal || "");
  $("chabitat").textContent = tr(card.habitat || "");
  const size = card.size && typeof card.size === "object" ? card.size : null;
  $("csize").textContent = size ? t("size_value", size.length, size.height, size.width) : "";
  $("ctier").textContent = card.tier ? t("tier_" + card.tier) : "";
  const meta = [card.id, card.rig && `${t("rig")} ${card.rig}`,
    Array.isArray(card.neighbours) && card.neighbours.length && `${t("neighbours")} ${card.neighbours.join(", ")}`];
  $("cmeta").textContent = meta.filter(Boolean).join(" · ");
  fillLines($("summary"), summary.map((line) => inline(tr(line))), t("no_summary"));
  $("note-summary").hidden = !summary.length;
  for (const table of ["animations", "forms", "coats", "variants"]) {
    const has = card[table] && typeof card[table] === "object";
    fillLines($(table), tableLines(card[table]), table === "animations" ? t("not_written") : t("none"));
    if (table === "variants") $("block-variants").hidden = !has;           // the old [variants], until changed
    $("note-" + table).hidden = !has;
  }
  const box = $("docs");
  box.textContent = "";
  for (const [file, text] of Object.entries(docs)) {
    box.append(el("h2", { class: "file", textContent: file }));
    box.append(text === null ? el("p", { class: "muted", textContent: t("not_written") }) : renderMarkdown(text, file));
  }
}

// Inline Markdown: `code`, **bold**, *emphasis* and [text](link) as text with the address.
function inline(text) {
  const out = [];
  const re = /`([^`]+)`|\*\*([^*]+)\*\*|\*([^*]+)\*|\[([^\]]+)\]\(([^)\s]+)\)/g;
  let at = 0, m;
  while ((m = re.exec(text))) {
    out.push(text.slice(at, m.index));
    if (m[1] !== undefined) out.push(el("code", { textContent: m[1] }));
    else if (m[2] !== undefined) out.push(el("strong", { textContent: m[2] }));
    else if (m[3] !== undefined) out.push(el("em", { textContent: m[3] }));
    else out.push(`${m[4]} (${m[5]})`);
    at = re.lastIndex;
  }
  out.push(text.slice(at));
  return out;
}

// A small Markdown reader: headings, paragraphs, lists, code fences; tables stay preformatted.
// Every heading takes a note. Headings, paragraphs and list items are shown in German where de.json has them.
function renderMarkdown(text, file) {
  const box = el("div", { class: "md" });
  const lines = text.replace(/\r\n?/g, "\n").split("\n");
  let i = 0;
  while (i < lines.length) {
    const line = lines[i];
    if (!line.trim()) { i++; continue; }
    if (line.trimStart().startsWith("```")) {
      const code = [];
      for (i++; i < lines.length && !lines[i].trimStart().startsWith("```"); i++) code.push(lines[i]);
      i++;
      box.append(el("pre", { textContent: code.join("\n") }));
      continue;
    }
    const h = line.match(/^(#{1,6})\s+(.*?)\s*#*\s*$/);
    if (h) {
      const heading = el(`h${Math.min(6, h[1].length + 2)}`, {}, ...inline(tr(h[2])));
      Object.assign(heading.dataset, { file, heading: h[2] });
      heading.addEventListener("click", (e) => openNoteBox({ kind: "heading", file, heading: h[2] },
        describe({ target: { kind: "heading", file, heading: h[2] } }), e));
      box.append(heading);
      i++;
      continue;
    }
    if (/^\s*\|/.test(line)) {
      const rows = [];
      for (; i < lines.length && /^\s*\|/.test(lines[i]); i++) rows.push(lines[i]);
      box.append(el("pre", { textContent: rows.join("\n") }));
      continue;
    }
    const item = /^\s*([-*+]|\d+[.)])\s+/;
    if (item.test(line)) {
      const ordered = /^\s*\d/.test(line);
      const items = [];
      for (; i < lines.length && lines[i].trim(); i++) {
        if (item.test(lines[i])) items.push(lines[i].replace(item, "").trim());
        else items[items.length - 1] += " " + lines[i].trim();
      }
      box.append(el(ordered ? "ol" : "ul", {}, ...items.map((x) => el("li", {}, ...inline(tr(x))))));
      continue;
    }
    const para = [];
    for (; i < lines.length && lines[i].trim() && !/^(#{1,6}\s|\s*```|\s*\||\s*([-*+]|\d+[.)])\s)/.test(lines[i]); i++) {
      para.push(lines[i].trim());
    }
    box.append(el("p", {}, ...inline(tr(para.join(" ")))));
  }
  return box;
}

let conceptSeen = null;
async function loadConcept() {
  const concept = await api("GET", "/api/concept");
  const seen = JSON.stringify(concept);
  if (seen === conceptSeen) return;
  conceptSeen = seen;
  state.concept = concept;
  renderConcept();
}

let germanSeen = null;
async function loadGerman() {
  const de = await api("GET", "/api/de");
  const seen = JSON.stringify(de);
  if (seen === germanSeen) return;
  germanSeen = seen;
  state.de = de;
  if (state.lang === "de") applyLanguage();
}

// --- models, stage and watching for changes ----------------------------------------------------

function fillModels() {
  const compare = $("compare");
  compare.length = 1;
  for (const m of state.info.models) {
    if (m !== state.model) compare.append(new Option(variantLabel(m), m, false, m === state.compare));
  }
  if (!state.info.models.includes(state.compare) || state.compare === state.model) state.compare = "";
  compare.value = state.compare;
  const choice = choiceShown();
  const modelTab = state.tab !== "concept";
  $("comparepick").hidden = !modelTab || choice || state.info.models.length < 2;
  const pick = $("variantpick");
  pick.hidden = state.tab !== "variants" || choice || !state.info.model;
  if (!pick.hidden) {
    // two dropdowns: the form (the main model, a form or an old variant) and the coat; a look not built yet is
    // greyed out
    const [file, coat] = splitLook(state.swapped ? state.variant : state.model);
    const built = (look) => state.info.models.includes(look);
    const forms = el("select", { title: t("form") });
    for (const f of [{ name: t("main_model"), file: mainFile() }, ...state.info.forms]) {
      const o = new Option(f.name, f.file, false, f.file === file);
      o.disabled = !built(f.file);
      forms.append(o);
    }
    const coats = el("select", { title: t("coat") });
    coats.append(new Option(t("main_coat"), "", false, !coat));
    for (const c of state.info.coats) {
      const o = new Option(c, c, false, c === coat);
      o.disabled = !built(`${file}:${c}`);
      coats.append(o);
    }
    const choose = () => {
      let look = forms.value + (coats.value ? `:${coats.value}` : "");
      if (!built(look)) look = forms.value;              // that form has no such coat yet
      state.swapped = false;
      if (look !== mainFile()) state.variant = look;
      selectModel(look).catch((err) => setStatus(err.message));
    };
    forms.addEventListener("change", choose);
    coats.addEventListener("change", choose);
    const fields = [];
    if (state.info.forms.length) fields.push(el("label", { class: "field" }, el("span", { textContent: t("form") }), " ", forms));
    if (state.info.coats.length) fields.push(el("label", { class: "field" }, el("span", { textContent: t("coat") }), " ", coats));
    pick.replaceChildren(...fields);
  }
  const shown = Boolean(state.info.model) || choice;
  $("nomodel").hidden = shown;
  $("nomodelfile").textContent = `mobs/${state.info.mob}/${state.info.mob}.bbmodel`;
  $("viewerarea").hidden = !shown;
  $("animrow").hidden = !shown || !PLAY_TABS.includes(state.tab);      // playback is the animation and variants tabs
  $("pane2").hidden = !state.compare && !choice;
}

// The server's view of the mob; if the chosen model is gone (a variant removed), the main one.
async function fetchInfo() {
  try {
    return await api("GET", "/api/info" + (state.model ? "?" + query({}, state.model) : ""));
  } catch (err) {
    if (!state.model) throw err;
    state.model = "";
    return api("GET", "/api/info");
  }
}

async function loadInfo() {
  const info = await fetchInfo();
  state.info = info;
  state.model = info.model || "";
  document.title = `${info.mob} - review`;
  $("title").textContent = info.mob;
  showStage();
  renderTabs();
  renderAgent();
  fillModels();
  fillAnimations();
  buildViewButtons();
  renderChoice();
  renderSign();
}

// Show another of the mob's models, keeping the camera, the animation and its time.
async function selectModel(name) {
  state.model = name;
  history.replaceState(null, "", "?" + query({}, name));
  await Promise.all([loadScenes(), loadInfo()]);
  await loadScenes();
}
$("compare").addEventListener("change", (e) => {
  state.compare = e.target.value;
  fillModels();
  loadScenes().catch((err) => setStatus(err.message));
});

function markUpdated(text) {
  const mark = $("updated");
  mark.textContent = `${text} ${new Date().toLocaleTimeString()}`;
  mark.hidden = false;
}

// The agent may build the model, change the card or answer notes while the page is open. When the
// card's stage changes or the first model appears, the page goes to that stage's view by itself.
async function watch() {
  try {
    const before = state.info;
    const info = await fetchInfo();
    const changed = (name) => name && before.stamps[name] !== info.stamps[name];
    const choiceKey = (i) => JSON.stringify(i.choice);
    if (info.stage !== before.stage || (!before.model && info.model)) {
      await loadInfo();
      markUpdated(info.stage !== before.stage ? t("now_stage", stageName(info.stage)) : t("model_built"));
      showTab(tabOfStage(info.stage));
    } else if (choiceKey(info) !== choiceKey(before)) {
      await loadInfo();                              // a choice offered, rebuilt or answered
      if (info.choice && !before.choice && state.tab === "concept") $("showchoice").click();
      fillModels();
      await loadScenes();
      requestDraw();
    } else if (info.model !== before.model || changed(state.model) || changed(state.compare)
               || JSON.stringify(info.models) !== JSON.stringify(before.models)) {
      const updated = changed(state.model) || changed(state.compare) || info.model !== before.model;
      await loadInfo();
      if (updated) {
        markUpdated(info.model !== before.model ? t("showing", info.model) : t("model_updated"));
        await loadScenes();
      }
    } else if (String(info.plays) !== String(before.plays)) {
      await loadInfo();                              // the card or the vocabulary changed: what plays with a clip may have
      await Promise.all(shownSlots().map((slot) => loadFrames(slot, true)));
    }
    await Promise.all([loadNotes(), loadRefs(), loadConcept(), loadGerman(), loadAgent()]);
  } catch (err) {
    setStatus(t("err_server", err.message));
  }
}

(async () => {
  applyLanguage();
  tellLanguage();
  try {
    await loadInfo();
    await Promise.all([loadNotes(), loadRefs(), loadConcept(), loadGerman(), loadAgent()]);
    applyLanguage();
    const stage = reached("variants") && !progress().shipped ? "variants" : state.info.stage;
    showTab(state.info.choice ? (reached(state.info.choice.stage) && state.info.choice.stage !== "concept" ? state.info.choice.stage : "model")
      : stage === "concept" && state.info.model ? "model" : stage);
    setInterval(watch, 2000);
  } catch (err) {
    setStatus(t("err_start", err.message));
  }
})();
