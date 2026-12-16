# Feedback: meat_tail

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (one set of four questions), icon 4 (one question, three texel notes)

## What worked well

- Asking the shape, the rim, the new ramps and the cooked fat together in the concept stage, with drafts of every choice in one picture. All four came back in one round and the icon stage started with them settled.
- The `[axes]` card: a key that is no role (`roast`, `crust`) taken with `"@roast"` in `cooked` let each animal have its own cooked skin and crust without another drawing.
- A role whose raw ramp equals its surroundings (`sear`: the flesh or fat ramp when raw, a crust ramp when cooked) marks texels that only show when cooked. An overlay named `cooked` could not do this, since the two animals' shapes differ.
- The other meat branches as examples, and their feedback notes: the empty shared drawing with one overlay per animal and the closed dark rim came from `meat_chop`.
- The `close` warning named the same weakness the contributor did: raw and cooked looked alike while only the cut face changed (dE 3.2 on the crocodile).

## What did not work

- `docs/items/meat.md` says skin keeps its ramp when cooked, except a bird's. On the tail, where skin is most of the sprite, that made raw and cooked nearly the same and the contributor refused it. Full `meat_browning` was too brown for them; a ramp close to the raw one but warmer (`boar_bristle` for the beaver's grey, `sea_turtle_shell` for the crocodile's olive) was accepted. The guide could say what cooked skin does on cuts that show a lot of it.
- A question cannot carry a picture. To show drafts beside the questions I put my own picture into the git-ignored `refs/` with "own draft, not a reference" as its source, so it appeared on the Concept tab. `--question` with an image would be cleaner.
- `refs --search` was refused (HTTP 429) at the seventh search, as `meat_saddle` reported. The search finds file names, not contents: "beaver tail" gave train cars, a pastry shop and roof tiles, and no photo of a beaver's tail. The beaver's look comes from the meat guide and a medieval drawing.

## Tips and tricks

- Read a short note in the light of the texel it is on: "it shouldn't be as brown" on (9, 11) was about the crust on the cut face, not the skin changed one note before.
- A 16x16 skin with six steps plus flesh, fat and bone passes 12 colours quickly. Let the gleam and the crust reuse steps already in the sprite.
- `skin` counts its steps in the ramp of `[roles]`. With a 7-shade ramp there, a 6-shade member needs its own letters (steps 0, 1, 2, 4, 5, 6) to reach all its shades.
- A BeaverTails photo is a pastry. Look at every reference before the contributor does.

## Problems found

- `notes --resolve` prints `mobs/meat_tail/review/changes/...` for an item, as in [fang-notes-prints-mobs-path.md](fang-notes-prints-mobs-path.md).
- `meat_beaver_raw` and `meat_beaver_cooked` are in this pull request and in #242, unchanged. Whichever merges second gets a conflict in the rows of `style/palettes/README.md`, because both add rows at the same place.
- Cooked fat is still not the same on all meats: golden `meat_fat_cooked` here and on small game, vanilla's `cooked_porkchop` on the chop, the cooked flesh ramp on the steak.
