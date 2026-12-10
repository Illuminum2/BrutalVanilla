// Images attached to a note or to the answers to the agent's questions: an "Attach image" button, a drop zone and
// pasting, with removable thumbnails until the form is sent.

import { t } from "./i18n.js";
import { el, busyStart, busyEnd } from "./helpers.js";

const ATTACH_TYPES = ["image/png", "image/jpeg", "image/gif", "image/webp"];
const ATTACH_MAX_MB = 10;                // as MAX_ATTACHMENT in review.py
const ATTACH_MAX_COUNT = 8;              // as MAX_ATTACHMENTS in review.py

function hasFiles(e) { return Boolean(e.dataTransfer && [...e.dataTransfer.types].includes("Files")); }

// Gives a text box an "Attach image" button, a drop zone (the box, or `zone` around it) and removable
// thumbnails of the chosen images; an image pasted into the box is attached too. The images reach the server
// only when the form is sent: upload() sends them and returns their names for the request's `attachments`,
// clear() empties the list.
export function attachImages(textarea, zone = textarea) {
  const files = [];                      // {file, url}: the chosen images and their preview URLs
  const input = el("input", { type: "file", accept: ATTACH_TYPES.join(","), multiple: true, hidden: true });
  const pick = el("button", { type: "button", class: "attachbtn", textContent: t("attach_image") });
  const hint = el("span", { class: "attachhint", textContent: t("attach_hint") });
  pick.dataset.i18n = "attach_image";
  hint.dataset.i18n = "attach_hint";
  const thumbs = el("div", { class: "attachthumbs" });
  const problem = el("p", { class: "attachproblem", hidden: true });
  textarea.after(el("div", { class: "attachrow" }, pick, hint, input), thumbs, problem);

  function show(problems = []) {
    problem.hidden = problems.length === 0;
    problem.textContent = problems.join(" ");
    thumbs.replaceChildren(...files.map((f, i) => {
      const remove = el("button", { type: "button", class: "attachremove", textContent: "×", title: t("attach_remove") });
      remove.setAttribute("aria-label", t("attach_remove"));
      remove.addEventListener("click", () => { URL.revokeObjectURL(f.url); files.splice(i, 1); show(); });
      return el("figure", { class: "attachthumb" }, el("img", { src: f.url, alt: f.file.name }), remove);
    }));
  }
  function add(list) {
    const problems = [];
    for (const file of list) {
      if (files.length >= ATTACH_MAX_COUNT) { problems.push(t("attach_count", ATTACH_MAX_COUNT)); break; }
      if (!ATTACH_TYPES.includes(file.type)) problems.push(t("attach_type", file.name || file.type));
      else if (file.size > ATTACH_MAX_MB * 1024 * 1024) {
        problems.push(t("attach_size", file.name, (file.size / 1048576).toFixed(1), ATTACH_MAX_MB));
      } else files.push({ file, url: URL.createObjectURL(file) });
    }
    show(problems);
  }

  pick.addEventListener("click", () => input.click());
  input.addEventListener("change", () => { add([...input.files]); input.value = ""; });
  zone.addEventListener("dragover", (e) => {
    if (!hasFiles(e)) return;
    e.preventDefault();
    e.dataTransfer.dropEffect = "copy";
    zone.classList.add("dropping");
  });
  zone.addEventListener("dragleave", (e) => { if (!zone.contains(e.relatedTarget)) zone.classList.remove("dropping"); });
  zone.addEventListener("drop", (e) => {
    zone.classList.remove("dropping");
    if (!hasFiles(e)) return;
    e.preventDefault();
    add([...e.dataTransfer.files]);
  });
  textarea.addEventListener("paste", (e) => {
    const pasted = e.clipboardData ? [...e.clipboardData.files] : [];
    if (!pasted.length) return;
    if (!e.clipboardData.types.includes("text/plain")) e.preventDefault();    // an image alone: no text to paste
    add(pasted);
  });

  return {
    async upload() {
      const names = [];
      for (const { file } of files) {
        busyStart();
        try {
          const r = await fetch("/api/attachments", { method: "POST", headers: { "Content-Type": file.type }, body: file });
          const data = await r.json().catch(() => ({}));
          if (!r.ok) throw new Error(t("attach_failed", file.name, data.error || r.statusText));
          names.push(data.file);
        } finally {
          busyEnd();
        }
      }
      return names;
    },
    clear() {
      for (const f of files) URL.revokeObjectURL(f.url);
      files.length = 0;
      show();
    },
  };
}

// A file dropped beside a drop zone would make the browser leave the page, and the note with it.
document.addEventListener("dragover", (e) => {
  if (!hasFiles(e) || e.defaultPrevented) return;
  e.preventDefault();
  e.dataTransfer.dropEffect = "none";
});
document.addEventListener("drop", (e) => { if (hasFiles(e)) e.preventDefault(); });
