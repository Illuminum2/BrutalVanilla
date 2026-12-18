# Feedback: red_deer

This note covers the owner's pass of 3-4 Dec 2026 (the blocky rework, the renames, forms and
coat) and the move to the layered animation system of 6 Dec 2026 (lines marked "Layers:"); the first
author shipped the mob without a feedback note.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (interrupted once by an API rate limit)
- Rounds: one plan question set, then 12 notes on the animated tab (body 5, antlers 2, mane 4, ship 1), four side-by-side choices
- Layers (6 Dec): one session run without a reviewer on the page (no notes, no questions); checked with `measure`, `joints`, `check` and `preview` only
- Update 2 (#346, lying down with bending legs): Claude Code, Claude Opus 5.5, one session; one note on the animated tab

## What worked well

- Planning on the page first (`notes --questions-file`): the plan with the current boxes by part, the new part list and three choices (legs, mane, chest colour) was answered in two minutes and built as planned.
- `joints` after every geometry change found contacts the eye misses (the jaw and muzzle touching the neck at rest); a pivot sweep in a throwaway script found where the neck's base stays in the chest. The flush neck/skull sides and the neck base showing in the graze were found by the owner first, not by a check.
- `--options` for the antlers (flat vs 3D) gave a clear answer in one round.
- `measure --animation walk` showed at once that the leg columns kept the stride (slide 0.04, sink 0.03) through every change.
- Layers: starting from the bison's `sleep`, `lie_down` and `get_up` and the ibex's folded-leg poses gave a deer sleep in a few rounds of `measure --pose`; the bison's order (front down first, hind end up first) is the deer's too.
- Layers: `measure --animation <name>` printing the loop section's seam (jump and kink) made each loop section a number to fix, not a picture to judge; `check` refused the sleep's open loop (0.27 degree) before anything else did.
- Layers: `measure`'s "down at" column showed the old gallop starting with the right hind foot, the one thing no check catches.
- Update 1: (the winter coat; Claude Code, Claude Fable 5.2, one session as a subagent in a worktree, no notes) a coat as one more row of `COATS` in `texture.py` and one name in `build.py`'s loop was the whole change; `check` ("every model has every coat", each with its blink) and `build` for the two forms covered the rest, and a comparison of the old and new `.bbmodel` JSON showed elements, animations and the earlier textures untouched.
- Update 1: `preview --camera ... --model red_deer.bbmodel:<coat>` at 360x300, three coats pasted side by side, answered "does it read differently" with one small picture.
- Update 2: splitting each leg into leg and shin at the knee and hock, as the sheep's #346 commit did, was a few lines in `build.py` and two names in `texture.py`; `measure --pose` for the in-between poses (added to `POSES`) and a throwaway script printing each leg's lowest point fitted every pose's feet to within 0.03 texel before the clip was built.
- Run re-time (#253): duty 0.30 -> 0.28 and cycle 0.6 -> 0.435 s took the run from 5.55 to 8.20 blocks/s (plan 8.2); the swing stays 26, because 28 already warns of overlapping legs.

## What did not work

- Four rounds on "the dark part of the neck" went to the main coat's chest paint while the owner looked at the highland coat's mane box; nothing in the notes said a coat was selected ([red_deer-note-does-not-say-coat.md](red_deer-note-does-not-say-coat.md)).
- `joints` on the whole model takes over two minutes with 26 groups; with the shell's 120 s limit it went to the background twice and had to be polled.
- A neck the same width as the skull (both 6) flickered in the game; the plan did not catch it because the style guide speaks of flush faces only for legs and body.
- Layers: `joints` flags parts that only touch at rest (neck and forelegs, the old stag's ears and antlers) as joints, and needs the form copied over the main model to run on it; most of the time on `joints` went into ruling those out by hand ([red_deer-joints-flags-parts-that-only-touch.md](red_deer-joints-flags-parts-that-only-touch.md)).
- Layers: a loop section ending on the pose a repeated move returns to kinked 20 to 36 degrees per second; the guide's "where everything has arrived" led there ([red_deer-seam-at-a-turning-point.md](red_deer-seam-at-a-turning-point.md)).
- Layers: `measure --pose` showed a planted pose's feet 1.5 texels in the ground ([red_deer-measure-pose-ignores-planted.md](red_deer-measure-pose-ignores-planted.md)).
- Update 1: the review page offers no approval or Ship while no agent sits in `notes --wait`. In a run where the agent must not block (the owner away, the agent finishing with the page left running), the owner could only press Ship once someone waited again; it was handled by the orchestrator, and the ship step came back to this session as a message.
- Update 1: `ascii` and its ramp steps cannot compare coats painted from different ramps (main step 2.9 of `red_deer_coat`, highland 3.1 of `bear_fur`, winter 4.5 of `boar_bristle` say nothing against each other); I wrote a throwaway script for mean lightness and saturation over the flank and the mane's texel count.
- Update 1: `preview --camera --model red_deer.bbmodel:winter` refuses a coat that is built but not yet in the card ("'winter' is not a coat in the card"), so the card's line had to be written before the first look.
- Update 1: the update's reason is fixed when `update` runs, before the animal is looked up: mine promised "a brighter rump patch", which the sources then did not support, and it stays in the notes' update event (the pull request text was corrected by hand).
- Update 2: with the chest on the ground, any leg folded inside the body's width goes through the chest or rump; I tuned angles for two rounds before seeing that no angle fixes it and the folded legs must move out beside the body. My first fit then let the hocks swing 2 to 5 texels behind the rump on the way down and up; the reviewer caught it (note 35), nothing I measured did. `measure --animation`, `joints` and `check` each took over two minutes, past the shell's limit.

## Tips and tricks

- A leaning neck should turn about the middle of its base, not its front edge: with the pivot at the front, a 6-deep base swings 2.4 texels out through the withers when grazing. A 20-line script over pivot (y, z), base height and depth, checking the base corners inside the chest for every angle from alert to graze, found the fit (pivot z -7, base y 16) in one go.
- Keep the neck narrower than the skull (4 under 6), so their sides never share a plane, and put the head far enough back that the skull's back covers the neck's top-back edge (here the head moved 3 back, the skull 7 deep).
- Antlers in 3D: one 1x1 column per segment, each in a part of its own with the box corner as its pivot; lower beam out 40 degrees, upper beam back in 22 (a lyre from the front), tines pitched forward 60-75 and yawed 15-30 in. 7 boxes a side read as a red deer's.
- Paint antlers brown-grey with pale tips by "share along the segment" (`fy / fh` on the sides, up = tip): it stays right whatever angle the segment has.
- Texels hidden at rest (`p.hidden`) show only when a part moves away: paint them as what should show then (the chest front under the neck as coat, not mane).
- Layers: a position offset in a pose is in the parent's rotated frame. To lower a head on a neck turned -115 degrees, move it along `(0, cos, -sin)` of that angle: `pos(0, 0.43, -0.94)` is 1 texel straight down.
- Layers: on a long-legged mob, kneel with the body pitched about the hind hips and the forelegs only about -36 degrees (the leg slopes back to the ground), not the bison's -80; lying, put the folded forelegs under the chest and the hind legs outside them along the belly, and move them apart already while the hocks bend.
- Layers: a throwaway script printing each part's lowest point over a clip (from `geometry.posed_quads`) answered the old stag's antler clearance (5.3 texels) without a picture.
- Update 1: read the earlier notes in `review/notes.json` before adding a coat part: a mane box for the highland coat had been built and removed at the reviewer's word ("only texture the neck"), so the winter mane is painted too.
- Update 1: a seasonal coat that keeps lightness and changes saturation still reads at once: flank saturation 0.46 (main), 0.35 (highland), 0.22 (winter) at lightness 0.32 to 0.33. Markings carry the rest: mane on 16, 26 and 35 of the neck sides' 66 texels.
- Update 1: a coat from a ramp the mob already uses for its dark parts costs no colours (winter has 11 against 16), but check what else sits on the same steps: the antlers use `boar_bristle` 4 and 5, the winter coat's main steps.
- Update 2: a grid search over (hip angle, shin fold, pivot offset) with `animate.penetration` on `geometry.cube_matrices` corners, keeping only fits with no new overlap and the shin resting on the ground, found the folded legs in 30 s; bound the result to the body's outline (hock z within the rump) or it picks legs that stick out. Move the hip forward as the hind leg folds: an 11-texel hip-to-hock column cannot fold upright under a 9-texel lying body. A 2-thick shin lying back needs its knee pivot a texel above the ground; the kneeling tip follows from that (17.6 degrees here). Dropping the body 2 deeper sinks the sleeping chin the same 2: refit the neck and head too, or `ground=True` lifts the whole mob and the belly floats again.

## Problems found

- A note records the form (`model:`) but not the coat selected on the page, and its `re-render` line does not select it ([red_deer-note-does-not-say-coat.md](red_deer-note-does-not-say-coat.md)).
- `preview --model` takes only a model name in the mob's folder, so options in `options/` cannot be rendered for a side-by-side check by the agent before offering them.
- Layers: the vocabulary's `clash` means the ibex's rear and strike, not the deer's locked antlers ([red_deer-clash-meaning-is-the-ibex.md](red_deer-clash-meaning-is-the-ibex.md)).
- Layers: `check` and `build` accept a gallop whose cycle starts with another foot than the walk's; nothing warns.
- Update 1: `update` reminds that an update starts in a new session but cannot tell; in a git worktree `git switch main` (the skill's step 1) is not possible while the main checkout has `main`, and `update` works from `origin/main` anyway, so the skill's step could say so.
- Update 1: marking a pull request ready right after a push starts two CI runs, and the draft one can cancel the real one (reported by the orchestrator; see the pull request's checks).
- Update 2: `measure --pose` reports feet and overlaps but not how far a part reaches beyond the body's outline at rest (a hock behind the rump); such a line would have caught note 35 before the reviewer did.
- Run re-time (#253): rebuilding unchanged main on Windows moves 16 keys each in `clash` and `sleep` (curves differ by 0.08 at most) and recompresses some form textures (no texel differs), so a run-only change shows up in other clips too.
