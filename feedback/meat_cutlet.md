# Feedback: meat_cutlet

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, icon 4 (two questions: new ramps and rim, one note: drop the grill lines, one question: raw against cooked)

## What worked well

- `docs/items/meat.md` gave the starting HSL for both animals and named the shared ramps (bone, skin, browning), so the ramp proposal took one question.
- `cook <ramp> --kind white` gave a sound first cooked ramp to adjust from.
- The close-sprites warning in `check` caught raw and cooked looking alike once the grill lines were gone, before the contributor had to point it out.
- `preview/icons.png` with the ramps as swatches was enough to judge all four members in one image.

## What did not work

- `claim` runs `git switch -c item/<id>` itself, so a worktree made the usual way (`git worktree add -b item/<id>`) makes it fail. I had to detach the worktree and delete the branch first. The workflow could say "create the worktree detached at `origin/main`" (or `claim` could accept an existing, empty branch).
- `refs --add` hit Wikimedia's HTTP 429 on the first try after a few `--search` calls; waiting about 20 seconds was enough. The tool's message ("is this machine offline?") points the wrong way for a 429.
- `notes --question` refuses a second question while one is open, so the rim question from the `item-icon` skill had to wait for the ramp answer. A `--questions-file` exists, but the skill does not mention asking both at once.

## Tips and tricks

- A white-meat cooked ramp straight from `cook --kind white` keeps the lightness, so pale fish raw and cooked land at dE 6 to 8, under the 10 of `check`. Grill lines fix that, but if the contributor removes them, raise the cooked ramp's saturation to about 0.45 to 0.60 and take the dark steps down by about 0.08 lightness.
- The skin and bone take up about half the texels and do not change between raw and cooked, which dilutes the mean dE: the flesh alone must differ by about twice the threshold.

## Problems found

- `cook` printed hex and HSL with the lightness kept, but the meat guide's table asks cooked pike and shark for a lighter middle (0.90, 0.86) than raw. Following the table gives a cooked fish that `check` then warns is too close to raw. One of the two should be changed.
