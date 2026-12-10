# sit

An action: sitting down, sitting, standing up
([vocabulary](../../../style/animations.toml),
[actions and loop sections](../animating.md#actions-and-loop-sections)).
Draft, 2026-12-10, from the grey wolf.

## What the animal does

Dogs and wolves (reference: a sitting wolf, Commons): the rump goes down
between the hind legs, which fold forward beside the body; the front legs
stay straight and nearly vertical; the chest is up, the head level. Cats
sit the same way with the forelegs closer together.

## Shape

- Way in about 0.8 s: the body turns about the front hips
  (`rot(30, about=FRONT_HIPS)`) with the front feet `planted`; the head
  turns back by about as much, so it stays level; the hind legs fold
  forward (`rot(60)`, a texel back so the paws sit under the hips).
- Hold 3 s: a slow look aside, `between(wave(10, 3.0), ...)` on the head's
  yaw, and a small tail sweep. Claims the body, the legs and the tail;
  the head stays free for the game's looking.
- Way out about 0.8 s, straight back to rest.
- `Timeline(..., ground=True)` keeps the rump and tail out of the ground.

## What went wrong before

- Grey wolf: a box body is long, so at 30 degrees the rump sits well behind
  the hind feet; a steeper body (45+) puts the rump into the ground unless
  the whole body is lifted. 30 reads as a sit.
- Grey wolf: the hanging tail turned with the body went 4 texels into the
  ground; lay it back along the ground (`tail=rot(-65)` on a tail that
  hangs at -25).
- Grey wolf: the head pitched back by the full body angle pressed 1.1
  texels into the chest while it looked aside; move it 0.6 forward and 0.3 up.

## Examples

None approved yet.
