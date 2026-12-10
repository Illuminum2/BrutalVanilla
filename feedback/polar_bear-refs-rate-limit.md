# `refs --add` still fails on Wikimedia's rate limit without retrying

- Area: tooling
- Mob: polar_bear, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

Same as `alpine_ibex-refs-rate-limit-message.md`: after six searches
and two downloads, seven `refs polar_bear --add` calls in a row failed
with `(HTTP Error 429: Too Many Requests); is this machine offline?`.
A throwaway loop with 8 s between calls and a 20 s back-off on 429 got
all seven.

## What would help

Retry inside `refs` on 429 (honour `Retry-After`, or back off 10-30 s,
two or three times), and name the rate limit in the message instead of
asking whether the machine is offline.
