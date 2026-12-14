# swim

Moving through water ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09, from the
otter, with the beaver's before it.

## What the animal does

From memory (Fish 1994 on the river otter): at the surface a semi-aquatic mammal paddles with the
hind feet in turn, the front paws tucked to the chest; fast under water the otter's legs lie back
and body and tail undulate up and down. A beaver paddles with the hind feet and steers with the tail.

Depends on the animal (Wikipedia, from memory for the details):

- **Phocids and the walrus**: drive with side-to-side sweeps of the hind
  flippers and the rear body; the fore flippers lie back along the flanks
  and only steer.
- **Sea lions**: drive with the fore flippers, the hind flippers steer.
- **Swimming land mammals** (bear, deer): a dog paddle with all four legs,
  the head held up.

- **Swimming mammals** (tigers, bears, deer) paddle: the forelegs reach
  forward and pull down and back in turn, the hind legs kick behind,
  smaller; the body lies level and low, the head held up with the nose out
  of the water; the tail trails back (general knowledge; tigers swim well
  and often).

- **Crocodile**, **beaver**: the tail sweeps, the legs lie back.
- **Seals** (phocids): the hips and hind flippers sweep side to side,
  the flippers later and wider; the fore flippers lie against the body
  and only steer (general knowledge).

Each swimmer moves its own way; take it from `behaviour.md`:

