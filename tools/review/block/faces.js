// The texture tab: the block in 3D, drawn on a 2D canvas so it needs no WebGL, each visible face its texture under
// an affine transform; drag to turn it. The texture sheet (every texture of the block flat, side by side) is a
// toggle. Both show one sketch with the tools of a flat texture (core/flatpaint.js: note, select, paint, erase):
// the painter works in one row of the block's textures, STRIDE texels apart, and a pointer on a face or a tile
// finds its texel. Beside it the chosen texture tiled three by three, as a wall of the block shows it. A click on
// a texel writes a note on it; the paint on that texture goes with the note as a sketch, as on an item's sprite.

import { state } from "../core/state.js";
import { t } from "../core/i18n.js";
import { $, el, api, setStatus } from "../core/helpers.js";
import { openNoteBox } from "../core/notebox.js";
import { flatPaint } from "../core/flatpaint.js";

const SIZE = 16;                       // texels along a texture's side
const STRIDE = SIZE + 2;               // texture i's texels start at x = i * STRIDE in the painter's row
const TILE = 512;                      // a texture drawn with its sketch, in pixels, before it goes on a face
const CELL = TILE / SIZE;
const TILES = 3;                       // the tiled preview: three by three blocks
const VIEW = [640, 560];               // the 3D view's canvas
const SHEET_GAP = 24;
const LABEL = 48;                      // the sheet's line for each texture's name under it
const FLAT_ONLY = ["cross"];           // kinds drawn as the sheet only (their planes cross each other)
Object.assign(state, { face: "", faceGrid: true, faceSheet: false, faceYaw: -30, facePitch: 28 });

const canvas = $("facecanvas");
const images = new Map();              // a texture's url -> its image, once loaded
const tiles = new Map();               // a texture's name -> its canvas: the texture, the sketch, grid and marks

const textures = () => (state.block && state.block.textures || []).filter((x) => x.stamp !== null);
const urlOf = (x) => `/textures/${x.name}.png?v=${x.stamp}`;
const kind = () => (state.block && state.block.card && state.block.card.model) || "";
const flatOnly = () => FLAT_ONLY.includes(kind()) || !(state.block && state.block.size);
const sheetShown = () => state.faceSheet || flatOnly();

function image(url) {
  if (!images.has(url)) {
    const img = new Image();
    img.onload = () => draw();
    img.src = url;
    images.set(url, img);
  }
  return images.get(url);
}

// A texel of the painter's row <-> texture i's texel.
const toRow = (i, x, y) => [i * STRIDE + x, y];
const fromRow = (x, y) => ({ i: Math.floor(x / STRIDE), x: x % STRIDE, y });
const inTexture = (i) => (p) => Math.floor(p.x / STRIDE) === i;

// A texture's colour at a texel, RRGGBB, or null where it is transparent (the painter's colour pick).
const sampler = document.createElement("canvas");
sampler.width = sampler.height = SIZE;
function sample(rx, ry) {
  const { i, x, y } = fromRow(rx, ry);
  const tex = textures()[i];
  const img = tex && image(urlOf(tex));
  if (!img || !img.complete) return null;
  const ctx = sampler.getContext("2d", { willReadFrequently: true });
  ctx.clearRect(0, 0, SIZE, SIZE);
  ctx.drawImage(img, 0, 0);
  const [r, g, b, a] = ctx.getImageData(x, y, 1, 1).data;
  return a ? [r, g, b].map((v) => v.toString(16).padStart(2, "0")).join("") : null;
}

// --- where a pointer is: a face of the block or a tile of the sheet ----------------------------------------

let hold = null;                       // while a drag paints or selects: {i, cell} of its texture and last texel

function cellAt(e) {
  const box = canvas.getBoundingClientRect();
  const px = (e.clientX - box.left) * canvas.width / box.width;
  const py = (e.clientY - box.top) * canvas.height / box.height;
  if (e.type === "pointerdown") hold = null;
  const hit = sheetShown() ? sheetHit(px, py, hold && hold.i) : blockHit(px, py, hold && hold.i);
  if (!hit) return hold ? hold.cell : null;                // a drag off its texture keeps its last texel
  const cell = toRow(hit.i, hit.x, hit.y);
  if (e.type === "pointerdown") {
    hold = { i: hit.i, cell };
    showTiled(hit.i);
  } else if (hold) {
    hold.cell = cell;
  }
  return cell;
}

