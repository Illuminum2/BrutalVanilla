# Feedback: woolly_mammoth

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (interrupted once, resumed in the same conversation)
- Rounds: concept 2 (two questions), model 1 (a height question), texture 0, animated 0, variants 0

## What worked well

- Starting from a close relative's branch: the African bush elephant's `build.py`
  (on `mob/african_bush_elephant`, not merged) gave the trunk chain, pivots, gait
  tables and every clip. Porting it and changing the measures took a fraction of
  the time a new mob takes, and the walk's feet measured clean on the first try
  (walk slide 0.07, run 0.14 texel).
- The woolly rhinoceros's `texture.py` (strands, ragged fringe) carried over to
  the mammoth's boxes almost unchanged; `check` and `ascii --stats` caught the two
  problems (18 colours, a 1-texel z-fight between tusk boxes of equal width).
- `measure --pose <name>` with its "through each other" list made the trunk-to-
  mouth pose quick to fix by arithmetic: the cumulative segment angles gave the
  tip's position, three tries from 7 texels in the skull to none.
- Asking forms and coats as checkbox questions got answers in seconds.

## What did not work

- The card's size was a bull's (3.4 blocks) while the main model is the cow.
  The idea should say which sex its size is for, or give the cow's.
- `joints --animation` is slow on a 24-box mob: all clips took well over two
  minutes, so it ran in the background and its findings (trunk into the skull in
  `graze`, into the chest in `attack`) arrived only after the contributor had
  approved the animations. Running it per clip right after writing each one would
  have caught them before the hand-over.
- `--question` refuses a second question while one is open, and a multiple
  choice allows at most four options, so "which forms and coats" took two rounds
  of waiting. `--questions-file` is the way; the skill could say so for the
  forms-and-coats question.
- Merging `main` before ship conflicted on `docs/mobs/clips/sniff.md` and
  `charge.md`: another mob had added the same new clip notes in the meantime.
  Clip notes for a new name are written late (when the clip is done), so two
  parallel mobs easily both write one.
- The leg tops press up to 2.2 texels deeper into the body as pillar legs swing
  (and 8 in the sleep's folded pose); `joints` marks it CHECK every time though
  it is hidden inside the body. A way to mark "hidden inside the parent" would
  cut the noise.

## Tips and tricks

- For a trunk or any chain, work out a pose from the cumulative angles (each
  segment's end: z -= sin(a)·L, y -= cos(a)·L, a summed down the chain, rest curl
  included) before trying it; `measure --pose` then confirms.
- Two boxes of a chain with the same width and the same centre share side
  planes at the joint and z-fight; make the next segment a texel thinner.
- A small ear flat on the skull's side goes into the chest when the head yaws;
  turning the ears out about 20 degrees in that pose and keeping them 3 texels
  forward of the skull's back fixes it.
- `measure --model` takes the file name only (`woolly_mammoth_male.bbmodel`), not
  a path.

## Problems found

- The card size question above (bull vs cow) and the slow `joints` run.
- The clip-note conflict between parallel mobs: perhaps the vocabulary entry and
  an empty clip note could be added together, early, in the concept stage.
