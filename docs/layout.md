# Repository layout

What lives where. Each pipeline's own folders and formats are in its
layout guide: [mobs](mobs/layout.md), [items](items/layout.md).

```
README.md  CONTRIBUTING.md  LICENSE
AGENTS.md  CLAUDE.md          guide for coding agents: the pipelines and what they share (CLAUDE.md imports AGENTS.md)
.agents/skills/               the skills, named <pipeline>-<what>: for mobs one per stage (mob-concept, mob-model,
                              mob-texture, mob-animation), mob-continue and mob-update; for items item-concept,
                              item-icon, item-held and item-continue; for objects object-tree
.claude/skills/               the same skills, copied for Claude Code (setup.md)
.github/                      CI (workflows/), the issue forms (ISSUE_TEMPLATE/) and the pull request template
docs/                         what every pipeline shares: this file, setup, review, vocabulary
docs/mobs/                    the mob pipeline's guides: workflow, layout, building, checking, texturing, animating, clips/
docs/items/                   the item pipeline's guides: workflow, layout, icons, meat, drops (the pipeline is not open yet)
docs/objects/                 the object library's guides: trees (building) and checking-trees
style/style-guide.md          the look every asset must match
style/palettes/<material>.hex colour ramps, one RRGGBB per line, dark to light
style/drops.toml              which items each mob drops (docs/items/drops.md)
rigs/<rig>.toml               rig types: required part and animation names
backlog/<id>.md               mob ideas nobody has started; written from a Mob (owner) issue
backlog/items/<id>.md         item ideas nobody has started (backlog/items/README.md)
backlog/concepts/<id>.png     the owner's concept image of an idea, if there is one
feedback/<id>.md              the agent's feedback note on the whole mob, written right before ship (feedback/README.md)
feedback/<id>-<slug>.md       an agent's problem with the workflow, tools or definitions, written when it happens
mobs/<id>/                    one folder per mob
mobs/AGENTS.md  CLAUDE.md     the mob pipeline's agent guide
items/<id>/                   one folder per item or family of items
items/AGENTS.md  CLAUDE.md    the item pipeline's agent guide
.worktrees/<id>/              a mob's own git worktree while it is in work (git-ignored; mobs/workflow.md step 0)
structures/<id>/              one folder per structure
tools/                        Python tools (python tools/assets.py --help), the review page (tools/review/README.md), Blockbench launcher
```
