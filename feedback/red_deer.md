# Feedback: red_deer

This note covers the owner's pass of 3-4 Dec 2026 only (the blocky rework, the renames, forms and
coat); the first author shipped the mob without a feedback note.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (interrupted once by an API rate limit)
- Rounds: one plan question set, then 12 notes on the animated tab (body 5, antlers 2, mane 4, ship 1), four side-by-side choices

## What worked well

- Planning on the page first (`notes --questions-file`): the plan with the current boxes by part, the new part list and three choices (legs, mane, chest colour) was answered in two minutes and built as planned.
- `joints` after every geometry change found contacts the eye misses (the jaw and muzzle touching the neck at rest); a pivot sweep in a throwaway script found where the neck's base stays in the chest. The flush neck/skull sides and the neck base showing in the graze were found by the owner first, not by a check.
- `--options` for the antlers (flat vs 3D) gave a clear answer in one round.
- `measure --animation walk` showed at once that the leg columns kept the stride (slide 0.04, sink 0.03) through every change.

## What did not work

- Four rounds on "the dark part of the neck" went to the main coat's chest paint while the owner looked at the highland coat's mane box; nothing in the notes said a coat was selected ([red_deer-note-does-not-say-coat.md](red_deer-note-does-not-say-coat.md)).
- `joints` on the whole model takes over two minutes with 26 groups; with the shell's 120 s limit it went to the background twice and had to be polled.
- A neck the same width as the skull (both 6) flickered in the game; the plan did not catch it because the style guide speaks of flush faces only for legs and body.

## Tips and tricks

- A leaning neck should turn about the middle of its base, not its front edge: with the pivot at the front, a 6-deep base swings 2.4 texels out through the withers when grazing. A 20-line script over pivot (y, z), base height and depth, checking the base corners inside the chest for every angle from alert to graze, found the fit (pivot z -7, base y 16) in one go.
- Keep the neck narrower than the skull (4 under 6), so their sides never share a plane, and put the head far enough back that the skull's back covers the neck's top-back edge (here the head moved 3 back, the skull 7 deep).
- Antlers in 3D: one 1x1 column per segment, each in a part of its own with the box corner as its pivot; lower beam out 40 degrees, upper beam back in 22 (a lyre from the front), tines pitched forward 60-75 and yawed 15-30 in. 7 boxes a side read as a red deer's.
- Paint antlers brown-grey with pale tips by "share along the segment" (`fy / fh` on the sides, up = tip): it stays right whatever angle the segment has.
- Texels hidden at rest (`p.hidden`) show only when a part moves away: paint them as what should show then (the chest front under the neck as coat, not mane).

## Problems found

- A note records the form (`model:`) but not the coat selected on the page, and its `re-render` line does not select it ([red_deer-note-does-not-say-coat.md](red_deer-note-does-not-say-coat.md)).
- `preview --model` takes only a model name in the mob's folder, so options in `options/` cannot be rendered for a side-by-side check by the agent before offering them.
