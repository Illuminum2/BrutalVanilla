# Feedback: crocodile

- Agent: Claude Code, Claude Opus 5.5 (the owner's change requests; the first version was made in an earlier session)
- Sessions: at least 3 (the third: the move to the layered clips, run without anyone on the review page)
- Rounds: 4 notes answered before the first Ship; for the change requests 1 question, answered "Yes, ship it", and no notes; for the layers pass none (no one on the review page; checked with measure, joints, check and preview)

## What worked well

- The warnings of `check` listed every missing animation and the old name `lunge`.
- `measure --pose` found the jaw 2.9 texels below the ground in the bite before the contributor saw it.
- One parameter for the added head width built the form `old`, with the same animations as the main model.
- Layers pass: `measure --animation` prints each loop section's seam, so every loop was closed in numbers before anything was rendered; `check` caught the one that did not close (a body-scale breath 0.00204 off).
- Layers pass: `preview --camera ... --time ... --standing` showed `bask` and `sleep` side by side in one picture, enough to see that they read apart.
- Update 1: (the size-up to 58 x 12 x 16 texels, by Claude Code, Claude Fable 5.2, as a subagent with nobody on the review page while it worked) saving `measure --pose` for every pose in `POSES`, `measure --animation` and `joints` before the first edit, then diffing them after, showed in numbers what the new size changed: the flat pose's feet 1.2 texels under the ground, the tucked front legs 2.2 below the belly, the hind legs 1.6 in the wider tail root.
- Update 1: `gait.walk` takes the swing in degrees, so both gaits followed the longer legs with no change to the script: stride 0.40 -> 0.47 and 0.52 -> 0.60 blocks, slide at most 0.03 texel.
- Update 1: `update` made the branch, the event and the draft pull request in one command from inside a git worktree, although `main` is checked out elsewhere.
- Update 2: the #269 selector check and `measure --animation run` answered the whole update in numbers; the contributor shipped without notes.

## What did not work

- `style/palettes/README.md` conflicted again, because every mob adds its rows at the same place. One file per ramp, or rows sorted by name, would avoid most of it.
- `joints` marks an opening mouth as gaps, so real faults are hard to find in its list.
- In a new checkout the first `notes --wait` handed over the old approvals and ended with "commit and push the update now", before anyone had looked at the changes.
- Layers pass: `joints` has no `--model`, so neither the old animations nor the form `old` could be checked without copying a `.bbmodel` over the main one ([crocodile-joints-no-model.md](crocodile-joints-no-model.md)).
- Layers pass: the owner's 4 December request asked for a loop section in `death_roll`, the brief for this pass listed loop sections for `hiss` and `eat_ground` only. I left `death_roll` without one; its roll speeds up and slows down through the whole clip, so a seamless one-turn loop would need the roll rebuilt with a steady middle.
- Update 1: nothing scales a scripted mob. Every size, corner, pivot, texel offset of a pose and every height or length threshold in `texture.py` (17 of them) was changed by hand; a model whose measures come from a few named numbers would have made this a small change.
- Update 1: pivots must be whole texels, so a leg 5 wide and long (1.2 times 4) cannot turn about its middle; the hip is half a texel off. `building.md` says so for `point()`, but offers no way for odd sizes.
- Update 1: a full `joints crocodile` takes over two minutes and `measure` in a loop over ten clips as long, past a default command timeout; `joints --animation <name>` was the way to iterate.
- Update 1: which sign and axis spreads a leg that is already turned 78 degrees back took three builds to find (roll either way made it worse, yaw +8 on the right leg was it); `vocabulary.md` gives the signs for a part at rest only.
- Update 1: as the session that ran this update reports, the review page offered the owner no approval while no agent was waiting on it (this run was told not to block on `notes --wait`); an update handed over by an agent that has already finished cannot be approved until some agent waits again.
- Update 1: the skill wants the reason settled with the contributor in the conversation and the questions on the page; a delegated run has neither, so every open point became a call of the agent's (listed on the page with `--ask`).
- Update 2: (run timing for #253) a longer dash swing pushed the forelegs deeper into the jaw (1.14 -> 1.93 texels at swing 30); a smaller swing with a shorter duty (25, 0.35) and the head reaching 0.6 texel forward in the run brought it back to 1.16. The jaw sits beside the forelegs at rest, so any longer stride meets it.

## Tips and tricks

- Net jaw angle is head plus jaw: raise the head by half of what the jaw opens to keep the jaw tip off the ground.
- A roll of two whole turns can end on 720 degrees, which looks like the rest pose, so it needs no turn back.
- Layers pass: a loop section with a breath on the body's scale needs `tolerance={"scale": 0.001}` on the Timeline; the default 0.002 leaves the seam just over `check`'s limit.
- Layers pass: pick the loop section's length first, then make every period inside it divide it (hiss: jaw tremble 0.25 -> 0.2 s so that 1.6 s holds 8).
- Update 1: to size a mob up, choose each part's new size separately (nearest whole texel, widths even) and keep the rules that tie parts together (the head 1 below the belly, each tail part a texel inside the one before and one lower): then offsets such as the flat pose's 1.05 for head and tail tip stay as they were.
- Update 1: rotations and scales do not change with size; only `pos(...)` offsets, `about=` points and constants like `DROP` do. Search the script for those first.
- Update 1: a part made wider can swallow a neighbour in a pose that was clean before (the tail root, 6 -> 8 wide, took the tucked hind legs); check the poses' `at joints` lines against the saved ones, not only `through each other`.
- Update 2: stride is about 2 * leg * tan(swing) / (16 * duty) blocks, so a shorter duty lengthens the stride without turning the legs further; pick swing and duty from that, then the clip length from stride / plan speed.

## Problems found

- `run`: the front legs sink 1.03 texels into the back of the jaw, over the aim of 1. A smaller swing (22 to 19 degrees) hardly changed it. The contributor was told and chose to ship.
- The scars of the form `old` are hard to see in a still picture. The contributor was told and chose to ship.
- Layers pass: `joints` still lists the open mouth's teeth and the lying pose's leg-to-tail and head-to-leg gaps (0.6 to 1.7 texels) as CHECK, as it did for the old `idle` and `sleep`; they are the same poses as before and were left as they were.
- Update 1: `behaviour.md` says the walk is about 0.8 blocks per second; the play data gives 0.47 blocks in 1.2 s, 0.39 per second (0.33 before the update). Left as it was.
- Update 1: `measure --pose flat` called a foot 0.05 above the ground "on the ground" in the model before the update and "lifted" after it, at the same height.
- Update 1: after the size-up the hind legs sink 1.08 texels into the tail root in `attack`, and the front legs 1.28 (walk) and 1.17 (run) into the back of the jaw, a little over the aim of 1 as before; `joints` marks them CHECK and `check` passes.
- Update 2: `joints` marks the tongue 0.7 texel off the torso in `run` (the head reaches forward); the tongue is hidden in the shut mouth. The forelegs still cut 1.16 texels into the jaw, as before (1.14).

