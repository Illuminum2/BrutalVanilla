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

mobs/<id>/                    one folder per mob
mobs/AGENTS.md  CLAUDE.md     the mob pipeline's agent guide
items/<id>/                   one folder per item or family of items
items/AGENTS.md  CLAUDE.md    the item pipeline's agent guide
structures/<id>/              one folder per structure (none yet)
backlog/<id>.md               mob ideas nobody has started; written from a Mob (owner) issue
backlog/items/<id>.md         item ideas nobody has started (backlog/items/README.md)
backlog/concepts/<id>.png     the owner's concept image of an idea, if there is one
feedback/<id>.md              the agent's feedback note on the whole mob, written right before ship (feedback/README.md)
feedback/<id>-<slug>.md       an agent's problem with the workflow, tools or definitions, written when it happens

style/style-guide.md          the look every asset must match
style/palettes/<ramp>.hex     colour ramps, one RRGGBB per line, dark to light
style/*.toml                  the shared vocabularies and the drop table (reference/style-files.md)
rigs/<rig>.toml               rig types: required part and animation names

game/anim/                    the animation player, plain Java (reference/java/anim.md)
game/kit/                     the Fabric mod with the animated mob, its behaviour and renderer (reference/java/kit.md)
game/lab/                     the dev mod: scenes, GameTests, review in the game (reference/java/lab.md)
game/objects/                 the generator of trees and boulders, plain Java (game/objects/README.md)

tools/assets.py               the asset tool; its library is tools/brutalvanilla/
tools/*.py                    scripts for behaviour, the game side, objects and CI (tools/scripts.md)
tools/review/                 the review page in the browser (tools/review/README.md)
tests/                        the Python tests, their fixtures and the reference scenes (tools/tests-and-ci.md)

docs/README.md                the entry to all pages, by question
docs/mobs/  items/  objects/  how to make each kind of asset; a long guide has a folder of its name beside it
docs/behaviour/               what the animals do: how to work on it, the plan format, the design
docs/reference/               exact syntax of scripts, cards, files and commands, and the Java libraries
docs/tools/                   how the tools work, for changing them
docs/diagrams/                diagrams with their sources
docs/setup.md  review.md  vocabulary.md  lab-rounds.md    shared by every pipeline

.worktrees/<id>/              a mob's own git worktree while it is in work (git-ignored; mobs/workflow.md step 0)
```
