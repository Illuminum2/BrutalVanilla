// A choice of two options the agent offers (`notes --options`): two built models in a dialog over the page, live at
// one camera, for the reviewer to take one or neither, with an optional note. The options are named by their letters
// (A and B unless the agent names them). Three ways to look at them, as a note's before and after (compare.js): side
// by side (stacked in a narrow window), swipe (the second over the first, cut at a line that is dragged) and flip
// (one at a time, in the same place). The dialog can be closed without answering, minimised to a pill over the page;
// the pill or the status card brings it back while the choice is open. The page's animation row moves into the
// dialog while it is open and plays the options; the options' viewers are models.js's (optionSlots).

import { state, pipeline, tabHas } from "./state.js";
import { t, tr } from "./i18n.js";
import { $, el, api, setStatus } from "./helpers.js";
import { loadScenes } from "./models.js";
import { animations, setAnimation } from "./animation.js";
import { agentWoken, loadAgent, renderStatus } from "./agent.js";
import { loadNotes } from "./notes.js";

const choosing = {
  at: "",                       // the open choice (its time) the dialog was last drawn for
  minimised: "",                // the choice (its time) the reviewer closed without answering
  mode: "pair",                 // pair, swipe or flip; kept from choice to choice
  flipped: false,               // flip shows the second option
  split: 0.5,                   // where the swipe line is, of the views' width
};

// Where the animation row lives when the dialog is closed.
const rowHome = { parent: $("animrow").parentElement, next: $("animrow").nextElementSibling };

export function choiceOpen() { return $("choiceview").open; }

// The options' names: as offered, A and B for a choice offered before options had letters.
export function optionLetters(choice) { return choice.options.map((option, i) => option.letter || "AB"[i]); }

function optionCaption(choice, i) {
  const label = choice.options[i].label;
  return optionLetters(choice)[i] + (label ? " · " + tr(label) : "");
}

// The dialog, the pill and the status card for the open choice. A choice new to the page pops up, unless the
// reviewer is writing a note or has another dialog open; then it waits as the pill.
export function renderChoice() {
  const choice = state.info && state.info.choice;
  if (!choice) {
    choosing.at = "";
    if (choiceOpen()) $("choiceview").close();
    $("choicepill").hidden = true;
    renderStatus();
    return;
  }
  if (choice.at !== choosing.at) {
    choosing.at = choice.at;
    choosing.flipped = false;
    $("choicetext").value = "";
    const busy = !$("notebox").hidden || document.querySelector("dialog[open]:not(#choiceview)");
    choosing.minimised = busy ? choice.at : "";
  }
  const letters = optionLetters(choice);
  $("choicequestion").textContent = tr(choice.question);
  ["takea", "takeb"].forEach((id, i) => {
    const label = choice.options[i].label;
    $(id).textContent = t("take", letters[i]) + (label ? " · " + tr(label) : "");
  });
  $("choicepilltext").textContent = t("choice_pill", ...letters);
  if (choosing.minimised !== choice.at && !choiceOpen()) openDialog();
  showOptions();
  $("choicepill").hidden = choiceOpen();
  renderStatus();
}

// The status card's button and the pill bring the dialog back.
export function openChoice() {
  if (!state.info || !state.info.choice) return;
  choosing.minimised = "";
  renderChoice();
}

function openDialog() {
  $("choiceanim").append($("animrow"));
  $("choiceview").showModal();
  playbackChanged();
}

// What plays: the options' animations in the dialog, the page's after it (none on a tab without playback). The
// animation shown stays if the other side has it too.
function playbackChanged() {
  const keep = (choiceOpen() || tabHas("play")) && animations().some((a) => a.name === state.animation);
  loadScenes()
    .then(() => setAnimation(keep ? state.animation : "", keep ? state.time : 0, keep ? state.clock : 0))
    .catch((err) => setStatus(err.message));
}

// The views in the chosen way of looking, their captions and the hint.
function showOptions() {
  const choice = state.info.choice, mode = choosing.mode;
  for (const b of $("choicemode").querySelectorAll("button")) b.setAttribute("aria-pressed", String(b.dataset.mode === mode));
  $("optviews").className = "optviews " + mode;
  [1, 2].forEach((n) => {
    $("optview" + n).classList.toggle("away", mode === "flip" && (n === 2) !== choosing.flipped);
    $("optcap" + n).textContent = optionCaption(choice, n - 1);
    $("optcap" + n).className = "cmplabel " + (mode === "swipe" && n === 2 ? "right" : "left");   // swiped: either side
  });
  $("choicehint").textContent = t("choice_hint_" + mode, ...optionLetters(choice));
  placeSplit();
}

