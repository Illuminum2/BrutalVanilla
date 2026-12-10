// The notes list in the sidebar and the dialog of closed notes: each note as a card with its rounds (the note,
// further instructions, reverts and the agent's answers), its before and after, and its buttons.

import { state, pipeline } from "./state.js";
import { t, tr, stageName } from "./i18n.js";
import { $, el, api, button, setStatus, ask, flash } from "./helpers.js";
import { requestDraw } from "./models.js";
import { describe, openNoteBox } from "./notebox.js";
import { openCompare, comparing, renderCompare } from "./compare.js";
import { agentWoken, renderStatus } from "./agent.js";
import { choiceSummary } from "./choice.js";
import { questionsSummary } from "./questions.js";
import { showLightbox } from "./pictures.js";

$("showaccepted").addEventListener("click", () => { renderAccepted(); $("accepted").showModal(); });
$("acceptedclose").addEventListener("click", () => $("accepted").close());

export async function loadNotes() {
  try {
    const notes = await api("GET", "/api/notes");
    const changed = JSON.stringify(notes) !== JSON.stringify(state.notes);
    state.notes = notes;
    if (changed) { renderNotes(); pipeline.renderSign(); pipeline.renderTabs(); renderStatus(); requestDraw(); }
    setStatus("");
  } catch (err) {
    setStatus(t("err_notes", err.message));
  }
}

// Notes in work: new or with further instructions (open), or with a revert requested (revert).
export function openNotes() { return state.notes ? state.notes.notes.filter((n) => n.status === "open" || n.status === "revert") : []; }
export function answeredNotes() { return state.notes ? state.notes.notes.filter((n) => n.status === "resolved") : []; }
const CLOSED = ["accepted", "reverted"];

function evidenceText(ev) {
  const pct = (a, b) => (100 * a / b).toFixed(1) + "%";
  return t("evidence", ev.region_changed, ev.region_pixels, pct(ev.region_changed, ev.region_pixels),
    pct(ev.view_changed, ev.view_pixels));
}

// A note as a thread, as review.py keeps it: the note itself (round 1), then each further instruction or revert
// request with the agent's answer to it.
export function noteRounds(note) {
  const first = { kind: "note", text: note.text, original: note.original, attachments: note.attachments, reply: note.reply };
  return [first, ...(note.rounds || [])];
}

// A round's before or after view; round 1's are the note's own.
export function shotUrl(note, round, which) {
  return `/shots/note_${note.number}${round === 1 ? "" : "_r" + round}_${which}.png`;
}

// The rounds that have before and after views: the answered rounds of a note on a point of the model.
export function pictureRounds(note) {
  return note.point ? noteRounds(note).flatMap((r, i) => (r.reply ? [i + 1] : [])) : [];
}

// Before and after of a round, small, in the note's card; a click opens them side by side.
function beforeAfter(note, round) {
  const reply = noteRounds(note)[round - 1].reply;
  const pair = el("div", { class: "pair" });
  for (const which of ["before", "after"]) {
    const img = el("img", { src: `${shotUrl(note, round, which)}?v=${encodeURIComponent(reply.at)}`, alt: t(which), loading: "lazy" });
    const fig = el("figure", {}, img, el("figcaption", { textContent: t(which) }));
    img.addEventListener("error", () => { fig.replaceChildren(el("figcaption", { textContent: t("no_image", t(which)) })); });
    img.addEventListener("click", (e) => { e.stopPropagation(); openCompare(note, round); });
    pair.append(fig);
  }
  return pair;
}

// One round of a note: what the reviewer asked (the note, further instructions or a revert), then the answer.
function roundBlock(note, round, n, count) {
  const box = el("div", { class: "round" + (n === count && n > 1 && !round.reply ? " current" : "") });
  if (round.kind !== "note") {
    const head = round.kind === "instruction" ? "round_instruction" : round.text ? "round_revert" : "round_revert_plain";
    box.append(el("div", { class: "roundhead", textContent: t(head) }));
  }
  if (round.original || round.text) {
    box.append(el("div", { class: "text", textContent: round.original || round.text }));   // the reviewer's own words
  }
  if (round.attachments && round.attachments.length) box.append(attachedImages(note, round.attachments));
  for (const earlier of n === 1 ? note.earlier || [] : []) {         // answers of a note reopened without words (old)
    box.append(el("div", { class: "earlier", textContent: `${t("earlier")} ${tr(earlier.text)}` }));
  }
  if (round.reply) {
    box.append(el("div", { class: "reply" }, el("b", { textContent: t("agent") }), " " + tr(round.reply.text)));
    if (round.reply.evidence) box.append(el("div", { class: "evidence", textContent: evidenceText(round.reply.evidence) }));
    if (round.reply.unverified) box.append(el("div", { class: "unverified", textContent: `${t("not_verified")} ${round.reply.unverified}` }));
  }
  return box;
}

