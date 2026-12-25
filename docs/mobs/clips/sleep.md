# sleep

An action: settling into the sleep pose, sleeping (the loop section),
and getting up after a night's rest
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-05.

## What the animal does

From the mobs' own `behaviour.md` and feedback notes, not checked again
here:

- **Cattle, bison, goats** go down front first: onto the knees, then the
  hind end sinks. They get up hind end first.
- **Horses and donkeys** (every equid) also go down front first, but get
  up **front end first**: the forelegs reach out from under the chest,
  the front end heaves up onto them (a moment sitting, like a dog), then
  the hind end rises (general knowledge).
- **Bears** fold the forelegs forward and the hind legs back and lie on
  the belly.
- **Herons** and other waders sleep standing on one leg, the neck
  folded and the head tucked back.
- **Marmots** and other small burrowers curl up: flat on the belly, the
  nose tucked to the flank, the tail round to the same side (general
  knowledge).

Getting up is slower than lying down, and ends in a stretch or a shake.

## Shape

One clip, the bison's times for 18 s:

1. **Way in**, 0 to 3.3 s: a look at the spot, the knees bend, it drops
   onto them (ease in: the weight falls), a short hold, the hocks bend,
   the hind end sinks, then the head and ears settle.
2. **Asleep**, the loop section, 4.0 to 10.0 s: its own slow breath,
   `wave(0.015, 3.0)` on the body's width (one breath in 3 s, two in the
   loop), the head rising 1 degree with it, one ear twitch and one tail
   flick well inside the section.
3. **Waking**, 10.4 to 12.8 s: the head comes up and looks round.
4. **Getting up**, 12.8 to 16.6 s: the way in backwards, about 1.4 times
   as long. This is the hurry stretch.
5. **The shake**, 16.6 to 17.9 s: a wave of period 0.22 s that dies away
   over 1.1 s, starting at the head and reaching each part further back
   a little later (head 0, ears 0.1, mane 0.12, tail 0.22 s).

```toml
[play]
sleep = { loop = [4.0, 10.0], hurry = { from = 12.8, to = 16.6, least = 1.2 }, claims = ["body", "head", "..."] }
```

- `Timeline(anim, ground=True)`: the legs fold through poses whose ends
  would pass below the ground in between.
- Claim every part the pose moves: nothing else may play on a lying
  body, which is why the clip brings its own breath.
- The loop's two ends lie after the last lag has arrived and before the
  waking begins, a whole number of breaths apart.
