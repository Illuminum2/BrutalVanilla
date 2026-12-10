# <Name>

Issue: <the idea's issue on GitHub, if it has one>

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "<id>"                     # the name in snake_case; also the file name: backlog/items/<id>.md
name = "<Name>"
what = "<what it is and what it is for, in plain words>"
neighbours = ["<vanilla_item>"] # vanilla items it must look right next to
parts = ["icon", "held"]        # what it has, of: icon | held (docs/items/layout.md#stages)
held = "handheld"               # with the part held: handheld | handheld_rod | generated

[members]                       # optional: a family that shares one drawing; leave out for a single item
<item_id> = {}
```

## Drawing

Optional: what the one drawing shows, at which angle and size. An idea
for a cut of meat calls it `## Cut`. Kept as the issue wrote it.

## Members

Optional, for a family: a few words and a table, one row per member with
its item id and how it differs. Kept as the issue wrote it; the concept
stage writes the members into the card's `[members]`.

| Member | Item | How it differs |
|---|---|---|
| <what> | `<item_id>` | <its colours or material> |

## What it is

A few sentences: what it is made of, how it is used, what sets it apart
from the vanilla items next to it, and for a family what differs between
its members. The agent turns this into `concept.md`.

## References

- <link to photos of the real thing, if there is one>
- <link to an encyclopaedia page>
