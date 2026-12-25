# How the game layers clips

Which clips play at once, which parts each one takes, and what the game turns without a clip.

## How the game plays a clip

The game does not play one animation at a time. It plays clips in layers
and adds them up: every key is an offset from the rest pose, and the
offsets of all playing clips are summed. The vocabulary's `play` says
which layer a name belongs to:

| `play` | Loop mode | What it is | Examples |
|---|---|---|---|
| `base` | loop | The old way to stand, one clip for breathing and sway together. Not for a new mob: use the ambients | `idle` |
| `ambient` | loop | A small motion on top of anything, standing included: quiet where a gait or an action claims the part it hangs from (its anchor) | `breathe`, `sway` |
| `gait` | loop | Moving. Claims the legs, the parts between them and the root, and what the card adds ([below](#what-a-gait-claims)); keys no scale (walk, trot, run) | `walk`, `trot`, `run`, `swim`, `fly`, `climb`, `charge` |
| `trim` | loop | A held pose on top of the gaits of a flight, weighted by the game: steering, a wing dropping. Offsets only, never a beat; claims nothing ([flight](../../behaviour/working/flight.md#the-clips-of-a-flight)) | `trim_turn`, `trim_stall` |
| `action` | once | One thing the mob does, from rest back to rest. One at a time; the game decides which and for how long | `graze`, `sleep`, `wallow`, `warn`, `attack` |
| `gesture` | once | A short motion of a part or two, which the game starts on top of anything: at random, or when something happens. Claims the parts it moves against other gestures: two never move one part at once | `ear_flick`, `tail_swish`, `whistle` |

What follows from the sum:

- **Key only what the clip means to move.** A part a clip does not key is
  free for the other layers: a graze that leaves the tail alone lets the
  tail swish while the mob eats, and a graze that leaves legs and body
  alone may play while the mob walks (its `with` in the play data lists
  the gaits it leaves free).
- **An action and a gesture start and end exactly in the rest pose.**
  Begin and end the timeline with `REST`, and let every lagged part
  arrive inside the clip. `check` refuses a clip that ends off rest. The
  exceptions are named by the vocabulary (`from`, `to`): taking off ends
  in the pose `fly` starts with, landing starts from it.
- **Far poses are reached inside the action**, with its own keys: lying
  down, rolling over, rearing. The game never blends one far pose into
  another: an action that must end early is hurried out through its own
  way out, or cut and blended out when it cannot wait
  ([hurrying an action](actions.md#hurrying-an-action)), and the next starts from rest.
- **One clip, one thing.** A threat display, a rush and a hit are three
  clips (`warn`; the `run`, or `charge` where the rush looks different;
  `attack`); the game puts them in order. A
  reaction to the world (the head lifting at a noise, `alert`) is an
  action the game starts when it happens, never a part of standing.

### Claims

A gesture adds to whatever plays. Where that would spoil an action, the
action **claims** the part in the card, and the game plays no gesture on
it meanwhile:

```toml
[play]
alert = { loop = [0.6, 1.8], claims = ["ear_right", "ear_left", "tail"] }
```

Claim a part when its pose is the point of the action: the ears pricked
in `alert`, the tail up stiff in `warn`. Do not claim a part that merely
moves along: ears that droop a little while grazing may still flick.
Nothing is claimed unless the card says so. Where an action moves a part
far (ears laid flat in sleep), look at the gesture on top of it before
you decide.

A claimed part is the action's alone: a gait's and the adders' keys on it
go quiet, and an ambient whose anchor is claimed goes quiet as a whole.
A gesture is all or nothing: the game starts none while a gait, an
action or another gesture holds any part it keys, and fades it out when
such a claim arrives while it plays.
Claim everything a far pose moves (lying on its side), so no sway or
breathing disturbs it. `base`, the old way to say this, is ignored.

### What a gait claims

A gait claims the parts that carry the mob. While it plays, an ambient or
a gesture on a claimed part is quiet, and an action that moves one does
not play over that gait: its `with` in the play data leaves the gait out,
so the game stops the mob for it. An action that moves something every
gait claims has an empty `with` and cannot carry `travel`. On legs the
claims are generated: every leg, and every part between a leg and the
root (the body). What carries the mob without being a leg, the card adds:

```toml
[play]
fly = { claims = ["wing_right", "wing_left"] }
glide = { claims = ["wing_right", "wing_left"] }
```

| Mob | Gait | Claims to add |
|---|---|---|
| Any | `walk`, `trot`, `run` | None: head, tail and ears stay free for `sway`, gestures and a graze on the move |
| Bird | `fly`, `glide` | Both wings |
| Fish | `swim` | The tail fin and the paired fins (side and belly), not the body and not the tail it bends |
| A swimmer on legs whose tail drives it (beaver, crocodile) | `swim` | The tail |

Claim only what carries the mob: every claimed part loses its gestures
while the mob moves. `check` warns about a gait that claims nothing (a
fish without the line).

In the water nothing stands on the claimed limbs. So while the mob is
afloat, the claimed parts that come in pairs (`_left`, `_right`: legs,
feet, fins) go on in the `swim`, also at rest and in an action that stops
the mob; without this a crocodile's bite would let its legs hang down in
their standing pose. Only an action that claims the limbs itself takes
them out of it, as the crocodile's `death_roll` tucks its legs. What an
action keys on a limb it does not claim is added to the swim.

A fish's body stays unclaimed so that it can strike: an `attack` that
keys the body and the head, claims them (so the swim's own wave of the
body is quiet meanwhile) and leaves the fins alone plays over `swim` and
may carry `travel`, the tail beating under it. The pike's strike is
made this way: its tail fin rides on the bending tail, so the strike
does not need to key it; if a strike needs the tail fin itself, say so
on the page instead of working around it.

### What the game moves itself

Some motion is never keyed, because the game makes it from what happens
around the mob:

- **Looking.** The game turns the `head` towards what the mob looks at,
  on top of every clip, eased in and out, and quiet while an action
  claims the head. So no clip looks around: `sway` stays small, and a
  clip keys a turn of the head only where the turn is the action (waking
  and looking round, a `lookout`).
- **Holding the nose out of the water.** A land animal that floats has its
  `head` raised by what its model needs
  ([how deep it floats](../../behaviour/working/swimmers.md#how-deep-it-floats)),
  so a `swim` clip need not do it.
- **Ears onto a sound.** The game can turn `ear_right` and `ear_left`
  towards a sound and hold them there; no gesture plays on them
  meanwhile. "Ears turning" in an idea is this, not a clip.
- **Turning and moving the mob.** The mob turns and travels as a whole.
  No clip yaws the body to change direction or moves the mob over the
  ground; a lunge that covers ground says so with `travel`
  ([the play table](../../reference/mob/play-table.md)).
- **Being hit and dying.** The hop and the push of a hit and the fall at
  death are the game's, as for every vanilla mob: make no `hurt` and no
  `death` clip.
- **Blinking** is a texture swap ([style guide](../../../style/style-guide.md#animation)).
