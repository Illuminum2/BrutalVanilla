// The item's members: the items its folder makes (one, or a family). One is chosen at a time; the icon tab shows
// its sprite large and the held tab its model, with another member beside it if wanted.

import { state, pipeline } from "../core/state.js";
import { $, el, api, query, setStatus } from "../core/helpers.js";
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
  const byAxes = fillAxisPicks();
  $("memberpick").hidden = state.tab === "concept" || members().length < 2 || byAxes;
  $("axispicks").hidden = state.tab === "concept" || !byAxes;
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

// A family along axes is picked by one select per axis (source, state ...), each value with the member it
// leads to; true if the family has axes and every member a value on each.
function fillAxisPicks() {
  const axes = Object.entries(state.item.axes || {});
  const all = members();
  if (axes.length === 0 || all.length < 2 || !all.every((m) => axes.every(([a]) => a in m.values))) return false;
  const current = all.find((m) => m.id === state.member) || all[0];
  $("axispicks").replaceChildren(...axes.map(([axis, values]) => {
    const select = el("select");
    select.setAttribute("aria-label", axis);
    for (const value of values) {
      const lands = nearest(axis, value, current);
      const keeps = lands && Object.entries(current.values).every(([a, v]) => a === axis || lands.values[a] === v);
      const option = new Option(keeps || !lands ? value : `${value} (${lands.id})`, value, false, current.values[axis] === value);
      option.disabled = !lands;
      option.title = lands ? lands.id : "";
      select.append(option);
    }
    select.addEventListener("change", () => {
      const lands = nearest(axis, select.value, current);
      if (lands) selectMember(lands.id).catch((err) => setStatus(err.message));
    });
    return el("label", { class: "field" }, el("span", { textContent: axis }), select);
  }));
  return true;
}

// The member with this value on the axis that keeps the most of the current one's other values.
function nearest(axis, value, current) {
  const others = (m) => Object.entries(current.values).filter(([a, v]) => a !== axis && m.values[a] === v).length;
  return members().filter((m) => m.values[axis] === value).sort((a, b) => others(b) - others(a))[0] || null;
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
