// Putting the page together: the dividers and tiles, then the parts made once the page is laid out (hover tips,
// the texture sheet's window, the part tree, the sketch tools), and what draws its texts again when the language
// changes. A pipeline's entry calls start() with what is its own (pipeline in state.js) and then loads its data.

import { state, pipeline } from "./state.js";
import { t, addTexts, onRelabel } from "./i18n.js";
import { $, el, initTips } from "./helpers.js";
import { Tiles } from "./tiles.js";
import { drawNow, requestDraw, buildViewButtons } from "./models.js";
import { setPlayButton, fillAnimations } from "./animation.js";
import { renderAgent } from "./agent.js";
import { renderChoice } from "./choice.js";
import { renderNotes } from "./notes.js";
import { renderCompare } from "./compare.js";
import { initSheet, drawSheet, renderRefs } from "./pictures.js";
import { initParts } from "./parts.js";
import { initEditor } from "./editor.js";

// The pipeline's texts and parts (pipeline in state.js), then the page in this order: the tiles first, as the
// sheet's window is one of them, and the part tree before the sketch tools, which use it.
export function start({ texts, ...parts }) {
  addTexts(texts);
  Object.assign(pipeline, parts);
  layOut();
  initTips();
  initSheet();
  initParts();
  initEditor();
  onRelabel(relabel);
}

// The core's texts that are not data-i18n: what is drawn from data; then the pipeline's.
function relabel() {
  setPlayButton();
  if (state.info) { buildViewButtons(); pipeline.renderTabs(); fillAnimations(); renderChoice(); requestDraw(); }
  if (state.notes) renderNotes();
  renderCompare();
  renderRefs();
  pipeline.renderSign();
  renderAgent();
  Tiles.relabel();
  if (state.info) drawSheet();                      // its caption
  pipeline.relabel();
}

// --- dividers and tiles --------------------------------------------------------------------------

// The windows beside the model (the texture sheet, the references) are tiles (tiles.js), with dividers between
// them. The model and a model beside it have a divider too, and so has the bar between the work area and the
// sidebar: its width, or in a narrow window, where everything is stacked, the height of the work area. Each
// keeps a minimum size. The sidebar's width and the work area's height are remembered in this browser.
const { dragDivider, stacked, MIN_PANE } = Tiles;
const MIN_SIDE = 260, MIN_WORK = 320;

function keptSize(key) {
  try { return Number(localStorage.getItem("review." + key)) || 0; } catch { return 0; }
}
function keepSize(key, value) {
  try { localStorage.setItem("review." + key, String(Math.round(value))); } catch { /* not kept */ }
}

function paneDividers(box, selector) {
  const panes = [...box.children].filter((c) => c.matches(selector));
  const place = () => {
    for (const d of box.querySelectorAll(":scope > .divider")) d.remove();
    const shown = panes.filter((c) => !c.hidden);
    for (const c of shown) c.style.flex = "";
    shown.slice(1).forEach((pane, i) => {
      const bar = el("div", { class: "divider", role: "separator" });
      const before = shown[i];
      let sizes = null, a0 = 0, b0 = 0;
      dragDivider(bar, () => {
        const column = stacked(box);
        bar.setAttribute("aria-orientation", column ? "horizontal" : "vertical");
        sizes = shown.map((c) => { const r = c.getBoundingClientRect(); return column ? r.height : r.width; });
        shown.forEach((c, k) => { c.style.flex = `${sizes[k]} 1 0px`; });       // the sizes as they are, as weights
        [a0, b0] = [sizes[i], sizes[i + 1]];
      }, (dx, dy) => {
        if (a0 + b0 < 2 * MIN_PANE) return;
        const a = Math.min(Math.max(a0 + (stacked(box) ? dy : dx), MIN_PANE), a0 + b0 - MIN_PANE);
        before.style.flex = `${a} 1 0px`;
        pane.style.flex = `${a0 + b0 - a} 1 0px`;
      });
      pane.before(bar);
    });
  };
  const watch = new MutationObserver(place);
  for (const c of panes) watch.observe(c, { attributes: true, attributeFilter: ["hidden"] });
  place();
}
function layOut() {
  paneDividers(document.querySelector(".modelpanes"), ".pane");
  Tiles.init(document.querySelector(".panes"), document.querySelector(".modelpanes"), {
    text: t,
    onLayout: () => { drawNow(); drawSheet(); },        // a moved canvas is drawn again before the paint
  });

  const shell = document.querySelector(".shell"), work = $("modelpane");
  const bar = el("div", { class: "divider shelldivider", role: "separator" });
  document.querySelector(".side").before(bar);
  const setSide = (w) => document.documentElement.style.setProperty("--side",
    Math.min(Math.max(w, MIN_SIDE), Math.max(MIN_SIDE, window.innerWidth * 0.6)) + "px");
  const setWork = (h) => shell.style.setProperty("--work-height", Math.max(h, MIN_WORK) + "px");
  if (keptSize("side")) setSide(keptSize("side"));
  if (keptSize("work")) setWork(keptSize("work"));
  let side0 = 0, work0 = 0;
  dragDivider(bar, () => {
    side0 = document.querySelector(".side").getBoundingClientRect().width;
    work0 = work.getBoundingClientRect().height;
    bar.setAttribute("aria-orientation", stacked(shell) ? "horizontal" : "vertical");
  }, (dx, dy) => {
    if (stacked(shell)) setWork(work0 + dy); else setSide(side0 - dx);
  }, () => {
    if (stacked(shell)) keepSize("work", work.getBoundingClientRect().height);
    else keepSize("side", document.querySelector(".side").getBoundingClientRect().width);
  });
}

