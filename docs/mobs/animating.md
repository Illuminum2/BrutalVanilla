# Animating

Animations are written by `build.py`, never typed as keyframe tables. Three
tools, each checked against what the game plays:

- **the walk** from the legs' own geometry (`brutalvanilla.gait`),
- **poses** on a timeline for one-shots and gestures (`brutalvanilla.animate`),
- **formulas** of time for breathing, sways and twitches (`brutalvanilla.animate`).

The game plays only linear and catmull-rom keys. The tools sample what you
describe into such keys, check them with the renderer's own sampler (the
game's), and report how far the result is from what you asked for. You
change the description; you never hand-edit the generated keys.

What each named clip should look like, with its shape in numbers and what
earlier mobs learned making it, is in the [clip notes](clips/README.md),
one file per name. Read the note of every animation in the card before
you make it, and add to it when yours is done.

## Start from a mob like yours

Which finished mob to copy from. [Which animations a mob has](animating/vocabulary.md#start-from-a-mob-like-yours).

## The vocabulary

The names, their kinds, and which a mob needs. [Which animations a mob has](animating/vocabulary.md#the-vocabulary).

## How the game plays a clip

Gait, action, gesture, ambient and additive layers. [How the game layers clips](animating/layers.md#how-the-game-plays-a-clip).

### Actions and loop sections

Way in, held section, way out; the `loop` of the play table. [Actions](animating/actions.md#actions-and-loop-sections).

### Hurrying an action

What the game does when an action has to end early. [Actions](animating/actions.md#hurrying-an-action).

### Ambients

How they repeat, what they may move, how strong they are. [Ambients](animating/ambients.md).

### Gestures

Which gestures a mob needs, how long, how often, and how they join the rest. [Gestures](animating/gestures.md).

### Claims

A clip takes parts; the layers under it go quiet there. [How the game layers clips](animating/layers.md#claims).

### What a gait claims

Which parts walk, trot and run take, and what may go on over them. [How the game layers clips](animating/layers.md#what-a-gait-claims).

### What the game moves itself

Head turn, body turn and hurt need no clip. [How the game layers clips](animating/layers.md#what-the-game-moves-itself).

## The walk

The legs' geometry; the swing angle is the input. [The walk and the other gaits](animating/walk.md#the-walk).

### Calls of `gait`

`walk`, `body_motion`, `follow`, `contacts`, `measured_gait` and the gait tables: [`gait`: walks from the legs' geometry](../reference/mob/gait.md#calls-of-gait).

### The body in the walk

Bob, pitch, head and tail in the walk. [The walk and the other gaits](animating/walk.md#the-body-in-the-walk).

### What the result says

Stride, slide, sink, hover, socket and the warnings of `result.lines()`: [`gait`: walks from the legs' geometry](../reference/mob/gait.md#what-the-result-says).

### A gait in the game

Played by distance walked, never scaled. [The walk and the other gaits](animating/walk.md#a-gait-in-the-game).

### The gait changes with speed

`walk`, `trot` and `run` are separate clips. [The walk and the other gaits](animating/walk.md#the-gait-changes-with-speed).

## Poses and timelines

A `Pose` gives parts an offset from rest; a `Timeline` reaches poses at times with an ease and writes the keys. Example, calls and eases: [`Pose` and `Timeline`](../reference/mob/poses-and-timelines.md#poses-and-timelines).

## Formulas

`curve`, `own_scale`, `wave`, `twitch`, `between`: [Formulas and key fitting](../reference/mob/formulas.md#formulas).

## How it is checked

How descriptions are sampled into keys, the tolerances, the seam of a loop, and what a tilted body does to its children: [Formulas and key fitting](../reference/mob/formulas.md#how-it-is-checked).

## Look before timing: poses

`preview --pose` and `measure --pose`. [Checking and tuning an animation](animating/checking-and-tuning.md#look-before-timing-poses).

## Clips and gaps

Pivot, overlap, a filler part, in this order. [Clips and gaps](animating/clips-and-gaps.md).

## Checking an animation

The commands that find a wrong clip. [Checking and tuning an animation](animating/checking-and-tuning.md#checking-an-animation).

## Fine-tuning for feel

What to change when it is right but looks wrong. [Checking and tuning an animation](animating/checking-and-tuning.md#fine-tuning-for-feel).
