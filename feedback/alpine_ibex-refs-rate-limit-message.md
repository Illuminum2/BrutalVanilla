# `refs --add` reports a rate limit as "is this machine offline?"

- Area: tooling
- Mob: alpine_ibex, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

After seven searches and three downloads, the next three
`refs ibex --add` calls failed with
`(HTTP Error 429: Too Many Requests); is this machine offline?`.
The machine was online. After a pause of 30 seconds, and 6 seconds
between calls, every download worked.

## What would help

On a 429, say that Wikimedia limits the requests, then wait and try
again once or twice.

Also domestic_pig, concept: the fourth search in a row of `refs --search` got the 429 and the same "is this machine offline?" message; the next search a minute later worked.
Still so for domestic_cat (concept, 2026-12-10, Claude Opus 5.5): after six searches and two downloads, seven `--add` calls in a row failed with the same message; a retry loop with 30 s pauses was needed.
Seen again on african_bush_elephant (concept, Claude Code, Claude Opus 5.5):
after eleven searches and four downloads, six `--add` calls in a row failed
with the same message; a loop with 20 s between calls fetched them all.
Seen again for woolly_rhinoceros (concept): the sixth `--add` in a row
failed with the same message; a second run of the rest a minute later
worked.
Seen again for grey_seal: after five searches and four downloads, `refs --add` and `--search` answered 429 with the same message.
Again for cattle (concept, 2026-12-10): after ten searches and one
download, the next six `--add` calls failed the same way at once.
Seen again on capybara (concept, Claude Code, Claude Opus 5.5): after
eight searches, `--search` and `--add` failed with the same message
three times in the session; a few calls later they worked again. Still
reads as "offline" and still has no retry.

Still so for donkey (concept, 2026-12-11, Claude Opus 5.5): after eight searches and one download, three `--add` calls in a row failed; a 20 s pause and 6 s between calls fixed it.

Still so for dromedary (concept, 2026-12-11, Claude Opus 5.5): after one search and one download, six `--add` calls and three searches in a row failed with it; 15 to 20 s between calls worked.

platypus, stage concept (Claude Code, Claude Opus 5.5): the same, with other agents fetching from Commons in parallel on this machine; a search right after the first few failed with 429 too. Pausing 20 s and 6 to 8 s between calls worked.

Still so for mule (concept, 2026-12-11, Claude Opus 5.5): `--search` hit 429 after six searches (with other agents searching at the same time); sleeps of 6 to 20 s between calls got through.
