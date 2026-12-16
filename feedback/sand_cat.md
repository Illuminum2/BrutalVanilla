# Feedback: sand_cat

- Agent: Claude Code, Claude Opus 5.5 (a subagent driven by the owner's orchestrating session)
- Sessions: 1
- Rounds: concept 1, model 0, texture 7, animated 2 (plus the young form, no notes)

## What worked well

- Starting from the domestic cat's `build.py` (branch `mob/domestic_cat`, read with `git show`):
  its single `SIZES` table and poses keyed from the form's own hips and waist (`poses()`,
  `scale_of()`) meant the sand cat's body was a change of numbers, and the kitten form built and
  walked cleanly the first time (feet slide 0.02 to 0.03 texel) with no animation code touched.
- `measure --animation walk|run` and `joints --animation` gave the numbers for every hand-over;
  `measure --animation listen` caught nothing because the seam was right, but it said so in one
  line, which is what an answer needs.
- `notes --questions-file` for the three concept decisions at once (size, extra animations,
  forms) settled the concept in one round.
- `--question` for the one real objection (ear tufts, which sand cats do not have): the
  contributor answered with a compromise (1x1 instead of the lynx's 1x2), which a plain note
  would not have produced.
- `ascii --stats` and `ascii --cube skull --face north` checked the face and the colour count
  without a picture each time.
- Update 1: the domestic cat's update for #253 (PR #300) was a near-exact recipe: the same table with duty 0.22 and `RUN_SWING = 34` gave stride 1.36 blocks on the first build, and the cycle followed as stride / plan speed (0.186 s). `behaviour_check.py speeds` went from 2.15 to 7.30 blocks/s (factor 3.4 -> 1.0); the contributor shipped at the first hand-over.

## What did not work

- Commons rate-limited `refs --add` after five downloads with a misleading message
  ([sand_cat-refs-batch-429.md](sand_cat-refs-batch-429.md)).
- The agent shell moved a `notes --wait` loop to the background after 180 s, so the page
  briefly showed the agent "working" while it waited; one `--wait` per command (90 s) is the
  safe unit. The guide says agent shells stop at two minutes; it could say plainly to run
  exactly one wait per command.
- The texture took seven rounds, four of them on colour (more orange twice, the leg bars, the
  ears). A reference photo from the contributor at the start of the stage would have saved two:
  the first ramp was built from the Commons photos, which are paler and greyer than the photo
  the contributor had in mind.
- The domestic cat is not merged, so this branch copies its vocabulary entry `groom` and its
  approach; the owner must resolve that overlap at merge. Clip notes for the clips copied from it
  (walk, stalk, pounce, groom, eat_ground, run, sleep) were not extended here, since the cat's
  branch adds or changes the same files.
- Update 1: `measure --animation run` again read the right hind foot as down at 0.55 (the fore foot's touchdown) at duty 0.22 and printed a false slide of 4.43 texels, the problem the domestic cat's update filed (`feedback/domestic_cat-measure-misreads-short-duty.md`, PR #300). Rebuilding main's build.py with today's tools also changes the textures' bytes and a few listen, sleep and groom keys, so the bbmodel diff is not only the update's change; rebuilding main's script into the same file showed only `run` differs from that.

## Tips and tricks

- To derive a cat from the domestic cat: change `SIZES`, the tail's rest angles and the tail
  carriage poses (the domestic cat's rest tail is a J held up in the walk; the sand cat's hangs
  low, so `TAIL_UP` went and `TAIL_LOW` became the walk's carriage). Every pose built with
  `about=` the form's hips and offsets times `k` carried over.
- Ears tipped outwards about their bottom inner edge (`rotation=(0, 0, -25)` on the right ear,
  pivot at its inner bottom corner, the box reaching 1 past the skull's side) give "large ears
  set low and wide" with one box each: the outer corner of the base comes down beside the skull.
- An ear tipped like that has its highest point at the top inner corner, not the outer one: a
  marking meant for the ear tip goes there.
- Box-UV features on a cube that sinks into another (the ear's bottom row) must use `..` for the
  hidden texels, or `sheet.warnings` stops the build: print the face with `ascii` first.
- A listening pose reads as listening when the cat crouches and the ears and then the head turn
  to each side; nose to the ground reads as sniffing (docs/mobs/clips/listen.md).
- A reviewer note whose sketch places a part (here 1x1 tufts) is easiest to place with the
  sketch's cube coordinates: they are `attach` positions in `build.py` terms.
- Update 1: to check a short-duty gallop's feet, load build.py with its folder on `sys.path` (it imports texture), call `build(form)`, and pass the model with the real table to `gait.contacts(m, 'run', table, stride)`; for `joints.report` pass `m.read()`, not the builder model. The kitten's stride (0.99 blocks) comes from `gait.read_stride` over the three legs `measure` reads right.

## Problems found

- `preview --camera` cannot take a negative yaw without `=` and fails with "not enough values to
  unpack" when given three values (`35,20,2`); the zoom is a separate `--zoom`. The usage line
  says `YAW,PITCH` but the error message does not (already in
  `alpine_ibex-camera-negative-yaw.md` for the negative case).
- `docs/mobs/clips/alert.md` says not to key a head turn because the game turns the head to a
  noise; a listening scan to both sides is a reasonable exception, but the guide has no word on
  when a scan is fine. Recorded in `listen.md`.
- Update 1: no CHECK in `joints` for the run in either form; feet while down slide at most 0.08 texels (kitten 0.10) and sink at most 0.05. Playing the run in the game at 7.3 blocks/s (5.4 bounds a second) is left for the owner's lab.
