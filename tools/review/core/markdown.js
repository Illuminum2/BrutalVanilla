// Markdown as the page shows it: inline marks, and a small reader for whole texts whose headings take notes.

import { tr } from "./i18n.js";
import { el } from "./helpers.js";
import { openNoteBox, describe } from "./notebox.js";

// Inline Markdown: `code`, **bold**, *emphasis* and [text](link) as text with the address.
export function inline(text) {
  const out = [];
  const re = /`([^`]+)`|\*\*([^*]+)\*\*|\*([^*]+)\*|\[([^\]]+)\]\(([^)\s]+)\)/g;
  let at = 0, m;
  while ((m = re.exec(text))) {
    out.push(text.slice(at, m.index));
    if (m[1] !== undefined) out.push(el("code", { textContent: m[1] }));
    else if (m[2] !== undefined) out.push(el("strong", { textContent: m[2] }));
    else if (m[3] !== undefined) out.push(el("em", { textContent: m[3] }));
    else out.push(`${m[4]} (${m[5]})`);
    at = re.lastIndex;
  }
  out.push(text.slice(at));
  return out;
}

// A small Markdown reader: headings, paragraphs, lists, code fences; tables stay preformatted.
// Every heading takes a note. Headings, paragraphs and list items are shown in German where de.json has them.
export function renderMarkdown(text, file) {
  const box = el("div", { class: "md" });
  const lines = text.replace(/\r\n?/g, "\n").split("\n");
  let i = 0;
  while (i < lines.length) {
    const line = lines[i];
    if (!line.trim()) { i++; continue; }
    if (line.trimStart().startsWith("```")) {
      const code = [];
      for (i++; i < lines.length && !lines[i].trimStart().startsWith("```"); i++) code.push(lines[i]);
      i++;
      box.append(el("pre", { textContent: code.join("\n") }));
      continue;
    }
    const h = line.match(/^(#{1,6})\s+(.*?)\s*#*\s*$/);
    if (h) {
      const heading = el(`h${Math.min(6, h[1].length + 2)}`, {}, ...inline(tr(h[2])));
      Object.assign(heading.dataset, { file, heading: h[2] });
      heading.addEventListener("click", (e) => openNoteBox({ kind: "heading", file, heading: h[2] },
        describe({ target: { kind: "heading", file, heading: h[2] } }), e));
      box.append(heading);
      i++;
      continue;
    }
    if (/^\s*\|/.test(line)) {
      const rows = [];
      for (; i < lines.length && /^\s*\|/.test(lines[i]); i++) rows.push(lines[i]);
      box.append(el("pre", { textContent: rows.join("\n") }));
      continue;
    }
    const item = /^\s*([-*+]|\d+[.)])\s+/;
    if (item.test(line)) {
      const ordered = /^\s*\d/.test(line);
      const items = [];
      for (; i < lines.length && lines[i].trim(); i++) {
        if (item.test(lines[i])) items.push(lines[i].replace(item, "").trim());
        else items[items.length - 1] += " " + lines[i].trim();
      }
      box.append(el(ordered ? "ol" : "ul", {}, ...items.map((x) => el("li", {}, ...inline(tr(x))))));
      continue;
    }
    const para = [];
    for (; i < lines.length && lines[i].trim() && !/^(#{1,6}\s|\s*```|\s*\||\s*([-*+]|\d+[.)])\s)/.test(lines[i]); i++) {
      para.push(lines[i].trim());
    }
    box.append(el("p", {}, ...inline(tr(para.join(" ")))));
  }
  return box;
}
