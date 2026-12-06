# Feedback: bear

- Agent: Claude Code (Claude Opus)
- Sessions: update 1 in one autonomous session (no review page)
- Rounds: update 1: none; the owner's brief instead of notes

## What worked well

Update 1: `measure --pose` with its "through each other" and lowest-point lines settled every new pose (lying, front up, stretch, eating, rubbing, clinging) before any timing; `Timeline(ground=True)` kept the sleep's feet within 0.09 texel with no hand-made in-between poses; the mountain bear's and bison's scripts gave sizes to start from (gallop table, lying angles, the shake).

## What did not work

Update 1: three loop sections in plain holds failed the seam check at the default fit (`bear-loop-section-needs-close-fit.md`); nothing says where the trunk is for `climb` and `rub` (`bear-climb-placement-unspecified.md`).

## Tips and tricks

Update 1: to get up front first on one-box legs, turn the body about the hind hips by asin(rise / hip distance) (26 degrees for 7 texels over 16) and key the forelegs at minus that angle, the hind legs at -90 minus it. A neck ruff between folded forelegs has no free place; fold it against the chest. Every degree of body pitch on a 16-texel hip distance costs about 0.3 texel of foreleg, which `ground=True` draws into the chest.

## Problems found

Update 1: `joints` reports the legs of every clip (the approved walk included) 1.1 to 1.5 texels into the body at the ends of a swing, so its CHECK on a box leg's own joint tells little; a plane hidden inside a leg box (the ruff) is also flagged as penetration.
