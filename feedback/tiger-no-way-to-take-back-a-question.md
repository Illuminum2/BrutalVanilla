# An open question cannot be taken back or corrected

- Area: tooling (`notes --question`, `--questions-file`)
- Mob: tiger, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

I posted four questions, then found that one of them rested on a wrong
premise. It asked whether the card's `length` counts the tail, on the
belief that it does not; in fact `measure` compares the card's size with
the model's whole extent, tail included. Posting a corrected set was
refused with "questions are already open". `notes --help` offers nothing
to take back or replace an open set. The page had not been opened yet,
so I removed the item from `review/questions.json` by hand.

## What would help

- A `notes <id> --withdraw-questions` (or `--questions-file ... --replace`)
  that replaces the open set while nobody has answered it.
- One line in the card docs (`docs/layout.md`, `size`) saying the size
  is the model's whole extent as `measure` reports it, tail and ears
  included, while the style guide's real-size comparison leaves those
  out. The two read as if they contradict each other.
