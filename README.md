# BrutalVanilla: assets

Models, textures and animations for **BrutalVanilla**, a
Fabric modpack for Minecraft that should still feel like Minecraft:
vanilla+, applied to everything. This repository holds the assets only; the
game code lives elsewhere. Mobs are built by Python scripts into
[Blockbench](https://www.blockbench.net/) models; you look at them on a
local review page, in preview images or in Blockbench.

## What you can contribute

- **Mobs**: a real animal as a Minecraft mob, picked from the
  [backlog](backlog/README.md). The [bear](mobs/bear/) is a worked example.
- **Structures**, later ([structures](structures/README.md)).

Mobs are made with a coding agent (Claude Code, Codex): you tell it to
"continue with the next mob", and it builds the model, texture and
animations from scripts while you give feedback on a local review page.
Building by hand works too.

## From an idea to an approved mob

1. **Claim** an idea from the [backlog](backlog/README.md): a branch and a
   draft pull request.
2. **Concept:** what the mob does, which animations that needs, its gait,
   reference images.
3. **Model** it, to the [style guide](style/style-guide.md) and its
   [rig](rigs/README.md).
4. **Texture** it from the [palettes](style/palettes/README.md).
5. **Animate** it.
6. **Ship** when you are happy on the review page; the project owner
   approves the pull request, and the mob goes into the pack.

The steps and commands: [the workflow](docs/mobs/workflow.md).

## Guides

| Guide | For |
|---|---|
| [Setup](docs/setup.md) | Python, Git, the skills, and optionally Blockbench and its agent bridge, on Windows, Linux and macOS |
| [Workflow](docs/mobs/workflow.md) | From claiming an idea to shipping the mob, step by step |
| [Contributing](CONTRIBUTING.md) | Pull requests, licence, AI rule and borrowed assets |
| [Style guide](style/style-guide.md) | The look every asset must match |
| [Layout](docs/mobs/layout.md) | The mob's folder, the mob card and the model rules |
| [Building](docs/mobs/building.md) | The script library that builds a model |
| [Review](docs/review.md) | The review page, and what the owner checks |
| [Agent guide](AGENTS.md) | Rules for coding agents: the pipelines and what they share; the mobs' own is [mobs/AGENTS.md](mobs/AGENTS.md) |

## Licence

Everything here is under [MIT No Attribution](LICENSE): use it for
anything, without credit and without having to keep the licence
([details](CONTRIBUTING.md#licence-and-your-grant)). The one exception is
the shared libraries in `game/anim` and `game/kit`: they are under the
[MIT License](game/LICENSE), which asks that copies keep its notice.
