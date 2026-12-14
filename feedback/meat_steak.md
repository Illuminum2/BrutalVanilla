# Feedback: meat_steak

## What worked well

- `[axes]` with `"@cooked"` made 34 members from one 16-line drawing and a 20-line card.
- Overlays built from the drawing itself (`ICON.translate`) kept the cooked and lean variants in step with every redraw.
- The meat guide's middle-shade table gave a concrete start for 16 new ramp pairs; shifting bison's built ramps to each estimate kept them all built the same vanilla way.

## What did not work

- The first drawing followed the meat guide literally (fat cap, marbling dots, yellow fat for grass-fed animals, golden cooked fat). The contributor found it "yellow with yellow dots" and asked for something closer to vanilla beef. The guide's yellow fat and `meat_fat_cooked` read badly at 16x16 on a steak.
- `check`'s "hard to tell apart" warning fires for dozens of pairs: 17 dark red meats and their cooked browns cannot all be dE 10 apart. 76 warnings remain after spreading the ramps.

## Tips and tricks

- Generate an overlay from the drawing (map some characters, blank the rest) instead of hand-copying 16 rows; it cannot drift.
- Ask the rim question and the new-ramps question together with the first hand-over, so the contributor answers both in one pass.

## Problems found

- The meat guide's table still holds the estimates; the built middle shades of the new ramps (several moved apart on the contributor's request) are not written back to it, since `docs/` is outside the item's folder.
- A `--question` cannot be replaced while unanswered; switching the page language left a German question open until I deleted `review/questions.json` by hand.
- The similarity warning needs a threshold or an opt-out for families along an animal axis.
