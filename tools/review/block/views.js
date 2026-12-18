// The block's built views (blocks.py: the block alone, a wall, a floor, a 3×3×3 cube, a column, a leaf cluster,
// beside vanilla blocks), each a model the server writes to views/<name>.bbmodel. The placed tab shows the view chosen
// in the view picker; any other view can be shown beside it. (The texture tab shows the textures flat: faces.js.)

import { state, pipeline } from "../core/state.js";
import { t } from "../core/i18n.js";
import { $, query, setStatus } from "../core/helpers.js";
import { loadScenes } from "../core/models.js";
import { showAnimationRow } from "../core/animation.js";
import { showSheet } from "../core/pictures.js";

state.view = "";                 // the view chosen on the placed tab

export const MAIN = "block.bbmodel";
export function mainFile() { return MAIN; }
export function viewName(file) { return file.replace(/\.bbmodel$/, ""); }
export function viewLabel(file) {
  const key = "view_" + viewName(file);
  const text = t(key);
  return text === key ? viewName(file) : text;
}
// The view the placed tab shows: the chosen one, or the first built view that is more than the block alone.
export function placedView() {
  const models = state.info.models;
  if (models.includes(state.view)) return state.view;
  return models.find((m) => m !== MAIN) || MAIN;
}

export function fillModels() {
  const compare = $("compare");
  compare.length = 1;
  for (const m of state.info.models) {
    if (m !== state.model) compare.append(new Option(viewLabel(m), m, false, m === state.compare));
  }
  if (!state.info.models.includes(state.compare) || state.compare === state.model) state.compare = "";
  compare.value = state.compare;
  const modelTab = state.tab === "placed";
  $("comparepick").hidden = !modelTab || state.info.models.length < 2;
  const pick = $("blockview");
  pick.length = 0;
  for (const m of state.info.models) pick.append(new Option(viewLabel(m), m, false, m === state.model));
  $("viewpick").hidden = state.tab !== "placed" || !state.info.model;
  const shown = Boolean(state.info.model);
  $("nomodel").hidden = shown;
  $("nomodelfile").textContent = `blocks/${state.info.mob}/game/textures/block/`;
  $("viewerarea").hidden = !shown;
  showAnimationRow();
  $("pane2").hidden = !state.compare;
}

$("compare").addEventListener("change", (e) => {
  state.compare = e.target.value;
  fillModels();
  loadScenes().catch((err) => setStatus(err.message));
});
$("blockview").addEventListener("change", (e) => {
  state.view = e.target.value;
  selectModel(state.view).catch((err) => setStatus(err.message));
});

// Show another view, keeping the camera; the texture sheet, when open, becomes that view's.
export async function selectModel(name) {
  state.model = name;
  history.replaceState(null, "", "?" + query({}, name));
  await pipeline.loadInfo();
  await loadScenes();
  showSheet();
}
