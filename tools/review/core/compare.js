// The before and after of a note's answered round, in one dialog: side by side, swipe or flip, zoomed in on what
// changed.

import { state, pipeline } from "./state.js";
import { t, tr } from "./i18n.js";
import { $, el, panZoom } from "./helpers.js";
import { notePoints } from "./notebox.js";
import { noteRounds, pictureRounds, shotUrl } from "./notes.js";

// One view with a round's before and after, the latest answered round first; a thread's earlier rounds are a
// step back. Three ways to look at them: side by side (stacked on a narrow window), swipe (the after picture
// over the before, cut at a line that is dragged) and flip (one picture at a time, in the same place). Both
// pictures zoom and pan together, and the view starts on the pixels that differ, found here from the two
// pictures (the note's points count too); Mark changes colours them over the faded picture.
const MIN_FRAME = 160;          // picture pixels the view on the change shows at least, across and down
export const comparing = {
  note: null, round: 0,
  mode: "pair",                 // pair, swipe or flip; kept from note to note
  marks: false,                 // the pixels that differ are coloured
  flipped: false,               // flip shows the after picture
  split: 0.5,                   // where the swipe line is, of the view's width
  src: "",                      // the after picture's URL: the round whose pictures are loaded
  load: 0,                      // counts loads, so that a late one for another round is dropped
  missing: { before: false, after: false },
  found: null,                  // what comparePictures found, once both pictures are loaded
  view: null,                   // {cx, cy, s}: the picture pixel at the centre of each view, screen pixels per pixel
};

// The two views; the second shows the after picture beside the first's before, and is hidden otherwise. Each
// zooms and pans with panZoom, and the other follows.
const cmpPanes = [1, 2].map((n) => {
  const area = $("cmparea" + n), content = area.querySelector(".cmpcontent");
  const pane = { area, content, before: content.querySelector(".before"), after: content.querySelector(".after"),
    marks: content.querySelector(".marks"), left: area.querySelector(".left"), right: area.querySelector(".right"),
    missing: area.querySelector(".missing") };
  pane.zoom = panZoom(area, content, (v) => {
    comparing.view = { cx: (area.clientWidth / 2 - v.x) / v.s, cy: (area.clientHeight / 2 - v.y) / v.s, s: v.s };
    placeViews();
  });
  return pane;
});

export function openCompare(note, round) {
  const rounds = pictureRounds(note);
  comparing.note = note;
  comparing.round = round || rounds[rounds.length - 1];
  comparing.flipped = false;
  if (!$("compareview").open) $("compareview").showModal();      // open first: the views are framed by their size
  renderCompare();
}

export function renderCompare() {
  const { note } = comparing;
  if (!note) return;
  const rounds = pictureRounds(note), all = noteRounds(note);
  if (!rounds.length) { $("compareview").close(); return; }
  if (!rounds.includes(comparing.round)) comparing.round = rounds[rounds.length - 1];
  const round = all[comparing.round - 1], at = rounds.indexOf(comparing.round);
  $("comparetitle").textContent = t("compare_title", note.number);
  $("compareround").textContent = t("compare_round", comparing.round, all.length);
  $("compareprev").hidden = $("comparenext").hidden = $("compareround").hidden = rounds.length < 2;
  $("compareprev").disabled = at <= 0;
  $("comparenext").disabled = at >= rounds.length - 1;
  const url = (which) => `${shotUrl(note, comparing.round, which)}?v=${encodeURIComponent(round.reply.at)}`;
  if (comparing.src !== url("after")) loadPictures(url("before"), url("after"));
  for (const pane of cmpPanes) for (const which of ["before", "after"]) pane[which].alt = `#${note.number} ${t(which)}`;
  showComparison();
  const head = round.kind === "note" ? [] : [el("b", { textContent: t(round.kind === "instruction" ? "round_instruction"
    : round.text ? "round_revert" : "round_revert_plain") }), " "];
  const words = round.original || round.text;
  $("comparetext").replaceChildren(...head, words || "", ...(words || head.length ? [el("br")] : []),
    el("b", { textContent: t("agent") }), " " + tr(round.reply.text));
}