- A threat while asleep plays the hurry stretch faster, so the stretch
  is the getting up alone: no look round before it, no shake inside it
  ([hurrying an action](../animating.md#hurrying-an-action)).

Poses that worked, each on one-box legs:

- **Capybara** (legs tucked, a body two boxes long): the body 3 texels
  down onto the belly, every leg `pos(-0.3, 3, 0)` (mirrored) so it is
  drawn into the body and away from its side, the chin onto the ground
  with the head `rot(-8)`. 12.4 s: way in to 1.6 s, loop 2.2 to 8.2 (two
  breaths of 3 s), waking to 10.0, getting up 10.0 to 11.2 (the hurry
  stretch, `least = 0.6`), a head shake to 12.0.

- **Bison**: kneeling is the body pitched about the hind hips
  (`rot(-23, about=HIND_HIPS)`), forelegs folded `rot(-80)`, hind legs
  countering with `rot(23)`.
- **Bear**: forelegs about 86 degrees forward with `pos(0, -1.5, 0)`,
  hind legs back at -90, the body 4 texels down. On the way up the
  body's tilt adds to the folded hind legs: key them at -100 so they
  stay at -90 to the ground.
- **Ibex**: forelegs back and hind legs forward by 90 degrees, then slid
  apart along the body so they do not share faces. One kneeling pose
  (body 30 degrees about the hind hips) serves both ways.
- **Moose** (front legs with a knee): lying, the forearm lies forward
  from the shoulder (`rot(76)`) and the shin back under it on the ground
  (`rot(-162)`), so from the kneel on the shin never leaves the ground.
  The body settles 6 texels back as it comes down, which keeps the knees
  from sliding far. Folded the other way (the forearm back under the
  chest), the shin has to swing right round between the kneel and the
  lying pose, across the flank or through the ground.
- **Heron**: `Timeline(planted=...)` keeps the standing foot on its spot
  while the body shifts and sinks. Resting on one leg needs an ankle: a
  lower shank part of its own, straight at rest.
- **Marmot** (curled, a body one box long): the body 1 texel down onto
  the belly with every leg `pos(0, 1, 0)`, so the legs are drawn up into
  it and nothing folds; the head `rot(-22, 62, 0) + pos(-0.5, 0, 0.5)`
  round to the left flank, the tail `rot(-10, -70, 0)` to the same side.
  Head and tail on one side are what reads as curled; the body itself
  cannot bend.

A small animal is quicker than the bison's 18 s. The marmot's 9.5 s: way
in 0 to 1.6 s, loop 2.0 to 6.0 (two breaths of 2 s, `wave(0.025, 2.0)`
on the body's width, one tail twitch), waking 6.4 to 7.6, getting up 7.6
to 8.5 (the hurry stretch 7.6 to 8.6, `least = 0.4`), the shake 8.6 to
9.5 on head and tail only, where the clip ends.
- **Camels** (dromedary, 2026-12) sleep in the `kneel` pose with the neck
  laid forward along the ground; the clip passes the same front-kneeling
  pose going down and getting up (front first down, hind end first up).

- **Small burrower curled** (platypus, 2026-12-11): body down 1 texel, legs drawn up 1, head `rot(-6, -35, 0)` and tail `rot(-15, 35, 0)` to the same side; breath `wave(0.02, 2.0)`, loop 2.6 to 6.6 s; hurry 9.6 to 10.6 s, least 0.6.

- **Sloth** (curled, a body one box long, straight arms 6 texels long;
  2026-12): the body arched `rot(8)` about its middle, the head
  `rot(-85)` so the face lies on the chest, the feet drawn forward along
  the belly (hind legs `rot(10, 148, 0)`), and the arms laid across each
  other over the head (`rot(35, 62)` and `rot(5, -55)`), one behind the
  other, their shoulders slid up to 3 texels up the body's side. First the
  head tucks with the arms raised beside it, then they fold: straight to
  the end pose they would sweep through the skull. The slides are each
  form's own (`fold` in its `SHAPES`).

- **Cattle** (legs with a knee and a hock, 4 thick; 2026-12, #346): the belly 10 texels down onto the
  ground. Kneeling, the forearms slope 40 degrees on knees 2 texels up with the shins flat behind
  them, which tips the body 16 degrees. Lying, the forearms slope 60 degrees with the knees under the
  chest's front, the thighs lean 50 back with the shins flat forward beside the belly (2 out).
  Work each leg out from where its knee, hock or hoof stands on the ground (`standing()`,
  `on_knees()` in `mobs/cattle/build.py`) instead of typing angles: the bull and the calf then fit
  without numbers of their own. A straight hind leg that starts to bend dips 1.3 texels into the
  ground between two poses; one pose on the way (40 % of the drop) halves that. What hangs below the
  belly (udder, dewlap) is a part of its own, pressed up into the body, or it holds the belly up.

## What went wrong before

- **Three clips** (`fall_asleep`, `sleep`, `wake_up`; mountain bear,
  ibex, heron, 2026-11): the first ended in a held pose the game had to
  freeze, and the joins between them had to match by hand. It is one
  action now; a mob that still has the three keeps their poses.
- **Leg ends through the ground on the way down** (bison, 2026-12): leg
  rotation and body drop blended in step. `ground=True`.
- **Hanging planes in the ground** (bison): when the body tips nose
  down, beard and mane swing into the ground with it. Fold them in that
  pose (beard `rot(60)`, mane `rot(-75)`).
- **A lag on the last pose runs past the clip's end** (bison): leave
  room after the last pose for the longest lag.
- **A form's longer parts** (ibex): the old form's beard went 1.5 texels
  into the ground in the lying pose. Run `measure --pose` on every form.
- **A curled pose far from where getting up starts** (marmot, 2026-12):
  the game crossfades into the hurry stretch over 0.1 s, and a head
  tucked 62 degrees round would snap forward in that time. The waking
  pose therefore keeps the head turned (45 degrees, lifted) and the tail
  wrapped; the uncurling is part of getting up, inside the stretch.
- **Shaking the body** (marmot): the shake keys head and tail only. A
  roll of the body would carry the legs, and on legs 2 texels long a
  degree shows as sliding feet.
- **A curl from two yaws** (domestic cat, 2026-12): a body of a chest
  and a rump box curls by the rump's yaw (55 degrees) plus the head
  turned back the other way (-70), the tail wrapping on the head's side;
  from above it reads as a ring. Lie down in a loaf first (body down by
  the belly's height, front legs `rot(-90)`, hind legs `rot(90)`, tucked
  inside), then curl.
- **The tail through the ground lifts the whole mob** (domestic cat,
  2026-12): in the loaf the hanging tail reached 2.3 texels below the
  ground, and `ground=True` lifted the whole cat 2.5 texels to keep it
  out. Look at the lowest point of every pose with `pose_report`, the
  tail too; the loaf now holds the tail straight out behind.
- **A form's folded legs are not the adult's scaled** (woolly
  rhinoceros, 2026-12): the calf's lying poses with every offset scaled
  by its leg length (9/11) left its legs up to 1.4 texels in the ground
  and its chin 0.6 below it, since its legs are relatively longer and
  its head tilts less. Give each form its own leg offsets and head lift,
  measured on the form's model (`measure --pose`, which reads `POSES`
  from the script: put the form's poses there under names of their
  own).
- tiger: a cat lies down sphinx-like, then rolls onto its side
  (`body rot(0, 0, 82)`); at that roll the upper legs and the tail came
  0.6 texel through the ground, which `ground=True` answers by lifting the
  whole lying body. Lower the body (y −4.5) and droop the upper legs onto
  the lower ones (z −18) instead (`measure --pose side`).
- tiger: in the sit and the stretch on the way up, a tail hanging at rest
  turns into the ground with the body; lift it in those poses (tail −80
  sitting at 25 degrees) rather than raise the body.
- grey_seal: the contributor asked for the eyes shut while asleep.
  Nothing lets a clip show the blink texture yet; the card marks
  `eyes_shut` and `eyes_open` in `sleep` for the game side
  (feedback/grey_seal-eyes-shut-in-sleep.md).
- **Which way +x turns the head** (sloth, 2026-12): +x lifts the nose. The
  "tucked" head at `rot(30)` looked up, between forearms that stood up
  beside it. Look at the pose from the front and the side.
- **Which way +y turns the head** (cattle, 2026-12): +y turns the
  nose to the mob's left. A head turned -70 to lie "on the left" lay
  4.9 texels inside the barrel. Before you set a yaw, check its sign
  with `measure --pose`: no head box should be "through each other"
  with the barrel.
- **A breath that fades in at the loop's start** (cattle, 2026-12):
  `between(wave(...), 4.0, 10.4)` fades in from 4.0, so the loop opened
  on a different frame from the one it closes on. Starting the breath
  and the head's slow nod at 3.6, before the loop, closed the seam to
  0.07 degrees.
- **A neck folded back to the flank** cannot be built from boxes: the
  neck box sticks out of the barrel's side. The cattle's head lies low
  beside the left shoulder instead (neck `y` 30, head `y` 60 with the
  pivot carried along).
- **Forms** (cattle, 2026-12): make the poses from each model's pivots
  and scale every offset by its leg length (`poses()` and `fit()` in
  `mobs/cattle/build.py`). Limit the kneel's angle (30 degrees) for a
  short body, and give a form its own lying drop. `measure --pose` with
  `--model <form>` still measures the main model's `POSES`, so check a
  form's poses in its animation, sampled densely enough to land on them
  (`measure --model <form> --animation sleep --frames 73`). The calf's
  and the bull's feet stay within 0.06 of the ground throughout.

- **Forms lie at different heights** (domestic sheep, 2026-12): the ewe
  and the ram lie on the wool sleeves of their folded legs, the lamb has
  none and floated 0.3 texel with the ewe's drop. Derive the drop and
  the hips from the model being built (`fit(mob)`), so every form lies
  on the ground (`measure --model <id>_<form>.bbmodel --animation sleep`:
  feet 0 to 0.01).
- **Horns in the flank** (domestic sheep, 2026-12): with the ewe's head
  turned 125 degrees back, the ram's horns went 1.7 texels into the
  body. The ram turns the head 30 degrees less; the horns then rest on
  the fleece.

- **A form with a shallower body floats** (saiga antelope's young,
  2026-12): the lying pose drops the body a fixed 5.8 texels, so the
  young's chest (1 texel shallower) lay 1.2 texels above the ground;
  `ground=True` only lifts, it never lowers. Work the drop out from the
  form's chest (`BACK - chest height - 0.2`) inside `sleep()`.
- **A coat's planes in the ground** (saiga's winter mane): planes under
  the neck went 1.6 texels below the ground lying down, and `ground=True`
  leaves flat boxes out. Fold them forward (`rot(100) + pos(0, 1, 0)`
  against a neck at -18) and measure the lying pose with the coat.
- **No legs to fold** (green sea turtle, 2026-12): the body stays; only the head lowers (10 degrees, 0.6 texel down) and the flippers slacken 6 degrees; the breath is the head's 0.25 texel in and out, 4 s.

- **An equid's front-first rise with one-box legs** (donkey, 2026-12):
  a folded foreleg (pointing back) cannot swing forward under a lying
  body; it passes through the ground and `ground=True` draws it up
  through the chest and neck (`joints` showed 2 texels). Instead lift the
  chest a little first while the forelegs unfold only part way (`body
  rot(14)` about the rump's lower back edge, forelegs `rot(-78)`), then
  sit up on them (`rot(32)` about the same edge, forelegs `rot(-32)`, so
  they stand upright). Turning about the rump's lower back edge keeps the
  rump on the ground.
- **3-wide legs collide when folded** (donkey): the deer's 2-wide folded
  legs pass each other; on 3-wide ones move the forelegs a texel in and
  the hind legs two out (`pos(-1, ...)`, `pos(2, ...)`) in every lying
  pose, kneeling included, or they cross while blending.
- **Folded forelegs under a low head** (European rabbit, 2026-12-11):
  lying flat, legs raised by the body's drop (1.5 texels) went 1.5
  texels into the skull above them. Fold the forelegs back under the
  chest (`pos(0, 1.5, 0.8)`) and rest the head a little higher.

- **A neighbour's lying angles do not carry over** (mule, 2026-12):
  the horse's folded-leg angles left the mule's front hooves 1.9 texels
  up and the hind ones 2 below, on legs only 1 texel different. Swap
  the pose in the script and read `measure --pose lying_awake` in a
  loop, a few angles at a time: four tries brought all hooves to 0 to
  0.23 texel. `measure --pose` reads the main model's `POSES`, so a
  form's own poses are checked through `--animation sleep`'s foot table.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`,
`sleep`, `lie_down`, `get_up`) is the first made as one action with a
hurry stretch. In the prototype's run in the game (2026-12-05), hit
while asleep, it got up through the stretch and then attacked, the two
never adding up.

Went wrong on the rhinoceros (2026-12): a part of the body under the
ground lifts the whole mob. Its old sleep pose had the chin 1 texel in
the ground; with `ground=True` the body then floated 1 texel for the
whole sleep, with no warning. Measure the pose first (`measure --pose`:
"lowest point") and raise the part (head 7 -> 12 degrees) until nothing
but the legs is below 0.

The rhinoceros's (`mobs/white_rhinoceros/build.py`, 2026-12) is its three old
clips end to end, 18.9 s: way in to 2.9 s, loop 2.9 to 10.9 s (two
breaths of 4 s as a rise of the body by 0.24 texel, `1 - cos`, so both
ends of the loop lie at the bottom of a breath with no speed and no fade
is needed), waking to 13.3 s, getting up front first to 16.85 s (the
hurry stretch), the head shake after it. `ground=True` replaced its
hand-made tucks of the legs with nothing else changed.

The dire wolf's (2026-12) is the lynx's shape on a dog: sit, slide down,
the head on the forepaws turned aside, the hind legs folded forward
along the flanks (3 texels out, so they do not cut through the 10-wide
chest). Legs drawn into the body while lying down and getting up reach
2 texels, as on the lynx (1.9) and the bison (3.0).
The common ostrich (2026-12) sits on its folded legs: the body sinks 10
texels, the thigh turns -58 and the shank +140 so the shank lies flat
under the belly with the heel behind; then the neck lies forward along
the ground (-114). Found with `measure --pose` and the posed box corners:
a 4-deep thigh box turned that far reaches a texel below its pivot's
path, so the drop had to be 10, not 12.
The otter (2026-12-09) curls up on its belly as the marmot does, in 10.6 s: with its long head
(5 texels) yawed 60 degrees round to the flank, the skull sank 1.8 texels into the torso. Moving
the head out sideways with the turn (`pos(-2.25, 0, 0)` curled, `pos(-1.5, 0, 0)` waking) brought
it under a texel; look at `joints --animation sleep` for the waking pose too, not only the curled one.
Went wrong on the walrus (2026-12): a roll onto the side, the legs
sideways, pushed the box legs through the body in `joints` at every
angle tried. Lying on the belly with all four flippers spread flat
(70 and 60 degrees outward, the body 3 texels down) has none, and is how
walruses also sleep on land. Its loop is two breaths of 3 s as a scale of
the body, 3.5 to 9.5 s.
The hippopotamus's (2026-12) uses the rhinoceros's lying poses on legs of
the same height (pivot 12, body bottom 7), with less pitch in the kneel
(-14 instead of -18: at -18 the chest went 1.4 texels below the ground)
and a big yawn of the jaw after getting up.
## Giraffe (reticulated_giraffe, 2026-12-09)

- A giraffe lies with the neck upright and, in deep sleep, curls the
  neck back and rests the head on its rump. Pitching the neck back over
  the body turns the head upside down; instead turn the neck's base
  180 degrees in yaw (`neck=rot(-10, 180, 0)`) and bend the upper neck
  down (`neck_upper=rot(-100)`, `head=rot(135)`): the head stays upright
  and the yaw reads as the neck swinging round.
- Folded hind legs lie beside the belly: a `pos(2, 0, 0)` on the hind
  legs (mirrored) keeps them out of the chest; 3 opened a 1-texel gap at
  the hip.
The domestic sheep's (2026-12): 15 s, kneels front first (the body
turns about the hind hips), lies down by 2.0 s, the head turned back
along the right flank resting 3 texels into the fleece on purpose; the
loop 3.2 to 9.2 s is a slow breath of the body; wakes at 10.4, gets up
hind end first 11.0 to 13.8 (the hurry stretch) and shakes the head.
The European herring gull's (2026-12): a bird that sits down to sleep.
The body levels and sinks onto the belly (`pos(0, sit, 0)`, the legs
hidden inside it), the head turns back 165 degrees of yaw onto the back
with the bill in the feathers. The sink depends on the legs, so it is a
per-form number (adult -1.6, chick -0.9); a fixed one put the chick 0.9
texel under the ground.
The fennec (2026-12), curled on a body of one part: the legs folded
under it, front back and hind forward (`rot(-85)` and `rot(85)`, pushed
up and the hind ones a texel back), lie inside the body where a curled
fox's are hidden, instead of sticking out flat; the tail swept round the
left flank to the nose with its pivot moved out beside the body
(`tail=rot(-30, -165, 0) + pos(-3, -1, 0)`). `measure --pose` lists the
folded legs as through the body: expected, they are hidden.
Lying on the side (lion, 2026-12): down onto the belly first (body
`pos(0, -belly, 0)`, legs `rot(90)` forward), then the body rolled 78
degrees about z (`rot(0, 0, 78)`, the right side up) with the legs back
near rest so they point out sideways; `Timeline(ground=True)` lifts it
where an edge would sink. Waking rolls back through the belly pose, and
the hurry stretch must end at rest: holding `REST` 0.4 s before the
stretch begins kept the end of the hurry within 5 degrees.
The common frog's (2026-12): a frog does not lie down; it presses flat
(the body a texel lower, `ground=True` drawing the legs up), the chin
down 5 degrees. The breathing in the loop is the throat, slower: the
jaw's scale y up by 0 to 0.2 in 1.6 s. Way in 0.8 s, loop [1.0, 4.2],
way out 1.8 s (head up, rise), hurry stretch 4.8 to 5.6 s.
