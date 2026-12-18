// The texture tab: the block's textures flat, one at a time large, texel by texel, with the sketch tools of a
// flat texture (core/flatpaint.js: note, select, paint, erase), which need no WebGL. Beside it the chosen texture
// tiled three by three, as a wall of the block shows it, and every texture of the block to pick one. A click on a
// texel writes a note on it; the paint goes with the note as a sketch, as on an item's sprite.

import { state } from "../core/state.js";
import { t } from "../core/i18n.js";
import { $, el, api, setStatus } from "../core/helpers.js";
import { openNoteBox } from "../core/notebox.js";
import { flatPaint } from "../core/flatpaint.js";

const SIZE = 16;                       // texels along a texture's side
const TILES = 3;                       // the tiled preview: three by three blocks
Object.assign(state, { face: "", faceGrid: true });   // the texture shown large (its name), the texel grid on it

const canvas = $("facecanvas");
const images = new Map();              // a texture's url -> its image, once loaded

const textures = () => (state.block && state.block.textures || []).filter((x) => x.stamp !== null);
const urlOf = (x) => `/textures/${x.name}.png?v=${x.stamp}`;
const shown = () => textures().find((x) => x.name === state.face) || textures()[0];

function image(url) {
  if (!images.has(url)) {
    const img = new Image();
    img.onload = renderFaces;
    img.src = url;
    images.set(url, img);
  }
  return images.get(url);
}

// The shown texture's colour at a texel, RRGGBB, or null where it is transparent (the painter's colour pick).
const sampler = document.createElement("canvas");
sampler.width = sampler.height = SIZE;
function sample(x, y) {
  const tex = shown();
  const img = tex && image(urlOf(tex));
  if (!img || !img.complete) return null;
  const ctx = sampler.getContext("2d", { willReadFrequently: true });
  ctx.clearRect(0, 0, SIZE, SIZE);
  ctx.drawImage(img, 0, 0);
  const [r, g, b, a] = ctx.getImageData(x, y, 1, 1).data;
  return a ? [r, g, b].map((v) => v.toString(16).padStart(2, "0")).join("") : null;
}

const painter = flatPaint({
  canvas, size: SIZE, host: $("facestage"), sample,
  onNote(cells, paint, e) {
    const pending = { kind: "texel", item: shown().name, cells, paint };
    openNoteBox(pending, whereTexel(pending), e);
    drawFace();
  },
  onChange: () => drawFace(),
});
painter.load();
state.palettes = [];                   // the card's ramps with their colours (/api/palettes), the texture's own
api("GET", "/api/palettes").then((found) => { state.palettes = found; renderFaces(); }).catch((err) => setStatus(err.message));
let painted = "";                      // the texture the painter's sketch is on

// What a note on texels sends: the texture, the texels and the paint laid on them (the painter's whole sketch
// when the note was written with a click), which leaves the painter then.
export function texelTarget(p) {
  const all = painter.take();
  const paint = p.paint && p.paint.length ? p.paint : all;
  return { kind: "texel", item: p.item, texels: p.cells, ...(paint.length ? { paint } : {}) };
}

export function whereTexel(target) {
  const cells = target.texels || target.cells;
  const [x, y] = cells[0];
  const tex = textures().find((x_) => x_.name === target.item);
  const faces = tex ? tex.faces.map((f) => t("face_" + f)).join(", ") : "";
  return cells.length > 1 ? t("where_texels", target.item, faces, x, y, cells.length) : t("where_texel", target.item, faces, x, y);
}

function marked() {
  const p = state.pending;
  if (p && p.kind === "texel") return p.item === state.face ? p.cells : [];
  const target = shownTarget();
  return target ? target.texels : [];
}
function shownTarget() {
  const target = state.shownNote && state.shownNote.target;
  return target && target.kind === "texel" && target.item === state.face ? target : null;
}

// Show a note's texture (restore of a note on texels).
export function showFace(name) {
  state.face = name;
  renderFaces();
}

