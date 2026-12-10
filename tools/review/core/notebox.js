// The note box: what a note is on and the box that writes it. A click on the model, the texture sheet or a reference
// image starts a note on that point, a shift-click adds a point to the open note; the box also takes further
// instructions for an answered note, and keeps where the reviewer was when it opened.

import { state, pipeline, tabHas } from "./state.js";
import { t, tr } from "./i18n.js";
import { $, el, api, query, setStatus, placeMarkerAt, hideMarker, imagePixel } from "./helpers.js";
import * as Viewer from "./viewer.js";
import { attachImages } from "./attach.js";
import { slots, shotOf, requestDraw, frameIndex } from "./models.js";
import { stop, currentAnimation } from "./animation.js";
import { loadNotes } from "./notes.js";
import { agentWoken, loadAgent } from "./agent.js";
import { drawMarks, closeLightbox, sheetTab } from "./pictures.js";
import { Parts } from "./parts.js";
import { Editor } from "./editor.js";

// --- the note box ------------------------------------------------------------------------------

export function describe(note) {
  const target = note.target;
  const named = target && pipeline.describeTarget(target);       // a target of the pipeline's own (a mob's card table)
  if (named) return named;
  if (target && target.kind === "heading") return t("where_heading", target.file, tr(target.heading));
  if (note.choice) return t("choice_title");
  if (note.questions) return t("q_note");
  // the first of its points (on the model, then the texture sheet, then reference images) and how many it has
  const p = note.point, sheet = note.sheet || [], refs = refPoints(note);
  const where = p ? t("where_point", p.part || "(no group)", p.cube, p.face, p.texel.join(", "))
    : sheet.length ? sheetWhere(sheet[0].sheet, sheet[0].faces)
    : refs.length ? t("where_ref", refs[0].file, refs[0].pixel.join(", ")) : null;
  if (!where) return t("where_general") + selectedText(note);
  const n = notePoints(note).length + sheet.length + refs.length;
  return (n > 1 ? `${where} · ${t(n === sheet.length ? "n_texels" : "n_points", n)}` : where) + selectedText(note);
}

// The points of reference images a note is on: its target's, then the further ones (shift-clicks).
export function refPoints(note) {
  return [...(note.target && note.target.kind === "ref" ? [note.target] : []), ...(note.refs || [])];
}

// The selection kept with a note, as a short tail of its description.
export function selectedText(note) {
  return note.selection && note.selection.length && Parts ? ` · ${t("selected_with", Parts.summary(note.selection))}` : "";
}

// The points of the model a note is on: several when the reviewer shift-clicked, else its one point.
export function notePoints(note) {
  return note.points && note.points.length ? note.points : note.point ? [note.point] : [];
}

// Whether two cameras show the model the same way, whatever the size of the viewer, its grid and its shading.
export function samePose(a, b) {
  return Object.keys({ ...a, ...b }).every((k) => ["width", "height", "grid", "flat"].includes(k) || a[k] === b[k]);
}

// A texel of the texture sheet and the faces it lies on, in words.
export function sheetWhere(texel, faces) {
  const names = faces.map((f) => `${f.part || "(no group)"}/${f.cube} ${f.face}`).join(", ");
  return t("where_sheet", texel.join(", "), names || t("sheet_no_face"));
}

// The note box's line saying what the note is on, with a counter when it is on several points or texels.
export function showWhere(text, count, unit = "n_points") {
  const where = $("notewhere");
  where.replaceChildren(text);
  if (count > 1) where.append(" ", el("span", { class: "count", textContent: t(unit, count) }));
}

