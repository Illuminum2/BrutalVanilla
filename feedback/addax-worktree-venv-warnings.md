# The main checkout's venv prints two RuntimeWarnings on every command in a worktree

- Area: tooling
- Mob: addax, all stages
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The workflow says to run commands in `.worktrees/<id>` with the main
checkout's virtual environment active, or by path as
`../../.venv/bin/python`. Run by path, every call prints first:

```
<frozen site>:101: RuntimeWarning: Unexpected value in sys.prefix, expected /home/.../BrutalVanilla/.venv, got /home/.../BrutalVanilla/.worktrees/addax/../../.venv
<frozen site>:101: RuntimeWarning: Unexpected value in sys.exec_prefix, ...
```

It does no harm, but it is in every output, so I filtered it with
`grep -v RuntimeWarning` all session long. Sourcing
`../../.venv/bin/activate` instead still printed it for `python`
resolved through the relative path in some calls.

## What would help

Tell the agent in workflow step 0 to call the interpreter by its
resolved absolute path (`"$(git rev-parse --git-common-dir)/../.venv/bin/python"`,
or `realpath ../../.venv/bin/python`), which does not trigger the
warning. I am not certain this removes it in every case.
