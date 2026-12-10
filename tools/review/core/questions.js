// The agent's questions: a modal card over the page, or a pill while minimised, whose answers go back as a note.

import { t, tr } from "./i18n.js";
import { $, el, api, setStatus } from "./helpers.js";
import { attachImages } from "./attach.js";
import { loadNotes } from "./notes.js";
import { agentWoken, loadAgent } from "./agent.js";

// The agent asks 1 to 4 questions at once (`notes --question` or `--questions-file`): single choice (radio
// buttons), multiple choice (checkboxes), each with an "Other" text, or free text. They pop up as a modal card
// over the page. The reviewer can minimise it to a floating pill to look at the model; it never goes away
// unanswered. Send posts all answers together; they reach the agent as a note. The page asks the server for
// them every two seconds, as it watches the model and the agent.
const questions = {
  open: null,                   // the open set from review/questions.json, or null
  seen: "",                     // the last answer of /api/questions, to render only on a change
  minimised: "",                // the set (its time) the reviewer minimised
  sending: false,
};

async function loadQuestions() {
  try {
    const { questions: open } = await api("GET", "/api/questions");
    const seen = JSON.stringify(open);
    if (seen === questions.seen) return;
    const fresh = open && (!questions.open || questions.open.at !== open.at);
    questions.seen = seen;
    questions.open = open;
    // a new set pops up, unless the reviewer is writing a note or answering another question of the page
    if (fresh && (!$("notebox").hidden || document.querySelector("dialog[open]"))) questions.minimised = open.at;
    renderQuestions(fresh);
  } catch (err) {
    setStatus(t("err_server", err.message));
  }
}

// The card (or the pill) for the open set; the reviewer's answers so far are kept when it is drawn again.
// Images that go with the answers: one set for all questions, kept while the list redraws.
const questionImages = attachImages($("qattach"), $("qform"));

function renderQuestions(fresh = false) {
  const open = questions.open;
  const d = $("questions");
  if (!open) {
    if (d.open) d.close();
    $("qpill").hidden = true;
    return;
  }
  if (fresh) questionImages.clear();                // images chosen for an earlier set do not carry over
  const draft = fresh ? null : questionsDraft();
  $("qlist").replaceChildren(...open.items.map(questionBlock));
  if (draft) restoreQuestionsDraft(draft);
  checkAnswers();
  const minimised = questions.minimised === open.at;
  $("qpilltext").textContent = t("q_pill", open.items.length);
  $("qpill").hidden = !minimised;
  $("qpill").classList.toggle("fresh", fresh);
  if (!minimised && !d.open) {
    d.showModal();
    const first = $("qlist").querySelector("input, textarea");
    if (first) first.focus();
  }
}

// One question: its header, its text and, as its kind asks, options with an "Other" text, or a text box.
function questionBlock(item, n) {
  const name = "q" + n;
  const box = el("fieldset", { class: "q" });
  box.dataset.kind = item.kind;
  box.append(el("legend", {}, el("span", { class: "qchip", textContent: tr(item.header) }),
    el("span", { class: "qtext", textContent: tr(item.question) })));
  box.append(el("p", { class: "qkind", textContent: t({ single: "q_one", multiple: "q_many", text: "q_free" }[item.kind]) }));
  if (item.kind === "text") {
    box.append(el("textarea", { class: "qanswer", rows: 3, placeholder: t("q_text_ph") }));
    return box;
  }
  const type = item.kind === "single" ? "radio" : "checkbox";
  item.options.forEach((option, i) => {
    const label = el("span", { class: "qlabel", textContent: tr(option.label) });
    if (option.recommended) label.append(" ", el("em", { class: "qrec", textContent: t("q_recommended") }));
    const text = el("span", { class: "qoptbody" }, label);
    if (option.description) text.append(el("span", { class: "qdesc", textContent: tr(option.description) }));
    box.append(el("label", { class: "qopt" }, el("input", { type, name, value: String(i) }), text));
  });
  const other = el("textarea", { class: "qothertext", rows: 1, placeholder: t("q_other_ph") });
  const pick = el("input", { type, name, value: "other" });
  other.addEventListener("input", () => {
    if (other.value.trim()) pick.checked = true;
    other.style.height = "auto";                       // one line high, growing with the text
    other.style.height = other.scrollHeight + 2 + "px";
  });
  box.append(el("label", { class: "qopt qother" }, pick,
    el("span", { class: "qoptbody" }, el("span", { class: "qlabel", textContent: t("q_other") }), other)));
  return box;
}

