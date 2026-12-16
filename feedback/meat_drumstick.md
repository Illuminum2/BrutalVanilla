# Feedback: meat_drumstick

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (one set of four questions), icon 0 (Ship on the first hand-over)

## What worked well

- `feedback/meat_bird.md` named the open skin question before the drumstick was started, so it could be
  asked in the concept stage instead of being found on the sprite.
- Asking colours, direction, the second animal's shape and the rim in one `--questions-file` with the
  concept. With the rim settled there, the icon stage needed no question.
- The `[axes]` card with `word` gave the four ids without `[combinations]`.

## What did not work

- `check` compares sprites only with item folders in the same checkout. The whole bird and the steak,
  which share these animals' ramps, are on unmerged branches, so a drumstick too close to one of them
  would have passed. I ran `check` in a scratch copy with both folders added; it named no pair.
- The shared ramps had to be copied by hand from two open pull requests, files and table rows, with no
  tool to find which branch has one or whether two branches differ.
- `docs/items/meat.md` still says under "Raw and cooked" that bird skin roasts to `meat_browning`, and
  lists `meat_skin_bird` for raw skin. The contributor chose the animal's own flesh ramps again, so this
  item has no `skin` role. That makes two of the three bird cuts; the owner may want to change the text
  before the breast is made.

## Tips and tricks

- A leg reads as a drumstick once the bone has a thin shaft and two lobes with a dark notch between
  them, and the thigh narrows to it. A round knob looked like a blob, an oval thigh like a lemon.
- Keep the shape symmetrical about the diagonal x + y = 15: for every texel (x, y) also (15 - y, 15 - x).
  The stepped rim then comes out even.
- When one member is to be bigger, draw the biggest to the edges of the 16x16 first and make the others
  smaller; there is no room to grow later.
- Put the new sprites next to those of the same animals from other branches
  (`git show <branch>:items/<id>/game/textures/item/<item>.png`) while drawing.

## Problems found

- `notes --resolve` still prints the change's path under `mobs/` for an item
  ([fang-notes-prints-mobs-path.md](fang-notes-prints-mobs-path.md)).
- `docs/items/icons.md` does not say how members get a drawing of their own: an overlay cannot erase, so
  the shared drawing is left empty here, as in `horn`.
