// A flat texture's sketch tools (an item's sprite, a block's face): the mob texture tab's toolbar on a square
// canvas of size x size texels. Note writes a note on a texel (Shift+click adds texels), Select marks texels by
// click or drag (Shift adds, Alt takes away), Paint lays a ramp's step or a colour of one's own on texels (only
// within the selection when there is one; Alt+click takes the colour under the cursor), Erase clears texels to
// transparent. The painting is a sketch that goes with the next note on these texels: the reviewer's proposal,
// never written into the texture. The pipeline draws its texture, then calls draw() for the marks on top.
//
//   const painter = flatPaint({ canvas, size: 16, host, onNote(cells, paint, e), onChange, sample(x, y), cellAt(e) })
//                                    cellAt: the texel under a pointer event, [x, y] or null, where the canvas is
//                                    not one flat square of texels (a block's faces in 3D); a null press is left
//                                    to the pipeline
//   painter.draw(ctx, cell, shown)   the paint and selection over the texture; shown: a saved note's paint
//   painter.setRamps(first)          the ramps shown first in the palette (the texture's own), [{name, colours}]
//   painter.reset()                  forget the paint and selection (another texture is shown)
//   painter.take(keep)               the paint for a note, [{x, y, colour, ramp, step}], and forget it; keep(p):
//                                    only the paint it passes

import { TEXT, t } from "./i18n.js";
import { el, api, setStatus } from "./helpers.js";
import { sketchIcon, swatch } from "./editor.js";

Object.assign(TEXT.en, {
  fp_tool_note: "Note (N): click a texel to write a note on it; Shift+click adds texels",
  fp_tool_select: "Select (S): click or drag over texels; Shift adds, Alt takes away, Esc unselects",
  fp_tool_paint: "Paint (B): click or drag to paint texels, within the selection if there is one; Alt+click takes a colour",
  fp_tool_erase: "Erase (E): clear texels to transparent, within the selection if there is one",
  fp_undo: "Undo the last paint or selection step (Ctrl/Cmd+Z)",
  fp_box_paint: "Paint", fp_texels: "{0} texels", fp_note: "Write a note on these",
  fp_select_hint: "Drag over texels to select them, then write a note or paint within them.",
  fp_erase_hint: "Click or drag over texels to clear them to transparent.",
  fp_sketch_hint: "A sketch to go with a note: it never changes the sprite.",
  fp_pick_hint: "Alt+click on the sprite takes its colour.", fp_more_ramps: "All ramps ({0})",
});
Object.assign(TEXT.de, {
  fp_tool_note: "Notiz (N): Klick auf einen Texel schreibt eine Notiz dazu; Umschalt+Klick nimmt Texel dazu",
  fp_tool_select: "Auswählen (S): Texel anklicken oder überziehen; Umschalt fügt hinzu, Alt nimmt weg, Esc wählt ab",
  fp_tool_paint: "Malen (B): Texel anklicken oder überziehen, in der Auswahl, wenn es eine gibt; Alt+Klick nimmt eine Farbe auf",
  fp_tool_erase: "Radieren (E): Texel durchsichtig machen, in der Auswahl, wenn es eine gibt",
  fp_undo: "Letzten Mal- oder Auswahlschritt zurücknehmen (Strg/Cmd+Z)",
  fp_box_paint: "Malen", fp_texels: "{0} Texel", fp_note: "Notiz dazu schreiben",
  fp_select_hint: "Texel überziehen, um sie auszuwählen; dann eine Notiz schreiben oder darin malen.",
  fp_erase_hint: "Texel anklicken oder überziehen, um sie durchsichtig zu machen.",
  fp_sketch_hint: "Eine Skizze zur Notiz: Sie ändert das Sprite nie.",
  fp_pick_hint: "Alt+Klick auf das Sprite nimmt seine Farbe auf.", fp_more_ramps: "Alle Rampen ({0})",
});

const TOOLS = ["note", "select", "paint", "erase"];
const UNDO_STEPS = 100;

