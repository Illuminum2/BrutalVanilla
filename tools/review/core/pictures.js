// The pictures beside the model: the texture sheet, the reference images (each a window of its own, tiles.js, or
// enlarged in the lightbox), and the marks of a note's points on them.

import { state, tabHas } from "./state.js";
import { t, tr } from "./i18n.js";
import { $, el, api, query, panZoom } from "./helpers.js";
import { Tiles } from "./tiles.js";
import { slots } from "./models.js";
import { refPoints, openSheetNote, openRefNote } from "./notebox.js";
import { Editor } from "./editor.js";

// --- the texture sheet ---------------------------------------------------------------------------

// The texture of the shown model, enlarged with whole pixels, and the faces' rectangles over it; the sketch's
// painted texels and the selection are drawn on it too (Editor.drawSheet), and the sketch tools work on it.
let sheetImage = null;                // {key, img}: the texture last loaded for the sheet
let sheetView = null;

// The sheet's window, once the tiles are laid out (page.js).
export function initSheet() {
  sheetView = panZoom($("sheetpane").querySelector(".refbody"), $("sheetwrap"));
  Tiles.define("sheet", {
    body: $("sheetpane"), icon: "sheet",
    label: () => {
      const scene = slots[0].scene;
      return scene ? `${t("sheet")} · ${scene.model.replace(/\.bbmodel$/, "")}` : t("sheet");
    },
    onClose: () => { state.sheet = false; showSheet(); },
    onShow: () => drawSheet(),
  });

  // A click on the sheet: the texel under it, for the sketch tools (select, paint, erase) or a note.
  $("sheetcanvas").addEventListener("click", (e) => {
    if (!sheetImage) return;
    const canvas = $("sheetcanvas"), r = canvas.getBoundingClientRect();
    const u = Math.floor((e.clientX - r.left) / r.width * sheetImage.img.width);
    const v = Math.floor((e.clientY - r.top) / r.height * sheetImage.img.height);
    if (!Editor || !Editor.sheetClick(slots[0], u, v, e)) openSheetNote(u, v, e);
  });
  $("sheetreset").addEventListener("click", () => sheetView.reset());
}

// The tabs where the model has its texture (pipeline.tabs): the sheet can be opened there.
export function sheetTab(tab) { return tabHas("texture", tab); }

export function showSheet() {
  const scene = slots[0].scene;
  const show = state.sheet && sheetTab(state.tab) && scene && scene.texture;
  const opening = show && !Tiles.isOpen("sheet");
  $("sheet").setAttribute("aria-pressed", String(Boolean(show)));
  if (!show) { if (Tiles.isOpen("sheet")) Tiles.close("sheet"); return; }
  if (opening) { sheetView.reset(); Tiles.open("sheet"); } else Tiles.relabel();
  const key = `${scene.model}@${scene.stamp}`;
  if (sheetImage && sheetImage.key === key) { drawSheet(); return; }
  const img = new Image();
  img.onload = () => { sheetImage = { key, img }; drawSheet(); drawMarks(); };     // marks too while it is behind a tab
  img.src = "/api/texture?" + query({ v: scene.stamp }, scene.model);
}

export function drawSheet() {
  const scene = slots[0].scene;
  if (!Tiles.isOpen("sheet") || $("sheetpane").hidden || !sheetImage || !scene) return;
  const img = sheetImage.img;
  const canvas = $("sheetcanvas");
  const box = $("sheetpane").querySelector(".refbody").getBoundingClientRect();
  const fit = Math.min((box.width - 24) / img.width, (box.height - 24) / img.height);
  const scale = Math.max(4, Math.floor(fit));
  canvas.width = img.width * scale;
  canvas.height = img.height * scale;
  canvas.style.width = Math.max(1, img.width * Math.min(scale, fit)) + "px";     // fitted; whole pixels when it can
  canvas.style.height = Math.max(1, img.height * Math.min(scale, fit)) + "px";
  const g = canvas.getContext("2d");
  g.imageSmoothingEnabled = false;
  g.drawImage(img, 0, 0, canvas.width, canvas.height);
  if ($("uvlines").checked) {
    g.strokeStyle = getComputedStyle(document.body).getPropertyValue("--mark").trim() || "#d1237c";
    g.lineWidth = 1;
    for (const cube of scene.cubes) {
      for (const f of cube.faces) {
        const [u0, v0, u1, v1] = f.rect;
        g.strokeRect(u0 * scale + 0.5, v0 * scale + 0.5, (u1 - u0) * scale - 1, (v1 - v0) * scale - 1);
      }
    }
  }
  if (Editor) Editor.drawSheet(g, scene, scale);
  drawMarks();
  $("sheetcap").textContent = `${scene.model} · ${t("sheet_cap", img.width, img.height)}`;
}

