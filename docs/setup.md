# Setup

What you need on Windows, Linux or macOS to make a mob here. Steps 1 and 2
and the skills (step 8) are all the [workflow](mobs/workflow.md) needs: the
builder, the checks, the previews and the review page are Python. Blockbench
(steps 3 to 7) is optional, for looking at a model in it and for editing
one by hand, also through a coding agent.

Commands run in a terminal at the repository root: PowerShell on Windows,
any shell on Linux and macOS. Where the systems differ, each line says which
it is for.

## 1. Python 3.11 or newer, with a virtual environment

Install Python from [python.org](https://www.python.org/downloads/) (on
Windows, tick "Add python.exe to PATH"), or with your package manager. Then:

```sh
# Windows
py -3 -m venv .venv
.venv\Scripts\activate

# Linux and macOS
python3 -m venv .venv
source .venv/bin/activate

# all systems, with the environment active
python -m pip install -r requirements.txt
```

Activate the environment (the second line above) in every new terminal
before you run a tool or start your agent. Inside it, `python` is the right
Python on every system.

## 2. Git

Install Git from [git-scm.com](https://git-scm.com/downloads) or your
package manager, and clone the repository itself, not a fork: contributors
get write access, and claiming a mob pushes a branch to it. Set your name
for commits (`git config --global user.name "..."`); `claim` puts it in the
mob card's `authors`.

Optional: the GitHub CLI, [cli.github.com](https://cli.github.com/), signed
in with `gh auth login`. With it, `claim` opens the draft pull request and
`ship` marks it ready; without it, they print what to do on GitHub.

## 3. Blockbench (optional)

Install the **desktop** Blockbench, version 4.8 or newer, from
[blockbench.net](https://www.blockbench.net/downloads). The web version
cannot run the agent bridge. Open any `mobs/<id>/<id>.bbmodel` to look at a
mob; `mobs/<id>/preview/` has its images.

## 4. Node.js (optional, for the Blockbench bridge)

Install Node.js 18 or newer (the LTS release) from
[nodejs.org](https://nodejs.org/) or your package manager. Check it with
`node --version` and `npm --version`.

## 5. The Blockbench MCP server (optional)

The agent drives Blockbench through
[blockbench-mcp](https://github.com/sosadly/blockbench-mcp) (MIT licence),
pinned to one commit. You do not install it yourself: the launcher
`tools/blockbench_mcp.py` downloads that commit into `.cache/blockbench-mcp/`
(ignored by Git), builds it on first start and rebuilds it when the pinned
commit changes. Run it once now so the files exist; it prints its progress
and stops on its own:

```sh
# Windows (PowerShell)
cmd /c "python tools\blockbench_mcp.py < NUL"

# Linux and macOS
python tools/blockbench_mcp.py </dev/null
```

It ends with `BlockbenchMCP server ready`. If it says Git or Node.js is not
found, fix steps 2 or 4 and run it again.

## 6. The bridge plugin in Blockbench (optional)

1. In Blockbench: **File ▸ Plugins ▸ Load Plugin from File**, choose
   `.cache/blockbench-mcp/plugin/blockbench_mcp.js` in this repository, and
   allow its network access when asked.
2. The plugin listens on `127.0.0.1:8787`, your own machine only. To use
   another port, change **Settings ▸ General ▸ MCP Server Port** and set the
   environment variable `BLOCKBENCH_MCP_PORT` to the same number before
   starting your agent.
3. **Settings ▸ General ▸ Allow execute_script** lets the agent run
   JavaScript inside Blockbench, with access to your files. Turn it on only
   if you want the agent to use it.
4. Check that the bridge answers, with Blockbench open:

   ```sh
   python -c "import urllib.request; print(urllib.request.urlopen('http://127.0.0.1:8787/ping').read())"
   ```

   It prints a short answer. If it cannot connect, start the bridge with
   **Tools ▸ Start MCP Server** and try again.

Blockbench must stay open while the agent works. The server's
`find_references` tool sends search terms to Bing, DuckDuckGo and
Wikimedia; the other tools stay on your machine.

## 7. Register the Blockbench server with your agent (optional)

The repository already registers the server for both agents, as
`python tools/blockbench_mcp.py` run from the repository root. So: activate
the environment (step 1), change to the repository root, then start the
agent there.

- **Claude Code** reads [`.mcp.json`](../.mcp.json). On the first start it
  asks whether to use the project's servers; approve `blockbench`.
  `claude mcp list` shows it.
- **Codex** reads [`.codex/config.toml`](../.codex/config.toml), but only
  once you trust the project (Codex asks on the first start). `codex mcp
  list` shows it.

Without the virtual environment, `python` may not exist (many Linux systems
and macOS have only `python3`). Then either activate the environment, or
change `"command": "python"` to `"python3"` in your local copy of both
files and do not commit that change.

Check it end to end: ask the agent to call the Blockbench tool `get_status`.
It should report the open Blockbench. An agent session started before the
server was registered does not see its tools; start a new one.

Agents or scripts without MCP support can call the same tools with
`python tools/blockbench_client.py <tool> '<json arguments>'`; run it with
`--help` for the options.

## 8. The skills

The four stage skills (`mob-concept`, `mob-model`, `mob-texture`,
`mob-animation`) and the two that lead into them (`mob-continue`,
`mob-update`) live in `.agents/skills/<name>/SKILL.md`. Each agent finds
them in its own place:

- **Codex** reads repository skills from `.agents/skills/`, from the
  folder it starts in up to the repository root. Nothing to do.
- **Claude Code** reads project skills from `.claude/skills/` only. The
  repository keeps an exact copy there (no symbolic link, which Windows
  does not make by default). Start Claude Code at the repository root;
  `/skills` lists them.

Change a skill in `.agents/skills/` and copy it over, so both stay the
same; a test fails when they differ:

```sh
# Windows (PowerShell)
Copy-Item -Recurse -Force .agents\skills\* .claude\skills\

# Linux and macOS
cp -R .agents/skills/. .claude/skills/
```

An agent without skill support can read the `SKILL.md` files directly;
[the workflow](mobs/workflow.md) names the skill of each stage.

## Pull request checks

CI runs on Linux. It validates changed mob and item folders, and follows
changed palette or rig files to the cards that refer to them. It renders a
preview only for changed model files, and runs the behaviour or game checks
when their inputs change. Workflow and tool edits run the tool tests rather
than rebuilding the catalog. There is no separate block generator yet.

For shared tool or vocabulary changes that need a catalog-wide verification,
use **Actions → check → Run workflow** on the branch, with no filter. This is the same full
asset check as `python tools/assets.py check --all`, with the other checks
where their code is present. With a filter it runs only the
[GameTests that match](behaviour/working.md#run-chosen-gametests).
