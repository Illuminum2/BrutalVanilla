# How the tools work

For someone changing the tools, the review page or CI. To use them, see the
[command line](../reference/command-line.md).
Code: `tools/`, tests in `tests/`.

![From card and scripts to game classes](../diagrams/asset-build.png)

| Page | Answers |
|---|---|
| [Library modules](library-modules.md) | What each module of `tools/brutalvanilla/` does, and who calls whom |
| [Stages](stages.md) | What each stage of a mob, item or object reads and writes |
| [Review server](review-server.md) | The review page's server: routes, files, state |
| [Plan compilers](plan-compilers.md) | From `behaviour.toml` to Java |
| [Scripts](scripts.md) | Every script in `tools/`, one line and its command |
| [Tests and CI](tests-and-ci.md) | How to run and write tests; which CI job runs for which path |
| [Extending](extending.md) | Add a command, a check, a vocabulary word, a compiler, a pipeline |

`tools/assets.py` is only the entry: it checks the packages and calls
`brutalvanilla.cli.main`. Everything that needs numpy or Pillow is in the library;
the scripts for the game side (`bb2java.py`, `lab_species.py`, the plan compilers,
`lab.py`) need only the standard library, so that a mod can run them.
