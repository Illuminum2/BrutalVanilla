// The part tree of the review page and the selection: the model's groups (and their cubes) as an indented
// list over the right of the viewer. Each row has a box that selects it (with everything under it) and an eye
// that shows or hides it. Visibility and the selection are page state, kept by name: they survive a rebuild of
// the model and apply to every model shown (the one beside, the variant, the inset) wherever the names match.
// Hidden parts are neither drawn (GLViewer.hidden) nor picked by the sketch tools (editor.js).
//
// The selection is a list of items, from the smallest up:
//   {kind: "voxel", part, cube, cell: [x, y, z]}   one texel cell of a cube, in the cube's own texel grid
//                                                  (a flat plane's cell is 0 thick: a texel of the plane)
//   {kind: "cube", part, cube, except: [cells]}     a cube, without the cells in except
//   {kind: "group", part}                          a group with everything under it
// A click picks the smallest item at the point; clicking the same spot again goes one up each time (voxel,
// cube, its group, the group's parent ...). Shift adds to the selection; shift on something already selected
// takes it out, splitting a selected group into its other children and a cube into its other cells. The
// selection goes with a note (noteSelection) and the agent reads it in `notes`.
"use strict";

Object.assign(TEXT.en, {
  parts_title: "Parts", parts_show_all: "Show all", parts_hide_all: "Hide all",
  parts_toggle: "Show or hide {0} and everything under it", parts_collapse: "Fold the part list away or out",
  parts_select: "Select {0} with everything under it, or take it out of the selection",
  parts_no_group: "(no group)", sel_voxels: "{0} voxels of {1}", sel_voxel: "a voxel of {0}",
  sel_except: "{0} without {1} voxel(s)", sel_items: "{0} selected",
});
Object.assign(TEXT.de, {
  parts_title: "Teile", parts_show_all: "Alle zeigen", parts_hide_all: "Alle ausblenden",
  parts_toggle: "{0} mit allem darunter zeigen oder ausblenden", parts_collapse: "Teileliste ein- oder ausklappen",
  parts_select: "{0} mit allem darunter auswählen oder aus der Auswahl nehmen",
  parts_no_group: "(keine Gruppe)", sel_voxels: "{0} Voxel von {1}", sel_voxel: "ein Voxel von {0}",
  sel_except: "{0} ohne {1} Voxel", sel_items: "{0} ausgewählt",
});

