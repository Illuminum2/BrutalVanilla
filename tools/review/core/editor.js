// The sketch tools of the review page: a vertical toolbar on the left of the viewer. A sketch is a precise
// drawing that goes with a note: voxels to add (solid: exactly these texels; outline: roughly this shape) and
// texels to paint. It never changes the model; the agent carries it out in build.py or texture.py.
//
// The tools pick on the page itself: a ray through the clicked pixel (the framing of Viewer.framing) is
// taken into each visible cube's own coordinates with the inverse of its matrix and met with its box, so the
// hit names the cube, the face and the point in the cube's own texel grid (Blockbench coordinates before
// any rotation). A voxel grows out of the clicked face along the cube's own axis, so a rotated part gets its
// voxel in its own direction. The Note tool still asks the server (/api/pick), as before.
// The sketch is drawn over the model with its own small WebGL program (GLViewer.overlay); without WebGL the
// tools are not offered.
//
// The tools are built by initEditor once the viewers and the part tree exist (page.js); Editor is null until then.

import { state, tabHas } from "./state.js";
import { TEXT, t } from "./i18n.js";
import { $, el, api, setStatus } from "./helpers.js";
import * as Viewer from "./viewer.js";
import { WEBGL, slots, requestDraw } from "./models.js";
import { drawSheet } from "./pictures.js";
import { Parts } from "./parts.js";

Object.assign(TEXT.en, {
  tool_note: "Note: click the model to write a note",
  tool_select: "Select: a click takes the voxel, clicking the same spot again its cube, then its part and the parts above; Shift+click adds or takes out",
  tool_voxel: "Add voxel: one texel of geometry out of the clicked face (Model tab and later)",
  tool_outline: "Sketch block: something about here, roughly this shape (Model tab and later)",
  tool_paint: "Paint texel: colour the clicked texel, of the model or of a solid sketched voxel (Texture tab and later)",
  tool_erase: "Erase: remove a painted texel, a sketched voxel or a sketch block (a voxel's paint first)",
  sk_box_sel: "Selection", sk_box_model: "Model changes", sk_box_texture: "Texture changes",
  sk_undo_sel: "Undo the last selection step", sk_undo_model: "Undo the last model change ({0} undoes the latest of either)",
  sk_undo_texture: "Undo the last texture change ({0} undoes the latest of either)",
  sk_clear_model: "Clear the model changes", sk_clear_texture: "Clear the texture changes",
  sk_model_counts: "{0} voxels, {1} sketch blocks", sk_texture_counts: "{0} texels",
  sk_model_hint: "Click a face to add a voxel there.", sk_nothing_selected: "Nothing selected.",
  sk_selected: "Selected: {0}", sk_unselect: "Unselect",
  sk_custom: "Custom colour", sk_vary: "Vary shade", sk_not_palette: "not in the palette",
  sk_counts: "{0} voxels, {1} sketch blocks, {2} texels", sk_title: "Sketch", sk_of_note: "Sketch of note #{0}",
  sk_hide: "Hide", sk_with_note: "Sketch: {0}. Saved with this note.", sk_sel_with_note: "Selected: {0}. Saved with this note.",
  sk_other_model: "The sketch is on {0}, not on this note's model: it is not sent.",
  sk_not_here: "A sketch goes only with a note on the model: it is not sent.",
  sk_other_slot: "The sketch is on {0}; clear it to sketch on {1}.",
  sk_outside: "Click the selected part ({0}), or select another.", sk_nothing: "No visible part there.",
  sk_on_voxel: "Paint goes on the model's faces and on solid sketched voxels, not on a sketch block.", sk_voxel_face: "voxel", sk_pick_colour: "Pick a colour first.",
  sk_solid: "solid", sk_outline_kind: "sketch block",
  sk_sheet_tools: "On the texture sheet: Note, Select, Paint and Erase.", sk_sheet_nothing: "No face of a shown part there.",
});
Object.assign(TEXT.de, {
  tool_note: "Notiz: aufs Modell klicken, um eine Notiz zu schreiben",
  tool_select: "Auswählen: ein Klick nimmt den Voxel, ein weiterer an derselben Stelle seinen Quader, dann sein Teil und die Teile darüber; Umschalt+Klick fügt hinzu oder nimmt heraus",
  tool_voxel: "Voxel hinzufügen: ein Texel Geometrie aus der angeklickten Fläche (ab Tab Modell)",
  tool_outline: "Skizzenblock: ungefähr hier, ungefähr diese Form (ab Tab Modell)",
  tool_paint: "Texel malen: das angeklickte Texel einfärben, am Modell oder an einem festen skizzierten Voxel (ab Tab Textur)",
  tool_erase: "Radieren: ein gemaltes Texel, einen skizzierten Voxel oder Skizzenblock entfernen (beim Voxel zuerst die Farbe)",
  sk_box_sel: "Auswahl", sk_box_model: "Modelländerungen", sk_box_texture: "Texturänderungen",
  sk_undo_sel: "Letzten Auswahlschritt zurücknehmen", sk_undo_model: "Letzte Modelländerung zurücknehmen ({0} nimmt die jüngste von beiden zurück)",
  sk_undo_texture: "Letzte Texturänderung zurücknehmen ({0} nimmt die jüngste von beiden zurück)",
  sk_clear_model: "Modelländerungen löschen", sk_clear_texture: "Texturänderungen löschen",
  sk_model_counts: "{0} Voxel, {1} Skizzenblöcke", sk_texture_counts: "{0} Texel",
  sk_model_hint: "Klicke eine Fläche an, um dort einen Voxel hinzuzufügen.", sk_nothing_selected: "Nichts ausgewählt.",
  sk_selected: "Gewählt: {0}", sk_unselect: "Abwählen",
  sk_custom: "Eigene Farbe", sk_vary: "Schattierung variieren", sk_not_palette: "nicht in der Palette",
  sk_counts: "{0} Voxel, {1} Skizzenblöcke, {2} Texel", sk_title: "Skizze", sk_of_note: "Skizze der Notiz #{0}",
  sk_hide: "Ausblenden", sk_with_note: "Skizze: {0}. Wird mit dieser Notiz gespeichert.",
  sk_sel_with_note: "Ausgewählt: {0}. Wird mit dieser Notiz gespeichert.",
  sk_other_model: "Die Skizze ist auf {0}, nicht auf dem Modell dieser Notiz: sie wird nicht mitgeschickt.",
  sk_not_here: "Eine Skizze geht nur mit einer Notiz am Modell: sie wird nicht mitgeschickt.",
  sk_other_slot: "Die Skizze ist auf {0}; lösche sie, um auf {1} zu skizzieren.",
  sk_outside: "Klicke das gewählte Teil ({0}) an oder wähle ein anderes.", sk_nothing: "Dort ist kein sichtbares Teil.",
  sk_on_voxel: "Malen geht auf die Flächen des Modells und auf feste skizzierte Voxel, nicht auf einen Skizzenblock.", sk_voxel_face: "Voxel",
  sk_pick_colour: "Wähle zuerst eine Farbe.",
  sk_solid: "fest", sk_outline_kind: "Skizzenblock",
  sk_sheet_tools: "Auf dem Texturbild: Notiz, Auswählen, Malen und Radieren.", sk_sheet_nothing: "Dort ist keine Fläche eines sichtbaren Teils.",
});

