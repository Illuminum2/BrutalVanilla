// The item's stages as tabs: the concept and its parts (the icon, how it is held). Which tab is reached, showing
// a tab, the stage badge, and showing what a note was written on (restore).

import { state } from "../core/state.js";
import { t, stageName } from "../core/i18n.js";
import { $, setStatus, flash } from "../core/helpers.js";
import { loadScenes, setCamera, requestDraw } from "../core/models.js";
import { stop } from "../core/animation.js";
import { progress } from "../core/agent.js";
import { renderChoice } from "../core/choice.js";
import { showSheet, drawMarks, showRefsBeside, showLightbox, caption, refOf, refUrl } from "../core/pictures.js";
import { renderSign } from "../core/signoff.js";
import { fillModels, fileOf, memberOf, selectMember } from "./members.js";
import { renderIcon } from "./icon.js";

// What each tab shows (pipeline.tabs, state.js): the concept and the icon are pages of their own; Held is the
// model viewer with the sprite in a hand.
export const TABS = { concept: {}, icon: {}, held: { model: true } };

state.tab = "concept";                 // until the page knows the item's stage

export function stages() { return state.info ? state.info.stages : ["concept"]; }
export function lastStage() { return stages()[stages().length - 1]; }

// A tab opens once its stage is reached; the held tab also needs the sprite, which its model is made from.
export function reached(tab) {
  if (!state.info || tab === "concept") return tab === "concept";
  const order = stages();
  if (!order.includes(tab) || order.indexOf(tab) > order.indexOf(state.info.stage)) return false;
  return tab !== "held" || Boolean(state.info.model);
}

export function renderTabs() {
  const detour = progress().detour;
  for (const b of $("tabs").children) {
    const stage = b.dataset.tab;
    b.hidden = !stages().includes(stage);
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
  $("conceptpane").hidden = tab !== "concept";
  $("iconpane").hidden = tab !== "icon";
  $("modelpane").hidden = tab !== "held";
  $("refsection").hidden = tab === "concept";
  state.sheet = false;
  renderTabs();
  fillModels();
  showSheet();
  renderChoice();
  renderSign();
  if (tab === "icon") renderIcon();
  if (tab !== "held" || !state.info.model) return Promise.resolve();
  const want = state.info.models.includes(fileOf(state.member)) ? fileOf(state.member) : state.info.model;
  return (want !== state.model ? selectMember(memberOf(want)) : loadScenes()).catch((err) => setStatus(err.message));
}

export function showStage() {
  $("stagelabel").textContent = t("stage_badge", stageName(state.info.stage));
}

for (const b of $("tabs").children) b.addEventListener("click", () => showTab(b.dataset.tab));
$("showchoice").addEventListener("click", () => showTab("held"));

// Show what a note was written on: the texels of a sprite, the held model's view, the reference image or the
// heading of concept.md.
export function restore(note) {
  stop();
  state.shownNote = note;
  const target = note.target;
  if (target && target.kind === "texel") {
    const show = () => { showTab("icon"); renderIcon(); };
    if (target.item !== state.member) selectMember(target.item).then(show).catch((err) => setStatus(err.message));
    else show();
    return;
  }
  if (target && target.kind === "heading") {
    showTab("concept");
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
  if (!c || !state.info.model || !reached("held")) return;
  const want = state.info.models.includes(note.model) ? note.model : state.model;
  if (state.tab !== "held" || state.model !== want) {
    state.member = memberOf(want);
    showTab("held").then(() => { if (state.tab === "held" && state.model === want) restore(note); });
    return;
  }
  Object.assign(state, { grid: c.grid, flat: c.flat });
  setCamera(c.yaw, c.pitch, c.zoom);
  showRefsBeside(note);
  if (!state.pending) state.markNote = note.point ? note : null;
  requestDraw();
  drawMarks();
}
