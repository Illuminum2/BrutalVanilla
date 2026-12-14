# Feedback: pelt

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (a question on the two members without a merged mob), icon 2 (the rim question, the close-pairs question), no texel notes

## What worked well

- `claim` printed the next steps (review page, concept skill, wait), so nothing had to be looked up.
- Overlays (`Sprite.overlay`) covered every patterned coat the idea had listed as "not possible yet (#194)" without extra files: one layer per axis value.
- `preview/icons.png` showed all 25 members with their ramps in one image, which made a check of every member cheap.
- The close-pair warning from `check` named concrete pairs, which turned straight into a question for the contributor.

## What did not work

- `claim` makes the branch itself: a worktree made with `git worktree add -b item/<id>` (as the agent guide's "one worktree per item, on its branch item/<id>" suggests) makes `claim` fail with "a branch named 'item/<id>' already exists". It needs a detached worktree (`git worktree add --detach .worktrees/<id> origin/main`); the workflow could say so.
- The idea still said patterned pelts need an overlay "the pipeline cannot do yet (#194)", though #194 is closed and overlays exist.
- Two members (dire_wolf, woolly_mammoth) have their mobs only in open pull requests, so their coat ramps were not on main. The dire wolf's `wolf_fur.hex` and its palettes table line had to be copied unchanged from its mob branch.
- The rim question that the icon skill asks always gets the same answer for flat material items. A default in the style guide would save a round.

## Tips and tricks

- For a fur family taken from mobs, read each mob's `texture.py` (`FUR = ramp(...)`) to find its main coat; `mob.toml`'s `palettes` alone does not say which ramp is the coat.
- A second role (`dark`) on a small shared detail (the spine line) gives members that share one coat ramp a little difference, and the same role carries the stripes and spots of the overlays.
- Generating the first drawing from a mask with a short throwaway script (rim from empty neighbours, a light gradient over x + y, a hash for fur clumps), then pasting it into `icon.py` as text, gives a clean start that is still editable by hand.

## Problems found

- Many furred mobs share `bear_fur` as their coat (bear, beaver, otter, bison, moose, woolly rhinoceros), so any family taken from mob coats gets close-pair warnings from `check` that cannot be fixed without leaving the mobs' colours. The contributor chose to keep them; `check` might allow an accepted pair to be marked.
