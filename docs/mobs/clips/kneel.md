# kneel

An action: going down onto folded legs to rest awake, holding it (the
loop section), getting up again ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-11.

## What the animal does

General knowledge and the dromedary's references (`kneeling.jpg`):

- **Camels** go down front first: they drop onto the front knees (the
  knee calluses), the hind legs still straight; then the hind legs fold
  and the body settles onto the chest pad, all four legs folded under.
  They get up hind end first, so they pass the same front-kneeling pose
  on the way up, then straighten the front legs.
- While kneeling a camel holds its head up and chews the cud, the jaw
  grinding from side to side.

Sleeping in the same pose is `sleep`.

## Shape

The dromedary's 10.4 s:

1. Front down, 0 to 1.2 s (ease in: the weight drops): the body tips
   about the hind hips (`rot(-32, about=HIND_HIPS)`), the forearms
   counter-rotate to stay upright, the shins fold back 95 degrees onto
   the ground. Hold to 1.6 s.
2. Sink, to 2.8 s: body down 16 texels, every leg `rot(70)` with its shin
   `rot(-160)`: the forearm and thigh lie forward, the shin back under it.
3. Kneeling, the loop section 3.2 to 7.4 s: the jaw chews,
   `y=wave(6, 0.6)`, `z=wave(2, 0.6, 0.25)` (seven chews; the chewing
   runs full from 0.3 s before the section to 0.3 s after it, so both
   ends of the section match).
4. Hind end up, to 8.6 s: back to the front-kneeling pose; hold 0.3 s.
5. Front up, to 10.2 s, ease out.

- Each leg needs a knee (a shin part); the body alone cannot kneel.
- `Timeline(anim, ground=True)`: the folding legs would otherwise pass
  under the ground between the poses.
- Check each pose with `measure <id> --pose <name>`: the dromedary's
  front feet hovered 1.2 texels at a 28 degree tilt (32 fixed it); its
  folded legs sank 1.4 at `rot(62)/(-152)` (70/-160 fixed it).

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The dromedary's
(`mobs/dromedary/build.py`, `kneel`).
