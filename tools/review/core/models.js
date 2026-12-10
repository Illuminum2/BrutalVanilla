// The model viewers of the review page, drawn in the browser by viewer.js from the scene the server computes,
// with the camera of `python tools/assets.py preview <id> --camera ...`, so a note's camera shows the agent the
// same view; the server looks up clicked points. Here: the viewers (the main model and the one beside it, and the
// two options of a choice in their dialog), their scenes and animation frames, drawing, the overlays over them (the
// axis gizmo, the front mark, the rotation rings, the notes' pins) and turning, zooming and the standard views.

import { state, pipeline, tabHas } from "./state.js";
import { t } from "./i18n.js";
import { $, el, api, query, round2, placeMarkerAt, hideMarker } from "./helpers.js";
import * as Viewer from "./viewer.js";
import { FPS, layers, layerShot, currentAnimation, turnSpan, turned } from "./animation.js";
import { choiceOpen, optionClicked } from "./choice.js";
import { openModelNote, notePoints } from "./notebox.js";
import { flashNote } from "./notes.js";
import { showSheet, sheetTab } from "./pictures.js";
import { Editor } from "./editor.js";

// --- the model viewers ---------------------------------------------------------------------------

// One viewer per shown model: the main model and the one beside it, at the same camera.
export const slots = [1, 2].map((n) => ({
  n,
  pane: $("pane" + n), stage: $("stage" + n), pins: $("pins" + n), gizmo: $("gizmo" + n), front: $("front" + n),
  rings: $("rings" + n),
  cap: $("cap" + n),
  model: () => (n === 1 ? state.model : state.compare),
  viewer: null, scene: null, frames: null, framesKey: "", fr: null,
}));

// The two options of an open choice, one viewer each in the choice's dialog (choice.js), while it is open.
export const optionSlots = [0, 1].map((i) => ({
  stage: $("optstage" + (i + 1)),
  model: () => (choiceOpen() ? state.info.choice.options[i].file : ""),
  viewer: null, scene: null, frames: null, framesKey: "",
}));

export const WEBGL = Viewer.GLViewer.supported();

function renderUrl(model) {
  return (camera, options, width, height) => "/api/render?" + query({
    yaw: camera.yaw, pitch: camera.pitch, zoom: camera.zoom, width, height,
    animation: state.animation || null, time: state.animation ? frameTime() : 0, grid: options.grid, flat: options.flat,
    ...layerShot(),
  }, model());
}

for (const slot of [...slots, ...optionSlots]) {
  slot.viewer = WEBGL ? new Viewer.GLViewer(slot.stage) : new Viewer.ImageViewer(slot.stage, renderUrl(slot.model));
  slot.viewer.onresize = WEBGL ? drawNow : requestDraw;       // a resized canvas is empty until drawn
}

// The viewers, the options' and the pipeline's extra views (pipeline.extraSlots: each a slot as these, with a
// render() that says first whether it shows); without WebGL the viewers and the options'.
export function shownSlots() {
  return WEBGL ? [...slots, ...optionSlots, ...pipeline.extraSlots] : [...slots, ...optionSlots];
}

// Scenes, textures and frames are kept per model file and its time, so switching between the main model and
// its variants is instant once each was shown.
const cache = new Map();
function cached(key, load) {
  if (!cache.has(key)) {
    const promise = load();
    promise.catch(() => cache.delete(key));
    cache.set(key, promise);
  }
  return cache.get(key);
}

let colors = null;
function readColors() {
  const s = slots[0].stage;
  colors = { plate: Viewer.cssColor(s, "--plate"), line: Viewer.cssColor(s, "--plate-line"),
    arrow: Viewer.cssColor(s, "--plate-arrow") };
}
matchMedia("(prefers-color-scheme: dark)").addEventListener("change", () => { readColors(); requestDraw(); });

function activeSlots() { return slots.filter((s) => s.model() && s.scene); }

