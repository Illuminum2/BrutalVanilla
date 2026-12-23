---
name: mob-animation
description: The animation stage of a mob in this repository - key the walk with the gait tool from the real gait and a chosen swing angle, check its feet in numbers, then build the other animations from behaviour.md as poses on timelines and formulas, and fine-tune them by changing poses, eases, lags and formulas. Use when a mob's card says stage = "animated", or when changing a mob's animations.
---

# Mob animation

Animations are written by `build.py` with the gait, pose and formula
tools ([animating](../../../docs/mobs/animating.md), the one page on it), not
typed as keyframes. Vision models
cannot judge motion from frames, so motion is worked out from numbers and
checked with numbers; pictures only confirm a pose. Every animation's name
and meaning come from the
[vocabulary](../../../docs/mobs/animating/vocabulary.md#the-vocabulary); `run` and `trot`
are keyed like the walk. The rules of believable motion are in the
[style guide](../../../style/style-guide.md#animation); the gait and the
animation list come from `behaviour.md`, written in the concept stage.

Before you make an animation, read its
[clip note](../../../docs/mobs/clips/README.md), `docs/mobs/clips/<name>.md`: the
shape in numbers and what went wrong on earlier mobs. A name without a
note gets one from you when the clip is done.

For how strong a motion is (a breath's size, a sway's degrees, a
gesture's length), start from the merged mob nearest to yours in rig and
size that already has the clip, and scale its numbers to your animal
([start from a mob like yours](../../../docs/mobs/animating/vocabulary.md#start-from-a-mob-like-yours)).
What the animal does still comes from the real animal, never from
another mob.

## 1. The walk from the gait tool

From `behaviour.md` take the gait (`gait.WALK`, `TROT`, `PACE`, or a table
of your own). Choose the swing for the look: heavy, thick-legged mobs
about 14 to 20 degrees each way, light long-legged ones up to about 30
(starting points from one test mob); lift 1 texel.

```python
from brutalvanilla import gait

walk = mob.animation("walk", 1.0, "loop")
result = gait.walk(mob, walk, gait.WALK, swing=18)
gait.follow(walk, "head", "body", lag=0.06, scale=(-4, 0, 0), source_channel="position", source_axis="y")
gait.follow(walk, "tail", "hind_leg_left", lag=0.1, scale=(0, 0.3, 0), source_axis="x")
print("\n".join(result.lines()))      # while working only
```

The tool derives the stride from the swing and the legs, keys the legs and
the body bob, and checks the feet as the game plays them. The card needs
no table for it: the play data reads the stride from the keys. Fix every
`warning:` line (legs overlapping, a leg leaving its socket).

For a body that moves with its weight (rolls, pitches, dips onto each
footfall), give it to the walk, never as keys on the body afterwards:
`gait.walk(..., body=gait.body_motion(roll=2, pitch=1.5, heave=0.4,
surge=0.4))` solves the legs under it ([animating](../../../docs/mobs/animating/walk.md#the-body-in-the-walk)).
In poses, turn the body about the point that must stay (`rot(55,
about=...)`) and plant the feet (`Timeline(..., planted=(...))`).

## 2. Check the walk in numbers

```sh
python tools/assets.py measure <id> --animation walk
```

It prints, per leg, when the foot is down and its slide (aim below 0.3
texel), sink (below 0.15) and hover, at the stride read from the keys
(an older card's `[walk]` table, until you remove it); the same for
`trot` and `run`. Check
the touchdowns against the gait table. Quote these figures to the
contributor rather than describing a strip of images.

Vanilla quadrupeds trot with a sine swing that matches the ground at one
speed only; real gaits differ by animal (a bear walks lateral-sequence and
paces when faster, a camel paces). Keep the real gait. The gait also
changes with speed: `trot` and `run` get their own footfall tables, never
the walk's with a longer stride, and every gait's cycle begins with the
same foot landing, because the game fades from one gait to the next while
the mob moves
([the gait changes with speed](../../../docs/mobs/animating/walk.md#the-gait-changes-with-speed)).

## 3. The other animations

Make each animation in the card's `[animations]` from `behaviour.md`:
the ambients first, then the actions, then the gestures. For every motion
ask whether the real animal does it; standing above all. Name what drives each
part (a muscle, gravity, another part pulling on it) and which parts move
together.

The game plays the clips in layers and adds them up
([how the game plays a clip](../../../docs/mobs/animating/layers.md#how-the-game-plays-a-clip)),
so cut them accordingly:

- **Standing** is no clip: the mob is in its rest pose with the ambients
  on top, `breathe` (the body's own scale, `own_scale`) and, where it
  suits the animal, `sway`, with the sizes and periods of
  [ambients](../../../docs/mobs/animating/ambients.md). Make no `idle`; a
  merged mob that has one gets the ambients instead when you update its
  animations. An ear flick, a tail swish, a sniff are **gestures**,
  clips of their own (at most 2 s, rest to rest, one clip per side),
  with `every` in the card's `[play]`: take them from the
  [list](../../../docs/mobs/animating/gestures.md), and add a new one only as
  that section says, with the contributor's word.
- **The game moves some things itself**: it turns the head to look, can
  turn the ears onto a sound, turns and moves the mob, and plays the hit
  and the death. Key none of that
  ([what the game moves itself](../../../docs/mobs/animating/layers.md#what-the-game-moves-itself)).
- **An action** does one thing, starts and ends exactly in the rest pose,
  and keys only the parts it means to move. Where its middle could go on
  (chewing, sleeping, pawing), mark that as its loop section in `[play]`
  and check the split and the seam with `measure <id> --animation <name>`.
  The way in only gets the mob into the action and the way out only back
  to rest (with what the animal does on leaving, as the stretch after
  sleep); everything the action is about is in the hold, at least one
  full round of it, with no upper limit. Never shorten a hold for the
  game: it leaves any action when it must
  ([actions and loop sections](../../../docs/mobs/animating/actions.md#actions-and-loop-sections)).
  A threat, a rush and a hit are three clips, not one.
- **Claims:** an action claims a part in `[play]` when that part's pose
  is its point (ears pricked in an alert); not when the part only moves
  along. A gait's claims are generated from the legs; a bird's `fly` and
  a fish's `swim` add the parts that carry them
  ([what a gait claims](../../../docs/mobs/animating/layers.md#what-a-gait-claims)).

- Actions are poses on a `Timeline` (crouch, reared,
  look left); put the poses in `POSES` and check each with
  `preview <id> --pose <name>` and `measure <id> --pose <name>` (feet on
  the ground, nothing through anything) before timing them.
- Ambients and gestures are formulas: `curve(...)` with `wave`,
  `twitch`, `between`.
- Passive parts (ears, tail, belly, fur tufts) follow the body late and
  smaller: a `lag` on the timeline, a smaller amplitude and a later phase
  in a formula.
- No part appears out of a surface during an animation; use a texture swap
  (the blink) instead.
- Read the fits `write()` and `curve()` return: each says how close the
  game plays the keys to what you described.

After each animation, `python tools/assets.py joints <id> --animation <name>`
prints, per joint, the worst crack, box pushing through another and face
coming into view, with the time and point; look at a `CHECK` line with
`preview --camera ... --animation <name> --time <t>` and fix what is real
([checking](../../../docs/mobs/checking.md)).

A part that turns far (a head down to graze, a rear, a strike) clips into
its neighbour on one side and opens a gap on the other. Find both in
`joints` before the contributor does and fix them as
[clips and gaps](../../../docs/mobs/animating/clips-and-gaps.md) says: a clip
by repositioning, usually one part in that one pose (a position offset
with the rotation, or `about=`); a gap with a hidden filler, a box buried
in the model at rest (a neck block in the chest) that is what shows when
the head moves away; on a large animal with a long reach, the filler as a
part of its own that turns by about half the head's angle at a slightly
different time, so the bend is spread and the gap closes naturally.

## 4. Fine-tune for feel

With the motion right in numbers, tune for feel: a little anticipation
before a one-shot (a crouch pose), an `overshoot` or `settle` ease after
it, a head that leads a turn (a negative lag on the others), two or
three periods with shifted phases in an ambient so it does not tick like
a clock. Tune by changing the
description (poses, times, eases, lags, formulas, the swing), never the
generated keys. Keep each change small and measure again after it; the
walk's foot figures must stay as they were.

## 5. Show and refine

```sh
python tools/assets.py build <id>
python tools/assets.py preview <id> --animation walk
python tools/assets.py preview <id>
python tools/assets.py check <id>
```

The contributor plays the animations on the review page. Follow the
review loop ([workflow](../../../docs/mobs/workflow/review-loop.md#3-show-it-ask-change-answer)):
a critique list per round, each item confirmed by `measure` that it
changed, each note answered in numbers ("tail lag 0.1 -> 0.2 s;
swing 18 -> 22 degrees, slide still under 0.1 texel"). Read notes such
as "heavier", "floaty" or "stiff" with the
[vocabulary](../../../docs/vocabulary.md). A note on an earlier stage's tab, or a reopened stage, is handled at
that stage and the later ones rebuilt, without approving everything again
([back to an earlier stage](../../../docs/mobs/workflow/going-back.md#back-to-an-earlier-stage)). After a geometry
change, measure the walk's feet again. After about
three rounds on one point without converging, ask plainly: a question
on the page with two or three options.

Hand the stage over on the page: `python tools/assets.py notes <id>
--ask "..."` in the language selected on the page (the `REVIEWER'S LANGUAGE:` line) (what is ready, what to look
at). Ask on the page too, never in the conversation: every question is a
`notes <id> --question "..." --header "..." [--option "..." ...]`, or up
to four at once with `--questions-file`
([questions](../../../docs/review/answering-questions.md#questions)). Then run `notes <id>
--wait` right away and keep doing so: act on each note or set of answers
it hands you, resolve it, and wait again, until the approval comes; then
go straight on to the next stage. If you find a problem with the stage
after its approval and before you set the next one, take the approval
back with `notes <id> --withdraw "<why>"`
([taking an approval back](../../../docs/mobs/workflow/going-back.md#taking-an-approval-back)).
Run the wait in the foreground, and
only when nothing is left to do: only while it blocks does the page show
you waiting and let the contributor approve; at every other moment it
shows you working. Never run it in the background or as a quick check
(`notes <id>` reads the notes). A wait that prints `NOTHING YET` is run
again at once, however long the contributor takes. Your turn ends only
in `notes <id> --wait`, never in the conversation: never end it to ask,
to report or to say the stage is ready; whenever you are about to stop,
run the wait instead
([your turn ends only in `notes --wait`](../../../mobs/AGENTS.md#your-turn-ends-only-in-notes---wait)). A note's `attached image:` lines are
pictures from the contributor: open those the note needs, one at a time
([looking at images](../../../mobs/AGENTS.md#looking-at-images)).

Offer two options side by side (`notes <id> --options A B --ask "..."`,
[review](../../../docs/review/answering-questions.md#two-options)) only when there are two
genuinely different routes and the choice is a matter of taste for the
contributor (two ways the animal could move); not for small things, at most about once per stage.
A second round on the same question names its options anew
(`--letters N M`), so the answer cannot be mistaken for the first round's.

## 6. Forms and coats, after the approval

If the card has `[forms]` or `[coats]`, the contributor approves the
animation stage first (the bar offers **Approve animated**, not Ship).
Then make them all in one go, without changing the card's `stage`
([variants step](../../../docs/mobs/workflow/variants.md),
[building](../../../docs/reference/mob/forms-and-coats.md#forms)):

- Forms: `build()` takes `form=None` (the main model); each form has a
  body of its own where sex or age shows (antlers left out, longer
  horns, a slimmer head), the rig's parts and the same animations, keyed
  from the parts' own measures so they fit every form.
  `python tools/assets.py build <id> --form <name>` for each.
- Coats: every model `build()` makes gets a texture per coat,
  `<model>_<coat>` (and `_blink`), mostly other ramps and markings; a
  coat's own parts (tufts) go in groups `coat_<coat>_<part>`. Then build
  the main model and every form again.
- `check <id>`: it checks every form like the main model and every model
  for every coat.
- Hand them all over once (`notes <id> --ask "..."`) and wait. The
  page's **Variants** tab picks a form and a coat, with the main model in
  a corner for reference. Notes on a form or coat say so in `notes`. Ship
  approves them and the main model together.
- A card with the old `[variants]`: build each with `--variant <name>`
  as before; `check`'s warnings say where each goes when the card is
  changed.

## Done when

- the walk is keyed by `gait.walk` with the animal's real gait, has no
  warnings, and `measure` shows slide and sink under their aims; `trot`
  and `run` likewise, each with its own footfalls;
- every animation in `[animations]` and the rig exists; loops and loop
  sections close seamlessly, actions and gestures start and end at rest,
  and passive parts follow late and smaller;
- the card's `[play]` has the loop sections, claims and gesture rates,
  and `<id>.play.json` is current (`build` writes it);
- every animation you made has its clip note, `docs/mobs/clips/<name>.md`,
  with what this mob taught;
- `joints <id> --animation <name>` shows no gap over half a texel and no
  new penetration over one texel at a joint the animation moves, or the
  contributor accepted the one that remains;
- the forms and coats of the card are built (after the animation's approval),
  `check` is clean, the previews are fresh, every note is answered, and
  the contributor pressed Ship; then write the feedback note
  `feedback/<id>.md`, ship
  ([workflow](../../../docs/mobs/workflow/ship.md#4-ship)) and set the mob's issue
  to `status: shipped`.
