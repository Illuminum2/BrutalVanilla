# Feedback: plains_zebra

- Agent: Buffy (Codebuff), DeepSeek V4.1 Flash Fast
- Sessions: 2 (the first one was started on a stale checkout of the old
  layout and was thrown away; the mob itself took one)
- Rounds: concept 1, model 6, texture 5, animation 0 (two `--ask`
  messages, no notes), variants 0 (Ship straight away)

## What worked well

- Gait update (#253): duty 0.3 -> 0.25, swing 26 -> 30 and cycle 0.6 -> 0.4 s took the run from 4.37 to 9.0 blocks/s (plan 9); stride 2.62 -> 3.6 blocks, 2.5 strides a second; body motion unchanged.
- `measure --animation <name>` prints slide, sink, hover and socket
  travel per leg next to the gait warnings, so the walk was fixed in two
  numbers-sized steps (swing 20 -> 24 took the stride from 0.84 to 1.17
  blocks per cycle; giving each leg 1 texel of its box inside the body
  removed the "leaves its socket" warning).
- The seam report of `measure --animation` (jump, kink and the part it is
  on) closed the `sleep` loop in two tries: the jump was the
  `ear_right` lag still arriving at the loop's start, so the loop start
  moved 1.8 -> 2.0 s.
- `check` naming the stale preview ("is out of date. Run: python
  tools/assets.py preview") saved the CI run.
- `measure --pose` printing "through each other ... 2 texels deeper than
  at rest" made the graze pose honest: the first neck at -112 degrees put
  the muzzle between the forelegs, and three candidates (g1..g8) found
  -85 degrees plus 5 texels forward, no overlap, in a few minutes. That
  is the fastest way to fit a pose to a short neck: build two or three
  candidate poses, measure them, look at one render of the winner.
- The `[play]` loop sections in the card are checked against the clips
  (`check` refuses a loop that does not close), so the card and the
  actions cannot drift apart.
- Update 1: `notes --render` drew note 13 from the reviewer's own camera,
  and `measure --pose` compared eleven candidate graze poses in minutes:
  it named the pose that kept the neck out of the front legs.

## What did not work

- The animation skill asks for a clip note per animation in
  `docs/mobs/clips/`, while `AGENTS.md` forbids writing outside the
  mob's folder: a contradiction, not written
  (`plains_zebra-clip-notes-outside-the-mob.md`).
- `notes --withdraw` sounded like "take back my last message" and is
  about the approval; with Ship spent there is no way to correct a typo
  in an `--ask` (`plains_zebra-withdraw-is-the-approval.md`).
- The card's `[animations]` text was written in the concept stage and
  described a `run` with "a stop and a look back"; the game plays `run`
  as a loop, so a stop cannot live in it. The text had to be changed in
  the animation stage, after the concept was approved
  (`plains_zebra-play-with-key.md` is the other card-key problem).
- `preview --camera` writes every render of one model to the same
  `preview/work/camera_<yaw>_<pitch>_<zoom>.png`, so rendering the foal
  and then a coat of the main model silently overwrote the first image;
  two different `--size` values were the way around it.
- `notes --ask` with a long message: no preview, no edit, and the page
  keeps every message, so a typo costs a second message.
- Update 1: the first clear ring round the eyes left its corners striped.
  A stripe meeting the eye at a corner still read as one dark patch in the
  game's shading, so the corners had to be cleared as well.
- Update 1: a message sent with `--ask` still cannot be corrected, only
  followed by another; one wrong sentence about the waking needed that.

## Tips and tricks

- Gait update (#253): the stride does not depend on the cycle (it is the stance sweep over the duty), so set duty and swing first, build once, then set the cycle to stride / plan speed.
- The young form of a striped animal is mostly a proportion change, not a
  colour change: the foal here is a barrel of 20 instead of 22 texels and
  a head of 14 instead of 12 on the same legs (head/body 0.48 against
  0.39, legs/barrel 0.65 against 0.59), which reads as longer legs and a
  bigger head without touching a pivot.
- A short-necked grazer cannot reach the grass with a rotation alone: a
  `pos()` on the neck (5 texels forward, 2 down, plus -85 degrees) puts
  the muzzle at 3 texels above the ground in front of the forelegs
  instead of between them.
- Rested hind hoof in a doze: `rot(-7)` on the hind leg keeps the hoof on
  the ground (0.02 texels into it) and lifts the heel; `pos(0, -0.5, 0)`
  on top of that puts it half a texel below the ground, so rotate, do not
  lower.
- Time the actions' loop sections to whole periods of every formula in
  the hold (`sleep`: two 4 s breaths, so 8 s), otherwise the seam reports
  the phase difference as a jump.
- Read `measure --animation` for a *pose* the same way as for a clip: the
  "at joints" list (chest-skull 2.9 texels deeper at rest) is normal for
  a big neck turn and does not need fixing; "through each other" does.
- Update 1: the tip above about a `pos()` of 5 texels on the neck has a
  price: it pulls the neck's hidden base out of the chest, 13 texels of
  neck instead of 7 at rest, and reads as a far longer neck. Slide it only
  as far as the front legs need (2.5 here) and turn it further.
- Update 1: an animal that sleeps standing needs a `hurry` stretch too. The
  stretch is the head coming up alone, at least 0.6 s, not the whole way
  out with its shake.

## Problems found

- `notes --withdraw` message and help text, see the problem file.
- The clip-note requirement contradicts the never list, see the problem
  file.
- `docs/mobs/clips/` has no `walk.md`, though the walk is the one clip
  every quadruped has; its numbers are only in
  `docs/mobs/animating.md`.
- The `--pose` preview accepts only `--view`, not `--camera`, so a pose
  cannot be checked from an angle (the graze pose had to be judged from
  the side where the forelegs hide it).
- Update 1: `review/de.json` is not committed, so an update of a merged mob
  starts with every text untranslated (31 here) as soon as the page is
  opened in German.
- Update 1: the foal's graze still puts its muzzle 0.9 texels into the
  ground (1.5 before); `measure --pose` says so but `check` does not.
