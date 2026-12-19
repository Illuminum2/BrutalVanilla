# Feedback: bear

- Agent: Claude Code (Claude Opus)
- Sessions: update 1 in one autonomous session (no review page); update 2 in one session as a subagent of the orchestrator, the owner on the review page; update 4 in one session
- Rounds: update 1: none; the owner's brief instead of notes; update 2: three briefs through the orchestrator (the coat; swim, pounce, dark and old; the dark coat reworked), no notes on the page; update 4: one question answered, no notes

## What worked well

- #253 swim: one cycle 1.2 -> 1.5 s with the paddle and its swing kept took the swim from 1.07 (too fast) to 0.85 blocks/s (plan 0.86); `joints` stayed at main's values. The contributor took it at the first look.
Update 1: `measure --pose` with its "through each other" and lowest-point lines settled every new pose (lying, front up, stretch, eating, rubbing, clinging) before any timing; `Timeline(ground=True)` kept the sleep's feet within 0.09 texel with no hand-made in-between poses; the mountain bear's and bison's scripts gave sizes to start from (gallop table, lying angles, the shake).

Update 2: folding the coastal bear in was mostly a port of its texture.py and build.py: the coat is
one `coat=` parameter of `texture.paint` and a COATS loop, as docs/mobs/building.md shows, and comparing
the embedded PNGs of the old and new `.bbmodel` proved the main texture and the twelve existing
clips byte-identical after every step. `joints` and `measure --animation` (foot heights, the loop
seam) were enough to refit `pounce` and `swim` to the bear's shorter legs without opening a picture
for each try.

Update 3: the musk ox's recipe (swing up, duty 0.35 -> 0.28, cycle from stride / plan speed) and the #269 selector check made the retime one change: run 1.93 -> 7.90 blocks/s, feet slide <= 0.09 texel, walk untouched.

Update 4: trying poses in memory (a short script that sets `build.py`'s pose, builds without the other clips and runs `joints.Rest` over the clip) compared dozens of body, head and foreleg angles in minutes, before anything was written. A copy of the merged `.bbmodel` taken before starting made it easy to prove the other 12 clips identical in both forms.

## What did not work

Update 1: three loop sections in plain holds failed the seam check at the default fit (`bear-loop-section-needs-close-fit.md`); nothing says where the trunk is for `climb` and `rub` (`bear-climb-placement-unspecified.md`).

Update 2: the first dark coat was flat (the owner: "too uniform"): it multiplied the fur rule by
0.45, which damped the clumps with everything else and left three ramp steps (std 0.66, neighbour
contrast 0.17 against the main coat's 1.47 and 0.40). Squeezing a rule's range is the wrong way
to darken a coat. The orchestrator reports that the Variants tab was locked for a mob that had
shipped without forms or coats, so the new coat could not be looked at there at first, and that
the page offers no approval while no agent waits on it (`notes --wait`), which this run was told
not to use. In the worktree, compound shell commands that mention git were refused by the
isolation guard, so many small steps went through scripts.

Update 3: the musk ox's numbers (swing 34) did not carry over: on the bear they opened new 0.5-0.6 texel gaps between the legs and the flank fringes, and the stride came out longer than expected (2.72 blocks). Swing 30 kept the same `joints` CHECK lines as before the change. A `notes --wait` or mtime loop that runs longer than about 90 s moves into the background and blocks Ship on the page.
- #253 climb: a 5-texel slide of the whole leg along the body (the sloth's way) pulled the forelegs into the head and 2.6 texels off the flank fringes (`joints`); the body's roll also biased the paws' speed by +4 % (forelegs) and -6 % (hind legs). Swinging the leg 13 degrees either side from the shoulder, with only a 1.6-texel slide, and dropping the heave and roll put every paw at 0.42-0.43 blocks/s with `joints` at main's level or below.

Update 4: `joints` said gap 0 for a notch 4 texels wide (`bear-joints-misses-wedge.md`). The first fix, only pulling the head back, put the skull 2.9 texels into the forelegs. An `about=` on one pose's head moved the head 0.6 texel in the poses before it, as the timeline carries the point over; only a comparison with the merged clip showed it.

## Tips and tricks

Update 1: to get up front first on one-box legs, turn the body about the hind hips by asin(rise / hip distance) (26 degrees for 7 texels over 16) and key the forelegs at minus that angle, and the hind legs at -90 minus it. A neck ruff between folded forelegs has no free place; fold it against the chest. Every degree of body pitch on a 16-texel hip distance costs about 0.3 texel of foreleg, which `ground=True` draws into the chest.

Update 2: to darken a coat without flattening it, keep the main rule with its clumps and bend it
with a power curve towards the ramp's dark end (here 0.5 + 5.5 * (r / 6) ** 2.4) plus a single-texel
grain of about one shade; then count, over the visible texels, the ramp-step spread and how often
neighbours differ, and match the main coat's (here std 1.20 and 0.31 against 1.47 and 0.31). A coat
with short fur can cut its planes back to one row with transparent texels instead of removing parts.
When porting a clip to shorter legs, scale the leg offsets by the leg ratio (10/12) and pull the body
pitch down: the pin's 7 degrees put the forelegs 2.6 texels into the chest, 3 degrees 1.8.

Update 3: build once with HEAD's build.py and once with the new one, and diff `joints --animation run` CHECK lines, to tell new contacts from old ones. Phase in `wave()` is in fractions of a period, so lags stay the same when the cycle is shortened (`wave(a, RUN / 2, phase)`).
- #253 climb: for a paw that falls evenly while its leg pitches, set the pitch to `asin(sin(up) - (sin(up) - sin(down)) * k) - rest`, with `k` going 0 to 1 over the grip; the leftover travel is a slide along the body.

Update 4: to lower a head without a neck part, take the reach from the body (11 to 12 degrees about the hind hips) and turn the head only about 20 degrees about its top back edge, kept half a texel deeper in the chest, so sideways tugs do not open a corner. When the neighbouring poses must stay, write the turn out as `pos(...)`. Count head and leg overlap only outside the chest: most of what `joints` flags here is hidden in it.

## Problems found

Update 1: `joints` reports the legs of every clip (the approved walk included) 1.1 to 1.5 texels into the body at the ends of a swing, so its CHECK on a box leg's own joint tells little; a plane hidden inside a leg box (the ruff) is also flagged as penetration.

Update 2: `check` cannot see a flat coat: the squeezed dark coat passed with every colour in the
ramps; a warning on a coat whose step spread or neighbour contrast is far below the main coat's
would have caught it. The eyes are painted with the ramp's darkest step, so on the near-black dark
coat they nearly vanish. `preview --camera -40,10` fails to parse (the value starts with a minus);
`--camera=-40,10` works and writes `camera_m40_10_1.png`. The coastal bear's swim and pounce had no
clip notes in `docs/mobs/clips/`, so nothing told how a legged swimmer's planes should move.

Update 3: the head and the swinging forelegs touch about 1 texel in the gallop (0.79 before); they never touch at rest, so `joints` reports a gap of 1.3-1.6 and a CHECK that tells little.
- #253 climb: still no tool measures a climb's speed (`speeds` keeps showing `-`); checked with the throwaway script described in [the sloth's problem file](brown_throated_sloth-climb-speed-unmeasured.md).

Update 4: the same joint still opens a little elsewhere, measured as the distance of the skull's back from the chest: `rub` 2.0 texels, `rear` 1.6, `sleep` 1.1 on the way down and up, `attack` 0.9; told to the contributor, not changed. Building again rewrites the embedded textures' PNG bytes on this machine though every pixel is the same, which makes the `.bbmodel` diffs look larger than they are.
