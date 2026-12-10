// The mob's stages: concept, model, texture and animation, each a tab with its own view of the current model,
// and the variants tab after them. Which tab is reached, showing a tab, the stage badge, and showing what a note
// was written on (restore).

import { state, tabHas } from "../core/state.js";
import { t, stageName } from "../core/i18n.js";
import { $, setStatus, flash } from "../core/helpers.js";
import { loadScenes, setCamera, besideScale, requestDraw } from "../core/models.js";
import { stop, setAnimation, layerShot } from "../core/animation.js";
import { progress } from "../core/agent.js";
import { renderChoice } from "../core/choice.js";
import { showSheet, drawSheet, drawMarks, sheetTab, showRefsBeside, showLightbox, caption, refOf, refUrl } from "../core/pictures.js";
import { Editor } from "../core/editor.js";
import { mainFile, hasVariants, fillModels, selectModel } from "./variants.js";
import { renderSign } from "../core/signoff.js";

export const STAGES = ["concept", "model", "texture", "animated"];
export const LAST_STAGE = "animated";  // in this stage the primary button is Ship

// What each tab shows (pipeline.tabs, state.js): the concept is a page of its own; Model is flat grey at rest;
// Texture textured, with the texture sheet; Animation textured with playback; the variants as the animation, with
// each viewer's caption naming its model.
export const TABS = {
  concept: {},
  model: { model: true, flat: true },
  texture: { model: true, texture: true },
  animated: { model: true, texture: true, play: true },
  variants: { model: true, texture: true, play: true, captions: true },
};

state.tab = "concept";                 // until the page knows the mob's stage

// Each stage is a tab with its own view of the current model: Model flat grey at rest, Texture textured
// (with the texture sheet), Animation textured with playback. A tab opens once its stage is reached
// (the model tab also as soon as a model exists); notes written on a tab belong to its stage.
export function reached(stage) {
  if (!state.info) return stage === "concept";
  if (stage === "variants") {
    const done = progress();
    // shipped once counts: a mob shipped without forms or coats never had its last stage approved on its own,
    // and an update that adds its first ones starts as just before Ship
    const once = ((state.notes && state.notes.events) || []).some((e) => e.kind === "ship");
    return hasVariants() && state.info.stage === LAST_STAGE && Boolean(state.info.model)
      && (done.approved.includes(LAST_STAGE) || done.shipped || once);
  }
  if (stage === "model" && state.info.model) return true;
  return STAGES.indexOf(stage) <= STAGES.indexOf(state.info.stage) && (stage === "concept" || Boolean(state.info.model));
}

export function renderTabs() {
  const detour = progress().detour;
  for (const b of $("tabs").children) {
    const stage = b.dataset.tab;
    if (stage === "variants") b.hidden = !hasVariants();
    b.disabled = !reached(stage);
    b.classList.toggle("active", stage === state.tab);
    b.classList.toggle("current", Boolean(state.info) && stage === state.info.stage);
    b.classList.toggle("detour", Boolean(detour) && stage === detour.stage);
    b.title = b.disabled ? t("tab_later") : detour && stage === detour.stage ? t("tab_detour")
      : state.info && stage === state.info.stage ? t("tab_current") : "";
  }
}

export function showTab(tab) {
  if (!reached(tab)) tab = "concept";
  const was = state.tab;
  state.tab = tab;
  const modelTab = tab !== "concept";
  $("conceptpane").hidden = modelTab;
  $("modelpane").hidden = !modelTab;
  renderTabs();
  const hasModel = Boolean(state.info && state.info.model);
  $("refsection").hidden = !modelTab;
  if (!tabHas("play", tab)) {
    stop();
    if (state.animation && tabHas("play", was)) setAnimation("").catch(() => {});
  }
  if (!sheetTab(tab)) state.sheet = false;
  fillModels();
  showSheet();
  renderChoice();
  renderSign();
  if (!modelTab || !hasModel) return Promise.resolve();
  // the variants tab shows the chosen variant (or the main model, swapped); the stage tabs the main model
  if (tab === "variants" && !state.info.models.includes(state.variant)) {
    state.variant = (state.info.variants.find((v) => v.built) || { file: "" }).file;
  }
  if (tab !== "variants") state.swapped = false;
  const want = tab === "variants" && state.variant && !state.swapped ? state.variant : mainFile();
  return (want !== state.model ? selectModel(want) : loadScenes()).catch((err) => setStatus(err.message));
}

