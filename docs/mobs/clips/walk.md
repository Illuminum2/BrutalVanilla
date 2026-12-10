# walk

A gait: moving on land, played by distance ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: birds walk with the feet half a cycle apart and both down briefly at each step. Many (pigeons, herons, chickens) bob the head; gulls do not, they roll a little over the planted foot.

## Shape

`gait.walk` with a two-leg table and a small body roll; the head counter-rolls to stay level:

```python
STRIDE = {"left": (0.0, 0.6), "right": (0.5, 0.6)}
anim = mob.animation("walk", 0.8, "loop")
gait.walk(mob, anim, STRIDE, swing=22, body=gait.body_motion(roll=3, heave=0.2))
gait.follow(anim, "head", "body", lag=0.0, scale=(0, 0, -0.8))    # head level
gait.follow(anim, "tail", "body", lag=0.1, scale=(0, -1.2, 0.5))
```

- Legs at the root (as the golden eagle), so the body can tip in other clips while the legs stand.
- Short bird legs (3 texels) take 20 to 25 degrees of swing; slide stayed at 0.02 texel.
- The same keys fit a form with shorter legs (the gull chick, legs 2): `gait.walk` reads the legs from the model.

## What went wrong before

Nothing yet.

## Examples

None called good by the owner yet.
