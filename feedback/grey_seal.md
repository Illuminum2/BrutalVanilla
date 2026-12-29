# Feedback: grey_seal

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (one long session, its context summarised twice)
- Rounds: concept 1, model 0, texture 1, animated 11, variants 0

## What worked well

- Gait update: the solved galumph took a new stride and length with no other change: 10 texels in 0.55 s -> 11 in 0.53 s, 1.14 -> 1.30 blocks/s (#253, plan 1.3); slide 0.02, sink 0 in all three forms.
- `measure --animation` with per-leg down-at, duty, slide, sink and hover
  was the one reliable way to tell whether a body-contact gait was right.
  It caught a touchdown read at 0.83 instead of 0 and a stride 20 % off
  before the contributor saw them.
- `joints --animation` with its CHECK threshold: one command per clip
  after every change kept regressions out, for example the bask neck at
  1.05 texels, and the forms' clips in one pass with `--model`.
- `build --compare` after the flipper resize (note 8) said exactly which
  cubes' textures changed (chest 93 % kept); after the forms refactor it
  confirmed the main model and play data stayed byte-identical.
- Questions on the page with options (`--questions-file`) settled three
  things in one round each: the size, the run's problems (note 5, four
  ticked) and the stop-and-lunge (note 12).
- `notes --resolve --reply` with a recorded diff per answer made each
  change easy to revert, though none was.

## What did not work

- The quadruped rig and `gait.walk` assume legs that stand; a seal has
  none. The whole galumph had to be hand-solved as sampled poses, and
  the play data's stride reading from every `*leg*` part forced extra
  constraints ([grey_seal-quadruped-rig-flippers.md](grey_seal-quadruped-rig-flippers.md)).
- The review page plays a gait in place, so a correct stop-and-lunge
  looked like the body rocking back and forth; it cost a note and a
  question ([grey_seal-preview-ground-still.md](grey_seal-preview-ground-still.md)).
- There is no way for a clip to hold the blink texture, so closed eyes
  in sleep (note 7) could only be proposed as card marks that neither
  the page nor, as far as I know, the game reads
  ([grey_seal-eyes-shut-in-sleep.md](grey_seal-eyes-shut-in-sleep.md)).
- The claim was blocked by cancelled idea Actions until one was re-run
  ([general-cancelled-idea-actions.md](general-cancelled-idea-actions.md)).
- Commons rate-limited `refs --add` (429); retries with pauses worked
  (line added to [alpine_ibex-refs-rate-limit-message.md](alpine_ibex-refs-rate-limit-message.md)).
- The walk took six rounds (notes 3 to 6, 9, 10). Each fix answered the
  last note but traded something away: a smooth wave over the whole cycle
  answered "two separate motions", then read as "continuous, circular,
  no slow-downs". The clip note now says what the gait needs from the
  start: a rest after touchdown, then one overlapping wave of arch and
  lift, with the head moving with the heave but under about 12 degrees.

## Tips and tricks

- For a body-contact gait, key 48 linear samples of a pose function. In
  the mob's frame, planted parts move back at exactly `stride * u`.
  Ease the lunge by at most `duty - 0.02` so nothing ever moves backward
  in the air. Compensate the fore flippers and the hips for the chest's
  pitch (carry the pivot, turn back by the pitch). Then slides stay
  under 0.2 texel at any shape.
- Read the gait's ground points (shoulder pivot, hind root, chest's back
  edge, the flipper's rest height via the turned box corners) from the
  built model into a dict that the animation functions read. Forms then
  get correct contacts with no per-form tuning, and only the moves in
  texels scale with the form's length.
- A pose that lays the head on the ground needs its own factor per form.
  A pup's big head on a short neck needed a third of the bull's neck
  bend, the cow's flatter head 1.12 times. A 30-line script that turns
  the head's box corners found the factors in seconds, against minutes
  per `measure --pose` with a full build.
- When measuring by building in a script, stub out the animation and
  texture functions: a full build per sample made a 200-step search time
  out.
- "Patchy, bright spots" on a mottled coat meant the top two ramp steps
  (3 % of texels) and blotches 1.7 steps off. A step-share count of the
  texture, done in a few lines with PIL against the ramp, showed it in
  numbers.

## Problems found

- `measure --pose` on a form (`--model`) applies the `POSES` dict built
  at import for the main model, so a pose with an `about=` point (the
  bask roll) is measured about the bull's point on every form.
- `preview --camera` writes the same file name for every `--model`, so
  comparing forms means copying each render away before the next.
- Nothing checks a `build.py` part list against the model: the bull's
  said "10 boxes" from the model stage to Ship, while `measure` and
  `build --compare` said 12 (the jaw and tail were missed). Fixed before
  Ship.
- #253 swim (fin method trial): the clip length comes from 0.7 body lengths a beat, an estimate, not a measured stride; only in-game playback at plan speed can tell whether the beat matches the distance covered. Nobody has seen it in the game.
