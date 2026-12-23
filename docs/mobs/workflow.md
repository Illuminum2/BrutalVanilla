# The mob workflow

How one mob goes from a backlog idea to a pull request the project owner
approves. This page is the process; the other guides link here. A
contributor starts it by telling their coding agent in this repository
"continue with the next mob"; the agent follows the steps below and asks
the contributor along the way. Doing it by hand works the same way.

**A new mob starts in a new agent session.** Claiming and starting a mob
must happen in a fresh session, never in one that already worked on
another mob or on anything else, so the agent has no leftovers from other
work and its full context budget for this mob. Asked to start a new mob
in a used session, the agent says so and asks the contributor to start a
new session. Continuing a mob the contributor already claimed, in a later
new session, is fine and expected ([continuing a mob](workflow/continue.md)).
An update of a merged mob starts in a new session too
([updating a merged mob](workflow/update.md#updating-a-merged-mob)).

The ground rule: trust code, the command line, what you know of the animal
and arithmetic over judging pictures. Sizes, ratios, angles and foot
travel come from the tools as numbers.

Commands run at the repository root with the virtual environment active
([setup](../setup.md)). `<id>` is the mob's id, `snake_case`.

## The mob's issue

Labels, assignee and idea file of a mob, step by step. [The mob's issue](workflow/issue.md).

## 0. Pull first, in a worktree of the mob's own

Make, find and remove the mob's worktree. [A worktree for the mob](workflow/worktree.md#0-pull-first-in-a-worktree-of-the-mobs-own).

## 1. Claim the next idea

`next`, `claim`, and what follows in the same turn. [Claiming an idea](workflow/claim.md#1-claim-the-next-idea).

## 2. The stages

A mob passes four stages in order. Set `stage` in the card when a stage
starts. Each has a skill with the procedure an agent follows
([skills](../../mobs/AGENTS.md#skills)).

| Stage | Skill | Adds to `mobs/<id>/` |
|---|---|---|
| `concept` | `mob-concept` | `behaviour.md`; `[animations]`, `[forms]` and `[coats]` in the card; reference images in `refs/` (never committed) |
| `model` | `mob-model` | `build.py`, `<id>.bbmodel`, `preview/turnaround.png` |
| `texture` | `mob-texture` | `texture.py` (called by `build.py`), `palettes` in the card, a new ramp in `style/palettes/` if needed |
| `animated` | `mob-animation` | the animations in `build.py`, written into the `.bbmodel`; then the forms, `<id>_<form>.bbmodel` each, and the coats, textures in every model |

The files and the card are described in [the layout](layout.md); the
builder in [building](building.md). Blockbench is optional: for looking at
the model and for hand edits. A model edited by hand in Blockbench no
longer matches its `build.py`; set `source = "blockbench"` in the card
([the card](../reference/mob/mob-toml.md)) and keep editing it there.

## 3. Show it, ask, change, answer

The page, the language, and the five steps every stage runs. [The review loop](workflow/review-loop.md#3-show-it-ask-change-answer).

### The variants step

Building, texturing and showing forms and coats. [The variants step](workflow/variants.md).

### Taking an approval back

`notes --withdraw`, before you move on. [Going back](workflow/going-back.md#taking-an-approval-back).

### Back to an earlier stage

A note on an earlier tab, or a reopened stage. [Going back](workflow/going-back.md#back-to-an-earlier-stage).

## 4. Ship

`preview`, `check`, the feedback note, `ship`. [Ship and the owner's review](workflow/ship.md#4-ship).

## Continuing a mob

`status` says where it is and what to do next. [Continuing a mob](workflow/continue.md).

## The owner's change requests

Changes asked for in the pull request. [Ship and the owner's review](workflow/ship.md#the-owners-change-requests).

## Bulk updates

One fix across several merged mobs. [Changing a merged mob](workflow/update.md#bulk-updates).

## Updating a merged mob

`update` opens a branch and pull request with the mob as before Ship. [Changing a merged mob](workflow/update.md#updating-a-merged-mob).

## Picking an open issue

`update --issue` for missing animations, forms and coats. [Changing a merged mob](workflow/update.md#picking-an-open-issue).
