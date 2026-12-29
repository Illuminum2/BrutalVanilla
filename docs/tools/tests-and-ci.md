# Tests and CI

How to run and write tests, and which CI job a changed path starts.
Code: `tools/run_tests.py`, `tests/`, `.github/workflows/check.yml`,
`tools/ci_paths.py`.

## Run

| What | Command |
|---|---|
| All Python tests | `python tools/run_tests.py` |
| Some modules | `python tools/run_tests.py test_gait test_play` |
| The game's plain Java | `cd game && ./gradlew test` (Java 25) |
| Chosen GameTests | `./gradlew :lab:runGameTest -PgtFilter=<text>` ([how](../behaviour/working.md#run-chosen-gametests)) |
| Reference scenes | `python tools/lab.py run tests/ai_scenarios/routines.json` |

Each module runs in its own process; only failures are printed.

## Write

Tests are `unittest` modules `tests/test_<module>.py`. `tests/helpers.py` has
`BearCopy`: a temporary repository with `rigs/`, the palettes and a clean copy of
the fixture bear, to edit (`edit_card`, `edit_model`, `write`) and check. Fixtures
are in `tests/fixture/`, issue bodies in `tests/issues/`, scenes in
[`tests/ai_scenarios/`](../../tests/ai_scenarios/README.md).

`test_skills` holds the documentation to three rules: `.claude/skills` equals
`.agents/skills`, a skill's front matter names its folder, and a pipeline's docs
and skills do not link into another pipeline's.

## CI jobs

`check.yml` runs on pull requests that are not drafts, and by hand.

| Job | Runs |
|---|---|
| `changes` | `ci_paths.py` over the changed files: the scopes below |
| `check` | Python tests, `assets.py check` of the changed ids, `check --drops`, `ci_behaviour.py`, previews as an artifact |
| `game` | In 3 shards: `:anim:test`, `:lab:test`, `:lab:compileClientJava`, `:lab:runGameTest` |
| `scenes` | `routines.json`, and `must-fail.json`, which has to fail |
| `ready` | The required gate: every job that was needed passed |

`:objects:test` is **not run** by CI: run it after a change in `game/objects/`.

## Which path starts what

| Changed | Scope |
|---|---|
| `docs/`, `feedback/`, `backlog/`, root Markdown | Nothing |
| `docs/behaviour/` | Behaviour check |
| `mobs/<id>/` | Check of that mob; a model adds behaviour, game and previews; a plan or play data adds behaviour, game, scenes and previews. `review/`, `preview/`, `idea.md`, `behaviour.md`: nothing |
| `items/<id>/` | Check of that item |
| `style/palettes/<ramp>.hex`, `rigs/<rig>.toml` | Check of every asset whose card names it |
| `style/drops.toml` | Drop table |
| The behaviour vocabularies in `style/` | Behaviour, game, scenes |
| `*_plan.py`, `behaviour_check.py`, `lab_species.py`, `check.yml` | Tests, behaviour, game, scenes |
| `bb2java.py`, `bbmodel.py`, `requirements.txt` | Tests, game |
| `game/` | Game, scenes |
| Everything else, such as `tools/`, `tests/`, skills | Python tests |
