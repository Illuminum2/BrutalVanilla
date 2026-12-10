// The sign-off bar at the bottom, for every pipeline: Approve a stage, Ship at the end, the confirm that ends a reopened stage, and
// Reopen of a finished one, with what the agent is doing meanwhile.

import { state, pipeline } from "./state.js";
import { t, stageName } from "./i18n.js";
import { $, el, api, setStatus, ask } from "./helpers.js";
import { loadNotes, openNotes } from "./notes.js";
import { progress, whereBack, listening, agentWoken, loadAgent, renderStatus } from "./agent.js";

// What is the pipeline's: its stages in order, the last of them (where the primary button is Ship), whether
// variants come after it (the mob's forms and coats), which tabs are reached and how one is shown.
const stages = () => pipeline.stages();
const lastStage = () => pipeline.lastStage();
const hasVariants = () => pipeline.hasVariants();
const reached = (tab) => pipeline.reached(tab);

state.saving = false;          // an approval or Ship is being sent

// What the bar shows, from the card's stage, the model and what the events say (progress on the server).
function signState() {
  if (!state.info || !state.notes) return null;
  if (state.saving) return "saving";
  const done = progress();
  if (done.detour) return "detour";
  if (done.shipped) return "shipped";
  if (state.info.stage !== "concept" && !state.info.model) return "building";
  if (hasVariants() && state.info.stage === lastStage() && done.approved.includes(lastStage())) {
    return state.info.variants.every((v) => v.built) ? "ship" : "variants_building";
  }
  if (done.approved.includes(state.info.stage)) return "waiting";
  return shipNext() ? "ship" : "approve";
}

// Whether the primary button is Ship: in the last stage, and with variants after its approval (variants step).
function shipNext() {
  return state.info.stage === lastStage() && (!hasVariants() || progress().approved.includes(lastStage()));
}

// The stage the bar offers to reopen: the shown tab's, once that stage is finished; after Ship the animation.
function reopenable() {
  const done = progress();
  if (!state.info || done.detour || state.saving || !listening()) return null;
  const tab = state.tab;
  if (tab === "variants") return done.shipped ? lastStage() : null;
  const finished = (stage) => done.shipped || done.approved.includes(stage)
    || stages().indexOf(stage) < stages().indexOf(state.info.stage);
  if (finished(tab)) return tab;
  return done.shipped ? lastStage() : null;
}

export function renderSign() {
  const s = gated(signState());
  $("signbar").hidden = s === null;
  if (s === null) return;
  const waiting = ["waiting", "building", "shipped", "variants_building", "busy"].includes(s);
  $("signbar").classList.toggle("waiting", waiting);
  $("signbar").classList.toggle("detour", s === "detour");
  $("signspin").hidden = !["waiting", "building", "variants_building"].includes(s);
  $("approve").hidden = waiting;
  $("approve").disabled = s === "saving";
  $("approvespin").hidden = s !== "saving";
  const shipping = shipNext();
  const detour = progress().detour;
  $("approvelabel").textContent = detour ? t("confirm_back", whereBack(detour.back))
    : shipping ? t("ship") : t("approve", stageName(state.info.stage));
  const again = reopenable();
  $("reopen").hidden = !again;
  if (again) {
    $("reopen").textContent = progress().shipped && again === lastStage()
      ? t("back_to_animation") : t("reopen_stage", stageName(again));
    $("reopen").dataset.stage = again;
  }
  const text = $("signtext");
  if (s === "detour") {
    text.replaceChildren(el("b", { textContent: t("detour", stageName(detour.stage)) }));
  } else if (waiting) {
    text.textContent = t(s);
  } else {
    const open = openNotes().length;
    text.replaceChildren(t("sign_hint") + " ", open ? el("b", { textContent: t("open_count", open) }) : t("open_count", 0));
  }
}

async function sendEvent(body) {
  state.saving = true;
  renderSign();
  try {
    await api("POST", "/api/events", body);
    agentWoken();
    await loadNotes();
    setTimeout(loadAgent, 800);
  } catch (err) {
    setStatus(err.message);
    loadAgent();                                    // refused (409): the agent works; the bar follows
  } finally {
    state.saving = false;
    renderSign();
    pipeline.renderTabs();
    renderStatus();
  }
}

$("approve").addEventListener("click", async () => {
  const open = openNotes();
  if (progress().detour) {
    if (open.length && !await ask(t("ask_confirm_open", open.length))) return;
    await sendEvent({ kind: "confirm" });
    return;
  }
  const kind = shipNext() ? "ship" : "stage_ok";
  if (open.length && !await ask(t("ask_open", open.length))) return;
  await sendEvent({ kind });
  if (kind === "stage_ok" && hasVariants() && reached("variants")) pipeline.showTab("variants");     // the variants step comes next
});

// Reopen a finished stage: a detour. The approvals stay; one confirm later returns to where the mob is now.
$("reopen").addEventListener("click", () => {
  const stage = $("reopen").dataset.stage;
  const d = $("reopendialog");
  $("reopentext").textContent = t("reopen_ask", stageName(stage), whereBack({ stage: state.info.stage, shipped: progress().shipped }));
  $("reopenyes").textContent = t("reopen_yes");
  $("reopennote").value = "";
  d.returnValue = "";
  d.addEventListener("close", async () => {
    if (d.returnValue !== "yes") return;
    await sendEvent({ kind: "reopen", stage, text: $("reopennote").value.trim() });
    if (reached(state.info.stage)) pipeline.showTab(state.info.stage);     // the result with every later stage applied
  }, { once: true });
  d.showModal();
});

// The bar's state with the agent's: a sign-off the bar would offer waits while the agent works.
function gated(s) {
  return ["approve", "ship", "detour"].includes(s) && !listening() ? "busy" : s;
}
