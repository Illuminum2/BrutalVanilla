# Feedback: antler

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (one question), icon 1 (one question, then Ship without texel notes)

## What worked well

- `next`, `claim` and the issue labels: `claim` set `status: concept`, assigned the issue and opened the draft PR in one step.
- `refs --search` / `--add` for Wikimedia Commons worked at once and wrote `sources.json`.
- The `[axes]` card with `mob_axis = "source"` fit the per-animal family exactly, and `check` confirmed the drops table agrees.
- Overlays (`overlay("moose", ...)`) answered the idea's open point (the moose's palmate shovel) without a second folder, which would have broken the drops table's `antler` entry for the moose.
- `preview/icons.png` with ramp swatches under each member made it easy to compare the three members in one image.

## What did not work

- The pipeline is "not open yet" (items/AGENTS.md: only when the owner asks), but `next` lists only items once the mob backlog is empty and the issue has a bot comment inviting a claim. The contributor had to decide whether to go ahead. One clear line in the issue form ("open for contributors: yes/no") would settle it.
- A ramp swapped to a shorter ramp (moose: `bear_muzzle`, 5 shades, against `boar_bristle`, 7) maps the rim step 1 onto a mid shade, so the moose's rim is weaker than the others'. It is documented, but easy to miss.

## Tips and tricks

- For an antler, take the ramps the mobs already use on their antlers (`grep -n antler mobs/<id>/texture.py`): the item then matches the animal.
- Draw the shape first, then generate the shadow-side rim in a throwaway script (empty texel whose left or upper neighbour is filled) and paste it into the drawing as its own character, so `icon.py` stays a readable text sprite. For an overlay, compute the rim of the combined shape and keep only the texels that differ from the base.
- Run each `notes --wait` in a short shell loop that repeats while it prints `NOTHING YET`.

## Problems found

- `check --all` took over two minutes in a worktree and was moved to the background; for one item `check <id>` is enough, but the workflow suggests `--all` for the drops checks.
