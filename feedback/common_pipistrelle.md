# Feedback: common_pipistrelle

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (update 1: 1)
- Rounds: concept 0, model 1, texture 0, animated 1 (a question); update 1: 0 notes

## What worked well

- `claim` doing the branch, draft pull request and issue label in one step, and `next` naming the free ideas.
- `measure` and `joints` caught both real problems before the contributor saw them: the hanging pose 0.6 texel below the ground (`measure --pose hang`), and a braking wing 1.5 texels into the torso (`joints --animation land`, CHECK).
- `rot(..., about=HIP)` made the head-down hang about the feet simple: body and root-level feet turned about one point, blends kept it in place.
- `notes --question` with options settled the hanging problem in one round.

Update 1: `behaviour_check.py speeds` named the target in one number (walk 0.04 against 0.17 blocks/s), and the rebuild changed only the walk; the contributor shipped it after one look, no notes.

Update 2: the badger and marmot already had the blink pattern (a `blink` flag in `paint` and a second `add_texture`), so the missing `_blink` texture took three lines; the rebuild changed two texels, the eyes, and left the open texture byte for byte.

## What did not work

- The approved concept could not be built: hanging from `land`/`sleep`/`take_off` breaks the rest-pose rule for actions, which I only found when `check` refused the clips ([common_pipistrelle-hanging-roost.md](common_pipistrelle-hanging-roost.md)). The concept skill could say that actions start and end at rest unless the vocabulary's `from`/`to` say otherwise, so it is caught in the concept.
- `gait.walk` refuses legs with a rest rotation, so a bat's folded wings (rolled down to the ground as forelimbs) could not be keyed as fore legs; I keyed the wrists by hand with a formula and only the feet get slide figures.
- No clip notes existed for `fly`, `take_off`, `land` or `walk`; I wrote drafts for the first three and `roost`.

Update 1: the folded wings' wrists had slid the whole stance since the mob was made (0.51 texel), unseen, because `measure` checks only parts named leg and the wrists were keyed by a pitch that only twists a folded wing ([common_pipistrelle-wrist-contacts.md](common_pipistrelle-wrist-contacts.md)). Finding it took a scratch script over `gait.contacts`.

Update 2: the issue (#348) was opened with the `mob` label, so the bot asked for a mob id and idea file that an update of a merged mob does not need; it sat blocked on that.

## Tips and tricks

- A flying mob that rests on the ground: build it level, fold the wings down by a roll at rest (pivot at the torso's side, 10 degrees out so the plane does not lie flush on the flank) and spread them with an offset of the same angle.
- With legs at the model's root (as the eagle's), give them the same `about` point and the same lift as the body in every pose that turns the whole bat.
- A plane wing whose shoulder pivot is below the torso's top edge cuts the torso when raised much past level; keep braking poses to about 60 degrees above the fold.
- `Timeline` lags must arrive inside the clip: end the last pose a lag earlier than the clip's length.

Update 1: `gait.walk(..., stride=speed * cycle)` hits a plan speed exactly; pick the cycle first (here 0.5 s so the 1-texel feet swing under 30 degrees). A hand-keyed contact that is not a leg (a folded wing) can be moved with the stride by a position offset over the stance, 0.75 x stride x 16 texels in all for duty 0.75; follow its real contact point with `gait.contacts`, not the lowest corner, which jumps between the ends of a long edge.

Update 2: to prove a texture-only change, decode the textures from the old and new `.bbmodel` and diff them texel by texel; the list of changed texels is the whole review.

## Problems found

- The pipistrelle's idea asks for a sleep, land and take_off from a ceiling that the rest-pose rule does not allow (see the problem file); the bird rig still wants `sleep`, which a bat now covers with `roost`.
- The rig wants an eating clip, but none of the four fits a bat that eats insects on the wing; the warning stays.

Update 1: `joints` flags a 0.51 texel gap between skull and wing in the new walk (CHECK over 0.5), though at rest the two only touch along an edge (contact 0), so it is no joint; a pair with no contact area at rest could be left out of the gap check.

Update 2: `check` still warns that the bird rig wants `sleep` and an eating animation; out of scope for the blink, a separate update.
