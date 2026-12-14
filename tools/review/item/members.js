// The item's members: the items its folder makes (one, or a family). One is chosen at a time; the icon tab shows
// its sprite large and the held tab its model, with another member beside it if wanted.

import { state, pipeline } from "../core/state.js";
import { $, api, query, setStatus } from "../core/helpers.js";
import { loadScenes } from "../core/models.js";
import { showAnimationRow } from "../core/animation.js";

Object.assign(state, {
  item: null,                   // /api/item: the card, the members with their sprites' file times and captions, their grid
  down: "", across: "",         // the axes the grid lays down and across ("": the default)
  member: "",                   // the chosen member's id
});

export const fileOf = (member) => `${member}.bbmodel`;
export const memberOf = (file) => (file || "").replace(/\.bbmodel$/, "");
export function members() { return state.item ? state.item.members : []; }
// A member of another item folder (a set across folders) carries its folder as `item`.
export function spriteUrl(member) {
  return `/sprites/${member.item ? member.item + "/" : ""}${member.id}.png?v=${member.stamp}`;
}

let seen = null;
// Reads the item again; true if it changed.
export async function loadItem() {
  const item = await api("GET", "/api/item?" + query({ down: state.down, across: state.across }));
  const text = JSON.stringify(item);
  if (text === seen) return false;
  seen = text;
  state.item = item;
  if (!item.members.some((m) => m.id === state.member)) state.member = memberOf(state.model) || (item.members[0] || {}).id || "";
  return true;
}

// The member pick, the model beside and whether there is a held model to show.
export function fillModels() {
  if (!state.info || !state.item) return;
  const pick = $("member");
  pick.replaceChildren(...members().map((m) => new Option(m.id, m.id, false, m.id === state.member)));
  $("memberpick").hidden = state.tab === "concept" || members().length < 2;
  const compare = $("compare");
  compare.length = 1;
  for (const file of state.info.models) {
    if (file !== state.model) compare.append(new Option(memberOf(file), file, false, file === state.compare));
  }
  if (!state.info.models.includes(state.compare) || state.compare === state.model) state.compare = "";
  compare.value = state.compare;
  $("comparepick").hidden = state.tab !== "held" || state.info.models.length < 2;
  const shown = Boolean(state.info.model);
  $("nomodel").hidden = shown;
  $("nomodelfile").textContent = "";
  $("viewerarea").hidden = !shown;
  showAnimationRow();
  $("pane2").hidden = !state.compare;
}

// Choose a member: its sprite on the icon tab, its held model on the held tab.
export async function selectMember(id) {
  state.member = id;
  state.model = state.info.models.includes(fileOf(id)) ? fileOf(id) : state.model;
  history.replaceState(null, "", "?" + query({}, state.model));
  await pipeline.loadInfo();
  if (state.tab === "held" && state.info.model) await loadScenes();
}

$("member").addEventListener("change", (e) => selectMember(e.target.value).catch((err) => setStatus(err.message)));
$("compare").addEventListener("change", (e) => {
  state.compare = e.target.value;
  fillModels();
  loadScenes().catch((err) => setStatus(err.message));
});
