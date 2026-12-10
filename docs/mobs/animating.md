# Animating

Animations are written by `build.py`, never typed as keyframe tables. Three
tools, each checked against what the game plays:

- **the walk** from the legs' own geometry (`brutalvanilla.gait`),
- **poses** on a timeline for one-shots and gestures (`brutalvanilla.animate`),
- **formulas** of time for breathing, sways and twitches (`brutalvanilla.animate`).

The game plays only linear and catmull-rom keys. The tools sample what you
describe into such keys, check them with the renderer's own sampler (the
game's), and report how far the result is from what you asked for. You
change the description; you never hand-edit the generated keys.

What each named clip should look like, with its shape in numbers and what
earlier mobs learned making it, is in the [clip notes](clips/README.md),
one file per name. Read the note of every animation in the card before
you make it, and add to it when yours is done.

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

Every animation's name comes from [style/animations.toml](../../style/animations.toml),
which says what each name means. The game code plays the **core** names
(walk, run, sleep, attack, ...) the same way for every mob, so a name means
exactly one thing: chasing and fleeing are both `run`, rooting and pecking
are both `graze`, and the hit of a lunge is `attack`. The card's line says
how this mob does it. **Motions** are a mob's own (`rear`, `whistle`,
`preen`); a mob that does the same uses the same name.

