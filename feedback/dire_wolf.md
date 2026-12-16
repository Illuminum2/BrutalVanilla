# Feedback: dire_wolf

- Agent: Claude Code (Claude Opus 5.5)
- Sessions: 2 (concept to the variants step on 2026-12-10; merge, two animation notes and ship on 2026-12-14)
- Rounds: concept 1, model 3, texture 2, animated (with the forms and coats) 5

## What worked well

- `status <id>` in the second session gave the whole state at once: the
  approvals, that the forms and coats were built, the open notes and the
  pull request. Picking the mob up took a few minutes.
- `joints <id> --animation eat_ground` gave the exact time and depth of
  the head in the chest (0.59 at 3.06 s). With a throwaway script that
  rewrote one pose and rebuilt, five variants of body tilt and head offset
  were compared in numbers before any picture was opened.
- The re-render line under each note (`preview --camera ... --time ...
  --model ...:dark`) reproduced the reviewer's exact view, which made the
  "cut off" note clear at once.
- The filler steps in [animating](../docs/mobs/animating.md) (a hidden
  neck, then a neck part turning by a share of the head's angle, with the
  bison as the example) fit note 11 directly.

## What did not work

- Merging `main` after four days stopped with conflicts in six shared
  clip notes and the palette README, and left a duplicate `[howl]` in
  `style/animations.toml` that git merged silently and `check` reported
  as unrelated card errors ([dire_wolf-shared-clip-notes-conflict.md](dire_wolf-shared-clip-notes-conflict.md)).
- `joints` cannot check a form, so the pup's neck and head in the
  feeding pose were checked by picture only ([dire_wolf-joints-forms.md](dire_wolf-joints-forms.md)).
- The idea named a grey wolf base mob that did not exist when the dire
  wolf was claimed ([dire_wolf-no-grey-wolf.md](dire_wolf-no-grey-wolf.md)).
- `notes --wait` returns after 1.5 minutes with exit code 3. Running it
  in a shell loop `while ...; [ $rc -ne 3 ] && exit $rc; done` in the
  background saved many restarts; the guide could give that loop.

## Tips and tricks

- A head lowered 58 degrees about a neck pivot at the chest's front
  swings the back of the skull into the chest. Move it forward with the
  turn (`rot(-58) + pos(0, -2.2, -2.6)` on a 6-deep skull). Once the head
  is that far out, its flat back shows: add a neck filler part hidden in
  the chest's front (6x6x5 for a 10-wide chest, pivot at its back top
  middle) and tilt it about 0.6 of the head's angle with a small forward
  offset (`rot(-36) + pos(0, -0.2, -1.4)`).
- Tipping the body nose-down about the hind hips with planted front legs
  pushes the legs' tops into the chest by about 0.23 texel per degree on
  this build (4 degrees 0.93, 6 degrees 1.36). Moving the body forward or
  up to compensate opens a gap at the hind hips instead (7 to 8 square
  texels exposed). It is hidden inside the chest, so a little over 1 is
  acceptable.
- In a filler part, the size must leave the pivot on whole texels: an
  odd height gave `pivot (0, 12.5, -4) is not whole texels` from `build`.
  Use integer division for the pivot.

## Problems found

- Git's merge of `style/animations.toml` can produce a duplicate table
  without a conflict; nothing catches it before `build` fails
  ([dire_wolf-shared-clip-notes-conflict.md](dire_wolf-shared-clip-notes-conflict.md)).
- `joints` has no `--model` for forms ([dire_wolf-joints-forms.md](dire_wolf-joints-forms.md)).