// The note box stays open, with its text, through turning, zooming, other views and tabs, playing and
// rebuilds, until it is saved or cancelled. Opened again while open (a click on the model, say), it keeps
// its text and place and only changes what the note is on. The same box takes further instructions for an
// answered note (kind instruct); while it does, a click elsewhere does not turn them into a new note.
export function openNoteBox(pending, where, e) {
  if (instructing() && pending.kind !== "instruct") return;
  const box = $("notebox");
  const wasOpen = !box.hidden;
  hideMarker();
  state.markNote = null;
  state.shownNote = null;
  state.pending = pending;
  pending.view = noteView(pending);
  $("notewhere").textContent = where;
  if (!wasOpen) {
    const x = e ? e.clientX + 12 : 24, y = e ? e.clientY + 12 : 72;
    box.style.left = Math.max(8, Math.min(x, window.innerWidth - 360)) + "px";
    box.style.top = Math.max(8, Math.min(y, window.innerHeight - 260)) + "px";
  }
  box.hidden = false;
  if (!wasOpen) {                                    // all of it inside the window, at its real size
    box.style.left = Math.max(8, Math.min(box.offsetLeft, window.innerWidth - box.offsetWidth - 8)) + "px";
    box.style.top = Math.max(8, Math.min(box.offsetTop, window.innerHeight - box.offsetHeight - 8)) + "px";
  }
  $("notetext").focus();
}

// The box can be dragged by anything in it that is not a field, a button or a link (its line saying where the
// note is, its edges); it stays inside the window.
{
  const box = $("notebox");
  let drag = null;
  box.addEventListener("pointerdown", (e) => {
    if (e.button !== 0 || e.target.closest("textarea, input, button, a, select, label, img")) return;
    e.preventDefault();
    const r = box.getBoundingClientRect();
    drag = { dx: e.clientX - r.left, dy: e.clientY - r.top };
    box.setPointerCapture(e.pointerId);
    box.classList.add("moving");
  });
  box.addEventListener("pointermove", (e) => {
    if (!drag) return;
    const w = box.offsetWidth, h = box.offsetHeight;
    box.style.left = Math.max(0, Math.min(e.clientX - drag.dx, window.innerWidth - w)) + "px";
    box.style.top = Math.max(0, Math.min(e.clientY - drag.dy, window.innerHeight - h)) + "px";
  });
  const end = () => { drag = null; box.classList.remove("moving"); };
  box.addEventListener("pointerup", end);
  box.addEventListener("pointercancel", end);
}

export function instructing() { return !$("notebox").hidden && Boolean(state.pending) && state.pending.kind === "instruct"; }

// Closes the box (saved or cancelled); its text goes with it.
export function hideNoteBox() {
  $("notebox").hidden = true;
  $("notetext").value = "";
  noteImages.clear();
  hideMarker();
  state.pending = null;
  state.markNote = null;
  requestDraw();
  drawMarks();
}

// --- points of a note ---------------------------------------------------------------------------
// A plain click on the model, the texture sheet (Note tool) or a reference image starts a note on that point. A
// shift-click adds a point to the open note, wherever it is: on the model (all its points in one view), on the
// sheet or on any reference, beside the model or enlarged. Only clicks into the pictures count: tabs, bars and
// buttons around them change nothing, so another window's tab can be brought up between shift-clicks.

// The open note a shift-click adds to: one on the model or on a reference that already has a point; else null.
export function addingTo(e, model = null) {
  const p = state.pending;
  if (!e || !e.shiftKey || $("notebox").hidden || !p || !["model", "ref"].includes(p.kind)) return null;
  Object.assign(p, { points: p.points || [], texels: p.texels || [], refs: p.refs || [] });
  if (!p.points.length && !p.texels.length && !p.refs.length) return null;
  return !model || !p.model || p.model === model ? p : null;
}
const MAX_PLACES = 20;                 // of each kind: as MAX_POINTS in review.py and sketch.MAX_SHEET

// What the open note is on, in its line: its first point and how many it has.
export function showPending() {
  const p = state.pending;
  const found = p.points.filter((q) => q.point);
  const scene = slots.map((s) => s.scene).find((sc) => sc && sc.model === p.model);
  const [u, v] = p.texels[0] || [];
  const where = found.length ? `${p.model} › ${describe({ point: found[0].point })}`
    : p.texels.length ? `${p.model} › ${sheetWhere([u, v], scene ? sheetFaces(scene, u, v) : [])}`
    : p.refs.length ? describe({ target: { kind: "ref", ...p.refs[0] } }) : t("nothing_here");
  const n = found.length + p.texels.length + p.refs.length;
  showWhere(where, n, n === p.texels.length ? "n_texels" : "n_points");
  drawMarks();
}

