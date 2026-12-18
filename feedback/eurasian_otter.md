# Feedback: eurasian_otter

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (in a separate git worktree, `../BrutalVanilla-next`, while another mob was in work in the main checkout)
- Rounds: concept 1 (two questions on the page), model 0, texture 1, animated 0 (variants 0)

## What worked well

- #253 swim: hind feet 25 -> 41 degrees either way and one stroke in 1.0 -> 0.2 s took the paddle from 0.33 to 2.59 blocks/s (plan 2.6); body and tail now wave over two strokes (0.4 s loop). The contributor took it at the first look.
- Gait update: swing 32 -> 37 and cycle 0.45 -> 0.385 s took the run from 1.94 to 2.61 blocks/s (#253, plan 2.6); stride 0.87 -> 1.0 block; slide 0.06, sink 0.05 texel at most in both forms; footfall order and body motion unchanged.
- `claim` did everything at once: branch, idea moved, card, draft pull request, issue assigned and labelled.
- `notes --questions-file` put both concept questions (the slide for later, the cub) up at once; one answer
  round settled them.
- `joints <id> --animation sleep` found the one real fault before the contributor saw it: the curled head,
  yawed 60 degrees, sank 1.8 texels into the torso. The point and time it printed led straight to the pose.
- `measure --animation lookout` printed a 157 deg/s seam kink on the head; the cause (the first look starting
  at the loop's start) was obvious from that number alone.
- The marmot's `look()` and its lookout clip note, and the badger's and marmot's sleep, were close enough to
  start from; the clip notes saved the most time in the animation stage.
- `git diff --stat <id>.bbmodel` after the form change caught that the main model had moved a texel (my
  precedence slip, below); the project lesson about checking "unchanged" after a form change paid off.

Update 1: the issue's selector check and `behaviour_check.py speeds` made the target clear in numbers (walk 0.17 -> 0.35, run 1.40 -> 1.94 blocks/s), and `gait.walk` kept the feet planted at the new strides with no hand work.

## What did not work

- `next` said "no unclaimed ideas" while eleven owner issues were `status: free` without idea files
  ([eurasian_otter-idea-files-missing](eurasian_otter-idea-files-missing.md)). Re-labelling one issue fixed it.
- The contributor approved every stage within a minute or two of the hand-over, with one texture note in all.
  The page cannot tell a careful look from a quick click; the owner's review of this pull request is the
  first close look at the animations in the game.
- `joints` has no `--model`, so the cub's far poses were checked only with `measure --model ... --pose`
  (already noted in `alpine_ibex-joints-no-variants.md`).

Update 1: nothing blocked; the first try at a shorter duty (0.22/0.20 with swing 32) broke the contact reading (`measure` found the right hind foot down at 0.51 and the play data read a stride of 0.08 blocks), with no warning from `gait.walk`, whose own table looked fine.

## Tips and tricks

- #253 swim: a swim has no stride in `play.json` (the vocabulary gives `swim` no `by_distance`), so `speeds` keeps showing `-`; `gait.read_stride(model, 'animation.<id>.swim', driving_legs) / length` gives the paddle speed, the backward speed of the foot's lowest corner during the power stroke.
- Do not pipe `review <id>` through `grep` (e.g. to drop a warning): the output is block-buffered and the
  address line does not appear; `ss -ltnp | grep python` finds the port.
- In a worktree without its own `.venv`, run the main checkout's `.venv/bin/python` from the worktree's root;
  it prints a harmless `sys.prefix` RuntimeWarning on every command.
- A long head curled round to the flank in `sleep` needs a sideways `pos` with the yaw (`rot(-10, 60, 0) +
  pos(-2.25, 0, 0)` here), and the waking pose too.
- For a form with a shorter torso, write the poses that turn about a body point as a function of the torso's
  end and the hind hips (`poses(back, hip)` in `build.py`), so the seat of the lookout and the stretch's pivot
  follow the form; `POSES = poses()` keeps the main model's for `preview --pose`.
- Centre an odd-length torso with `-((n + 1) // 2)`, not `-(n + 1) // 2`: the second floors to one texel more.

Update 1: to move a gait's natural speed, change swing and duty (stride) together with the cycle length, and rebuild in a loop that prints `stride / length` from the play data next to `measure`'s contact table; the issue's selector check then runs in a second. Tie the walk's formula periods to a `WALK` constant so the head and tail follow a new cycle length.

## Problems found

- #253 swim: the faster, wider paddle pushes the hind legs a little deeper into the body (0.57 -> 0.71 texel) and tail (0.44 -> 0.68) at the stroke's ends; no new `joints` CHECK.
- The `idea from issue` Action left #103 to #114 without idea files although it ran for them (cancelled and
  successful runs, nothing on `main`): see the problem file above.
- `joints` cannot check a form or coat model (`--model` is missing), as the ibex noted.

Update 1: a bound with very short duties can be keyed cleanly yet read wrongly by the contact detection (see above); `gait.walk` could warn when its own touchdowns differ from what `read_stride` finds.
