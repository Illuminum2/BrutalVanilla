# `refs --search` crashes on Windows when a title has a character outside the console codepage

## What happened

`python tools/assets.py refs red_deer --search "Cervus elaphus hind standing"`
found matches but died before printing them:

```
File "tools/brutalvanilla/refs.py", line 120, in cmd_refs
    print("\n".join(search(args.search, args.limit)))
UnicodeEncodeError: 'charmap' codec can't encode characters in position 220-221: character maps to <undefined>
```

The console here is cp1252, and a Commons title in the results holds
characters it cannot encode (a non-Latin name or a dash), so the whole
list is lost. `refs --add` and the other commands were fine, and the
search works with `PYTHONIOENCODING=utf-8` set by hand, but nothing in
[setup](../../docs/setup.md) says to set it, and an agent finds out only
after a search silently produced nothing.

## What would help

Either print with `errors="replace"` (or reconfigure stdout to UTF-8 at
start-up in `tools/assets.py`) so a title never ends a search, and/or one
line in the setup guide that a Windows console may need
`set PYTHONIOENCODING=utf-8`. The JSON and the other output files already
write UTF-8, so only the console print is affected.

Still happens (walrus, concept, Claude Code with Claude Opus 5.5, 2026-12-09):
`refs walrus --search "walrus calf mother"` died with the same
`UnicodeEncodeError: 'charmap'` on a cp1252 console.
