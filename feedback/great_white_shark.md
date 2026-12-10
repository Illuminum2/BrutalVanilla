# Feedback: great_white_shark

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, model 0, texture 4, animated 1

## What worked well

- `notes --wait` with clicked points in model space (`point`, `pivot`, the selected cell): each note on the jaw could be turned into exact box numbers without opening a picture.
- `build --compare` after the jaw change in the animation stage: one line said the texture rules carried over (11 of 12 cubes unchanged).
- `joints --animation` per clip found the fin pushing into the trunk in the charge and the loop seam of `warn` before the contributor saw them.
- Starting from the pike's `build.py` gave the whole fish pattern (wave table, claims, jaw as a part) in one read.

## What did not work

- `check` wants the lowest point at exactly y = 0. On a fish the lowest points are rotated fins, whose extremes are never whole texels, so I added two pelvic-fin boxes whose soles sit on y 0 only to satisfy it. A tolerance, or "the lowest unrotated cube", would have spared the boxes.
- `joints --sweep` on the model before any animation printed the range-of-motion header and nothing under it (17 lines in all), so I could not tell whether it found nothing or did not run.
- Running the tools as `../../.venv/bin/python` from a worktree prints two `RuntimeWarning: Unexpected value in sys.prefix` lines before every command; harmless, but they clutter every output.
- The idea asked for "cruise" and "swim" as two animations; the vocabulary has only `swim` for a fish, so cruise became the swim and the fast swim `charge`. A line in the fish rig or the swim clip note on this would have saved the thinking.

## Tips and tricks

- For a fish's lowest point, a small unrotated box under the belly (pelvic fins) set at y 0 satisfies `check` and is anatomically right on sharks.
- Planes read paper-thin on a large fish (a 72-texel body); 2-texel boxes for dorsal, pectorals and tail lobes looked right and were approved without notes.
- Colour mouth-interior faces only `where=lambda p: p.hidden`, so the strips of the skull's underside beside a narrower jaw stay belly-coloured at rest (it took a note to find that).
- In a loop section that begins at a pose whose parts lag, `hold()` until the last lag has arrived before the loop starts, or the seam does not close.

## Problems found

- `joints --sweep` prints no table for this model (see above); possibly a bug when the model has no animations yet.
- `check` warns at 8 colours on a face; a two-tone fish's flank across its colour line (4 greys, 3 whites) plus gill slits reaches 8 without being noisy. Explained in `texture.py`.