- **Fish** bend the body and beat the tail fin; the paired fins steer
  ([animating](../animating.md#what-a-gait-claims)).
- **Swimmers on legs whose tail drives them** (beaver, crocodile) beat
  the tail; the legs fold or paddle.
- **The hippopotamus** does not swim: it walks and bounces along the
  bottom, slow pushes with long floating phases between them
  (Wikipedia "Common hippopotamus": "walk or bounce along the bottom").

- A fish (pike) bends side to side: a wave in yaw from the middle of the
  body to the tail fin.
- A whale or dolphin (orca) bends up and down: the flat fluke beats in
  pitch, the head and front body almost still. From memory and the
  orca's references; a cruising orca beats about once per 1 to 1.5 s.

General knowledge: a gull or duck floats high and level on the water and paddles with the feet in turn under the body; the body bobs a little with each push, the tail is held up.

From memory and the literature, not measured here: fish swim with a wave
that grows towards the tail. A pike (sub-carangiform) bends its rear
half; a white shark or tuna (near thunniform) keeps the front stiff and
sweeps the rear third and the tail. Big fish beat slowly: a cruising
white shark about one sweep each way in 2 s at about 1 m/s.

Differs by animal; take it from `behaviour.md`:

- Brown bear: a dog paddle, all four legs in walk order, the head held up.
- Polar bear: the big forepaws stroke in turn, the hind legs trail
  together straight back and steer; only the head and a strip of the
  back show (Wikipedia, Polar bear).

A frog (general knowledge): legs stretched out behind in the glide; the
hind legs draw up and kick back together, the arms swept back along the
body or paddling a little.

- **Sea turtles** (green sea turtle) fly underwater: both front flippers
  beat together, down and back on the power stroke with a twist, up and
  forward on the recovery; the hind flippers trail and steer. About one
  stroke in 2 s cruising (memory and Commons footage).
- **Crocodiles, beavers**: the tail drives, the legs lie back
  (their `behaviour.md`).

General knowledge: a four-legged swimmer without a driving tail
(capybara, deer, bear, dog) paddles with all four legs in diagonal
pairs, the body level and low, the nose held up. Animals with a strong
tail (beaver, crocodile) drive with the hind feet or the tail instead;
fish bend the body.

- **Beavers** paddle with the hind feet in turn, the front paws tucked.
- **Sloths** swim a slow front crawl with the long arms, the head held
  up, the hind legs trailing.

Which limbs drive differs by animal (general knowledge and Wikipedia):

- **Beaver**: the hind feet paddle in turn, the front paws tucked to the
  chest; the tail steers.
- **Platypus**: the front feet row in turn, alternate strokes; the hind
  feet trail back and splayed and, with the flat tail, steer. Eyes and
  ears are shut under water (a texture matter, not a key).
- **Crocodile**: the tail drives, the legs lie back against the body.

## Shape

The otter's 1 s loop, every formula with a period of 1 s so it closes:

- hind legs `x=-30 + wave(25, 1.0)`, the left half a period later (`phase 0.5`);
- front legs tucked back, `x=-60 + wave(3, 1.0)`;
- body `x=wave(2, 1.0)`; head held up against it, `x=8 + wave(-2, 1.0, 0.05)`;
- the undulation runs back: tail `x=-12 + wave(8, 1.0, -0.15)`, tip `x=wave(12, 1.0, -0.3)`.

```toml
[play]
swim = { claims = ["tail", "tail_tip"] }   # the tail drives it
```

A loop of one sweep, 2 s for a large pinniped:

```python
curve(anim, "body", "rotation", y=wave(2, length, 0.5))
curve(anim, "head", "rotation", y=wave(2, length, 0))          # against the body's sway: the head stays on course
curve(anim, "body_rear", "rotation", y=wave(7, length, 0))
for side in ("right", "left"):
    curve(anim, f"hind_leg_{side}", "rotation", x=-80, y=wave(8, length, -0.12))   # turned back, sweeping late
    curve(anim, f"front_leg_{side}", "rotation", x=-60 + wave(4, length, 0.25), z=40 if side == "right" else -40)
    curve(anim, f"front_leg_{side}", "position", x=1 if side == "right" else -1)
```

- The swim claims the legs and the parts that carry it (body, body_rear).
- The hind flippers turned back (x -80 on the leg, -90 on the flipper)
  make the tail end of the body.

The tiger's, 1.2 s, written as formulas (the game plays it by distance in
water):

```python
curve(anim, "front_leg_right", "rotation", x=15 + wave(35, 1.2, 0.0))
curve(anim, "front_leg_left", "rotation", x=15 + wave(35, 1.2, 0.5))
curve(anim, "hind_leg_right", "rotation", x=-25 + wave(25, 1.2, 0.25))
curve(anim, "hind_leg_left", "rotation", x=-25 + wave(25, 1.2, 0.75))
curve(anim, "body", "rotation", x=3, z=wave(1.5, 1.2, 0.1))     # front a little higher
curve(anim, "head", "rotation", x=10 + wave(1.5, 0.6, -0.05))  # nose up
curve(anim, "tail", "rotation", x=-50, y=wave(6, 1.2, -0.2))   # straight back, swaying
```

The grey seal's, a loop of 1.2 s:

```python
curve(anim, "body", "rotation", y=wave(3, 1.2, 0.5))           # the chest against the sweep
curve(anim, "neck", "rotation", y=wave(2, 1.2, 0.0))           # holds the head steady
curve(anim, "hips", "rotation", y=wave(12, 1.2, 0.0))
curve(anim, "hind_leg_right", "rotation", x=-8, y=wave(18, 1.2, -0.12))   # and the left alike
curve(anim, "front_leg_right", "rotation", x=-50)              # back against the body
```

`[play]` adds what drives it to the claims:
`swim = { claims = ["hips", "hind_leg_right", "hind_leg_left"] }`.

The hippopotamus's, 1.8 s, a loop, played by time (no stride):

- `gait.walk` with the walk's footfall order but a duty factor of 0.35
  (the feet are off the bottom most of the cycle) and a wide swing, 22
  degrees on 12-texel legs;
- `body=gait.body_motion(pitch=2, heave=1.2, surge=0.4)`: the body rises
  after each push and sinks again, more than in any walk;
- the head level with a small nod (`wave(3, 0.9, 0.15)`), the ears laid
  back 20 degrees, the tail swinging slowly.

Keep its cycle starting with the left hind foot like the walk's, so the
fade from walk to swim at the water's edge keeps the legs in step.

One loop of one beat. The wave grows towards the tail and arrives later
the further back the part is:

```python
WAVE = {"body": (1.5, 0.0), "tail": (9, 0.15), "tail_fin": (16, 0.30)}   # amplitude, phase lag
for part, (amount, lag) in WAVE.items():
    curve(anim, part, "rotation", x=wave(amount, BEAT, -lag))            # x for a whale, y for a fish
```

The paired fins are held a little out and barely move; the head bobs a
hair against the tail (the orca's 0.8 degrees, half a beat off).

```toml
[play]
swim = { claims = ["tail_fin", "fin_right", "fin_left"] }
```

A loop of formulas, no gait tool (swim is played by time):

```python
length = 0.9
curve(anim, "body", "rotation", x=-PERCH + 3 + wave(1.5, length / 2))   # levelled from the perch
curve(anim, "body", "position", y=wave(0.15, length / 2))
curve(anim, "head", "rotation", x=PERCH - 3 - wave(1.5, length / 2))   # held level
curve(anim, "tail", "rotation", x=-8 + wave(2, length / 2, 0.2))
curve(anim, "leg_right", "rotation", x=-10 + wave(28, length))
curve(anim, "leg_left", "rotation", x=-10 + wave(28, length, 0.5))
```

- Claim the body in `[play]` (`swim = { claims = ["body"] }`) when the swim levels it.

A loop of one beat; each part a `wave` with a growing amplitude and a
later phase towards the tail:

```python
WAVE = {"body": (2, 0.0), "tail": (10, 0.15), "tail_fin": (16, 0.30)}   # degrees, lag
for part, (amount, lag) in WAVE.items():
    curve(anim, part, "rotation", y=wave(amount, beat, -lag))
curve(anim, "head", "rotation", y=wave(-1, beat))   # the head steadies against the sweep
```

- Claims the tail fin and the paired fins, never the body or the tail
  ([what a gait claims](../animating.md#what-a-gait-claims)).
- The stiffer the swimmer, the smaller the body's share: pike body 3 of
  18, white shark 2 of 16.

The polar bear's, 1.2 s a cycle (both strokes), all formulas:

- `front_leg_left`, `front_leg_right`: `x = 12 + wave(32, 1.2, -phase)`,
  phases 0 and 0.5;
- hind legs: `x = -50 + wave(4, 0.6)`, `z = +-3`: trailing back, a small
  flutter;
- body: `x = 2 + wave(1, 0.6)`, `z = wave(2, 1.2)` (a roll with each
  stroke); head `x = 10 + wave(2, 0.6)`: held up.

The common frog's, 1.4 s a loop:

- 0 to 0.35 s: the glide, hind legs stretched back (hip -165), arms swept
  back (-50).
- to 0.85 s: the hind legs draw up (hip -75, heel +20), the arms reach
  forward (+25), a little ahead of the legs.
- to 1.15 s: the kick, eased at both ends, the arms paddling back with it.
- to 1.4 s: the glide again.

The tadpole's tail waves (`wave(25, 0.7)` of yaw); the adult's tail
group is empty. The card claims `tail` for `swim`.

The green sea turtle's, a 2 s loop of formulas only:

```python
curve(anim, "front_leg_right", "rotation", x=wave(12, 2.0, 0.25), y=wave(-22, 2.0), z=wave(35, 2.0, 0.25))
curve(anim, "hind_leg_right", "rotation", x=wave(-8, 2.0, 0.35), y=wave(6, 2.0, 0.35))   # trail, late
curve(anim, "body", "position", y=wave(-0.6, 2.0, 0.25))                                 # bobs against the stroke
```

The left side mirrors yaw and roll. The flippers are legs of the rig, so
the gait claims them without a `[play]` line.

A loop of formulas, not `gait.walk`: no foot touches the ground.

```python
anim = mob.animation("swim", 1.0, "loop")
for leg, phase in (("front_leg_right", 0.0), ("hind_leg_left", 0.0),
                   ("front_leg_left", 0.5), ("hind_leg_right", 0.5)):
    curve(anim, leg, "rotation", x=wave(30, 1.0, phase))     # diagonal pairs
curve(anim, "body", "rotation", z=wave(1.5, 1.0, 0.1))       # a small roll with the strokes
curve(anim, "head", "rotation", x=8 + wave(1.5, 0.5, -0.1))  # nose up
```

- The game floats the mob; the clip does not move the body down.
- A tail that steers or drives is claimed in `[play]`
  ([what a gait claims](../animating.md#what-a-gait-claims)); a mob
  paddling with its legs alone needs no line.

A float pose held for the loop (the body a little nose up and lifted by
a texel, the head up), with the stroke as formulas: on the sloth each arm
`x = 8 + wave(22, 2.4, phase)` and a yaw a quarter period later, the
two arms half a cycle apart; the hind legs `wave(8, ...)`, the body
rolling 3 degrees with the strokes.

Played by time, not distance: a loop whose limbs stroke on formulas over
a held pose. The platypus's, 0.8 s:

```python
SWIMMING = TRAIL | PADDLE | PADDLE.mirrored()     # hind feet rot(-70, 0, 20), tail level, paddles splayed out 35
curve(anim, "front_leg_right", "rotation", x=-10 + wave(40, 0.8), z=35 + wave(8, 0.8, 0.25))
curve(anim, "front_leg_left", "rotation", x=-10 + wave(40, 0.8, 0.5), z=-35 + wave(-8, 0.8, 0.75))
curve(anim, "body", "rotation", y=wave(2, 0.8, 0.25))          # a little yaw with each stroke
curve(anim, "tail", "rotation", x=-15 + wave(3, 0.8, -0.1), y=wave(6, 0.8, 0.1))
```

- Claims: legs are claimed by the gait anyway; add the tail only where it
  drives (beaver, crocodile), not where it only steers (platypus).
- The splay (z) of a paddle that rows makes the stroke read from above;
  a stroke in pitch alone hides under the body on a low mob.

## What went wrong before

Nothing yet.

- **Fore flippers laid flat against the flanks went through the chest**
  (walrus, 2026-12): `joints` showed a new penetration of the fore legs
  into the body. Spread out 40 degrees, swung back 60, and 1 texel out
  from the side, they clear it.

- tiger: the signs went the wrong way first (head −12, body −3: nose and
  front down). The head lifts the nose with +x and the body lifts the
  front with +x ([vocabulary](../../vocabulary.md)).
- tiger: a form with a bigger head for its body (the cub) gets the
  forepaws 1.35 texels into the skull at full reach; a texel of head lift
  in that form clears it (`joints`).

- Orca: a strike that keys the tail fin moves a part `swim` claims, so
  `check` refuses its `travel`. Let the fluke ride on the bending tail.

- polar_bear: trailing hind legs at -62 degrees and a 38-degree stroke
  pushed the legs' tops 2 texels into the body (`joints`); -50 and 32
  brought them to the brown bear's 1.4.

- A kick of 0.14 s, eased only at its end, read as abrupt; 0.3 s eased
  at both ends was asked for (common frog, note 16).
- Arms held still read as dead weight; the contributor wanted them to
  paddle with the kick.

## Examples

None the owner has called good yet: the otter's and the beaver's (`mobs/<id>/build.py`, `swim`).

None approved by the owner yet.

None called good by the owner yet.

- The pike (`mobs/northern_pike/build.py`): 1 s beat, fins folded back.
- The white shark (2026-12, `mobs/great_white_shark/build.py`): 2 s
  beat, pectorals held out and rolling 2 degrees; shipped without notes
  on the swim.

None called good by the owner yet. The beaver's (`mobs/eurasian_beaver/build.py`),
hind feet; the platypus's (`mobs/platypus/build.py`), front feet.
