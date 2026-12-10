// The mob's concept tab: a summary of the card and behaviour.md in blocks, each with a note button, the
// references, and the full texts behind "Details".

import { state } from "../core/state.js";
import { t, tr } from "../core/i18n.js";
import { $, el, api } from "../core/helpers.js";
import { inline, renderMarkdown } from "../core/markdown.js";
import { openNoteBox, describe } from "../core/notebox.js";

state.concept = null;          // the card, behaviour.md's summary and the full texts (/api/concept)

function fillLines(list, items, empty) {
  list.textContent = "";
  for (const item of items) list.append(el("li", {}, ...item));
  if (!items.length) list.append(el("li", { class: "empty", textContent: empty }));
}

function tableLines(table) {
  return Object.entries(table || {}).map(([k, v]) => [el("strong", { textContent: k }), " – " + tr(String(v))]);
}

export function renderConcept() {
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

let conceptSeen = null;
export async function loadConcept() {
  const concept = await api("GET", "/api/concept");
  const seen = JSON.stringify(concept);
  if (seen === conceptSeen) return;
  conceptSeen = seen;
  state.concept = concept;
  renderConcept();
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

// What a note on the concept is on, for describe (notebox.js): the summary is a heading of behaviour.md, the
// others card tables.
export function describeTarget(target) {
  if (target.kind === "heading" && target.heading === "Summary" && target.file === "behaviour.md") return t("summary");
  if (target.kind === "card") return t(target.table);
  return null;
}
