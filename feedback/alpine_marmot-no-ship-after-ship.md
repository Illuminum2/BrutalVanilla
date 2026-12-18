# A shipped, unmerged mob has no Ship to press for a later change

- Area: workflow / review page
- Mob: alpine_marmot, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor (a question on the page)

## What happened

The conversion notes end with "the contributor shipped it on the review
page", and are written for merged mobs (`update --issue`, which takes the
mob back to just before Ship). The marmot is shipped but not merged, so the
work happens on `mob/marmot`: `status` says "shipped", the page offers no
Ship, and `docs/mobs/workflow.md` (the owner's change requests) ends the loop
with "once every note is accepted". With no note written there is nothing
to accept, so nothing on the page says "this change is good". I asked it as
a question ("ship it once the answers are carried out?").

## What would help

For a change after Ship on an unmerged mob, either let `notes --ask` on a
shipped mob bring back a "Looks good, ship the change" button, or say in
the workflow that the agent asks for the go-ahead with a `--question`.
The conversion notes should say which of the two paths a not yet merged
mob takes.

Also hit by capybara update 1 (PR #281, 2026-12-18): the contributor
pressed Ship on 2026-12-15 before the run reached the plan speed; after
the re-time (`notes --ask`) the page stayed "shipped" with no button, the
contributor wrote "no ship button on the page" and gave the go-ahead in
the conversation instead. `ship_refusals` accepted the older Ship event,
so nothing tied the shipped run to what the contributor saw.
