// The review page. The model is drawn in the browser by viewer.js from the scene the server computes,
// with the camera of `python tools/assets.py preview <id> --camera ...`, so a note's camera shows the
// agent the same view; the server looks up clicked points. Before there is a model, the page shows the
// concept: a summary of the card and behaviour.md, the references, and the full texts behind
// "Details". The page is in English or German; German content comes from the mob's review/de.json
// (English text -> German) where it has an entry. The agent's messages (`notes --ask`) show at the top
// of the sidebar, under a status card that says whether the agent works or waits for the reviewer
// (`notes --wait`) and on what; the bottom bar says it too. The stages are tabs: each shows its own view
// of the current model, and a note written on a tab belongs to that stage. A finished stage can be
// reopened (a detour: one confirm returns to where the mob was), and the agent can offer two options
// in a dialog for the reviewer to take one or neither. The agent's questions pop up over the page.
// An answered note takes further instructions or a revert request as further rounds of the same note, and
// shows each answered round's before and after side by side. The page tells the server its language.
//
// This is the mob pipeline's entry: it hands the core (../core/) what is the mob's own (start, page.js), then loads
// the mob and watches it. For debugging, window.review holds the page's state and a few of its functions.

import { state } from "../core/state.js";
import { t, stageName, tellLanguage, applyLanguage, loadGerman } from "../core/i18n.js";
import { $, el, api, query, setStatus } from "../core/helpers.js";
import { start } from "../core/page.js";
import { shownSlots, loadScenes, loadFrames, requestDraw, buildViewButtons } from "../core/models.js";
import { fillAnimations } from "../core/animation.js";
import { loadNotes } from "../core/notes.js";
import { openCompare } from "../core/compare.js";
import { progress, loadAgent, renderAgent } from "../core/agent.js";
import { renderChoice } from "../core/choice.js";
import { loadRefs } from "../core/pictures.js";
import { TEXTS } from "./texts.js";
import { TABS, STAGES, LAST_STAGE, reached, renderTabs, showTab, tabOfStage, showStage, restore } from "./stages.js";
import { mainFile, hasVariants, variantLabel, fillModels } from "./variants.js";
import { renderSign } from "../core/signoff.js";
import { renderConcept, loadConcept, describeTarget } from "./concept.js";

start({
  texts: TEXTS,
  tabs: TABS,
  // the kinds of clip the play data knows, in the dropdown's order (docs/mobs/animating.md#how-the-game-plays-a-clip)
  clipKinds: ["gait", "trim", "action", "ambient", "gesture", "base"],
  relabel() {
    $("reopennote").placeholder = t("reopen_note");
    if (state.info) showStage();
    if (state.concept) renderConcept();
  },
  loadInfo,
  renderTabs,
  renderSign,
  restore,
  stages: () => STAGES,
  lastStage: () => LAST_STAGE,
  hasVariants,
  reached,
  showTab,
  // a note on the model belongs to the stage of the tab it was written on; one on the concept to the concept
  noteStage: (p) => (p.kind !== "model" ? "concept" : state.tab === "variants" ? LAST_STAGE : state.tab),
  modelLabel: variantLabel,
  noteTags: (note) => (state.info && note.model && note.model !== mainFile()
    ? [el("span", { class: "stagetag", textContent: t("variant_tag", variantLabel(note.model)) })] : []),
  describeTarget,
});

// The server's view of the mob; if the chosen model is gone (a variant removed), the main one.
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

// The agent may build the model, change the card or answer notes while the page is open. When the
// card's stage changes or the first model appears, the page goes to that stage's view by itself.
async function watch() {
  try {
    const before = state.info;
    const info = await fetchInfo();
    const changed = (name) => name && before.stamps[name] !== info.stamps[name];
    const choiceKey = (i) => JSON.stringify(i.choice);
    if (info.stage !== before.stage || (!before.model && info.model)) {
      await loadInfo();
      markUpdated(info.stage !== before.stage ? t("now_stage", stageName(info.stage)) : t("model_built"));
      showTab(tabOfStage(info.stage));
    } else if (choiceKey(info) !== choiceKey(before)) {
      await loadInfo();                              // a choice offered, rebuilt or answered
      if (info.choice && !before.choice && state.tab === "concept") $("showchoice").click();
      fillModels();
      await loadScenes();
      requestDraw();
    } else if (info.model !== before.model || changed(state.model) || changed(state.compare)
               || JSON.stringify(info.models) !== JSON.stringify(before.models)) {
      const updated = changed(state.model) || changed(state.compare) || info.model !== before.model;
      await loadInfo();
      if (updated) {
        markUpdated(info.model !== before.model ? t("showing", info.model) : t("model_updated"));
        await loadScenes();
      }
    } else if (String(info.plays) !== String(before.plays)) {
      await loadInfo();                              // the card or the vocabulary changed: what plays with a clip may have
      await Promise.all(shownSlots().map((slot) => loadFrames(slot, true)));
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
    await Promise.all([loadNotes(), loadRefs(), loadConcept(), loadGerman(), loadAgent()]);
    applyLanguage();
    const stage = reached("variants") && !progress().shipped ? "variants" : state.info.stage;
    showTab(state.info.choice ? (reached(state.info.choice.stage) && state.info.choice.stage !== "concept" ? state.info.choice.stage : "model")
      : stage === "concept" && state.info.model ? "model" : stage);
    setInterval(watch, 2000);
  } catch (err) {
    setStatus(t("err_start", err.message));
  }
})();

// For debugging in the browser's console: review.state, review.openCompare(review.note(13)) ...
window.review = {
  state,
  note: (number) => state.notes && state.notes.notes.find((n) => n.number === number),
  openCompare, restore, showTab, loadNotes,
};
