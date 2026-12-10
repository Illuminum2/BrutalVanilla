// The page's small helpers: finding and making elements, the server's API with the busy indicator, the status line,
// a yes/no question in the page, the marker of a point, hover tips, and pan and zoom of an image.

import { state } from "./state.js";
import { t } from "./i18n.js";

const BUSY_MS = 200;            // a request slower than this shows the busy indicator

// A function declaration, not an arrow: i18n.js, which this module imports, uses it while the two load.
export function $(id) { return document.getElementById(id); }
export const round2 = (v) => Math.round(v * 100) / 100;

// The busy indicator shows while a request or a render has taken longer than BUSY_MS.
let busyCount = 0;
let busyTimer = null;
export function busyStart() {
  busyCount++;
  if (!busyTimer) busyTimer = setTimeout(() => { $("busy").hidden = busyCount === 0; }, BUSY_MS);
}
export function busyEnd() {
  busyCount = Math.max(0, busyCount - 1);
  if (busyCount > 0) return;
  clearTimeout(busyTimer);
  busyTimer = null;
  $("busy").hidden = true;
}

// A request to the server; every POST says the page's language, so what it sends records the language it was
// sent in (and /api/language keeps it for the agent).
export async function api(method, path, body) {
  const options = { method, headers: {} };
  if (body !== undefined || method !== "GET") {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(method === "POST" ? { ...body, lang: state.lang } : body ?? {});
  }
  busyStart();
  try {
    const r = await fetch(path, options);
    const data = await r.json();
    if (!r.ok) throw new Error(data.error || r.statusText);
    return data;
  } finally {
    busyEnd();
  }
}

export function el(tag, props = {}, ...children) {
  const e = document.createElement(tag);
  for (const [k, v] of Object.entries(props)) {
    if (k === "class") e.className = v; else e[k] = v;
  }
  e.append(...children);
  return e;
}

export function button(label, onClick) {
  const b = el("button", { type: "button", textContent: label });
  b.addEventListener("click", (e) => { e.stopPropagation(); onClick().catch((err) => setStatus(err.message)); });
  return b;
}

export function setStatus(text) { $("status").textContent = text || ""; }

// A yes/no question in the page (a <dialog>, not window.confirm); Cancel has the focus, Escape cancels.
export function ask(text, yes = t("yes")) {
  return new Promise((resolve) => {
    const d = $("ask");
    $("asktext").textContent = text;
    $("askyes").textContent = yes;
    d.returnValue = "";
    d.addEventListener("close", () => resolve(d.returnValue === "yes"), { once: true });
    d.showModal();
  });
}

export function query(params, model) {
  const q = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) {
    if (v === null || v === undefined || v === "") continue;
    q.set(k, typeof v === "boolean" ? (v ? "1" : "0") : String(v));
  }
  if (model) q.set("model", model);
  return q.toString();
}

// The marker of a point on the model, at CSS pixels of the box.
export function placeMarkerAt(box, x, y) {
  const m = $("marker");
  box.append(m);
  m.style.left = x + "px";
  m.style.top = y + "px";
  m.hidden = false;
}

// Hidden and parked in the body, so rebuilding a list that held it does not throw it away.
export function hideMarker() {
  const m = $("marker");
  m.hidden = true;
  document.body.append(m);
  for (const extra of document.querySelectorAll(".marker.extra")) extra.remove();
}

// Image pixel under a click, for an <img> drawn at any size.
export function imagePixel(img, e, w, h) {
  const r = img.getBoundingClientRect();
  return [Math.floor((e.clientX - r.left) * w / r.width), Math.floor((e.clientY - r.top) * h / r.height)];
}

export function flash(e) {
  e.scrollIntoView({ block: "center" });
  e.classList.add("flash");
  setTimeout(() => e.classList.remove("flash"), 1200);
}

// --- hover tips ---------------------------------------------------------------------------------

