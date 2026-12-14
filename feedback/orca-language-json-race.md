# The review page crashed writing language.json

- Area: review page
- Mob: orca, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

When the contributor first opened the orca's review page, the server
logged a `FileNotFoundError` in `set_language`
(`tools/brutalvanilla/review.py`, `_write_json`):
`os.replace(language.json.tmp, language.json)` found no `.tmp` file. Two
language requests seem to have arrived at once, both writing the same
`.tmp` name; the first `os.replace` moved it away from under the second.
The language was still set (the next `notes --wait` said English), so
nothing was lost, but the traceback in the server log looks alarming.

The rate-limit message of `refs --search` (`HTTP Error 429 ... is this
machine offline?`, already reported for alpine_ibex) is still there: it
came after six searches.

## What would help

A unique temporary name per write in `_write_json` (with
`tempfile.NamedTemporaryFile(dir=..., delete=False)`, or the thread id
in the name), so concurrent writes of one JSON file cannot collide.
