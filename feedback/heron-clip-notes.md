# Clip notes from the heron (update 2, animations moved to layers)

What the heron (bird rig, 0.9 blocks long, a wader on long legs with a box-less `body` group) taught, one
heading per animation, for `docs/mobs/clips/<name>.md`. Not yet seen by the owner on the review page: the
update was made without the page and checked with `measure`, `joints` and `check` only.

## breathe

- **A body group without a box of its own** (heron, 2026-12): the heron's `body` only carries the tilted
  `torso`, the neck and the legs. `own_scale(anim, "torso", ...)` would make the torso the anchor, which no
  gait claims (a gait claims the legs and the parts between them and the root: `body`), so the breath would
  play on in flight and stretch the spread wings' span with the torso's width. Key the scale on `body`
  instead and write the counter-scale by hand on the parts that must keep their size and place (neck, legs:
  inverse scale, and the legs' position `(1 / width - 1) * pivot x`; the tail on the torso: inverse scale).
  The torso and its folded wings ride out with it. The anchor is then `body`, quiet in `walk` and `fly`.
- Numbers: the golden eagle's (a bird of the same length), one breath in 1.2 s, `1.015 + wave(0.015, 1.2)`
  on the width, loop 2.4 s: 0.12 texel on the 4-wide torso. The old idle breathed 0 to 1.6 % in 2 s with
  half as much height; the rig row and the eagle replaced it.
- No `sway`: a bird holds its head still. The old idle's slow neck shift (2.5 degrees over 8 s), its look
  along the water (20 degrees of yaw with a 7-degree tilt) and the plume's and tail's stir were dropped:
  the look is the game's, the rest is no flick with a moment you can name.

## sleep

- **A bird asleep on one leg** (heron, 22.55 s): way in 0 to 3.0 s (the old `fall_asleep`: the body over
  the left leg 0.7 s, the right leg folded up 1.5 s, the neck sunk and the beak on the breast 3.0 s, lags to
  3.14); loop section 3.4 to 11.4 s, the old `sleep` loop unchanged (two breaths of 4 s as a pitch of the
  body, `wave(0.9, 4.0)`, the neck 0.15 texel up and the head 1.2 degrees with them, a sway of 0.6 degrees
  over 8 s, one twitch of the folded foot and the tail), its formulas faded in and out over 0.3 s around
  it; waking 11.7 to 14.3 s (the neck up, looking round 16 degrees each way over 1.6 s); getting up 14.3 to
  16.35 s, the hurry stretch (`least = 0.6`): the folded leg comes down, the body goes back over both feet;
  then the old wake-up's stretch of the right wing and leg, and the shake.
- **The stretch used to unfold the tucked leg** (heron): in the old `wake_up` the right leg went from
  folded straight back into the stretch and only then came down, so no stretch of the clip held the getting
  up alone. Getting up now comes first, the reverse of the way in (about 1.4 times as long), and the
  stretch is made from standing: the weight onto the left leg, then through the old halfway pose (wing
  raised, leg half back with the foot folded at the ankle) out to the stretch, and back the same way.
  `joints` gives the same worst figures as the old clip (wing 1.36 texels into the flank while it opens).
- **The hurry stretch starts with the neck up** (heron): as the bison's, it follows the look round, so the
  game's 0.1 s crossfade from the sleeping pose lifts the neck 2.5 texels and 20 degrees at once when the
  bird is woken by a threat. Not checked in the game.
- **Old waves at a new time**: `wave(a, p, phase - shift / p)` and `twitch(at + shift, ...)` keep each part
  of the three old clips exactly; `measure`'s seam: jump 0.009 degree, kink 0.09 degree per second.

## strike

- **Loop section on the wait** (heron): the lean with the neck stretched and the beak level, held still
  from 1.0 to 1.3 s after every lag has arrived (plume 0.14 s late). A still loop has no seam to speak of
  (jump and kink none); the planted legs needed `tolerance={"rotation": 0.1, "position": 0.01}` all the
  same. It claims the head: the beak's aim is the point, and the game's look would turn it off the water.

## eat_ground

- **Loop section on one gulp** (heron): the throat working the fish down, `wave(-5, 0.4)` on the neck with
  `wave(7, 0.4, -0.1)` on the upper neck, 3.4 to 3.8 s at zero crossings of the wave, inside the hold of the
  gulping pose; seam jump and kink about 0. A heron swallows its fish whole, so the gulp is what goes on,
  not the nips or the tosses. Claims the head.

## preen

- **Loop section on combing the breast** (heron, first try): five nibbles `wave(5, 0.26)` and one sway of
  the neck `wave(3, 1.3)`, 1.04 to 2.34 s. The owner (note 19) asked for more: the hold should go on to
  about 6 s and alternate between the breast and the wings, and a right wing as well.
- **Loop section going round the bird** (heron, note 19): breast, left wing, breast, right wing, 7.8 s
  (3.9 to 11.7 s of 15.3). The seam lies inside the left wing's hold: the way in reaches the left wing as
  before (breast 0.8 to 2.6 s, left wing at 3.5 s), each pass ends in the left wing again, and the way
  out leaves from there, as before. Each pose change is 0.9 s, the old way in's speed. Each wing is held
  1.2 s and the breast 0.9 s between them. The right wing is the left's pose mirrored (`FLANK.mirrored()`),
  with the neck's swing negated. Every period divides 7.8: the breast's 0.26 and 1.3 s did already, the
  wing's nibble went 0.2 -> 0.195 s (`LOOP / 40`) and its neck swing 0.8 -> 0.78 s (`LOOP / 10`). Seam
  jump 1e-13 degree, kink 0.76 degree per second.
- **The combed wing opens** (note 19): its lower edge swings out 15 degrees, up from 9 (0.63 -> about
  1 texel). The bill still goes 0.5 texel into the wing's surface (half its thickness; the same at 9, 15
  and 20 degrees, never through it). The flank shows under the opened wing: `joints` gives a gap of
  0.71 texel between wing and leg, 0.43 at 9 degrees and 0.94 at 20. That is the torso's side, not a
  hole.
