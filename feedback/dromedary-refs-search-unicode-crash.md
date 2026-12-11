# `refs --search` crashes on Windows when a result title has characters outside cp1252

- Area: tooling
- Mob: dromedary, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`python tools/assets.py refs dromedary --search "Camelus dromedarius standing"`
(and "... lying") ended in a traceback:
`UnicodeEncodeError: 'charmap' codec can't encode characters ...` from
`cp1252.py`. Some result titles hold characters the Windows console's
code page lacks, so printing the list fails and no result is shown at
all. Other searches printed titles with mangled characters instead.

## What would help

Write the search results with `errors="replace"`, or reconfigure
`sys.stdout` to UTF-8 at start (`sys.stdout.reconfigure(encoding="utf-8",
errors="replace")`), so one odd title does not hide the whole list.
