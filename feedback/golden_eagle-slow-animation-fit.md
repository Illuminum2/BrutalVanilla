# Fitting a long one-shot with a fast shake makes every build slow

- Area: tooling
- Mob: golden_eagle, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

With six new animations `build golden_eagle` took about 100 seconds (several
sessions shared the computer). The 8-second `wake_up`, which ends in a fast
feather shake, took about 30 seconds alone; a `fly` loop of 3.6 seconds with
six beats did not fit in the time I gave it, so I made the loop 1.2 seconds.

## What would help

A faster key fit for long channels, or `build --animation <name>` to refit
only the animation being worked on and keep the keys of the others.
