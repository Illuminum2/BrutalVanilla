# Feedback: woolly_rhinoceros

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (claimed after AntonGschwendtner gave up his claim, #117)
- Rounds: concept 1 (two questions), model 3, texture 5, animated 2 (two questions on joints); forms 0

## What worked well

- Starting from the closest merged mob. The white rhinoceros's
  `build.py` gave the structure (a few body boxes, the head built
  straight and tilted, the stepped horn), and its animations were a
  working start for all twelve clips. Most of the work went into what
  differs (the lower head, the shorter legs, the snow sweep).
- `measure` numbers kept the model round short. The size came out from
  the white rhino's real-to-model ratio (0.82) before the first box, and
  every note was answered with box sizes and heights. The contributor
  accepted each answer at once.
- `ascii --stats` plus a quick count of ramp letters over `ascii`'s
  output (`grep -oE "\b[a-z][0-9]\b" | sort | uniq -c`) showed which
  shades pushed the texture over 16 colours. Clipping each ramp's
  broken-up rule to chosen steps (`within(rule, low, high)`) fixed it
  without flattening anything.
- `joints --animation` caught the graze's sweep clipping into the
  forelegs and the warn's stamp into the neck before the contributor saw
  them. The `--question` on the page settled the joints that remain
  (folded legs, leg tops) in one click each.
- Update 1: swing 20 -> 26, duty 0.35 -> 0.28 and cycle 0.55 -> 0.32 s took the run from 2.59 to 7.29 blocks/s (#253, plan 7.3), body motion unchanged.
- `build --compare` after the two small model changes in the animation
  stage (the throat fur) showed the texture stayed 99-100 %.

## What did not work

- `next` on the contributor's old branch said "no unclaimed ideas"
  while `main` had two ([woolly_rhinoceros-next-on-stale-branch.md](woolly_rhinoceros-next-on-stale-branch.md)).
- The `--questions-file` format is only in `--help`; two failed tries
  ([woolly_rhinoceros-questions-file-schema.md](woolly_rhinoceros-questions-file-schema.md)).
- Commons rate-limited `refs --add` after five downloads (a line added
  to `alpine_ibex-refs-rate-limit-message.md`).
- Update 1: rebuilding unchanged `main` on Windows moves a few keys of `warn` (0.15 degrees at most) and re-encodes the same texture pixels, so both show in the model's diff.
- `charge` is a gait but not `by_distance`, so its feet are not checked
  ([woolly_rhinoceros-charge-not-by-distance.md](woolly_rhinoceros-charge-not-by-distance.md)).
- `measure --pose` on a form's model measures the main model's poses;
  I tuned the calf's legs against the wrong numbers once
  ([woolly_rhinoceros-forms-poses-and-joints.md](woolly_rhinoceros-forms-poses-and-joints.md)).
- `joints` is slow (sleep over 5 minutes; all clips past the 10-minute
  limit of one command), has no `--model`, and flags parts that only
  touch (tail tuft, throat fur) in every clip (lines added to the
  existing reports).
- The memory from an earlier session said this contributor wants about
  60 sculpted boxes for a large mob. The style guide's blocky rule (#72)
  and the owner's comment on the issue said otherwise. I followed the
  guide, and the contributor approved the model at 25 boxes.

## Tips and tricks

- For a related species, copy the relative's `build.py` structure but
  re-derive the size from the real animal and the relative's
  real-to-model ratio: here 0.82 gave 45 texels head-and-body, which the
  contributor kept.
- A head carried low and swept sideways (grazing in snow) needs the head
  to reach forward as it goes down (`pos(0, -0.5, -2)`), or the neck
  swings into the forelegs.
- To make forms from one script, put every measure in a per-form dict
  and write the poses as a function of it (`poses(spec)`). Then check
  that the main `.bbmodel` comes out "unchanged" after the refactor. Put
  the forms' poses into `POSES` under names of their own so `measure
  --pose` can check them.
- Update 1: sweep swing and duty on every form: at swing 28 only the calf's legs overlap (0.13 texel); 26 is clean on all three.
- Run `joints` per clip into files, in parts. The whole set does not fit
  in one foreground command.
- Fewer colours per face: a skin patch painted one shade per face
  orientation (not broken up) keeps a flank at 7 colours. The patches'
  noisy outlines keep them from reading flat.

## Problems found

- `docs/clips/` has no notes for `walk` and `trot`. The animating guide
  covers both, but the mob-animation skill asks for a note for every
  clip made. I wrote one for `charge` only.
- The `charge` vocabulary entry lacks `by_distance` (above), so a
  `charge` clip is played by time.
- Update 1: the plan wants the `charge` at 7.3 blocks/s like the run, but `speeds` does not list it, so its timing stays unchecked.
- `measure --pose` silently ignores `--model` for the poses (above).
