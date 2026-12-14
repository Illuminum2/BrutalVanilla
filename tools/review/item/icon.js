// The icon tab: the chosen member's sprite large, texel by texel, and every member in an inventory slot at the
// game's size and twice that, captioned with its id, its value on each axis and its ramps as swatches. The slots
// lie in the family's grid by two axes the reviewer picks, with the vanilla neighbours below as named
// placeholders; or, with a set picked, every member with one axis value from every item folder, folder by folder.
// A click on a texel writes a note on it; only this item's own members take notes.

import { state } from "../core/state.js";
import { t } from "../core/i18n.js";
import { $, el, api, query, setStatus } from "../core/helpers.js";
import { openNoteBox } from "../core/notebox.js";
import { members, spriteUrl, selectMember, loadItem } from "./members.js";

const SIZE = 16;                       // texels along a sprite's side
const SLOT = "#8b8b8b";                // the grey of an inventory slot
const LIGHT = "#c6c6c6";               // the grey of the inventory around the slots
Object.assign(state, {
  iconGrid: true, iconLight: false,
  set: new URLSearchParams(location.search).get("set") || "",   // "<axis>=<value>" (review --set), "" for none
  itemSet: null,                                                // /api/set of state.set
});

const canvas = $("iconcanvas");
const images = new Map();              // a sprite's url -> its image, once loaded

function image(member) {
  const url = spriteUrl(member);
  if (!images.has(url)) {
    const img = new Image();
    img.onload = renderIcon;
    img.src = url;
    images.set(url, img);
  }
  return images.get(url);
}

// The texels a note or the open note box marks on the chosen member's sprite.
function marked() {
  const p = state.pending;
  if (p && p.kind === "texel") return p.item === state.member ? p.cells : [];
  const target = state.shownNote && state.shownNote.target;
  return target && target.kind === "texel" && target.item === state.member ? target.texels : [];
}

export function renderIcon() {
  const built = members().filter((m) => m.stamp !== null);
  $("noicon").hidden = built.length > 0;
  $("iconarea").hidden = built.length === 0;
  $("icongrid").setAttribute("aria-pressed", String(state.iconGrid));
  $("iconlight").setAttribute("aria-pressed", String(state.iconLight));
  const member = built.find((m) => m.id === state.member) || built[0];
  const ctx = canvas.getContext("2d");
  const cell = canvas.width / SIZE;
  ctx.imageSmoothingEnabled = false;
  ctx.fillStyle = state.iconLight ? LIGHT : SLOT;
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  if (member && image(member).complete) ctx.drawImage(image(member), 0, 0, canvas.width, canvas.height);
  if (state.iconGrid) {
    ctx.strokeStyle = "rgba(0, 0, 0, 0.18)";
    ctx.lineWidth = 1;
    ctx.beginPath();
    for (let i = 1; i < SIZE; i++) {
      ctx.moveTo(i * cell + 0.5, 0); ctx.lineTo(i * cell + 0.5, canvas.height);
      ctx.moveTo(0, i * cell + 0.5); ctx.lineTo(canvas.width, i * cell + 0.5);
    }
    ctx.stroke();
  }
  ctx.lineWidth = 3;
  for (const [x, y] of marked()) {
    ctx.strokeStyle = "#fff";
    ctx.strokeRect(x * cell + 1.5, y * cell + 1.5, cell - 3, cell - 3);
    ctx.strokeStyle = "#d6336c";
    ctx.strokeRect(x * cell + 3.5, y * cell + 3.5, cell - 7, cell - 7);
  }
  fillPicks();
  const set = state.set && state.itemSet;
  $("slots").replaceChildren(...(set ? state.itemSet.groups.map(setGroup)
    : [gridTable(state.item.grid, members(), member, state.item.neighbours)]));
}

// The pickers: the axes down and across (a family with two axes or more) and the set across folders.
function fillPicks() {
  const axes = Object.keys(state.item.axes);
  const grid = state.item.grid;
  for (const [id, chosen] of [["down", grid.down], ["across", grid.across]]) {
    $(id).replaceChildren(...axes.map((a) => new Option(a, a, false, a === chosen)));
    $(id + "pick").hidden = axes.length < 2 || Boolean(state.set);
  }
  const sets = Object.entries(state.item.sets).flatMap(([axis, values]) => values.map((v) => `${axis}=${v}`));
  $("set").replaceChildren(new Option(t("set_none"), "", false, !state.set),
    ...sets.map((s) => new Option(s.replace("=", ": "), s, false, s === state.set)));
  $("setpick").hidden = sets.length === 0;
}

const swatches = (colours) => el("span", { class: "ramp" },
  ...colours.map((c) => el("span", { class: "rampstep", style: `background: #${c}` })));

function slot(scale, content) {
  return el("span", { class: "slot", style: `--scale: ${scale}` }, content);
}

