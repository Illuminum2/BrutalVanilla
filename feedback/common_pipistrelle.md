# Feedback: common_pipistrelle

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, model 1, texture 0, animated 1 (a question)

## What worked well

- `claim` doing the branch, draft pull request and issue label in one step, and `next` naming the free ideas.
- `measure` and `joints` caught both real problems before the contributor saw them: the hanging pose 0.6 texel below the ground (`measure --pose hang`), and a braking wing 1.5 texels into the torso (`joints --animation land`, CHECK).
- `rot(..., about=HIP)` made the head-down hang about the feet simple: body and root-level feet turned about one point, blends kept it in place.
- `notes --question` with options settled the hanging problem in one round.

## What did not work

- The approved concept could not be built: hanging from `land`/`sleep`/`take_off` breaks the rest-pose rule for actions, which I only found when `check` refused the clips ([common_pipistrelle-hanging-roost.md](common_pipistrelle-hanging-roost.md)). The concept skill could say that actions start and end at rest unless the vocabulary's `from`/`to` say otherwise, so it is caught in the concept.
- `gait.walk` refuses legs with a rest rotation, so a bat's folded wings (rolled down to the ground as forelimbs) could not be keyed as fore legs; I keyed the wrists by hand with a formula and only the feet get slide figures.
- No clip notes existed for `fly`, `take_off`, `land` or `walk`; I wrote drafts for the first three and `roost`.

## Tips and tricks

- A flying mob that rests on the ground: build it level, fold the wings down by a roll at rest (pivot at the torso's side, 10 degrees out so the plane does not lie flush on the flank) and spread them with an offset of the same angle.
- With legs at the model's root (as the eagle's), give them the same `about` point and the same lift as the body in every pose that turns the whole bat.
- A plane wing whose shoulder pivot is below the torso's top edge cuts the torso when raised much past level; keep braking poses to about 60 degrees above the fold.
- `Timeline` lags must arrive inside the clip: end the last pose a lag earlier than the clip's length.

## Problems found

- The pipistrelle's idea asks for a sleep, land and take_off from a ceiling that the rest-pose rule does not allow (see the problem file); the bird rig still wants `sleep`, which a bat now covers with `roost`.
- The rig wants an eating clip, but none of the four fits a bat that eats insects on the wing; the warning stays.