// The round's two pictures into both views; then what differs, and the view on it.
async function loadPictures(before, after) {
  const load = ++comparing.load;
  Object.assign(comparing, { src: after, found: null, missing: { before: false, after: false } });
  for (const pane of cmpPanes) { pane.before.src = before; pane.after.src = after; }
  const { before: a, after: b } = cmpPanes[0];
  const shown = await Promise.all([a, b].map((img) => img.decode().then(() => true, () => false)));
  if (load !== comparing.load) return;
  comparing.missing = { before: !shown[0], after: !shown[1] };       // written on another computer
  if (shown[0] || shown[1]) {
    const found = comparing.found = comparePictures(shown[0] && a, shown[1] && b);
    const [w, h] = found.size;
    for (const pane of cmpPanes) {
      Object.assign(pane.content.style, { width: w + "px", height: h + "px" });
      Object.assign(pane.marks, { width: w, height: h });
      if (found.marks) pane.marks.getContext("2d").putImageData(found.marks, 0, 0);
    }
    if (found.change) frame(found.change); else frameWhole();
  }
  showComparison();
}

// What differs between the pictures (either may be missing): how many pixels and their box ([x0, y0, x1, y1]
// in picture pixels, with the note's points), and the marks layer: the pixels that differ in the mark colour
// over the rest faded.
function comparePictures(before, after) {
  const w = (after || before).naturalWidth, h = (after || before).naturalHeight;
  const pixels = (img) => {
    const g = el("canvas", { width: w, height: h }).getContext("2d", { willReadFrequently: true });
    g.drawImage(img, 0, 0);
    return g.getImageData(0, 0, w, h).data;
  };
  const both = Boolean(before && after) && before.naturalWidth === w && before.naturalHeight === h;
  if (!both) return { size: [w, h], changed: 0, marks: null, change: null };
  const a = pixels(before), b = pixels(after);
  const style = getComputedStyle(document.documentElement);
  const rgb = (name) => [1, 3, 5].map((i) => parseInt(style.getPropertyValue(name).trim().slice(i, i + 2), 16));
  const mark = [...rgb("--mark"), 235], veil = [...rgb("--surface"), 170];
  const marks = new ImageData(w, h), change = [w, h, 0, 0];
  const grow = (x, y) => {
    change[0] = Math.min(change[0], x); change[1] = Math.min(change[1], y);
    change[2] = Math.max(change[2], x + 1); change[3] = Math.max(change[3], y + 1);
  };
  let changed = 0;
  for (let y = 0, i = 0; y < h; y++) {
    for (let x = 0; x < w; x++, i += 4) {
      const differs = a[i] !== b[i] || a[i + 1] !== b[i + 1] || a[i + 2] !== b[i + 2];
      if (differs) { changed++; grow(x, y); }
      marks.data.set(differs ? mark : veil, i);
    }
  }
  if (changed) for (const point of notePoints(comparing.note)) if (point.pixel) grow(...point.pixel);
  return { size: [w, h], changed, marks, change: changed ? change : null };
}

// The view on a box of the pictures, with a margin, at least MIN_FRAME across and down.
function frame(box, margin = 1.25) {
  const [x0, y0, x1, y1] = box, area = cmpPanes[0].area;
  const s = Math.min(area.clientWidth / (Math.max(MIN_FRAME, x1 - x0) * margin),
    area.clientHeight / (Math.max(MIN_FRAME, y1 - y0) * margin));
  comparing.view = { cx: (x0 + x1) / 2, cy: (y0 + y1) / 2, s };
  placeViews();
}

function frameWhole() { frame([0, 0, ...comparing.found.size], 1); }

// Both views on the same pixel at the same zoom, whatever their size.
function placeViews() {
  const v = comparing.view;
  if (!v) return;
  for (const pane of cmpPanes) {
    pane.zoom.set({ x: pane.area.clientWidth / 2 - v.cx * v.s, y: pane.area.clientHeight / 2 - v.cy * v.s, s: v.s });
  }
  placeSplit();
}

// The swipe line, and the after picture cut at it.
function placeSplit() {
  const pane = cmpPanes[0], v = comparing.view, swipe = shownMode() === "swipe";
  $("comparesplit").hidden = !swipe;
  pane.after.style.clipPath = "";
  if (!swipe || !v) return;
  const x = comparing.split * pane.area.clientWidth;
  $("comparesplit").style.left = x + "px";
  const cut = (x - (pane.area.clientWidth / 2 - v.cx * v.s)) / v.s;      // in picture pixels
  pane.after.style.clipPath = `inset(0 0 0 ${Math.max(0, cut)}px)`;
}

// Swipe and flip need both pictures; without one, they are side by side.
function shownMode() {
  return comparing.missing.before || comparing.missing.after ? "pair" : comparing.mode;
}

