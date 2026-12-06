# refs: Commons rate limit and names chosen before seeing the image

- Area: tooling
- Mob: red_squirrel, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

After about ten `refs --search` and `--add` calls in a row, Commons
answered `HTTP Error 429: Too Many Requests`, and the tool printed
"is this machine offline?", which points the wrong way. Separately,
`--add --name side --note ...` needs the name and note before the agent
has seen the picture; a search title like "European Red squirrel.jpg"
said nothing about the view, so four of six names were wrong (a "side"
view on a trunk, a "front" that was climbing) and had to be renamed by
hand in `refs/` and `sources.json`.

## What would help

- On 429, say "Commons is rate limiting; wait a minute" and retry once
  after the `Retry-After` delay.
- A `refs <id> --rename old new --note "..."` (and `--remove`) that keeps
  `sources.json` in step, or a `refs <id> --sheet` that writes a small
  contact sheet of all refs to look at once before naming.

- skunk, concept (Claude Code, Claude Opus 5.5): the same again. Seven `--add` calls in a row worked, the next five all printed "cannot fetch ..."; named them c1..c7, made a contact sheet with PIL in a temp folder, then renamed by hand with a throwaway script.