export let Editor = null;
export function initEditor() { Editor = buildEditor(); }

// The sketch tools' icons (16x16 paths), their svg and a palette swatch: shared with the flat painter (flatpaint.js).
export const SKETCH_ICONS = {
  note: "M2 2h12v9H7l-3.5 3v-3H2z",
  select: "M3 1.5l10 6.5-4.6 1 2.4 4.6-1.8.9-2.4-4.6L3 13z",
  voxel: "M8 1l6 3.4v7.2L8 15l-6-3.4V4.4z",
  outline: "M8 1l6 3.4v7.2L8 15l-6-3.4V4.4zM8 2.7L3.5 5.2v5.6L8 13.3l4.5-2.5V5.2z",
  paint: "M10.5 1.5l4 4-5.5 5.5-4-4zM4.3 7.8l3.9 3.9C7.4 13.6 5.4 15 2 15c0-3.4 1.2-5.6 2.3-7.2z",
  erase: "M9.5 1.5l5 5-7.5 7.5H3.5L1 11.5zM3.5 9l-1 1 2.5 2.5h1.5l1-1z",
  undo: "M5.5 2.5L1.5 6.5l4 4V8H10a2.75 2.75 0 010 5.5H7.5V15H10a4.25 4.25 0 000-8.5H5.5z",
  clear: "M5.5 1h5v1.5H14V4H2V2.5h3.5zM3.2 5h9.6l-.8 10H4z",
};
export function sketchIcon(name) {
  const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  svg.setAttribute("viewBox", "0 0 16 16");
  svg.setAttribute("aria-hidden", "true");
  const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
  path.setAttribute("d", SKETCH_ICONS[name]);
  if (name === "outline") path.setAttribute("fill-rule", "evenodd");
  svg.append(path);
  return svg;
}
export function swatch(colour, title, chosen, onClick) {
  const b = el("button", { type: "button", class: "swatch" + (chosen ? " chosen" : ""), title });
  b.style.background = "#" + colour;
  b.addEventListener("click", onClick);
  return b;
}