// One note as a card: what it is on, its stage, its rounds, before and after of the latest answer, and its
// buttons. An answered note is accepted, takes further instructions or is reverted; a closed one (in the
// dialog) takes further instructions, and an accepted one can still be reverted.
function noteCard(note, inDialog) {
  const li = el("li", { class: note.status });
  li.dataset.number = note.number;
  li.append(el("div", { class: "nhead" },
    el("span", { class: "pill " + note.status, textContent: t("pill_" + note.status) }),
    el("b", { textContent: "#" + note.number }), el("span", { textContent: describe(note) }),
    el("span", { class: "stagetag", textContent: t("stage_tag", stageName(note.stage)) }),
    ...pipeline.noteTags(note)));
  if (note.choice) li.append(choiceSummary(note.choice));
  if (note.questions) li.append(questionsSummary(note.questions));
  const rounds = noteRounds(note);
  rounds.forEach((round, i) => li.append(roundBlock(note, round, i + 1, rounds.length)));
  const pictured = pictureRounds(note);
  if (pictured.length) li.append(beforeAfter(note, pictured[pictured.length - 1]));
  const row = el("div", { class: "row" });
  const change = (body) => async () => {
    await api("POST", `/api/notes/${note.number}`, body);
    agentWoken();                                   // an accepted answer or a note back in work ends the agent's wait
    await loadNotes();
    if (inDialog) renderAccepted();
  };
  if (note.status === "resolved") row.append(button(t("accept"), change({ status: "accepted" })));
  if (["resolved", ...CLOSED].includes(note.status)) {
    row.append(button(t("add_instructions"), async () => {
      if (inDialog) $("accepted").close();
      openNoteBox({ kind: "instruct", number: note.number }, t("instruct_where", note.number), null);
    }));
  }
  if (["resolved", "accepted"].includes(note.status)) {
    row.append(button(t("revert"), async () => {
      const reason = await askRevert(note);
      if (reason !== null) await change({ status: "revert", text: reason })();
    }));
  }
  if (!inDialog) {
    row.append(button(t("delete"), async () => {
      if (!await ask(t("ask_delete", note.number))) return;
      await api("DELETE", `/api/notes/${note.number}`);
      await loadNotes();
    }));
  }
  li.append(row);
  li.addEventListener("click", (e) => {
    if (e.target.closest("button, img")) return;
    if (pictured.length) { openCompare(note); return; }
    if (inDialog) $("accepted").close();
    pipeline.restore(note);
  });
  return li;
}

// The reason for a revert, or null when cancelled; an empty reason is fine.
function askRevert(note) {
  return new Promise((resolve) => {
    const d = $("revertdialog");
    $("reverttext").textContent = t("revert_ask", note.number);
    $("revertreason").value = "";
    d.returnValue = "";
    d.addEventListener("close", () => resolve(d.returnValue === "yes" ? $("revertreason").value.trim() : null), { once: true });
    d.showModal();
  });
}

// The sidebar lists the notes in work and the answered ones; closed ones (accepted or reverted) are in their own
// dialog. Accept all accepts the answered ones, after asking.
export function renderNotes() {
  const shown = state.notes.notes.filter((n) => !CLOSED.includes(n.status));
  $("notes").replaceChildren(...shown.map((n) => noteCard(n, false)));
  $("nonotes").hidden = shown.length > 0;
  const open = openNotes().length;
  $("notecount").textContent = open ? t("open_short", open) : "";
  const closed = state.notes.notes.length - shown.length;
  $("showaccepted").textContent = t("show_accepted", closed);
  $("showaccepted").disabled = closed === 0;
  const answered = answeredNotes().length;
  $("acceptall").hidden = answered === 0;
  $("acceptall").textContent = t("accept_all", answered);
  if ($("accepted").open) renderAccepted();
  if ($("compareview").open && comparing.note) {
    comparing.note = state.notes.notes.find((n) => n.number === comparing.note.number) || null;
    if (comparing.note) renderCompare(); else $("compareview").close();
  }
}

export function renderAccepted() {
  const closed = state.notes.notes.filter((n) => CLOSED.includes(n.status));
  $("acceptedlist").replaceChildren(...closed.map((n) => noteCard(n, true)));
  if (!closed.length) $("accepted").close();
}

// Accept all answered notes in one request, all or none: the ones answered when the reviewer asked to; if one
// of them changed meanwhile (the agent, another window), the server accepts none and the list is read again.
$("acceptall").addEventListener("click", async () => {
  const numbers = answeredNotes().map((n) => n.number);
  if (!numbers.length || !await ask(t("accept_all_ask", numbers.length), t("accept_all_yes"))) return;
  try {
    await api("POST", "/api/notes/accept", { numbers });
    agentWoken();
  } catch (err) {
    setStatus(err.message);
  }
  await loadNotes();
});

// The images attached to a note (or to one of its rounds), as thumbnails; a click shows one large.
export function attachedImages(note, names = note.attachments) {
  return el("div", { class: "attachthumbs" }, ...names.map((name, i) => {
    const img = el("img", { src: "/attachments/" + encodeURIComponent(name), alt: t("attached", i + 1), loading: "lazy" });
    const fig = el("figure", { class: "attachthumb" }, img);
    img.addEventListener("error", () => { fig.hidden = true; });      // written on another computer
    img.addEventListener("click", (e) => { e.stopPropagation(); showLightbox(img.src, `#${note.number} ${t("attached", i + 1)}`); });
    return fig;
  }));
}

export function flashNote(number) {
  const li = $("notes").querySelector(`[data-number="${number}"]`);
  if (li) flash(li);
}
