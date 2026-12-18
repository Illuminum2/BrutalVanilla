// The objects review page: Regenerate asks the server for a batch of fresh seeds of the chosen definition and
// age and shows them in the grid; a click replays that object from its retained inputs (definition, seed, age,
// environment) and shows it beside the grid with its metadata and whether the replay equals the grid's entry.
// Seeds stay the decimal strings the server sends; the page never turns them into numbers.

import { BlockView } from "./view.js";
import { roleColour } from "./roles.js";
import { t, applyLanguage, setLanguage } from "./texts.js";

const $ = (id) => document.getElementById(id);
const state = { definitions: [], results: [], selected: -1, replayed: null };
const views = { grid: new BlockView($("grid")), detail: new BlockView($("detail")), blocks: new BlockView($("blocks")) };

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
  for (const old of container.querySelectorAll(".cell")) old.remove();
}

function family() {
  const chosen = state.definitions.find((d) => d.id === $("definition").value);
  return chosen ? chosen.family : null;
}

async function regenerate() {
  status(t("working"));
  try {
    const count = Math.max(1, Math.min(64, Number($("count").value) || 9));
    const data = await api("/api/batch", { definition: $("definition").value, age: Number($("age").value), count });
    state.results = data.results;
    state.selected = -1;
    state.replayed = null;
    showGrid();
    showSelected();
    status(t("generated", data.results.length));
  } catch (e) {
    status(t("failed", e.message), true);
  }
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

// The blocks panel: one cube per role in the batch, in its colour.
function showRoles() {
  const container = $("blocks");
  clearCells(container);
  const roles = new Set();
  for (const r of state.results) if (r.ok) for (const b of r.object.blocks) roles.add(b[3]);
  views.blocks.show([...roles].sort().map((role) => ({
    cell: cell(container, `${role} ${roleColour(role)}`), blocks: [[0, 0, 0, role, "none"]],
  })));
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
  $("lang-en").addEventListener("click", () => { setLanguage("en"); showSelected(); });
  $("lang-de").addEventListener("click", () => { setLanguage("de"); showSelected(); });
  $("regenerate").addEventListener("click", regenerate);
  $("definition").addEventListener("change", () => { $("age").disabled = family() !== "tree"; regenerate(); });
  $("age").addEventListener("change", regenerate);
  try {
    state.definitions = (await api("/api/definitions")).definitions;
  } catch (e) {
    return status(t("failed", e.message), true);
  }
  if (!state.definitions.length) return status(t("no_definitions"), true);
  for (const d of state.definitions) $("definition").append(new Option(`${d.id} (${d.family})`, d.id));
  $("age").disabled = family() !== "tree";
  await regenerate();
}

window.objectsReview = { state, views };     // for the browser's console
start();
