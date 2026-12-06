# Clip notes from the goblin (update 1, animations in layers)

The first biped moved to the layers. A made-up creature of about a medium mob's
size (0.6 x 1.1 x 0.5 blocks), hunched 20 degrees forward about the hips, its
legs hanging from the root. Not yet seen by the owner on the review page.

## breathe

- Biped row, first made: the torso's width and its depth by half as much, no
  height. `x = 1.0125 + wave(0.0125, 1.75)`, `z = 1.00625 + wave(0.00625, 1.75)`
  on the body, loop 3.5 s (two breaths), from the medium row. On a 6-texel torso
  that is 0.15 texel of width at the most.
- A plane hanging in front of the belly (the loincloth, flush with the belly's
  front) must not be held still by `own_scale`, or the deepening chest pushes
  the belly through it. Write the breath out by hand (as the marmot's) and leave
  that part out of the inverse scale: it then swells with the body and stays
  flush. Head and arms take the inverse scale and position.
- Where the legs hang from the root, no gait claims the body by itself; see
  `walk` below.

## sway

- Biped, first made: the head only, small. `x = wave(1.5, 3.0, 0.1)`,
  `y = wave(4, 6.0) + wave(1, 1.5, 0.3)`, loop 6 s (medium row, the low end of
  its yaw). The old idle's 25-degree look round went: the game looks.
- Big ears hang from the head and go with it rigidly; they are not hair and
  were given no lag (the game turns them onto sounds).

## ear_flick

- Ears that are flat planes swept back from the sides of the skull flick about
  their own yaw (y), not x and z as the bison's: `y = twitch(0.05, 20 * sign)`,
  sign -1 for the right ear. That is the axis the old idle twitched them on.
- `every = [3, 10]`. `warn` and `sleep` claim both ears, so no flick plays there.

## sleep

- Three old clips joined: the way in is the old `fall_asleep` unchanged (0 to
  3.6 s), asleep the old `sleep` (body rotation `x = wave(1.5, 3)`, head and arm
  after it, one ear twitch) faded in and out with `between(..., 3.6, 10.0)`,
  loop section 3.75 to 9.75 s on the breath's tops, two breaths.
- The old `wake_up` stretched and scratched sitting, between sitting up and
  standing. The hurry stretch must be one span and start near the loop's pose,
  so the getting up (sit up from curled, lean over the feet, stand with the
  club: 10.4 to 14.2 s, `least = 1.2`) comes first, and the stretch and the
  ear scratch follow standing.
- Standing arms raised sideways to 130 degrees opened the shoulder by 0.64 to
  0.83 texel on the way up and down; swinging the arms forward first (54
  degrees, as from the knees when sitting) and holding the arm 0.4 texel in at
  the shoulder halfway up to the ear brought it to 0.37.
- A lying mob that rolls about its hips and is planted on its feet before and
  after needs two planted spans: the goblin's `grounded()` takes a list, rolls
  outward from each span until the mob lies fully on its side, and lets the
  pose say where it lies in between.
- Key the loop section's ends exactly (forced keys at both times on the
  sampling grid): the seam jump is then 0 whatever the fit's tolerance.

## eat_held

- Loop section 3.5 to 4.2 s, two gnaws of `wave(5, 0.35)` in the second bout,
  ends on the wave's zero crossings: jump 0, kink 7 degrees per second. With
  the ends on the gnaw's tops (where the head is still) the kink read 39,
  which is the curve's own bend, not a fault of the seam.
- Claims the head (the mouth stays at the hands while the sway is quiet). The
  club lies on the ground, so it must not play over a gait: on the goblin that
  needed the gaits to claim the body.

## warn

- Loop section: one hop, 0.45 s (1.0625 to 1.5125), the hop's period, which
  is also the arms' shaking period. Its ends lie just after the passive parts
  (ears 0.08 s, loincloth 0.06 s late) have landed: earlier, the loincloth's
  landing fell into the seam and read as a 75-degree-per-second kink.
- Keyed with `tolerance = {"rotation": 0.1, "position": 0.01}` and two
  `hold()`s at the loop's ends so they are key times.
- Claims both ears (laid back is the point); the club arm is not claimed.

## attack

- `marks = { hit = 0.47 }`, the end of the strike (ease `in`). The swing leans
  the body, which the goblin's gaits claim, so it does not play over the run.

## walk

- A biped whose legs hang from the root: the generated gait claims are the two
  legs only. The walk, run and stalk all key the body (bob, sway, lean), so the
  card adds `claims = ["body"]` to each; otherwise any action that bends the
  body plays over the steps.
- The old card's strides matched the keys (0.548 and 1.221 blocks); `measure`:
  walk slide 0.04, sink 0.05; run slide 0.10, sink 0.05. All three gaits start
  with the left foot landing.

## stalk

- Played by time: stride 0.414 blocks per 1.6 s cycle, so its feet match the
  ground at 0.26 blocks per second (in `behaviour.md`).
