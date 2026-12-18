// The block's concept tab: the card's fields (model kind, tint, palettes, neighbours), its colour roles with a
// note button, what each part of the texture sheet is (/api/block), the references and concept.md in full.

import { state } from "../core/state.js";
import { t, tr } from "../core/i18n.js";
import { $, el, api } from "../core/helpers.js";
import { renderMarkdown } from "../core/markdown.js";
import { openNoteBox, describe } from "../core/notebox.js";

state.concept = null;          // the card and the full texts (/api/concept)
state.block = null;            // the views, the sheet's regions and the vanilla jar (/api/block)

function fillLines(list, items, empty) {
  list.textContent = "";
  for (const item of items) list.append(el("li", {}, ...item));
  if (!items.length) list.append(el("li", { class: "empty", textContent: empty }));
}

export function renderConcept() {
  if (!state.concept) return;
  const { card, docs } = state.concept;
  $("cname").textContent = tr(card.name || card.id || "");
  $("cwhat").textContent = tr(card.what || "");
  $("ckind").textContent = card.model ? `${card.model}: ${t("kind_" + card.model)}` : "";
  $("ctint").textContent = card.tint ? t("tinted", card.tint) : t("untinted");
  $("cpalettes").textContent = (card.palettes || []).join(", ");
  $("cneighbours").textContent = (card.neighbours || []).join(", ") || t("none");
  const block = state.block;
  $("cmeta").textContent = [card.id, block && block.jar && t("vanilla_from", block.jar)].filter(Boolean).join(" · ");
  const missing = block ? block.missing : [];
  $("vanillamissing").hidden = !missing.length;
  $("vanillamissing").textContent = missing.length ? t("vanilla_missing", missing.join(", "), block.env) : "";
  fillLines($("roles"), Object.entries(card.roles || {}).map(([k, v]) => [el("strong", { textContent: k }), " – " + tr(String(v))]),
    t("none"));
  $("note-roles").hidden = !card.roles;
  fillLines($("faces"), ((block && block.regions) || []).map((r) => [
    el("code", { textContent: `${r.rect[0]},${r.rect[1]}–${r.rect[2]},${r.rect[3]}` }), " ",
    r.texture ? t("region_ours", r.block, r.face, r.texture) : t("region_vanilla", r.block, r.face)]), t("none"));
  const box = $("docs");
  box.textContent = "";
  for (const [file, text] of Object.entries(docs)) {
    box.append(el("h2", { class: "file", textContent: file }));
    box.append(text === null ? el("p", { class: "muted", textContent: t("not_written") }) : renderMarkdown(text, file));
  }
}

let seen = null;
export async function loadConcept() {
  const [concept, block] = await Promise.all([api("GET", "/api/concept"), api("GET", "/api/block")]);
  const now = JSON.stringify([concept, block]);
  if (now === seen) return;
  seen = now;
  Object.assign(state, { concept, block });
  renderConcept();
}

$("note-roles").addEventListener("click", (e) => {
  const target = { kind: "card", table: "roles" };
  openNoteBox(target, describe({ target }), e);
});

export function describeTarget(target) {
  if (target.kind === "card") return t(target.table);
  return null;
}