- A shake moved later in the clip flips its first swing when the shift is half a period (0.5 s of a 0.2 s
  shake): `shake()` now takes its waves from its start, with a `phase` that keeps the old swing.

## take_off

- **Ends in fly's first pose and moving as fly moves there** (heron): fly's motion (the beat, the wing
  tips 0.2 period late, the body's heave, legs, head and plume) lives in one module-level table; take_off
  adds it weighted by a ramp over its last 0.5 s and shifted so that fly's time 0 falls at the clip's end
  (`share(t) * f(t - length)`). The end then is fly's first frame (it missed it by 13.3 degrees on the
  wing tips) and the wing rises at fly's speed (about 210 degrees per second at both sides of the join).
  `Timeline(..., tolerance={"rotation": 0.1})`: the join is checked to 0.2 degree.

## land

- **Starts in fly's first pose and its motion** (heron): the same table, weighted `1 - ramp` over the first
  0.35 s, so fly's beat dies away into the first braking stroke.

## fly

- Unchanged in look; its formulas moved into the module-level table take_off and land share, and it is
  fitted at `tolerance={"rotation": 0.1, "position": 0.01}` so its first frame is exact to the join's limit.
  `[play] fly = { claims = ["wing_right", "wing_left"] }`; take_off and land claim the body as well as the
  wings, so `breathe` (anchored on the body) does not stretch the spread wings.
- **A spread wing's stub inboard of its pivot comes out through the back** (heron, owner's note 18): the
  folded wing reached 1 texel in front of its shoulder pivot, which spread and stretched by 1.3 lay
  1.3 texels inside the torso. Beating 28 degrees about the pivot, that stub rose 0.51 texel above the
  back, 1.38 texels inside its width, at the bottom of every downstroke (0.6 s of 0.8). `joints` did not
  flag it: the stub only touches the torso box's top, so it counts as new penetration (1.21) among the
  spread wing's usual figures. Measure it as the height of the wing above the back within the torso's
  width over the beat. Fix: move the spread wing out by its stub and shorten SPAN so the tips reach as far
  as before (1.3 -> 1.2): 0.13 texel high, 0.09 inside the width. Moved out by all of the stub, a wing
  raised 60 degrees (take_off) left the flank by 0.6 texel; moved by `stub * cos(up)`, a lowered one rose
  0.47 above the back again. By all of it when level or lowered and `stub * cos(up)` when raised, the
  worst over the back is 0.27 texel (take_off), the worst gap at the flank 0.14 (fly).
