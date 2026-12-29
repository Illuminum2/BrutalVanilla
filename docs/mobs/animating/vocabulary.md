# Which animations a mob has

The names a card may use, what each kind of clip is for, and how to choose the set.

## Start from a mob like yours

Before you choose how strong a motion is (how far the trunk swells with
a breath, how many degrees the head sways, how long an ear flick takes),
look at the merged mob nearest to yours that already has the clip: same
rig, about the same size, the same kind of animal where there is one.
The cards (`mobs/*/mob.toml`) give each mob's rig, size and animations;
the numbers are in its `build.py`, and `measure <that id> --animation
<name>` prints its turns frame by frame. Scale them to your animal: a
smaller one breathes faster and moves in shorter, quicker steps, a
nervous one flicks more often than a placid one.

This is for sizes and timings only. What the animal does, its gait and
its poses come from the real animal and `behaviour.md`, never from
another mob. Where no merged mob has the clip, the tables on this page
and the clip note are the starting point, and yours becomes the one the
next mob looks at: write its numbers into the clip note.

## The vocabulary

Every animation's name comes from [style/animations.toml](../../../style/animations.toml),
which says what each name means. The game code plays the **core** names
(walk, run, sleep, attack, ...) the same way for every mob, so a name means
exactly one thing: chasing and fleeing are both `run`, rooting and pecking
are both `graze`, and the hit of a lunge is `attack`. The card's line says
how this mob does it. **Motions** are a mob's own (`rear`, `whistle`,
`preen`); a mob that does the same uses the same name.

What a mob gets, from its rig's `animations` and `wanted`
([layout](../../reference/mob/rigs-toml.md)):

| Mob | Gets |
|---|---|
| Walking (quadruped, biped, insect) | `breathe`, `walk`, `run`; one of `graze`, `browse`, `eat_held`, `eat_ground`; `sleep` |
| Bird | `breathe`, `walk`, `take_off`, `fly`, `land`; one way to eat; `sleep`. `glide` and `run` where the bird soars or runs |
| Fish | `breathe`, `swim` |
| Every mob that hurts something | `attack`, the hit itself |
| Every mob | one or two motions of its own that make it this animal, and the gestures it would make (an ear flick, a tail swish) |

`trot`, the gait between walk and run, is optional (long-legged hoofed
animals mostly). Water-living mobs add `swim`.

- **Eating** is chosen by how the animal eats: `graze` for plants on the
  ground (head down, no item), `browse` for leaves and shoots above the
  ground (the neck reaches up or out), `eat_held` for food held in the
  forepaws (a squirrel), `eat_ground` for food lying on the ground
  (meat-eaters and omnivores). No animation holds an item: the game
  draws the food, the animation moves only the mob.
- **Sleep** is one action: its way in is settling down, its loop section
  is sleeping, its way out is getting up after a night's rest, slower
  than settling, with the stretch, yawn or shake the real animal does.
  The sleep pose is the animal's own: on folded legs, curled up, on its
  side, a bird on one leg with the head tucked back. It must read as
  asleep from a distance, so an animal that sleeps standing gets a
  clearly lowered head, not its rest pose.
- **`walk`, `trot` and `run`** are played by distance: the play data reads
  each one's stride from its keys ([layout](../../reference/mob/play-json.md)).
  The other gaits (`swim`, `fly`, `glide`, `climb`, `stalk`, `charge`)
  get no stride and are played by time. For `climb`, `stalk` and
  `charge` that means the feet match the ground at one speed only, the
  clip's stride divided by its length: give that speed in
  `behaviour.md`.
- **`charge`** only where the legs or the body move differently in the
  rush than in the run. A head held low over the same gallop is no
  `charge`: the bison rushes in its `run`, with `warn` before it and
  `attack` at its end.
- **Standing** is no clip of its own: a mob that does nothing is in its
  rest pose, with the ambients `breathe` and, where it suits the animal,
  `sway` on top ([ambients](ambients.md)). `idle` is the old way, one clip
  for all of standing: a mob made before the ambients still has one and
  is moved over when its animations are next updated; until then its
  `idle` meets the rig's `breathe`, and `check` warns.
- **A resting pose that is not sleep** (a crocodile basking with its
  mouth open) is an action of its own with a loop section (`bask`),
  never an ambient and never an `idle`: an ambient is small and plays on
  top of everything else.
- **An idea's "idle".** The ideas in the backlog often list `idle` with a
  note ("idle (sniffing)", "idle (basking)"). Read it as what the animal
  does while it stands: the ambients, plus the gesture or action the
  note names (`sniff`, `bask`).
- **A new motion.** Look for an existing name first; reuse beats a
  near-duplicate. Then add a table to the vocabulary in the mob's pull
  request: `kind = "motion"` and what it `means`, in words that fit any
  animal.

`check` refuses a name not in the vocabulary, and warns about an old name
(`takeoff`, `eat`, `fall_asleep`: it names the new one), a clip in the
wrong loop mode for how it is played ([layers](layers.md#how-the-game-plays-a-clip)), and what the rig wants but
the card lacks.