// --- marks on the pictures ---------------------------------------------------------------------

// The points of the open note, else of the note shown, on the texture sheet and the reference images: a ring
// each, in a layer over the picture inside what zooms and pans, so it stays on its point; it keeps its size on
// screen at every zoom (--zoom, set by panZoom). The model's points are drawn with its overlays (drawOverlays).
const refWindows = new Map();         // file -> {ref, body, wrap, img, cap, view}: the references beside the model
let lightRef = null;                  // the reference enlarged, if the large image is one

export function drawMarks() {
  const p = state.pending && ["model", "ref"].includes(state.pending.kind) ? state.pending : null;
  const n = p ? null : state.shownNote;
  const model = p ? p.model : n && n.model;
  const texels = p ? p.texels || [] : n && n.sheet ? n.sheet.map((q) => q.sheet) : [];
  const refs = p ? p.refs || [] : n ? refPoints(n) : [];
  const scene = slots[0] && slots[0].scene;
  if (sheetImage) setMarks($("sheetwrap"), scene && scene.model === model ? texels : [], sheetImage.img);
  for (const [file, w] of refWindows) refMarks(w.wrap, w.img, file, refs);
  refMarks($("lightwrap"), $("lightimg"), lightRef && lightRef.file, refs);
}

function refMarks(wrap, img, file, refs) {
  const points = refs.filter((r) => r.file === file).map((r) => r.pixel);
  if (points.length && !(img.complete && img.naturalWidth)) img.addEventListener("load", drawMarks, { once: true });
  else setMarks(wrap, points, img);
}

// Rings at pixels (x, y) of a picture of w x h pixels (an image or the sheet's texture).
function setMarks(wrap, points, { naturalWidth: w, naturalHeight: h }) {
  let layer = wrap.querySelector(":scope > .marks");
  if (!layer) wrap.append(layer = el("div", { class: "marks" }));
  layer.replaceChildren(...points.map(([x, y]) =>
    el("div", { class: "marker", style: `left: ${(x + 0.5) * 100 / w}%; top: ${(y + 0.5) * 100 / h}%` })));
}

// --- references --------------------------------------------------------------------------------

export function refUrl(file) { return "/refs/" + encodeURIComponent(file); }

export function caption(ref) {
  const cap = el("span", { textContent: ref.file });
  if (ref.source) {
    cap.append(" · ");
    if (/^https?:\/\//.test(ref.source)) {
      const a = el("a", { href: ref.source, textContent: ref.source, target: "_blank", rel: "noopener noreferrer" });
      a.addEventListener("click", (e) => e.stopPropagation());
      cap.append(a);
    } else {
      cap.append(ref.source);
    }
  }
  if (ref.licence) cap.append(" · " + ref.licence);
  if (ref.note) cap.append(" · " + tr(ref.note));
  return cap;
}

export async function loadRefs() {
  const refs = await api("GET", "/api/refs");
  if (JSON.stringify(refs) === JSON.stringify(state.refs)) return;
  state.refs = refs;
  for (const [file, w] of refWindows) {            // a reference that is gone closes; the others take its news
    const now = refs.find((r) => r.file === file);
    if (now) { w.ref = now; w.cap.replaceChildren(caption(now)); } else if (Tiles.isOpen("ref:" + file)) Tiles.close("ref:" + file, true);
  }
  Tiles.forget((id) => id === "sheet" || refs.some((r) => "ref:" + r.file === id));
  renderRefs();
  drawMarks();
}

