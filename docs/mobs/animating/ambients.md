# Ambients

Clips that run on top of everything: breathing, sway, ears.

An ambient is what a living animal never stops doing. It loops for as
long as the mob lives, on top of standing and of everything that does not
claim its anchor, and needs no line in `[play]`. There are two:

- **`breathe`**, every mob: the trunk swells and settles.
- **`sway`**, where the animal carries its head loosely: the head drifts
  a little to each side and nods, the hair after it.

```python
def breathe(mob):
    anim = mob.animation("breathe", 4.0, "loop")                 # two breaths
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.0))            # the barrel 0 to 2 % wider

def sway(mob):
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))
    curve(anim, "beard", "rotation", x=wave(2, 4.0, -0.05))      # hair follows, a little late
```

| Mob (the card's length) | One breath | The trunk widens by | `sway` of the head |
|---|---|---|---|
| Large, over 2 blocks (bison, bear, moose) | 2 to 3 s | 2 %, about a quarter of a texel | yaw 5 to 6 degrees each way over 8 s, nod 1.5 over 4 s |
| Medium, 1 to 2 blocks (deer, boar, lynx) | 1.5 to 2 s | 2 to 3 % | yaw 4 to 6 degrees over 6 s, nod 1.5 over 3 s |
| Small, under 1 block (marmot, squirrel, skunk) | 0.8 to 1.2 s | 3 to 4 %, at least 0.1 texel | none: a small animal holds still and moves in jerks, which are gestures |

The large row is the bison's, the one mob made this way so far. The
others are scaled from it by how fast such animals breathe, from memory:
correct them by experience and write what you find into the
[clip notes](../clips/breathe.md). A merged mob like yours that already
breathes is a better start than its row here
([start from a mob like yours](vocabulary.md#start-from-a-mob-like-yours)).

- **Small and even.** If you can name the moment something happens in
  it (the ear flicks, the head comes up, it looks round), that part is a
  gesture or an action, not an ambient.
- **`breathe` is the body's own scale** (`own_scale`), mostly its width;
  height at most a third of that. No other clip keys scale for
  breathing: the gaits key none, and a far pose that claims the body
  (sleeping) brings its own, slower breath in its loop section.
- **`sway` is rotation only**, on the head and what hangs from it.
  Never key the body or a leg in it: the body carries the legs, so the
  feet would slide, and every gait claims it.
- **One part carries an ambient**, its anchor: the root-most part it
  keys. When a gait or an action claims the anchor, the whole ambient
  goes quiet (`breathe` hangs from the body, so it rests while the mob
  walks; `sway` from the head, so it rests while the mob grazes, if
  `graze` claims the head). Key that part and parts hanging from it;
  the play data's `anchor` says which one the tool found.
- **Periods that do not tick together.** Every period must divide the
  loop's length, so mix two or three that do (in 8 s: 8, 4 and 2 s) with
  different phases, and give hair a small negative phase so it follows.
- **Nothing looks around.** The game turns the head itself
  ([what the game moves itself](layers.md#what-the-game-moves-itself)); `sway` stays under about 6
  degrees of yaw.

By rig, where the trunk and the head are not a quadruped's:

| Rig | `breathe` | `sway` |
|---|---|---|
| Quadruped | The body's width | The head; none on a small animal |
| Biped | The body's width, and its depth by half as much | The head, small |
| Bird | The body's width, fast and small | None: a bird holds its head still |
| Fish | The gill beat: the head's width (the pike's 0 to 3 % in 2 s), the jaw opening a hair with it; the body's where the head is no part of its own | Holding its place: the paired fins scull out of phase (the pike's 10 degrees in 1 s), the back and belly fins tremble, the tail fin drifts a few degrees |
| Insect | A small pulse of the body's length | The antennae drift, where it has them |

Only the quadruped row has been made. The others are starting points
from what the animals do, from memory; the first mob of each rig corrects
its row and writes the clip note. A fish's `sway` keys fins that hang
side by side from the body, so its anchor is the first of them in the
outliner. `swim` claims all of them ([what a gait claims](layers.md#what-a-gait-claims)), so
whichever is the anchor, the whole sway rests while the fish swims.
