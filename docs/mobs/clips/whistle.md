# whistle

A gesture: an alarm call with a sharp jerk of the head, which the game
starts on top of whatever the mob is doing
([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-06, from the
marmot alone.

## What the animal does

General knowledge, not checked against references here: an Alpine
marmot's alarm is one sharp whistle, the head thrown up as it calls. It
whistles from the upright watch and from all fours alike, then runs for
the burrow.

## Shape

The jerk alone, 0.5 s, on the head only, from rest to rest:

```python
JERK = Pose(head=rot(8))                    # the nose thrown up 8 degrees
anim = mob.animation("whistle", 0.5, "once")
t = Timeline(anim)
t.at(0, REST).at(0.05, REST)
t.at(0.15, JERK, ease="out")                # up in 0.1 s
t.at(0.4, REST, ease="settle", amount=0.1)  # back, with a small wobble
t.hold(until=0.5)
```

- **Pitch only.** The keys are offsets added to the pose the head is
  in. Pitch is the innermost of the three angles, so the jerk nods the
  head in its own frame whether the mob stands or sits upright with the
  head turned. A yaw or roll in the jerk would go wrong on the reared
  body.
- **No body, no tail, no rising.** Sitting up and dropping are
  [lookout](lookout.md)'s, which leaves the head unclaimed for this.
  The flight after it is `run`.
- No `every` in `[play]`: only the game starts it. Its generated claim
  is the head, so it rests while `graze` or `sleep` holds the head.

## What went wrong before

- **A clip that began upright** (marmot, before 2026-12): the old
  whistle started in the lookout's pose (tail 95 degrees off rest),
  jerked head and body and flicked the tail, then dropped to all fours.
  It could only follow a lookout, and `check` refuses a gesture that
  starts off rest. The move kept the jerk's size and times (8 degrees
  up in 0.1 s, back by 0.25 s later) and dropped the rest.

## Examples

None the owner has called good yet. The marmot's
(`mobs/alpine_marmot/build.py`, `whistle`) is the only one.
