# charge

A gait: the head-low rush at a threat, where it looks different from the
`run` ([vocabulary](../../../style/animations.toml)). The threat display
before it is `warn`, the hit after it `attack`; the game puts the three
in order. Draft, 2026-12-09.

## What the animal does

From memory of living rhinos and bovids, not checked against footage:
the charge is the animal's gallop, but the head does not ride the stride.
It is lowered and held still, so the horn (or the horns, the brow) points
level at the target, the ears are flat, the tail up. The body rocks a
little less than in a flight, the stride drives. Many charges stop short
(a mock charge); whether it hits is the game's.

From memory: the rush alone, between the threat (`warn`) and the hit
(`attack`). On land a head-low gallop; a fish beats its tail much
faster and wider than in its cruise (a white shark bursts at several
metres a second from below).

## Shape

The run's footfall table and the same tool, so the game's fade between
`run` and `charge` keeps the legs in step; the difference is all in the
head, ears and tail, and a little less body motion. The woolly
rhinoceros's:

```python
GALLOP = {"hind_left": (0.0, 0.35), "hind_right": (0.12, 0.35), "fore_left": (0.48, 0.35), "fore_right": (0.6, 0.35)}
CHARGE = 0.5                     # the run's cycle is 0.55: a little faster, driving
anim = mob.animation("charge", CHARGE, "loop")
gait.walk(mob, anim, GALLOP, swing=21, body=gait.body_motion(heave=0.2, pitch=0.3))
curve(anim, "head", "rotation", x=-10 + wave(1, CHARGE / 2, 0.5))     # fixed low; the run's is 2 + wave(6, ...)
curve(anim, "tail", "rotation", x=-100 + wave(4, CHARGE / 2, -0.2))
curve(anim, "ear_right", "rotation", x=50 + wave(2, CHARGE / 2, -0.15))  # flat back; the run's 28
```

- Begin with the same foot as every other gait of the mob.
- The head's offset makes the horn level: on the woolly rhinoceros, whose
  head rests tilted 32 degrees nose-down, 10 more.
- Make a `charge` only where it differs from the run in more than speed.
  Where the run already carries the head low (the white rhinoceros), the
  rush is the `run`.

For a fish, the swim's wave at about three times the rate and 1.5 to 2
times the sweep, the paired fins swept back:

```python
RUSH = {"body": (3, 0.0), "tail": (18, 0.15), "tail_fin": (24, 0.30)}
# loop of 0.6 s; fin_right y=-12, fin_left y=12; jaw parted x=-6
```

- Claims as the swim, so the change from swim to charge fades cleanly.
- Sweeping the pectorals back and also raising them (z) pushed their
  root a texel into the body; the sweep alone stayed within 1 texel.

## A trunk and tusks

An elephant's real charge (not the mock charge, which is `warn`), from
memory: the ears flat back, the trunk curled under out of the way, the
head low with the tusks forward. Woolly mammoth (2026-12): the run's
footfall table, swing and period keyed again under `charge`, so the game
fades between them; head held at -14, trunk segments curled back (-10,
-45, -50, -20 from root to tip) with a small swing, tail up at -40. The
copied legs measure the same feet as the run (slide 0.14, sink 0.12
texel).

## What went wrong before

- **Not played by distance** (woolly rhinoceros, 2026-12): the
  vocabulary gives `charge` no `by_distance`, so the game plays it by
  time and `measure --animation charge` does not check its feet. Keyed
  with the run's tool and table its feet are as the run's (slide 0.10,
  sink 0.05 texel at most), but only at the speed that matches the
  stride (feedback: `woolly_rhinoceros-charge-not-by-distance.md`).

## Examples

None the owner has called good yet. The woolly rhinoceros's
(`mobs/woolly_rhinoceros/build.py`, `charge`).

The white shark (2026-12, `mobs/great_white_shark/build.py`), shipped
without notes on the charge.
