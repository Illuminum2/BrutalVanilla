# sniff

A gesture: the nose lifts and works the air in quick small nods
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

General knowledge: an otter lifts its nose and sniffs the air often; a badger sniffs with the
nose dipped towards the ground. Up or down follows where the animal finds what it smells for.

The head lifts a little, the nose working in quick small nods; whiskered
animals move the snout and whiskers with it (from memory).

A bear (polar bear) lifts the head into the wind and works the nose in a
few quick small nods; the body does not move. From memory and general
knowledge of bears scenting.

Scavengers and carnivores test the wind many times an hour without
stopping what they do: the nose comes up a little and twitches (general
knowledge).

From memory: a short lift of the head, two or three quick small nods.
A badger sniffs nose down at the ground instead.

General knowledge, not checked against footage here: a rabbit, hare or
other small grazer that catches a scent raises the nose a little and
works it, the head bobbing in small quick nods, then lowers it again
without stopping what it does. The constant nose twitch of a rabbit is
smaller than a texel and is not modelled.

Dire wolf (2026-12): From general knowledge: a dog or wolf lifts its nose a little and takes
several quick short sniffs, the head bobbing slightly with each; a
badger dips the nose to the ground instead.

## Shape

- The otter's 1.2 s: `curve(anim, "head", "rotation", x=between(7 + wave(2, 0.2), 0.0, 1.2,
  fade=0.35))`: up 7 degrees, three nods of 2.
- The badger's 1.4 s, down: `x=between(-9 + wave(2.5, 0.2), 0.0, 1.4, fade=0.4)`.
- `sniff = { every = [6, 20] }`.

About 1.2 s, rest to rest; `every = [8, 25]` for a large animal.

```python
lift = lambda t: 6 * np.sin(np.pi * t / length) ** 2                  # up and down again, still at both ends
nodding = lambda t: (t >= 0.3) & (t <= 0.9)
nods = lambda t: np.where(nodding(t), 2 * np.sin(2 * np.pi * t / 0.3), 0.0)
curve(anim, "head", "rotation", x=lambda t: lift(t) + nods(t))
curve(anim, "jaw", "rotation", x=lambda t: np.where(nodding(t), -2 * np.sin(2 * np.pi * t / 0.3) ** 2, 0.0))
```

The polar bear's, 1.1 s, the head only:

- the lift: `9 * sin(pi * s / 1.1) ** 2` degrees of pitch (nose up), rest
  to rest;
- three nods of 2 degrees on top, 0.2 s each, from 0.3 to 0.9 s.

```toml
[play]
sniff = { every = [6, 20] }
```

The hyena's, 1.2 s, head only:

```python
anim = mob.animation("sniff", 1.2, "once")
curve(anim, "head", "rotation", x=between(6 + wave(2, 0.2), 0.0, 1.2, fade=0.35))
```

- The nose up 6 degrees (+x lifts it on the head), three nods of 2
  degrees at 0.2 s each, faded in and out so it starts and ends at rest.
- `every = [6, 20]` in `[play]`.
- The badger dips the nose to the ground instead (`-9 + wave(2.5, 0.2)`);
  which way follows where the animal smells.

One formula on the head's pitch, rest to rest:
`between(7 + wave(2.5, 0.25), 0.0, 1.2, fade=0.35)` for a cat lifting
its nose (positive is up); the badger's dips with `-9 + wave(2.5, 0.2)`
over 1.4 s. `every = [6, 20]` in `[play]`.

One clip of about 1 s on the head alone:

```python
anim = mob.animation("sniff", 1.0, "once")
lift = lambda s: 6 * np.sin(np.pi * np.clip((s - 0.05) / 0.9, 0, 1))      # up 6 degrees and back, rest to rest
curve(anim, "head", "rotation", x=lambda s: lift(s) + between(wave(2, 0.2), 0.25, 0.8, fade=0.08)(s))
```

- On a head that reaches forward from its pivot, +x lifts the nose.
- The nods (2 degrees, 0.2 s) sit inside the lift with their own fade,
  so the clip starts and ends exactly at rest.
- `every = [6, 20]` in the card's `[play]`.

Dire wolf (2026-12): The head alone, rest to rest. The dire wolf's, 1.2 s:

```python
anim = mob.animation("sniff", 1.2, "once")
curve(anim, "head", "rotation", x=between(7 + wave(2, 0.2), 0.0, 1.2, fade=0.35))
```

- The nose up 7 degrees with small nods of 2 at 5 per second; the badger
  takes the nose down 9 instead (`-9 + wave(2.5, 0.2)` over 1.4 s).
- `every = [6, 20]`.
## A trunk

A mammoth or an elephant smells with the trunk, not the head (from
memory): it raises the trunk forward and up into an S, the tip turned to
the wind and twitching; the head lifts only a little. Woolly mammoth
(2026-12), 2 s:

```python
for part, angle in (("trunk_1", 55), ("trunk_2", 35), ("trunk_3", -40)):
    curve(anim, part, "rotation", x=twitch(0.05, angle, length=1.8))
curve(anim, "trunk_4", "rotation", x=twitch(0.05, 30, length=1.8), z=between(wave(8, 0.25), 0.6, 1.3, fade=0.1))
curve(anim, "head", "rotation", x=twitch(0.1, 6, length=1.7))
```

- The S: root and second segment forward and up, the third back, the tip
  forward again.
- The tip's twitching is about z, so it does not fight the lift's x: one
  channel, one source (a second curve on the same channel is refused).
- `every = [6, 16]`.

### Domestic pig

From memory: pigs and boars lift the snout a little and work it in two
or three quick small nods, often while standing near something new (a
player); the head comes back down after it.

One clip of 1 s, head only, rest to rest:

```python
lift = Curve(lambda t: 8 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)    # up 8 degrees and down again
curve(anim, "head", "rotation", x=lift + between(wave(2, 0.25), 0.2, 0.8, fade=0.1))
```

The wild boar lifts 6 degrees, the domestic pig 8. `every = [6, 20]` in
`[play]`.

## What went wrong before

Nothing yet.

- **A Python `if` in a formula** (walrus, 2026-12): formulas are called
  with arrays of times, so `if t > 0.3` raised an error. Use `np.where`,
  and switch a wave on where it is at 0, so nothing jumps.

## Examples

None the owner has called good yet.

The badger's and the ocelot's (2026-12), neither called good by the
owner yet.

Dire wolf (2026-12): None the owner has called good yet: the badger's and the dire wolf's.
