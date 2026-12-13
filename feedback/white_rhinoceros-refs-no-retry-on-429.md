# `refs --add` gives up on Commons' HTTP 429 and blames the network

- Area: tooling
- Mob: white_rhinoceros, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

Adding eight references with `python tools/assets.py refs rhinoceros
--add ...` one after another, the first two worked and the other six
failed at once with:

```
cannot fetch https://commons.wikimedia.org/w/api.php?... (HTTP Error 429: Too Many Requests); is this machine offline?
```

The machine was online; Commons was rate-limiting. I had to retry each
file from a script with pauses of half a minute.

## What would help

On HTTP 429, have `refs` wait (the `Retry-After` header, or a few
seconds, doubling) and retry a few times before failing, and word the
error as "Commons is rate-limiting; try again in a minute" instead of
asking whether the machine is offline. Accepting several `--add` files in
one call, paced by the tool, would also avoid the burst.

Again on the reindeer (2026-12-09): after 9 searches, all 8 `--add` calls in a row failed with the
same "is this machine offline?" message; a script that waited 20 s before each call and 40 s after
a 429 fetched all 7 wanted images.
- domestic_sheep (concept): the same again on 2026-12-10, after about 15 searches and 10
  downloads, even with 6-8 s between calls; still "is this machine offline?". A retry with a
  back-off inside `refs` would have saved two rounds of waiting by hand.
