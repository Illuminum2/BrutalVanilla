# pounce

An action: crouch, wiggle, a leap with the front paws reaching, landing
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: from the stalk the cat sinks into a crouch,
the hind feet treading and the rump wiggling side to side for a second
or two, the tail tip twitching; then a short low leap, the hind legs
pushing off, the front legs reaching forward and down, the paws landing
first, pinning.

- **Cats** gather low with the hind feet under them, wiggle the hind end
  (treading the hind feet) while they judge the distance, then push off
  with the hind legs; the forelegs reach forward with the claws out to
  grab, the body nearly level in the air; they land on the forepaws, the
  hind feet following (general knowledge; a tiger's leap is low and long
  against a house cat's).

- **Cats** (lynx): a crouch with the hind-end wiggle, then a long, low
  leap at the prey, the forelegs reaching forward.
- **Foxes mousing** (fennec, red fox; from the fennec's references and
  general knowledge, not measured): the fox stops over a sound under
  the snow or sand, head down and ears forward, tips the head to place
  it, then jumps steeply up and comes down nose and front paws first.
  No wiggle: the hold is the listening.

From memory: a cat gathers low, treads with its hind feet (the wiggle),
pushes off, flies with the forelegs reaching and lands on the forepaws.
A bear's fishing pounce is the same name with a wait in the current.

From memory, not checked against references: a crouch, the hind end
wiggling, a push off both hind legs with the forelegs reaching, the
landing on the forepaws nose down.

From memory of big cats: it gathers low with the hind feet under it,
often wiggling the hind end, then pushes off with the hind legs; the
forelegs reach forward to grab, it lands on the forepaws. Large cats
drag prey down rather than landing on top, so the leap is short and low.

## Shape

The domestic cat's 3.0 s, on [leap](leap.md)'s arc:

1. **Crouch**, 0 to 0.4 s: body `pos(0, -2 k, 0.5 k)`, legs
   `pos(0, 2 k, 0)` (drawn up into it), head low and level, ears
   forward, tail low.
2. **Wiggle**, 0.45 to 1.75 s (loop section 0.6 to 1.6 s): the rump's
   yaw `wave(5, 0.25)`, the tail's sections following with more and
   later (6, 8, 12 degrees; phase -0.1, -0.15, -0.2), all faded in and
   out with `between(..., 0.45, 1.75, fade=0.1)`.
3. **Leap**, take-off at 1.9 s: body pitched up about the hind hips
   (`rot(18)`), the ears flat, the front legs `rot(55)` forward.
4. **Air**, 1.9 to 2.3 s: a parabola of 5 k texels (`g` = 250 texels
   per second squared, a quick light cat); the body levels at 2.06 s and
   tips forward at 2.2 s, front legs reaching (`rot(35)`).
5. **Land**, 2.3 s: the front paws first, the body tipped down about
   them; stand up by 2.8 s (`ease="settle"`), leaving room for the
   tail's lag before the clip ends at 3.0 s.

Claim the ears and the tail; the body is the timeline's.

The tiger's, 3.8 s, `Timeline(ground=True)`:

1. **Gather**, 0 to 0.45 s: `CROUCH` (body 2 down and 1 back, legs folded).
2. **The wiggle**, the loop section 0.75 to 1.95 s: the body's yaw
   `wave(2.5, 0.3)` and the tail tip's `wave(14, 0.3, -0.15)`, four rounds.
3. **The leap**, 2.3 to 2.85 s: `LEAP` (body up 20 about the hind hips),
   `AIR`, `REACH`; the body's height a parabola,
   `5 * (1 - ((t - 2.3 - h) / h) ** 2)` with h half the flight: 5 texels
   in 0.55 s.
4. **Landing**, 2.85 s: `LAND` (front down 8 about the fore hips), ease
   `in`; `settle` back to rest by 3.5 s.

```toml
pounce = { loop = [0.75, 1.95], claims = ["ear_right", "ear_left", "tail", "tail_mid", "tail_tip"] }
```

A hop on the spot: the game moves the mob, the clip only lifts the body
in a thrown arc (`arc(s)`, g about 210 texels/s², `8 h / T²`).

1. **Way in**, 0.3 s: the crouch, legs drawn up into the body
   (`legs(rot(5) + pos(0, 1, 0), ...)`), head down, ears forward.
2. **Hold**, the loop section, about 1 s: what precedes the leap (the
   cat's wiggle, the fox's head tipping `z=wave(7, 1.0)`).
3. **Way out**: the push (ease `in`, body nose up about the hind hips),
   the air (nose down), the landing front first (body about the front
   hips), a short hold with the nose in the ground, `settle` to rest.

```toml
[play]
pounce = { loop = [0.45, 1.45], claims = ["ear_right", "ear_left", "tail", "tail_tip"] }
```

- `Timeline(anim, ground=True)`: the crouch and the landing pass below
  the ground otherwise.
- A tail that droops at rest goes into the ground in the crouch: lift
  it (`tail=rot(-10)`), do not drop it (fennec).

The lynx's poses, scaled: the lion's (legs 10 long) takes the lynx's
(legs 7) positions times 1.4, the rotations unchanged.

1. **Way in**, to 0.5 s: `crouch`, the legs drawn up into the body
   (`rot(6.5) + pos(0, 2.4, 0)` on the lion) as bent knees.
2. **Hold** (loop 0.6 to 1.8 s): the body's yaw `wave(2, 0.3)` and the
   tail tip `wave(12, 0.3)`, the hind end treading.
3. **Way out**: leap at 2.0 s (ease `in`), air, reach, land at 2.5 s, the
   body's height a thrown arc (`LEAP_HEIGHT` 6 texels on the lion), rest
   with a `settle` at 3.05 s. `Timeline(ground=True, loose=("tail",
   "tail_tip"))`.

The lynx's, 3 s: crouch 0 to 0.4 s; the wiggle as the loop section
(0.6 to 1.6 s, `between(wave(3, 0.25), ...)` on the body's yaw, the tail
following); take-off 1.9 s, ease `in`; flight with the forelegs reaching;
touchdown 0.4 s later; `settle` back to rest by 2.8 s. The body's height
in the flight is a thrown body's parabola added on the timeline
(`g = 8 h / T^2`, about 210 texels/s^2 for both cats).

Scale every vertical offset (the crouch, the legs drawn up into the body)
with the legs' length below the body, so the clip fits forms with
shorter legs: the ocelot keeps its poses in `make_poses(frame)` with `k`
= the legs' length against the adult's.

The sabre-toothed tiger's, 3.8 s (after the tiger's in PR #124):

1. **Gather**, to 0.45 s: crouch, legs drawn up into the body (`pos(0, 2.2, 0)`).
2. **The wiggle**, the loop section 0.75 to 1.95 s: the body's yaw
   `between(wave(2.5, 0.3), 0.6, 2.1, fade=0.1)`, four wiggles.
3. **Leap**, 2.3 to 2.85 s: the body turned up about the hind hips, then
   a thrown body's arc, `K() * LEAP_HEIGHT * (1 - ((s - mid) / half) ** 2)`;
   4 texels for a heavy cat, 5 for the tiger.
4. **Land and settle**, to 3.5 s, ease `settle`.

```toml
[play]
pounce = { loop = [0.75, 1.95], claims = ["ear_right", "ear_left", "tail"] }
```

- `Timeline(..., ground=True)` keeps the crouch and the landing out of
  the ground.

## What went wrong before

- **A notch between neck and body in the pin** (brown bear, 2026-12): the
  head turned 40 degrees down and slid 2.5 forward stood 4 texels out of
  the chest at its top back edge. The front 11 degrees down (was 3) and
  the head 20, offset so that this edge stays in the chest, close it with
  the mouth as low. Write that offset out in `pos(...)`: an `about=` on
  the pin's head also moved the head 0.6 texel in the watching pose
  before it, as the timeline takes the point over to its neighbours.
- **A lag past the clip's end** (domestic cat, 2026-12): the tail tip's
  0.18 s lag ran past the clip's end. Put the last pose at least the
  longest lag before the end.

- tiger: the forelegs swinging forward ran 1.5 texels into the head in
  `LEAP` and `AIR`; lifting the head 1.2 to 1.5 texels in those poses
  (`head=rot(-14) + pos(0, 1.5, -0.5)`) lets the paws pass under it
  (`joints`).
- tiger: the game moves the mob; the leap's travel is not keyed.

Nothing yet from a reviewer.

- **A lag past the loop's start kinks the seam** (lion): the tail tip
  lagged 0.18 s arrived at 0.68 s, after the loop start 0.6. Give the
  crouch short lags so every part is there before the loop; moving the
  loop later made the hold shorter than a third of the way out, which
  `check` warns about.

Nothing yet.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `pounce`).

The lynx's and the ocelot's (2026-12), neither called good by the owner
yet.