// The scene of a slot's model, read again when the model file changed.
async function loadScene(slot) {
  const name = slot.model();
  if (!name) { slot.scene = null; return; }
  const stamp = stampOf(name);
  if (slot.scene && slot.scene.model === name && slot.scene.stamp === stamp) return;
  const { scene, image } = await cached(`scene|${name}|${stamp}`, async () => {
    const scene = await api("GET", "/api/scene?" + query({}, name));
    let image = null;
    if (scene.texture && WEBGL) {
      const r = await fetch("/api/texture?" + query({}, name));
      if (r.ok) image = await createImageBitmap(await r.blob(), { premultiplyAlpha: "none", colorSpaceConversion: "none" });
    }
    return { scene, image };
  });
  if (slot.model() !== name) return;               // another model was picked meanwhile
  slot.scene = scene;
  slot.viewer.setScene(scene, image);
  slot.framesKey = "";
  await loadFrames(slot);
}

// What /api/frames is asked for a slot's model: the chosen animation and what the row adds to it, the added
// clips `clock` seconds on. The key also follows the play data, which says what is added.
function framesRequest(slot, clock) {
  const { over, standing } = layers();
  const added = over || standing ? { over, standing, clock } : {};
  const params = query({ animation: state.animation, fps: FPS, ...added }, slot.scene.model);
  return { params, key: `${slot.scene.stamp}|${params}` + (over || standing ? `|${state.info.plays}` : "") };
}

function fetchFrames(slot, clock) {
  const { params, key } = framesRequest(slot, clock);
  return cached(`frames|${key}`, async () => {
    const f = await api("GET", "/api/frames?" + params);
    return { ...f, matrices: f.matrices.map((m) => new Float32Array(m)) };
  });
}

// The cubes' matrices per frame of the chosen animation, or none (the rest pose). keep: the frames shown stay
// until the new ones are there (the same animation, its added clips further on or changed).
export async function loadFrames(slot, keep = false) {
  const key = slot.scene ? framesRequest(slot, state.clock).key : "";
  if (key === slot.framesKey) return;
  slot.framesKey = key;
  if (!keep) slot.frames = null;
  if (slot.scene && state.animation) {
    try {
      const f = await fetchFrames(slot, state.clock);
      if (slot.framesKey !== key) return;
      slot.frames = f;
      prefetch();
    } catch {
      if (slot.framesKey === key) slot.frames = null;      // a variant without this animation stays at rest
    }
  }
  requestDraw();
}

// The frames after the next turn of a playing that turns back, asked for ahead so that the turn does not wait.
export function prefetch() {
  const a = currentAnimation(), f = slots[0].frames;
  const span = a && turnSpan(a);
  if (!span || !f || !f.period) return;
  const clock = turned(state.clock + span[1] - span[0], f.period);
  for (const slot of shownSlots()) if (slot.scene && slot.frames) fetchFrames(slot, clock).catch(() => {});
}

// A model file's time: the mob's own models, or an option of the open choice.
function stampOf(name) {
  const option = state.info.choice && state.info.choice.options.find((o) => o.file === name);
  return option ? option.stamp : state.info.stamps[name];
}

export async function loadScenes() {
  await Promise.all(shownSlots().map(loadScene));
  requestDraw();
}

// The frame of the shown time: its index into the frames, and its time, which notes and picks use. In the last
// half frame of a loop it stays on the last frame: frame 0 of these frames has the added clips one turn behind,
// until play() turns back and takes the frames with their clock moved on.
export function frameIndex(frames) {
  const count = frames.matrices.length;
  if (frames.loop !== "loop" && state.time >= frames.length) return count - 1;      // its last pose, between two frames or not
  return Math.min(Math.round(state.time * frames.fps), count - 1);
}

function frameTime() {
  const f = slots[0].frames;
  return f ? Math.round(f.times[frameIndex(f)] * 10000) / 10000 : round2(state.time);
}

// The next screen refresh, or after FALLBACK_MS where an embedded or hidden browser slows down
// requestAnimationFrame; whichever comes first.
const FALLBACK_MS = 40;
export function nextFrame(then) {
  let done = false;
  const go = () => { if (!done) { done = true; then(performance.now()); } };
  requestAnimationFrame(go);
  setTimeout(go, FALLBACK_MS);
}

