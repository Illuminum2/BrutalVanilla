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

Also domestic_pig, concept: the fourth search in a row of `refs --search` got the 429 and the same "is this machine offline?" message; the next search a minute later worked.
