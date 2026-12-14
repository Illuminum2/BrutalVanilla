# preview --pose takes only the six fixed views

- Area: tooling
- Mob: striped_skunk, moving to layered animations
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

To judge the curled sleep pose (body bent round, tail laid over the back) I needed a view from
above at an angle; top and side views of a curled shape are hard to read.
`preview skunk --pose curled --camera 135,35` refused: "--pose takes only --view". I built the
sleep clip and rendered `--animation sleep --camera 50,30 --time 4.0` instead, which works only
once the pose is inside a timed clip.

## What would help

Let `--pose` take `--camera` (and `--zoom`) like `--animation` does, so a pose can be looked at
from any angle before it is timed, as the guide asks ("Show the reviewer a pose before its
timing").

Again on the reindeer (2026-12-09): `preview reindeer --pose graze --camera 90,0 --size 400x300`
refused with "--pose takes only --view"; `--view left` worked. `measure --pose` gave no height of
the muzzle (the part that must reach the ground in a graze), only the feet's, so the picture was
needed to see the muzzle 5 texels above the ground.
