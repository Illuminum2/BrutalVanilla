// The windows beside the model viewer, tiled like a tiling window manager. The viewer (the model, a model
// beside it, the animation row) stays where it is; the other windows (the texture sheet, each opened reference)
// sit in tiles around it. A tile has a bar of pill tabs, one per window, and shows one window at a time.
// Dragging a pill to an edge of the viewer or of a tile splits there, left, right, above or below; dragging it
// onto a tile's tab bar or middle makes it a tab there. The bars between tiles drag their sizes. Tiles only:
// no window floats.
//
// The layout is a tree: a split {split: row|column, children, sizes} (sizes are fractions summing to 1), a
// tile {tile: [window ids], active}, or the viewer {viewer: true}. A window that is closed keeps its place in
// the tree, so it opens there again; a tile with no open window folds away and its neighbours take the space.
// The tree is kept in this browser. In a narrow window everything stacks (review.css) and pills do not drag.
"use strict";

window.Tiles = (() => {
  const MIN_PANE = 200;               // px a tile keeps along a divider's axis
  const KEY = "review.layout";
  const NARROW = matchMedia("(max-width: 900px)");
  const SVG = "http://www.w3.org/2000/svg";
  const chess = [0, 1, 2, 3].flatMap((y) => [0, 1, 2, 3].filter((x) => (x + y) % 2 === 0)
    .map((x) => `M${4 * x} ${4 * y}h4v4h-4z`)).join("");
  const ICONS = {
    sheet: chess,
    ref: "M1 2h14v12H1zm1.5 1.5v9h11v-9zM3 11.5l3-4 2.2 2.8 1.6-1.9 3.2 3.1zM10.5 4.5a1.3 1.3 0 1 1 0 2.6 1.3 1.3 0 0 1 0-2.6z",
    reset: "M1 2h14v12H1zm1.5 1.5v9h5v-9zm6.5 0v9h4.5v-9z",
  };

  let area = null, viewerEl = null, text = (k) => k, onLayout = () => {};
  let root = { viewer: true };
  let lastActive = null;
  let builtKey = "";
  const wins = new Map();             // id -> {id, body, icon, label(), onClose(), onShow(), open, pill, labelEl}
  const park = document.createElement("div");
  park.hidden = true;

  const sum = (list) => list.reduce((a, b) => a + b, 0);
  const isOpen = (id) => Boolean(wins.get(id) && wins.get(id).open);
  const make = (tag, cls) => { const e = document.createElement(tag); if (cls) e.className = cls; return e; };
  function icon(name) {
    const svg = document.createElementNS(SVG, "svg");
    svg.setAttribute("viewBox", "0 0 16 16");
    svg.setAttribute("aria-hidden", "true");
    const path = document.createElementNS(SVG, "path");
    path.setAttribute("d", ICONS[name]);
    path.setAttribute("fill-rule", "evenodd");
    svg.append(path);
    return svg;
  }

  // --- the tree ------------------------------------------------------------------------------------------

  function* nodes(n = root, parent = null) {
    yield [n, parent];
    if (n.split) for (const c of n.children) yield* nodes(c, n);
  }
  const parentOf = (node) => { for (const [n, p] of nodes()) if (n === node) return p; return null; };
  const tileOf = (id) => { for (const [n] of nodes()) if (n.tile && n.tile.includes(id)) return n; return null; };
  const tiles = () => [...nodes()].map(([n]) => n).filter((n) => n.tile);
  const viewerLeaf = () => [...nodes()].map(([n]) => n).find((n) => n.viewer);
  const shown = (n) => n.viewer || (n.tile ? n.tile.some(isOpen) : n.children.some(shown));

  function replace(node, next) {
    const parent = parentOf(node);
    if (!parent) root = next;
    else parent.children[parent.children.indexOf(node)] = next;
  }

  // Empty tiles out, a split of one child replaced by it, a split inside one of the same direction merged into it.
  function normalize(n) {
    if (!n.split) return n.tile && !n.tile.length ? null : n;
    const kids = [], sizes = [];
    n.children.forEach((c, i) => {
      const m = normalize(c);
      if (!m) return;
      const s = n.sizes[i] > 0 ? n.sizes[i] : 1 / n.children.length;
      if (m.split === n.split) {
        const total = sum(m.sizes);
        m.children.forEach((g, k) => { kids.push(g); sizes.push(s * m.sizes[k] / total); });
      } else {
        kids.push(m);
        sizes.push(s);
      }
    });
    if (!kids.length) return null;
    if (kids.length === 1) return kids[0];
    const total = sum(sizes);
    return { split: n.split, children: kids, sizes: sizes.map((s) => s / total) };
  }

  function take(id) {
    const t = tileOf(id);
    if (!t) return;
    t.tile.splice(t.tile.indexOf(id), 1);
    if (t.active === id) t.active = t.tile.find(isOpen) || t.tile[0];
  }

  // A new tile with window id beside a tile or the viewer: left, right, top or bottom.
  function placeBeside(target, side, id) {
    const dir = side === "left" || side === "right" ? "row" : "column";
    const before = side === "left" || side === "top";
    const fresh = { tile: [id], active: id };
    const parent = parentOf(target);
    if (parent && parent.split === dir) {
      const i = parent.children.indexOf(target), half = parent.sizes[i] / 2;
      parent.sizes[i] = half;
      parent.children.splice(before ? i : i + 1, 0, fresh);
      parent.sizes.splice(before ? i : i + 1, 0, half);
    } else {
      replace(target, { split: dir, children: before ? [fresh, target] : [target, fresh], sizes: [0.5, 0.5] });
    }
  }

  function valid(n) {
    if (!n || typeof n !== "object") return false;
    if (n.viewer === true) return true;
    if (Array.isArray(n.tile)) return n.tile.every((s) => typeof s === "string");
    return (n.split === "row" || n.split === "column") && Array.isArray(n.children) && Array.isArray(n.sizes)
      && n.children.length === n.sizes.length && n.children.every(valid)
      && n.sizes.every((s) => typeof s === "number" && s > 0);
  }

  function load() {
    try {
      const saved = JSON.parse(localStorage.getItem(KEY) || "null");
      if (!valid(saved)) return;
      const all = [...nodes(saved)].map(([n]) => n);
      if (all.filter((n) => n.viewer).length !== 1) return;
      const seen = new Set();
      for (const n of all) {
        if (!n.tile) continue;
        n.tile = n.tile.filter((id) => !seen.has(id) && seen.add(id));
        if (!n.tile.includes(n.active)) n.active = n.tile[0];
      }
      root = normalize(saved) || { viewer: true };
    } catch { /* the default layout */ }
  }
  function save() {
    try { localStorage.setItem(KEY, JSON.stringify(root)); } catch { /* not kept */ }
  }

  // --- drawing the tree --------------------------------------------------------------------------------

  // The tree as it shows (open windows only), to tell whether the tiles must be built again.
  function key(n = root) {
    if (n.viewer) return "V";
    if (n.tile) return `[${n.tile.filter(isOpen).join(",")}]`;
    return `${n.split}(${n.children.filter(shown).map((c) => key(c)).join(" ")})`;
  }

  function render() {
    const k = key();
    if (k === builtKey) { refresh(); return; }
    builtKey = k;
    for (const w of wins.values()) if (!w.open) park.append(w.body);
    const top = build(root);
    top.style.flex = "1 1 0px";
    area.replaceChildren(top);
    refresh();
    onLayout();
  }

  function build(n) {
    if (n.viewer) return viewerEl;
    if (n.tile) return tileElement(n);
    const kids = n.children.map((c, i) => [c, i]).filter(([c]) => shown(c));
    if (kids.length === 1) return build(kids[0][0]);
    const box = make("div", "split split-" + n.split);
    kids.forEach(([c, i], k) => {
      if (k) box.append(divider(box, n, kids, k));
      const e = build(c);
      e.style.flex = `${n.sizes[i]} 1 0px`;
      box.append(e);
    });
    return box;
  }

  function tileElement(n) {
    const tile = make("div", "tile"), bar = make("div", "tabbar"), body = make("div", "tilebody");
    bar.setAttribute("role", "tablist");
    tile.tileNode = bar.tileNode = n;
    const reset = make("button", "tilereset");
    reset.type = "button";
    reset.append(icon("reset"));
    reset.dataset.tip = text("tiles_reset");
    reset.setAttribute("aria-label", reset.dataset.tip);
    reset.addEventListener("click", resetLayout);
    for (const id of n.tile.filter(isOpen)) {
      const w = wins.get(id);
      bar.append(w.pill);
      body.append(w.body);
    }
    bar.append(make("span", "tabspace"), reset);
    tile.append(bar, body);
    return tile;
  }

  // Which tab of each tile shows, the pills' names; after a change that does not move tiles.
  function refresh() {
    for (const t of tiles()) {
      if (!t.tile.includes(t.active) || !isOpen(t.active)) t.active = t.tile.find(isOpen) || t.tile[0];
    }
    for (const w of wins.values()) {
      const t = tileOf(w.id);
      const active = Boolean(t && t.active === w.id && w.open);
      w.pill.classList.toggle("active", active);
      w.pill.setAttribute("aria-selected", String(active));
      w.body.hidden = !active;
      const name = w.label();
      w.labelEl.textContent = name;
      w.pill.dataset.tip = name;
      w.close.dataset.tip = text("tiles_close");
      w.close.setAttribute("aria-label", text("tiles_close") + ": " + name);
    }
    for (const b of area.querySelectorAll(".tilereset")) {
      b.dataset.tip = text("tiles_reset");
      b.setAttribute("aria-label", b.dataset.tip);
    }
  }

  // --- dividers --------------------------------------------------------------------------------------

  const stacked = (box) => getComputedStyle(box).flexDirection.startsWith("column");

  // Calls move(dx, dy) while the divider is dragged, after start(); the bar shows it is held.
  function dragDivider(bar, start, move, end = () => {}) {
    bar.addEventListener("pointerdown", (e) => {
      if (e.button !== 0) return;
      e.preventDefault();
      bar.setPointerCapture(e.pointerId);
      bar.classList.add("held");
      const cls = bar.parentElement && stacked(bar.parentElement) ? "resizing-rows" : "resizing";
      document.body.classList.add(cls);
      const x0 = e.clientX, y0 = e.clientY;
      start();
      const onMove = (m) => move(m.clientX - x0, m.clientY - y0);
      const onUp = () => {
        bar.removeEventListener("pointermove", onMove);
        bar.classList.remove("held");
        document.body.classList.remove(cls);
        end();
      };
      bar.addEventListener("pointermove", onMove);
      bar.addEventListener("pointerup", onUp, { once: true });
      bar.addEventListener("pointercancel", onUp, { once: true });
    });
  }

  // The bar before the k-th shown child of split n (drawn as box): drags the two beside it, the others keep theirs.
  function divider(box, n, kids, k) {
    const bar = make("div", "divider");
    bar.setAttribute("role", "separator");
    let a0 = 0, b0 = 0, scale = 0;
    const apply = () => {
      [...box.children].filter((c) => !c.classList.contains("divider"))
        .forEach((c, j) => { c.style.flex = `${n.sizes[kids[j][1]]} 1 0px`; });
    };
    dragDivider(bar, () => {
      const column = stacked(box);
      bar.setAttribute("aria-orientation", column ? "horizontal" : "vertical");
      const px = [...box.children].filter((c) => !c.classList.contains("divider"))
        .map((c) => { const r = c.getBoundingClientRect(); return column ? r.height : r.width; });
      scale = sum(kids.map(([, i]) => n.sizes[i])) / sum(px);
      kids.forEach(([, i], j) => { n.sizes[i] = px[j] * scale; });       // the sizes as they are now
      [a0, b0] = [px[k - 1], px[k]];
      apply();
    }, (dx, dy) => {
      if (a0 + b0 < 2 * MIN_PANE) return;
      const a = Math.min(Math.max(a0 + (stacked(box) ? dy : dx), MIN_PANE), a0 + b0 - MIN_PANE);
      n.sizes[kids[k - 1][1]] = a * scale;
      n.sizes[kids[k][1]] = (a0 + b0 - a) * scale;
      apply();
    }, save);
    return bar;
  }

  // --- dragging a pill --------------------------------------------------------------------------------

  const preview = make("div", "droppreview");
  preview.hidden = true;

  // Where a pill dropped at (x, y) goes: {kind: tab, tile, index} or {kind: edge, node, side}, with the
  // rectangle it would take; null where it cannot go.
  function targetAt(x, y, id) {
    const hit = document.elementFromPoint(x, y);
    if (!hit || !area.contains(hit)) return null;
    const bar = hit.closest(".tabbar");
    if (bar) {
      const pills = [...bar.querySelectorAll(".wintab")];
      let index = pills.findIndex((p) => { const r = p.getBoundingClientRect(); return x < r.left + r.width / 2; });
      if (index < 0) index = pills.length;
      const t = bar.tileNode;
      // the index among all of the tile's windows (closed ones keep their places)
      const open = t.tile.filter(isOpen);
      const at = index < open.length ? t.tile.indexOf(open[index]) : t.tile.length;
      return { kind: "tab", tile: t, index: at, rect: bar.parentElement.getBoundingClientRect() };
    }
    const box = hit.closest(".tile") || (viewerEl.contains(hit) ? viewerEl : null);
    if (!box) return null;
    const node = box === viewerEl ? viewerLeaf() : box.tileNode;
    const r = box.getBoundingClientRect();
    const fx = (x - r.left) / r.width, fy = (y - r.top) / r.height;
    const [side, d] = Object.entries({ left: fx, right: 1 - fx, top: fy, bottom: 1 - fy }).sort((a, b) => a[1] - b[1])[0];
    if (node.tile && d > 0.25) return { kind: "tab", tile: node, index: node.tile.length, rect: r };
    if (node.tile && node.tile.length === 1 && node.tile[0] === id) return null;     // beside itself: nowhere new
    const half = { left: [r.left, r.top, r.width / 2, r.height], right: [r.left + r.width / 2, r.top, r.width / 2, r.height],
      top: [r.left, r.top, r.width, r.height / 2], bottom: [r.left, r.top + r.height / 2, r.width, r.height / 2] }[side];
    return { kind: "edge", node, side, rect: { left: half[0], top: half[1], width: half[2], height: half[3] } };
  }

  function showPreview(target) {
    preview.hidden = !target;
    if (!target) return;
    const r = target.rect;
    Object.assign(preview.style, { left: r.left + "px", top: r.top + "px", width: r.width + "px", height: r.height + "px" });
  }

  function drop(id, target) {
    const from = tileOf(id);
    if (target.kind === "tab") {
      const t = target.tile;
      let i = target.index;
      if (from === t && t.tile.indexOf(id) < i) i--;
      take(id);
      t.tile.splice(i, 0, id);
      t.active = id;
    } else {
      take(id);
      placeBeside(target.node, target.side, id);
    }
    root = normalize(root);
    lastActive = id;
    save();
    render();
  }

  function dragPill(pill, id) {
    pill.addEventListener("pointerdown", (e) => {
      if (e.button !== 0 || e.target.closest(".wintabx") || NARROW.matches) return;
      const x0 = e.clientX, y0 = e.clientY;
      let ghost = null, target = null;
      pill.setPointerCapture(e.pointerId);
      const onMove = (m) => {
        if (!ghost) {
          if (Math.hypot(m.clientX - x0, m.clientY - y0) < 5) return;
          ghost = pill.cloneNode(true);
          ghost.classList.add("ghost");
          document.body.append(ghost);
          document.body.classList.add("docking");
        }
        Object.assign(ghost.style, { left: m.clientX + 10 + "px", top: m.clientY + 10 + "px" });
        target = targetAt(m.clientX, m.clientY, id);
        showPreview(target);
      };
      const onUp = () => {
        pill.removeEventListener("pointermove", onMove);
        pill.removeEventListener("pointerup", onUp);
        pill.removeEventListener("pointercancel", onUp);
        if (!ghost) return;
        ghost.remove();
        document.body.classList.remove("docking");
        showPreview(null);
        pill.dragged = true;                          // the click that ends a drag does not pick the tab
        if (target) drop(id, target);
      };
      pill.addEventListener("pointermove", onMove);
      pill.addEventListener("pointerup", onUp);
      pill.addEventListener("pointercancel", onUp);
    });
  }

  // --- windows -----------------------------------------------------------------------------------------

  // A window: its element (moved between tiles, never rebuilt), its icon (sheet | ref), its name, and what its
  // pill's × does; onShow runs when it comes to the front.
  function define(id, { body, icon: kind, label, onClose, onShow = () => {} }) {
    if (wins.has(id)) return wins.get(id);
    const pill = make("div", "wintab"), labelEl = make("span", "wintabtext"), close = make("button", "wintabx");
    pill.setAttribute("role", "tab");
    pill.tabIndex = 0;
    close.type = "button";
    close.textContent = "×";
    pill.append(icon(kind), labelEl, close);
    const w = { id, body, icon: kind, label, onClose, onShow, open: false, pill, labelEl, close };
    wins.set(id, w);
    body.classList.add("win");
    park.append(body);
    pill.addEventListener("click", (e) => {
      if (pill.dragged) { pill.dragged = false; return; }
      if (!e.target.closest(".wintabx")) activate(id);
    });
    pill.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); activate(id); } });
    close.addEventListener("click", (e) => { e.stopPropagation(); w.onClose(); });
    dragPill(pill, id);
    return w;
  }

  // The tile a window with no place of its own opens in: the one in front last, else one with windows of its
  // kind, else any; null for a new tile right of the viewer.
  function homeFor(w) {
    const all = tiles(), seen = all.filter(shown);
    const kind = (t) => t.tile.some((i) => wins.has(i) && wins.get(i).icon === w.icon);
    if (lastActive && isOpen(lastActive)) return tileOf(lastActive);
    return seen.find(kind) || seen[0] || all.find(kind) || null;
  }

  // Opens a window (in its remembered place, or beside the others) and brings it to the front.
  function open(id) {
    const w = wins.get(id);
    if (!w) return;
    w.open = true;
    if (!tileOf(id)) {
      const home = homeFor(w);
      if (home) home.tile.push(id); else placeBeside(viewerLeaf(), "right", id);
      root = normalize(root);
    }
    activate(id);
  }

  function activate(id) {
    const t = tileOf(id);
    if (!t || !isOpen(id)) return;
    t.active = id;
    lastActive = id;
    save();
    render();
    wins.get(id).onShow();
  }

  // Closes a window; it keeps its place for next time unless forget.
  function close(id, forget = false) {
    const w = wins.get(id);
    if (!w) return;
    w.open = false;
    if (forget) { take(id); root = normalize(root); }
    if (lastActive === id) lastActive = null;
    save();
    render();
  }

  // Forgets the places of windows that cannot come back (a reference that is gone).
  function forget(keep) {
    for (const t of tiles()) t.tile = t.tile.filter((id) => keep(id) || isOpen(id));
    root = normalize(root);
    save();
    render();
  }

  // Every open window in one tile right of the viewer, the window in front first.
  function resetLayout() {
    const open = tiles().flatMap((t) => t.tile.filter(isOpen));
    root = { viewer: true };
    if (open.length) {
      const first = lastActive && open.includes(lastActive) ? lastActive : open[0];
      placeBeside(root, "right", first);
      tileOf(first).tile.push(...open.filter((id) => id !== first));
    }
    save();
    render();
  }

  function init(box, viewer, options = {}) {
    area = box;
    viewerEl = viewer;
    text = options.text || text;
    document.body.append(park, preview);
    for (const c of [...box.children]) if (c !== viewer) park.append(c);     // windows wait here until defined
    load();
    render();
    onLayout = options.onLayout || onLayout;          // from the next change on: the page is still loading
    NARROW.addEventListener("change", () => showPreview(null));
  }

  return { init, define, open, close, forget, isOpen, activate, relabel: () => { if (area) refresh(); },
    resetLayout, dragDivider, stacked, MIN_PANE };
})();
