// The review page for a block (blocks/<id>/, docs/blocks/layout.md). It hands the core (../core/) what is the
// block's own: its stages (concept, texture, placed), its built views as the models and its concept tab; the
// core draws the views with the shared viewer, shows the texture sheet with the same paint tools, selection and
// notes on texels as a mob's, and keeps the notes, questions and sign-off.

import { state } from "../core/state.js";
import { t, stageName, tellLanguage, applyLanguage, loadGerman } from "../core/i18n.js";
import { $, el, api, query, setStatus } from "../core/helpers.js";
import { start } from "../core/page.js";
import { loadScenes, buildViewButtons } from "../core/models.js";
import { fillAnimations } from "../core/animation.js";
import { loadNotes } from "../core/notes.js";
import { openCompare } from "../core/compare.js";
import { loadAgent, renderAgent } from "../core/agent.js";
import { renderChoice } from "../core/choice.js";
import { loadRefs } from "../core/pictures.js";
import { renderSign } from "../core/signoff.js";
import { TEXTS } from "./texts.js";
import { TABS, STAGES, LAST_STAGE, reached, renderTabs, showTab, tabOfStage, showStage, restore } from "./stages.js";
import { MAIN, viewLabel, fillModels } from "./views.js";
import { renderConcept, loadConcept, describeTarget } from "./concept.js";
import { renderFaces, texelTarget, whereTexel } from "./faces.js";

start({
  texts: TEXTS,
  tabs: TABS,
  clipKinds: [],
  relabel() {
    $("reopennote").placeholder = t("reopen_note");
    if (state.info) { showStage(); fillModels(); }
    if (state.concept) renderConcept();
    if (state.tab === "texture") renderFaces();
  },
  loadInfo,
  renderTabs,
  renderSign,
  restore,
  stages: () => STAGES,
  lastStage: () => LAST_STAGE,
  hasVariants: () => false,
  reached,
  showTab,
  // a note on a view belongs to the stage of the tab it was written on, one on texels to the texture, one on the
  // concept to the concept
  noteStage: (p) => (p.kind === "texel" ? "texture" : p.kind !== "model" ? "concept" : state.tab),
  modelLabel: viewLabel,
  noteTags: (note) => (state.info && note.model && note.model !== MAIN
    ? [el("span", { class: "stagetag", textContent: t("view_tag", viewLabel(note.model)) })] : []),
  noteFields: (p) => (p.kind === "texel" ? { target: texelTarget(p) } : {}),
  describeTarget: (target) => (target.kind === "texel" ? whereTexel(target) : describeTarget(target)),
});

async function fetchInfo() {
  try {
    return await api("GET", "/api/info" + (state.model ? "?" + query({}, state.model) : ""));
  } catch (err) {
    if (!state.model) throw err;
    state.model = "";
    return api("GET", "/api/info");
  }
}

async function loadInfo() {
  const info = await fetchInfo();
  state.info = info;
  state.model = info.model || "";
  document.title = `${info.mob} - review`;
  $("title").textContent = info.mob;
  showStage();
  renderTabs();
  renderAgent();
  fillModels();
  fillAnimations();
  buildViewButtons();
  renderChoice();
  renderSign();
}

function markUpdated(text) {
  const mark = $("updated");
  mark.textContent = `${text} ${new Date().toLocaleTimeString()}`;
  mark.hidden = false;
}

// The agent may rebuild the textures (the server then writes the views again), change the card or answer
// notes while the page is open.
async function watch() {
  try {
    const before = state.info;
    const info = await fetchInfo();
    const changed = (name) => name && before.stamps[name] !== info.stamps[name];
    if (info.stage !== before.stage || (!before.model && info.model)) {
      await loadInfo();
      markUpdated(info.stage !== before.stage ? t("now_stage", stageName(info.stage)) : t("model_built"));
      showTab(tabOfStage(info.stage));
    } else if (JSON.stringify(info.choice) !== JSON.stringify(before.choice)) {
      await loadInfo();
      await loadScenes();
    } else if (changed(state.model) || changed(state.compare) || JSON.stringify(info.models) !== JSON.stringify(before.models)) {
      await loadInfo();
      markUpdated(t("model_updated"));
      await loadScenes();
    }
    await Promise.all([loadNotes(), loadRefs(), loadConcept(), loadGerman(), loadAgent()]);
    if (state.tab === "texture") renderFaces();          // a texture built again shows at once
  } catch (err) {
    setStatus(t("err_server", err.message));
  }
}

(async () => {
  applyLanguage();
  tellLanguage();
  try {
    await loadInfo();
    await Promise.all([loadNotes(), loadRefs(), loadConcept(), loadGerman(), loadAgent()]);
    applyLanguage();
    const stage = state.info.stage;
    showTab(stage === "concept" && state.info.model ? "texture" : stage);
    setInterval(watch, 2000);
  } catch (err) {
    setStatus(t("err_start", err.message));
  }
})();

window.review = {
  state,
  note: (number) => state.notes && state.notes.notes.find((n) => n.number === number),
  openCompare, restore, showTab, loadNotes,
};
