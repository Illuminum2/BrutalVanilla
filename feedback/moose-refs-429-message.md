# `refs --add` reports "is this machine offline?" when Commons limits requests

- Area: tooling
- Mob: moose, stage concept
- Agent: Claude Code (Claude Opus 5.5)
- Cost: minor

## What happened

After five searches and three downloads in a row, `refs moose --add ...`
failed with `HTTP Error 429: Too Many Requests); is this machine offline?`.
The machine was online. Waiting and trying again worked.

## What would help

On a 429, wait and try again a few times, and say "Commons limits requests,
wait a moment" instead of asking if the machine is offline.
