# Feedback: spotted_hyena

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (two questions), model 1 (size question), texture 0, animated 0; the cub form 0

## What worked well

- Starting from the closest mobs' scripts: the lynx's walk, breathe, sway, gestures, bite and
  eat clips and the bear's belly-lying sleep fitted a hyena with new poses and numbers only. The
  musk ox's per-form measure dict and `poses(k, hips, ...)` pattern made the cub a table of sizes;
  the main model stayed `unchanged` through the refactor, which `build` confirms at once.
- `measure --animation walk/run` with the gait tool: both gaits clean on the first build (slide
  0.03, sink 0.06 texel at most), the cub too, without touching a key.
- `measure --pose` found the skull sweeping back into the front legs in `feeding` and `whoop_low`
  before anything was timed; `joints --animation sleep` found the forelegs folding through the
  lowered head. Both were fixed before the contributor saw them.
- `measure --animation <action>` with its seam jump and kink figures: the whoop's loop section
  placed on the fades of `between` kinked 11.7 degrees per second; moved to whole periods inside
  the fades it kinks 0.3.
- `check` naming the hurry stretch that ended 5.06 degrees off rest (the tail's lag).

Update 1: `behaviour_check.py speeds` gave the target in numbers (run 2.22 -> 8.97 blocks/s, factor 4.1 -> 1.0), and the musk ox's update (#283) showed the numbers to try; a throwaway script calling `gait.walk` on extra animations tried six swing/duty pairs in one run and found the clean one (swing 34, duty 0.28) before any rebuild. The contributor shipped it at the first hand-over.

## What did not work

- `joints` has no `--model`, so the cub's actions could not be checked with it; a throwaway script
  calling `joints.report()` found the cub's head 1.06 texels in its forelegs in `sleep`
  ([alpine_ibex-joints-no-variants.md](alpine_ibex-joints-no-variants.md), a line added).
- `refs --add` hit Commons' HTTP 429 after five downloads in a row; waiting 20 s and retrying
  worked. The message asks "is this machine offline?", which misleads
  ([alpine_ibex-refs-rate-limit-message.md](alpine_ibex-refs-rate-limit-message.md) says so already).
- The idea's size (1.4 x 0.85 blocks) was smaller than our lynx in relation to the real animals;
  the size question on the page settled it at once, but the idea could carry the same relation.

Update 1: the page had no language before it was opened; the first `--ask` went out in German (the conversation's language) and had to be sent again once the page chose English.

## Tips and tricks

- A head whose pivot sits at the top of the chest's front swings its lower back corner backwards
  when it goes down: give the pose a forward reach (`pos(0, 0, -2.5)` here) and bury a neck filler
  in the chest's front (`neck_filler`, 6x4x3) for the gap.
- A sloping neck as one box tipped about its top back edge (`neck.pivot = box.point("top",
  "back")`, -25 degrees) keeps its underside clear of the front legs; tipped about its back middle
  it sank into them.
- In a form's poses scale the moves that follow the legs by k, but not a lift that has to clear a
  fixed height: the sleeping head lies 3 texels up in both forms so the skull rests on the folded
  forelegs.
- A loop section of a formula wrapped in `between(..., fade=...)` goes on whole periods inside the
  fades, never on the fade ends.
- `lynx_dark` (4 shades) carries a plain near-black cub alone: base 2, top +0.8, bottom -0.8.

Update 1: at swing 34 the gait tool is near its edge for these 7-texel legs: swing 30 at duty 0.30 already warned of a pivot travelling 0.80 texels, and swing 36 at duty 0.26 of legs leaving their sockets by 1.01 texels; the window that is clean is narrow, so try a few pairs by script rather than one by rebuild.

## Problems found

- `joints` without `--model` (above); a form is only checked by a script.
- `measure --pose` lists the legs' lowest points only; the lowest point of a pose (here the tail
  in `front_up`, -0.62) needed a picture to find which part it was.

Update 1: `preview --animation run` writes `preview/anim_run_<n>.png` next to the tracked turnaround, not into `work/`, so it shows as an untracked file to delete before committing. Head, ears and tail of the run still rock twice a stride (RUN / 2), at 8.5 rocks a second now; nobody has seen that in the game yet.
