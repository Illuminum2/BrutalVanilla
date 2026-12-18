// The objects review page: Regenerate asks the server for a batch of fresh seeds of the chosen definition and
// age and shows them in the grid; a click replays that object from its retained inputs (definition, seed, age,
// environment) and shows it beside the grid with its metadata and whether the replay equals the grid's entry.
// Moving the age slider asks again for the same seeds at the new age, so the same trees grow.
// Seeds stay the decimal strings the server sends; the page never turns them into numbers.

import { BlockView } from "./view.js";
import { roleColour } from "./roles.js";
import { t, applyLanguage, setLanguage } from "./texts.js";

const $ = (id) => document.getElementById(id);
const AGE_WAIT_MS = 250;        // the slider asks for a batch once it has rested this long
const state = { definitions: [], results: [], selected: -1, replayed: null, request: 0 };
const views = {
  grid: new BlockView($("grid"), { ground: true, compass: true, notice: true }),
  detail: new BlockView($("detail"), { ground: true, compass: true }),
  blocks: new BlockView($("blocks")),
};

async function api(path, body) {
  const reply = await fetch(path, body ? { method: "POST", body: JSON.stringify(body) } : {});
  const data = await reply.json();
  if (!reply.ok) throw new Error(data.error ? `${data.error.code}: ${data.error.message}` : reply.statusText);
  return data;
}

function status(text, failed = false) {
  $("status").textContent = text;
  $("status").classList.toggle("error", failed);
}

function cell(container, label, onClick) {
  const div = document.createElement("div");
  div.className = "cell";
  const span = document.createElement("span");
  span.className = "label";
  span.textContent = label;
  div.append(span);
  if (onClick) div.addEventListener("click", onClick);
  container.append(div);
  return div;
}

function clearCells(container) {
  for (const old of container.querySelectorAll(":scope > .cell, :scope > .role")) old.remove();
}

function family() {
  const chosen = state.definitions.find((d) => d.id === $("definition").value);
  return chosen ? chosen.family : null;
}

// A batch of fresh seeds, or with `seeds` the same objects again at the slider's age (the selection is kept
// and replayed). An answer overtaken by a later request is dropped.
async function regenerate(seeds = null) {
  const request = ++state.request;
  status(t("working"));
  try {
    const count = Math.max(1, Math.min(64, Number($("count").value) || 9));
    const data = await api("/api/batch", { definition: $("definition").value, age: Number($("age").value),
      ...(seeds ? { seeds } : { count }) });
    if (request !== state.request) return;
    state.results = data.results;
    if (!seeds) state.selected = -1;
    state.replayed = null;
    showGrid();
    if (state.selected >= 0) await select(state.selected); else showSelected();
    status(t("generated", data.results.length));
  } catch (e) {
    if (request === state.request) status(t("failed", e.message), true);
  }
}

// The same seeds at the slider's age; a fresh batch when there are none yet.
function regrow() {
  const seeds = state.results.map((r) => r.input.seed);
  regenerate(seeds.length ? seeds : null);
}

function showAge() {
  const age = Number($("age").value);
  $("age-value").textContent = age.toFixed(2);
  for (const b of document.querySelectorAll(".age .marks button")) {
    b.style.setProperty("--at", b.dataset.age);
    b.classList.toggle("on", Math.abs(Number(b.dataset.age) - age) < 0.005);
  }
}

function enableAge() {
  const aged = family() === "tree";
  document.querySelector(".age").classList.toggle("off", !aged);
  for (const el of document.querySelectorAll(".age input, .age button")) el.disabled = !aged;
}

function showGrid() {
  const grid = $("grid");
  clearCells(grid);
  const columns = Math.ceil(Math.sqrt(state.results.length));
  grid.style.gridTemplateColumns = `repeat(${columns}, 1fr)`;
  grid.style.gridTemplateRows = `repeat(${Math.ceil(state.results.length / columns)}, 1fr)`;
  const items = state.results.map((result, i) => {
    const label = result.ok ? result.input.seed : `${result.error.code}: ${result.error.message}`;
    const div = cell(grid, label, () => select(i));
    div.classList.toggle("failed", !result.ok);
    div.classList.toggle("selected", i === state.selected);
    return { cell: div, blocks: result.ok ? result.object.blocks : null };
  });
  views.grid.show(items);
  showRoles();
}

