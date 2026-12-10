// The mob's models: the main model, its variants (forms and coats, each a look: a model file with ":coat" for a
// coat), the model beside it, and the reference inset of the variants tab.

import { state, pipeline, tabHas } from "../core/state.js";
import { t } from "../core/i18n.js";
import { $, el, query, setStatus } from "../core/helpers.js";
import * as Viewer from "../core/viewer.js";
import { WEBGL, drawNow, loadScenes } from "../core/models.js";
import { choiceShown } from "../core/agent.js";

Object.assign(state, {
  variant: "",                  // the variant chosen on the variants tab
  swapped: false,               // the variants tab shows the main model large and the variant in the inset
  inset: true,                  // the inset is shown (the reviewer may hide it)
});

export function mainFile() { return `${state.info.mob}.bbmodel`; }
export function hasVariants() { return Boolean(state.info && state.info.variants && state.info.variants.length); }
export function variantLabel(file) {
  if (file === mainFile()) return t("main_model");
  const v = (state.info.variants || []).find((x) => x.file === file);
  return v ? v.name : file.replace(/\.bbmodel/, "");          // an old variant the card no longer names
}
// A look is a model file, with ":coat" for one of the card's coats.
export function splitLook(look) { const i = look.indexOf(":"); return i < 0 ? [look, ""] : [look.slice(0, i), look.slice(i + 1)]; }

// The reference inset on the variants tab: the main model, small, in a corner of the first viewer, at the same
// camera, animation and time (or the variant, swapped). Clicks in it write no note.
const inset = { n: 0, stage: $("insetview"), model: insetModel, viewer: null, scene: null, frames: null, framesKey: "" };
if (WEBGL) {
  inset.viewer = new Viewer.GLViewer(inset.stage);
  inset.viewer.onresize = drawNow;
}
inset.render = renderInset;
pipeline.extraSlots.push(inset);         // drawn after the viewers, at the first one's camera (models.js)
for (const box of [$("inset"), $("insetshow")]) {
  for (const kind of ["pointerdown", "pointerup", "click"]) box.addEventListener(kind, (e) => e.stopPropagation());
}

// The model the inset shows, or "" when it is not shown: hidden, a choice open, or that model already beside.
function insetModel() {
  if (!state.info || state.tab !== "variants" || !WEBGL || !state.inset || choiceShown()) return "";
  const other = state.swapped ? state.variant : mainFile();
  return other && other !== state.model && other !== state.compare ? other : "";
}

function renderInset() {
  const name = insetModel();
  const could = !state.inset && state.tab === "variants" && WEBGL && !choiceShown() && state.model !== mainFile()
    && state.compare !== mainFile();
  $("inset").hidden = !name;
  $("insetshow").hidden = !could;
  $("insetshow").textContent = t("inset_show", t("main_model"));
  $("insetlabel").textContent = name ? variantLabel(name) : "";
}

$("insethide").addEventListener("click", () => { state.inset = false; renderInset(); });
$("insetshow").addEventListener("click", () => {
  state.inset = true;
  renderInset();
  loadScenes().catch((err) => setStatus(err.message));
});
$("insetswap").addEventListener("click", () => {
  state.swapped = !state.swapped;
  selectModel(state.swapped ? mainFile() : state.variant).catch((err) => setStatus(err.message));
});

export function fillModels() {
  const compare = $("compare");
  compare.length = 1;
  for (const m of state.info.models) {
    if (m !== state.model) compare.append(new Option(variantLabel(m), m, false, m === state.compare));
  }
  if (!state.info.models.includes(state.compare) || state.compare === state.model) state.compare = "";
  compare.value = state.compare;
  const choice = choiceShown();
  const modelTab = state.tab !== "concept";
  $("comparepick").hidden = !modelTab || choice || state.info.models.length < 2;
  const pick = $("variantpick");
  pick.hidden = state.tab !== "variants" || choice || !state.info.model;
  if (!pick.hidden) {
    // two dropdowns: the form (the main model, a form or an old variant) and the coat; a look not built yet is
    // greyed out
    const [file, coat] = splitLook(state.swapped ? state.variant : state.model);
    const built = (look) => state.info.models.includes(look);
    const forms = el("select", { title: t("form") });
    for (const f of [{ name: t("main_model"), file: mainFile() }, ...state.info.forms]) {
      const o = new Option(f.name, f.file, false, f.file === file);
      o.disabled = !built(f.file);
      forms.append(o);
    }
    const coats = el("select", { title: t("coat") });
    coats.append(new Option(t("main_coat"), "", false, !coat));
    for (const c of state.info.coats) {
      const o = new Option(c, c, false, c === coat);
      o.disabled = !built(`${file}:${c}`);
      coats.append(o);
    }
    const choose = () => {
      let look = forms.value + (coats.value ? `:${coats.value}` : "");
      if (!built(look)) look = forms.value;              // that form has no such coat yet
      state.swapped = false;
      if (look !== mainFile()) state.variant = look;
      selectModel(look).catch((err) => setStatus(err.message));
    };
    forms.addEventListener("change", choose);
    coats.addEventListener("change", choose);
    const fields = [];
    if (state.info.forms.length) fields.push(el("label", { class: "field" }, el("span", { textContent: t("form") }), " ", forms));
    if (state.info.coats.length) fields.push(el("label", { class: "field" }, el("span", { textContent: t("coat") }), " ", coats));
    pick.replaceChildren(...fields);
  }
  const shown = Boolean(state.info.model) || choice;
  $("nomodel").hidden = shown;
  $("nomodelfile").textContent = `mobs/${state.info.mob}/${state.info.mob}.bbmodel`;
  $("viewerarea").hidden = !shown;
  $("animrow").hidden = !shown || !tabHas("play");      // playback is the animation and variants tabs
  $("pane2").hidden = !state.compare && !choice;
}

$("compare").addEventListener("change", (e) => {
  state.compare = e.target.value;
  fillModels();
  loadScenes().catch((err) => setStatus(err.message));
});

// Show another of the mob's models, keeping the camera, the animation and its time.
export async function selectModel(name) {
  state.model = name;
  history.replaceState(null, "", "?" + query({}, name));
  await Promise.all([loadScenes(), pipeline.loadInfo()]);
  await loadScenes();
}
