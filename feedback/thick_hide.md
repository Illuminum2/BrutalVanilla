# Feedback: thick_hide

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (two questions), icon 3 (the rim question, two general notes)

## What worked well

- `claim` in a worktree made with `git worktree add --detach .worktrees/<id> origin/main` worked at once: branch, draft pull request, issue label and assignee in one step.
- The `[axes]` card with `mob_axis = "source"` and `word` gave the idea's five ids exactly, and every ramp was already there from the mobs.
- Overlays fit "one outline, a surface of its own per animal" without a workaround.
- `preview/icons.png` showed after each build what the text drawing did not: a first slab whose edge broke into stripes, a second that looked like a cut of meat.

## What did not work

- The idea's "folded slab" cost a round. It was drawn as asked and the contributor then wanted it closer to vanilla's leather, which lies flat. At 16×16 a folded slab with a visible fold easily reads as a lump, a loaf or meat. The concept stage has only words to approve, so this came out first in the icon stage.
- The close warning for rhino and elephant (dE 8.7) could not be cleared: the idea asks for both mobs' own skin ramps, and `rhino_hide` and `rhino_hide_old` are close. Different surfaces moved it only between 8.6 and 9.7. I told the contributor, who shipped it as it is.
- `notes --resolve` prints a `mobs/` path for an item's diff ([fang-notes-prints-mobs-path.md](fang-notes-prints-mobs-path.md)).
- `check --all`, the only documented way to check the drops table, did not finish within 500 seconds in a worktree and I stopped it. `antler` reported over two minutes for the same.

## Tips and tricks

- For a material that has a vanilla neighbour, start from how that neighbour lies (leather: a flat skin with corner flaps) in an outline of your own, and show what is different (here the thickness) with one feature.
- Generate the drawing in a throwaway script: a mask per row, lit where the left or upper neighbour is empty, a step darker at the lower right, then edge and rim below the lowest skin texel of each column. A note such as "make the edge smaller" is then one changed number. Paste the result into `icon.py` as text.
- Keep a pale cut edge to one texel of a middle step (`edge` 2). Two texels with the lightest step look like a painted stripe.
- A horizontal or stepped edge reads as layers; a 45° edge with one-texel layers turns into a checkerboard.
- The drops table alone is checked in seconds with `PYTHONPATH=tools python -c "from pathlib import Path; from brutalvanilla import drops; w = []; print(drops.check_drops(Path('.'), w), w)"`.

## Problems found

- The white rhinoceros and the African bush elephant share nearly the same grey (`rhino_hide`, `rhino_hide_old`), so every item family with both will get the close warning.
- `check --all` is too slow to use for one item; a `check --drops`, or the drops check for the item's family inside `check <id>`, would help.
