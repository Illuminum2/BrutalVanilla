#!/usr/bin/env python3
"""Launcher for the Blockbench MCP server (sosadly/blockbench-mcp, pinned commit), over stdio.

The server has no npm release to pin, so this script keeps a checkout of the pinned commit in
<repo>/.cache/blockbench-mcp, installs it from its lockfile and builds it on first use, then runs
`node dist/index.js` with this process's stdin and stdout. The server talks to the Blockbench
desktop app through the bridge plugin (plugin/blockbench_mcp.js in the checkout) on 127.0.0.1,
port BLOCKBENCH_MCP_PORT (default 8787). Install output goes to stderr, since stdout is the MCP
channel. Works on Windows, Linux and macOS; needs Git and Node.js 18+ (docs/setup.md).
"""

import errno
import os
import shutil
import subprocess
import sys
from pathlib import Path

REPOSITORY = "https://github.com/sosadly/blockbench-mcp.git"
COMMIT = "b024728b396691772d273b1d6b12960ce3d30c02"  # main on 2026-11-07, version 0.4.0; bump deliberately
ROOT = Path(__file__).resolve().parents[1]
STAMP = ".brutalvanilla-built"  # holds the commit the current dist/ was built from
GIT_QUERY_TIMEOUT_S = 30  # a local `git rev-parse`; only stops a hung git


def checkout_dir(root: Path = ROOT) -> Path:
    return root / ".cache" / "blockbench-mcp"


def command(root: Path = ROOT, environ: dict[str, str] | None = None) -> tuple[list[str], dict[str, str]]:
    """The argv and environment the server is started with."""
    env = dict(os.environ if environ is None else environ)
    env.setdefault("BLOCKBENCH_MCP_PORT", "8787")
    return ["node", str(checkout_dir(root) / "dist" / "index.js")], env


def setup_steps(checkout: Path, head: str | None, built: str | None) -> list[list[str]]:
    """The commands that bring the checkout to the pinned, built commit (empty when it is current)."""
    steps: list[list[str]] = []
    if head is None:
        steps.append(["git", "clone", "--quiet", REPOSITORY, str(checkout)])
    if head != COMMIT:
        if head is not None:
            steps.append(["git", "-C", str(checkout), "fetch", "--quiet", "origin"])
        steps.append(["git", "-C", str(checkout), "checkout", "--quiet", COMMIT])
    if head != COMMIT or built != COMMIT:
        # --ignore-scripts: the package needs no install scripts, so none from its dependencies run.
        steps.append(["npm", "--prefix", str(checkout), "ci", "--ignore-scripts", "--no-audit", "--no-fund"])
        steps.append(["npm", "--prefix", str(checkout), "run", "build"])
    return steps


def resolve(argv: list[str]) -> list[str]:
    """argv with its program replaced by the full path found on PATH (on Windows npm is npm.cmd)."""
    program = shutil.which(argv[0])
    if program is None:
        raise FileNotFoundError(errno.ENOENT, "not found on PATH", argv[0])
    return [program, *argv[1:]]


def _read_state(checkout: Path) -> tuple[str | None, str | None]:
    if not (checkout / ".git").is_dir():
        return None, None
    head = subprocess.run(resolve(["git", "-C", str(checkout), "rev-parse", "HEAD"]),
                          capture_output=True, text=True, timeout=GIT_QUERY_TIMEOUT_S).stdout.strip() or None
    stamp = checkout / STAMP
    built = stamp.read_text(encoding="utf-8").strip() if stamp.is_file() else None
    return head, built


def ensure_built(root: Path = ROOT) -> None:
    checkout = checkout_dir(root)
    steps = setup_steps(checkout, *_read_state(checkout))
    if not steps:
        return
    checkout.parent.mkdir(parents=True, exist_ok=True)
    for step in steps:
        sys.stderr.write(f"blockbench MCP setup: {' '.join(step)}\n")
        subprocess.run(resolve(step), check=True, stdout=sys.stderr, stdin=subprocess.DEVNULL)
    (checkout / STAMP).write_text(COMMIT + "\n", encoding="utf-8")


def main() -> int:
    try:
        ensure_built()
        argv, env = command()
        argv = resolve(argv)
    except FileNotFoundError as missing:
        sys.stderr.write(f"blockbench MCP: {missing.filename} not found; install Git and Node.js 18+\n")
        return 1
    except (subprocess.CalledProcessError, subprocess.TimeoutExpired) as failed:
        sys.stderr.write(f"blockbench MCP: setup failed ({' '.join(map(str, failed.cmd))})\n")
        return 1
    # The server inherits this process's stdin, stdout and stderr, so the MCP client talks to it directly.
    return subprocess.run(argv, env=env).returncode


if __name__ == "__main__":
    sys.exit(main())
