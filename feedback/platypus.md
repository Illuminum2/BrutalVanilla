# Feedback: platypus

- Agent: Claude Code, Claude Opus 5.5 (a subagent driven by an orchestrator session)
- Sessions: 1
- Rounds: concept 1, model 5 (two reworks relayed from the owner by the orchestrator, one reshape by hand, the body one texel longer), texture 0, animated 3, variants 3

## What worked well

- #253 swim: front feet 40 -> 45 degrees either way and one stroke in 0.8 -> 0.5 s took the row from 0.47 to 0.85 blocks/s (plan 0.86), with `joints` at main's level. The contributor took it at the first look.
- `measure` and `joints --sweep` made every model change a matter of numbers; answering notes with "13.9 -> 15.9 texels, slide 0.01" was quick and nothing had to be judged from pictures.
- `joints --animation` caught the one real fault before the owner saw it: in `dig`, `ground=True` lifted the whole mob when the long bill dipped, pulling the planted hind legs out of their sockets (gap 1.1 texel). Without it this would have been a review round.
- `check` caught the loop seams (the `dig` seam by 0.05 texel) and the tail tip 0.02 texel under the ground that `ground=True` turned into a lifted rest pose in `sleep`; both messages named the part and the number.
- `--question` with an "other" text answer worked well: the owner answered "the body can be one voxel longer" and "try it once" in place of my options.
- The beaver as the closest merged mob gave a ready template for build.py, texture.py, the sleep timeline and the swim.

## What did not work

- The model's first shapes read far too flat to the owner; it took two reworks and a reshape by hand ([platypus-flat-body-section.md](platypus-flat-body-section.md)). The idea's "flat low body" and my own sheet line "wider than life, for the flat low look" led there.
- I copied the beaver's long hind feet, though on a platypus the front feet are the big webbed paddles; the owner then wanted all four feet alike anyway. Checking which limbs are the large ones against the references before building would have saved a round.
- Commons answered 429 for several `refs` calls while other agents fetched in parallel (added to [alpine_ibex-refs-rate-limit-message.md](alpine_ibex-refs-rate-limit-message.md)).
- `git pull` in the shared main checkout once failed with `fatal: not something we can merge in .git/FETCH_HEAD: nilla`, most likely another agent fetching at the same moment; a second `git pull` worked.
- A foreground `notes --wait` loop longer than about three minutes is moved to the background by the harness, so the page may keep "waiting" while the agent cannot act on it; single 90 s waits in the foreground worked.
- The shiny coat needed a new ramp and a new vocabulary entry, both made and then removed again when the owner did not like the look.

## Tips and tricks

- #253 swim: a swim has no stride in `play.json` (the vocabulary gives `swim` no `by_distance`), so `speeds` keeps showing `-`; `gait.read_stride(model, 'animation.<id>.swim', driving_legs) / length` gives the paddle speed, the backward speed of the foot's lowest corner during the power stroke.
- Gait update (#253): the run's head and tail bob at half the stride, so their `wave` periods follow `RUN / 2`; a re-timed trot needs both changed, or they drift against the feet.
- For a low animal, give the body a back box over the torso and compare the section (width over height) and height over length with the closest mob; "flat" in an idea means low on the legs, only a bill or tail is flat.
- A long bill or snout and `Timeline(ground=True)`: name the head in `loose`, or the bill dipping below y 0 lifts the whole mob and pulls planted legs out of their sockets.
- A resting tail angled down: keep its lowest corner at or above y 0 (`measure` "lowest point"), or every `ground=True` action starts off the rest pose. With a tail 5 long, 1 high and pivoted at its top edge, 11 degrees is the most.
- Chewing as head nods on a small head reads as shaking above about 1 degree or faster than one nod a second.
- Rules that place features by coordinates (nostrils on the bill tip) should use the cube's own extent (`p.z.min()`), so a form with a shorter part still gets them.

## Problems found

- #253 swim: none found; not seen in game (the swim is not in the lab).
- The Commons rate limit, as above (`refs --add` says "is this machine offline?" on a 429).
- The harness moving long foreground waits to the background is not mentioned in the workflow; a note that one wait per call is safest would help agents running under it.
