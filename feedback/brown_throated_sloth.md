# Feedback: brown_throated_sloth

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions answered at once), model 0, texture 3 (notes 2 to 4), animated 0, variants 0

## What worked well

- #253 swim: the arm stroke 22 -> 75 degrees and one cycle 2.4 -> 1.2 s took the swim from 0.05 to 0.43 blocks/s (plan 0.43); timing alone would have needed 3.6 strokes a second. No `joints` CHECK (arm-torso 0.14 -> 0.33 texel). `read_stride` rises unevenly with the swing (45 degrees: 0.083, 60: 0.144 blocks/s at 2.4 s), so try angles in a loop rather than scale. The contributor took it at the first look.
- Asking the concept's open decisions (hanging as a new action, no run, which forms and coats) in one
  `--questions-file` card: all three came back in one answer within a minute.
- `measure --pose` before timing anything: every pose was fixed in numbers (feet below the ground,
  arms through the skull) before a clip existed, and the finished clips needed no joint fixes.
- `measure --animation walk` checks a hand-keyed walk as well as a `gait.walk` one, with the stride
  read from the keys, so the crawl could be keyed freely and still checked (slide at most 0.09 texel).
- `build --compare` after the model change in the texture stage, and comparing the main model's
  texture bytes after adding the forms and the coat: it caught that the eye stripe had moved a row.
- Update 1: `behaviour_check.py speeds` gave the walk's target (0.08 -> 0.06 blocks/s); the stride stayed and the cycle followed as stride / plan speed (2.0 -> 2.7 s). The climb got a stance slide copied from the crawl's `_limb()`, with a `cycle` and `reach` argument, and the contributor shipped at the first hand-over.

## What did not work

- The model was approved standing on short column legs, like a pig; the contributor only objected at
  the texture stage ("cursed pose"), which meant changing the model there. For an animal that cannot
  stand, the concept should settle the rest pose (a sprawl) and the model show it first.
- `gait.walk` cannot key limbs that lie flat (rest rotation on the legs), so the crawl was keyed by
  hand ([problem file](brown_throated_sloth-sprawl-walk.md)).
- My first texture used lynx_cream for the face and read as white, and a hanging-fur streak rule
  built on stretched value noise came out as dark blotches: two of the three texture notes.
- The rig wants `run`; a sloth has no faster gait, so one `check` warning stays (agreed in the
  concept).
- Update 1: the climb and the swim have no stride in `play.json`, so `speeds` cannot show them, and `measure` does not measure a climb's claws: the climb's speed had to be checked with a script ([problem file](brown_throated_sloth-climb-speed-unmeasured.md)). The swim has no contact at all, so it has no natural speed to set.

## Tips and tricks

- An animal that hangs under branches: make the hanging an action with a loop section (`hang`), the
  body rolled 180 degrees about the torso's middle and lifted until the claws reach y 16.
- Limbs that lie forward at rest: `rot(+x)` lifts a front hand, `rot(-x)` a hind foot; for the hang,
  front `rot(-80)` and hind `rot(80)` point them up after the roll.
- A crawl without swinging columns: per limb a position z that runs back linearly while down
  (stance, duty 0.75) and eases forward while up, plus a little lift (y and pitch) while up.
- A loop section whose formula moves needs zero speed at both ends: `between(wave(...), fade=0.01)`
  kinked at 3490 degrees per second, `A * sin(2 pi u) * sin(pi u)` does not.
- Breathing in a sleep loop on `body` scale is an offset (`between(0.015 + wave(0.015, 3, -0.25))`),
  not `1.0 + ...`.
- Hanging fur streaks: a hash per texel column (`hash_noise(seed, floor(x), floor(z), floor(y / 3))`)
  on the side faces, one step up or down, gives thin streaks; smooth noise stretched in y gives blobs.
- Update 1: a limb's position key is in its parent's frame, so in a climb (the body pitched 80 degrees nose up) the crawl's z slide moves the claws down the trunk as it is. The slide has to scale with the form's arm: the young's head and limbs parted at the full 4 texels (three `joints` CHECKs), at 4 x 4/6 one gap of 0.50 texel is left.

## Problems found

- `joints.report` takes the model's animation objects, not names (passing names fails with
  `'str' object has no attribute 'length'`); the lesson in my notes said names.
- `check` asks `[play]` hurry stretches to end at rest within 5 degrees, so a sleep that ends with a
  stretch after waking must put the whole way out into the stretch (here 9.3 to 14.0 s).
- Update 1: the climb's speed is not measured by any tool: [problem file](brown_throated_sloth-climb-speed-unmeasured.md).
