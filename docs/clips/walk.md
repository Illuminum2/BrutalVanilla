# walk

The walk, keyed by `gait.walk` from the animal's footfalls
([animating](../animating.md#the-walk)); this note holds what is
particular to one kind of animal. **Draft**: written from one mob (tiger,
2026-12).

## What the animal does

- **Big cats** walk in a lateral sequence (hind foot, then the fore foot
  of the same side), duty factor about 0.65, the hind foot landing close
  behind where the fore foot was. The shoulder blades roll up and down
  with each fore step, the body sinks onto each fore foot, the head hangs
  low and level and nods little, the tail hangs low and swings slowly, a
  beat behind the hips (references: Wikimedia Commons walking tiger
  sequences; general knowledge; the 0.65 is an estimate).

## Shape

The tiger's, 1.2 s, stride 0.55 blocks:

```python
TIGER_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65),
              "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
gait.walk(mob, anim, TIGER_WALK, swing=18,
          body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3, surge=0.3, sway=0.2))
curve(anim, "head", "rotation", x=wave(1.5, 0.6, -0.12), y=wave(2.5, 1.2, -0.1), z=wave(-1.0, 1.2, -0.05))
tail_follow(anim, 1.2, x=(2, 3, 4), y=(6, 8, 10), phase=-0.2)   # each segment 0.08 to 0.1 later
```

- The roll is what reads as a cat's shoulder walk; keep the head's nod
  smaller than a hoofed animal's (1.5 against the bison's 4 degrees).
- A three-segment tail swinging with a growing lag per segment reads as
  a curve running down it.

## What went wrong before

- tiger: `measure` gave slide 0.02 and sink 0.01 texel at swing 18;
  the forelegs push 1.1 texels into the chest at full swing (`joints`), an
  overlap the owner accepted as the shoulder.
- tiger: a form with shorter legs (the cub) keeps the same footfalls and
  swing; scale the body motion's heave, surge and sway (texels) by its
  legs' length against the adult's, never the angles.

## Examples

None the owner has called good yet.
