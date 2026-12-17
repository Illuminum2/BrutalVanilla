# `notes --wait --timeout` counts minutes; an agent thinking in seconds waits for hours

- Area: tooling
- Mob: alpine_marmot, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor (my own slip; the help text does say minutes)

## What happened

The contributor had not opened the page yet, so to wait longer in one call
I ran `notes marmot --wait --timeout 570`, meaning seconds: the guides speak
of "90 seconds", and I had not read the flag's help. The number is minutes,
so the wait did not return and the agent harness moved it to the
background, where the guides say a wait must never run. (It did no harm:
the page showed the agent waiting, and the wait ended with the answers.)

## What would help

Refuse a value over, say, 30 minutes with a message that names the unit, or
call the flag `--timeout-minutes`.

Again on the orca (2026-12-16): `--timeout 540`, meant as seconds, announced a wait of 540 minutes.
