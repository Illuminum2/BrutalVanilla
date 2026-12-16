# howl

An action: a long call with the head thrown up and back
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from
the grey wolf.

## What the animal does

Wolves (reference: a howling wolf, Commons): standing or sitting, the head
goes up to about 45 degrees above level, the ears lie back, the mouth
opens slowly into a round O and the howl rises and falls for several
seconds; the chest lifts a little.

Dire wolf (2026-12): From general knowledge of wolves (reference photo `refs/howl.jpg` of
the dire wolf): the muzzle is raised 40 to 60 degrees, the lips round,
the jaw only a little open, the ears back; standing or sitting. A howl
lasts a few seconds, the head rising a little as the note goes up, and
the wolf may howl again.

## Shape

- Way in 0.7 s: `head=rot(48)`, ears back 20+, the body tipped 4 degrees
  nose up about the hind hips, all four feet `planted`.
- Hold 3 s: the head rises a few degrees more and falls with the pitch of
  the call, `wave(3, 3.0, -0.25) + 3`, and rolls slightly, `wave(2, 3.0)`.
- Way out 0.8 s. Claims the head and the ears.
- No jaw part on the wolf: the open mouth would need one; the head's tilt
  carries it.

Dire wolf (2026-12): The dire wolf's, 5 s, standing (box legs without knees sit badly), legs
planted:

1. **Way in**, to 0.8 s: the head up to 42 degrees with a position
   offset up and forward (`rot(42) + pos(0, 1.2, -1.0)`, so the back of
   the skull does not sink into the chest), jaw open 12, ears back 22,
   the body tipped back 3 degrees about the hind hips.
2. **The howl**, the loop section 1.0 to 3.9 s: the head rises to 48 and
   the jaw opens to 18, then both settle back to the way in's pose, so
   the loop's ends are the same pose with no speed.
3. **Way out**, to 4.8 s.

```toml
[play]
howl = { loop = [1.0, 3.9], claims = ["head", "jaw", "tail", "ear_right", "ear_left"] }
```

- Claim the head: the raised head is the point, the game must not turn
  it to look meanwhile.
- A jaw of its own makes the open mouth; paint the inside (dark throat,
  teeth) since it shows only now and in the bite.

## What went wrong before

- Grey wolf: the head turned 48+ degrees up about the neck pivot pushed its
  back 1.5 texels into the chest; move it 0.5 up and 1.2 forward in the pose.

## Examples

None approved yet.

Dire wolf (2026-12): None the owner has called good yet: the dire wolf's
(`mobs/dire_wolf/build.py`, `howl`) is the first.
