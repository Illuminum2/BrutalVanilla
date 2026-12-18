// The icon tab: the chosen member's sprite large, texel by texel, with the sketch tools of a flat texture
// (core/flatpaint.js: note, select, paint, erase), and every member in an inventory slot at the game's size and
// twice that, captioned with its id and its ramps as swatches. The slots lie in the family's grid by two axes
// the reviewer picks, with the vanilla neighbours below (vanilla's own sprites, read from the game's jar on this
// computer, vanilla.py); or, with a set picked, every member with one axis value from every item folder, folder
// by folder. A member that retextures a vanilla item shows vanilla's sprite beside it. A click on a texel writes
// a note on it; only this item's own members take notes, with the paint laid on them as a sketch.

import { state } from "../core/state.js";
import { t } from "../core/i18n.js";
import { $, el, api, query, setStatus } from "../core/helpers.js";
import { openNoteBox } from "../core/notebox.js";
import { flatPaint } from "../core/flatpaint.js";
import { members, spriteUrl, selectMember, loadItem } from "./members.js";

const SIZE = 16;                       // texels along a sprite's side
const SLOT = "#8b8b8b";                // the grey of an inventory slot
const LIGHT = "#c6c6c6";               // the grey of the inventory around the slots
Object.assign(state, {
  iconGrid: true, iconLight: false,
  iconVanilla: false,                                           // vanilla's original drawn large in place of the member
  set: new URLSearchParams(location.search).get("set") || "",   // "<axis>=<value>" (review --set), "" for none
  itemSet: null,                                                // /api/set of state.set
});

const canvas = $("iconcanvas");
const images = new Map();              // a sprite's url -> its image, once loaded
const vanillaUrl = (id) => `/sprites/minecraft/${id}.png`;

function image(url) {
  if (!images.has(url)) {
    const img = new Image();
    img.onload = renderIcon;
    img.src = url;
    images.set(url, img);
  }
  return images.get(url);
}

// The chosen member's colour at a texel, RRGGBB, or null where it is transparent (the painter's colour pick).
const sampler = document.createElement("canvas");
sampler.width = sampler.height = SIZE;
function sample(x, y) {
  const member = members().find((m) => m.id === state.member);
  const img = member && image(spriteUrl(member));
  if (!img || !img.complete) return null;
  const ctx = sampler.getContext("2d", { willReadFrequently: true });
  ctx.clearRect(0, 0, SIZE, SIZE);
  ctx.drawImage(img, 0, 0);
  const [r, g, b, a] = ctx.getImageData(x, y, 1, 1).data;
  return a ? [r, g, b].map((v) => v.toString(16).padStart(2, "0")).join("") : null;
}

const painter = flatPaint({
  canvas, size: SIZE, host: $("iconstage"), sample,
  onNote(cells, paint, e) {
    const pending = { kind: "texel", item: state.member, cells, paint };
    openNoteBox(pending, whereTexel(pending), e);
    drawSprite();
  },
  onChange: () => drawSprite(),
});
painter.load();
let painted = "";                      // the member the painter's sketch is on

// The target of a note on texels: with the paint the reviewer laid on them, which leaves the painter then.
export function texelTarget(p) {
  const paint = p.paint && p.paint.length ? p.paint : [];
  if (paint.length) painter.take();
  return { kind: "texel", item: p.item, texels: p.cells, ...(paint.length ? { paint } : {}) };
}

// The texels a note or the open note box marks on the chosen member's sprite.
function marked() {
  const p = state.pending;
  if (p && p.kind === "texel") return p.item === state.member ? p.cells : [];
  const target = shownTarget();
  return target ? target.texels : [];
}
function shownTarget() {
  const target = state.shownNote && state.shownNote.target;
  return target && target.kind === "texel" && target.item === state.member ? target : null;
}

export function renderIcon() {
  const built = members().filter((m) => m.stamp !== null);
  $("noicon").hidden = built.length > 0;
  $("iconarea").hidden = built.length === 0;
  $("icongrid").setAttribute("aria-pressed", String(state.iconGrid));
  $("iconlight").setAttribute("aria-pressed", String(state.iconLight));
  $("iconvanilla").setAttribute("aria-pressed", String(state.iconVanilla));
  const member = shownMember();
  if (member && member.id !== painted) {
    painted = member.id;
    painter.reset();
  }
  if (member) painter.setRamps(ownRamps(member));
  $("iconvanilla").hidden = !(member && member.vanilla && state.item.vanilla);
  drawSprite();
  $("iconcaption").replaceChildren(...(member ? bigCaption(member, showsOriginal(member)) : []));
  fillPicks();
  const set = state.set && state.itemSet;
  $("nojar").hidden = Boolean(state.item.vanilla) || !(state.item.neighbours.length || members().some((m) => m.vanilla));
  $("slots").replaceChildren(...(set ? state.itemSet.groups.map(setGroup)
    : [gridTable(state.item.grid, members(), member, state.item.neighbours)]));
}

const shownMember = () => {
  const built = members().filter((m) => m.stamp !== null);
  return built.find((m) => m.id === state.member) || built[0];
};
const showsOriginal = (member) => Boolean(member && member.vanilla && state.item.vanilla && state.iconVanilla);

// The big sprite: the chosen member's (or vanilla's original), the painter's sketch, the texel grid and the
// texels a note marks.
function drawSprite() {
  const member = state.item && shownMember();
  const original = showsOriginal(member);
  const ctx = canvas.getContext("2d");
  const cell = canvas.width / SIZE;
  ctx.imageSmoothingEnabled = false;
  ctx.fillStyle = state.iconLight ? LIGHT : SLOT;
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  const big = member && image(original ? vanillaUrl(member.id) : spriteUrl(member));
  if (big && big.complete && big.naturalWidth) ctx.drawImage(big, 0, 0, canvas.width, canvas.height);
  if (!original) painter.draw(ctx, cell, (shownTarget() || {}).paint || []);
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
}

