# Checking a mob

Four commands answer four different questions about a mob. All print text
or one small image; run them at the repository root (`<id>` is the mob's
id). The excerpts below are the bear's.

| Command | Answers | Run it |
|---|---|---|
| `check` | Does the mob follow the rules (files, card, rig names, colours, feet on the ground, no flickering faces)? Fails on a problem; warns about a flat texture | After every build and preview, and before every push |
| `measure` | How big is it, in what proportions; per animation, how parts turn and feet move | Model stage after each change; animation stage for the walk |
| `joints` | Where parts meet: gaps, boxes pushing through each other, faces coming into view; pivot placement | Model stage once pivots are set (`--sweep`); animation stage after each change |
| `preview --distance` | How big it is on screen in the game, and whether it still reads | Model stage at the blockout and after the details; texture stage |

## check

```sh
python tools/assets.py check <id>
```

```text
mobs/bear/behaviour.md: missing. Write what the mob does in the concept stage, before modelling
1 problem(s) in 1 mob(s)
```

The rules are in [the layout](layout/model-rules.md#model-rules-the-checker-enforces).
It exits with 1 while a problem remains; `ship` refuses then. Two of them
in short:

- **Faces in one plane** (z-fighting): two cubes with faces in the same
  plane, looking the same way and overlapping flicker in the game where
  they are painted differently. The usual case is a leg flush with the
  body's side and sunk into it, which is a normal build: call
  `sheet.match_flush()` last in `texture.py`, which gives both faces the
  colours of the box that comes first in the model. Or move one a texel.
  A model without a texture is not judged; two boxes meeting face to face
  are always fine.
- **Warnings** (`warning:` lines) do not fail the check. In the texture
  and animated stages they flag a texture that reads flat or busy: a
  one-colour square of 6×6 texels or more on a face, more than 7 colours
  on a face, more than 16 in all. Break the area up
  ([texturing](texturing.md#never-flat-break_up)); leave a warning only
  where `texture.py` says why the area is uniform. The thresholds were
  set on the first scripted bear: its texture before the owner asked for
  more variation had an 8×8 one-colour square on the rump; with
  `break_up` its body faces have none above 3×3.

## measure

```sh
python tools/assets.py measure <id> [--animation walk --frames 24]
```

```text
overall: 14 x 24 x 34 texels = 0.88 x 1.5 x 2.12 blocks  (x -7..7, y 0..24, z -20..14)
height on screen in the game (1080 px high window, 70 deg vertical FOV; preview --distance): 289 px at 4 blocks, 145 px at 8 blocks, 72 px at 16 blocks, 36 px at 32 blocks
head / body (own cubes of the groups 'head' and 'body'): height 8/13 = 0.62, width 8/14 = 0.57, length 11/22 = 0.5
```

Sizes, ratios, leg lengths and every cube; with `--animation`, each
part's rotation per frame and each foot's height, and for walk, trot and
run each foot's contacts and slide
([animating](animating/checking-and-tuning.md#checking-an-animation)), and for an action with a
loop section in the card's `[play]` the seam's jump and kink
([the play table](../reference/mob/play-table.md)); with `--pose <name>`, a
pose from `build.py`'s `POSES`. Quote these numbers instead of describing a
picture.

## joints

```sh
python tools/assets.py joints <id> [--animation walk] [--sweep [degrees]]
```

```text
  front_leg_right - body/chest             overlap 1     contact 24
...
  body/rump - hind_leg_right: gap 0; new penetration 1.28 at 0.9 s (4.75, 12.16, 3.43); exposed 17.25 at 0.3 s (4.07, 9.6, 3.97)  CHECK
  front_leg_right - hind_leg_right (apart at rest): penetration 0.39 at 0.9 s (5.5, 1.77, -0.2)
...
  front_leg_right  pivot (4, 11, -6)
    axis                 gap                          new penetration              exposed                      apart at rest
    x swing fore-aft     0                            1.5 at -30, body/chest       16.5 at -30, body/chest      0  CHECK
```

A joint is a pair of cubes in different groups that touch or overlap at
rest. The report has three parts:

- **At rest:** every joint with its overlap (how deep one cube sits in the
  other) and contact area; floating parts (touching no other part) and
  cubes buried entirely inside another.
- **Each animation** (all, or `--animation <name>`), sampled 20 times a
  second and at every keyframe: per joint the worst **gap** (the cubes no
  longer touch: a crack), the worst **new penetration** beyond the rest
  overlap (one box pushing through another), and the largest **exposed**
  area (faces hidden inside the other cube at rest that are now in the
  open), each with the time and the point in Blockbench coordinates. Pairs
  apart at rest that meet during the animation are listed too.
- **`--sweep`** (default 20 degrees): each part turned alone about each
  axis of its pivot, before any animation exists. A pivot in the wrong
  place shows as a gap or a large exposed area at small angles. The
  figures are at the worst angle up to the limit, which the mob may never
  reach: a `CHECK` matters for axes the animal moves that part about, at
  angles its animations will use (a leg's fore-aft swing, not its twist).
  Run it again with that angle (`--sweep 10`) to see whether it remains.

Lines over half a texel of gap or one texel of new penetration end in
`CHECK`. That is a prompt to look, not a failure: a tail may swing clear.
The exposed area is never flagged, since a swinging leg always shows some
of its top; it tells you which hidden texels must be painted like their
surroundings. Confirm one flagged moment by looking at it at the
time and point given, for example
`python tools/assets.py preview <id> --camera 270,0 --animation walk --time 0.9`.

What the figures measure: faces are sampled every quarter texel, and each
sample's distance to the other box is exact, so gap and penetration are
within 0.18 texel; areas are within about half a sampling cell along the
edge of the region. Penetration is the depth of the deepest surface point
of one cube to the other's nearest face. "Exposed" does not ask whether a
camera can see the surface.

## preview --distance

```sh
python tools/assets.py preview <id> --distance
```

Writes `mobs/<id>/preview/work/distance.png`: the mob at its size on a
1080-pixel-high game window with the default 70 degree field of view, at
4, 8, 16 and 32 blocks, in the three-quarter and front views. A block at
distance d spans `1080 / (2 d tan 35°) = 771 / d` pixels (192.8, 96.4, 48.2
and 24.1). The mob is rendered finely and averaged down, as distance
averages texels; each cell is half on a neutral, half on a grass
background. It is the cheapest image to open: open it to judge whether
the silhouette and head still read at 16 and 32 blocks, and leave fine
detail to the close-ups.
