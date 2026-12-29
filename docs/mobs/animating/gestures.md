# Gestures

Short clips the game mixes in at its own times.

A gesture is a flick: from rest to rest, at most two seconds, on a part
or two. No ambient contains them; the game plays each at random
times, different for every animal, so a herd does not flick in step. The
card says how often (`every`, seconds between two):

```python
def gestures(mob):
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, -18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5))
```

```toml
[animations]
ear_flick = "An ear flicks back"
tail_swish = "The tail swishes against flies"

[play]
ear_flick = { every = [3, 10] }
tail_swish = { every = [4, 12] }
```

The game may also start a gesture itself when something happens: an
alarm `whistle` is a gesture, keyed as the jerk of the head alone (offsets
that start and end at zero), so it plays on top of a held `lookout` or
standing. Such a gesture needs no `every`. For that, the `lookout` claims
the body and the legs but not the head: its head turns are keyed, and
the unclaimed head lets the whistle play over them.

A gesture with a left and a right is one name in the card and the
vocabulary; its clips are `<name>_right` and `<name>_left`, each moving
its own side only.

**Which gestures.** A gesture is something the real animal does many
times an hour without stopping what it is doing. The vocabulary has
these; a mob takes the ones its animal makes and has the parts for:

| Gesture | Parts | Shape | `every` |
|---|---|---|---|
| `ear_flick` | one ear per clip | 0.4 s: back 15 to 20 degrees and out 10, one small rebound | `[3, 10]` |
| `tail_swish` | the tail | 1.4 s: 25 degrees to one side, back, 15 to the other | `[4, 12]` |
| `sniff` | the head | about 1 s: the nose lifts 5 to 8 degrees, two or three quick nods of 2 | `[6, 20]` |
| `fin_flick` | one side fin per clip | about 0.5 s: out 20 to 30 degrees and back | `[3, 10]` |
| `whistle` | the head | the jerk alone; the game starts it | none |

The first two are the bison's; `sniff` and `fin_flick` have no mob yet,
their numbers are a first guess. Rules for all of them:

- **Two or three per mob** (more on a signature mob), rare enough that
  the mob seldom makes two at once. The bison's rates above are the
  starting point; make a gesture rarer, not more frequent, than those.
- **Rotation of a part of its own.** A gesture keys an ear, a tail, a
  fin, the head: never the body or a leg, and no scale. The feet would
  slide, and the gesture would hang from the body, which every gait and
  every far pose claims: it would be quiet just when it is wanted (a
  `whistle` during a `lookout`).
- **No reaction and no doing.** Scratching the ground, shaking, preening
  are actions (`dig`, `shake`, `preen`): the mob stops for them.

**A new ambient or gesture.** Do not make one up to keep a mob busy. A
new name needs all of these: the real animal does it (say in
`behaviour.md` where you saw it); no name in the vocabulary covers it; it
fits the kind (a gesture is rest to rest in at most 2 s on a part or two,
an ambient never stops); and the contributor agreed on the page, asked
with a `--question` that names the behaviour. Then add its table to the
vocabulary in the mob's pull request, in words that fit any animal with
that part, and write its [clip note](../clips/README.md).
