# Feedback: moose

- Agent: Claude Code (Claude Opus 5.5) for the rework; the earlier sessions are not recorded here
- Sessions: at least 2 (the first version, then this rework after the owner's review)
- Rounds: first version, from notes.json: concept 1, model 1, texture 1, animated 2. Rework: body 1, animations 1, forms and coats 0 (all accepted the first time)

## What worked well

- `status moose` put the owner's requests and the next step in one place.
- `measure` on bison and ibex, and reading the red deer's script, gave clear targets (legs 2x2 at 22 high, so 3x3 at the moose's 34).
- `measure --pose` with "lowest point" found feet and the dewlap in the ground before anyone saw them, also with `--model` for a form.
- `gait.walk` made trot and gallop with at most 0.09 texel of slide on the first try.

## What did not work

- The first version passed every check with 72 boxes, and the owner sent it back as too detailed. `check` could warn about the box count next to the closest mobs.
- `joints --sweep` and the full `joints` took many minutes; see [moose-joints-slow](moose-joints-slow.md).
- `build` grew to about 2.5 minutes per model with 13 animations and 3 models; a dewlap angle means waiting for all three.
- After an owner's review that asks for a new body, the card stays at `stage = "animated"` and the page has no approval button for the body. I used a question ("Is the new body right?") instead.

## Tips and tricks

- Head tipped nose-down: rotate the head group and turn the antler groups back by the same angle, so the antlers stay upright.
- A sloping hump: one box in its own part, pivot at its back top edge, tilted about 14 degrees; its lower corners stay inside the chest.
- Keep the hip pivots when the legs get thinner, so the old poses still stand on the ground.
- Lying down on long legs: an extra pose halfway, with the hocks bent, keeps the feet out of the ground. Shift the folded legs a little sideways so they stay hidden in the body.
- Build all models in parallel (`build`, `build --form ...`).

## Problems found

- `joints` has no option for a form, so the female and the old bull were checked with `measure` only (walk, sleep and four poses), not for gaps.
- `measure` gives no foot slide for trot and run from the card; only `gait.walk`'s own result has it.
- `behaviour.md` says the walk tool cannot plan a knee; the knee here bends only while the foot is in the air.

## Owner pass (2026-12-04)

A further model rework from the owner's 3D-review note, by Claude Code (Claude Opus 5.5) on the
owner's side. Notes 8 to 17 on the page: plan, blockout, two antler rounds, jaw, hump, ears,
eyes, the two grazes; then "Ship it".

- What worked: planning on the page as questions with today's numbers next to the red deer's
  (55 boxes, leg tops 5x6/5x8 against the red deer's 3x3/3x6) got four answers in two minutes. A
  throwaway script around `geometry.cube_matrices` and `Pose.offsets` printed every cube's world
  box in a pose in seconds, much faster than `measure --pose` or `joints` for tuning kneeling and
  lying poses.
- What did not: the first 3D palm was built from a written idea of a palm (a plate lying out from
  the beam) and was wrong twice; the owner's photos settled it (beam out sideways, a broad plate
  rising, face to the front, sweeping back and out). Ask for or look at a photo before modelling
  antlers. A yaw sign was wrong once: check a new angled part from the top view before handing it over.
- Eyes painted by model-space height move when the head is tilted at rest; place face features
  by the face's own rows (`feature` on the side face), not by `p.y`.
- `notes --wait` returns at once while any note is open, so it cannot wait for answers to
  questions asked while a note is open; I polled `notes` in a background loop instead.
- A second eating animation needed a vocabulary table outside the mob's folder
  (style/animations.toml), which AGENTS.md forbids and docs/animating.md asks for; the owner
  chose it on the page.
