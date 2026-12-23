# Clips and gaps

What to do where a turning part cuts into another or leaves a hole.

A part that turns far (a head lowered to graze, a neck that strikes, a
body that rears) shows two faults at its joint, at the same moment:

- a **clip** on the side it turns towards: the part sinks deep into its
  neighbour, a head into the chest;
- a **gap** on the side it turns away from: the joint opens, and the
  reviewer looks into the model or through it.

Neither shows at rest, and a strip of frames hides both, so measure every
animation and every pose before you hand it over:
`joints <id> --animation <name>` gives per joint the worst gap and new
penetration with the time and the point, `measure <id> --pose <name>` the
boxes that sink into each other in a pose ([checking](../checking.md#joints)).
A gap over half a texel or a new penetration over one texel at a joint
the animation moves is yours to fix before the reviewer sees it; do not
wait for a note. Fix in this order, and measure again after each step.

**1. The pivot.** A pivot at the real joint, inside the overlap of the two
parts, keeps both faults small. If `joints --sweep` already showed a gap
at small angles, the pivot or the overlap is wrong: fix that in the model
first.

**2. A clip: reposition, usually one part in one pose.** Leave the rest
model alone when only one pose of one animation clips. In that pose, move
the part as it turns: a position offset with the rotation (`rot(-55) +
pos(0, -4, 0)`: the head goes down as it tips, not into the chest), a
rotation about a point outside the neighbour (`rot(-55, about=(0, 15,
-16))`), or a smaller angle on this part with the remainder on its parent.
Change that one pose; the other animations keep their numbers.

**3. A gap: hidden filler.** Put a box where the gap opens, inside the
model at rest: buried in its neighbours, so nothing of it shows at rest,
and what the reviewer sees when the head moves away is the filler's
surface, not a hole. The usual one is a neck block inside the chest
behind the head. It hangs from the part that stays (the body), or is a
part of its own (step 4), and it never leaves the outline: it is surface
behind an opening joint, not a part that pops out
([style guide](../../../style/style-guide.md#animation)). `joints` lists it
under "buried cubes" at rest, which is expected for a filler; say in a
comment in `build.py` what it is for. It is a model change made in the
animation stage: rebuild with `build <id> --compare`, and paint its faces
like the surface around the joint, since they are what shows.

**4. A large gap: a filler that moves at its own rate.** On a large
animal with a long reach (a bison grazing), a still filler is not enough:
the head turns so far that it leaves the block behind, or the block's end
comes out of the chest. Make the filler a part of its own with its pivot
deeper in the body, and turn it by a share of the head's angle, about a
half to two thirds, and a little later or earlier than the head. The bend
is then spread over two joints, the head no longer drops as sharply, and
the gap closes the way a neck does:

```python
# the neck: its own part, inside the chest at rest; while grazing it tilts about half as far
# as the head, so it fills the gap without its end leaving the chest
neck = body.add(Part("neck", pivot=(0, 14, -9)))
neck.add(Box("neck", (8, 8, 7))).at((-4, 14, -16))
head = body.add(Part("head", pivot=(0, 20, -15)))

GRAZING = Pose(head=rot(-55, about=(0, 15, -16)) + pos(0, -4, 0), neck=rot(-33) + pos(0, 0, -2))
```

([mobs/bison/build.py](../../../mobs/bison/build.py) is the whole of it.) Tune
the share and the filler's `lag` on the timeline until `joints` shows no
gap through the whole move, not only at its end: the worst moment is
often halfway.

When neither a reposition nor a filler closes it within the animal's
anatomy, the pose asks for more than box parts can do. Say so on the
page with the numbers and offer the largest move that stays closed
([objections](../../../mobs/AGENTS.md#notes-and-objections)).