// The swipe line, and the second option cut at it; both views have the same size and camera, so they line up.
function placeSplit() {
  const swipe = choosing.mode === "swipe";
  const x = choosing.split * $("optview1").clientWidth;
  $("choicesplit").hidden = !swipe;
  $("choicesplit").style.left = x + "px";
  $("optview2").style.clipPath = swipe ? `inset(0 0 0 ${x}px)` : "";
}

function flipOptions() {
  choosing.flipped = !choosing.flipped;
  showOptions();
}

// A click on an option's view that did not turn the camera (models.js): in flip mode, the other option.
export function optionClicked() {
  if (choosing.mode === "flip") flipOptions();
}

// The answered choice in a note's card: the question and what was taken.
export function choiceSummary(choice) {
  const i = optionLetters(choice).indexOf(choice.answer);
  const taken = i < 0 ? t("take_none") : optionCaption(choice, i);
  return el("div", { class: "choicesum" }, el("span", { textContent: tr(choice.question) }), el("b", { textContent: " → " + taken }));
}

const ANSWER_BUTTONS = ["takea", "takeb", "takenone"];

async function answerChoice(answer) {
  for (const b of ANSWER_BUTTONS) $(b).disabled = true;
  try {
    await api("POST", "/api/choice", { answer, text: $("choicetext").value.trim() });
    agentWoken();
    $("choicetext").value = "";
    setStatus(t("choice_sent"));
    await pipeline.loadInfo();                      // no choice now: the dialog closes
    await Promise.all([loadNotes(), loadScenes()]);
    setTimeout(loadAgent, 800);
  } catch (err) {
    setStatus(err.message);
  } finally {
    for (const b of ANSWER_BUTTONS) $(b).disabled = false;
  }
}

$("takea").addEventListener("click", () => answerChoice(optionLetters(state.info.choice)[0]));
$("takeb").addEventListener("click", () => answerChoice(optionLetters(state.info.choice)[1]));
$("takenone").addEventListener("click", () => answerChoice("none"));
$("choiceminimise").addEventListener("click", () => $("choiceview").close());
// However the dialog closes (Minimise, Escape, answered), the row goes back to the page; unanswered, the pill stays.
// The close event comes a moment after the dialog closed: if it was opened again meanwhile, it stays as it is.
$("choiceview").addEventListener("close", () => {
  if (choiceOpen()) return;
  rowHome.parent.insertBefore($("animrow"), rowHome.next);
  choosing.minimised = choosing.at;
  $("choicepill").hidden = !choosing.at;
  renderStatus();
  playbackChanged();
});
$("choicepill").addEventListener("click", openChoice);
$("showchoice").addEventListener("click", openChoice);
// the whole status card of a choice brings it back, through its button (which the pipeline may also listen to)
$("statuscard").addEventListener("click", (e) => {
  if (state.info && state.info.choice && !e.target.closest("button")) $("showchoice").click();
});

for (const b of $("choicemode").querySelectorAll("button")) {
  b.addEventListener("click", () => { choosing.mode = b.dataset.mode; showOptions(); });
}
new ResizeObserver(placeSplit).observe($("optviews"));
// the swipe line follows the pointer while it is held, and the arrow keys while it has the focus
$("choicesplit").addEventListener("pointerdown", (e) => $("choicesplit").setPointerCapture(e.pointerId));
$("choicesplit").addEventListener("pointermove", (e) => {
  if (!$("choicesplit").hasPointerCapture(e.pointerId)) return;
  const r = $("optview1").getBoundingClientRect();
  choosing.split = Math.min(1, Math.max(0, (e.clientX - r.left) / r.width));
  placeSplit();
});
$("choicesplit").addEventListener("keydown", (e) => {
  if (e.key !== "ArrowLeft" && e.key !== "ArrowRight") return;
  e.preventDefault();
  choosing.split = Math.min(1, Math.max(0, choosing.split + (e.key === "ArrowLeft" ? -0.05 : 0.05)));
  placeSplit();
});
// Space flips in flip mode, except while writing the note or in the animation row's fields
document.addEventListener("keydown", (e) => {
  if (!choiceOpen() || choosing.mode !== "flip" || e.key !== " " || e.target.closest("textarea, input, select")) return;
  e.preventDefault();
  flipOptions();
});
