# howl

An action: a long call with the head thrown up and back
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from
the grey wolf.

## What the animal does

Wolves (reference: a howling wolf, Commons): standing or sitting, the head
goes up to about 45 degrees above level, the ears lie back, the mouth
opens slowly into a round O and the howl rises and falls for several
seconds; the chest lifts a little.

## Shape

- Way in 0.7 s: `head=rot(48)`, ears back 20+, the body tipped 4 degrees
  nose up about the hind hips, all four feet `planted`.
- Hold 3 s: the head rises a few degrees more and falls with the pitch of
  the call, `wave(3, 3.0, -0.25) + 3`, and rolls slightly, `wave(2, 3.0)`.
- Way out 0.8 s. Claims the head and the ears.
- No jaw part on the wolf: the open mouth would need one; the head's tilt
  carries it.

## What went wrong before

- Grey wolf: the head turned 48+ degrees up about the neck pivot pushed its
  back 1.5 texels into the chest; move it 0.5 up and 1.2 forward in the pose.

## Examples

None approved yet.
