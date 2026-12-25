# browse

An action: eating leaves, shoots or tall plants above the ground while
standing ([vocabulary](../../../style/animations.toml),
[actions and loop sections](../animating.md#actions-and-loop-sections)).
Draft, 2026-12-09.

## What the animal does

From what is known of the animals, not measured: a deer or moose bends
or lifts its neck to the shrub and pulls with its lips; an elephant
lifts its head a little and reaches up with the trunk, curls the tip
round a branch, pulls or strips it, and brings the bunch to its mouth.

- **Giraffes**: the neck stands up and reaches, the head tilts nose up
  into the branches; the tongue and lips strip leaves, the head tugs back,
  then chews (Wikipedia, from memory of footage).
- **Moose, deer**: the neck and head go to a shrub at about their own
  height; tugs and chewing.

Browsers with a long neck reach with the head. A sloth reaches with one
arm instead: it hooks a twig with its claws and pulls it to the mouth,
then chews.

General knowledge: a browser reaches its neck up or out to the branch,
pulls with the head and chews. A camel chews with the lower jaw
grinding from side to side; deer and moose bend only the neck down to a
shrub or tall grass.

## Shape

The african_bush_elephant's, 6 s, head and trunk only:

1. **Way in**, 0 to 1.2 s: head up 14 degrees, the trunk reaching up and
   forward (segments +70, +45, +30 from hanging).
2. **The hold**, 1.2 to 4.7 s, one mouthful: the tip curls round the
   branch (0.4 s), pulls down (0.6 s), the trunk curls under to the
   mouth (0.7 s), chewing nods of 1.2 degrees in 0.3 s (0.6 s), and up to
   the branch again (1.0 s), ending in the pose it began with.
3. **Way out**, to 5.8 s: back to rest, the trunk's segments lagging
   0.05 s each.

```toml
[play]
browse = { loop = [1.2, 4.7], claims = ["head", "trunk_1", "trunk_2", "trunk_3", "trunk_4"] }
```

- A trunk of hanging segments curls to the mouth in a tight U: down from
  the face, back under the head, up into the lip. Swing the top segment
  forward 12 degrees so the U stays in front of the chest, and pass
  through a pose with the trunk swung forward (`SWING`: +25, -45, -45)
  on the way there and back.
- Head and trunk only, so it may play over the walk.

The reticulated giraffe's 5.6 s (the moose's is shorter, its neck lower):

1. **Way in**, 0 to 1.2 s: neck +14, upper neck +8, head +30 degrees
   (nose up), ears late.
2. **Pulls and chewing**, the loop section, 1.4 to 4.2 s: two pulls of
   1.4 s (the head 6 degrees back down in 0.5 s, then up again); the jaw
   opens and closes once in 0.6 s throughout: `4 + wave(4, 0.6)`.
3. **Way out**, 4.2 to 5.4 s.

- Legs and body are not keyed, so it can play over the walk. It claims
  the neck, head and jaw.

The sloth's, 9 s: the arm out and up (way in, 1.6 s), then the loop
section 1.6 to 7.6 s with two pulls, each 1.4 s to the mouth, 1 s of
chewing nods (`wave(2.5, 0.5)` on the head's pitch) and 0.6 s back out;
then back to rest (1.4 s). Claims the arm and the head only, so the
other limbs may go on with whatever holds them.

The dromedary's 5.0 s: the neck up and out in 1.0 s (the lower neck
30 up, the upper neck 8 forward, the head 14 down to stay level), hold;
the loop section 1.2 to 4.0 s: two pulls of 1.4 s (the head back up 8
degrees, the neck 3 down) and four chews of 0.7 s on the jaw
(`y=wave(6, 0.7)`, `z=wave(2, 0.7, 0.25)`, full from 1.0 to 4.3 s so
both ends of the section match); back to rest by 4.9 s.

The moose's (`mobs/moose/build.py`, `browse`) bends the neck down
instead, with chewing on the muzzle.

- Claim only the neck, head and jaw: the legs and body stay free, so it
  plays over standing and the walk.
- The chew's period must divide the loop section, or the seam jumps.

## What went wrong before

- **The trunk's U in the chest** (african_bush_elephant, 2026-12): going
  straight from the pull to the mouth, the curling tip swept 4.3 texels
  into the chest halfway (`joints --animation`), whatever the lags. The
  top segment swung 12 degrees forward in the mouth pose and a forward
  `SWING` pose on the way left 1.5 texels at the throat.

- **The claw over the head instead of at the mouth** (sloth, 2026-12): a
  straight arm turned inward runs through the skull, and raising it to
  `rot(68, 30, 0)` to clear it left the claws 6 texels from the mouth. Bring
  the mouth to the claws: the arm nearly straight ahead and low
  (`rot(25, 6, 0)`), the head turned to that side (`rot(0, -27, 0)`), so the
  claws touch the muzzle. Reaching for the twig, the arm is up at
  `rot(60, -10, 0)` and the nose up with it. Measure the distance from the
  claws to the muzzle, in the young too.

## Examples

None the owner has called good yet.