const Parts = (() => {
  const hidden = new Set();          // group paths ("body/head") and cube keys ("body/head::skull") hidden
  let items = [];                    // the selection
  let scene = null;                  // the scene the tree was built from
  let open = true;                   // the list unfolded
  let foldedByHand = null;           // the reviewer's own fold or unfold, which a narrow viewer does not undo
  const NARROW = 600;                // px: a viewer this narrow folds the list away by itself
  let lastPlain = null;              // {at, item}: the spot of the last plain click and what it selected
  let lastShift = null;              // {at, item}: the spot of the last shift-click that added, and the item
  const history = [];                // earlier selections, for undo

  const cubeKey = (cube) => `${cube.part}::${cube.name}`;
  const keyOf = (item) => `${item.part}::${item.cube}`;
  const cellKey = (cell) => cell.join(",");

  // The groups from the root down to a cube's own: "body", "body/head".
  function pathsOf(part) {
    const names = part ? part.split("/") : [];
    return names.map((_, i) => names.slice(0, i + 1).join("/"));
  }
  const under = (part, path) => part === path || part.startsWith(path + "/");

  function isHidden(cube) {
    return hidden.has(cubeKey(cube)) || pathsOf(cube.part).some((p) => hidden.has(p));
  }

  // --- items and how they nest ---------------------------------------------------------------------------

  function same(a, b) {
    if (a.kind !== b.kind) return false;
    if (a.kind === "group") return a.part === b.part;
    if (a.kind === "cube") return keyOf(a) === keyOf(b);
    return keyOf(a) === keyOf(b) && cellKey(a.cell) === cellKey(b.cell);
  }

  // Whether a holds all of b (a group its groups, cubes and cells; a cube its cells but those taken out).
  function covers(a, b) {
    if (a.kind === "group") return b.kind === "group" ? b.part !== a.part && under(b.part, a.part) : under(b.part, a.part);
    if (a.kind === "cube") {
      if (keyOf(a) !== keyOf(b)) return false;
      if (b.kind === "voxel") return !(a.except || []).includes(cellKey(b.cell));
      return false;
    }
    return false;
  }
  const held = (b) => items.some((a) => (same(a, b) && !(a.except || []).length) || covers(a, b));

  function parentOf(item) {
    if (item.kind === "voxel") return { kind: "cube", part: item.part, cube: item.cube };
    if (!item.part) return null;
    if (item.kind === "cube") return { kind: "group", part: item.part };
    const i = item.part.lastIndexOf("/");
    return i < 0 ? null : { kind: "group", part: item.part.slice(0, i) };
  }

  // A group's direct children: its groups and its own cubes.
  function childrenOf(group) {
    const out = [], seen = new Set();
    for (const cube of scene ? scene.cubes : []) {
      if (cube.part === group.part) {
        if (!seen.has(cubeKey(cube))) out.push({ kind: "cube", part: cube.part, cube: cube.name });
        seen.add(cubeKey(cube));
      } else if (cube.part.startsWith(group.part + "/")) {
        const path = group.part + "/" + cube.part.slice(group.part.length + 1).split("/")[0];
        if (!seen.has(path)) out.push({ kind: "group", part: path });
        seen.add(path);
      }
    }
    return out;
  }

  // How many cells a cube has (a flat plane counts its texels).
  function cellCount(item) {
    const cube = scene && scene.cubes.find((c) => cubeKey(c) === keyOf(item));
    if (!cube) return Infinity;
    const min = [Infinity, Infinity, Infinity], max = [-Infinity, -Infinity, -Infinity];
    for (const f of cube.faces) for (let k = 0; k < 12; k++) {
      min[k % 3] = Math.min(min[k % 3], f.corners[k]);
      max[k % 3] = Math.max(max[k % 3], f.corners[k]);
    }
    return [0, 1, 2].reduce((n, a) => n * Math.max(1, Math.ceil(max[a] - 1e-6) - Math.floor(min[a] + 1e-6)), 1);
  }

  // a without b, where a holds b: a group as its other children (split further down the way to b), a cube
  // with b's cells taken out.
  function without(a, b) {
    if (a.kind === "cube" && b.kind === "voxel") {
      const except = [...(a.except || []), cellKey(b.cell)];
      return except.length >= cellCount(a) ? [] : [{ ...a, except }];
    }
    return childrenOf(a).flatMap((c) => (same(c, b) ? [] : covers(c, b) ? without(c, b) : [c]));
  }

  function add(x) {
    if (x.kind === "voxel") {
      const cube = items.find((a) => a.kind === "cube" && keyOf(a) === keyOf(x) && (a.except || []).includes(cellKey(x.cell)));
      if (cube) {
        const except = cube.except.filter((c) => c !== cellKey(x.cell));
        items = items.map((a) => (a === cube ? { ...a, except } : a));
        return;
      }
    }
    if (held(x)) return;
    items = items.filter((a) => !same(a, x) && !covers(x, a)).concat([x]);
  }

  function remove(x) {
    const out = [];
    for (const a of items) {
      if (same(a, x) || covers(x, a)) continue;                         // it, or inside what is taken out
      if (covers(a, x)) out.push(...without(a, x));
      else out.push(a);
    }
    items = out;
  }

  function changed() {
    render();
    if (window.Editor) Editor.selectionChanged();
    requestDraw();
  }

  // A change of the selection, kept for undo when it changed anything.
  function change(fn) {
    const before = JSON.stringify(items);
    fn();
    if (JSON.stringify(items) !== before) {
      history.push(JSON.parse(before));
      if (history.length > 100) history.shift();
    }
    changed();
  }

  function undo() {
    if (!history.length) return;
    items = history.pop();
    lastPlain = lastShift = null;
    changed();
  }

  // --- what the editor and the page ask ------------------------------------------------------------------

  // A click on the model with the select tool, at a cell of a cube: {cube (scene cube), cell}.
  function clickAt(hit, shift) { change(() => pickAt(hit, shift)); }

  function pickAt(hit, shift) {
    const at = `${cubeKey(hit.cube)}@${cellKey(hit.cell)}`;
    const voxel = { kind: "voxel", part: hit.cube.part, cube: hit.cube.name, cell: hit.cell };
    if (!shift) {
      lastShift = null;
      const again = lastPlain && lastPlain.at === at && items.length === 1 && same(items[0], lastPlain.item);
      const item = again ? parentOf(lastPlain.item) || voxel : voxel;
      items = [item];
      lastPlain = { at, item };
    } else {
      lastPlain = null;
      const grow = lastShift && lastShift.at === at && items.some((a) => same(a, lastShift.item));
      if (grow) {
        const up = parentOf(lastShift.item);
        if (up) { add(up); lastShift = { at, item: up }; }
      } else if (held(voxel)) {
        remove(voxel);
        lastShift = null;
      } else {
        add(voxel);
        lastShift = { at, item: voxel };
      }
    }
  }

  // A click on nothing: the selection is cleared (shift keeps it).
  function clickNothing(shift) {
    if (shift) return;
    change(() => { items = []; lastPlain = lastShift = null; });
  }

  function clear() { change(() => { items = []; lastPlain = lastShift = null; }); }

  // Whether a cube is in the selection at all (the sketch tools act only there).
  function inSelection(cube) {
    return items.some((a) => (a.kind === "group" ? under(cube.part, a.part) : keyOf(a) === cubeKey(cube)));
  }

  // What of a cube is selected, for drawing: whole (but the cells in except), or single cells.
  function ofCube(cube) {
    const key = cubeKey(cube);
    const whole = items.find((a) => (a.kind === "group" && under(cube.part, a.part)) || (a.kind === "cube" && keyOf(a) === key));
    return {
      whole: Boolean(whole),
      except: whole && whole.except ? whole.except.map((c) => c.split(",").map(Number)) : [],
      cells: items.filter((a) => a.kind === "voxel" && keyOf(a) === key).map((a) => a.cell),
    };
  }

  // A short name of a selection (the current one, or one kept with a note).
  function summary(list = items) {
    if (!list.length) return "";
    const name = (a) => (a.kind === "group" ? a.part.split("/").pop() : a.part ? `${a.part.split("/").pop()} › ${a.cube}` : a.cube);
    const voxels = new Map();
    const out = [];
    for (const a of list) {
      if (a.kind === "voxel") voxels.set(name(a), (voxels.get(name(a)) || 0) + 1);
      else if (a.except && a.except.length) out.push(t("sel_except", name(a), a.except.length));
      else out.push(name(a));
    }
    for (const [cube, n] of voxels) out.push(n === 1 ? t("sel_voxel", cube) : t("sel_voxels", n, cube));
    return out.length > 3 ? `${out.slice(0, 3).join(", ")} … (${t("sel_items", list.length)})` : out.join(", ");
  }

  // The selection as a note sends it; empty when nothing is selected.
  function noteSelection() {
    return items.map((a) => (a.kind === "group" ? { kind: "group", part: a.part }
      : a.kind === "cube" ? { kind: "cube", part: a.part, cube: a.cube, except: (a.except || []).map((c) => c.split(",").map(Number)) }
        : { kind: "voxel", part: a.part, cube: a.cube, cell: a.cell }));
  }

  // --- the panel -----------------------------------------------------------------------------------------

  // The tree of the scene's groups: {name, path, children: [groups], cubes: [scene cubes]}.
  function tree(cubes) {
    const root = { name: "", path: "", children: [], cubes: [] };
    const groups = new Map([["", root]]);
    for (const cube of cubes) {
      let parent = root;
      for (const path of pathsOf(cube.part)) {
        if (!groups.has(path)) {
          const g = { name: path.split("/").pop(), path, children: [], cubes: [] };
          groups.set(path, g);
          parent.children.push(g);
        }
        parent = groups.get(path);
      }
      parent.cubes.push(cube);
    }
    return root;
  }

  const panel = el("div", { class: "partspanel" });
  const head = el("div", { class: "partshead" });
  const fold = el("button", { type: "button", class: "partsfold" });
  const showAll = el("button", { type: "button", class: "quiet small" });
  const hideAll = el("button", { type: "button", class: "quiet small" });
  const list = el("ul", { class: "parttree" });
  head.append(fold, showAll, hideAll);
  panel.append(head, list);
  document.querySelector(".modelpanes").append(panel);
  for (const kind of ["pointerdown", "pointerup", "click", "wheel"]) panel.addEventListener(kind, (e) => e.stopPropagation());

  fold.addEventListener("click", () => { open = !open; foldedByHand = open; render(); });
  // a narrow viewer folds the list away (it would cover the sketch boxes), until the reviewer opens it
  new ResizeObserver(() => {
    const narrow = panel.parentElement.clientWidth < NARROW;
    const want = foldedByHand === null ? !narrow : foldedByHand;
    if (want !== open) { open = want; render(); }
  }).observe(document.querySelector(".modelpanes"));
  showAll.addEventListener("click", () => { hidden.clear(); changed(); });
  hideAll.addEventListener("click", () => {
    if (!scene) return;
    const top = tree(scene.cubes);
    for (const g of top.children) hidden.add(g.path);
    for (const c of top.cubes) hidden.add(cubeKey(c));
    changed();
  });

  const EYE = "M8 3C4 3 1.5 6.5 1 8c.5 1.5 3 5 7 5s6.5-3.5 7-5c-.5-1.5-3-5-7-5zm0 8a3 3 0 110-6 3 3 0 010 6zm0-1.6a1.4 1.4 0 100-2.8 1.4 1.4 0 000 2.8z";
  const EYE_OFF = "M2.3 1.2L1.2 2.3l2.2 2.2C2.2 5.6 1.3 7 1 8c.5 1.5 3 5 7 5 1.3 0 2.5-.4 3.5-.9l2.2 2.2 1.1-1.1zM8 11a3 3 0 01-2.6-4.5l1.1 1.1A1.4 1.4 0 008.4 9.5l1.1 1.1c-.4.3-1 .4-1.5.4zm6.9-3c-.3 1-1.1 2.3-2.3 3.4l-1.9-1.9A3 3 0 006.5 5.3L5 3.8C6 3.3 7 3 8 3c4 0 6.5 3.5 7 5z";
  function eyeIcon(off) {
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("viewBox", "0 0 16 16");
    svg.setAttribute("aria-hidden", "true");
    const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
    path.setAttribute("d", off ? EYE_OFF : EYE);
    path.setAttribute("fill-rule", "evenodd");
    svg.append(path);
    return svg;
  }

  // How much of a row's item is selected: "all", "some" or "none".
  function rowState(item) {
    if (held(item)) return "all";
    return items.some((a) => covers(item, a) || same(a, item)) ? "some" : "none";
  }

  function row(depth, label, key, item, hiddenAbove) {
    const sel = rowState(item);
    const box = el("input", { type: "checkbox", checked: sel === "all", indeterminate: sel === "some",
      title: t("parts_select", label) });
    box.addEventListener("change", () => change(() => {
      if (sel === "all") remove(item); else add(item);
      lastPlain = lastShift = null;
    }));
    const name = el("button", { type: "button", class: "partname", textContent: label, title: t("parts_select", label) });
    name.addEventListener("click", () => change(() => {
      const only = items.length === 1 && same(items[0], item) && !(items[0].except || []).length;
      items = only ? [] : [item];
      lastPlain = lastShift = null;
    }));
    const off = hidden.has(key);
    const eye = el("button", { type: "button", class: "parteye" + (off ? " off" : ""), title: t("parts_toggle", label),
      disabled: hiddenAbove }, eyeIcon(off || hiddenAbove));
    eye.setAttribute("aria-pressed", String(!off));
    eye.setAttribute("aria-label", t("parts_toggle", label));
    eye.addEventListener("click", () => { if (off) hidden.delete(key); else hidden.add(key); changed(); });
    const li = el("li", { class: "partrow" + (item.kind === "group" ? " group" : "") + (sel !== "none" ? " selected" : "")
      + (hiddenAbove || off ? " off" : "") }, box, name, eye);
    li.style.paddingLeft = (6 + depth * 14) + "px";
    return li;
  }

  // A group's cubes are listed unless it holds a single cube of its own name (a leg's box in the leg's part).
  function rows(group, depth, hiddenAbove, out) {
    const own = group.cubes.length === 1 && group.cubes[0].name === group.name && !group.children.length;
    if (!own) {
      for (const c of group.cubes) out.push(row(depth, c.name, cubeKey(c), { kind: "cube", part: c.part, cube: c.name }, hiddenAbove));
    }
    for (const g of group.children) {
      out.push(row(depth, g.name, g.path, { kind: "group", part: g.path }, hiddenAbove));
      rows(g, depth + 1, hiddenAbove || hidden.has(g.path), out);
    }
  }

  function render() {
    panel.classList.toggle("closed", !open);
    fold.textContent = (open ? "▾ " : "▸ ") + t("parts_title");
    fold.title = t("parts_collapse");
    showAll.textContent = t("parts_show_all");
    hideAll.textContent = t("parts_hide_all");
    showAll.hidden = hideAll.hidden = !open;
    list.hidden = !open;
    const out = [];
    if (scene && open) rows(tree(scene.cubes), 0, false, out);
    list.replaceChildren(...out);
    panel.hidden = !scene;
  }

  // Called with the main viewer's scene on every draw: the tree follows a rebuilt or another model.
  function follow(next) {
    if (next === scene) return;
    scene = next;
    render();
  }

  for (const lang of ["lang-en", "lang-de"]) $(lang).addEventListener("click", render);
  for (const s of shownSlots()) if (s.viewer) s.viewer.hidden = isHidden;
  render();

  return {
    isHidden, inSelection, ofCube, clickAt, clickNothing, clear, undo, summary, noteSelection, follow,
    canUndo: () => history.length > 0,
    anyHidden: () => hidden.size > 0,
    any: () => items.length > 0,
  };
})();
