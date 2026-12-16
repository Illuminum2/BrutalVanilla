# Feedback: eurasian_lynx

This note covers the owner's pass of 3 December 2026 (a rework of the model, texture and
animations, and the variants turned into coats) and the pass of 6 December 2026 (the move to the
layered animations, run without the review page), not the contributor's first sessions, which
wrote no feedback note. Lines of the second pass begin with "6 Dec".

- Agent: Claude Code (Claude Opus 5.5), working for the owner
- Sessions: 2
- Rounds: animated 6 (size question, part-plan questions, blockout, standing idle, idle head turn, Ship); 6 Dec: none, no page

## What worked well

- Asking the size and the part plan as `--questions-file` questions with the numbers of the wolf,
  the badger and today's model in the text: the owner answered three questions in two minutes and
  the blockout needed no geometry note afterwards.
- `measure` on the neighbours' `.bbmodel` files from their branches (box lists via `git show`)
  gave the box counts to aim for (badger 21, beaver and marmot 12, ibex 28) without checking out
  other branches.
- `gait.walk`'s result names the problem directly: "front_leg_left and hind_leg_left overlap by up
  to 1.28 texels" led straight to setting the legs flush with the body's ends and a smaller swing.
- `ascii --cube head` showed which colours pushed the face to 8 (two darks of the eye and the
  broken-up ruff bars); folding them to one step each fixed the warning in one build.
- Coats: moving `[variants]` to `[coats]` and looping over `COATS` in `build()` was a small change;
  `check` dropped both variant warnings at once after the old `lynx_snow` and `lynx_spotted`
  models were removed.
- 6 Dec: `measure --pose` for every pose before timing: it found the sit's hind feet crossing the
  forelegs (1.21 texels) and the stretch's forefeet 1.48 below the ground before any clip was
  built. `check` caught the pounce's loop section starting inside the fade of its wiggle (4.7
  degrees on the tail) with the exact part and amount.
- 6 Dec: the merged ibex's `leap` (parabola, poses, lags) and the bison's `sleep` (one action, hurry
  stretch) were good starts; the lynx's poses differ but the structure carried over unchanged.

## What did not work

- `own_scale` (breathing) silently owns the position channel of every child, so a pose that moved a
  leg or the head failed with a message naming the leg, not `own_scale`
  ([eurasian_lynx-own-scale-blocks-child-positions.md](eurasian_lynx-own-scale-blocks-child-positions.md)).
- `notes --wait --timeout 9` is moved to the background by the agent shell after 3 minutes; the
  wait still listens, but the output only shows when it ends, so I polled the output file in a
  loop. A documented pattern for long waits in agent shells would help.
- The owner wrote "Ship" as a note while texture and animations were still unfinished, then deleted
  it; the brief's "a note saying ship is the owner's Ship" does not say what to do with work still
  planned at that moment. I finished the rework's own items (standing idle asked next, walk, texture
  warning, coats) before shipping on the later "Ship it".
- 6 Dec: the pounce had to give up `Timeline(planted=...)` to fly, and the crouch's leg angles had
  to be found by trying ([eurasian_lynx-planted-and-an-arc.md](eurasian_lynx-planted-and-an-arc.md)).
- 6 Dec: the seam's kink in `measure` reports a sine's curvature as a kink (50 degrees per second
  for the pounce's wiggle) ([eurasian_lynx-seam-kink-counts-curvature.md](eurasian_lynx-seam-kink-counts-curvature.md)).
- 6 Dec: the brief's "the leap alone" and the 4 December request's loop section on pounce pulled
  two ways ([eurasian_lynx-pounce-loop-and-the-leap-alone.md](eurasian_lynx-pounce-loop-and-the-leap-alone.md)).

## Tips and tricks

- For a blocky quadruped of wolf size: body 8x7x12, cube head 6x6x5 with a 4x3x2 muzzle, legs
  3x7x3 flush with the body's sides and ends; a cat walk with swing 20, roll 1.2, pitch 0.8, heave
  0.3, surge 0.25, sway 0.15 keeps every foot within 0.02 texel and the legs apart.
- A ruff or beard that hangs free reads well as one plane with every other texel of its bottom row
  cleared (`sheet.clear(where=... p.fy == p.fh - 1 ...)`): a ragged edge with no extra boxes.
- A coat's own small part (the snow coat's longer ruff) fits as a plane in a `coat_<coat>_<part>`
  group under the main part it extends; `preview` and `measure` leave it out by themselves.
- `joints` marks a leg's top edge moving deeper into the body (1.07 to 1.25 texels in the walk and
  stalk) as CHECK; it is inside the body and never shows, so read the point's coordinates before
  changing the model for it.
- 6 Dec: on one-box legs a sitting cat is the body turned about the front hips (33 degrees), the
  forelegs turned back by the same angle, the hind legs flat on the ground and slid back along the
  body by 1.5 texels so the hind feet stay behind the forepaws.
- 6 Dec: a stub tail's gesture is a single `twitch` of yaw, not the two-sided swish.
- 6 Dec: `heave` alone in a gallop; 0.3 sank a hind foot 0.16 texel on 7-texel legs, 0.25 kept
  every foot under 0.10.

## Problems found

- `joints --animation` flags "new penetration" over 1 texel even where the penetrating part moves
  deeper inside its parent and nothing can be seen (a column leg's top in the body during a walk);
  the CHECK could leave out penetrations whose point stays inside the parent's box.
- `preview --view three_quarter --model lynx.bbmodel:snow` printed "unchanged" for the same file the
  main model's view had written, so it is unclear whether the coat was rendered; `--model` is
  documented for `--camera` only.
- 6 Dec: a beard plane fixed to the head (the ruff) cannot fold away: with the head down to eat or
  the chin on the paws it goes 1.5 texels into the forelegs (`joints`). Making it a part of its
  own would let poses fold it; that is a model change this pass was not to make.

## Update 1: the run re-timed for #253

- The domestic cat (PR #300) and sand cat (PR #306) recipe did not carry over as it was: at duty
  0.22 the stride reader caught the wrong run on three legs and play.json got 0.115 blocks
  (`feedback/eurasian_lynx-short-duty-stride.md`). Duty 0.25 reads cleanly on all four legs.
- To try combinations fast, load build.py with `tools` and the mob folder on `sys.path`, set
  `BOUND`, `RUN` and `RUN_SWING` on the module, call `build()` and pass the result to
  `gait.read_stride` and `gait.contacts` (the gait table's keys `hind_left`, `fore_left` must be
  mapped to the part names `hind_leg_left`, `front_leg_left` for `contacts`).
- Swing 30 over 34: feet while down slide at most 0.10 texels instead of 0.13, and the stride
  1.845 blocks over 0.217 s gives 8.50 blocks/s (factor 3.1 -> 1.0). `joints` flags one run
  pose (front right leg 1.21 into the body) where the old run flagged two (1.14, 1.11).
- After Ship the left hind foot still sank 0.24 texel (main 0.10): the 0.25-texel heave at the new stride.
  Halving it to 0.12 gives 0.13 (0 would give 0.06 but a stiff body). Check `contacts` sink, not only
  `joints`, before the first hand-over. Once shipped, the page took a second `--ask` but no new Ship came;
  the fix rides on the already-ready PR.
- The contributor shipped at the first hand-over. Playing the run in the game at 8.5 blocks/s
  (4.6 bounds a second) is left for the owner's lab.
