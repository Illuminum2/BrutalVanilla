// The agent as the page sees it: whether it listens (waits in `notes --wait`) or works, its messages, the live
// status card at the top of the sidebar, and an open choice between two options shown side by side. What the
// server's events say of the stages (progress) is read here too.

import { state, pipeline, tabHas } from "./state.js";
import { t, tr, stageName } from "./i18n.js";
import { $, el, api, setStatus } from "./helpers.js";
import { loadScenes } from "./models.js";
import { loadNotes, openNotes } from "./notes.js";

// What the events say: the stages approved, shipped, and a reopened stage in work (detour).
export function progress() {
  return (state.notes && state.notes.progress) || { approved: [], shipped: false, detour: null };
}

// Where a detour returns to: the card's stage, or shipped.
export function whereBack(back) {
  return back && back.shipped ? t("where_shipped") : stageName((back && back.stage) || state.info.stage);
}

// --- the agent listens or works ------------------------------------------------------------------

// Approve, Ship, the confirm that ends a reopened stage and Reopen are offered only while the agent listens:
// `notes --wait` blocks with nothing to hand over. While it works, what it shows may still change, so the
// bar says so instead, and the server refuses them (409). Notes can be written any time; they wait for it.
export function listening() { return Boolean(state.agent.waiting); }

let agentSeen = null;

// Something the reviewer sent (a note, an answer, an approval) ends the agent's wait at once: from now on it
// works, until the server says it listens again.
export function agentWoken() {
  state.agent = { ...state.agent, waiting: false };
  agentSeen = null;
  renderAgent();
  pipeline.renderSign();
}

// --- the agent: its messages, whether it waits for the reviewer and on what it works --------------

export async function loadAgent() {
  try {
    const agent = await api("GET", "/api/agent");
    const seen = JSON.stringify(agent);
    if (seen === agentSeen) return;
    const newer = agentSeen !== null && agent.messages.length > state.agent.messages.length;
    agentSeen = seen;
    state.agent = agent;
    renderAgent();
    pipeline.renderSign();
    if (newer) {
      const box = $("agentbox");
      box.classList.remove("fresh");
      void box.offsetWidth;                        // restart the highlight
      box.classList.add("fresh");
      box.scrollIntoView({ block: "nearest" });
    }
  } catch (err) {
    setStatus(t("err_server", err.message));
  }
}

// The messages of the current stage, newest first, the status card above them and the state in the bar.
export function renderAgent() {
  const chip = $("agentstate");
  const waiting = state.agent.waiting;
  chip.classList.toggle("waiting", waiting);
  chip.classList.toggle("working", !waiting);
  $("agentstatetext").textContent = t(waiting ? "agent_waiting" : "agent_working");
  const stage = state.info ? state.info.stage : null;
  const messages = state.agent.messages.filter((m) => m.stage === stage);
  $("agentbox").hidden = messages.length === 0;
  $("messages").replaceChildren(...messages.map((m) => {
    return el("li", {}, el("time", { dateTime: m.at, textContent: clock(m.at, true) }), m.text);
  }));
  renderStatus();
}

function clock(at, withDay) {
  const when = new Date(at);
  if (isNaN(when)) return at;
  return when.toLocaleString(state.lang, withDay ? { hour: "2-digit", minute: "2-digit", day: "numeric", month: "short" }
    : { hour: "2-digit", minute: "2-digit" });
}

