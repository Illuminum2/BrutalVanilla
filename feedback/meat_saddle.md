# Feedback: meat_saddle

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (one set of four questions), icon 1 (one question on the ramps, then Ship without texel notes)

## What worked well

- `claim` made the branch, the draft pull request, the assignment and the label in one step, from a detached worktree.
- The `[axes]` card: `ids = "{state}_{source}"` with a `word` per animal and an empty word for raw gives all ten ids of the idea, the vanilla `rabbit` and `cooked_rabbit` included.
- `cooked = { flesh = "@cooked" }` kept the card short: each animal names its two ramps once.
- Overlays named after an animal (a thick fat strip for the marmot, a thin one for beaver and armadillo) and after `cooked` (crust) covered every difference with one shared drawing.
- The cards of the other meat families on their `origin/item/*` branches (`meat_steak` above all) were the best example for axis names, roles and the rim.

## What did not work

- The idea asks for "vanilla rabbit's angle", but nothing in the repository says what that is ([meat_saddle-vanilla-angle-unseen.md](meat_saddle-vanilla-angle-unseen.md)). My first concept had the wrong pose.
- `cook --kind white` came out too grey for small game: its middle shades had saturation 0.33 to 0.37 at hue 33° to 34°, against 0.54 to 0.63 at 21° to 25° in the `cooked_rabbit` anchor. I built all five cooked ramps by hand around the meat guide's cooked middle shades instead.
- The meat guide's cooked estimates for rabbit and armadillo are almost the same colour (30°, 0.44, 0.60 and 30°, 0.38, 0.60). I made the rabbit more golden and the armadillo paler to tell them apart.
- `refs --search` was refused after about five searches in a row, so there are references for the rabbit only; the other four animals' flesh colours come from the meat guide's table, not from photos.

## Tips and tricks

- Read the other meat branches before writing the card: `git show origin/item/meat_steak:items/meat_steak/item.toml`.
- Ask the rim question together with the concept's questions: it saves a round in the icon stage.
- Make the rim from the flesh ramp, step 1 on the lit side and step 0 on the shadow side. It then follows every animal's colour without a role of its own.
- A leg at 16×16 needs an ankle: a first version with straight sides read as a block; two texels narrower above the foot made it a leg.

## Problems found

- `notes --resolve` prints `mobs/meat_saddle/review/changes/...` for an item, as in [fang-notes-prints-mobs-path.md](fang-notes-prints-mobs-path.md).
- `docs/items/meat.md` names `bone` as a role of every cut; this one has none.
