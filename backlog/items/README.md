# Item backlog

Item ideas waiting to be made, one file per idea: `backlog/items/<id>.md`,
in the format of [TEMPLATE.md](TEMPLATE.md). The project supplies them.

- **The card fields** in a TOML block, which `claim` copies into the
  item card ([format](../../docs/items/layout.md#the-item-card-itemtoml)):
  what the item is, the vanilla items it must look right next to, its
  parts and how it is held. A family lists its members; their ramps are
  chosen in the icon stage.
- **What it is:** a few sentences, from which the agent writes
  `concept.md`.
- **References:** links only, never images in the repository.

`python tools/assets.py next` lists the ideas nobody has claimed, each
on a line that starts with `item`; `claim <id>` takes one
([workflow](../../docs/items/workflow.md)). An idea has no issue form
yet; if it has an issue, its link goes on the `Issue:` line.
