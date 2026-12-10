// Playback of the shown model's animations: the dropdown, play and pause, the time bar, and what the row adds to an
// animation where the server's play data says so (an action's loop section held, the clip it plays over, the
// ambients); those controls stay hidden for an animation whose data has none. The kinds of clip and the row's
// words are the pipeline's (pipeline.clipKinds, its texts).

import { state, pipeline, tabHas } from "./state.js";
import { t } from "./i18n.js";
import { $, el, setStatus } from "./helpers.js";
import { slots, shownSlots, loadFrames, prefetch, requestDraw, drawNow, nextFrame, frameIndex } from "./models.js";
import { choiceOpen } from "./choice.js";

export const FPS = 60;
const PLAY_PATH = "M4 2.5v11l9-5.5z", PAUSE_PATH = "M3.5 2.5h3.2v11H3.5zM9.3 2.5h3.2v11H9.3z";

// The animations of the shown model, or of a choice's first option while its dialog is open.
export function animations() { return choiceOpen() ? state.info.choice.options[0].animations : state.info.animations; }

export function currentAnimation() {
  return animations().find((a) => a.name === state.animation) || null;
}

// The dropdown: the animations under their kind (pipeline.clipKinds, in that order), where the play data says it,
// else as one list.
export function fillAnimations() {
  const KINDS = pipeline.clipKinds;
  const anims = $("animation");
  anims.replaceChildren(anims.options[0]);
  const all = animations();
  const text = (a) => `${a.name} · ${a.length} s${a.loop === "loop" ? " · loop" : ""}`
    + (a.section ? ` · ${t("loop_section", ...a.section)}` : "");
  for (const kind of all.some((a) => a.play) ? [...KINDS, "other"] : [""]) {
    const options = all.filter((a) => !kind || (KINDS.includes(a.play) ? a.play : "other") === kind)
      .map((a) => new Option(text(a), a.name));
    if (kind && options.length) anims.append(el("optgroup", { label: t("kind_" + kind) }, ...options));
    else anims.append(...options);
  }
  if (!currentAnimation()) { state.animation = ""; state.time = 0; stop(); }
  anims.value = state.animation;
  const a = currentAnimation();
  $("time").disabled = $("play").disabled = !a;
  $("time").max = a ? a.length : 1;
  $("time").step = 1 / FPS;
  $("time").value = state.time;
  showLayers();
  showAnimationRow();
}

// The playback row: on a tab with playback once there is a model; in the choice's dialog where the options have
// animations.
export function showAnimationRow() {
  $("animrow").hidden = choiceOpen() ? !animations().length : !state.info.model || !tabHas("play");
}

// What the row adds to the chosen animation, as far as the play data allows it for that animation: the clip
// it plays over and whether the ambients are on.
export function layers() {
  const a = currentAnimation();
  return { over: a && (a.over || []).includes(state.over) ? state.over : "",
    standing: Boolean(a && state.standing && (a.ambients || []).length) };
}

// The same as a shot keeps it (camera.Shot): nothing where the animation plays alone.
export function layerShot() {
  const { over, standing } = layers();
  return over || standing ? { over: over || null, standing, clock: state.clock } : {};
}

// The row's controls for the chosen animation: Hold for an action with a loop section, which the time bar
// marks; Over with the clips it may play over; Ambients where the model has some.
export function showLayers() {
  const a = currentAnimation();
  const { over, standing } = layers();
  const section = a && a.section;
  $("hold").hidden = !section;
  $("hold").setAttribute("aria-pressed", String(state.hold));
  $("time").style.setProperty("--from", section ? (100 * section[0] / a.length) + "%" : "0%");
  $("time").style.setProperty("--to", section ? (100 * section[1] / a.length) + "%" : "0%");
  const choices = a && a.over || [];
  $("over").replaceChildren($("over").options[0], ...choices.map((name) => new Option(name, name)));
  $("over").value = over;
  $("overfield").hidden = !choices.length;
  $("standing").hidden = !(a && (a.ambients || []).length);
  $("standing").setAttribute("aria-pressed", String(standing));
}

