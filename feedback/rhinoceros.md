# Feedback: rhinoceros

- Agent: Claude Code (Claude Opus 5.5)
- Sessions: 1 (long, with its context summarised once)
- Rounds: notes and questions per stage, roughly: concept 1, model 2, texture 3, animated 2; then the owner's two requests

## What worked well

- `gait.walk` with a gait table: walk, trot and run came out with slide at most 0.12 texel and no warnings, and it printed the card's stride lines ready to copy.
- `measure --animation` and the foot-height table caught feet sinking up to 3.4 texels while the rhino lay down, which no picture showed clearly.
- The owner's request said which rename, split and addition was wanted, and `check` then listed the gaps after `git merge origin/main`, so the list to work through was short.
- Questions on the page with two options (the hide colour, the grey ramp) got an answer in one round.

## What did not work

- `joints --animation` on a 62-box model: `idle` and `charge` did not finish in 280 s, and `sleep`, `wake_up` and `wallow` did not finish in 560 s with seven running at once ([problem file](rhinoceros-joints-slow-on-many-boxes.md)). Those three are not joint-checked.
- `build` takes about 75 s with twelve animations and runs again for the form, so each small change costs minutes.
- Wikimedia Commons answered 429 to the reference downloads ([problem file](rhinoceros-refs-no-retry-on-429.md)).
- The vocabulary and forms changed on `main` after this mob was shipped, so the woolly and muddy variants were built and then dropped.
- I offered the contributor to merge the pull request when they asked, although AGENTS.md forbids it. I read the rule again when I continued the mob and told them the owner merges it.

## Tips and tricks

- Lying down and getting up: fold the legs with a short upward tuck (a sin² bump on the leg's position) during each transition, or the feet sink. The same tuck table, scaled in time, served the wallow, falling asleep and waking up.
- Make the sleep pose the end of `fall_asleep` and the start of `wake_up` as one named pose in `POSES`, and measure it on its own (`measure --pose`) for the chin's height.
- A looser fit, `Timeline(anim, tolerance={"rotation": 1.5, "position": 0.12})`, for fast or one-off motion cuts the build time and is not visible.
- Do `git merge origin/main` and `check` before the variants step, not only at the start of a session.

## Problems found

- `joints` and `build` scale badly with many boxes and long animations (above).
- `preview --model` renders of two models with the same camera write to the same file name, so the second one silently replaces the first.
- `measure --animation trot` and `run` do not print the foot contacts although the card has their `[trot]` and `[run]` tables; only `walk` is recognised.
