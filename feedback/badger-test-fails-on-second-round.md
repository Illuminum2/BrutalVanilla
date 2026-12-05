# The tests fail when a committed mob's notes have a second round

- Stage: animated (the owner's change requests, after Ship)

**What happened.** CI fails on `mob/badger` since 5837b66:
`test_review.Threads.test_old_notes_load_and_print_unchanged` reads every committed
`mobs/*/review/notes.json` and asserts that no note prints "round 2". Note 32 has a second round (a
revert request), which is ordinary use of the review page. `check badger` and `ship` pass, so it only
shows on GitHub. The test is outside the mob's folder, so the mob's branch cannot fix it.

**What would help.** Assert it only for notes without rounds, in `tests/test_review.py`:

```python
if not note.get("rounds"):
    self.assertFalse(any("round 2" in line for line in lines))
```

With that change, the test passes on this branch (tried in a copy).
