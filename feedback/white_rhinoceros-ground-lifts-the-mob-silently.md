# `ground=True` lifts the whole mob for a sunk head, and nothing says so

- Area: tooling (`Timeline(ground=True)`, `measure --animation`)
- Mob: white_rhinoceros, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor (found by chance in the foot heights)

## What happened

The old sleep pose had the chin 1 texel under the ground; nobody had
noticed, since `measure --animation` prints only the legs' lowest
points. Moving the three sleep clips into one `Timeline(anim,
ground=True)`, the tool lifted the whole mob by 0.99 texel for as long
as the head lay there: the body floated a texel above the ground through
the whole sleep. `build` printed nothing. I saw it only because the
legs' foot heights read 1.05 where the old clip had 0.06.

`Timeline.lifted` holds the number, but a script has to print it.

## What would help

- `build` warning when `ground=True` lifts the mob by more than, say,
  0.3 texel while a pose is held (not during a blend), naming the box
  that is lowest.
- `measure --animation` printing the lowest solid point of the parts
  that are not legs next to the foot heights.