function buildEditor() {
  // the face a voxel grows out of, by the axis (0 x, 1 y, 2 z) and sign of its outward normal in the cube's frame
  const FACE_OF = { "0,1": "east", "0,-1": "west", "1,1": "up", "1,-1": "down", "2,1": "south", "2,-1": "north" };
  const AXIS_OF = Object.fromEntries(Object.entries(FACE_OF).map(([k, face]) => [face, k.split(",").map(Number)]));
  // Each tool and what a tab must show for it to work there (pipeline.tabs): geometry where the model is shown, paint
  // where it has its texture; for the mob that is from the Model tab on and from the Texture tab on.
  const TOOLS = [["note", null], ["select", null], ["voxel", "model"], ["outline", "model"],
    ["paint", "texture"], ["erase", null]];
  const UNDO_STEPS = 100;

  const sk = {
    tool: "note",
    model: "",                       // the model file the sketch is on
    voxels: [],                      // {kind: solid|outline, part, cube, face, from: [x, y, z], size: [1, 1, 1]}
    texels: [],                      // {part, cube, face, sheet: [u, v], colour: RRGGBB, ramp, step}; on a face of
                                     // a sketched solid voxel voxel: [x, y, z] in place of sheet
    history: [],                     // earlier sketches, for undo
    colour: null,                    // {colour, ramp, step}, ramp null for a custom colour
    vary: true,
    shown: null,                     // a saved note's sketch shown on the model: {number, model, sketch}
    ramps: [],
    tab: "",
  };
  if (!WEBGL) return { click: () => false, sheetClick: () => false, drawSheet() {}, noteFields: () => ({}), saved() {}, showNote() {}, selectionChanged() {} };

  // --- maths in a cube's own frame -------------------------------------------------------------------------

  const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
  const add3 = (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]];
  const scale3 = (a, s) => [a[0] * s, a[1] * s, a[2] * s];
  const dot3 = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];

  // A column-major affine 4x4 as its linear part's inverse and its translation: local = inv * (world - t).
  function inverse(m) {
    const a = m[0], b = m[4], c = m[8], d = m[1], e = m[5], f = m[9], g = m[2], h = m[6], k = m[10];
    const det = a * (e * k - f * h) - b * (d * k - f * g) + c * (d * h - e * g);
    const inv = [(e * k - f * h) / det, (c * h - b * k) / det, (b * f - c * e) / det,
      (f * g - d * k) / det, (a * k - c * g) / det, (c * d - a * f) / det,
      (d * h - e * g) / det, (b * g - a * h) / det, (a * e - b * d) / det];
    return { inv, t: [m[12], m[13], m[14]] };
  }
  const mul3 = (inv, v) => [inv[0] * v[0] + inv[1] * v[1] + inv[2] * v[2], inv[3] * v[0] + inv[4] * v[1] + inv[5] * v[2],
    inv[6] * v[0] + inv[7] * v[1] + inv[8] * v[2]];
  const linear = (m, v) => [m[0] * v[0] + m[4] * v[1] + m[8] * v[2], m[1] * v[0] + m[5] * v[1] + m[9] * v[2],
    m[2] * v[0] + m[6] * v[1] + m[10] * v[2]];

  function cubeMatrix(viewer, i) { return viewer.pose ? viewer.pose.subarray(16 * i, 16 * i + 16) : viewer.cubes[i].matrix; }

  // Per scene: each cube's box in its own frame, and the cube index by part and name.
  const sceneInfo = new WeakMap();
  function info(scene) {
    if (!sceneInfo.has(scene)) {
      const boxes = scene.cubes.map((cube) => {
        const min = [Infinity, Infinity, Infinity], max = [-Infinity, -Infinity, -Infinity];
        for (const f of cube.faces) {
          for (let k = 0; k < 12; k++) { min[k % 3] = Math.min(min[k % 3], f.corners[k]); max[k % 3] = Math.max(max[k % 3], f.corners[k]); }
        }
        return { min, max };
      });
      const index = new Map();
      scene.cubes.forEach((c, i) => { const key = `${c.part}::${c.name}`; if (!index.has(key)) index.set(key, i); });
      sceneInfo.set(scene, { boxes, index });
    }
    return sceneInfo.get(scene);
  }
  const cubeIndex = (scene, item) => info(scene).index.get(`${item.part}::${item.cube}`);

  // Where a ray (o + t d) enters a box: t, and the axis and sign of the face it enters through; or null.
  function enter(o, d, min, max) {
    let near = -Infinity, far = Infinity, axis = -1, sign = 0;
    for (let a = 0; a < 3; a++) {
      if (Math.abs(d[a]) < 1e-12) {
        if (o[a] < min[a] - 1e-9 || o[a] > max[a] + 1e-9) return null;
        continue;
      }
      let t1 = (min[a] - o[a]) / d[a], t2 = (max[a] - o[a]) / d[a], s = -1;
      if (t1 > t2) { [t1, t2] = [t2, t1]; s = 1; }
      if (t1 > near) { near = t1; axis = a; sign = s; }
      far = Math.min(far, t2);
    }
    return axis < 0 || near > far ? null : { t: near, axis, sign };
  }

  // The scene face of a cube whose outward normal (own frame) is the given axis and sign.
  const faceAt = (cube, axis, sign) => cube.faces.find((f) => Math.abs(f.normal[axis] - sign) < 1e-6);

  // Texel coordinates (u, v) of a point on a face, and back: corners 0-1 and 0-3 are the face's edges.
  function uvOf(face, p) {
    const c0 = face.corners.slice(0, 3), e1 = sub(face.corners.slice(3, 6), c0), e2 = sub(face.corners.slice(9, 12), c0);
    const s = dot3(sub(p, c0), e1) / dot3(e1, e1), r = dot3(sub(p, c0), e2) / dot3(e2, e2);
    const u = face.uvs;
    return [u[0] + s * (u[2] - u[0]) + r * (u[6] - u[0]), u[1] + s * (u[3] - u[1]) + r * (u[7] - u[1])];
  }
  function pointOf(face, uv) {
    const u = face.uvs;
    const a = [u[2] - u[0], u[3] - u[1]], b = [u[6] - u[0], u[7] - u[1]], q = [uv[0] - u[0], uv[1] - u[1]];
    const det = a[0] * b[1] - b[0] * a[1];
    const s = (q[0] * b[1] - b[0] * q[1]) / det, r = (a[0] * q[1] - q[0] * a[1]) / det;
    const c0 = face.corners.slice(0, 3);
    return add3(c0, add3(scale3(sub(face.corners.slice(3, 6), c0), s), scale3(sub(face.corners.slice(9, 12), c0), r)));
  }

  // What the ray through pixel (x, y) of a slot meets first: a visible cube or (withSketch) a voxel of the sketch.
  function pick(slot, x, y, withSketch = true) {
    const fr = slot.fr, scene = slot.scene, viewer = slot.viewer;
    if (!fr || !scene) return null;
    const { right, up, toward } = fr.basis;
    const sx = (x - fr.ox) / fr.ppu, sy = (fr.oy - y) / fr.ppu;
    const o = add3(add3(scale3(right, sx), scale3(up, sy)), scale3(toward, 1e4)), d = scale3(toward, -1);
    const { boxes } = info(scene);
    let best = null;
    const consider = (i, min, max, voxel) => {
      const { inv, t } = inverse(cubeMatrix(viewer, i));
      const lo = mul3(inv, sub(o, t)), ld = mul3(inv, d);
      const hit = enter(lo, ld, min, max);
      if (hit && (!best || hit.t < best.t)) best = { ...hit, i, voxel, min, max, p: add3(lo, scale3(ld, hit.t)) };
    };
    scene.cubes.forEach((cube, i) => { if (!Parts.isHidden(cube) && cube.faces.length) consider(i, boxes[i].min, boxes[i].max, null); });
    if (withSketch && sk.model === scene.model) {
      for (const v of sk.voxels) {
        const i = cubeIndex(scene, v);
        if (i !== undefined && !Parts.isHidden(scene.cubes[i])) consider(i, v.from, add3(v.from, v.size), v);
      }
    }
    if (!best) return null;
    const cube = scene.cubes[best.i];
    best.cube = cube;
    best.face = best.voxel ? null : faceAt(cube, best.axis, best.sign);
    if (best.face) {
      const [u, v] = uvOf(best.face, best.p), r = best.face.rect;
      best.sheet = [Math.min(Math.max(Math.floor(u), r[0]), r[2] - 1), Math.min(Math.max(Math.floor(v), r[1]), r[3] - 1)];
    }
    return best;
  }

  // The unit cell next to the clicked face (of the cube or of a voxel), in the clicked cube's own texel grid.
  function cellBeside(hit) {
    const { min, max } = hit;
    const cell = [0, 1, 2].map((a) => Math.min(Math.max(Math.floor(hit.p[a]), Math.floor(min[a])), Math.ceil(max[a]) - 1));
    cell[hit.axis] = hit.sign > 0 ? Math.round(max[hit.axis]) : Math.round(min[hit.axis]) - 1;
    return cell;
  }

  // The cell of the cube under the clicked point, in its own texel grid; along a flat plane's thin axis the
  // plane's own whole texel (the cell is 0 thick there).
  function cellAt(hit) {
    return [0, 1, 2].map((a) => {
      const lo = Math.floor(hit.min[a] + 1e-6), hi = Math.ceil(hit.max[a] - 1e-6);
      if (hi <= lo) return lo;
      const inward = a === hit.axis ? hit.sign * 1e-6 : 0;
      return Math.min(Math.max(Math.floor(hit.p[a] - inward), lo), hi - 1);
    });
  }

  // --- the sketch ----------------------------------------------------------------------------------------

  const empty = () => !sk.voxels.length && !painted().length;
  const sameCell = (a, b) => a.part === b.part && a.cube === b.cube && a.from.every((v, k) => v === b.from[k]);
  const sameTexel = (a, b) => a.part === b.part && a.cube === b.cube && a.face === b.face
    && (a.voxel ? Boolean(b.voxel) && a.voxel.every((x, k) => x === b.voxel[k])
      : !b.voxel && a.sheet[0] === b.sheet[0] && a.sheet[1] === b.sheet[1]);
  // The painted texels that still have something under them: paint on a voxel that was erased stays in the
  // history (undoing the erase brings it back) but is neither drawn nor sent.
  const onSolid = (p, voxels) => voxels.some((v) => v.kind === "solid" && v.part === p.part && v.cube === p.cube
    && p.voxel.every((x, k) => x >= v.from[k] && x < v.from[k] + v.size[k]));
  const painted = (texels = sk.texels, voxels = sk.voxels) => texels.filter((p) => !p.voxel || onSolid(p, voxels));

  // The history holds a step of each kind apart: model changes (voxels and outlines) and texture changes
  // (painted texels), so each box undoes its own; Ctrl+Z undoes the latest step of either.
  const LIST = { model: "voxels", texture: "texels" };
  function remember(kind) {
    sk.history.push({ kind, model: sk.model, items: JSON.stringify(sk[LIST[kind]]) });
    if (sk.history.length > UNDO_STEPS) sk.history.shift();
  }
  const canUndo = (kind) => sk.history.some((h) => !kind || h.kind === kind);
  function undo(kind) {
    let i = sk.history.length - 1;
    while (i >= 0 && kind && sk.history[i].kind !== kind) i--;
    if (i < 0) return;
    const [step] = sk.history.splice(i, 1);
    sk[LIST[step.kind]] = JSON.parse(step.items);
    if (!sk.model) sk.model = step.model;
    changed();
  }
  function clear(kind) {
    if (!sk[LIST[kind]].length) return;
    remember(kind);
    sk[LIST[kind]] = [];
    changed();
  }
  function changed() {
    if (empty()) sk.model = "";
    render();
    noteLine();
    requestDraw();
    drawSheet();
  }

  // The colour of the next painted texel: the chosen ramp step, or with "vary" a neighbouring step at random.
  function nextColour() {
    const c = sk.colour;
    if (!c.ramp || !sk.vary) return { ...c };
    const colours = sk.ramps.find((r) => r.name === c.ramp).colours;
    const step = Math.min(colours.length - 1, Math.max(0, c.step + Math.floor(Math.random() * 3) - 1));
    return { colour: colours[step], ramp: c.ramp, step };
  }

  function click(slot, x, y, e) {
    const shift = Boolean(e && e.shiftKey);
    if (sk.tool === "note") {
      if (Parts.anyHidden() && !pick(slot, x, y)) { setStatus(t("sk_nothing")); return true; }
      return false;
    }
    setStatus("");
    if (sk.tool === "select") {
      const on = pick(slot, x, y, false);
      if (on) Parts.clickAt({ cube: on.cube, cell: cellAt(on) }, shift); else Parts.clickNothing(shift);
      return true;
    }
    const hit = pick(slot, x, y);
    if (!hit) return true;
    const model = slot.model();
    if (sk.tool === "erase") {                     // a voxel's paint goes first, then the voxel
      if (sk.model !== model) return true;
      const v = hit.voxel;
      const at = v ? { voxel: cellAt(hit), face: FACE_OF[`${hit.axis},${hit.sign}`] } : hit.face && { sheet: hit.sheet, face: hit.face.face };
      const texel = at && painted().find((p) => sameTexel(p, { part: hit.cube.part, cube: hit.cube.name, ...at }));
      if (!v && !texel) return true;
      remember(texel ? "texture" : "model");
      if (texel) sk.texels = sk.texels.filter((p) => p !== texel);
      else sk.voxels = sk.voxels.filter((w) => w !== v);
      changed();
      return true;
    }
    if (!empty() && sk.model !== model) { setStatus(t("sk_other_slot", sk.model, model)); return true; }
    if (Parts.any() && !Parts.inSelection(hit.cube)) { setStatus(t("sk_outside", Parts.summary())); return true; }
    const where = { part: hit.cube.part, cube: hit.cube.name };
    if (sk.tool === "paint") {
      if (hit.voxel ? hit.voxel.kind !== "solid" : !hit.face) { setStatus(t("sk_on_voxel")); return true; }
      if (!sk.colour) { setStatus(t("sk_pick_colour")); return true; }
      remember("texture");
      const on = hit.voxel ? { face: FACE_OF[`${hit.axis},${hit.sign}`], voxel: cellAt(hit) } : { face: hit.face.face, sheet: hit.sheet };
      const texel = { ...where, ...on, ...nextColour() };
      sk.texels = sk.texels.filter((p) => !sameTexel(p, texel)).concat([texel]);
    } else {
      const voxel = { kind: sk.tool === "voxel" ? "solid" : "outline", ...where,
        face: FACE_OF[`${hit.axis},${hit.sign}`], from: cellBeside(hit), size: [1, 1, 1] };
      if (sk.voxels.some((v) => sameCell(v, voxel))) return true;
      remember("model");
      sk.voxels.push(voxel);
    }
    sk.model = model;
    changed();
    return true;
  }

  // --- the texture sheet -----------------------------------------------------------------------------------

  // The faces whose rectangle on the sheet holds texel (u, v), of the cubes not hidden; a cube in the
  // selection first (two faces may share texels).
  function facesAt(scene, u, v) {
    const found = [];
    scene.cubes.forEach((cube, i) => {
      if (Parts.isHidden(cube)) return;
      for (const face of cube.faces) {
        const [u0, v0, u1, v1] = face.rect;
        if (u >= u0 && u < u1 && v >= v0 && v < v1) found.push({ cube, i, face });
      }
    });
    return found.sort((a, b) => Number(Parts.inSelection(b.cube)) - Number(Parts.inSelection(a.cube)));
  }

  // A click on texel (u, v) of the sheet: Select takes the cell of the box under that texel (again: up a level),
  // Paint colours it, Erase takes a painted texel back; false for the Note tool (the page writes a note there).
  // The other tools work on the model only.
  function sheetClick(slot, u, v, e) {
    const scene = slot.scene;
    if (sk.tool === "note") return false;
    if (!scene) return true;
    setStatus("");
    if (!["select", "paint", "erase"].includes(sk.tool)) { setStatus(t("sk_sheet_tools")); return true; }
    const model = slot.model();
    if (sk.tool === "erase") {
      if (sk.model !== model) return true;
      const texel = sk.texels.find((p) => p.sheet && p.sheet[0] === u && p.sheet[1] === v);
      if (!texel) return true;
      remember("texture");
      sk.texels = sk.texels.filter((p) => p !== texel);
      changed();
      return true;
    }
    const [hit] = facesAt(scene, u, v);
    if (!hit) {
      if (sk.tool === "select") Parts.clickNothing(e && e.shiftKey); else setStatus(t("sk_sheet_nothing"));
      return true;
    }
    if (sk.tool === "select") {
      const box = info(scene).boxes[hit.i];
      const axis = hit.face.normal.findIndex((n) => Math.abs(n) > 0.5);
      const p = pointOf(hit.face, [u + 0.5, v + 0.5]);
      Parts.clickAt({ cube: hit.cube, cell: cellAt({ min: box.min, max: box.max, p, axis, sign: Math.sign(hit.face.normal[axis]) }) },
        Boolean(e && e.shiftKey));
      return true;
    }
    if (!empty() && sk.model !== model) { setStatus(t("sk_other_slot", sk.model, model)); return true; }
    if (Parts.any() && !Parts.inSelection(hit.cube)) { setStatus(t("sk_outside", Parts.summary())); return true; }
    if (!sk.colour) { setStatus(t("sk_pick_colour")); return true; }
    remember("texture");
    const texel = { part: hit.cube.part, cube: hit.cube.name, face: hit.face.face, sheet: [u, v], ...nextColour() };
    sk.texels = sk.texels.filter((p) => !sameTexel(p, texel)).concat([texel]);
    sk.model = model;
    changed();
    return true;
  }

  // The texels on a face that a cell of its cube touches: the cell must lie at that face's side of the box.
  function texelsOfCell(face, box, cell) {
    const axis = face.normal.findIndex((n) => Math.abs(n) > 0.5), sign = Math.sign(face.normal[axis]);
    const lo = Math.floor(box.min[axis] + 1e-6), hi = Math.ceil(box.max[axis] - 1e-6);
    const flat = hi <= lo;
    if (!flat && cell[axis] !== (sign > 0 ? hi - 1 : lo)) return null;
    const p = [0, 1, 2].map((a) => (a === axis ? (sign > 0 ? box.max[a] : box.min[a])
      : box.max[a] - box.min[a] < 1e-6 ? box.min[a] : cell[a] + 0.5));
    const [fu, fv] = uvOf(face, p);
    const r = face.rect;
    return [Math.min(Math.max(Math.floor(fu), r[0]), r[2] - 1), Math.min(Math.max(Math.floor(fv), r[1]), r[3] - 1)];
  }

  // Over the drawn sheet: the sketch's painted texels (and a shown note's), then the selection: whole boxes'
  // faces tinted and outlined, single cells' texels filled, cells taken out darkened.
  function drawSheetOverlay(g, scene, scale) {
    const css = (name) => getComputedStyle(document.body).getPropertyValue(name).trim();
    const mark = css("--mark") || "#d1237c", accent = css("--accent") || "#4f6bed";
    const texels = [...(sk.model === scene.model ? sk.texels : []),
      ...(sk.shown && sk.shown.model === scene.model ? sk.shown.sketch.texels : [])].filter((p) => p.sheet);
    for (const p of texels) {
      g.fillStyle = "#" + p.colour;
      g.fillRect(p.sheet[0] * scale, p.sheet[1] * scale, scale, scale);
      g.strokeStyle = mark;
      g.lineWidth = 1;
      g.strokeRect(p.sheet[0] * scale + 0.5, p.sheet[1] * scale + 0.5, scale - 1, scale - 1);
    }
    const { boxes } = info(scene);
    scene.cubes.forEach((cube, i) => {
      if (!Parts.inSelection(cube)) return;
      const chosen = Parts.ofCube(cube);
      for (const face of cube.faces) {
        const [u0, v0, u1, v1] = face.rect;
        if (chosen.whole) {
          g.globalAlpha = 0.25;
          g.fillStyle = accent;
          g.fillRect(u0 * scale, v0 * scale, (u1 - u0) * scale, (v1 - v0) * scale);
          g.globalAlpha = 1;
          g.strokeStyle = accent;
          g.lineWidth = 2;
          g.strokeRect(u0 * scale + 1, v0 * scale + 1, (u1 - u0) * scale - 2, (v1 - v0) * scale - 2);
        }
        for (const [cells, colour, alpha] of [[chosen.cells, accent, 0.6], [chosen.except, "#000", 0.5]]) {
          for (const cell of cells) {
            const at = texelsOfCell(face, boxes[i], cell);
            if (!at) continue;
            g.globalAlpha = alpha;
            g.fillStyle = colour;
            g.fillRect(at[0] * scale, at[1] * scale, scale, scale);
            g.globalAlpha = 1;
          }
        }
      }
    });
  }

  // --- drawing over the model ----------------------------------------------------------------------------

  const VERTEX = `#version 300 es
in vec3 aPos; in vec4 aColor; in vec2 aUv;
uniform mat4 uView; uniform mat4 uModel; uniform float uBias;
out vec4 vColor; out vec2 vUv;
void main() {
  gl_Position = uView * (uModel * vec4(aPos, 1.0));
  gl_Position.z += uBias * gl_Position.w;
  vColor = aColor;
  vUv = aUv;
}`;
  // uGrid: the viewer's texel grid over paint on a model face, at the sheet's texel coordinates (vUv)
  const FRAGMENT = `#version 300 es
precision highp float;
in vec4 vColor; in vec2 vUv; uniform bool uGrid; out vec4 color;
void main() {
  vec3 c = vColor.rgb;
  if (uGrid) {
    vec2 w = fwidth(vUv);
    vec2 f = fract(vUv);
    if (f.x < w.x || f.y < w.y) c *= ${Viewer.GRID_DARKEN};
  }
  color = vec4(c * vColor.a, vColor.a);
}`;

  // How far in front of a cube's own faces each layer of the sketch is drawn, in the viewer's tie steps
  // (GLViewer.tieStep). The pieces lie in the faces' planes, never lifted off them, so the depth tie decides:
  // paint on a model face only half a step, so it covers its own face but not a face of a cube earlier in the
  // model in the same plane (the viewer shows that one in front); the voxels and the selection further; paint
  // on a voxel half a step in front of the voxel; edges in front of all, so they stay over paint. Triangles also
  // come one pixel's depth slope nearer (polygon offset): a piece's corners are other points of the plane than
  // its face's, so where the plane is seen at a grazing angle its depth differs by more than a few steps.
  const TIES = { facePaint: 0.5, sketch: 2, voxelPaint: 2.5, lines: 3 };
  const STRIDE = 9;                                  // floats per vertex: x, y, z, r, g, b, a, u, v

  let colors = null;
  matchMedia("(prefers-color-scheme: dark)").addEventListener("change", () => { colors = null; });
  const hex = (h) => [parseInt(h.slice(0, 2), 16) / 255, parseInt(h.slice(2, 4), 16) / 255, parseInt(h.slice(4, 6), 16) / 255];

  // The face brightness of the viewer's shader (render.shade) for a normal in the cube's frame, rounded to 1/256.
  function shadeOf(scene, matrix, normal) {
    let n = linear(matrix, normal);
    const len = Math.hypot(...n);
    n = len > 0 ? scale3(n, 1 / len) : normal;
    const s = scene.shade;
    const light = n[0] * n[0] * s.left_right + n[2] * n[2] * s.front_back + n[1] * n[1] * (n[1] > 0 ? s.top : s.bottom);
    return Math.floor(Math.min(1, light) * 256 + 0.5) / 256;
  }
  // A painted colour as the viewer shades a texel of the texture: rounded to the 8 bits it shows.
  const shadedTexel = (colour, s) => [...hex(colour).map((c) => Math.floor(c * 255 * s + 0.5) / 255), 1];

  const BOX_FACES = [[0, 1], [0, -1], [1, 1], [1, -1], [2, 1], [2, -1]];
  // The 4 corners of a box's face with outward normal (axis, sign).
  function boxFace(min, max, axis, sign) {
    const [a, b] = [0, 1, 2].filter((k) => k !== axis);
    const at = sign > 0 ? max[axis] : min[axis];
    return [[min[a], min[b]], [max[a], min[b]], [max[a], max[b]], [min[a], max[b]]].map(([pa, pb]) => {
      const p = [0, 0, 0];
      p[axis] = at; p[a] = pa; p[b] = pb;
      return p;
    });
  }
  function boxEdges(min, max) {
    const c = (i) => [(i & 1 ? max : min)[0], (i & 2 ? max : min)[1], (i & 4 ? max : min)[2]];
    const out = [];
    for (let i = 0; i < 8; i++) for (const bit of [1, 2, 4]) if (!(i & bit)) out.push(c(i), c(i | bit));
    return out;
  }

  // Everything to draw over one cube, in its own frame, [x, y, z, r, g, b, a, u, v] per vertex (u, v: the sheet's
  // texel coordinates of paint on a model face): the paint on model faces and on voxels, the voxels' and the
  // selection's triangles, and lines. Paint on a face turned away is left out, as the viewer culls the face (a
  // flat plane's two faces lie in one plane).
  function geometryOf(scene, i, matrix, layer, chosen, toward) {
    const facePaint = [], voxelPaint = [], tris = [], lines = [], faint = [];
    const push = (out, p, c, uv = [0, 0]) => out.push(p[0], p[1], p[2], c[0], c[1], c[2], c[3], uv[0], uv[1]);
    const cube = scene.cubes[i];
    const box = info(scene).boxes[i];
    for (const v of layer.voxels) {
      const min = v.from, max = add3(v.from, v.size);
      if (v.kind === "solid") {
        for (const [axis, sign] of BOX_FACES) {
          const n = [0, 0, 0];
          n[axis] = sign;
          const s = shadeOf(scene, matrix, n);
          const q = boxFace(min, max, axis, sign);
          for (const k of [0, 1, 2, 0, 2, 3]) push(tris, q[k], [colors.mark[0] * s, colors.mark[1] * s, colors.mark[2] * s, 1]);
        }
        for (const p of boxEdges(min, max)) push(lines, p, [0, 0, 0, 0.45]);
      } else {
        for (const p of boxEdges(min, max)) { push(lines, p, [...colors.mark.slice(0, 3), 1]); push(faint, p, [...colors.mark.slice(0, 3), 0.35]); }
      }
    }
    for (const p of layer.texels) {
      let q, uvs = [], normal, out;
      if (p.voxel) {                                // a face of a sketched voxel
        const [axis, sign] = AXIS_OF[p.face];
        normal = [0, 0, 0];
        normal[axis] = sign;
        q = boxFace(p.voxel, add3(p.voxel, [1, 1, 1]), axis, sign);
        out = voxelPaint;
      } else {
        const face = cube.faces.find((f) => f.face === p.face);
        if (!face) continue;
        normal = face.normal;
        const [u, v] = p.sheet;
        uvs = [[u, v], [u + 1, v], [u + 1, v + 1], [u, v + 1]];
        q = uvs.map((uv) => pointOf(face, uv));
        out = facePaint;
      }
      if (dot3(linear(matrix, normal), toward) <= 1e-9) continue;
      const c = shadedTexel(p.colour, shadeOf(scene, matrix, normal));
      for (const k of [0, 1, 2, 0, 2, 3]) push(out, q[k], c, uvs[k]);
    }
    if (chosen && chosen.whole) {
      const grow = 0.03;
      const edges = boxEdges(sub(box.min, [grow, grow, grow]), add3(box.max, [grow, grow, grow]));
      for (const p of edges) { push(lines, p, colors.accent); push(faint, p, [...colors.accent.slice(0, 3), 0.4]); }
    }
    // a selected cell: the accent, see-through; a cell taken out of a selected cube: outlined in grey
    const flat = (a) => box.max[a] - box.min[a] < 1e-6;
    // only cells this cube has: a model beside it may have a cube of the same name in another size
    const inside = (cell) => [0, 1, 2].every((a) => flat(a)
      || (cell[a] >= Math.floor(box.min[a] + 1e-6) && cell[a] < Math.ceil(box.max[a] - 1e-6)));
    const cellBox = (cell) => [[0, 1, 2].map((a) => (flat(a) ? box.min[a] : cell[a])),
      [0, 1, 2].map((a) => (flat(a) ? box.min[a] : cell[a] + 1))];
    for (const cell of chosen ? chosen.cells.filter(inside) : []) {
      const [min, max] = cellBox(cell);
      for (const [axis, sign] of BOX_FACES) {
        const q = boxFace(min, max, axis, sign);
        for (const k of [0, 1, 2, 0, 2, 3]) push(tris, q[k], [...colors.accent.slice(0, 3), 0.35]);
      }
      for (const p of boxEdges(min, max)) { push(lines, p, colors.accent); push(faint, p, [...colors.accent.slice(0, 3), 0.4]); }
    }
    for (const cell of chosen ? chosen.except.filter(inside) : []) {
      const [min, max] = cellBox(cell);
      for (const p of boxEdges(min, max)) push(lines, p, [...colors.muted.slice(0, 3), 1]);
    }
    return { facePaint, voxelPaint, tris, lines, faint };
  }

  function program(viewer) {
    if (!viewer.sketchProgram) {
      const gl = viewer.gl;
      const compiled = (() => {
        const p = gl.createProgram();
        for (const [type, source] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]]) {
          const s = gl.createShader(type);
          gl.shaderSource(s, source);
          gl.compileShader(s);
          gl.attachShader(p, s);
        }
        gl.linkProgram(p);
        return p;
      })();
      viewer.sketchProgram = {
        program: compiled, buffer: gl.createBuffer(),
        at: Object.fromEntries(["uView", "uModel", "uBias", "uGrid"].map((n) => [n, gl.getUniformLocation(compiled, n)])),
        pos: gl.getAttribLocation(compiled, "aPos"), color: gl.getAttribLocation(compiled, "aColor"),
        uv: gl.getAttribLocation(compiled, "aUv"),
      };
    }
    return viewer.sketchProgram;
  }

  // The layers on a scene: the sketch being drawn, and a saved note's sketch being shown, per cube index.
  function layersOn(scene) {
    const per = new Map();
    const addTo = (items, kind) => {
      for (const item of items) {
        const i = cubeIndex(scene, item);
        if (i === undefined) continue;
        if (!per.has(i)) per.set(i, { voxels: [], texels: [] });
        per.get(i)[kind].push(item);
      }
    };
    if (sk.model === scene.model) { addTo(sk.voxels, "voxels"); addTo(painted(), "texels"); }
    if (sk.shown && sk.shown.model === scene.model) { addTo(sk.shown.sketch.voxels, "voxels"); addTo(sk.shown.sketch.texels, "texels"); }
    return per;
  }

  function overlay(viewer, view, fr, options) {
    const scene = viewer.scene;
    if (viewer === slots[0].viewer) { Parts.follow(scene); syncTab(); }
    const per = layersOn(scene);
    const selected = new Map();
    scene.cubes.forEach((c, i) => { if (Parts.inSelection(c)) selected.set(i, Parts.ofCube(c)); });
    if (!per.size && !selected.size) return;
    if (!colors) {
      const stage = slots[0].stage;
      colors = { mark: Viewer.cssColor(stage, "--mark"), accent: Viewer.cssColor(stage, "--accent"),
        muted: Viewer.cssColor(stage, "--muted") };
    }
    const gl = viewer.gl, p = program(viewer);
    gl.useProgram(p.program);
    gl.uniformMatrix4fv(p.at.uView, false, view);
    gl.bindBuffer(gl.ARRAY_BUFFER, p.buffer);
    for (const [loc, n, offset] of [[p.pos, 3, 0], [p.color, 4, 3], [p.uv, 2, 7]]) {
      gl.enableVertexAttribArray(loc);
      gl.vertexAttribPointer(loc, n, gl.FLOAT, false, STRIDE * 4, offset * 4);
    }
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    gl.enable(gl.POLYGON_OFFSET_FILL);
    gl.polygonOffset(-1, 0);
    const draw = (data, mode) => {
      if (!data.length) return;
      gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(data), gl.STREAM_DRAW);
      gl.drawArrays(mode, 0, data.length / STRIDE);
    };
    for (const i of new Set([...per.keys(), ...selected.keys()])) {
      if (Parts.isHidden(scene.cubes[i])) continue;
      const matrix = cubeMatrix(viewer, i);
      const g = geometryOf(scene, i, matrix, per.get(i) || { voxels: [], texels: [] }, selected.get(i), fr.basis.toward);
      gl.uniformMatrix4fv(p.at.uModel, false, matrix);
      const tie = (steps) => gl.uniform1f(p.at.uBias, (i - steps) * viewer.tieStep);   // the viewer's bias is i steps
      gl.enable(gl.DEPTH_TEST);
      gl.depthFunc(gl.LEQUAL);
      // the opaque paint first, so the see-through selection blends over it
      tie(TIES.facePaint);
      gl.uniform1i(p.at.uGrid, options.grid ? 1 : 0);
      draw(g.facePaint, gl.TRIANGLES);
      gl.uniform1i(p.at.uGrid, 0);
      tie(TIES.voxelPaint);
      draw(g.voxelPaint, gl.TRIANGLES);
      tie(TIES.sketch);
      draw(g.tris, gl.TRIANGLES);
      tie(TIES.lines);
      draw(g.lines, gl.LINES);
      gl.depthFunc(gl.ALWAYS);                                // outlines and the selection also show faintly behind
      draw(g.faint, gl.LINES);
    }
    gl.depthFunc(gl.LESS);
    gl.disable(gl.BLEND);
    gl.disable(gl.POLYGON_OFFSET_FILL);
    for (const loc of [p.pos, p.color, p.uv]) gl.disableVertexAttribArray(loc);
  }
  for (const slot of slots) slot.viewer.overlay = overlay;

  // --- the toolbar and its panel -------------------------------------------------------------------------

  const icon = sketchIcon;
  const bar = el("div", { class: "sketchbar", role: "toolbar" });
  bar.setAttribute("aria-orientation", "vertical");
  const toolButtons = TOOLS.map(([id, feature]) => {
    const b = el("button", { type: "button", class: "sketchtool" }, icon(id));
    b.dataset.tool = id;
    b.addEventListener("click", () => { sk.tool = id; render(); });
    return [b, feature];
  });
  bar.append(...toolButtons.map(([b]) => b));

  // Beside the bar, one box each: the selection, the model changes (voxels and outlines), the texture changes
  // (painted texels, with the palette), and a saved note's sketch when one is shown. Each undoes its own steps.
  const panel = el("div", { class: "sketchboxes" });
  const small = (name, onClick) => {
    const b = el("button", { type: "button", class: "boxbutton" }, icon(name));
    b.addEventListener("click", onClick);
    return b;
  };
  function box(titleKey, undoKey, onUndo, clearKey, onClear) {
    const title = el("b");
    const info = el("span", { class: "boxinfo" });
    const undoB = small("undo", onUndo), clearB = small("clear", onClear);
    const body = el("div", { class: "boxbody" });
    const node = el("div", { class: "sketchbox", hidden: true }, el("div", { class: "boxhead" }, title, info, undoB, clearB), body);
    panel.append(node);
    return { node, title, info, body, undoB, clearB, titleKey, undoKey, clearKey };
  }
  const selBox = box("sk_box_sel", "sk_undo_sel", () => Parts.undo(), "sk_unselect", () => Parts.clear());
  const modelBox = box("sk_box_model", "sk_undo_model", () => undo("model"), "sk_clear_model", () => clear("model"));
  const textureBox = box("sk_box_texture", "sk_undo_texture", () => undo("texture"), "sk_clear_texture", () => clear("texture"));
  const shownBox = box("sk_of_note", null, null, "sk_hide", () => { sk.shown = null; render(); requestDraw(); drawSheet(); });
  shownBox.undoB.hidden = true;
  const palette = el("div", { class: "sketchpalette" });
  for (const node of [bar, panel]) {
    for (const kind of ["pointerdown", "pointerup", "click", "wheel"]) node.addEventListener(kind, (e) => e.stopPropagation());
  }
  document.querySelector(".modelpanes").append(bar, panel);

  const MAC = /Mac|iPhone|iPad/.test(navigator.platform || navigator.userAgent);

  function renderPalette() {
    palette.hidden = sk.tool !== "paint";
    if (palette.hidden) return;
    const rows = sk.ramps.map((r) => el("div", { class: "ramp" }, el("span", { class: "rampname", textContent: r.name }),
      ...r.colours.map((c, step) => swatch(c, `${r.name} ${step} · ${c}`,
        sk.colour && sk.colour.ramp === r.name && sk.colour.step === step,
        () => { sk.colour = { colour: c, ramp: r.name, step }; sk.vary = true; render(); }))));
    const custom = el("input", { type: "color", value: "#" + (sk.colour && !sk.colour.ramp ? sk.colour.colour : "808080") });
    custom.addEventListener("input", () => { sk.colour = { colour: custom.value.slice(1), ramp: null, step: null }; });
    custom.addEventListener("change", () => render());
    const vary = el("input", { type: "checkbox", checked: sk.vary, disabled: !sk.colour || !sk.colour.ramp });
    vary.addEventListener("change", () => { sk.vary = vary.checked; });
    palette.replaceChildren(...rows,
      el("label", { class: "field small" }, custom, " ", t("sk_custom"),
        ...(sk.colour && !sk.colour.ramp ? [el("span", { class: "notpalette", textContent: " · " + t("sk_not_palette") })] : [])),
      el("label", { class: "field small" }, vary, " ", t("sk_vary")));
  }

  function itemLine(item) {
    if (item.kind) {
      return el("li", { textContent: `${t(item.kind === "solid" ? "sk_solid" : "sk_outline_kind")} · ${item.cube} · ${item.face} · `
        + `(${item.from.join(", ")})` + (item.size.some((s) => s > 1) ? ` ${item.size.join("×")}` : "") });
    }
    const sw = el("i", { class: "dot" });
    sw.style.background = "#" + item.colour;
    const at = item.voxel ? `${t("sk_voxel_face")} (${item.voxel.join(", ")})` : `(${item.sheet.join(", ")})`;
    return el("li", {}, sw, ` ${item.cube} · ${item.face} · ${at} · `,
      item.ramp ? `${item.ramp} ${item.step}` : el("span", { class: "notpalette", textContent: t("sk_not_palette") }));
  }

  function countsText(voxels, texels) {
    const n = (kind) => voxels.filter((v) => v.kind === kind).reduce((a, v) => a + v.size[0] * v.size[1] * v.size[2], 0);
    return t("sk_counts", n("solid"), n("outline"), texels.length);
  }
  function modelCounts(voxels) {
    const n = (kind) => voxels.filter((v) => v.kind === kind).reduce((a, v) => a + v.size[0] * v.size[1] * v.size[2], 0);
    return t("sk_model_counts", n("solid"), n("outline"));
  }

  // A box's head and buttons; shown says whether the box is there at all.
  function fill(b, shown, info, canUndo, canClear, ...body) {
    b.node.hidden = !shown;
    if (!shown) return;
    b.title.textContent = b.titleKey === "sk_of_note" ? t("sk_of_note", sk.shown.number) : t(b.titleKey);
    b.info.textContent = info;
    if (b.undoKey) b.undoB.dataset.tip = t(b.undoKey, MAC ? "⌘Z" : "Ctrl+Z");
    b.clearB.dataset.tip = t(b.clearKey);
    b.undoB.disabled = !canUndo;
    b.clearB.disabled = !canClear;
    for (const x of [b.undoB, b.clearB]) x.setAttribute("aria-label", x.dataset.tip || "");
    b.body.replaceChildren(...body);
  }

  function renderBoxes() {
    const name = Parts.summary();
    fill(selBox, Boolean(name) || (sk.tool === "select" && Parts.canUndo()), "", Parts.canUndo(), Boolean(name),
      el("div", { class: "boxtext", textContent: name || t("sk_nothing_selected") }));
    const geometry = sk.tool === "voxel" || sk.tool === "outline";
    fill(modelBox, sk.voxels.length > 0 || geometry || canUndo("model"), sk.voxels.length ? modelCounts(sk.voxels) : "",
      canUndo("model"), sk.voxels.length > 0,
      ...(sk.voxels.length ? [el("ul", { class: "sketchlist" }, ...sk.voxels.map(itemLine))] : [el("div", { class: "boxtext muted", textContent: t("sk_model_hint") })]));
    renderPalette();
    const texels = painted();
    fill(textureBox, texels.length > 0 || sk.tool === "paint" || canUndo("texture"),
      texels.length ? t("sk_texture_counts", texels.length) : "", canUndo("texture"), texels.length > 0,
      ...(palette.hidden ? [] : [palette]),
      ...(texels.length ? [el("ul", { class: "sketchlist" }, ...texels.map(itemLine))] : []));
    const s = sk.shown && sk.shown.sketch;
    fill(shownBox, Boolean(s), s ? countsText(s.voxels, s.texels) : "", false, true,
      ...(s ? [el("ul", { class: "sketchlist" }, ...s.voxels.map(itemLine), ...s.texels.map(itemLine))] : []));
    panel.hidden = [selBox, modelBox, textureBox, shownBox].every((b) => b.node.hidden);
  }

  function render() {
    for (const [b, feature] of toolButtons) {
      b.disabled = Boolean(feature) && !tabHas(feature);
      b.setAttribute("aria-pressed", String(sk.tool === b.dataset.tool));
      b.dataset.tip = t("tool_" + b.dataset.tool);            // shown at once on hover (helpers.js)
      b.setAttribute("aria-label", b.dataset.tip);
    }
    renderBoxes();
  }

  // A tool of another tab falls back to the note tool when the tab changes.
  function syncTab() {
    if (state.tab === sk.tab) return;
    sk.tab = state.tab;
    const feature = TOOLS.find(([id]) => id === sk.tool)[1];
    if (feature && !tabHas(feature)) sk.tool = "note";
    render();
  }

  // --- the note box ---------------------------------------------------------------------------------------

  const line = el("div", { class: "notesketch", hidden: true });
  $("notebox").querySelector(".row").before(line);
  const selLine = el("div", { class: "notesketch", hidden: true });
  line.after(selLine);
  function noteLine() {
    const p = state.pending;
    selLine.hidden = !p || p.kind !== "model" || !Parts.any();
    if (!selLine.hidden) selLine.textContent = t("sk_sel_with_note", Parts.summary());
    line.hidden = empty() || !p;
    if (line.hidden) return;
    line.textContent = p.kind !== "model" ? t("sk_not_here") : p.model !== sk.model ? t("sk_other_model", sk.model)
      : t("sk_with_note", countsText(sk.voxels, painted()));
    line.classList.toggle("off", p.kind !== "model" || p.model !== sk.model);
  }
  new MutationObserver(noteLine).observe($("notebox"), { attributes: true, attributeFilter: ["hidden"] });
  new MutationObserver(noteLine).observe($("notewhere"), { childList: true, characterData: true, subtree: true });

  // The sketch as the note sends it, when it is on the note's model, and the selection with a note on the model.
  function noteFields(p) {
    if (p.kind !== "model") return {};
    const fields = Parts.any() ? { selection: Parts.noteSelection() } : {};
    if (!empty() && p.model === sk.model) fields.sketch = { voxels: sk.voxels, texels: painted() };
    return fields;
  }

  function saved(body) {
    if (!body.sketch) return;
    Object.assign(sk, { model: "", voxels: [], texels: [], history: [] });
    changed();
  }

  function showNote(note) {
    sk.shown = note.sketch && note.model ? { number: note.number, model: note.model, sketch: note.sketch } : null;
    render();
    requestDraw();
    drawSheet();
  }

  document.addEventListener("keydown", (e) => {
    if (e.key.toLowerCase() !== "z" || !(MAC ? e.metaKey : e.ctrlKey) || e.shiftKey || $("modelpane").hidden) return;
    if (e.target.closest("input, textarea, select, [contenteditable]") || document.querySelector("dialog[open]")) return;
    e.preventDefault();
    undo();
  });
  for (const lang of ["lang-en", "lang-de"]) $(lang).addEventListener("click", () => { render(); noteLine(); });

  api("GET", "/api/palettes").then((ramps) => { sk.ramps = ramps; render(); }).catch((err) => setStatus(err.message));
  render();

  return { click, sheetClick, drawSheet: drawSheetOverlay, noteFields, saved, showNote,
    selectionChanged: () => { render(); noteLine(); drawSheet(); } };
}
