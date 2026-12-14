# Item backlog

Item ideas waiting to be made, one file per idea: `backlog/items/<id>.md`,
in the format of [TEMPLATE.md](TEMPLATE.md). The project supplies them.

Every item issue has its idea file, and every idea its issue. A new item
or item family starts as an **Item (owner)** issue: when it is opened, a
GitHub Action (`.github/workflows/idea-from-issue.yml`) writes
`backlog/items/<id>.md` from the form's fields, links it to the issue and
commits it to `main`; it comments on the issue with the file, or with
the fields still missing (edit the issue and it tries again). Each run
goes through every open item and mob issue, so several opened at once
all get their file. An idea written by hand gets its issue in the same
change: open the issue with the title `<Name> (<id>)` and the label
`item`, and the Action adds the `Issue:` line to the file.

An idea has:

- **Its issue**: a line `Issue: <link>` under the title. Its `status:`
  label shows whether the item is free or how far it is
  ([the item's issue](../../docs/items/workflow.md#the-items-issue)).
- **The card fields** in a TOML block, which `claim` copies into the
  item card ([format](../../docs/items/layout.md#the-item-card-itemtoml)):
  what the item is, the vanilla items it must look right next to, its
  parts and how it is held. A family lists its members; their ramps are
  chosen in the icon stage.
- **Drawing** (or **Cut**, for a cut of meat) and **Members**, if the
  issue has them: what the one drawing shows, and a family's members as
  a few words and a table, kept as the issue wrote them. The concept
  stage writes the members into the card's `[members]`.
- **What it is:** a few sentences, from which the agent writes
  `concept.md`.
- **References:** links only, never images in the repository.

`python tools/assets.py next` lists the ideas nobody has claimed, each
on a line that starts with `item`; `claim <id>` takes one
([workflow](../../docs/items/workflow.md)). The item pipeline is not
open yet: an item is made only when the owner asks for it, unless its
issue says otherwise.
