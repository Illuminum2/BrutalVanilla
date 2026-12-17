# Feedback: cattle

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (one long session, its context summarised once)
- Rounds: concept 1, model 2, texture 2 (one change and its revert), animated 2, forms and coats 0

## What worked well

- **`--questions-file` with options** at the concept stage settled forms, coats, the trot and
  the planned `chew` in one round. The 2–4 option limit made me split one question
  (see below), but the answers came back clean.
- **`measure` numbers**:
  - The walk's slide, sink and hover table, and the loop seam lines, caught every gait and
    loop fault before the contributor saw it.
  - `measure --animation ... --frames N` was the only way to check a form's real kneel and
    get-up (see Problems found).
- **`joints --animation graze`** found the 1.1–1.5 texel gaps behind the lowered head and at
  the dewlap, which I would not have seen in a picture.
- **`check`'s form and coat errors** ("no texture 'cattle_dark' of the coat 'dark'. Every
  model has every coat") named exactly what was missing, so nothing could ship half done.
- **The bison as a template.** Its `build.py` and `texture.py` showed the pattern for forms
  and coats, and its `lie_down`/`get_up` timing fitted cattle with no changes.
- **The review page's revert.** When the contributor disliked the slimmer neck (note 4),
  "revert" with the diff that `notes` names undid it in one step.

Update 1: the #269 selector check and `measure --animation run` answered the whole update in numbers; the contributor shipped without notes.

Update 2 (#346, lying down with bending legs; Claude Code, Claude Opus 5.5, one session, no change notes): working each leg out from where its knee, hock or hoof stands on the ground (two-bone solve in `poses()`) put every hoof within 0.12 texel of the ground through all of `sleep` on the first build, for the cow, the bull and the calf alike. The red deer's and donkey's notes on #346 saved the search for a pose.

## What did not work

- **The texture stage's colour count.** The first texture had 23 colours, then 20, against
  check's 16, although every rule was clipped inside its ramp steps. `break_up`'s speckle
  and dither reach past them. It took a `within()` clamp after `break_up`
  ([problem file](cattle-break-up-speckle-past-ramp.md)).
- **A tail clip that no tool named.** The tail hangs flush against the rump. In the walk it
  went about 0.6 texel into the barrel, the reviewer saw it, and `joints` stayed silent
  because the boxes touch at rest ([problem file](cattle-joints-misses-tail-clip.md)).
- **`measure --pose`**:
  - It prints no box for a part other than the legs, so the muzzle's height while grazing
    had to be worked out by hand ([problem file](cattle-measure-pose-part-boxes.md)).
  - With `--model <form>` it silently measured the cow's poses on the calf's boxes, and I
    wrote a wrong number into a clip note before noticing
    ([problem file](cattle-measure-pose-ignores-form.md)).
- **Slow `joints`.** `joints --animation sleep` and `graze` took about 3 minutes each, and
  `check` with three models took over 2 minutes, past the default command timeout
  ([moose-joints-slow](moose-joints-slow.md), appended).
- **The rework rule.** The style guide says a rework needs the owner's approval "listed under
  Exceptions", but that table is empty, so there was nothing to check the cow rework against
  ([problem file](cattle-rework-exception-missing.md)).
- **Commons rate limits.** Wikimedia Commons answered 429 while I downloaded references, and
  I needed pauses of 8–25 s ([alpine_ibex-refs-rate-limit-message](alpine_ibex-refs-rate-limit-message.md), appended).
- **A wasted round of my own.** Note 4 ("the neck shouldn't be bigger than the head"): I
  shrank the neck straight away instead of first asking with two or three options on the
  page. The contributor reverted it ("looked better before"). Asking first would have saved
  the round.
- **Small CLI frictions**:
  - `preview` takes one of `--view`, `--camera`, `--animation` at a time, but `--camera`
    with `--animation --time` works; I found the combination by trial.
  - `ascii` has no `--model`, so counting a form's or a coat's colours needed a throwaway
    script.

Update 1: nothing blocked; the musk ox's numbers (swing 34, duty 0.28) carried over, only the clip length was set from stride / plan speed (0.42 s for 6.9 blocks/s).

Update 2: `update` refused to start because the squash-merged update 1 still counts as open ([problem file](cattle-squash-merged-update-open.md)). `measure --pose` still reads the cow's poses for the forms, so a throwaway script measured the bull and calf.

## Tips and tricks

- **A lowered head needs its pivot carried by the neck.**
  - The problem: rotating the head about its own pivot while the neck tips opens a gap.
  - The fix: rotate the head's pivot about the neck's pivot, and add the difference as
    the head's position (`on_neck` in `mobs/cattle/build.py`).
  - The same function, with `yaw=True`, places the sleeping head turned to the side.
- **Make poses a function of the model.**
  - `poses(neck, head, hips, front_hips, k)` builds every pose from the pivots read off
    the built model; `k` is leg length over the main model's.
  - Then the forms share every animation.
  - Give a short-bodied form a limit on its kneel angle (30 degrees) and its own lying drop.
- **+y turns the nose to the mob's left.** A head turned -70 degrees "to lie on the left"
  lay 4.9 texels inside the barrel. Check a yaw's sign with `measure --pose` first.
- **A flush tail may only pitch backwards** in the gaits (x from -7 to -1). A swish about
  z is fine.
- **Read the texture's heights off the model** (belly, leg top, skull width) in `paint()`,
  not as constants. Then the bull and the calf take the same rules, and a later height
  change (note 7) moves the socks and belly line with it.
- **Put coat-only parts next to what they extend.**
  - Highland horns extend from the existing horn tips, with the dark tip moved to the
    extension's end in that coat only.
  - The forelock is a plane tipped 15 degrees off the face, so it has no coplanar faces.
- **Commit before a long check.** Then a timeout or a lost session costs nothing.

Update 1: to tell new `joints` CHECK lines from old ones, rebuild `git show HEAD:` build.py and diff the CHECK lines with the numbers stripped; the longer gallop swing removed one (hind_leg_left in the barrel) and added none.

Update 2: 4-thick legs lie with the knee 2 texels up. What hangs below the belly (udder, the bull's dewlap) has to be a part of its own that is pressed up, or `ground=True` lifts the whole mob and the belly floats again. The shin's sides lie in the leg's: move bent shins and legs 0.15 texel out so they do not flicker. Exclude the knee from the texture's joint shading and the standing look stays pixel for pixel the same.

## Problems found

- `measure --pose --model <form>` uses the main model's `POSES`
  ([problem file](cattle-measure-pose-ignores-form.md)).
- `joints --animation` does not report a box flush at rest going into its neighbour
  ([problem file](cattle-joints-misses-tail-clip.md)).
- `break_up` returns steps outside the range its rule was clipped to
  ([problem file](cattle-break-up-speckle-past-ramp.md)).
- The style guide's Exceptions table is empty, while the idea backlog holds reworks of
  vanilla mobs ([problem file](cattle-rework-exception-missing.md)).

Update 1: `check` still warns that the skull's north face uses 9 colours, and `behaviour_check` that graze has no mark sound; both were there before and are not part of this update.

Update 2: while grazing, the neck slides 3 texels down and 3 forward out of the barrel, which reads as a detached neck in the lab (seen at `f5b8a36`); `joints` shows no gap, only 124 texels of the neck's faces coming into view. Not part of this update. A change to a card's sleep `height` also needs `SLEEP_HEIGHT` in the lab's `CattleGameTest`, which no guide says.
