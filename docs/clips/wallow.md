# wallow

An action: lying down and rolling in dust or mud, getting up
([vocabulary](../../style/animations.toml)). Draft, 2026-12-05.

## What the animal does

From memory, not yet checked against references:

- **Bison**: drops onto the knees, then onto one side, and rubs shoulder,
  hump and flank in the dust with the legs stretched out and kicking. The
  hump stops it from rolling over its back, so it gets up and may do the
  other side.
- **Wild boar**: lies down in mud and rolls from the side well towards the
  back, legs in the air.
- **Rhinoceros**: lies down in mud onto the belly, then over onto one
  side; it stays there longer and rubs less.

## Shape

1. **Way in**, 1 to 2 s: lie down as the animal does for `sleep` (cattle
   front first, onto the knees).
2. **The roll**, about 1 s: onto the side. The body rolls 80 to 100
   degrees about its lower edge (a boar up to 130) and is lifted as it
   goes over that edge; `Timeline(anim, ground=True)` does the lifting.
   The legs unfold as it rolls: on the side they point away from the
   body, nearly straight.
3. **The rub**, the loop section: the body rocks 5 to 12 degrees about
   the roll, one rock in 0.8 to 0.9 s. The two upper legs kick, 15 to 20
   degrees, about twice per rock and out of step. The lower legs lie
   still.
4. **Way out**: back onto the belly, then up as from `sleep`.

## What went wrong before

- **A half roll with folded legs** (bison, rhinoceros; 2026-12). The body
  rolled 41 and 42 degrees with all four legs folded 80 to 95 degrees
  under it, and the kick waved the folded legs. The owner: "sort of
  diagonal with their feet tucked in, sometimes extending and going back
  weirdly". Roll onto the side and unfold the legs.
- **Legs through the ground on the way down and up** (bison, 2.6 texels;
  2026-12). Leg rotation and body drop were blended in step, so the leg
  ends passed below y = 0 in between. `ground=True` draws them up.

## Examples

None the owner has called good yet. The wild boar's rolls 130 degrees
with free kicking legs; it has not been judged.
