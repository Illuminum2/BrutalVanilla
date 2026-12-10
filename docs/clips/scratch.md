# scratch

**Draft**: written from one mob (tiger, 2026-12).

## What the animal does

Big cats (tiger, leopard, lion) and bears mark trees by standing up at the trunk and raking the
front claws down the bark, one paw after the other or both together, leaving long scratch marks;
cats also sharpen their claws this way. The hind feet stay on the ground, the body leans on the
trunk, the head is up near the paws, the tail swings for balance. A tiger reaches up to about
twice its shoulder height (references: Wikimedia Commons photographs of Bengal tigers raking
trees in Indian reserves).

## Shape

The tiger's, 4.8 s:

1. **Rising**, 0 to 1.0 s, ease `in_out`: the body turns up about the hind hips, the forelegs
   reach forward so the paws rest on the bark in front.
2. **Raking**, the loop section 1.5 to 2.5 s: each foreleg pulls down and back by 14 degrees each
   way, the two half a period apart, one rake each per second; the head nods a little with it, the
   tail tip sways.
3. **Dropping back**, 3.6 to 4.5 s, ease `in`: the weight falls onto the forepaws.

```python
UP = Pose(body=rot(55, about=HIND_HIPS), head=rot(-35), tail=rot(-90), tail_mid=rot(25), tail_tip=rot(30),
          ear_right=rot(6), ear_left=rot(6)) | legs(rot(35), rot(-55))
t = Timeline(anim, planted=HIND_LEGS)
t.at(0, REST).at(1.0, UP, ease="in_out", lag=LATE)
t.hold(until=3.6, lag={})
t.at(4.5, REST, ease="in", lag=LATE)
rake = lambda phase: between(wave(14, 1.0, phase), 1.25, 3.5, fade=0.15)
t.add("front_leg_right", "rotation", x=rake(0.0))
t.add("front_leg_left", "rotation", x=rake(0.5))
```

```toml
[play]
scratch = { loop = [1.5, 2.5], claims = ["body", "head", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"] }
```

- `Timeline(planted=HIND_LEGS)` keeps the hind soles on their spot while the body turns up.
- The forelegs' angle in the pose is relative to the tilted body: for paws reaching straight
  forward to the bark the leg needs 90 degrees less the body's tilt (55 tilt: `rot(35)`).
- **The tail goes into the ground.** A tail hanging at rest turns down with the body: on the
  tiger the tip went 4.7 texels below the ground at 55 degrees until the tail was lifted 90
  degrees back in the pose (`measure <id> --pose up`: lowest point).
- The game places the mob at the trunk; the clip has no `travel`.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The tiger's (`mobs/tiger/build.py`, `scratch`) is the first.