const painter = flatPaint({
  canvas, size: SIZE, host: $("facestage"), sample, cellAt,
  onNote(cells, paint, e) {
    const byTexture = new Map();       // the texels may span textures: the note goes on the one with most
    for (const [x, y] of cells) {
      const c = fromRow(x, y);
      byTexture.set(c.i, [...(byTexture.get(c.i) || []), [c.x, c.y]]);
    }
    const [i, local] = [...byTexture].sort((a, b) => b[1].length - a[1].length)[0];
    const pending = { kind: "texel", item: textures()[i].name, cells: local, paint: paint.filter(inTexture(i)) };
    openNoteBox(pending, whereTexel(pending), e);
    draw();
  },
  onChange: () => draw(),
});
painter.load();
state.palettes = [];                   // the card's ramps with their colours (/api/palettes), the texture's own
api("GET", "/api/palettes").then((found) => { state.palettes = found; renderFaces(); }).catch((err) => setStatus(err.message));
let painted = "";                      // the textures the painter's sketch is on

const local = (p) => ({ x: p.x % STRIDE, y: p.y, colour: p.colour, ramp: p.ramp, step: p.step });

// What a note on texels sends: the texture, the texels and the paint laid on that texture (all of it when the note
// was written with a click), which leaves the painter then. The paint comes in the painter's row, the texels not.
export function texelTarget(p) {
  const i = textures().findIndex((x) => x.name === p.item);
  const taken = i < 0 ? [] : painter.take(inTexture(i)).map(local);
  const paint = p.paint && p.paint.length ? p.paint.map(local) : taken;
  return { kind: "texel", item: p.item, texels: p.cells, ...(paint.length ? { paint } : {}) };
}

export function whereTexel(target) {
  const cells = target.texels || target.cells;
  const [x, y] = cells[0];
  const tex = textures().find((x_) => x_.name === target.item);
  const faces = tex ? tex.faces.map((f) => t("face_" + f)).join(", ") : "";
  return cells.length > 1 ? t("where_texels", target.item, faces, x, y, cells.length) : t("where_texel", target.item, faces, x, y);
}

function marked(name) {
  const p = state.pending;
  if (p && p.kind === "texel") return p.item === name ? p.cells : [];
  const target = shownTarget(name);
  return target ? target.texels : [];
}
function shownTarget(name) {
  const target = state.shownNote && state.shownNote.target;
  return target && target.kind === "texel" && target.item === name ? target : null;
}

// --- the block's faces ---------------------------------------------------------------------------------------

// Each face of the box (w, h, d texels, centred): the corner where its texture's top left lies, the directions of
// the texture's x and y across it, its normal and the texels it shows (u0, v0, u1, v1); a layer's sides show the
// texture's bottom rows, as the game's carpet does.
function boxFaces() {
  const [w, h, d] = state.block.size;
  const [x0, x1, y0, y1, z0, z1] = [-w / 2, w / 2, -h / 2, h / 2, -d / 2, d / 2];
  const side = (a) => [0, SIZE - h, a, SIZE];
  return [
    { face: "up", o: [x0, y1, z0], u: [w, 0, 0], v: [0, 0, d], n: [0, 1, 0], uv: [0, 0, w, d] },
    { face: "down", o: [x0, y0, z1], u: [w, 0, 0], v: [0, 0, -d], n: [0, -1, 0], uv: [0, 0, w, d] },
    { face: "north", o: [x1, y1, z0], u: [-w, 0, 0], v: [0, -h, 0], n: [0, 0, -1], uv: side(w) },
    { face: "south", o: [x0, y1, z1], u: [w, 0, 0], v: [0, -h, 0], n: [0, 0, 1], uv: side(w) },
    { face: "east", o: [x1, y1, z1], u: [0, 0, -d], v: [0, -h, 0], n: [1, 0, 0], uv: side(d) },
    { face: "west", o: [x0, y1, z0], u: [0, 0, d], v: [0, -h, 0], n: [-1, 0, 0], uv: side(d) },
  ];
}

