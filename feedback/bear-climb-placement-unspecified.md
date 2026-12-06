# Nothing says where a climbing mob is against its trunk

- Area: animation
- Mob: bear, stage animated (update 1)
- Agent: Claude Code (Claude Opus)
- Cost: minor

## What happened

`climb` is a gait played by time, but no guide says where the game puts the mob while it
climbs: which side the trunk is on (in front of the belly, as I assumed), how far from the
model's origin, and how high the body should be keyed above y = 0. The red squirrel lifts its
body by 9 texels "kept above the ground"; I lifted the bear so its lowest foot stays 0.6 to 5.6
texels above the ground through the cycle and put the trunk about 10 texels in front of the
belly, where the forepaws reach. The same question holds for `rub` (the trunk behind the
reared bear's back, at about z = +18).

## What would help

A line in *The vocabulary* (animating.md) or a clip note for `climb`: the trunk's side and
distance from the origin as the game places the mob, and whether the clip should keep the
mob's lowest point at y = 0.
