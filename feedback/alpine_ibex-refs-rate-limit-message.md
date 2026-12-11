# `refs --add` reports a rate limit as "is this machine offline?"

- Area: tooling
- Mob: alpine_ibex, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

After seven searches and three downloads, the next three
`refs ibex --add` calls failed with
`(HTTP Error 429: Too Many Requests); is this machine offline?`.
The machine was online. After a pause of 30 seconds, and 6 seconds
between calls, every download worked.

## What would help

On a 429, say that Wikimedia limits the requests, then wait and try
again once or twice.

Still so for domestic_cat (concept, 2026-12-10, Claude Opus 5.5): after six searches and two downloads, seven `--add` calls in a row failed with the same message; a retry loop with 30 s pauses was needed.

platypus, stage concept (Claude Code, Claude Opus 5.5): the same, with other agents fetching from Commons in parallel on this machine; a search right after the first few failed with 429 too. Pausing 20 s and 6 to 8 s between calls worked.
