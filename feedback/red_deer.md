# Feedback: red_deer

This note covers the owner's pass of 3-4 Dec 2026 (the blocky rework, the renames, forms and
coat) and the move to the layered animation system of 6 Dec 2026 (lines marked "Layers:"); the first
author shipped the mob without a feedback note.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (interrupted once by an API rate limit)
- Rounds: one plan question set, then 12 notes on the animated tab (body 5, antlers 2, mane 4, ship 1), four side-by-side choices
- Layers (6 Dec): one session run without a reviewer on the page (no notes, no questions); checked with `measure`, `joints`, `check` and `preview` only

## What worked well

- Planning on the page first (`notes --questions-file`): the plan with the current boxes by part, the new part list and three choices (legs, mane, chest colour) was answered in two minutes and built as planned.
- `joints` after every geometry change found contacts the eye misses (the jaw and muzzle touching the neck at rest); a pivot sweep in a throwaway script found where the neck's base stays in the chest. The flush neck/skull sides and the neck base showing in the graze were found by the owner first, not by a check.
- `--options` for the antlers (flat vs 3D) gave a clear answer in one round.
- `measure --animation walk` showed at once that the leg columns kept the stride (slide 0.04, sink 0.03) through every change.
- Layers: starting from the bison's `sleep`, `lie_down` and `get_up` and the ibex's folded-leg poses gave a deer sleep in a few rounds of `measure --pose`; the bison's order (front down first, hind end up first) is the deer's too.
- Layers: `measure --animation <name>` printing the loop section's seam (jump and kink) made each loop section a number to fix, not a picture to judge; `check` refused the sleep's open loop (0.27 degree) before anything else did.
- Layers: `measure`'s "down at" column showed the old gallop starting with the right hind foot, the one thing no check catches.

## What did not work

- Four rounds on "the dark part of the neck" went to the main coat's chest paint while the owner looked at the highland coat's mane box; nothing in the notes said a coat was selected ([red_deer-note-does-not-say-coat.md](red_deer-note-does-not-say-coat.md)).
- `joints` on the whole model takes over two minutes with 26 groups; with the shell's 120 s limit it went to the background twice and had to be polled.
- A neck the same width as the skull (both 6) flickered in the game; the plan did not catch it because the style guide speaks of flush faces only for legs and body.
- Layers: `joints` flags parts that only touch at rest (neck and forelegs, the old stag's ears and antlers) as joints, and needs the form copied over the main model to run on it; most of the time on `joints` went into ruling those out by hand ([red_deer-joints-flags-parts-that-only-touch.md](red_deer-joints-flags-parts-that-only-touch.md)).
- Layers: a loop section ending on the pose a repeated move returns to kinked 20 to 36 degrees per second; the guide's "where everything has arrived" led there ([red_deer-seam-at-a-turning-point.md](red_deer-seam-at-a-turning-point.md)).
- Layers: `measure --pose` showed a planted pose's feet 1.5 texels in the ground ([red_deer-measure-pose-ignores-planted.md](red_deer-measure-pose-ignores-planted.md)).

## Tips and tricks

- A leaning neck should turn about the middle of its base, not its front edge: with the pivot at the front, a 6-deep base swings 2.4 texels out through the withers when grazing. A 20-line script over pivot (y, z), base height and depth, checking the base corners inside the chest for every angle from alert to graze, found the fit (pivot z -7, base y 16) in one go.
- Keep the neck narrower than the skull (4 under 6), so their sides never share a plane, and put the head far enough back that the skull's back covers the neck's top-back edge (here the head moved 3 back, the skull 7 deep).
- Antlers in 3D: one 1x1 column per segment, each in a part of its own with the box corner as its pivot; lower beam out 40 degrees, upper beam back in 22 (a lyre from the front), tines pitched forward 60-75 and yawed 15-30 in. 7 boxes a side read as a red deer's.
- Paint antlers brown-grey with pale tips by "share along the segment" (`fy / fh` on the sides, up = tip): it stays right whatever angle the segment has.
- Texels hidden at rest (`p.hidden`) show only when a part moves away: paint them as what should show then (the chest front under the neck as coat, not mane).
- Layers: a position offset in a pose is in the parent's rotated frame. To lower a head on a neck turned -115 degrees, move it along `(0, cos, -sin)` of that angle: `pos(0, 0.43, -0.94)` is 1 texel straight down.
- Layers: on a long-legged mob, kneel with the body pitched about the hind hips and the forelegs only about -36 degrees (the leg slopes back to the ground), not the bison's -80; lying, put the folded forelegs under the chest and the hind legs outside them along the belly, and move them apart already while the hocks bend.
- Layers: a throwaway script printing each part's lowest point over a clip (from `geometry.posed_quads`) answered the old stag's antler clearance (5.3 texels) without a picture.

## Problems found

- A note records the form (`model:`) but not the coat selected on the page, and its `re-render` line does not select it ([red_deer-note-does-not-say-coat.md](red_deer-note-does-not-say-coat.md)).
- `preview --model` takes only a model name in the mob's folder, so options in `options/` cannot be rendered for a side-by-side check by the agent before offering them.
- Layers: the vocabulary's `clash` means the ibex's rear and strike, not the deer's locked antlers ([red_deer-clash-meaning-is-the-ibex.md](red_deer-clash-meaning-is-the-ibex.md)).
- Layers: `check` and `build` accept a gallop whose cycle starts with another foot than the walk's; nothing warns.
