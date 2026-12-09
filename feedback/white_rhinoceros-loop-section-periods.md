# A loop section can force a period to change, and nothing points at it

- Area: animating guide, tooling (`measure --animation`)
- Mob: white_rhinoceros, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor

## What happened

The graze had chewing nods of 0.8 s and a sideways sweep of 3.8 s. No
loop section fits both, and the guide says so in one clause ("a whole
number of the formulas' periods apart"). With a wrong pair `check`
reports only a seam jump in degrees; which formula is to blame has to
be worked out by hand. I changed the sweep to 3.2 s (four nods).

The same came up as a question of length: the guide says "one to three
cycles of what repeats", but with two motions of different periods the
shortest loop is one cycle of the slow one (3.2 s here), longer than
the examples.

## What would help

- A line in *Actions and loop sections*: where two formulas run in the
  loop section, make the slow period a whole multiple of the fast one
  first, then cut the loop to one slow cycle.
- `measure --animation` naming the part and axis with the largest seam
  jump per channel (it names one part only).
