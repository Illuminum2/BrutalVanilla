# Approve, Ship and Reopen

How a stage is signed off or taken back. For the reviewer.

## What the agent is doing

At the top of the sidebar a card says what the agent does: **The agent
is working** (on which notes, or going on after your approval) or **The
agent is waiting for you**, and whether it asks you to choose. It says
waiting only while the agent listens for you (`notes --wait` runs and has
nothing to hand over); at every other moment, also when the agent has
stopped, it says working. The agent's messages are under it.

## Approve and Ship

The bar at the bottom has **Approve <stage>** for the card's stage, or
**Ship** in the last stage (animation), which says you are happy with
the whole mob. With forms or coats, the animation stage is approved first;
**Ship** comes once they are built and covers them too. With notes still open it asks first. After the approval
the bar waits for the agent and the page goes to the next stage's tab by
itself.

The approval, **Ship**, **Reopen** and the confirm below show only while
the agent waits for you: while it works, what you see may still change.
The bar then says the agent is working, and the server refuses a sign-off
sent from a page that has not caught up. Notes can be written at any
time; they wait for the agent. Anything you send (a note, an answer, an
approval) ends its wait, so the buttons go until it waits again.

The agent may take your latest approval or Ship back when it finds a
problem with that stage before it has moved on, or must work on it again.
The status card then says so and why, and the approval comes back once
the stage is ready again. It can only take back your latest decision, and
only while it is still in that stage: once it has started the next stage
(or the forms and coats), or `ship` has committed the Ship, the approval stands,
and a change goes through **Reopen**.

## Reopening a stage

**Reopen <stage>** on the tab of a finished stage (after Ship also **Back
to animation**) takes that stage back into work, with an optional note
on what should change. It is a detour, not a reset: your approvals and
Ship stand. The agent changes that stage and rebuilds what comes after,
and the page shows the result with the later stages applied. When it
looks right, one button, **Looks good, back to <stage>** (or **back to
shipped**), returns the mob to where it was. If the page is no longer
running (the agent stops it after Ship), ask the agent to continue the
mob: it starts the page again and you reopen there, or just tell it what
to change. Once the mob is merged, ask for an update: the page opens it
as it was just before **Ship**, every stage approved, and you write
notes or reopen a stage, then press **Ship** again
([updating a merged mob](../mobs/workflow/update.md#updating-a-merged-mob)).
