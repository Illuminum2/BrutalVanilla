# Backlog

Mob ideas waiting to be made, one file per idea: `backlog/<id>.md`. The
project supplies them; if you have an idea of your own, open a **Mob
idea** issue instead of adding a file.

Every mob issue has its idea file, and every idea its issue. A new mob
starts as a **Mob (owner)** issue: when it is opened, a GitHub Action
(`.github/workflows/idea-from-issue.yml`) writes `backlog/<id>.md` from
the form's fields, links it to the issue and commits it to `main`; it
comments on the issue with the file, or with the fields still missing
(edit the issue and it tries again). Each run goes through every open mob
and item issue, so several opened at once all get their file. An idea written by hand gets its
issue in the same change: open the issue with the title `<Name> (<id>)`
and the label `mob`, and the Action adds the `Issue:` line to the file.

## An idea's format

Each idea follows [TEMPLATE.md](TEMPLATE.md):

- **Its issue**: a line `Issue: <link>` under the title. Every idea has a
  GitHub issue labelled `mob`, whose `status:` label shows whether it is
  free or how far it is ([the mob's issue](../docs/mobs/workflow.md#the-mobs-issue)).
- **The card fields** in a TOML block, which `claim` copies into the mob
  card ([format](../docs/mobs/layout.md#the-mob-card-mobtoml)): the animal, its
  habitat in plain words, its size in blocks, its tier
  ([tiers](../style/style-guide.md#animation)), its [rig](../rigs/README.md)
  and the vanilla mobs it must look right next to.
- **Suggested forms and coats** in `[forms]` and `[coats]` tables, if any
  ([forms and coats](../docs/mobs/layout.md#forms-and-coats)): sex and age
  where they show ("female = no antlers"), and colours with where or when
  they are seen ("winter = paler fur, for snowy mountains"). The
  contributor decides which to make. Older entries have `[variants]`;
  the concept stage sorts them into forms and coats.
- **What it does:** a few sentences on how it moves and behaves, from which
  the agent writes `behaviour.md`.
- **References:** links to footage, photos and encyclopaedia pages, which
  the agent gathers reference images from. Never images in the repository.

## Concept images

Most ideas have a concept image, `concepts/<id>.png`: a draft of the look
the owner has in mind (proportions, colouring, what makes the animal
readable). It is a target to aim at, not a reference to copy: never trace
it, sample its colours or use it as a texture
([AI rule](../CONTRIBUTING.md#using-ai)). The photos and footage in the
idea's references decide how the real animal looks and moves.

## Claiming an idea

`python tools/assets.py next` lists the ideas nobody has claimed, and
`python tools/assets.py claim <id>` claims one: it pushes a branch
`mob/<id>`, moves the idea to `mobs/<id>/` and opens a draft pull request
([workflow](../docs/mobs/workflow.md#1-claim-the-next-idea)). If you stop, close
the pull request, delete the branch and set its issue back to
`status: free`, and the idea is free again.