// What the agent is doing, as far as the page knows: what the last `notes --wait` handed it.
function doing() {
  const h = state.agent.handling;
  const stage = state.info ? stageName(state.info.stage) : "";
  if (!h) return t("doing_none", stage);
  const parts = [];
  const notes = (h.notes || []).filter((n) => openNotes().some((o) => o.number === n));
  if (notes.length) parts.push(t("doing_notes", notes.map((n) => "#" + n).join(", ")));
  const events = state.notes ? state.notes.events : [];
  const withdrawn = events.length && events[events.length - 1].kind === "withdraw";   // the status card says why
  for (const e of withdrawn ? [] : (h.events || []).slice(-1)) {        // the latest decides what comes next
    if (e.kind === "stage_ok") parts.push(t("doing_stage_ok", stageName(e.stage)));
    if (e.kind === "ship") parts.push(t("doing_ship"));
    if (e.kind === "reopen") parts.push(t("doing_reopen", stageName(e.stage)));
    if (e.kind === "confirm") parts.push(t("doing_confirm", whereBack(e.back)));
  }
  if (!parts.length) parts.push(t("doing_none", stage));
  return `${parts.join(" ")} (${t("doing_since", clock(h.at, false))})`;
}

// The live status card at the top of the sidebar: a choice to make, the agent waiting, or working on what.
export function renderStatus() {
  if (!state.info) return;
  const card = $("statuscard");
  const choice = state.info.choice;
  const waiting = state.agent.waiting;
  const kind = choice ? "choice" : waiting ? "waiting" : "working";
  card.className = "statuscard " + kind;
  $("statustitle").textContent = t("status_" + kind);
  const detour = progress().detour;
  const lines = [];
  if (choice) lines.push(tr(choice.question));
  else if (waiting) lines.push(t("your_turn"));
  else lines.push(doing());
  if (detour) lines.push(t("detour_now", stageName(detour.stage), whereBack(detour.back)));
  const last = state.notes && state.notes.events.length ? state.notes.events[state.notes.events.length - 1] : null;
  if (last && last.kind === "withdraw") {
    lines.push(last.of === "ship" ? t("withdrawn_ship", tr(last.text)) : t("withdrawn", stageName(last.stage), tr(last.text)));
  }
  $("statusdetail").replaceChildren(...lines.map((line) => el("span", { textContent: line })));
  $("showchoice").hidden = !choice || choiceShown();
}

// --- two options side by side --------------------------------------------------------------------

// The open choice shows on the stage tabs of the model, instead of the model and anything beside it.
export function choiceShown() {
  return Boolean(state.info && state.info.choice && tabHas("model"));
}

export function optionCaption(i) {
  const option = state.info.choice.options[i];
  return "AB"[i] + (option.label ? " · " + tr(option.label) : "");
}

export function renderChoice() {
  const shown = choiceShown();
  $("choicebar").hidden = !shown;
  document.querySelector(".hint").hidden = shown;                // a click on an option writes no note
  if (shown) {
    $("choicequestion").textContent = tr(state.info.choice.question);
    $("takea").textContent = t("take_a") + (state.info.choice.options[0].label ? ` · ${tr(state.info.choice.options[0].label)}` : "");
    $("takeb").textContent = t("take_b") + (state.info.choice.options[1].label ? ` · ${tr(state.info.choice.options[1].label)}` : "");
  }
  renderStatus();
}

export function choiceSummary(choice) {
  const i = { A: 0, B: 1 }[choice.answer];
  const taken = i === undefined ? t("take_none") : `${"AB"[i]}${choice.options[i].label ? " · " + tr(choice.options[i].label) : ""}`;
  return el("div", { class: "choicesum" }, el("span", { textContent: tr(choice.question) }), el("b", { textContent: " → " + taken }));
}

async function answerChoice(answer) {
  for (const b of ["takea", "takeb", "takenone"]) $(b).disabled = true;
  try {
    await api("POST", "/api/choice", { answer, text: $("choicetext").value.trim() });
    agentWoken();
    $("choicetext").value = "";
    setStatus(t("choice_sent"));
    await pipeline.loadInfo();
    await Promise.all([loadNotes(), loadScenes()]);
    setTimeout(loadAgent, 800);
  } catch (err) {
    setStatus(err.message);
  } finally {
    for (const b of ["takea", "takeb", "takenone"]) $(b).disabled = false;
  }
}
$("takea").addEventListener("click", () => answerChoice("A"));
$("takeb").addEventListener("click", () => answerChoice("B"));
$("takenone").addEventListener("click", () => answerChoice("none"));