// The faces as the view shows them: screen corner and directions, whether it faces the viewer, its texture.
function projected() {
  const all = textures();
  const [cy, sy] = [Math.cos(state.faceYaw * Math.PI / 180), Math.sin(state.faceYaw * Math.PI / 180)];
  const [cp, sp] = [Math.cos(state.facePitch * Math.PI / 180), Math.sin(state.facePitch * Math.PI / 180)];
  const turn = ([x, y, z]) => {
    const [x1, z1] = [cy * x + sy * z, -sy * x + cy * z];     // the yaw about y, then the pitch about x
    return [x1, cp * y - sp * z1, sp * y + cp * z1];
  };
  const scale = Math.min(canvas.width, canvas.height) * 0.47 / (SIZE / 2 * Math.sqrt(3));
  const screen = (p, at) => { const [x, y] = turn(p); return at ? [canvas.width / 2 + scale * x, canvas.height / 2 - scale * y] : [scale * x, -scale * y]; };
  return boxFaces().map((f) => {
    const i = all.findIndex((x) => x.faces.includes(f.face));
    return { ...f, i, front: turn(f.n)[2] > 1e-6, O: screen(f.o, true), U: screen(f.u), V: screen(f.v) };
  }).filter((f) => f.i >= 0);
}

function blockHit(px, py, only) {
  for (const f of projected()) {
    if (!f.front || (only !== null && only !== undefined && f.i !== only)) continue;
    const [dx, dy] = [px - f.O[0], py - f.O[1]];
    const det = f.U[0] * f.V[1] - f.V[0] * f.U[1];
    if (Math.abs(det) < 1e-6) continue;
    const s = (dx * f.V[1] - f.V[0] * dy) / det, r = (f.U[0] * dy - f.U[1] * dx) / det;
    if (s < 0 || s > 1 || r < 0 || r > 1) continue;
    const [u0, v0, u1, v1] = f.uv;
    const x = Math.min(u1 - 1, Math.floor(u0 + s * (u1 - u0))), y = Math.min(v1 - 1, Math.floor(v0 + r * (v1 - v0)));
    return { i: f.i, x, y };
  }
  return null;
}

// --- the sheet ------------------------------------------------------------------------------------------------

function sheetSide() {
  const n = textures().length || 1;
  return Math.min(TILE, Math.floor((900 - (n - 1) * SHEET_GAP) / n / SIZE) * SIZE);
}

function sheetHit(px, py, only) {
  const side = sheetSide();
  let i = Math.floor(px / (side + SHEET_GAP));
  let x = Math.floor((px - i * (side + SHEET_GAP)) / side * SIZE), y = Math.floor(py / side * SIZE);
  if (only !== null && only !== undefined) {                       // a drag stays on its texture
    if (i !== only) x = i < only ? 0 : SIZE - 1;
    i = only;
  }
  if (i < 0 || i >= textures().length || x < 0 || x >= SIZE || y < 0 || y >= SIZE) {
    if (only === null || only === undefined) return null;
    return { i, x: Math.max(0, Math.min(SIZE - 1, x)), y: Math.max(0, Math.min(SIZE - 1, y)) };
  }
  return { i, x, y };
}

// --- drawing --------------------------------------------------------------------------------------------------

function checker(ctx, w, h, cell) {
  for (let y = 0; y < h / cell; y++) {
    for (let x = 0; x < w / cell; x++) {
      ctx.fillStyle = (x + y) % 2 ? "#d9d9d9" : "#efefef";
      ctx.fillRect(x * cell, y * cell, cell, cell);
    }
  }
}

// Texture i large with a saved note's paint, the painter's sketch, the texel grid and the texels a note marks.
function tile(i) {
  const tex = textures()[i];
  if (!tiles.has(tex.name)) {
    const c = document.createElement("canvas");
    c.width = c.height = TILE;
    tiles.set(tex.name, c);
  }
  const c = tiles.get(tex.name);
  const ctx = c.getContext("2d");
  const img = image(urlOf(tex));
  ctx.imageSmoothingEnabled = false;
  checker(ctx, TILE, TILE, CELL / 2);
  if (img.complete && img.naturalWidth) ctx.drawImage(img, 0, 0, TILE, TILE);
  ctx.save();
  ctx.translate(-i * STRIDE * CELL, 0);
  const shown = ((shownTarget(tex.name) || {}).paint || []).map((p) => ({ ...p, x: p.x + i * STRIDE }));
  painter.draw(ctx, CELL, shown);
  ctx.restore();
  if (state.faceGrid) {
    ctx.strokeStyle = "rgba(0, 0, 0, 0.22)";
    ctx.lineWidth = 2;
    ctx.beginPath();
    for (let k = 1; k < SIZE; k++) {
      ctx.moveTo(k * CELL, 0); ctx.lineTo(k * CELL, TILE);
      ctx.moveTo(0, k * CELL); ctx.lineTo(TILE, k * CELL);
    }
    ctx.stroke();
  }
  ctx.lineWidth = 4;
  ctx.strokeStyle = "#fff";
  for (const [x, y] of marked(tex.name)) ctx.strokeRect(x * CELL + 2, y * CELL + 2, CELL - 4, CELL - 4);
  return c;
}