let drawQueued = false;
export function requestDraw() {
  if (drawQueued) return;
  drawQueued = true;
  nextFrame(drawNow);
}

// What a tab shows: flat grey where the tab is (pipeline.tabs), else textured unless Flat grey is on.
export function flatShown() { return tabHas("flat") || state.flat; }

// How much larger the model beside is drawn than at the shown zoom: each model's camera fits that model
// alone, so the one beside gets the zoom that draws it at the main model's scale (a calf smaller than the
// adult). A note on it keeps that zoom, so the server's picture and pick are the view the reviewer saw.
export function besideScale() {
  const main = slots[0].scene, beside = slots[1].scene;
  if (!state.compare || !main || !beside || beside.model !== state.compare) return 1;
  return beside.frame.radius / main.frame.radius;
}

function cameraOf(slot) {
  const zoom = slot.n === 2 ? Math.round(state.zoom * besideScale() * 10000) / 10000 : state.zoom;
  return { yaw: state.yaw, pitch: state.pitch, zoom };
}

export function drawNow() {
  drawQueued = false;
  if (!state.info) return;
  if (!colors) readColors();
  const options = choiceOpen();
  if (options) drawOptions();
  if (!state.info.model || !tabHas("model")) {
    if (options) showControls();
    return;
  }
  const camera = cameraOf(slots[0]);
  for (const slot of slots) {
    if (!slot.model() || !slot.scene) continue;
    slot.viewer.setPose(slot.frames ? slot.frames.matrices[frameIndex(slot.frames)] : null);
    slot.fr = slot.viewer.draw(cameraOf(slot), { grid: state.grid, flat: flatShown(), colors });
    drawOverlays(slot);
  }
  // the pipeline's extra views (the mob's inset), at the first viewer's camera, tight and without the grid
  for (const extra of pipeline.extraSlots) {
    extra.render();
    if (extra.model() && extra.scene && extra.scene.model === extra.model()) {
      extra.viewer.setPose(extra.frames ? extra.frames.matrices[frameIndex(extra.frames)] : null);
      extra.viewer.draw(camera, { grid: false, flat: flatShown(), colors, tight: true });
    }
  }
  showControls();
}

// The options of a choice, at the shown camera and both framed as the larger of the two, so that they line up
// (the swipe of choice.js lays one over the other) and show their sizes as they are.
function drawOptions() {
  const shown = optionSlots.filter((slot) => slot.scene && slot.scene.model === slot.model());
  const frame = shown.map((slot) => slot.scene.frame).reduce((a, b) => (a && a.radius >= b.radius ? a : b), null);
  for (const slot of shown) {
    slot.viewer.setPose(slot.frames ? slot.frames.matrices[frameIndex(slot.frames)] : null);
    slot.viewer.draw({ yaw: state.yaw, pitch: state.pitch, zoom: state.zoom },
      { grid: state.grid, flat: flatShown(), colors, frame });
  }
}

// The camera of a slot as a note keeps it: its size in CSS pixels (at most 2000, as the server allows).
export function shotOf(slot) {
  const [w, h] = slot.viewer.size;
  const s = Math.min(1, 2000 / w, 2000 / h);
  return {
    scale: s,
    camera: {
      ...cameraOf(slot),
      width: Math.max(64, Math.round(w * s)), height: Math.max(64, Math.round(h * s)),
      animation: state.animation || null, time: state.animation ? frameTime() : 0,
      part: null, grid: state.grid, flat: flatShown(), ...layerShot(),
    },
  };
}

// --- overlays: the axis gizmo, the front mark, the rotation rings, the notes' pins -------------------

const AXES = [["axis_up", [0, 1, 0], "--axis-up"], ["axis_left", [-1, 0, 0], "--axis-left"],
  ["axis_front", [0, 0, -1], "--axis-front"]];
