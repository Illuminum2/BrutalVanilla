# `refs --add` has no back-off for a batch of images

- Area: tooling
- Mob: sand_cat, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

Gathering references, I added sixteen Commons files with `refs sand_cat --add` one after another.
After five, every further call failed with "HTTP Error 429: Too Many Requests); is this machine
offline?", the problem already reported in `alpine_ibex-refs-rate-limit-message.md` and still there.
The same files went through a few minutes later with three seconds between calls.

## What would help

`refs --add` taking several files at once and spacing its requests itself (or retrying a 429 after
its `Retry-After` time), and the mob-concept skill saying that Commons limits rapid requests. A
contact sheet of the downloaded candidates was the cheapest way to pick the side, front and face
views; `refs --search` cannot say which way the animal faces.
