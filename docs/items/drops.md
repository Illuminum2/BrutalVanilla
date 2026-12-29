# Drops

Which mob drops which items. The item families list their animals; the
drops table is the other direction, one entry per mob, so a mob's drops
are decided in one place and the families are checked against it. It
adds to [the layout](layout.md) and [meat](meat.md).

## The table

[`style/drops.toml`](../../style/drops.toml) has one table per mob id,
for every mob in `mobs/` and every mob idea in `backlog/`:

```toml
[bison]
meat = ["steak", "ribs", "haunch", "shank"]   # meat cuts, each raw and cooked: made by meat_<cut>
other = ["pelt", "horn"]                      # other drops of ours: item family ids

[cattle]
meat = ["steak", "ribs", "shank"]
vanilla = ["leather"]                         # vanilla items, by vanilla item id

[goblin]
nothing = true                                # drops nothing
```

- **`meat`** names cuts by the family's word: `steak` is made by
  `meat_steak` ([the cuts](meat.md#the-cuts)).
- **`other`** names item families of ours by their id: `pelt`,
  `thick_hide`, `antler`, `horn`, `tusk`, `fang`, `large_feather`.
- **`vanilla`** names vanilla items the mob drops, kept apart: this
  repository does not make them.
- **`nothing = true`** says the mob drops nothing. That is a decision; a
  mob without a table is one nobody has decided yet.

A key left out means none of that kind: a predator has no `meat`.

## What it holds

What is dropped, nothing more. How many, how often, the food values and
the cooking recipes are game data, set in the pack's mods and not in
this repository.

## Who changes it

The owner. A change is decided in the table first; then the item
families follow: a new drop gets its family's idea or a value in the
family's card, and a removed one loses it.

## The vanilla animals' meat

Decided with the table (#197): the reworked vanilla animals keep the
vanilla item ids, so vanilla recipes keep working. Their sprites are
redrawn from scratch, close to vanilla's silhouette. Each vanilla meat
is one combination of a cut family:

| Mob | Cut | Raw | Cooked |
|---|---|---|---|
| cattle | `meat_steak` | `beef` | `cooked_beef` |
| domestic_pig | `meat_chop` | `porkchop` | `cooked_porkchop` |
| domestic_sheep | `meat_haunch` | `mutton` | `cooked_mutton` |
| chicken | `meat_bird` | `chicken` | `cooked_chicken` |
| european_rabbit | `meat_saddle` | `rabbit` | `cooked_rabbit` |

The family gives the combination its id in `[combinations]`
([families along axes](../reference/item/item-toml.md#families-along-axes)).

## The checks

`python tools/assets.py check --all` reads the table. A broken table is
a problem: TOML it cannot read, a key other than the four above, a list
that is not of `snake_case` ids or names one twice, an entry with no
drops and without `nothing = true`, or with both. Where the table and
the repository disagree, it warns:

- a mob (in `mobs/` or `backlog/`) has no entry;
- an entry is for an id that is no mob;
- a drop is made by no item: there is neither `items/<id>/` nor
  `backlog/items/<id>.md`;
- a family whose card has `mob_axis` has a value whose mob's entry does
  not drop it, or a mob's entry drops a family that has no value for it.
  A value whose combinations `[combinations]` all leaves out counts as
  none.

Item ideas are not compared: their members are a table in words, until
the concept stage writes them into the card.