const SIDE_DIRECTIONS = { north: [0, 0, -1], south: [0, 0, 1], east: [1, 0, 0], west: [-1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };

function drawGizmo(svg, basis) {
  const L = 36;
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  const parts = AXES.map(([key, d, color]) => {
    const dx = dot(d, basis.right) * L, dy = -dot(d, basis.up) * L, at = dot(d, basis.toward);
    return { key, color: `var(${color})`, dx, dy, at };
  }).sort((a, b) => a.at - b.at);                   // axes pointing at the viewer on top
  let out = "";
  for (const p of parts) {
    const len = Math.hypot(p.dx, p.dy);
    const fade = p.at < -0.2 ? ' opacity=".5"' : "";
    if (len < 0.35 * L) {
      const label = `${t(p.key)} ${t(p.at > 0 ? "axis_toward" : "axis_away")}`;
      out += `<g${fade}><circle r="7" fill="none" stroke="${p.color}" stroke-width="2.5"/>`
        + `<circle r="2.5" fill="${p.color}"/>`
        + `<text class="label" y="22" text-anchor="middle" fill="${p.color}" stroke="var(--surface)" stroke-width="3" paint-order="stroke">${label}</text></g>`;
      continue;
    }
    const ux = p.dx / len, uy = p.dy / len;
    const hx = p.dx - ux * 7, hy = p.dy - uy * 7;
    const head = `${p.dx},${p.dy} ${hx - uy * 4.5},${hy + ux * 4.5} ${hx + uy * 4.5},${hy - ux * 4.5}`;
    const lx = p.dx + ux * 14, ly = p.dy + uy * 14 + 4;
    out += `<g${fade}><line x1="0" y1="0" x2="${hx}" y2="${hy}" stroke="${p.color}" stroke-width="3" stroke-linecap="round"/>`
      + `<polygon points="${head}" fill="${p.color}"/>`
      + `<text class="label" x="${lx}" y="${ly}" text-anchor="middle" fill="${p.color}" stroke="var(--surface)" stroke-width="3" paint-order="stroke">${t(p.key)}</text></g>`;
  }
  svg.innerHTML = out + '<circle class="hub" r="4"/>';
}

// The rotation notation (geometry.NOTATION): per ring its text, colour (the axis it turns about, as the
// gizmo colours it) and plane (u, v), a positive turn taking u towards v, right-handed, as rot(x, y, z) in
// build.py; each arc ends at its own side so the arrows stay apart: pitch in front pointing up (nose up), yaw
// at the mob's right pointing forwards (nose to its left), roll on top pointing to its left (right side up).
const RINGS = [["rot_pitch", "--axis-left", [0, 1, 0], [0, 0, 1], 270],
  ["rot_yaw", "--axis-up", [0, 0, 1], [1, 0, 0], 90],
  ["rot_roll", "--axis-front", [1, 0, 0], [0, 1, 0], 90]];
const RING_PX = 72;             // the rings' radius on screen, whatever the zoom
const RING_SWEEP = 270;         // degrees of each ring drawn, up to its arrow

// Where the rings sit: the pivot of the marked point's part in the shown frame, else the model's centre.
function ringCentre(slot, marked) {
  const point = marked && marked.model === slot.model() ? marked.point : null;
  if (point && point.part) {
    const i = slot.scene.cubes.findIndex((c) => c.name === point.cube && c.part === point.part);
    const at = i >= 0 && slot.viewer.pivotOf(i);
    if (at) return { at, part: point.part.split("/").pop() };
  }
  return { at: slot.scene.frame.centre, part: "" };
}

function drawRings(svg, fr, centre) {
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  const { toward } = fr.basis;
  const r = RING_PX / fr.ppu;
  const [cx, cy] = Viewer.project(fr, centre.at);
  const halo = 'stroke="var(--surface)" stroke-width="3" paint-order="stroke"';
  let back = "", front = "";
  for (const [key, color, u, v, end] of RINGS) {
    const at = (deg) => {
      const a = deg * Math.PI / 180, c = Math.cos(a) * r, s = Math.sin(a) * r;
      const d = [0, 1, 2].map((k) => u[k] * c + v[k] * s);
      return { xy: Viewer.project(fr, d.map((x, k) => x + centre.at[k])), near: dot(d, toward) >= -1e-9 };
    };
    // the arc in runs on the near and the far side of the pivot; the far side fainter
    const runs = [];
    for (let deg = end - RING_SWEEP; deg <= end + 1e-9; deg += 6) {
      const p = at(deg);
      const last = runs[runs.length - 1];
      if (!last || last.near !== p.near) runs.push({ near: p.near, points: last ? [last.points[last.points.length - 1]] : [] });
      runs[runs.length - 1].points.push(p.xy);
    }
    for (const run of runs) {
      const d = "M" + run.points.map(([x, y]) => `${x.toFixed(1)},${y.toFixed(1)}`).join("L");
      const path = `<path d="${d}" fill="none" stroke="var(--surface)" stroke-width="6" stroke-linecap="round"/>`
        + `<path d="${d}" fill="none" stroke="var(${color})" stroke-width="2.5" stroke-linecap="round"/>`;
      if (run.near) front += path; else back += `<g opacity=".45">${path}</g>`;
    }
    // the arrowhead at the end, along the arc's direction on screen; a dot where that points at or away from you
    const tip = at(end);
    const tangent = [0, 1, 2].map((k) => v[k] * Math.cos(end * Math.PI / 180) - u[k] * Math.sin(end * Math.PI / 180));
    let tx = dot(tangent, fr.basis.right), ty = -dot(tangent, fr.basis.up);
    const len = Math.hypot(tx, ty);
    const [x, y] = tip.xy;
    let mark;
    if (len < 0.25) {
      mark = `<circle cx="${x}" cy="${y}" r="4.5" fill="var(${color})" stroke="var(--surface)" stroke-width="1.5"/>`;
    } else {
      tx /= len; ty /= len;
      const bx = x - tx * 11, by = y - ty * 11;
      mark = `<polygon points="${x + tx * 2},${y + ty * 2} ${bx - ty * 6},${by + tx * 6} ${bx + ty * 6},${by - tx * 6}" `
        + `fill="var(${color})" stroke="var(--surface)" stroke-width="1.5" stroke-linejoin="round"/>`;
    }
    // the label beyond the tip, away from the pivot on screen
    let ox = x - cx, oy = y - cy;
    const away = Math.hypot(ox, oy);
    if (away < 8) { ox = len < 0.25 ? 0 : tx; oy = len < 0.25 ? -1 : ty; } else { ox /= away; oy /= away; }
    const label = `<text class="label" x="${x + ox * 22}" y="${y + oy * 22 + 4}" text-anchor="middle" fill="var(${color})" ${halo}>${t(key)}</text>`;
    const group = mark + label;
    if (tip.near) front += group; else back += `<g opacity=".6">${group}</g>`;
  }
  const hub = `<circle cx="${cx}" cy="${cy}" r="3.5" fill="var(--text)" stroke="var(--surface)" stroke-width="1.5"/>`
    + (centre.part ? `<text class="part" x="${cx}" y="${cy - 9}" text-anchor="middle" fill="var(--text)" ${halo}>${centre.part.replace(/[&<>]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;" })[c])}</text>` : "");
  svg.innerHTML = back + front + hub;
}

function poseMatches(camera) {
  if ((camera.animation || "") !== state.animation) return false;
  if (!state.animation) return true;
  const shown = layerShot();
  if ((camera.over || "") !== (shown.over || "") || Boolean(camera.standing) !== Boolean(shown.standing)
      || (camera.clock || 0) !== (shown.clock || 0)) return false;
  return Math.abs((camera.time || 0) - frameTime()) < 0.02;
}

function drawOverlays(slot) {
  const fr = slot.fr;
  if (!fr) return;
  drawGizmo(slot.gizmo, fr.basis);
  // the arrow's label, where the arrow is: not over the model where the model covers that point
  const frontAt = slot.viewer.frontPoint();
  const [fx, fy] = Viewer.project(fr, frontAt);
  slot.front.hidden = fx < 40 || fy < 60 || fx > fr.width - 40 || fy > fr.height - 30
    || slot.viewer.covers(frontAt, fr.basis.toward);
  Object.assign(slot.front.style, { left: fx + "px", top: fy + "px" });
  slot.cap.hidden = !state.compare && !tabHas("captions");
  slot.cap.textContent = pipeline.modelLabel(slot.model());
  slot.pins.textContent = "";
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  for (const note of state.notes ? state.notes.notes : []) {
    if (note.status === "accepted" || !note.point || note.model !== slot.model() || !poseMatches(note.camera)) continue;
    for (const point of notePoints(note)) {
      const [x, y] = Viewer.project(fr, point.position);
      const pin = el("button", { type: "button", class: `pin ${note.status}`, title: `#${note.number} ${note.original || note.text}` },
        el("span", { textContent: String(note.number) }));
      if (dot(SIDE_DIRECTIONS[point.face] || [0, 0, 0], fr.basis.toward) < -0.1) pin.classList.add("behind");
      Object.assign(pin.style, { left: x + "px", top: y + "px" });
      pin.addEventListener("pointerdown", (e) => e.stopPropagation());
      pin.addEventListener("click", (e) => { e.stopPropagation(); pipeline.restore(note); flashNote(note.number); });
      slot.pins.append(pin);
    }
  }
  // the point of the open note box, else the point of the note last clicked; it follows the camera
  const p = state.pending;
  const marked = p && p.kind === "model"
    ? (p.point ? { model: p.model, camera: p.camera, point: p.point, points: (p.points || []).filter((q) => q.point).map((q) => q.point) } : null)
    : state.markNote;
  slot.rings.toggleAttribute("hidden", !state.rotation);       // an SVG element has no hidden property
  if (state.rotation) drawRings(slot.rings, fr, ringCentre(slot, marked));
  for (const extra of slot.stage.querySelectorAll(".marker.extra")) extra.remove();
  if (marked && marked.model === slot.model() && poseMatches(marked.camera)) {
    const [first, ...others] = notePoints(marked);
    const [x, y] = Viewer.project(fr, first.position);
    placeMarkerAt(slot.stage, x, y);
    for (const point of others) {
      const [ox, oy] = Viewer.project(fr, point.position);
      slot.stage.append(el("div", { class: "marker extra", style: `left: ${ox}px; top: ${oy}px` }));
    }
  } else if (marked && slot.n === 1 && $("marker").parentElement === slot.stage) {
    hideMarker();
  }
}

// The standard views' buttons: over the viewers, and in the choice's dialog.
const VIEW_BUTTONS = ["viewbuttons", "choiceviews"];

function showControls() {
  for (const b of VIEW_BUTTONS.flatMap((box) => [...$(box).children])) {
    const [yaw, pitch] = state.info.views[b.dataset.view];
    b.classList.toggle("active", yaw === state.yaw && pitch === state.pitch);
  }
  $("grid").setAttribute("aria-pressed", String(state.grid));
  $("flat").setAttribute("aria-pressed", String(state.flat));
  $("flat").hidden = tabHas("flat");
  $("rotation").setAttribute("aria-pressed", String(state.rotation));
  $("rotation").title = t("rot_legend") + "\n" + t("rot_legend2");
  $("sheet").hidden = !sheetTab(state.tab) || !slots[0].scene || !slots[0].scene.texture;
  $("sheet").setAttribute("aria-pressed", String(state.sheet));
  const a = currentAnimation();
  const time = $("time");
  if (a && document.activeElement !== time) time.value = state.time;
  time.style.setProperty("--fill", a ? (100 * state.time / a.length) + "%" : "0%");
  $("timelabel").textContent = a ? `${state.time.toFixed(2)} / ${a.length.toFixed(2)} s` : "";
  const f = slots[0].frames;
  const added = [f && f.heard && f.heard.length ? t("heard", f.heard.join(", ")) : "",
    f && f.quiet && f.quiet.length ? t("quiet", f.quiet.join(", ")) : ""].filter(Boolean).join(" · ");
  $("layers").hidden = !added;
  if ($("layers").textContent !== added) $("layers").textContent = added;
}

// The floating toolbars wrap onto more rows when the viewer is narrow; the sketch toolbar, its boxes and the
// part list sit below however many rows there are (--tools-bottom on the viewer panes).
{
  const tools = document.querySelector(".viewtools");
  new ResizeObserver(() => {
    tools.parentElement.style.setProperty("--tools-bottom", (tools.offsetTop + tools.offsetHeight + 8) + "px");
  }).observe(tools);
}

// --- orbit, zoom, views ------------------------------------------------------------------------

let drag = null;
let zoomRaw = 1;

// Dragging a viewer turns the camera, the wheel zooms; click(e) gets a click that did not turn it.
function orbit(stage, click) {
  stage.addEventListener("pointerdown", (e) => {
    if (e.button !== 0) return;
    drag = { x: e.clientX, y: e.clientY, yaw: state.yaw, pitch: state.pitch, moved: false };
    stage.setPointerCapture(e.pointerId);
  });
  stage.addEventListener("pointermove", (e) => {
    if (!drag) return;
    const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
    if (!drag.moved && Math.hypot(dx, dy) < 4) return;
    if (!drag.moved) { drag.moved = true; stage.classList.add("dragging"); }
    state.yaw = ((Math.round(drag.yaw - dx / 2) % 360) + 360) % 360;
    state.pitch = Math.max(-90, Math.min(90, Math.round(drag.pitch + dy / 2)));
    requestDraw();
  });
  stage.addEventListener("pointerup", (e) => {
    if (!drag) return;
    const wasDrag = drag.moved;
    drag = null;
    stage.classList.remove("dragging");
    if (!wasDrag) click(e);
  });
  stage.addEventListener("pointercancel", () => { drag = null; stage.classList.remove("dragging"); });
  stage.addEventListener("wheel", (e) => {
    e.preventDefault();
    const pixels = e.deltaY * (e.deltaMode === 1 ? 16 : e.deltaMode === 2 ? 400 : 1);
    zoomRaw = Math.max(0.1, Math.min(20, zoomRaw * Math.exp(-pixels * 0.0015)));
    state.zoom = round2(zoomRaw);
    requestDraw();
  }, { passive: false });
}

// A click on a viewer writes a note on what it hit, unless a sketch tool takes it; on an option it may flip the
// options (the options take their note with the answer).
for (const slot of slots) {
  orbit(slot.stage, (e) => {
    if (!slot.scene) return;
    const r = slot.stage.getBoundingClientRect();
    if (Editor && Editor.click(slot, e.clientX - r.left, e.clientY - r.top, e)) return;   // a sketch tool took it
    openModelNote(slot, e.clientX - r.left, e.clientY - r.top, e);
  });
}
for (const slot of optionSlots) orbit(slot.stage, optionClicked);

export function setCamera(yaw, pitch, zoom) {
  Object.assign(state, { yaw, pitch, zoom });
  zoomRaw = zoom;
  requestDraw();
}

$("grid").addEventListener("click", () => { state.grid = !state.grid; requestDraw(); });
$("flat").addEventListener("click", () => { state.flat = !state.flat; requestDraw(); });
$("rotation").addEventListener("click", () => { state.rotation = !state.rotation; requestDraw(); });
$("sheet").addEventListener("click", () => { state.sheet = !state.sheet; showSheet(); });
$("uvlines").addEventListener("change", () => showSheet());

export function buildViewButtons() {
  for (const box of VIEW_BUTTONS.map((id) => $(id))) {
    box.replaceChildren(...Object.entries(state.info.views).map(([name, [yaw, pitch]]) => {
      const b = el("button", { type: "button", textContent: t("view_" + name) });
      b.dataset.view = name;
      b.addEventListener("click", () => setCamera(yaw, pitch, 1));
      return b;
    }));
  }
  if (tabHas("model") || choiceOpen()) showControls();
}
