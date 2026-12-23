# Hit parts of small, lying and grazing mobs

How the boxes follow a body that is small, lies down or lowers its head.

## Small and thin mobs

Be slightly generous. The collision box is at least 0.5 wide and 0.5 high
whatever the card says, so a standing eagle (0.5 wide, 0.8 high) or a bat
(0.3) gets a box a little larger than its body and stays hittable. Parts
follow the same least size: 0.5 in each direction. A long thin fish (1.75 by
0.25) gets parts 0.5 wide around a body 0.25 wide. Exact-ish for big mobs,
generous for small ones.

## Lying down

An action with a `height` in `[play]` (sleep, wallow) lowers the collision box
while it holds and raises it when the mob gets up. The parts come down with
the body by as much as the box: asleep at 1.4, the bison's 1.8 box comes down
0.4, and so do its head and rump parts. A part does not go below the ground
and keeps at least 0.5 of height. A raised head can reach above the back
within the same search distance. Give it an explicit lower place for
sleep or it will still stick up after the body drops. The parts are moved
when the hold starts and ends, never per tick.

## Head down

An action with a loop section can give a part its own place while it holds,
with `hit` in its `[play]` line. Give only the keys that change; the others
stay as `[hit]` has them:

```toml
graze = { loop = [1.35, 3.75], claims = ["head"], hit = { head = { bottom = 0.05, top = 1.0 } } }
```

The game moves the part when the hold starts and back when the action
leaves the hold (a release, a hurry or a cut), never per tick, so measure
the part in the hold: where the head's cubes lie through the loop section
(in Blockbench, at a few of its frames), rounded to the nearest 0.05. The
ways in and out keep the standing place. `check` holds the part to the rules of
`[hit]`, with the action's `height` as the box's height if it has one,
and refuses a `hit` on an action without a loop section or naming a part
`[hit]` lacks. A part placed this way lies as written: it does not come
down with a lowered box.

A gait cannot move a part. The bison's run carries its head 0.1 below its
part, which is close enough.
