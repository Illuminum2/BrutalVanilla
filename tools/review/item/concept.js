// The concept tab: what the item is, what its folder makes, its stages and materials, the references and
// concept.md in full, whose headings take notes.

import { state } from "../core/state.js";
import { t, tr } from "../core/i18n.js";
import { $, el, api } from "../core/helpers.js";
import { renderMarkdown } from "../core/markdown.js";
import { stageName } from "../core/i18n.js";
import { members } from "./members.js";

export function renderConcept() {
  if (!state.concept) return;
  const { card, docs } = state.concept;
  const list = (values) => (values && values.length ? values.join(", ") : t("none"));
  $("cname").textContent = tr(card.name || card.id || "");
  $("cwhat").textContent = tr(card.what || "");
  $("cmembers").textContent = list(members().map((m) => m.id));
  $("cparts").textContent = list((state.info ? state.info.stages : []).map(stageName));
  $("cheld").textContent = t("held_" + (card.held || "generated"));
  $("cneighbours").textContent = list(card.neighbours);
  $("croles").textContent = list(Object.entries(card.roles || {}).map(([role, ramp]) => `${role}: ${ramp}`));
  const box = $("docs");
  box.textContent = "";
  for (const [file, text] of Object.entries(docs)) {
    box.append(el("h2", { class: "file", textContent: file }));
    box.append(text === null ? el("p", { class: "muted", textContent: t("not_written") }) : renderMarkdown(text, file));
  }
}

let seen = null;
export async function loadConcept() {
  const concept = await api("GET", "/api/concept");
  const text = JSON.stringify(concept);
  if (text === seen) return;
  seen = text;
  state.concept = concept;
  renderConcept();
}