// The thumbnails of the concept and of the model view.
export function renderRefs() {
  const refs = state.refs;
  $("refsnone").hidden = refs.length > 0;
  $("refshint").hidden = refs.length === 0;
  $("galleryhint").textContent = refs.length ? t("gallery_hint") : t("refs_none");
  const thumbs = $("refs");
  const gallery = $("gallery");
  thumbs.textContent = gallery.textContent = "";
  for (const ref of refs) {
    const thumb = el("img", { src: refUrl(ref.file), alt: ref.file, title: ref.file });
    thumb.addEventListener("click", () => showRefBeside(ref));
    thumbs.append(thumb);
    const img = el("img", { src: refUrl(ref.file), alt: ref.file, loading: "lazy" });
    img.addEventListener("click", () => showLightbox(refUrl(ref.file), caption(ref), ref));
    gallery.append(el("figure", {}, img, el("figcaption", { textContent: ref.note ? tr(ref.note) : ref.file })));
  }
}

const lightView = panZoom($("lightbox"), $("lightwrap"));
$("lightreset").addEventListener("click", () => lightView.reset());

// Each reference opened beside the model is a window of its own (a tile's tab, tiles.js), made the first time:
// its caption, Enlarge and Reset view over the image, which zooms and pans; a click on the image writes a note.
function refWindow(ref) {
  if (refWindows.has(ref.file)) return refWindows.get(ref.file);
  const img = el("img", { alt: "", draggable: false });
  const wrap = el("div", { class: "refwrap" }, img);
  const cap = el("span", { class: "refcap" });
  const enlarge = el("button", { type: "button", class: "quiet", textContent: t("enlarge") });
  const reset = el("button", { type: "button", class: "quiet resetview", textContent: t("reset_view"), title: t("reset_view_hint") });
  for (const [b, key] of [[enlarge, "enlarge"], [reset, "reset_view"]]) b.dataset.i18n = key;
  reset.dataset.i18nTitle = "reset_view_hint";
  const body = el("div", {}, el("div", { class: "refhead" }, cap, enlarge, reset), el("div", { class: "refbody" }, wrap));
  const w = { ref, body, wrap, img, cap, view: panZoom(body.querySelector(".refbody"), wrap) };
  img.addEventListener("click", (e) => openRefNote(w.ref, img, e));
  enlarge.addEventListener("click", () => showLightbox(refUrl(w.ref.file), caption(w.ref)));
  reset.addEventListener("click", () => w.view.reset());
  const id = "ref:" + ref.file;
  Tiles.define(id, { body, icon: "ref", label: () => w.ref.file,
    onClose: () => Tiles.close(id, true) });
  refWindows.set(ref.file, w);
  return w;
}

// Opens a reference beside the model, or brings its tab to the front; its window, for marking a point.
export function showRefBeside(ref) {
  const w = refWindow(ref);
  const opening = !Tiles.isOpen("ref:" + ref.file);
  w.ref = ref;
  if (opening) w.view.reset();
  if (!w.img.src.endsWith(refUrl(ref.file))) w.img.src = refUrl(ref.file);
  w.cap.replaceChildren(caption(ref));
  Tiles.open("ref:" + ref.file);
  return w;
}

// A large image; with a reference, a click on a point of it writes a note there.
export function showLightbox(src, text, ref = null) {
  lightRef = ref;
  lightView.reset();
  $("lightimg").src = src;
  $("lightcap").replaceChildren(text);
  $("lightwrap").classList.toggle("pointable", Boolean(ref));
  $("lightbox").hidden = false;
  drawMarks();
}

export function closeLightbox() {
  $("lightbox").hidden = true;
}

$("lightbox").addEventListener("click", (e) => {
  if (lightRef && e.target === $("lightimg")) openRefNote(lightRef, $("lightimg"), e);
  else if (!e.target.closest("a, button")) closeLightbox();
});

// The references a note has points on, each beside the model; the first one's tab in front.
export function showRefsBeside(note) {
  const files = [...new Set(refPoints(note).map((r) => r.file))];
  for (const file of files.reverse()) showRefBeside(refOf(file));
}

export function refOf(file) { return state.refs.find((r) => r.file === file) || { file }; }