// The blocks panel: a row per role in the batch, its cube in its colour and beside it its name and colour.
function showRoles() {
  const container = $("blocks");
  clearCells(container);
  const roles = new Set();
  for (const r of state.results) if (r.ok) for (const b of r.object.blocks) roles.add(b[3]);
  views.blocks.show([...roles].sort().map((role) => {
    const row = Object.assign(document.createElement("div"), { className: "role" });
    container.append(row);
    const swatch = cell(row, "");
    const name = Object.assign(document.createElement("span"), { className: "name", textContent: role });
    name.append(Object.assign(document.createElement("span"), { className: "colour", textContent: roleColour(role) }));
    row.append(name);
    return { cell: swatch, blocks: [[0, 0, 0, role, "none"]] };
  }));
}

async function select(i) {
  state.selected = i;
  for (const [k, div] of $("grid").querySelectorAll(".cell").entries()) div.classList.toggle("selected", k === i);
  try {
    const data = await api("/api/replay", { input: state.results[i].input });
    state.replayed = data.results[0];
  } catch (e) {
    state.replayed = { ok: false, error: { code: "replay", message: e.message } };
  }
  showSelected();
}

function showSelected() {
  const container = $("detail");
  clearCells(container);
  const info = $("info");
  info.replaceChildren();
  const chosen = state.results[state.selected];
  if (!chosen) {
    views.detail.show([]);
    info.append(Object.assign(document.createElement("dd"), { textContent: t("no_selection") }));
    return;
  }
  const replayed = state.replayed;
  const object = replayed && replayed.ok ? replayed.object : null;
  views.detail.show([{ cell: cell(container, ""), blocks: object ? object.blocks : null }]);
  const same = object && chosen.ok && JSON.stringify(object) === JSON.stringify(chosen.object);
  const rows = [
    [t("definition"), chosen.input.definition],
    [t("seed"), chosen.input.seed],
    [t("age"), chosen.input.age ?? t("no_age")],
    [t("revision"), object ? object.meta.revision : "?"],
    [t("block_count"), object ? object.blocks.length : "?"],
    [t("branches"), object ? object.branches.length : "?"],
    [t("attachments"), object ? object.attachments.length : "?"],
    [t("replay"), object ? t(same ? "replay_same" : "replay_differs")
      : `${replayed.error.code}: ${replayed.error.message}`, !same],
  ];
  for (const [name, value, bad] of rows) {
    const dd = Object.assign(document.createElement("dd"), { textContent: String(value) });
    dd.classList.toggle("bad", Boolean(bad));
    info.append(Object.assign(document.createElement("dt"), { textContent: name }), dd);
  }
}

async function start() {
  applyLanguage();
  for (const code of ["en", "de"]) {
    $("lang-" + code).addEventListener("click", () => {
      setLanguage(code);
      showSelected();
      for (const view of Object.values(views)) view.draw();
    });
  }
  $("regenerate").addEventListener("click", () => regenerate());
  $("definition").addEventListener("change", () => { enableAge(); regenerate(); });
  let waiting = null;
  const ageChanged = () => {
    showAge();
    clearTimeout(waiting);
    waiting = setTimeout(regrow, AGE_WAIT_MS);
  };
  $("age").addEventListener("input", ageChanged);
  for (const b of document.querySelectorAll(".age .marks button")) {
    b.addEventListener("click", () => { $("age").value = b.dataset.age; ageChanged(); });
  }
  const linked = new URLSearchParams(location.search).get("age");     // ?age=0.25 opens at that age
  if (linked !== null) $("age").value = linked;
  showAge();
  try {
    state.definitions = (await api("/api/definitions")).definitions;
  } catch (e) {
    return status(t("failed", e.message), true);
  }
  if (!state.definitions.length) return status(t("no_definitions"), true);
  for (const d of state.definitions) $("definition").append(new Option(`${d.id} (${d.family})`, d.id));
  enableAge();
  await regenerate();
}

window.objectsReview = { state, views };     // for the browser's console
start();
