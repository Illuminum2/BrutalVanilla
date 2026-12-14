# Feedback: meat_chop

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (approved without notes), icon 5 (one set of three questions, four notes)

## What worked well

- `claim`, `refs --add` and the `[axes]` card with `word` and `[combinations]` gave all 16 ids (with
  `porkchop` and `cooked_porkchop`) at the first try, and the drops table check had nothing to say.
- The `close` warning. The contributor had the same complaint as the number: the pairs it named were the
  ones they asked to have told apart.
- Asking about the ramps, the similar members and the rim in one `--questions-file`, with a draft already
  on the Icon tab, settled all three in one round.
- `--wait` returning at once for an accepted answer or a language change; nothing was missed.

## What did not work

- The flesh ramps are shared between cuts that are in work at the same time on different branches
  ([meat_chop-shared-ramps-in-parallel.md](meat_chop-shared-ramps-in-parallel.md)).
- `docs/items/meat.md` says a cut is one drawing for all animals. With 16 members whose cooked browns lie
  close together, colour alone could not keep them apart: after spreading the ramps as far as they looked
  like meat, 11 to 18 pairs were still under dE 10. Giving saiga, chamois and boar a cut of their own
  brought it to none. The guide could allow a few shapes per cut.
- Overlays cannot erase, so the shared drawing is empty and every animal's cut is an overlay, as `horn`
  did it. `docs/items/icons.md` still does not describe this.
- `meat_fat_cooked` was too golden for the contributor ("it shouldn't be as golden", on ibex and chamois).
  The cooked chops use the vanilla `cooked_porkchop` ramp for their fat instead, so they differ from the
  guide ("every cooked fat") and from the steak and the ribs. The owner may want one answer for all cuts.

## Tips and tricks

- "More like Minecraft" on a food sprite meant: one closed dark rim in the meat's darkest step, also
  around the fat (the fat's own darkest step vanishes into the slot grey), the item on the diagonal,
  fewer streaks, one small highlight. Start there.
- With several shapes in one family, put the grill lines and the wet gleam on texels that are flesh in
  every shape; then the `raw` and `cooked` overlays work for all.
- To spread ramps, search hue, saturation and lightness of the middle shades near the guide's estimates
  for the largest smallest dE, then look: without a hue limit of about 30 degrees cooked meat turns olive.
- In zsh, `git show $b:style/...` is read as a `:s` modifier and fails silently; write `"${b}:style/..."`
  or run the loop in bash.

## Problems found

- The drops table is only checked by `check --all`, which had printed nothing after three minutes here and
  ended without a result. I called `drops.check_drops` from Python instead. A `check <id>` that also
  compares this item with the drops table, or a `check --items`, would save that.
- `notes --resolve` still prints the change's path under `mobs/` for an item
  ([fang-notes-prints-mobs-path.md](fang-notes-prints-mobs-path.md)).
- `item/meat_steak` and `item/meat_ribs` hold different versions of the same ramps; the second to merge
  will conflict.
