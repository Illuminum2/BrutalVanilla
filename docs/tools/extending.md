# Extending the tools

Where a new command, check, word, compiler or pipeline goes, and what has to
change with it. Code: `tools/brutalvanilla/`, `tools/`.

## A command

1. In `cli.py`: a function `cmd_<name>(args) -> int` that returns the exit code,
   and `p = sub.add_parser(...)` with `p.set_defaults(run=cmd_<name>)`. The work
   itself goes in its module, not in `cli.py`.
2. `args.root` is the repository, `args.mob` the id; `--root` lets a test use a
   temporary one. Use `_load` for a model and `_save` for an image.
3. A row in [command line](../reference/command-line.md) and a test.

## A check on mobs or items

1. In `check.py` a function that takes the `Report`, called from `check_mob`; for
   items in `items.check_item`.
2. Report with `r.add(path, what, fix)`: it prints `path: what. fix`. `fix` tells
   the contributor what to do. A judgement goes in `warnings`, which do not fail.
3. A test with `BearCopy`: change one thing, expect the one line.
4. The rule in [model rules](../mobs/layout/model-rules.md#model-rules-the-checker-enforces) or
   [the item rules](../items/layout.md#rules-the-checker-enforces). Run
   `check --all` first: merged assets must still pass.

## A word in a vocabulary

Add the table to its [style file](../reference/style-files.md). An animation or
form name needs nothing else. A word of the behaviour plan also needs a compiler,
or it is only deferred.

## A `[play]` key

In `play.py`: `KEYS` (which kinds of clip), its shape in `SHAPES`, its checks in
`check_clips`, and the output of the file. A change the game must know raises
`FILE_FORMAT`; then `bb2java.py` and `PlayData` follow. Document it in
[the play table](../reference/mob/play-table.md) and
[play.json](../reference/mob/play-json.md).

## A plan compiler

1. `tools/<name>_plan.py` with a function that takes the merged plan and returns
   the Java expression and what it defers.
2. A new kind of life is added to `compile_any` in `lab_species.py`; a part is
   called by the compilers it belongs to.
3. Its test, its row in [plan compilers](plan-compilers.md), and the kit class it
   fills. A file named `*_plan.py` starts the right CI jobs by itself.

## A shape of the object library

[Adding a shape](../objects/adding-a-shape.md).

## A pipeline

A pipeline is one kind of asset with its own guide and skills. The item pipeline is
the pattern:

| Part | Item pipeline |
|---|---|
| Root folder with its rules | `items/`, `items/AGENTS.md` |
| Module: card, build, checks | `tools/brutalvanilla/items.py` |
| Branches in the commands | `_is_item` in `cli.py`; ids and branches in `workflow.py` |
| Issue form and its idea file | `.github/ISSUE_TEMPLATE/`, `issueidea.py`, `backlog/items/` |
| Review page | `tools/review/item/`, the `/api/item` routes |
| CI scope | `ci_paths.py` |
| Guides, reference, skills | `docs/items/`, `docs/reference/item/`, `.agents/skills/item-*` |

Name the skills with the pipeline's prefix and add it to the allowed ones in
`tests/test_skills.py`. Guides and skills of a pipeline link only to their own and
to shared pages.