export function flatPaint({ canvas, size, host, onNote, onChange, sample, cellAt }) {
  const fp = {
    tool: "note",
    paint: new Map(),         // "x,y" -> {x, y, colour: RRGGBB or null (transparent), ramp, step}
    selected: new Set(),      // "x,y"
    history: [],              // earlier [paint, selected], for undo
    colour: null,             // {colour, ramp, step}
    ramps: [],                // every ramp of the style (/api/palettes)
    first: [],                // the texture's own ramps, shown first
    drag: null,               // {from: [x, y], to: [x, y], mode} while selecting; {painted: true} while painting
  };
  const key = (x, y) => `${x},${y}`;
  const cellOf = (key_) => key_.split(",").map(Number);

  // --- the toolbar and its boxes -------------------------------------------------------------------------

  const bar = el("div", { class: "sketchbar flatbar", role: "toolbar" });
  bar.setAttribute("aria-orientation", "vertical");
  const toolButtons = TOOLS.map((id) => {
    const b = el("button", { type: "button", class: "sketchtool" }, sketchIcon(id));
    b.dataset.tool = id;
    b.addEventListener("click", () => { fp.tool = id; render(); });
    return b;
  });
  const undoButton = el("button", { type: "button", class: "sketchtool" }, sketchIcon("undo"));
  undoButton.addEventListener("click", undo);
  bar.append(...toolButtons, el("hr"), undoButton);

  const small = (name, onClick) => {
    const b = el("button", { type: "button", class: "boxbutton" }, sketchIcon(name));
    b.addEventListener("click", onClick);
    return b;
  };
  function box() {
    const title = el("b"), info = el("span", { class: "boxinfo" }), body = el("div", { class: "boxbody" });
    const clearB = small("clear", () => {});
    const node = el("div", { class: "sketchbox", hidden: true }, el("div", { class: "boxhead" }, title, info, clearB), body);
    return { node, title, info, body, clearB };
  }
  const selBox = box(), paintBox = box();
  selBox.clearB.addEventListener("click", () => { remember(); fp.selected.clear(); changed(); });
  paintBox.clearB.addEventListener("click", () => { remember(); fp.paint.clear(); changed(); });
  const palette = el("div", { class: "sketchpalette" });
  const boxes = el("div", { class: "sketchboxes flatboxes" }, selBox.node, paintBox.node);
  host.append(bar, boxes);

  function noteButton(cells) {
    const b = el("button", { type: "button", class: "small", textContent: t("fp_note") });
    b.addEventListener("click", (e) => {
      const chosen = cells();
      const within = new Set(chosen.map(([x, y]) => key(x, y)));
      onNote(chosen, [...fp.paint.values()].filter((p) => within.has(key(p.x, p.y))), e);
    });
    return b;
  }

  function rampRow(r) {
    return el("div", { class: "ramp" }, el("span", { class: "rampname", textContent: r.label || r.name }),
      ...r.colours.map((c, step) => swatch(c, `${r.name} ${step} · ${c}`,
        fp.colour && fp.colour.ramp === r.name && fp.colour.step === step,
        () => { fp.colour = { colour: c, ramp: r.name, step }; if (fp.tool !== "paint") fp.tool = "paint"; render(); })));
  }

  function renderPalette() {
    const own = new Set(fp.first.map((r) => r.name));
    const others = fp.ramps.filter((r) => !own.has(r.name));
    const custom = el("input", { type: "color", value: "#" + (fp.colour && !fp.colour.ramp ? fp.colour.colour : "808080") });
    custom.addEventListener("input", () => { fp.colour = { colour: custom.value.slice(1), ramp: null, step: null }; });
    custom.addEventListener("change", render);
    const more = el("details", { class: "moreramps" }, el("summary", { textContent: t("fp_more_ramps", others.length) }),
      ...others.map(rampRow));
    palette.replaceChildren(...fp.first.map(rampRow), ...(others.length ? [more] : []),
      el("label", { class: "field small" }, custom, " ", t("sk_custom"),
        ...(fp.colour && !fp.colour.ramp ? [el("span", { class: "notpalette", textContent: " · " + t("sk_not_palette") })] : [])),
      el("span", { class: "boxtext muted", textContent: t("fp_pick_hint") }));
  }

  function render() {
    for (const b of toolButtons) {
      b.setAttribute("aria-pressed", String(b.dataset.tool === fp.tool));
      b.title = t("fp_tool_" + b.dataset.tool);
    }
    undoButton.disabled = fp.history.length === 0;
    undoButton.title = t("fp_undo");
    canvas.dataset.tool = fp.tool;

    selBox.node.hidden = fp.selected.size === 0 && fp.tool !== "select";
    selBox.title.textContent = t("sk_box_sel");
    selBox.info.textContent = fp.selected.size ? t("fp_texels", fp.selected.size) : "";
    selBox.clearB.title = t("sk_unselect");
    selBox.clearB.disabled = fp.selected.size === 0;
    selBox.body.replaceChildren(fp.selected.size
      ? noteButton(() => [...fp.selected].map(cellOf))
      : el("span", { class: "boxtext muted", textContent: t("fp_select_hint") }));

    const painting = fp.tool === "paint" || fp.tool === "erase";
    paintBox.node.hidden = fp.paint.size === 0 && !painting;
    paintBox.title.textContent = t("fp_box_paint");
    paintBox.info.textContent = fp.paint.size ? t("fp_texels", fp.paint.size) : "";
    paintBox.clearB.title = t("sk_clear_texture");
    paintBox.clearB.disabled = fp.paint.size === 0;
    if (fp.tool === "paint") renderPalette();
    paintBox.body.replaceChildren(...(fp.tool === "paint" ? [palette] : []),
      ...(fp.tool === "erase" ? [el("span", { class: "boxtext muted", textContent: t("fp_erase_hint") })] : []),
      ...(fp.paint.size ? [noteButton(() => [...new Set([...fp.paint.keys(), ...fp.selected])].map(cellOf)),
        el("span", { class: "boxtext muted", textContent: t("fp_sketch_hint") })] : []));
    onChange();
  }

  // --- editing -------------------------------------------------------------------------------------------

  function remember() {
    fp.history.push([new Map(fp.paint), new Set(fp.selected)]);
    if (fp.history.length > UNDO_STEPS) fp.history.shift();
  }
  function undo() {
    const last = fp.history.pop();
    if (!last) return;
    [fp.paint, fp.selected] = last;
    changed();
  }
  function changed() { render(); }

  function at(e) {
    if (cellAt) return cellAt(e);
    const box = canvas.getBoundingClientRect();
    const x = Math.floor((e.clientX - box.left) / box.width * size);
    const y = Math.floor((e.clientY - box.top) / box.height * size);
    return [Math.max(0, Math.min(size - 1, x)), Math.max(0, Math.min(size - 1, y))];
  }

  function paintAt([x, y]) {
    if (fp.selected.size && !fp.selected.has(key(x, y))) return false;     // only within the selection
    const colour = fp.tool === "erase" ? null : fp.colour && fp.colour.colour;
    if (fp.tool === "paint" && !fp.colour) return false;
    const old = fp.paint.get(key(x, y));
    const next = { x, y, colour, ramp: colour && fp.colour.ramp, step: colour && fp.colour.ramp ? fp.colour.step : null };
    if (old && old.colour === next.colour && old.ramp === next.ramp) return false;
    fp.paint.set(key(x, y), next);
    return true;
  }

  // the colour under the cursor: what is painted there, else the texture's, as a ramp's step where one has it
  function pick([x, y]) {
    const painted = fp.paint.get(key(x, y));
    const colour = painted ? painted.colour : sample && sample(x, y);
    if (!colour) return;
    const ramp = [...fp.first, ...fp.ramps].find((r) => r.colours.includes(colour));
    fp.colour = { colour, ramp: ramp ? ramp.name : null, step: ramp ? ramp.colours.indexOf(colour) : null };
    render();
  }

  function rect(a, b) {
    const cells = [];
    for (let y = Math.min(a[1], b[1]); y <= Math.max(a[1], b[1]); y++) {
      for (let x = Math.min(a[0], b[0]); x <= Math.max(a[0], b[0]); x++) cells.push(key(x, y));
    }
    return cells;
  }

  canvas.addEventListener("pointerdown", (e) => {
    if (fp.tool === "note" || e.button !== 0) return;
    const cell = at(e);
    if (!cell) return;
    e.preventDefault();
    canvas.setPointerCapture(e.pointerId);
    if (fp.tool === "select") {
      fp.drag = { from: cell, to: cell, mode: e.altKey ? "remove" : e.shiftKey ? "add" : "replace" };
    } else if (fp.tool === "paint" && e.altKey) {
      pick(cell);
    } else {
      fp.drag = { before: [new Map(fp.paint), new Set(fp.selected)], painted: false };
      fp.drag.painted = paintAt(cell);
      onChange();
    }
  });
  canvas.addEventListener("pointermove", (e) => {
    if (!fp.drag) return;
    const cell = at(e);
    if (!cell) return;
    if (fp.drag.from) {
      fp.drag.to = cell;
      onChange();
    } else if (paintAt(cell)) {
      fp.drag.painted = true;
      onChange();
    }
  });
  canvas.addEventListener("pointerup", () => {
    const drag = fp.drag;
    fp.drag = null;
    if (!drag) return;
    if (drag.before && drag.painted) {
      fp.history.push(drag.before);
      if (fp.history.length > UNDO_STEPS) fp.history.shift();
    }
    if (drag.from) {
      remember();
      const cells = rect(drag.from, drag.to);
      const only = cells.length === 1 ? cells[0] : null;
      if (drag.mode === "replace") {
        const again = only && fp.selected.size === 1 && fp.selected.has(only);   // a click on the one selected texel
        fp.selected = new Set(again ? [] : cells);
      } else if (drag.mode === "add" && only && fp.selected.has(only)) {
        fp.selected.delete(only);                                                // Shift+click toggles
      } else {
        for (const c of cells) drag.mode === "remove" ? fp.selected.delete(c) : fp.selected.add(c);
      }
    }
    render();
  });
  canvas.addEventListener("pointercancel", () => { fp.drag = null; onChange(); });
  // the note tool's click is the pipeline's (a note on a texel); the other tools' clicks are theirs alone
  canvas.addEventListener("click", (e) => { if (fp.tool !== "note") e.stopImmediatePropagation(); }, true);
  window.addEventListener("keydown", (e) => {
    if (host.closest("[hidden]") || /INPUT|TEXTAREA|SELECT/.test(document.activeElement && document.activeElement.tagName)) return;
    if ((e.metaKey || e.ctrlKey) && e.key === "z") { e.preventDefault(); undo(); return; }
    const tool = { n: "note", s: "select", b: "paint", p: "paint", e: "erase" }[e.key];
    if (tool && !e.metaKey && !e.ctrlKey && !e.altKey) { fp.tool = tool; render(); }
    if (e.key === "Escape" && fp.selected.size) { remember(); fp.selected.clear(); render(); }
  });

  // --- drawing -------------------------------------------------------------------------------------------

  function checker(ctx, x, y, cell) {
    const h = cell / 2;
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(x * cell, y * cell, cell, cell);
    ctx.fillStyle = "#cfd3da";
    ctx.fillRect(x * cell, y * cell, h, h);
    ctx.fillRect(x * cell + h, y * cell + h, h, h);
  }

  function drawPaint(ctx, cell, paint, alpha) {
    ctx.globalAlpha = alpha;
    for (const p of paint) {
      if (p.colour) {
        ctx.fillStyle = "#" + p.colour;
        ctx.fillRect(p.x * cell, p.y * cell, cell, cell);
      } else {
        checker(ctx, p.x, p.y, cell);
      }
    }
    ctx.globalAlpha = 1;
  }

  function outline(ctx, cell, keys, colour) {
    const has = (x, y) => keys.has(key(x, y));
    ctx.beginPath();
    for (const k of keys) {
      const [x, y] = cellOf(k);
      if (!has(x, y - 1)) { ctx.moveTo(x * cell, y * cell); ctx.lineTo((x + 1) * cell, y * cell); }
      if (!has(x, y + 1)) { ctx.moveTo(x * cell, (y + 1) * cell); ctx.lineTo((x + 1) * cell, (y + 1) * cell); }
      if (!has(x - 1, y)) { ctx.moveTo(x * cell, y * cell); ctx.lineTo(x * cell, (y + 1) * cell); }
      if (!has(x + 1, y)) { ctx.moveTo((x + 1) * cell, y * cell); ctx.lineTo((x + 1) * cell, (y + 1) * cell); }
    }
    ctx.lineWidth = 4;
    ctx.strokeStyle = "#ffffff";
    ctx.setLineDash([]);
    ctx.stroke();
    ctx.lineWidth = 2;
    ctx.strokeStyle = colour;
    ctx.setLineDash([6, 4]);
    ctx.stroke();
    ctx.setLineDash([]);
  }

  return {
    draw(ctx, cell, shown = []) {
      drawPaint(ctx, cell, shown, 1);
      drawPaint(ctx, cell, fp.paint.values(), 1);
      let selected = fp.selected;
      if (fp.drag && fp.drag.from) {
        const cells = rect(fp.drag.from, fp.drag.to);
        selected = new Set(fp.drag.mode === "replace" ? cells : fp.selected);
        for (const c of cells) fp.drag.mode === "remove" ? selected.delete(c) : selected.add(c);
      }
      if (selected.size) outline(ctx, cell, selected, "#3352c9");
    },
    setRamps(first) {
      const same = JSON.stringify(first) === JSON.stringify(fp.first);
      fp.first = first;
      if (!fp.colour && first.length) {
        const r = first[0];
        fp.colour = { colour: r.colours[Math.floor(r.colours.length / 2)], ramp: r.name, step: Math.floor(r.colours.length / 2) };
      }
      if (!same) render();
    },
    reset() {
      if (!fp.paint.size && !fp.selected.size) return;
      fp.paint.clear();
      fp.selected.clear();
      fp.history = [];
      render();
    },
    take(keep = () => true) {
      const paint = [...fp.paint.values()].filter(keep);
      if (paint.length) { remember(); for (const p of paint) fp.paint.delete(key(p.x, p.y)); render(); }
      return paint;
    },
    get painted() { return fp.paint.size > 0; },
    render,
    load() {
      return api("GET", "/api/palettes").then((ramps) => { fp.ramps = ramps; render(); }).catch((err) => setStatus(err.message));
    },
  };
}