// A click on the model at (x, y) CSS pixels of its viewer: the server's renderer looks up the point
// for the same camera at the same size.
export async function openModelNote(slot, x, y, e) {
  if (instructing()) return;
  const playing = state.playing;                  // as it was when clicked; the click stops it
  stop();
  const model = slot.model();
  const { scale, camera } = shotOf(slot);
  const pixel = [Math.floor(x * scale), Math.floor(y * scale)];
  const adding = addingTo(e, model);
  if (adding && adding.points.length) {
    if (!samePose(adding.camera, camera)) {
      showWhere(t("points_one_view"), 0);
      return;
    }
    if (adding.camera.width !== camera.width || adding.camera.height !== camera.height) {
      // the same view at another size (the window changed): the earlier points' pixels at this size
      for (const q of adding.points) {
        if (!q.point) continue;
        const [px, py] = Viewer.project(slot.fr, q.point.position);
        q.pixel = [Math.floor(px * scale), Math.floor(py * scale)];
      }
      adding.camera = camera;
    }
    if (adding.points.length >= MAX_PLACES || adding.points.some((q) => q.pixel[0] === pixel[0] && q.pixel[1] === pixel[1])) return;
  } else if (adding) {
    Object.assign(adding, { kind: "model", model, camera, playing });     // its first point on the model
  } else {
    openNoteBox({ kind: "model", model, pixel, camera, playing, points: [], texels: [], refs: [] }, t("looking_up"), e);
    placeMarkerAt(slot.stage, x, y);
  }
  const pending = state.pending;
  const entry = { pixel, point: null };
  pending.points.push(entry);
  $("notetext").focus();
  try {
    const point = await api("GET", "/api/pick?" + query({ ...camera, x: pixel[0], y: pixel[1] }, model));
    if (state.pending !== pending) return;
    entry.point = point;
    if (!point) pending.points.splice(pending.points.indexOf(entry), 1);
    const found = pending.points.filter((q) => q.point);
    pending.pixel = found.length ? found[0].pixel : null;
    pending.point = found.length ? found[0].point : null;
    showPending();
    if (!found.length) hideMarker();
    requestDraw();
  } catch (err) {
    pending.points.splice(pending.points.indexOf(entry), 1);
    showWhere(t("lookup_failed", err.message), 0);
  }
}

// A click with the Note tool on texel (u, v) of the texture sheet: a note on the model at that texel, with the
// faces it lies on.
export function openSheetNote(u, v, e) {
  if (instructing()) return;
  const scene = slots[0].scene;
  const camera = shotOf(slots[0]).camera;
  const adding = addingTo(e, scene.model);
  if (adding) {
    if (adding.texels.length >= MAX_PLACES || adding.texels.some(([a, b]) => a === u && b === v)) return;
    if (!adding.model) Object.assign(adding, { kind: "model", model: scene.model, pixel: null, camera });
    adding.texels.push([u, v]);
  } else {
    openNoteBox({ kind: "model", model: scene.model, pixel: null, camera, points: [], texels: [[u, v]], refs: [] }, "", e);
  }
  showPending();
  $("notetext").focus();
}

// The faces whose rectangle on the sheet holds texel (u, v).
export function sheetFaces(scene, u, v) {
  const found = [];
  for (const cube of scene.cubes) {
    for (const f of cube.faces) {
      const [u0, v0, u1, v1] = f.rect;
      if (u >= u0 && u < u1 && v >= v0 && v < v1) found.push({ part: cube.part, cube: cube.name, face: f.face });
    }
  }
  return found;
}

// A click on a reference image, beside the model or enlarged.
export function openRefNote(ref, img, e) {
  if (instructing()) return;
  const spot = { file: ref.file, pixel: imagePixel(img, e, img.naturalWidth, img.naturalHeight) };
  const adding = addingTo(e);
  if (adding) {
    if (adding.refs.length >= MAX_PLACES || adding.refs.some((r) => r.file === spot.file && r.pixel.join() === spot.pixel.join())) return;
    adding.refs.push(spot);
  } else {
    openNoteBox({ kind: "ref", points: [], texels: [], refs: [spot] }, "", e);
  }
  showPending();
  $("notetext").focus();
}

