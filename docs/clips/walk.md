# walk

A gait: the normal way the mob moves, played by distance walked
([vocabulary](../../style/animations.toml),
[the walk](../animating.md#the-walk)). Draft, 2026-12-10.

## What the animal does

Most four-legged animals walk in a lateral sequence, which `gait.walk`
keys from a swing angle ([the walk](../animating.md#the-walk)). Seals
(and, from memory, sea lions out of the water, walruses, caterpillars)
have no leg that stands: they move on the belly. A phocid seal on land
galumphs: the belly and the fore flippers lie planted while the hips are
drawn up under an arched back, then the chest is thrown up and forward
and the fore flippers reach for the next plant; the hind flippers are
held up off the ground (grey seal, general knowledge and refs).

## Shape

For a legged mob: `gait.walk` with the animal's table, as
[animating](../animating.md#the-walk) says.

For a body-contact gait (the grey seal): `gait.walk` cannot be used (it
needs legs standing on y = 0). Key the clip from poses sampled through
the cycle (`Timeline` with 48 poses, `ease="linear"`), each computed so
that:

- while planted, every planted part moves back, in the mob's frame,
  exactly as fast as the ground (`stride * u` in texels);
- while not planted, everything moves forward, never back: a lunge
  eased in and out by at most `1 - (1 - duty)` of its mean speed, and a
  fore flipper's return swing finished before the lunge slows down;
- the fore flippers keep their angle to the ground and their tip on it
  against the chest's rocking (turn them back by the chest's pitch, slide
  their pivot against the shoulder's rise);
- the hips turn about the hind flippers' root, with that root held on
  its line against the chest's rocking, and the hind flippers turned
  back by the hips' angle, so they ride the planted pelvis exactly.

The grey seal's numbers: walk 6.5 texels a cycle of 0.8 s, planted 0.6
of it; run 10 texels in 0.55 s, planted 0.5. The arch (2 texels at the
loin's front) and the chest's rise (1.5 to 2.5 texels, 7 to 10 degrees
nose up) are one wave inside the heave, overlapping (the walk: still to 0.25, arch
0.25 to 0.8, rise 0.55 to 1.0); the neck turns
back by 0.8 of the chest's pitch and nods 3 to 4 degrees a little after
it.

## What went wrong before

- grey_seal: the play data reads the stride from every part named
  `*leg*`, the hind flippers too, by the median. An eased slide, or a
  flipper swinging forward and back, made the flippers drift backwards
  in the air before landing: `measure` read a touchdown at 0.83 instead
  of 0 and a stride 20 % off.
- grey_seal: the hips sliding into the chest by the stride (an
  inchworm's compression) read as "folding looks broken"; a 2.7 Hz run
  as "too fast and jittery"; a head swinging 12 degrees as flinging.
  The whole body hitching forward as one, about 1.8 heaves a second at
  a run, fixed it.
- grey_seal: the arch only in the planted half and the lunge only in
  the other read as "two separate motions"; overlapping them as one
  wave fixed it. Spread over the whole cycle, though, the wave read as a
  "continuous circular motion" with no slow-downs: a slow galumph rests
  between heaves. The walk lies still for 0.25 of its cycle after each
  touchdown, the run for 0.1.

## Examples

None approved by the owner yet.