function draw() {
  const all = textures();
  if (!all.length || $("facepane").hidden) return;
  const drawn = all.map((_, i) => tile(i));
  const ctx = canvas.getContext("2d");
  ctx.setTransform(1, 0, 0, 1, 0, 0);
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  ctx.imageSmoothingEnabled = false;
  if (sheetShown()) {
    const side = sheetSide();
    const shrink = canvas.width / (canvas.getBoundingClientRect().width || canvas.width);   // 14 px as shown
    ctx.font = `600 ${Math.min(LABEL - 12, Math.round(14 * shrink))}px system-ui, sans-serif`;
    ctx.fillStyle = getComputedStyle(canvas).color;
    all.forEach((tex, i) => {
      const x = i * (side + SHEET_GAP);
      ctx.drawImage(drawn[i], x, 0, side, side);
      ctx.fillText(`${tex.name} · ${tex.faces.map((f) => t("face_" + f)).join(", ")}`, x, side + LABEL - 14, side);
    });
  } else {
    // the faces turned away first: they show through a cutout texture's holes and fill the seams between faces
    for (const f of projected().sort((a, b) => a.front - b.front)) {
      const [u0, v0, u1, v1] = f.uv;
      const [du, dv] = [u1 - u0, v1 - v0];
      ctx.setTransform(f.U[0] / (CELL * du), f.U[1] / (CELL * du), f.V[0] / (CELL * dv), f.V[1] / (CELL * dv),
        f.O[0] - u0 / du * f.U[0] - v0 / dv * f.V[0], f.O[1] - u0 / du * f.U[1] - v0 / dv * f.V[1]);
      ctx.drawImage(drawn[f.i], u0 * CELL, v0 * CELL, du * CELL, dv * CELL, u0 * CELL, v0 * CELL, du * CELL, dv * CELL);
    }
    ctx.setTransform(1, 0, 0, 1, 0, 0);
  }
  drawTiled();
}

// The chosen texture three by three with the sketch on every copy: how the change reads on a wall of the block.
// Drawn from the large tile and averaged down, so the selection's outline all but vanishes.
function drawTiled() {
  const i = Math.max(0, textures().findIndex((x) => x.name === state.face));
  const one = tiles.get(textures()[i].name);
  const tiled = $("facetiled");
  const ctx = tiled.getContext("2d");
  const side = tiled.width / TILES;
  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = "high";
  for (let y = 0; y < TILES; y++) for (let x = 0; x < TILES; x++) ctx.drawImage(one, x * side, y * side, side, side);
}

function showTiled(i) {
  const name = textures()[i].name;
  if (name === state.face) return;
  state.face = name;
  renderChoices();
}

// --- the tab ----------------------------------------------------------------------------------------------------

// Show a note's texture (restore of a note on texels): the block turned so a face with it looks at the viewer.
export function showFace(name) {
  state.face = name;
  const tex = textures().find((x) => x.name === name);
  if (tex && !sheetShown() && !projected().some((f) => f.front && tex.faces.includes(f.face))) {
    const yaw = { south: -30, east: -60, north: 150, west: 120 };
    const side = tex.faces.find((f) => f in yaw);
    if (side) state.faceYaw = yaw[side];
    state.facePitch = tex.faces.includes("up") ? 35 : tex.faces.includes("down") ? -35 : 15;
  }
  renderFaces();
}

function renderChoices() {
  const all = textures();
  $("faceall").replaceChildren(...all.map((x) => {
    const b = el("button", { type: "button", class: "facechoice" + (x.name === state.face ? " active" : ""),
      title: x.faces.map((f) => t("face_" + f)).join(", ") },
    el("img", { src: urlOf(x), alt: "", width: SIZE * 4, height: SIZE * 4 }), el("span", { textContent: x.name }));
    b.addEventListener("click", () => showFace(x.name));
    return b;
  }));
}