$("general").addEventListener("click", () => {
  const general = state.info && state.info.model && tabHas("model")
    ? { kind: "model", model: state.model, pixel: null, camera: shotOf(slots[0]).camera } : { kind: "general" };
  openNoteBox(general, t("where_general"), null);
});
$("notecancel").addEventListener("click", hideNoteBox);
document.addEventListener("keydown", (e) => {
  if (e.key !== "Escape" || document.querySelector("dialog[open]")) return;
  if (!$("notebox").hidden) hideNoteBox();
  else if (!$("lightbox").hidden) closeLightbox();
});

$("notebox").addEventListener("submit", async (e) => {
  e.preventDefault();
  const text = $("notetext").value.trim();
  const p = state.pending;
  if (!text || !p) return;
  if (p.kind === "instruct") {
    try {
      const attachments = await noteImages.upload();
      await api("POST", `/api/notes/${p.number}`, { status: "open", text, attachments });
      hideNoteBox();
      agentWoken();
      await loadNotes();
      setTimeout(loadAgent, 800);
    } catch (err) {
      setStatus(t("err_save", err.message));
    }
    return;
  }
  // the stage the note belongs to is the pipeline's (the mob: a note on the model that of the tab it was written on)
  const body = { text, stage: pipeline.noteStage(p) };
  if (p.kind === "model") Object.assign(body, { model: p.model, camera: p.camera, pixel: p.pixel });
  const picked = p.kind === "model" ? (p.points || []).filter((q) => q.point) : [];
  if (picked.length > 1) body.pixels = picked.map((q) => q.pixel);
  if (p.texels && p.texels.length) body.texels = p.texels;
  if (p.kind === "ref") body.target = { kind: "ref", ...p.refs[0] };
  const refs = p.kind === "ref" ? p.refs.slice(1) : p.refs || [];
  if (refs.length) body.refs = refs;
  if (p.kind === "heading") body.target = { kind: "heading", file: p.file, heading: p.heading };
  if (p.kind === "card") body.target = { kind: "card", table: p.table };
  if (p.view) body.view = p.view;
  Object.assign(body, pipeline.noteFields(p));              // a target of the pipeline's own (an item's texels)
  if (Editor) Object.assign(body, Editor.noteFields(p));    // the sketch, if one goes with this note
  try {
    body.attachments = await noteImages.upload();
    await api("POST", "/api/notes", body);
    if (Editor) Editor.saved(body);
    hideNoteBox();
    agentWoken();
    await loadNotes();
    setTimeout(loadAgent, 800);                     // the agent stops waiting when it gets the note
  } catch (err) {
    setStatus(t("err_save", err.message));
  }
});

// --- where a note was written ---------------------------------------------------------------------

// Where the reviewer was when the note box opened, kept with the note: the tab, whether the animation played
// and the frame shown, whether its loop section was held, the texture sheet or a model beside, and whether a
// reference image was enlarged. What the animation was played over is in the note's camera (layerShot).
export function noteView(pending) {
  const view = { tab: state.tab, playing: Boolean(pending.playing ?? state.playing),
    sheet: Boolean(state.sheet && sheetTab(state.tab)), compare: tabHas("model") && state.compare || null };
  if (pending.kind === "ref") view.ref = $("lightbox").hidden ? "beside" : "enlarged";
  const frames = slots[0] && slots[0].frames;
  if (pending.kind === "model" && state.animation && frames) Object.assign(view, { frame: frameIndex(frames), fps: frames.fps });
  if (pending.kind === "model" && state.hold && currentAnimation() && currentAnimation().section) view.held = true;
  return view;
}

// The box's images; Shift+Enter sends the note, Enter alone starts a new line.
const noteImages = attachImages($("notetext"), $("notebox"));

$("notetext").addEventListener("keydown", (e) => {
  if (e.key !== "Enter" || !e.shiftKey || e.isComposing) return;
  e.preventDefault();
  $("notebox").requestSubmit();
});
