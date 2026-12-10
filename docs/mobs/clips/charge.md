# charge

A gait: a head-low rush at a threat or prey, where it looks different
from the run ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

From memory: the rush alone, between the threat (`warn`) and the hit
(`attack`). On land a head-low gallop; a fish beats its tail much
faster and wider than in its cruise (a white shark bursts at several
metres a second from below).

## Shape

For a fish, the swim's wave at about three times the rate and 1.5 to 2
times the sweep, the paired fins swept back:

```python
RUSH = {"body": (3, 0.0), "tail": (18, 0.15), "tail_fin": (24, 0.30)}
# loop of 0.6 s; fin_right y=-12, fin_left y=12; jaw parted x=-6
```

- Claims as the swim, so the change from swim to charge fades cleanly.
- Sweeping the pectorals back and also raising them (z) pushed their
  root a texel into the body; the sweep alone stayed within 1 texel.

## What went wrong before

Nothing recorded yet.

## Examples

The white shark (2026-12, `mobs/great_white_shark/build.py`), shipped
without notes on the charge.