// What the views show in the chosen way of looking, their labels and the controls.
function showComparison() {
  const mode = shownMode(), { found, missing } = comparing;
  for (const b of $("comparemode").querySelectorAll("button")) {
    b.setAttribute("aria-pressed", String(b.dataset.mode === mode));
    b.disabled = b.dataset.mode !== "pair" && (missing.before || missing.after);
  }
  const shows = [mode === "pair" ? ["before"] : mode === "swipe" ? ["before", "after"]
    : [comparing.flipped ? "after" : "before"], ["after"]];
  cmpPanes.forEach((pane, n) => {
    const which = shows[n], gone = which.find((w) => missing[w]);
    pane.before.hidden = !which.includes("before");
    pane.after.hidden = !which.includes("after");
    pane.marks.hidden = !comparing.marks || !found || !found.marks;
    pane.content.hidden = Boolean(gone);
    pane.missing.hidden = !gone;
    pane.missing.textContent = gone ? t("no_image", t(gone)) : "";
    pane.left.className = `cmplabel left ${which[0]}`;
    pane.left.textContent = t(which[0]);
    pane.right.hidden = which.length < 2;
    pane.right.className = "cmplabel right after";
    pane.right.textContent = t("after");
  });
  cmpPanes[1].area.hidden = mode !== "pair";
  $("comparestage").classList.toggle("single", mode !== "pair");
  const diff = Boolean(found && found.marks);
  $("comparemarks").setAttribute("aria-pressed", String(comparing.marks));
  $("comparemarks").disabled = !diff;
  $("comparechange").disabled = !found || !found.change;
  $("comparewhole").disabled = !found;
  $("comparediff").textContent = !diff ? "" : found.changed ? t("cmp_changed", found.changed.toLocaleString(state.lang)) : t("cmp_same");
  $("comparehint").textContent = t("cmp_hint_" + mode);
  placeViews();
}

function flipCompare() {
  comparing.flipped = !comparing.flipped;
  showComparison();
}

function stepCompare(by) {
  const rounds = pictureRounds(comparing.note);
  const at = rounds.indexOf(comparing.round) + by;
  if (at < 0 || at >= rounds.length) return;
  comparing.round = rounds[at];
  renderCompare();
}

for (const b of $("comparemode").querySelectorAll("button")) {
  b.addEventListener("click", () => { comparing.mode = b.dataset.mode; showComparison(); });
}
$("comparemarks").addEventListener("click", () => { comparing.marks = !comparing.marks; showComparison(); });
$("comparechange").addEventListener("click", () => frame(comparing.found.change));
$("comparewhole").addEventListener("click", frameWhole);
$("cmparea1").addEventListener("click", () => { if (shownMode() === "flip") flipCompare(); });    // not after a pan
new ResizeObserver(placeViews).observe($("comparestage"));
// the swipe line follows the pointer while it is held, and the arrow keys while it has the focus
$("comparesplit").addEventListener("pointerdown", (e) => $("comparesplit").setPointerCapture(e.pointerId));
$("comparesplit").addEventListener("pointermove", (e) => {
  if (!$("comparesplit").hasPointerCapture(e.pointerId)) return;
  const r = $("cmparea1").getBoundingClientRect();
  comparing.split = Math.min(1, Math.max(0, (e.clientX - r.left) / r.width));
  placeSplit();
});
$("comparesplit").addEventListener("keydown", (e) => {
  if (e.key !== "ArrowLeft" && e.key !== "ArrowRight") return;
  e.preventDefault();
  e.stopPropagation();                                             // the arrows step the rounds elsewhere
  comparing.split = Math.min(1, Math.max(0, comparing.split + (e.key === "ArrowLeft" ? -0.05 : 0.05)));
  placeSplit();
});
$("compareprev").addEventListener("click", () => stepCompare(-1));
$("comparenext").addEventListener("click", () => stepCompare(1));
// on the document: a button that had the focus may have been disabled (another round), which leaves it to the body
document.addEventListener("keydown", (e) => {
  if (!$("compareview").open) return;
  if (e.key === "ArrowLeft") stepCompare(-1);
  if (e.key === "ArrowRight") stepCompare(1);
  if (e.key === " " && shownMode() === "flip") { e.preventDefault(); flipCompare(); }
});
$("compareclose").addEventListener("click", () => $("compareview").close());
$("compareview").addEventListener("close", () => {
  Object.assign(comparing, { note: null, src: "", found: null, view: null });
  comparing.load++;                                                // a load still under way is dropped
});
$("compareshow").addEventListener("click", () => {
  const note = comparing.note;
  $("compareview").close();
  if ($("accepted").open) $("accepted").close();
  pipeline.restore(note);
});