export function renderFaces() {
  const all = textures();
  $("noface").hidden = all.length > 0;
  $("facearea").hidden = all.length === 0;
  if (!all.length) return;
  if (!all.some((x) => x.name === state.face)) state.face = all[0].name;
  const names = all.map((x) => x.name).join(",");
  if (names !== painted) {
    painted = names;
    painter.reset();
  }
  painter.setRamps(ramps());
  const sheet = sheetShown();
  const size = sheet ? [all.length * (sheetSide() + SHEET_GAP) - SHEET_GAP, sheetSide() + LABEL] : VIEW;
  if (canvas.width !== size[0] || canvas.height !== size[1]) [canvas.width, canvas.height] = size;
  canvas.style.width = `${size[0]}px`;
  $("facegrid").setAttribute("aria-pressed", String(state.faceGrid));
  $("facesheet").setAttribute("aria-pressed", String(sheet));
  $("facesheet").disabled = flatOnly();
  $("faceturns").hidden = sheet;
  $("faceflat").hidden = !flatOnly();
  $("facehint").textContent = t(sheet ? "face_sheet_hint" : "face_hint");
  renderChoices();
  draw();
}

// The card's ramps, by colour role first (label "role: ramp"), for the painter's palette.
function ramps() {
  const card = (state.block && state.block.card) || {};
  return Object.entries(card.roles || {}).map(([role, ramp]) => ({ name: ramp, label: `${role}: ${ramp}`,
    colours: ((state.palettes || []).find((r) => r.name === ramp) || {}).colours || [] })).filter((r) => r.colours.length);
}

// --- turning and notes ------------------------------------------------------------------------------------------

let turning = null;                    // {x, y, yaw, pitch} while the block is dragged round
let turned = false;                    // the last press turned the block: its click is no note
const clampPitch = (p) => Math.max(-89, Math.min(89, p));

// a press the painter left alone (the note tool, or beside the block) turns the block
canvas.addEventListener("pointerdown", (e) => {
  turned = false;
  if (e.defaultPrevented || e.button !== 0 || sheetShown()) return;
  turning = { x: e.clientX, y: e.clientY, yaw: state.faceYaw, pitch: state.facePitch };
  canvas.setPointerCapture(e.pointerId);
});
canvas.addEventListener("pointermove", (e) => {
  if (!turning) return;
  const [dx, dy] = [e.clientX - turning.x, e.clientY - turning.y];
  if (!turned && Math.hypot(dx, dy) < 4) return;
  turned = true;
  state.faceYaw = turning.yaw + dx * 0.5;
  state.facePitch = clampPitch(turning.pitch + dy * 0.5);
  draw();
});
const stopTurning = () => { turning = null; };
canvas.addEventListener("pointerup", stopTurning);
canvas.addEventListener("pointercancel", stopTurning);

canvas.addEventListener("click", (e) => {
  if (turned) { turned = false; return; }
  const cell = cellAt({ type: "pointerdown", clientX: e.clientX, clientY: e.clientY });
  hold = null;
  if (!cell) return;
  const { i, x, y } = fromRow(...cell);
  const name = textures()[i].name;
  const p = state.pending;
  if (e.shiftKey && p && p.kind === "texel" && p.item === name) {
    if (!p.cells.some(([a, b]) => a === x && b === y)) p.cells.push([x, y]);
    $("notewhere").textContent = whereTexel(p);
  } else {
    const pending = { kind: "texel", item: name, cells: [[x, y]] };
    openNoteBox(pending, whereTexel(pending), e);
  }
  draw();
});

$("facegrid").addEventListener("click", () => { state.faceGrid = !state.faceGrid; draw(); });
$("facesheet").addEventListener("click", () => { state.faceSheet = !state.faceSheet; renderFaces(); });
const turnBy = (yaw, pitch) => () => {
  state.faceYaw += yaw;
  state.facePitch = clampPitch(state.facePitch + pitch);
  draw();
};
$("faceleft").addEventListener("click", turnBy(90, 0));
$("faceright").addEventListener("click", turnBy(-90, 0));
$("faceup").addEventListener("click", turnBy(0, 30));
$("facedown").addEventListener("click", turnBy(0, -30));
