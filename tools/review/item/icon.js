// The icon tab: the chosen member's sprite large, texel by texel, and every member in an inventory slot at the
// game's size and twice that. A click on a texel writes a note on it.

import { state } from "../core/state.js";
import { t } from "../core/i18n.js";
import { $, el } from "../core/helpers.js";
import { openNoteBox } from "../core/notebox.js";
import { members, spriteUrl, selectMember } from "./members.js";

const SIZE = 16;                       // texels along a sprite's side
const SLOT = "#8b8b8b";                // the grey of an inventory slot
const LIGHT = "#c6c6c6";               // the grey of the inventory around the slots
Object.assign(state, { iconGrid: true, iconLight: false });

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
  $("slots").replaceChildren(...built.map((m) => {
    const slot = (scale) => el("span", { class: "slot", style: `--scale: ${scale}` },
      el("img", { src: spriteUrl(m), alt: m.id, width: SIZE * scale, height: SIZE * scale }));
    const row = el("button", { type: "button", class: "slotrow" + (m === member ? " active" : "") },
      slot(1), slot(2), el("span", { class: "slotname", textContent: m.id }));
    row.addEventListener("click", () => selectMember(m.id).then(renderIcon));
    return row;
  }));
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
$("iconlight").addEventListener("click", () => { state.iconLight = !state.iconLight; renderIcon(); });
