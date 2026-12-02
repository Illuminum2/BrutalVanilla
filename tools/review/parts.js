// The part tree of the review page: the model's groups (and their cubes) as an indented list over the right
// of the viewer, each with a box that shows or hides it with everything under it, and the selected part.
// Visibility and the selection are page state only, kept by name: they survive a rebuild of the model and
// apply to every model shown (the one beside, the variant, the inset) wherever the names match. Hidden
// parts are neither drawn (GLViewer.hidden) nor picked by the sketch tools (editor.js).
"use strict";

Object.assign(TEXT.en, {
  parts_title: "Parts", parts_show_all: "Show all", parts_hide_all: "Hide all",
  parts_toggle: "Show or hide {0} and everything under it", parts_collapse: "Fold the part list away or out",
  parts_no_group: "(no group)",
});
Object.assign(TEXT.de, {
  parts_title: "Teile", parts_show_all: "Alle zeigen", parts_hide_all: "Alle ausblenden",
  parts_toggle: "{0} mit allem darunter zeigen oder ausblenden", parts_collapse: "Teileliste ein- oder ausklappen",
  parts_no_group: "(keine Gruppe)",
});

const Parts = (() => {
  const hidden = new Set();          // group paths ("body/head") and cube keys ("body/head::skull") hidden
  let selected = null;               // {kind: "group", path} or {kind: "cube", key}, or null
  let scene = null;                  // the scene the tree was built from
  let open = true;                   // the list unfolded

  const cubeKey = (cube) => `${cube.part}::${cube.name}`;

  // The groups from the root down to a cube's own: "body", "body/head".
  function pathsOf(part) {
    const names = part ? part.split("/") : [];
    return names.map((_, i) => names.slice(0, i + 1).join("/"));
  }

  function isHidden(cube) {
    return hidden.has(cubeKey(cube)) || pathsOf(cube.part).some((p) => hidden.has(p));
  }

  function inSelection(cube) {
    if (!selected) return false;
    if (selected.kind === "cube") return cubeKey(cube) === selected.key;
    return cube.part === selected.path || cube.part.startsWith(selected.path + "/");
  }

  function selectedName() {
    if (!selected) return "";
    return selected.kind === "cube" ? selected.key.replace("::", " › ") : selected.path;
  }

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

  fold.addEventListener("click", () => { open = !open; render(); });
  showAll.addEventListener("click", () => { hidden.clear(); changed(); });
  hideAll.addEventListener("click", () => {
    if (!scene) return;
    const top = tree(scene.cubes);
    for (const g of top.children) hidden.add(g.path);
    for (const c of top.cubes) hidden.add(cubeKey(c));
    changed();
  });

  function changed() { render(); requestDraw(); }

  function row(depth, label, key, isGroup, under) {
    const box = el("input", { type: "checkbox", checked: !hidden.has(key), disabled: under, title: t("parts_toggle", label) });
    box.addEventListener("change", () => { if (box.checked) hidden.delete(key); else hidden.add(key); changed(); });
    const name = el("button", { type: "button", class: "partname", textContent: label });
    const sel = isGroup ? { kind: "group", path: key } : { kind: "cube", key };
    const isSel = selected && selected.kind === sel.kind && (selected.path || selected.key) === key;
    name.addEventListener("click", () => select(isSel ? null : sel));
    const li = el("li", { class: "partrow" + (isGroup ? " group" : "") + (isSel ? " selected" : "")
      + (under || hidden.has(key) ? " off" : "") }, box, name);
    li.style.paddingLeft = (6 + depth * 14) + "px";
    return li;
  }

  // A group's cubes are listed unless it holds a single cube of its own name (a leg's box in the leg's part).
  function rows(group, depth, under, out) {
    const own = group.cubes.length === 1 && group.cubes[0].name === group.name && !group.children.length;
    if (!own) {
      for (const c of group.cubes) out.push(row(depth, c.name, cubeKey(c), false, under));
    }
    for (const g of group.children) {
      out.push(row(depth, g.name, g.path, true, under));
      rows(g, depth + 1, under || hidden.has(g.path), out);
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

  function select(sel) {
    selected = sel;
    render();
    if (window.Editor) Editor.selectionChanged();
    requestDraw();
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
    isHidden, inSelection, select, follow, selectedName,
    anyHidden: () => hidden.size > 0,
    selected: () => selected,
    // a click on the model selects the clicked cube's part, or the cube where it has no group
    selectCube: (cube) => select(cube.part ? { kind: "group", path: cube.part } : { kind: "cube", key: cubeKey(cube) }),
  };
})();