export function renderFaces() {
  const all = textures();
  $("noface").hidden = all.length > 0;
  $("facearea").hidden = all.length === 0;
  if (!all.length) return;
  const tex = shown();
  state.face = tex.name;
  if (tex.name !== painted) {
    painted = tex.name;
    painter.reset();
  }
  painter.setRamps(ramps());
  $("facegrid").setAttribute("aria-pressed", String(state.faceGrid));
  $("facecaption").textContent = t("face_caption", `${tex.name}.png`, tex.faces.map((f) => t("face_" + f)).join(", "));
  $("faceall").replaceChildren(...all.map((x) => {
    const b = el("button", { type: "button", class: "facechoice" + (x.name === tex.name ? " active" : ""),
      title: x.faces.map((f) => t("face_" + f)).join(", ") },
    el("img", { src: urlOf(x), alt: "", width: SIZE * 4, height: SIZE * 4 }), el("span", { textContent: x.name }));
    b.addEventListener("click", () => showFace(x.name));
    return b;
  }));
  drawFace();
}

// The card's ramps, by colour role first (label "role: ramp"), for the painter's palette.
function ramps() {
  const card = (state.block && state.block.card) || {};
  return Object.entries(card.roles || {}).map(([role, ramp]) => ({ name: ramp, label: `${role}: ${ramp}`,
    colours: ((state.palettes || []).find((r) => r.name === ramp) || {}).colours || [] })).filter((r) => r.colours.length);
}

function checker(ctx, w, h, cell) {
  for (let y = 0; y < h / cell; y++) {
    for (let x = 0; x < w / cell; x++) {
      ctx.fillStyle = (x + y) % 2 ? "#d9d9d9" : "#efefef";
      ctx.fillRect(x * cell, y * cell, cell, cell);
    }
  }
}

// The big texture (a checker where it is transparent), the painter's sketch, the texel grid and the texels a note
// marks; then the tiled preview.
function drawFace() {
  const tex = shown();
  if (!tex) return;
  const img = image(urlOf(tex));
  const ctx = canvas.getContext("2d");
  const cell = canvas.width / SIZE;
  ctx.imageSmoothingEnabled = false;
  checker(ctx, canvas.width, canvas.height, cell / 2);
  if (img.complete && img.naturalWidth) ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
  painter.draw(ctx, cell, (shownTarget() || {}).paint || []);
  if (state.faceGrid) {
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
  ctx.strokeStyle = "#fff";
  for (const [x, y] of marked()) ctx.strokeRect(x * cell + 1.5, y * cell + 1.5, cell - 3, cell - 3);
  drawTiled(img);
}

// The texture three by three with the sketch on every copy: how the change reads on a wall of the block. The copy
// is drawn at four times the tile's size and averaged down, so the selection's outline all but vanishes.
const DETAIL = 4;
function drawTiled(img) {
  const tiled = $("facetiled");
  const ctx = tiled.getContext("2d");
  const side = tiled.width / TILES;
  const one = document.createElement("canvas");
  one.width = one.height = side * DETAIL;
  const octx = one.getContext("2d");
  const cell = one.width / SIZE;
  octx.imageSmoothingEnabled = false;
  checker(octx, one.width, one.height, cell / 2);
  if (img.complete && img.naturalWidth) octx.drawImage(img, 0, 0, one.width, one.height);
  painter.draw(octx, cell, (shownTarget() || {}).paint || []);
  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = "high";
  for (let y = 0; y < TILES; y++) for (let x = 0; x < TILES; x++) ctx.drawImage(one, x * side, y * side, side, side);
}

canvas.addEventListener("click", (e) => {
  const tex = shown();
  if (!tex) return;
  const box = canvas.getBoundingClientRect();
  const x = Math.min(SIZE - 1, Math.floor((e.clientX - box.left) / box.width * SIZE));
  const y = Math.min(SIZE - 1, Math.floor((e.clientY - box.top) / box.height * SIZE));
  const p = state.pending;
  if (e.shiftKey && p && p.kind === "texel" && p.item === tex.name) {
    if (!p.cells.some(([a, b]) => a === x && b === y)) p.cells.push([x, y]);
    $("notewhere").textContent = whereTexel(p);
  } else {
    const pending = { kind: "texel", item: tex.name, cells: [[x, y]] };
    openNoteBox(pending, whereTexel(pending), e);
  }
  drawFace();
});
$("facegrid").addEventListener("click", () => { state.faceGrid = !state.faceGrid; drawFace(); });