What a mob gets, from its rig's `animations` and `wanted`
([layout](layout.md#rig-types-rigsrigtoml)):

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
  each one's stride from its keys ([layout](layout.md#the-play-data-file)).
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
  `sway` on top ([ambients](#ambients)). `idle` is the old way, one clip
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
wrong loop mode for how it is played (below), and what the rig wants but
the card lacks.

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
  ([below](#hurrying-an-action)), and the next starts from rest.
- **One clip, one thing.** A threat display, a rush and a hit are three
  clips (`warn`; the `run`, or `charge` where the rush looks different;
  `attack`); the game puts them in order. A
  reaction to the world (the head lifting at a noise, `alert`) is an
  action the game starts when it happens, never a part of standing.

### Actions and loop sections

Many actions have a middle that could go on: chewing, sleeping, rubbing
in the dust, preening, keeping watch. Mark that middle as the action's
**loop section**, its hold, in the card
([the play table](layout.md#the-play-table)). The section cuts the clip
into three parts: the **way in** from 0 to its start, the **hold**, and
the **way out** from its end to the clip's end. The game plays the way in
once, repeats the hold for as long as it holds the action, then plays the
way out.

Each part has one job:

- **The way in only gets the mob into the action**: lowering the head,
  lying down, rising, reaching the food. As quick as the real animal
  does it, no slower. Nothing of what the action is about happens here:
  no chewing, no first round of preening, no tearing. Something the
  animal does once before it starts may stay if it is short: a look
  round before lying down, a snort before it freezes.
- **The hold carries everything the action is about.** Ask: if the game
  held this action for a minute, what should the mob be seen doing? All
  of that is in the hold, and none of it outside. The heron's preen
  combs the breast, the left wing, the breast again and the right wing,
  all in a hold of 7.8 s. An eating clip has the tearing and the chewing
  in the hold, not 3.4 s of them on the way in and 0.4 s to repeat.
- **The way out only gets the mob back to rest**, with what the animal
  naturally does on leaving: the stretch, yawn and shake after sleep,
  the shake after a wallow, lifting the head and swallowing after eating.
  These take the time they need. Nothing new starts in the way out: a
  preen whose hold combs the neck does not comb a wing on its way out.

Sleep is the model of a long way out that is right. The bison settles in
3.3 s, its hold is 6 s, and waking, getting up and the shake take 8 s:
the stretches make sense after the sleep, not in it
([sleep](clips/sleep.md)).

**Wait, then strike.** Where the hold is the wait before one payoff (a
heron poised over the water before its stab, a bear watching the water
before the pounce, a pike's `lurk`), the payoff is the way out. That is
right as it is: the wait is what the game holds, the strike happens
once.

How long each part is:

- The hold is at least one full round of everything that repeats, and at
  least 1 s. Do not repeat a round to fill time: the game repeats the
  hold itself, so two rounds of the same look like one. A hold is longer
  than a round only where its rounds differ (the heron's preen goes to
  one wing, then the other).
- A wait before a strike stays near that 1 s: the clip always plays its
  hold once, so every second of waiting is a second before the strike.
- There is no upper limit: the content decides. Never shorten a hold so
  the game can leave quickly; the game can leave any action at any
  moment ([below](#hurrying-an-action)).
- No way in or out takes longer than its motion needs.

```python
def graze(mob):
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(1.0, GRAZING, ease="in_out", lag={"beard": 0.15})   # the way in
    t.hold(until=4.6, lag={})
    t.at(5.5, REST, ease="in_out", lag={"beard": 0.15})                  # the way out
    t.add("head", "rotation", x=between(wave(3, 0.8), 1.0, 4.6))         # chewing nods, period 0.8 s
    t.write()
```

```toml
[play]
graze = { loop = [1.2, 4.4] }    # four chewing nods: the way in 1.2 s, the hold 3.2 s, the way out 1.6 s
```

- The pose and the motion must be the same at both ends. Put the ends
  where everything has arrived (after the longest lag) and any fade-in of
  a formula is over, a whole number of the formulas' periods apart.
- `python tools/assets.py measure <id> --animation graze` prints the
  split (way in, hold, way out, each with its span and length) and the
  seam: the jump between the two ends, which `check` limits, and the
  kink, the change of speed across it, which you judge on the review
  page.
- `check` warns about a hold under 1 s, or shorter than a third of the
  longer of the way in and the way out: most likely its content sits in
  a way, or it is a sliver.

An action without a loop section is played through once (`attack`, a
`leap`).

### Hurrying an action

The game can leave any action at any moment, wherever the clip stands.
When something must happen now (a hit), it **cuts** the action: it stops
it there and blends it out over a fraction of a second. That is the game
side's job, and nothing in the clip prepares for it.

When the game must end an action soon but has a moment (a threat to a
sleeping or wallowing animal), it **hurries** it instead: it plays a
**hurry stretch** of the way out faster, in the time it has but never
less than the card's `least`, crossfading into the stretch's start over
0.1 s and fading the action out over the stretch's last 0.15 s. Without
a `hurry` key the stretch is the whole way out. A lying action names the
part that only gets the animal up:

```toml
[play]
sleep = { loop = [4.0, 10.0], hurry = { from = 12.8, to = 16.6, least = 1.2 } }
```

- Build the way out as waking, getting up and the shake, one after the
  other: the stretch is the getting up alone, from where it begins to
  where the animal stands, before the shake.
- Its end is the rest pose, give or take what the fade hides (`check`
  allows 5 degrees, 0.5 texel); its start is close to the loop's poses,
  so the crossfade into it is small.
- `least` keeps it from being squeezed into a few frames: about a second
  for getting up, a number to tune in the game. Played faster, the poses
  are the same, so a stretch that keeps the feet out of the ground at
  normal speed does at any speed.

### Ambients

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
[clip notes](clips/breathe.md). A merged mob like yours that already
breathes is a better start than its row here
([start from a mob like yours](#start-from-a-mob-like-yours)).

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
  ([below](#what-the-game-moves-itself)); `sway` stays under about 6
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
outliner. `swim` claims all of them ([below](#what-a-gait-claims)), so
whichever is the anchor, the whole sway rests while the fish swims.

### Gestures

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
that part, and write its [clip note](clips/README.md).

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
- **Ears onto a sound.** The game can turn `ear_right` and `ear_left`
  towards a sound and hold them there; no gesture plays on them
  meanwhile. "Ears turning" in an idea is this, not a clip.
- **Turning and moving the mob.** The mob turns and travels as a whole.
  No clip yaws the body to change direction or moves the mob over the
  ground; a lunge that covers ground says so with `travel`
  ([the play table](layout.md#the-play-table)).
- **Being hit and dying.** The hop and the push of a hit and the fall at
  death are the game's, as for every vanilla mob: make no `hurt` and no
  `death` clip.
- **Blinking** is a texture swap ([style guide](../../style/style-guide.md#animation)).

## The walk

A leg is one box turning about its hip pivot. While a foot is down, the
edge it stands on must stay where it landed while the body moves forward;
that fixes the hip angle at every moment. A box leg rolls over its sole
(heel when reaching forward, toe when reaching back), so its hip must be at
`h(theta) = L cos(theta) + c |sin(theta)|` (L: pivot height above the sole,
c: pivot to the edge it stands on). `gait.walk` keeps the hip there by
moving each leg's pivot a fraction of a texel (position y); the part
common to all legs goes to the body as a bob. Geometry, not physics: a leg
of two parts (a knee) is not covered; keep one box per leg as vanilla does.

**The swing angle is the input.** The game plays a keyframed walk by
distance walked, not by time, so the feet stay planted for any stride:
the stride is a matter of look, and the look is the legs' swing. You give
the swing in degrees each way; the tool derives the stride from it, the
legs' geometry and the duty factor.

| Mob | Swing each way |
|---|---|
| Heavy, thick-legged (bear, cow) | about 14 to 20 degrees |
| Light, long-legged (deer, fox) | up to about 30 degrees |

Starting points from one test mob (a bear: ±30 degrees read as scissoring
wedges, ±16 to 21 calm and vanilla-like); correct them by experience. Lift:
1 texel by default.

```python
from brutalvanilla import gait

walk = mob.animation("walk", 1.0, "loop")
result = gait.walk(mob, walk, gait.WALK, swing=18)
gait.follow(walk, "head", "body", lag=0.06, scale=(-4, 0, 0), source_channel="position", source_axis="y")
print("\n".join(result.lines()))        # while working; leave it out of the final script
```

| Call | Does |
|---|---|
| `gait.walk(model, animation, gait=WALK, swing=None, stride=None, legs=None, lift=1, bob="body", tolerance=0.05, body=None)` | Keys rotation x and position y of every leg (and position y of `bob`), linear, looping. Give exactly one of `swing` (degrees each way at touchdown and lift-off, on the longest leg; shorter legs swing more) and `stride` (blocks per cycle). With `body` (below) it keys all three axes of the legs and of `bob` |
| `gait.body_motion(roll=0, pitch=0, yaw=0, heave=0, surge=0, sway=0)` | The body's motion in the walk, on top of the bob (below) |
| `gait.WALK`, `TROT`, `PACE`, `BIPED_WALK` | Gait tables `{role: (touchdown, duty)}`; give your own for other legs (six legs, a limp) |
| `legs={role: part}` | Which part plays which role; by default from the names: `front_leg_left` is `fore_left`, `hind_leg_right` is `hind_right`, `leg_left` is `left` |
| `gait.follow(animation, part, source, lag, scale, ...)` | A passive part repeats another's motion later and smaller (head, tail, ears) |
| `gait.contacts(model, name, {part: (touchdown, duty)}, stride)` | The foot check for any walk, a hand-keyed one too |
| `gait.measured_gait(model, name, parts)` | The gait table read back from a keyed walk |

### The body in the walk

The legs hang from the body, so a tilt keyed on the body afterwards moves
the feet (on the test bear half a degree of pitch slid them 0.6 to 0.8
texel). Give the body's motion to `walk` instead, which solves the legs
under it:

```python
result = gait.walk(mob, walk, gait.WALK, swing=16,
                   body=gait.body_motion(roll=2, pitch=1.5, heave=0.4, surge=0.4, sway=0.3))
```

While a foot is down its sole stays on its spot on the ground, rolling over
its edges (fore and aft, and sideways); the leg tilts on all three axes so
its pivot stays where the body carries it, and what a rigid leg cannot
reach (mostly height) is taken up by moving its pivot in the socket.
Between steps the leg goes over smoothly. Legs may hang from the body or
from the root. Each amount is optional and 0 by default (0 gives exactly
the keys of a walk without `body`); a number is the amplitude each way, in
degrees (roll, pitch, yaw) or texels (heave, surge, sway), phased from the
gait's footfalls:

- **roll** and **sway**, once per cycle: the side with more feet down is up
  (the body vaults over its planted legs and drops towards the swinging
  ones) and the mass moves towards it;
- **yaw**, once per cycle: the nose turns towards the side whose fore foot
  is down (the other shoulder reaches forward);
- **heave**, **pitch** and **surge**, twice per cycle: just after each fore
  footfall (0.05 cycle, the leg taking the weight) the body is lowest and
  the nose lowest, and an eighth of a cycle later the body is furthest back
  (it brakes on landing and pushes off after). Legs without fore and hind
  use every footfall.

A negative amount turns its phase over. For your own shape give any
function of time instead of a number: `roll=wave(2, 1.0, 0.1)`, or any
`f(t)`; it must repeat over the animation. These are on top of the bob,
which the legs' geometry already gives.

| Mob | roll | pitch | heave | surge | sway | yaw |
|---|---|---|---|---|---|---|
| Heavy (bear, cow) | 2 | 1 to 1.5 | 0.3 to 0.4 | 0.3 to 0.5 | 0.2 to 0.3 | 0 to 1 |
| Light (deer, fox) | 1 | 0.5 to 1 | 0.2 | 0.2 | 0.1 | 0 to 1 |

The heavy row was tried on one bear (all feet slide under 0.05 texel, sink
under 0.05); the light row is a guess. Correct them by experience.

With `body`, the result adds per leg its **compensation**: the largest extra
pitch, yaw and splay (degrees) and the extra travel of its pivot in the
socket (texels). Warnings appear above 4 degrees of yaw or splay (a box leg
visibly leans or twists under the body), above 0.75 texel of travel, and
when the leg leaves its socket downward by more than its inset: give less
of what the warning names. The body's keys sit on `bob` (default `body`);
key nothing else on its rotation or position. Head, tail, ears and fur
follow the body as before: `gait.follow(walk, "tail", "body", lag=0.1,
scale=(0, 0, 0.5))` repeats the roll late and smaller, and `curve` adds
their own swings.

**What the body can do in a walk, and what not.** It can roll, pitch, yaw,
heave, surge and sway, by any curve, as long as the legs can follow: about
2 degrees of roll and pitch and half a texel of heave and surge on a bear's
10-texel legs; more makes the legs lean visibly or slide in their sockets
(the warnings). It cannot bend the legs (one box per leg, no knee), turn
the walk into a curve (the game turns the whole mob; a walk is straight),
or change the stride within the cycle. When a contributor asks for more
than that, say so with those limits, offer the largest amounts without
warnings plus more motion on head, tail and fur, and record the request.

Choose the gait from the animal: `WALK` (lateral sequence) for most
four-legged animals walking slowly, bears included; `TROT` for dogs,
horses and deer at medium speed, never bears; `PACE` for camels and
giraffes. The legs must hang straight down at rest and stand on y = 0.
`walk` refuses an animation that already has keys on those parts.

**What the result says.** The first line gives the stride and "the game
must play N seconds of this animation per block walked"; the play data
reads the same stride back from the keys ([layout](layout.md#the-play-data-file)),
so it needs no card table. Per
leg: **slide**, how far the edge a foot stands on moves over the ground
per stance (aim below 0.3 texel); **sink**, the deepest below the ground
(aim below 0.15); **hover**; **swing**, the hip angle range; **socket**, how
far the leg's pivot moves in its parent; **down at** and **duty**, when the
foot lands and its share of the cycle, as `measure` reads them from the
keys (a foot is down while it moves backwards under the body). **Warnings** appear when the fore
and hind leg of one side overlap at the ends of their swing (each at its
extreme angle, so it may warn where the two extremes never coincide), or
when a leg leaves its socket downward by more than its inset into the body
(a gap shows): give a smaller swing, set the legs apart or deeper, or
`bob=None`.

**In the game** a gait is played by the distance walked, one cycle per
stride, so the feet match the ground at any speed; the keys are never
scaled. Each gait has a natural speed, its stride divided by its length,
and the game uses the gait whose natural speed is nearest the mob's, by ratio
([below](#the-gait-changes-with-speed)). While the mob starts and stops,
the gait fades in and out over about a quarter of a second and the feet
slide a little.

### The gait changes with speed

An animal does not move its legs one way at every speed. As it goes
faster it changes gait, and the faster gait has another order of
footfalls; it is not the walk played quicker. A horse walks, trots,
canters and gallops; a bear walks and then lopes; a hare walks a few
steps and otherwise bounds. The fast end is not one thing either: a
canter becomes a gallop as the stride grows, a gallop has a leading leg
the animal changes, some animals gallop in two orders (transverse and
rotary), and a deer may trot, gallop or bound stiff-legged from the same
start.

For the clips this means:

- **`walk`, `trot` and `run` are separate clips**, each with the
  footfall table, stride and body motion of the real animal at that
  speed (`behaviour.md`, `## Gait`: which gait at which speed). Never
  make the run from the walk's table with a longer stride. Write a table
  of your own where the tool has none (a gallop, a bound).
- **The game changes gait while the mob moves.** It picks the clip by
  the mob's speed and fades from one gait to the next over about a
  quarter of a second, keeping the place in the cycle: a mob that starts
  to run passes through walk and trot on the way up and again when it
  slows. Begin every gait's cycle with the same foot landing (the tool's
  tables begin with the left hind foot), so the legs agree during the
  fade.
- **One clip per name.** `run` is the gait the animal uses most at its
  running speed. Another fast gait that makes the animal (a stot, a
  bound next to a gallop) is a motion of its own in the vocabulary, with
  a line in `behaviour.md` on when the animal uses it.

## Poses and timelines

A pose gives parts an offset from rest; parts it does not name stay at rest.

```python
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, twitch, wave

CROUCH = Pose(body=rot(-4), head=rot(3))
_RIGHT = Pose(front_leg_right=rot(-36, 0, 8), ear_right=rot(-12, 0, -6))
REARED = Pose(body=rot(60), head=rot(-42), tail=rot(20)) | _RIGHT | _RIGHT.mirrored()
POSES = {"crouch": CROUCH, "reared": REARED}          # module level: preview and measure find them

def rear(animation):
    t = Timeline(animation)
    t.at(0, REST).at(0.15, CROUCH)
    t.at(0.8, REARED, ease="overshoot", amount=0.05, lag={"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15})
    t.hold(until=2.3, lag={})
    t.at(3, REST)
    t.add("body", "rotation", z=between(wave(1, 1), 0.9, 2.3))     # a sway on top of the poses
    for fit in t.write():
        print(fit)                                                 # while working
```

| Call | Does |
|---|---|
| `rot(x, y, z)`, `pos(x, y, z)`, `scale(s)` or `scale(x, y, z)` | A part's offset: degrees, texels, factors; `+` combines them |
| `Pose(part=..., ...)` | The pose; a plain `(x, y, z)` is a rotation |
| `pose.mirrored()` | Left and right swapped: `_left` and `_right` parts trade, rotation y and z and position x change sign |
| `pose.blend(other, amount)`, `pose \| other` | In between (0 is this pose, 1 the other); both poses' parts, the right one's where both name a part |
| `rot(x, y, z, about=(x, y, z))` | A rotation about that point of the model (at rest) instead of the part's pivot: `body=rot(55, about=(0, 10, 8))` rears about the hind hips. Blends keep the point in place all the way; a pose without a point turns about its neighbour pose's point |
| `REST` | Every part at rest |
| `Timeline(animation, planted=(), ground=False, loose=())` | A one-shot (or a loop) as poses at times; `planted=("hind_leg_right", "hind_leg_left")` keeps those legs' soles on their spot at rest through every pose and blend, solved like the walk against the body as keyed (their own poses only matter for stills). `ground=True`, for lying down and rolling: nothing solid sinks into the ground between the poses. Where the body would, the whole mob is lifted, so it rolls over its own edges; where a leg would, the leg is drawn up into its parent. Flat boxes and the parts named in `loose` are left out; `.lifted` says how far each was moved |
| `.at(time, pose, ease="in_out", amount=0.1, lag={part: seconds})` | Reach the pose at `time` from the previous one; a lag makes that part arrive later |
| `.hold(until)` | Stay in the last pose (each part's lag kept unless `lag=` is given) |
| `.add(part, channel, x=, y=, z=)` | Layer formulas of time on top of a part's channel |
| `.write()` | Key everything; returns one fit per channel (below) |

Eases (the game has no easing curves, so each is realised with extra
keys; counts are the keys a 40-degree move over 1 second costs at the
default tolerance, and 3 to 5 for a 10-degree move over 0.5 seconds):

| Ease | Shape | Keys |
|---|---|---|
| `linear` | constant speed | 1 |
| `in` | starts slow: `1 - cos(pi s / 2)` | 6 |
| `out` | ends slow: `sin(pi s / 2)` | 6 |
| `in_out` (default) | slow at both ends: `(1 - cos(pi s)) / 2` | 7 |
| `overshoot` | passes the pose by `amount` of the move and comes back (back-out) | 7 |
| `settle` | arrives fast, then wobbles: past by `amount`, short by `amount²`, still | 10 |

## Formulas

```python
own_scale(breathe, "body", x=1.015 + wave(0.015, 2), y=1.005 + wave(0.005, 2))   # breathing, period 2 s
curve(sway, "head", "rotation", x=wave(2, 2), y=wave(5, 4))
curve(ear_flick, "ear_right", "rotation", x=twitch(0.05, 25), z=twitch(0.05, -12))  # a gesture of its own
```

| Call | Does |
|---|---|
| `curve(animation, part, channel, x=, y=, z=, tolerance=None)` | Key one channel from a formula per axis: a number, `wave`, `twitch`, or any function of time in seconds; axes left out stay at rest |
| `own_scale(animation, part, x=, y=, z=)` | The part's scale from formulas, its boxes only: the parts hanging from it keep their size and place |
| `wave(amplitude, period, phase=0)` | `amplitude * sin(2 pi (t / period + phase))`; phase in periods |
| `twitch(at, amount, length=0.3)` | A flick from `at`: out to `amount`, a small rebound, still again after `length` |
| `between(f, start, end, fade=0.15)` | `f` faded in after `start` and out before `end` |

Formulas add and scale: `1.015 + wave(0.015, 2)`, `wave(2, 2) + wave(1, 0.5)`.
In a loop every period must divide the length; `curve` refuses a formula
that does not end where it starts. To keep a loop from ticking like a
clock, mix periods that all divide it and shift their phases
([ambients](#ambients)).

## How it is checked

Every channel is sampled densely and keyed twice, with linear keys (the
worst sample added until all are within tolerance) and with catmull-rom keys
(equal pieces between the poses, split further where needed); the one with
fewer keys is written. The keys are then played with the renderer's
sampler, which is the game's, four times as densely as they were fitted,
and tightened until they are within the tolerance: 0.5 degree, 0.05 texel,
0.002 of scale (`Timeline(..., tolerance={"rotation": 0.25})` to change).
Each fit says what was written and how close it plays:

    head rotation: 43 linear keys, plays within 0.49 deg of the intended curve
    tail rotation: 7 catmullrom keys, plays within 0.27 deg of the intended curve, seam kink 0 deg/s

**Loops.** The first and last key are equal. The game's catmull-rom
clamps its neighbours at the first and last key, which would halve the
slope at the seam and kink it; so the two segments at the seam are always
linear, and kept short until the slope across the seam differs by less
than ten times the tolerance per second (the "seam kink").

**The body carries its children.** A part's rotation, position and scale
pass to every part hanging from it: tilt the body and the legs and their
feet go with it. So turn the body about the point that must stay (`about`,
the hips for a rear) and plant the feet that must stay on the ground
(`planted`); on the test bear this kept the hind feet within 0.05 texel of
the ground through a 55-degree rear and a lunge, with no hand-made
in-between poses. To scale a part's own boxes only (breathing), use
`own_scale(animation, "body", x=1.012 + wave(0.012, 2))`: it writes the
inverse scale, and the position that keeps each pivot in place, on the
parts hanging from it (exact for parts without a rest rotation).

Timelines come out with many keys (a few dozen per channel); that is the
price of exact eases, and nobody edits them.

## Look before timing: poses

```sh
python tools/assets.py preview <id> --pose reared            # six views, preview/work/pose_reared.png
python tools/assets.py preview <id> --pose reared --view left
python tools/assets.py measure <id> --pose reared
```

`POSES` at module level in `build.py` is how the tools find poses (they are
not written into the `.bbmodel`). `measure --pose` prints the pose's
offsets, each leg's lowest point (on the ground, below it or lifted) and
boxes of different parts that sink into each other (for a flat plane,
how deep its deepest point is in the other box): those apart at rest
(through each other: fix) and those touching at rest (a turning joint
sinks; look when it is large). Show the reviewer a pose before its timing.

## Clips and gaps

A part that turns far (a head lowered to graze, a neck that strikes, a
body that rears) shows two faults at its joint, at the same moment:

- a **clip** on the side it turns towards: the part sinks deep into its
  neighbour, a head into the chest;
- a **gap** on the side it turns away from: the joint opens, and the
  reviewer looks into the model or through it.

Neither shows at rest, and a strip of frames hides both, so measure every
animation and every pose before you hand it over:
`joints <id> --animation <name>` gives per joint the worst gap and new
penetration with the time and the point, `measure <id> --pose <name>` the
boxes that sink into each other in a pose ([checking](checking.md#joints)).
A gap over half a texel or a new penetration over one texel at a joint
the animation moves is yours to fix before the reviewer sees it; do not
wait for a note. Fix in this order, and measure again after each step.

**1. The pivot.** A pivot at the real joint, inside the overlap of the two
parts, keeps both faults small. If `joints --sweep` already showed a gap
at small angles, the pivot or the overlap is wrong: fix that in the model
first.

**2. A clip: reposition, usually one part in one pose.** Leave the rest
model alone when only one pose of one animation clips. In that pose, move
the part as it turns: a position offset with the rotation (`rot(-55) +
pos(0, -4, 0)`: the head goes down as it tips, not into the chest), a
rotation about a point outside the neighbour (`rot(-55, about=(0, 15,
-16))`), or a smaller angle on this part with the remainder on its parent.
Change that one pose; the other animations keep their numbers.

**3. A gap: hidden filler.** Put a box where the gap opens, inside the
model at rest: buried in its neighbours, so nothing of it shows at rest,
and what the reviewer sees when the head moves away is the filler's
surface, not a hole. The usual one is a neck block inside the chest
behind the head. It hangs from the part that stays (the body), or is a
part of its own (step 4), and it never leaves the outline: it is surface
behind an opening joint, not a part that pops out
([style guide](../../style/style-guide.md#animation)). `joints` lists it
under "buried cubes" at rest, which is expected for a filler; say in a
comment in `build.py` what it is for. It is a model change made in the
animation stage: rebuild with `build <id> --compare`, and paint its faces
like the surface around the joint, since they are what shows.

**4. A large gap: a filler that moves at its own rate.** On a large
animal with a long reach (a bison grazing), a still filler is not enough:
the head turns so far that it leaves the block behind, or the block's end
comes out of the chest. Make the filler a part of its own with its pivot
deeper in the body, and turn it by a share of the head's angle, about a
half to two thirds, and a little later or earlier than the head. The bend
is then spread over two joints, the head no longer drops as sharply, and
the gap closes the way a neck does:

```python
# the neck: its own part, inside the chest at rest; while grazing it tilts about half as far
# as the head, so it fills the gap without its end leaving the chest
neck = body.add(Part("neck", pivot=(0, 14, -9)))
neck.add(Box("neck", (8, 8, 7))).at((-4, 14, -16))
head = body.add(Part("head", pivot=(0, 20, -15)))

GRAZING = Pose(head=rot(-55, about=(0, 15, -16)) + pos(0, -4, 0), neck=rot(-33) + pos(0, 0, -2))
```

([mobs/bison/build.py](../../mobs/bison/build.py) is the whole of it.) Tune
the share and the filler's `lag` on the timeline until `joints` shows no
gap through the whole move, not only at its end: the worst moment is
often halfway.

When neither a reposition nor a filler closes it within the animal's
anatomy, the pose asks for more than box parts can do. Say so on the
page with the numbers and offer the largest move that stays closed
([objections](../../AGENTS.md#notes-and-objections)).

## Checking an animation

- `python tools/assets.py measure <id> --animation <name>` prints rotations
  and foot heights per frame. For `walk`, `trot` and `run` it adds the
  foot contacts as `gait.contacts` measures them (a foot counts as down
  while its lowest corner moves backwards under the body), at the stride
  read from the keys (or the card's table, where it still has one).
- `python tools/assets.py preview <id> --animation <name>` renders the strip.

## Fine-tuning for feel

Fine-tuning means changing the description and building again: the swing,
lift, gait table and body motion of the walk; a pose's angles; a time; an ease and its
amount; a lag; a formula's amplitude or period. Measure after each change
and answer the reviewer in those terms ("tail lag 0.1 -> 0.2 s; reared body
60 -> 55 degrees"). Do not edit generated keys and do not add `.key()`
calls to a channel a tool keyed (the tools refuse a channel that already
has keys). On a walk, keep the stance as the tool made it: the planted feet
depend on it.
