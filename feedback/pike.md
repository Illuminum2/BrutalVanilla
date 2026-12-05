# Feedback: pike

This note covers only the owner's pass of 3 December 2026 (the earlier sessions left no feedback note).

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (this pass)
- Rounds: animated 2 (the `attack` rename handed over, note 7 on the back and belly fins), then the owner's "Ship" note

## What worked well

- `measure pike --animation lunge` on the old `.bbmodel` before the rebuild, then `measure --animation attack` after it, and a `diff` of the two outputs: it proved the rename left the motion identical, number for number, in one step.
- `ascii pike --cube fin_top` showed at once why note 7 was right: the fin was one colour on one side (12 of 12 texels `pike_fin` 3) and two on the other. It also gave the before and after numbers for the answer.
- `preview pike --view left --part tail` was a small enough image to check the new fin pattern without opening the turnaround.
- `notes --resolve` records the diff of the change, so a revert would have been easy.

## What did not work

- Renaming an animation left `preview/anim_lunge_8.png`, and `check` then refused it as an image the preview tool does not make; it had to be removed by hand and the new sheet made with `preview pike --animation attack --frames 8` ([pike-rename-leaves-old-anim-sheet.md](pike-rename-leaves-old-anim-sheet.md)).
- The first `notes pike --wait` in this checkout returned at once with the old approvals and Ship of 2 December. `mob-continue` says so, but it reads like a new Ship; only the timestamps tell it apart.
- After an earlier Ship, `notes` says "no second Ship is needed", while the owner's pass waits for a new Ship; here the owner wrote it as a note ("Ship"), which then needs `--resolve --force` because no source changed with it.

## Tips and tricks

- For a vocabulary rename: grep the mob's folder for the old name (card, `build.py`, `behaviour.md`, the preview sheet name), save `measure --animation <old>` before rebuilding, then compare it with the new name's output after.
- A fin made as a zero-width plane has only its two side faces seen (`ascii` lists the others as "not seen"); a rule that shades from the base on the body to the free edge (`pike_fin` 2 to 3-4) plus a few dark spots (about a quarter of the texels) gives such a small fin a pattern without making it noisy.

## Problems found

- The tool problem above (stale animation sheet after a rename).
- `behaviour.md` has no `## Contributor decisions` line for the length of 1.75 blocks (note 2), as the PR review comment pointed out; left to the contributor.