export async function setAnimation(name, time = 0, clock = 0) {
  state.animation = name;
  state.time = time;
  state.clock = clock;
  stop();
  fillAnimations();
  await Promise.all(shownSlots().map((slot) => loadFrames(slot)));
  requestDraw();
}

// Another choice of what plays with the animation: its frames again, the added clips from their start.
export function setLayers(change) {
  Object.assign(state, change, { clock: 0 });
  showLayers();
  Promise.all(shownSlots().map((slot) => loadFrames(slot, true))).then(requestDraw).catch((err) => setStatus(err.message));
}

$("hold").addEventListener("click", () => { state.hold = !state.hold; showLayers(); prefetch(); });
$("over").addEventListener("change", (e) => setLayers({ over: e.target.value }));
$("standing").addEventListener("click", () => setLayers({ standing: !layers().standing }));

$("animation").addEventListener("change", (e) => setAnimation(e.target.value).catch((err) => setStatus(err.message)));

$("time").addEventListener("input", (e) => {
  stop();
  state.time = Number(e.target.value);
  requestDraw();
});

$("play").addEventListener("click", () => (state.playing ? stop() : play()));

export function setPlayButton() {
  $("playicon").setAttribute("d", state.playing ? PAUSE_PATH : PLAY_PATH);
  $("play").setAttribute("aria-label", t(state.playing ? "pause" : "play"));
  $("play").title = t(state.playing ? "pause" : "play");
}

// Where playing turns back, [to, from the end of]: an action's loop section while it is held, the whole of an
// animation that loops; null for one that plays to its end.
export function turnSpan(a) {
  if (state.hold && a.section) return a.section;
  return a.loop === "loop" ? [0, a.length] : null;
}

// The added clips' clock after they ran on to `clock`: they show the same again after their period.
export function turned(clock, period) {
  const c = Math.round((clock % period) * 1e4) / 1e4;
  return c >= period ? 0 : c;
}

// The seam of a held loop section, as it passes: the time lights up for a moment.
export function markSeam() {
  $("timelabel").classList.add("seam");
  setTimeout(() => $("timelabel").classList.remove("seam"), 250);
}

let plays = 0;                  // counts the calls of play(), so that one that waits for frames ends when another began

// Plays in real time, one drawn frame per screen refresh; the frames come from the server already. Playing
// turns back at the end of a held loop section or of a looping animation (turnSpan), with no blend, as the
// game does; what the row adds to the animation runs on meanwhile, so its frames for the time after the turn
// are taken (asked for ahead by prefetch; if they are not there yet, the picture waits for them).
export function play() {
  const a = currentAnimation();
  if (!a) return;
  if (a.loop !== "loop" && state.time >= a.length) state.time = 0;
  state.playing = true;
  setPlayButton();
  const run = ++plays;
  let last = performance.now();
  const tick = (now) => {
    if (!state.playing || run !== plays) return;
    const before = state.time;
    state.time += (now - last) / 1000;
    last = now;
    const span = turnSpan(a);
    if (span && before < span[1] && state.time >= span[1]) {
      state.time = span[0] + (state.time - span[1]) % (span[1] - span[0]);
      if (a.loop !== "loop") markSeam();
      const period = slots[0].frames && slots[0].frames.period;
      if (period) {
        state.clock = turned(state.clock + span[1] - span[0], period);
        Promise.all(shownSlots().map((slot) => loadFrames(slot, true))).then(() => {
          last = performance.now();
          drawNow();
          if (state.playing && run === plays) nextFrame(tick);
        }).catch((err) => { stop(); setStatus(err.message); });
        return;
      }
    } else if (state.time >= a.length) {
      state.time = a.length;
      stop();
    }
    drawNow();
    if (state.playing) nextFrame(tick);
  };
  nextFrame(tick);
}

// Stops on the frame shown, so a note written now is on exactly that frame.
export function stop() {
  state.playing = false;
  setPlayButton();
  const f = slots[0].frames;
  if (f) state.time = f.times[frameIndex(f)];
  requestDraw();
}