// What the form holds now: per question the checked inputs' values and the texts.
function questionsDraft() {
  return [...$("qlist").querySelectorAll("fieldset.q")].map((box) => ({
    checked: [...box.querySelectorAll("input:checked")].map((e) => e.value),
    other: box.querySelector(".qothertext")?.value ?? "",
    text: box.querySelector(".qanswer")?.value ?? "",
  }));
}

function restoreQuestionsDraft(draft) {
  [...$("qlist").querySelectorAll("fieldset.q")].forEach((box, n) => {
    const kept = draft[n];
    if (!kept) return;
    for (const input of box.querySelectorAll("input[type=radio], input[type=checkbox]")) {
      input.checked = kept.checked.includes(input.value);
    }
    if (box.querySelector(".qothertext")) box.querySelector(".qothertext").value = kept.other;
    if (box.querySelector(".qanswer")) box.querySelector(".qanswer").value = kept.text;
  });
}

// The answers as the server takes them ({picked: [labels], text}), or null while one is missing.
function collectAnswers() {
  if (!questions.open) return null;
  const answers = [];
  for (const [n, kept] of questionsDraft().entries()) {
    const item = questions.open.items[n];
    if (item.kind === "text") {
      if (!kept.text.trim()) return null;
      answers.push({ picked: [], text: kept.text.trim() });
      continue;
    }
    const other = kept.checked.includes("other");
    const picked = kept.checked.filter((v) => v !== "other").map((v) => item.options[Number(v)].label);
    if (other && !kept.other.trim()) return null;
    if (!picked.length && !other) return null;
    answers.push({ picked, text: other ? kept.other.trim() : "" });
  }
  return answers;
}

function checkAnswers() {
  $("qsend").disabled = questions.sending || collectAnswers() === null;
}

function minimiseQuestions() {
  if (!questions.open) return;
  questions.minimised = questions.open.at;
  if ($("questions").open) $("questions").close();
  renderQuestions();
}

async function sendAnswers() {
  const answers = collectAnswers();
  if (!answers || questions.sending) return;
  questions.sending = true;
  checkAnswers();
  try {
    const attachments = await questionImages.upload();
    await api("POST", "/api/questions", { asked: questions.open.at, answers, attachments });
    questionImages.clear();
    agentWoken();
    setStatus(t("q_sent"));
    questions.open = null;
    questions.seen = "null";
    renderQuestions();
    await loadNotes();
    setTimeout(loadAgent, 800);                     // the agent stops waiting when it gets the answers
  } catch (err) {
    setStatus(err.message);
    questions.seen = "";                            // perhaps the agent asked anew: read the questions again
    await loadQuestions();
  } finally {
    questions.sending = false;
    checkAnswers();
  }
}

// The answered questions in a note's card: per question its header, the question and what was answered.
export function questionsSummary(asked) {
  return el("div", { class: "qsum" }, ...asked.items.map((item) => {
    const said = item.answer.picked.map(tr);
    if (item.answer.text) said.push(`“${item.answer.original || item.answer.text}”`);   // the reviewer's own words
    return el("div", {}, el("span", { class: "qchip", textContent: tr(item.header) }), " ",
      el("span", { textContent: tr(item.question) }), el("b", { textContent: " → " + said.join(", ") }));
  }));
}

$("qform").addEventListener("input", checkAnswers);
$("qform").addEventListener("change", checkAnswers);
$("qform").addEventListener("submit", (e) => { e.preventDefault(); sendAnswers(); });
// Shift+Enter sends from anywhere in the card, once every question has an answer. A plain Enter is a new line
// in a text box and does nothing on an option (no implicit submit).
$("qform").addEventListener("keydown", (e) => {
  if (e.key !== "Enter" || e.isComposing) return;
  if (e.shiftKey) {
    e.preventDefault();
    sendAnswers();
  } else if (e.target.matches("input")) {
    e.preventDefault();
  }
});
$("qminimise").addEventListener("click", minimiseQuestions);
// Escape minimises; however else the card closes, it stays as the pill while the questions are open.
$("questions").addEventListener("cancel", (e) => { e.preventDefault(); minimiseQuestions(); });
$("questions").addEventListener("close", () => { if (questions.open) minimiseQuestions(); });
$("qpill").addEventListener("click", () => {
  questions.minimised = "";
  renderQuestions();
});
// The language buttons redraw the page (applyLanguage); the questions follow, keeping the answers so far.
for (const lang of ["lang-en", "lang-de"]) $(lang).addEventListener("click", () => renderQuestions());
loadQuestions();
setInterval(loadQuestions, 2000);
