# Feedback: musk_ox

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1, model 0, texture 1, animated 0, variants 0

## What worked well

- Starting from the bison's `build.py` and `texture.py` (closest mob in rig and build) gave the walk,
  gallop, sleep, warn and attack structure at once; `measure --animation` confirmed the feet on the
  first try.
- `joints --animation` found the head pivot problem (skull swinging into the forelegs) before the
  reviewer saw anything.
- `measure --animation <name>` printing the loop section's seam made the warn seam fix obvious.

Update 1: the issue's selector check and `behaviour_check.py speeds` gave the target in numbers (run 1.90 -> 9.13 blocks/s); `gait.walk` kept the feet planted at swing 34 and duty 0.28 on the first build, and the otter's update (#279) showed the way.

## What did not work

- The idea file was missing for an owner's issue, so `claim` could not work until the Action was
  re-run ([musk_ox-idea-action-missed-issue](musk_ox-idea-action-missed-issue.md)).
- A new coat in `style/variants.toml` and clip notes in `docs/mobs/clips/` conflict with AGENTS.md's rule
  against writing outside the mob's folder
  ([musk_ox-new-coat-outside-mob-folder](musk_ox-new-coat-outside-mob-folder.md)); the clip notes
  went into [musk_ox-clip-notes](musk_ox-clip-notes.md), as the ibex did.
- `joints` treats cubes that only touch along an edge at rest (the skull's lower back edge and the
  forelegs' tops) as a joint and reports gaps there that are no joint at all.
- `preview --camera` writes the same file name for every `--model`, so renders of several forms
  overwrite each other.

Update 1: nothing blocked. Rebuilding the old `build.py` from `git show HEAD:` and diffing `joints --animation run` showed that every CHECK line was there before the change; only a new beard-foreleg brush (0.53 texel) came from the longer swing.

## Tips and tricks

- Put the head's pivot on the skull's lower back edge, inside the chest, for a low-headed grazer;
  give the neck filler the same pivot and nearly the head's angle.
- Read heights for the texture rules from the sheet (chest top, skirt bottom, skull front) instead of
  constants, so one painter fits every form.
- Hair planes along the sides must flare out in any lying or kneeling pose, or they sink into the
  ground.

Update 1: for a gallop, the cadence at the plan's speed is plan / stride, so the swing sets it and the clip length only sets the natural speed; tie the formula periods to a `RUN` constant so the head, beard and skirts follow a new length.

## Problems found

- `leg()` in an early draft had the bull's belly height (7) hard-coded in the leg inset; a form with
  another belly height would have floated or sunk. Worth a note in building.md: inset by the body's
  belly height.
- Many `joints` CHECK lines for a leg inside the body (new penetration over 1 texel, all inside the
  chest or rump) are invisible; telling hidden points from visible ones would save sorting them.

Update 1: `notes --wait` returns at once for notes accepted in the original mob's review, and `joints --animation` still flags the same head/boss and horn/chest edge contacts as joints.
