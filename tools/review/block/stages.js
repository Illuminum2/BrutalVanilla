// The block's stages: concept, texture and placed, each a tab. The texture tab shows the block's textures flat
// with the flat painter (faces.js), which needs no WebGL; the placed tab the chosen built view (a wall, a floor,
// beside vanilla blocks ...), with the sheet of that view and the 3D sketch tools where there is WebGL. The placed tab opens as soon as the textures are built, as the mob's
// model tab does, so the reviewer can look at the block in place while the texture is in work.

import { state } from "../core/state.js";
import { t, stageName } from "../core/i18n.js";
import { $, setStatus, flash } from "../core/helpers.js";
import { loadScenes, setCamera, requestDraw, WEBGL } from "../core/models.js";
import { progress } from "../core/agent.js";
import { renderChoice } from "../core/choice.js";
import { showSheet, drawSheet, drawMarks, sheetTab, showRefsBeside, showLightbox, caption, refOf, refUrl } from "../core/pictures.js";
import { Editor } from "../core/editor.js";
import { MAIN, placedView, fillModels, selectModel } from "./views.js";
import { renderFaces, showFace } from "./faces.js";
import { renderSign } from "../core/signoff.js";

export const STAGES = ["concept", "texture", "placed"];
export const LAST_STAGE = "placed";

export const TABS = {
  concept: {},
  texture: {},
  placed: { model: true, texture: true },
};

state.tab = "concept";

export function reached(stage) {
  if (!state.info) return stage === "concept";
  if (stage !== "concept" && !state.info.model) return false;
  if (stage === "placed") return true;
  return STAGES.indexOf(stage) <= STAGES.indexOf(state.info.stage) || stage === "texture";
}

export function renderTabs() {
  const detour = progress().detour;
  for (const b of $("tabs").children) {
    const stage = b.dataset.tab;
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
  state.tab = tab;
  const modelTab = tab === "placed";
  $("conceptpane").hidden = tab !== "concept";
  $("facepane").hidden = tab !== "texture";
  $("modelpane").hidden = !modelTab;
  $("nowebgl").hidden = WEBGL;
  $("refsection").hidden = tab === "concept";
  renderTabs();
  if (!sheetTab(tab)) state.sheet = false;
  fillModels();
  showSheet();
  renderChoice();
  renderSign();
  if (tab === "texture") renderFaces();
  if (!modelTab || !state.info.model) return Promise.resolve();
  const want = placedView();
  return (want !== state.model ? selectModel(want) : loadScenes()).catch((err) => setStatus(err.message));
}

export function tabOfStage(stage) { return stage; }

export function showStage() {
  $("stagelabel").textContent = t("stage_badge", stageName(state.info.stage));
}

for (const b of $("tabs").children) b.addEventListener("click", () => showTab(b.dataset.tab));

$("showchoice").addEventListener("click", () => showTab(reached(state.info.choice.stage) && state.info.choice.stage !== "concept"
  ? state.info.choice.stage : "texture"));

// Show what a note was written on: the view and camera, the reference image, or the concept's block.
export function restore(note) {
  state.shownNote = note;
  if (Editor) Editor.showNote(note);
  const target = note.target;
  if (target && (target.kind === "card" || target.kind === "heading")) {
    showTab("concept");
    flash($(target.kind === "card" ? "block-" + target.table : "details"));
    return;
  }
  if (target && target.kind === "texel") {
    if (state.tab !== "texture") showTab("texture");
    showFace(target.item);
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
  const want = state.info.models.includes(note.model) ? note.model : MAIN;
  const tab = "placed";                                  // the views are drawn on the placed tab only
  state.view = want;
  if (state.tab !== tab || state.model !== want) {
    showTab(tab).then(() => { if (state.tab === tab && state.model === want) restore(note); });
    return;
  }
  Object.assign(state, { grid: c.grid, flat: c.flat });
  setCamera(c.yaw, c.pitch, c.zoom);
  if (note.sheet && sheetTab(state.tab)) {
    state.sheet = true;
    showSheet();
  }
  showRefsBeside(note);
  if (!state.pending) state.markNote = note.point ? note : null;
  requestDraw();
  drawSheet();
  drawMarks();
}
