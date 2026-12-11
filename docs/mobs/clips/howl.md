# howl

An action: a long call with the head raised high
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From general knowledge of wolves (reference photo `refs/howl.jpg` of
the dire wolf): the muzzle is raised 40 to 60 degrees, the lips round,
the jaw only a little open, the ears back; standing or sitting. A howl
lasts a few seconds, the head rising a little as the note goes up, and
the wolf may howl again.

## Shape

The dire wolf's, 5 s, standing (box legs without knees sit badly), legs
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

Nothing recorded yet.

## Examples

None the owner has called good yet: the dire wolf's
(`mobs/dire_wolf/build.py`, `howl`) is the first.