// The tab a stage is seen on: the concept, or the stage's own tab.
export function tabOfStage(stage) { return stage; }

export function showStage() {
  $("stagelabel").textContent = t("stage_badge", stageName(state.info.stage));
}

for (const b of $("tabs").children) b.addEventListener("click", () => showTab(b.dataset.tab));

// the choice's dialog (core/choice.js) opens over the tab of the choice's stage
$("showchoice").addEventListener("click", () => {
  const tab = reached(state.info.choice.stage) && state.info.choice.stage !== "concept" ? state.info.choice.stage : "model";
  showTab(tab);
});

// Show what a note was written on: the model view, the reference image, the heading or the card block.
export function restore(note) {
  stop();
  state.shownNote = note;
  if (Editor) Editor.showNote(note);         // the note's sketch on the model, if it has one
  const target = note.target;
  if (target && target.kind === "card") {
    showTab("concept");
    flash($("block-" + target.table));
    return;
  }
  if (target && target.kind === "heading") {
    showTab("concept");
    if (target.file === "behaviour.md" && target.heading === "Summary") { flash($("block-summary")); return; }
    $("details").open = true;
    const h = [...document.querySelectorAll("#docs [data-heading]")]
      .find((e) => e.dataset.file === target.file && e.dataset.heading === target.heading);
    if (h) flash(h);
    return;
  }
  if (target && target.kind === "ref") {
    if (state.tab !== "concept") showRefsBeside(note);
    else showLightbox(refUrl(target.file), caption(refOf(target.file)), refOf(target.file));
    drawMarks();
    return;
  }
  const c = note.camera;
  if (!c || !state.info.model) return;
  // a note on a variant is seen on the variants tab, or beside the main model before that tab is reached
  const onVariant = note.model && note.model !== mainFile() && state.info.models.includes(note.model);
  const want = onVariant && reached("variants") ? note.model : mainFile();
  if (onVariant && want === mainFile() && state.compare !== note.model) {
    state.compare = note.model;
    fillModels();
    loadScenes().then(() => { if (state.compare === note.model) restore(note); }).catch((err) => setStatus(err.message));
    return;
  }
  const tab = want !== mainFile() ? "variants" : note.stage === "concept" || !reached(note.stage) ? "model" : note.stage;
  if (tab === "variants") { state.variant = want; state.swapped = false; }
  if (state.tab !== tab || state.model !== want) {
    showTab(tab).then(() => { if (state.tab === tab && state.model === want) restore(note); });
    return;
  }
  Object.assign(state, { grid: c.grid, flat: c.flat });
  const beside = note.model === state.compare && note.model !== state.model;     // its zoom is the one beside's
  setCamera(c.yaw, c.pitch, beside ? Math.round(c.zoom / besideScale() * 10000) / 10000 : c.zoom);
  const marked = note.point ? note : null;
  if (note.sheet && sheetTab(state.tab)) {
    state.sheet = true;
    showSheet();
  }
  showRefsBeside(note);
  const show = () => { if (!state.pending) state.markNote = marked; requestDraw(); drawSheet(); drawMarks(); };
  const shown = layerShot();
  const layered = (c.over || "") === (shown.over || "") && Boolean(c.standing) === Boolean(shown.standing)
    && (c.clock || 0) === (shown.clock || 0);
  if ((c.animation || "") !== state.animation || (c.animation && (Math.abs((c.time || 0) - state.time) > 1e-6 || !layered))) {
    if (c.animation) Object.assign(state, { over: c.over || "", standing: Boolean(c.standing) });
    setAnimation(c.animation || "", c.time || 0, c.clock || 0).then(show).catch((err) => setStatus(err.message));
  } else {
    show();
  }
}