// A member's slots and caption: a button that shows it large, or, for another item's member, a block only.
function slotBlock(m, active) {
  const img = (scale) => el("img", { src: spriteUrl(m), alt: m.id, width: SIZE * scale, height: SIZE * scale });
  const built = m.stamp !== null;
  const parts = [
    el("span", { class: "slotpair" }, slot(1, built ? img(1) : ""), slot(2, built ? img(2) : "")),
    el("span", { class: "slotcaption" },
      el("span", { class: "slotname", textContent: m.id }),
      ...Object.entries(m.values).map(([axis, value]) => el("span", { class: "captionline", textContent: `${axis}: ${value}` })),
      ...m.ramps.map((r) => el("span", { class: "captionline" }, swatches(r.colours), `${r.role}: ${r.ramp}`))),
  ];
  if (m.item) return el("div", { class: "slotrow other", title: t("other_item", m.item) }, ...parts);
  const row = el("button", { type: "button", class: "slotrow" + (active ? " active" : ""), disabled: !built }, ...parts);
  row.addEventListener("click", () => selectMember(m.id).then(renderIcon));
  return row;
}

// A vanilla neighbour: its name and the swatches of its anchor ramp. Vanilla's sprites are not in the repository.
function vanillaBlock(n) {
  return el("div", { class: "slotrow vanilla" },
    el("span", { class: "slotpair" }, slot(2, el("span", { class: "placeholder", textContent: "vanilla" }))),
    el("span", { class: "slotcaption" }, el("span", { class: "slotname", textContent: n.id }),
      el("span", { class: "captionline" }, swatches(n.colours), n.colours.length ? t("anchor_ramp") : t("no_ramp"))));
}

// A grid (items.grid on the server): the down axis's values left of the rows, the across axis's above the
// columns; a cell's members side by side, an empty cell for a combination left out.
function gridTable(grid, shown, active, neighbours = []) {
  const byId = new Map(shown.map((m) => [m.id, m]));
  const corner = [grid.down, grid.across].filter(Boolean).join(" / ");
  const head = grid.across ? [el("tr", {}, el("th", { textContent: corner }),
    ...grid.columns.map((c) => el("th", { scope: "col", textContent: c })))] : [];
  const rows = grid.cells.map((cells, r) => el("tr", {},
    el("th", { scope: "row", textContent: grid.rows[r] ?? "" }),
    ...cells.map((cell) => el("td", {}, el("div", { class: "cell" },
      ...cell.filter((id) => byId.has(id)).map((id) => slotBlock(byId.get(id), byId.get(id) === active)))))));
  const vanilla = neighbours.length ? [el("tr", {}, el("th", { scope: "row", textContent: t("vanilla") }),
    el("td", { colSpan: grid.columns.length }, el("div", { class: "cell" }, ...neighbours.map(vanillaBlock))))] : [];
  return el("table", { class: "slotgrid" }, ...head, ...rows, ...vanilla);
}

// One item folder of a set: its name and the grid of its members with the set's value.
function setGroup(group) {
  const shown = group.members.map((m) => (group.own ? m : { ...m, item: group.item }));
  const active = group.own ? members().find((m) => m.id === state.member) : null;
  return el("section", { class: "setgroup" },
    el("h4", { textContent: `items/${group.item}` + (group.own ? ` (${t("this_item")})` : "") }),
    gridTable(group.grid, shown, shown.find((m) => active && m.id === active.id)));
}

// Reads the chosen set again; true if it changed.
let seenSet = null;
export async function loadSet() {
  if (!state.set) {
    state.itemSet = null;
    seenSet = null;
    return false;
  }
  const [axis, value] = state.set.split("=");
  const data = await api("GET", "/api/set?" + query({ axis, value }));
  const text = JSON.stringify(data);
  if (text === seenSet) return false;
  seenSet = text;
  state.itemSet = data;
  return true;
}

export function whereTexel(target) {
  const cells = target.texels || target.cells;
  const [x, y] = cells[0];
  return cells.length > 1 ? t("where_texels", target.item, x, y, cells.length) : t("where_texel", target.item, x, y);
}

canvas.addEventListener("click", (e) => {
  const box = canvas.getBoundingClientRect();
  const x = Math.min(SIZE - 1, Math.floor((e.clientX - box.left) / box.width * SIZE));
  const y = Math.min(SIZE - 1, Math.floor((e.clientY - box.top) / box.height * SIZE));
  const p = state.pending;
  if (e.shiftKey && p && p.kind === "texel" && p.item === state.member) {
    if (!p.cells.some(([a, b]) => a === x && b === y) && p.cells.length < 20) p.cells.push([x, y]);
    $("notewhere").textContent = whereTexel(p);
  } else {
    const pending = { kind: "texel", item: state.member, cells: [[x, y]] };
    openNoteBox(pending, whereTexel(pending), e);
  }
  renderIcon();
});
$("icongrid").addEventListener("click", () => { state.iconGrid = !state.iconGrid; renderIcon(); });
for (const [id, other] of [["down", "across"], ["across", "down"]]) {
  $(id).addEventListener("change", (e) => {
    if (e.target.value === state.item.grid[other]) state[other] = state.item.grid[id];   // picking the other's axis swaps them
    state[id] = e.target.value;
    loadItem().then(renderIcon).catch((err) => setStatus(err.message));
  });
}
$("set").addEventListener("change", (e) => {
  state.set = e.target.value;
  loadSet().then(renderIcon).catch((err) => setStatus(err.message));
});
$("iconlight").addEventListener("click", () => { state.iconLight = !state.iconLight; renderIcon(); });
