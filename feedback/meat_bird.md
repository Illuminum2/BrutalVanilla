# Feedback: meat_bird

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions), icon 3 (the ramps question, two notes)

## What worked well

- `claim` did the branch, the card, the issue label and the draft pull request in one step.
- The `[axes]` card with `word` and `[axes.state] raw = { word = "" }` gave all eight ids, the
  vanilla ids `chicken` and `cooked_chicken` included, without any `[combinations]`.
- Asking the rim question together with the concept's questions saved a round in the icon stage.
- The `close` warning steered the ramps: with one shared skin the birds were 5 to 9 dE apart; with
  wider ramps and the whole bird recoloured, every pair is over 10.

## What did not work

- `docs/items/meat.md` gives a whole bird one raw skin (`meat_skin_bird`) and one cooked skin
  (`meat_browning`) for every animal. The contributor rejected that on the sprite ("don't just change
  one part of the meat per variant and when cooked, but the whole"). Now `skin` takes the animal's
  flesh ramp, raw and cooked. I changed only the rows of the four birds there; the sentence under
  "Raw and cooked" still says bird skin roasts to `meat_browning`, and the shared ramps still list
  `meat_skin_bird` for raw bird skin, which no item uses now. The owner should decide before the drumstick and the breast are made.
- A new ramp may go into `style/palettes/` only after the contributor agreed, but the icon cannot
  be built or shown without it, so they agree to hex codes unseen. I first wrote the ramps into the
  folder too early, took them out again before any commit, tuned in a scratch copy of the
  repository, and asked. Two agreed ramps changed afterwards, once seen on the sprite. A preview
  from uncommitted ramps, or agreement at the icon's hand-over, would fit better.
- The estimates for heron and gull lie too close to the capercaillie's to be told apart in a slot,
  so the built ramps depart from them, the cooked gull and heron most (lighter).

## Tips and tricks

- Draw in a scratch copy (`git archive HEAD tools style items backlog docs mobs | tar -x -C <dir>`):
  `build` and `check` run there as usual.
- Overlays apply in axis order, so a `cooked` overlay paints over an animal's overlay. Leave the
  texels an animal's overlay changes out of it, or keep the cooked overlay tiny.
- Keep a texel or two free at the top and right in the shared drawing when one member is to have
  longer parts: an overlay can add, not erase.
- Two roles on one ramp (`flesh` and `skin`) keep the parts swappable apart and the colours few.

## Problems found

- `notes --resolve` names the change diff under `mobs/meat_bird/` although the item lies in `items/`
  (also in [fang.md](fang.md)).
- `refs --search` fails with HTTP 429 when several agents search at once and then asks "is this
  machine offline?"; pauses of about 12 seconds between calls were enough.
- Commons has hardly any picture of raw, dark game bird meat, so the wild birds' colours come from
  the guide's words, not from a photo.