// An element with data-tip (a sketch tool, a box's buttons) shows its text beside it soon after the pointer
// rests on it, sooner than a browser's title; also on a disabled tool, which says on which tabs it works.
// Set up once the page is laid out (page.js).
export function initTips() {
  const hoverTip = el("div", { class: "tip", role: "tooltip", hidden: true });
  document.body.append(hoverTip);
  let tipFor = null, tipTimer = 0;
  document.addEventListener("pointerover", (e) => {
    const target = e.target instanceof Element ? e.target.closest("[data-tip]") : null;
    if (target === tipFor) return;
    clearTimeout(tipTimer);
    hoverTip.hidden = true;
    tipFor = target;
    if (!target || !target.dataset.tip) return;
    tipTimer = setTimeout(() => {
      hoverTip.textContent = target.dataset.tip;
      hoverTip.hidden = false;
      const r = target.getBoundingClientRect(), w = hoverTip.offsetWidth, h = hoverTip.offsetHeight;
      const x = r.right + 8 + w <= window.innerWidth - 8 ? r.right + 8 : Math.max(8, r.left - 8 - w);
      hoverTip.style.left = x + "px";
      hoverTip.style.top = Math.max(8, Math.min(r.top + r.height / 2 - h / 2, window.innerHeight - h - 8)) + "px";
    }, 200);
  });
  document.addEventListener("pointerdown", () => { clearTimeout(tipTimer); hoverTip.hidden = true; });
}

// --- pan and zoom of an image (the texture sheet, a reference beside the model or enlarged) -----------------

// Scrolling (or a pinch) zooms at the pointer and dragging pans. A click that was not a drag still reaches the
// image (a note, a painted texel); reset() puts it back, set() puts it where the caller wants. onChange hears
// each zoom and pan by the pointer (the before and after view keeps its pictures together with it).
export function panZoom(area, content, onChange = () => {}) {
  const v = { x: 0, y: 0, s: 1 };
  let drag = null, dragged = false;
  const apply = () => {
    content.style.transform = `translate(${v.x}px, ${v.y}px) scale(${v.s})`;
    content.style.setProperty("--zoom", v.s);        // marks on the picture divide their size by it
  };
  content.style.transformOrigin = "0 0";
  area.classList.add("panzoom");
  area.addEventListener("wheel", (e) => {
    e.preventDefault();
    const unit = e.deltaMode === 1 ? 16 : e.deltaMode === 2 ? 400 : 1;
    const r = content.getBoundingClientRect();
    const lx = (e.clientX - r.left) / v.s, ly = (e.clientY - r.top) / v.s;
    const left = r.left - v.x, top = r.top - v.y;
    const step = Math.max(-30, Math.min(30, e.deltaY * unit * (e.ctrlKey ? 3 : 1)));    // a pinch sends small steps
    const s = Math.min(40, Math.max(0.25, v.s * Math.exp(-step * 0.005)));
    Object.assign(v, { x: e.clientX - lx * s - left, y: e.clientY - ly * s - top, s });
    apply();
    onChange(v);
  }, { passive: false });
  area.addEventListener("pointerdown", (e) => {
    if (e.button !== 0 || e.target.closest("button, a, input")) return;
    drag = { x: e.clientX, y: e.clientY, vx: v.x, vy: v.y, moved: false };
    dragged = false;
  });
  window.addEventListener("pointermove", (e) => {
    if (!drag) return;
    const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
    if (!drag.moved && Math.hypot(dx, dy) < 4) return;
    drag.moved = true;
    area.classList.add("panning");
    Object.assign(v, { x: drag.vx + dx, y: drag.vy + dy });
    apply();
    onChange(v);
  });
  window.addEventListener("pointerup", () => {
    if (!drag) return;
    dragged = drag.moved;
    drag = null;
    area.classList.remove("panning");
  });
  area.addEventListener("click", (e) => {                 // the click that ends a drag is not a click on the image
    if (dragged) { e.stopPropagation(); e.preventDefault(); dragged = false; }
  }, true);
  return {
    reset() { Object.assign(v, { x: 0, y: 0, s: 1 }); apply(); },
    set(to) { Object.assign(v, to); apply(); },
  };
}
