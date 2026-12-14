# sit

An action: sitting down on the haunches, holding it (the loop section),
standing up ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

General knowledge, cats and dogs: the hind end lowers until the rump
rests on the ground behind the hind feet, the front legs stay straight
and the chest comes up, the head stays level. A cat wraps its tail round
its front feet. Standing up is the same backwards, a little quicker.

Dogs and wolves (reference: a sitting wolf, Commons): the rump goes down
between the hind legs, which fold forward beside the body; the front legs
stay straight and nearly vertical; the chest is up, the head level. Cats
sit the same way with the forelegs closer together.

A capybara (reference photo of a sitting group, and general knowledge)
lowers its rump to the ground with the hind legs folded forward under
it, keeps the front legs straight and vertical and sits for minutes;
dogs do the same. The front feet stay where they stood.

## Shape

The domestic cat's 6.0 s: down 0 to 1.0 s, the sitting pose held 1.0 to
5.0 s (the loop section, its own slow breath and one ear twitch inside
it), up 5.0 to 6.0 s.

The pose on a two-box body (chest `body`, `rump` its child) with
one-box legs:

```python
SITTING = (Pose(body=rot(SIT_BODY, about=FRONT_SHOULDERS), rump=rot(SIT_RUMP), head=rot(-SIT_BODY),
                tail=rot(-20, 120, 0), tail_mid=rot(20, 0, 0), tail_tip=rot(20, 60, 0))
           | legs(rot(-SIT_BODY), rot(90 - SIT_BODY - SIT_RUMP)))
```

- The body pitches up about the front shoulders, so the front feet stay
  put; the front legs counter-rotate by the same angle and stay upright.
- The rump bends back against the chest (`SIT_RUMP` negative) so its
  end rests on the ground; the hind legs fold forward to lie flat
  (`90 - SIT_BODY - SIT_RUMP` puts them at 90 degrees to the ground).
- The head counters the body's pitch and stays level.
- Find the two angles by a small search over `pose_report`: the rump's
  lowest point at 0, the legs' at 0, the tail not below either. The cat:
  40 and -15; its kitten, with shorter legs: 35 and -15.
- Claim the body, rump, legs and the tail's upper sections; leave the
  head, ears and tail tip to the ambients.

- Way in about 0.8 s: the body turns about the front hips
  (`rot(30, about=FRONT_HIPS)`) with the front feet `planted`; the head
  turns back by about as much, so it stays level; the hind legs fold
  forward (`rot(60)`, a texel back so the paws sit under the hips).
- Hold 3 s: a slow look aside, `between(wave(10, 3.0), ...)` on the head's
  yaw, and a small tail sweep. Claims the body, the legs and the tail;
  the head stays free for the game's looking.
- Way out about 0.8 s, straight back to rest.
- `Timeline(..., ground=True)` keeps the rump and tail out of the ground.

1. **Way in**, about 1 s: the body pitches front up about the front
   legs' pivots, the front legs counter-rotate so they stay vertical,
   the hind legs fold forward under the belly; head and ears a little
   late.
2. **Sitting**, the loop section: its own slow breath on the body's
   scale (the action claims the body, so `breathe` is quiet) and a small
   nod. Two breaths of 2 s, 4 s.
3. **Way out**, about 1 s: the pose backwards.

```python
SHOULDERS = (0, 4, -3)                      # the front legs' pivots
SIT = Pose(body=rot(16, about=SHOULDERS),
           front_leg_right=rot(-16), front_leg_left=rot(-16),
           hind_leg_right=rot(70) + pos(0, 0.5, 0), hind_leg_left=rot(70) + pos(0, 0.5, 0),
           head=rot(-12))
t = Timeline(anim, planted=("front_leg_right", "front_leg_left"))
```

```toml
[play]
sit = { loop = [1.3, 5.3], claims = ["body", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"] }
```

- **The front legs' length limits the angle.** With one-box front legs
  that stay vertical, the body can only pitch until the rump's lower
  back corner touches the ground: sin(angle) is about the leg's length
  over the distance from the shoulder pivot to that corner. On the
  capybara (legs 4, distance 11) that is 16 degrees; more sinks the
  rump or lifts the front feet. Measure the pose (`measure --pose sit`,
  "lowest point") and take the largest angle that keeps it at 0.
- Leave the head unclaimed: `sway` and the game's looking go on while it
  sits.

## What went wrong before

- **A form's shorter legs** (domestic cat kitten, 2026-12): the adult's
  angles left the kitten's tail 1 texel in the ground, and the clip's
  `ground=True` lifted the whole kitten 0.96 texel off the ground to
  make up for it. Keep the angles per form, in the size table.

- Grey wolf: a box body is long, so at 30 degrees the rump sits well behind
  the hind feet; a steeper body (45+) puts the rump into the ground unless
  the whole body is lifted. 30 reads as a sit.
- Grey wolf: the hanging tail turned with the body went 4 texels into the
  ground; lay it back along the ground (`tail=rot(-65)` on a tail that
  hangs at -25).
- Grey wolf: the head pitched back by the full body angle pressed 1.1
  texels into the chest while it looked aside; move it 0.6 forward and 0.3 up.

Nothing yet.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `sit`).

None approved yet.