// The member's own ramps, its roles' first, for the painter's palette.
function ownRamps(member) {
  const seen = new Map();
  for (const r of member.ramps) if (!seen.has(r.ramp)) seen.set(r.ramp, { name: r.ramp, label: `${r.role}: ${r.ramp}`, colours: r.colours });
  return [...seen.values()];
}

// Under the big sprite: the member at the game's size, twice and three times that, and vanilla's original
// beside it if it retextures one.
function bigCaption(member, original) {
  const img = (url, scale) => el("img", { src: url, alt: "", width: SIZE * scale, height: SIZE * scale });
  const pair = (url) => el("span", { class: "slotpair" }, slot(1, img(url, 1)), slot(2, img(url, 2)), slot(3, img(url, 3)));
  const parts = [el("figure", { class: "iconfig" }, pair(spriteUrl(member)),
    el("figcaption", { textContent: member.id + (original ? " · " + t("vanilla_shown") : "") }))];
  if (member.vanilla && state.item.vanilla) {
    parts.push(el("figure", { class: "iconfig vanilla" }, pair(vanillaUrl(member.id)),
      el("figcaption", { textContent: t("vanilla_original", member.id) })));
  }
  return parts;
}

// The pickers: the axes down and across (a family with two axes or more) and the set across folders.
function fillPicks() {
  const axes = Object.keys(state.item.axes);
  const grid = state.item.grid;
  for (const [id, chosen] of [["down", grid.down], ["across", grid.across]]) {
    $(id).replaceChildren(...axes.map((a) => new Option(a, a, false, a === chosen)));
    $(id + "pick").hidden = axes.length < 2 || Boolean(state.set);
  }
  // the sets by axis, this item's own axes first, each axis's values in order
  const own = new Set(axes);
  const sets = Object.entries(state.item.sets).sort(([a], [b]) => (own.has(b) - own.has(a)) || a.localeCompare(b));
  $("set").replaceChildren(new Option(t("set_none"), "", false, !state.set),
    ...sets.map(([axis, values]) => {
      const group = document.createElement("optgroup");
      group.label = axis;
      group.append(...[...values].sort().map((v) => new Option(v, `${axis}=${v}`, false, `${axis}=${v}` === state.set)));
      return group;
    }));
  $("setpick").hidden = sets.length === 0;
}

const swatches = (colours, title = "") => el("span", { class: "ramp", title },
  ...colours.map((c) => el("span", { class: "rampstep", style: `background: #${c}` })));

function slot(scale, content) {
  return el("span", { class: "slot", style: `--scale: ${scale}` }, content);
}

// A member's slots and caption: a button that shows it large, or, for another item's member, a block only. The
// caption is its id and its ramps as swatches (role and ramp on hover); the values are the grid's row and column.
function slotBlock(m, active) {
  const img = (scale) => el("img", { src: spriteUrl(m), alt: m.id, width: SIZE * scale, height: SIZE * scale });
  const built = m.stamp !== null;
  const values = Object.entries(m.values).map(([axis, value]) => `${axis}: ${value}`).join(", ");
  const parts = [
    el("span", { class: "slotpair" }, slot(1, built ? img(1) : ""), slot(2, built ? img(2) : "")),
    el("span", { class: "slotcaption" },
      el("span", { class: "slotname", textContent: m.id }),
      el("span", { class: "captionline" }, ...m.ramps.map((r) => swatches(r.colours, `${r.role}: ${r.ramp}`)),
        ...(m.vanilla ? [el("span", { class: "tag", textContent: t("retexture"), title: t("retexture_title", m.id) })] : []))),
  ];
  const title = [values, ...m.ramps.map((r) => `${r.role}: ${r.ramp}`)].filter(Boolean).join("\n");
  if (m.item) return el("div", { class: "slotrow other", title: t("other_item", m.item) + "\n" + title }, ...parts);
  const row = el("button", { type: "button", class: "slotrow" + (active ? " active" : ""), disabled: !built, title }, ...parts);
  row.addEventListener("click", () => selectMember(m.id).then(renderIcon));
  return row;
}

// A vanilla neighbour: vanilla's own sprite where the game's jar is on this computer (never in the repository),
// its name and the swatches of its anchor ramp.
function vanillaBlock(n) {
  const img = (scale) => el("img", { src: vanillaUrl(n.id), alt: n.id, width: SIZE * scale, height: SIZE * scale });
  const missing = () => el("span", { class: "placeholder", textContent: "?", title: t(state.item.vanilla ? "no_vanilla_sprite" : "no_jar_short") });
  return el("div", { class: "slotrow vanilla", title: n.colours.length ? t("anchor_ramp") : t("no_ramp") },
    el("span", { class: "slotpair" }, slot(1, n.sprite ? img(1) : missing()), slot(2, n.sprite ? img(2) : missing())),
    el("span", { class: "slotcaption" }, el("span", { class: "slotname", textContent: n.id }),
      el("span", { class: "captionline" }, swatches(n.colours, n.colours.length ? t("anchor_ramp") : t("no_ramp")),
        el("span", { class: "tag", textContent: t("vanilla") }))));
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
    if (!p.cells.some(([a, b]) => a === x && b === y)) p.cells.push([x, y]);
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
$("iconvanilla").addEventListener("click", () => { state.iconVanilla = !state.iconVanilla; renderIcon(); });
