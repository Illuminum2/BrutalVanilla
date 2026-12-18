# Shared clip notes and vocabulary conflict when two mobs make the same animation

The dire wolf's branch created `docs/mobs/clips/{eat_ground,howl,sniff,trot}.md`
and a `[howl]` table in `style/animations.toml` while the grey wolf, the
lion and others added the same files and the same table on `main`. Four
days later `git merge origin/main` stopped with add/add conflicts in six
clip notes and in `style/palettes/README.md`. Git merged
`animations.toml` without a conflict, but the result held `[howl]` twice,
which is invalid TOML: `build` then failed with "Cannot declare ('howl',)
twice", and `check` reported the mob's own animations as missing from the
card, which pointed away from the cause.

The fix was by hand: main's clip note kept, the dire wolf's sections
appended as "Dire wolf (2026-12): ..." paragraphs, the second `[howl]`
deleted.

What would help:

- `check` (or a merge hook) naming a duplicate table in
  `style/animations.toml` directly, instead of the card errors that
  follow from it;
- the clip notes split into one file per mob, or an append-only section
  per mob, so two branches adding the same animation do not collide;
- `status` warning when the branch is many commits behind `main` with
  shared files touched on both sides.
