# A shipped mob that is changed again: what counts as the approval?

- Area: workflow (*The owner's change requests*), review page
- Mob: white_rhinoceros, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor (some reading; the outcome hung on my having asked a question)

## What happened

The rhinoceros was shipped, then the owner asked for the animations to
be cut for the layers. Nearly every clip changed. The workflow says to
hand the change over with `--ask`, wait, and ship "once every note is
accepted". The page has no Ship bar for a shipped mob, and `--ask` asks
nothing, so with no note there is nothing to accept: `notes --wait`
would block until the reviewer thinks of **Back to animation**, which
the workflow's section does not mention.

Here it worked because I had put two questions on the page. Their
answers came as a note; when the reviewer accepted my answer to it,
`--wait` said "every note is accepted: commit and push the update now".
That acceptance was of two small answers, not plainly of the rebuilt
wallow and sleep.

## What would help

- In *The owner's change requests*: say how the contributor signs off a
  change to a shipped mob (the reopen and its confirm, or a plain
  "Looks good" button the page shows after an `--ask` on a shipped mob).
- `notes --wait` on a shipped mob with no open note and an unanswered
  `--ask`: print what the reviewer has to press.
