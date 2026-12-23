# Review

Two kinds of review shape a mob. While it is made, the contributor looks
at it on the local review page and leaves notes for the agent, stage by
stage ([workflow](mobs/workflow/review-loop.md#3-show-it-ask-change-answer)). In the pull
request, the project owner approves the look; a maintainer may check the
rest first. These pages describe the review page and what each stage is
judged on.

## The review page

The agent runs `python tools/assets.py review <id>` as soon as
the mob is claimed and gives you the address it prints
(`http://127.0.0.1:...`; only this computer can open it). The header shows
the stages as tabs, **Concept | Model | Texture | Animation**, and an
EN/DE switch. The card's current stage has a dot; stages not reached yet
are greyed out. Each tab shows its own view of the current model, so you
can always go back and look.

### The tabs

What each tab shows and plays. [The stage tabs](review/tabs.md#the-tabs).

### Windows beside the model

Tiles, tabs, bars, zoom. [Windows on the review page](review/windows.md#windows-beside-the-model).

### The model view

Camera, named views, grid. [The model viewer](review/viewer.md#the-model-view).

### Parts

The tree of parts and boxes. [The model viewer](review/viewer.md#parts).

### Selecting

Voxels, boxes, parts. [The model viewer](review/viewer.md#selecting).

### Sketching

Voxels, sketch blocks and texels that go with a note. [Sketching on the model](review/sketching.md#sketching).

### How the page draws the model

What the server computes and the browser draws. [The model viewer](review/viewer.md#how-the-page-draws-the-model).

### Notes

Writing, adding points and images, accepting, reverting. [Notes](review/notes.md).

### What the agent is doing

The status card. [Approve, Ship and Reopen](review/approving.md#what-the-agent-is-doing).

### Approve and Ship

The bar at the bottom, and when it shows. [Approve, Ship and Reopen](review/approving.md#approve-and-ship).

### Reopening a stage

A detour to a finished stage. [Approve, Ship and Reopen](review/approving.md#reopening-a-stage).

### Two options

A, B or neither. [Answering the agent's questions](review/answering-questions.md#two-options).

### Questions

One to four at once, as a card. [Answering the agent's questions](review/answering-questions.md#questions).

### German

The language switch, `review/de.json`, `--english`. [German on the review page](review/german.md#german).

### Reading the notes

What each printed note holds. [Reading notes](review/agent-reading-notes.md#reading-the-notes).

### Sketches in a note

What `solid`, `outline` and `paint` ask for. [Reading notes](review/agent-reading-notes.md#sketches-in-a-note).

### Where a note was written

`where:`, `model:`, `animation:`, `--render`. [Reading notes](review/agent-reading-notes.md#where-a-note-was-written).

### Answering a note

`--resolve`, `--reply`, `--force`. [Answering notes](review/agent-answering-notes.md#answering-a-note).

### Further instructions and reverts

A note is a thread of rounds. [Answering notes](review/agent-answering-notes.md#further-instructions-and-reverts).

### Waiting for the reviewer

`notes <id> --wait`, its exit code and what it writes. [Answering notes](review/agent-answering-notes.md#waiting-for-the-reviewer).

### Attached images

Pictures the reviewer added. [Reading notes](review/agent-reading-notes.md#attached-images).

### A note on a reopened stage

What a detour changes. [Reading notes](review/agent-reading-notes.md#a-note-on-a-reopened-stage).

### Telling the reviewer something

`--ask`. [Telling and asking the reviewer](review/agent-asking.md#telling-the-reviewer-something).

### Asking a question

`--question` and `--questions-file`. [Telling and asking the reviewer](review/agent-asking.md#asking-a-question).

### Offering two options

`--options`. [Telling and asking the reviewer](review/agent-asking.md#offering-two-options).

### Stopping the page, and measuring

`review --stop`, `measure`. [Telling and asking the reviewer](review/agent-asking.md#stopping-the-page-and-measuring).

### Files of a review

What is committed and what is not. [Telling and asking the reviewer](review/agent-asking.md#files-of-a-review).

## In the pull request

The checklist before the owner looks. [The pull request](review/pull-request.md#in-the-pull-request).

## What each stage is judged on

The checklist per stage. [What each stage is judged on](review/judging.md).

## Approval

Only the owner's, on GitHub. [The pull request](review/pull-request.md#approval).
