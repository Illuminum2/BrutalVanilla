# Feedback: northern_pike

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

- Renaming an animation left `preview/anim_lunge_8.png`, and `check` then refused it as an image the preview tool does not make; it had to be removed by hand and the new sheet made with `preview pike --animation attack --frames 8` ([northern_pike-rename-leaves-old-anim-sheet.md](northern_pike-rename-leaves-old-anim-sheet.md)).
- The first `notes pike --wait` in this checkout returned at once with the old approvals and Ship of 2 December. `mob-continue` says so, but it reads like a new Ship; only the timestamps tell it apart.
- After an earlier Ship, `notes` says "no second Ship is needed", while the owner's pass waits for a new Ship; here the owner wrote it as a note ("Ship"), which then needs `--resolve --force` because no source changed with it.

## Tips and tricks

- For a vocabulary rename: grep the mob's folder for the old name (card, `build.py`, `behaviour.md`, the preview sheet name), save `measure --animation <old>` before rebuilding, then compare it with the new name's output after.
- A fin made as a zero-width plane has only its two side faces seen (`ascii` lists the others as "not seen"); a rule that shades from the base on the body to the free edge (`pike_fin` 2 to 3-4) plus a few dark spots (about a quarter of the texels) gives such a small fin a pattern without making it noisy.

## Problems found

- The tool problem above (stale animation sheet after a rename).
- `behaviour.md` has no `## Contributor decisions` line for the length of 1.75 blocks (note 2), as the PR review comment pointed out; left to the contributor.

## The move to the layers (6 December 2026)

A second owner's pass, run by an agent alone: nobody was on the review page, so every "ask on the page" was decided by the brief's rules and listed in the commit `pike: what changed from the old animations`.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: none on the page (autonomous run)

### What worked well

- The fish rows of *Ambients* and *What a gait claims* made the cut plain: gill beat on the head, fins in the sway, the swim claiming the fins and not the body. With that, the old idle came apart into `breathe` and `sway` with its numbers unchanged.
- `pike.play.json` shows at once what the game will do: `attack` got `with = ["swim"]` (so `travel` is allowed) only because it no longer keys a fin; the sway's `anchor` came out as `fin_right`, which is what makes it rest while the fish swims.
- `measure --animation lurk` printing the seam (jump 0.055 degree, kink 0.31 degree/s) and the tip from the earlier movers to use `tolerance={"rotation": 0.1, "position": 0.01}` on a timeline with a loop section: it closed on the first build.
- `preview --camera 0,89 --animation fin_flick_right --time 0.13 --standing` answered the one question a sign error would have spoiled (does +y spread the right fin out) in one small image.

### What did not work

- `joints` flags the opening mouth as a gap to fix ([northern_pike-joints-open-mouth-is-a-gap.md](northern_pike-joints-open-mouth-is-a-gap.md)).
- The Done-when's foot figures do not exist for a fish ([northern_pike-gait-done-when-without-legs.md](northern_pike-gait-done-when-without-legs.md)).
- No guide gives a distance for `travel` on a strike; 0.5 block is a guess.

### Tips and tricks

- For a fish's `breathe`, scale the head with a plain `curve(..., "head", "scale", ...)` rather than `own_scale`: the jaw is part of the pump and should widen with it.
- Moving the forward thrust of a clip into `travel`: delete the position offset from the pose, keep the times, and put `from`/`to` on the burst's keys (here 0.45 to 0.6 s).
- Saving `measure --animation <name>` of every old clip into a scratch file before the first rebuild makes the commit's "what changed" list exact.

### Problems found

- `docs/mobs/animating.md` (*Ambients*): the sentence "Only the quadruped row has been made" is now out of date for the fish; left alone here because other mobs moved at the same time may change it.
