# The scripts in `tools/`

One line per script beside the asset tool. The asset tool's own commands are in
[command line](../reference/command-line.md). Code: `tools/`.

## Behaviour and game

| Command | Does |
|---|---|
| `behaviour_check.py check [<id>...]` | Checks plans; `web`, `wishes`, `signals`, `speeds` print views across all plans ([the checker](../behaviour/plan-format.md)) |
| `<name>_plan.py <mob>` | What a plan compiles to ([plan compilers](plan-compilers.md)) |
| `routine_coverage.py` | Which plans compile, and why the others do not |
| `food_web.py` | Who may eat whom, as JSON |
| `bb2java.py`, `lab_species.py` | [Generated classes](../reference/java/generated-classes.md) |
| `lab.py run <file>` | Runs scenes without a window; `scenes`, `state`, `notes --wait`, `shapes` for a review in the game. `--game <dir>` names another game folder ([review](../../game/README.md#review)) |
| `lab_round.py behaviour` | Prints a short scene file |
| `gait_preview.py <mob> <output>` | Renders each planned gait at its speed |

## Trees and boulders

| Command | Does |
|---|---|
| `objects_review.py` | The review page; `--java-cmd` (`AOA_OBJECTS_JAVA`), `--definitions` (`AOA_OBJECTS_DEFINITIONS`), `--port 8790`, `--timeout`, `--log` |
| `objects_collage.py aoa:<species>` | One image of ages and seeds; `--ages`, `--seeds`, `--seed-base`, `--stand`, `--form`, `--out` |

Both start the review jar ([checking trees](../objects/checking-trees.md)).

## Repository

| Command | Does |
|---|---|
| `work.py next`, `work.py show <n> [--full]` | The open issue queue, and one issue with its claims |
| `run_tests.py [module ...]` | Tests ([tests and CI](tests-and-ci.md)) |
| `ci_paths.py`, `ci_behaviour.py <base>`, `ci_sound.py <mobs>` | What CI runs for a change; plans against the base; sound-only changes |
| `blockbench_client.py <tool> ['<json>']`, `blockbench_mcp.py` | Calls Blockbench by its MCP server, for a session that cannot load it; starts that server from a pinned checkout |

Run `python3 tools/<script> --help` where a script has options; its docstring is
the full text.
