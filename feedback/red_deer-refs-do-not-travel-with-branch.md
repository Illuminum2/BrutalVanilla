# A concept approved without references, and refs never reach the next machine

- Area: concept | tooling
- Mob: red_deer, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The concept was approved on the page with no reference images, and the
card stayed at `stage = "concept"` after the approval, so the Model tab
stayed locked. The pull request was then pulled on another computer to go
on. `refs/` is git-ignored, so even if the first contributor had gathered
references, none would have arrived there. `check` printed `0 problem(s)`
throughout, although the skill's "Done when" asks for side and front
references.

The Commons API also answered `HTTP Error 429: Too Many Requests` after
about a dozen `refs --add` calls in a row; the tool's message asks "is this
machine offline?", which is misleading here.

## What would help

- `check` (or the page's Approve button) could warn in the concept stage
  when `refs/sources.json` is missing or lists fewer than two images.
- Since `sources.json` holds only Commons titles and licences, committing
  it (not the images) would let `refs <id> --fetch` download the same set
  on another machine.
- For a 429, say "rate-limited, wait a minute" instead of "offline", or
  retry with a pause.
