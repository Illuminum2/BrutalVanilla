// The item review page: the item pipeline's entry. It hands the core (../core/) what is the item's own (start,
// page.js), then loads the item and watches it. The stages are tabs: the concept, the icon (the sprite of every
// member of the item's family, large and in inventory slots) and how it is held (the sprite in a hand, in the
// model viewer). A note is written on a texel of a sprite, a point of the held model, a reference image or a
// heading of concept.md. For debugging, window.review holds the page's state and a few of its functions.

import { state } from "../core/state.js";
import { t, stageName, tellLanguage, applyLanguage, loadGerman } from "../core/i18n.js";
import { $, el, api, query, setStatus } from "../core/helpers.js";
import { start } from "../core/page.js";
import { loadScenes, requestDraw, buildViewButtons } from "../core/models.js";
import { fillAnimations } from "../core/animation.js";
import { loadNotes } from "../core/notes.js";
import { loadAgent, renderAgent } from "../core/agent.js";
import { renderChoice } from "../core/choice.js";
import { loadRefs } from "../core/pictures.js";
import { renderSign } from "../core/signoff.js";
import { TEXTS } from "./texts.js";
import { TABS, stages, lastStage, reached, renderTabs, showTab, showStage, restore } from "./stages.js";
import { loadItem, fillModels, memberOf } from "./members.js";
import { renderIcon, whereTexel, loadSet } from "./icon.js";
import { renderConcept, loadConcept } from "./concept.js";

start({
  texts: TEXTS,
  tabs: TABS,
  relabel() {
    $("reopennote").placeholder = t("reopen_note");
    if (state.info) showStage();
    renderConcept();
    if (state.item) renderIcon();
  },
  loadInfo,
  renderTabs,
  renderSign,
  restore,
  stages,
  lastStage,
  reached,
  showTab,
  // a note belongs to the stage of the tab it was written on
  noteStage: () => state.tab,
  modelLabel: memberOf,
  noteTags: (note) => (note.model && state.info && state.info.models.length > 1
    ? [el("span", { class: "stagetag", textContent: memberOf(note.model) })] : []),
  noteFields: (p) => (p.kind === "texel" ? { target: { kind: "texel", item: p.item, texels: p.cells } } : {}),
  describeTarget: (target) => (target.kind === "texel" ? whereTexel(target) : null),
});

// The server's view of the item; if the chosen model is gone (a member removed), the first one.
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
  await loadItem();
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
  renderConcept();
}

function markUpdated(text) {
  const mark = $("updated");
  mark.textContent = `${text} ${new Date().toLocaleTimeString()}`;
  mark.hidden = false;
}

// The agent may build the sprites, change the card or answer notes while the page is open. When the card's
// stage changes, the page goes to that stage's tab by itself.
async function watch() {
  try {
    const before = state.info;
    const info = await fetchInfo();
    const built = await loadItem();
    const setChanged = await loadSet();
    if (info.stage !== before.stage) {
      await loadInfo();
      markUpdated(t("now_stage", stageName(info.stage)));
      showTab(info.stage);
    } else if (built || JSON.stringify([info.model, info.models, info.stamps, info.choice])
               !== JSON.stringify([before.model, before.models, before.stamps, before.choice])) {
      await loadInfo();
      markUpdated(t(before.model ? "model_updated" : "model_built"));
      if (state.tab === "icon") renderIcon();
      if (state.tab === "held" && state.info.model) { await loadScenes(); requestDraw(); }
    } else if (setChanged && state.tab === "icon") {
      renderIcon();
    }
    await Promise.all([loadNotes(), loadRefs(), loadConcept(), loadGerman(), loadAgent()]);
  } catch (err) {
    setStatus(t("err_server", err.message));
  }
}

(async () => {
  applyLanguage();
  tellLanguage();
  try {
    await loadInfo();
    await Promise.all([loadNotes(), loadRefs(), loadConcept(), loadGerman(), loadAgent(), loadSet()]);
    applyLanguage();
    showTab(state.set ? "icon" : state.info.stage);                  // review --set opens on the set
    setInterval(watch, 2000);
  } catch (err) {
    setStatus(t("err_start", err.message));
  }
})();

// For debugging in the browser's console: review.state, review.showTab("icon") ...
window.review = {
  state,
  note: (number) => state.notes && state.notes.notes.find((n) => n.number === number),
  restore, showTab, loadNotes,
};
