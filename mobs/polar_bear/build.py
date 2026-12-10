"""The polar bear (sea ice, the main model): a rework of vanilla's polar bear.

Size: card 2.4 x 1.4 x 0.9 blocks -> about 38 long, 22 high, 14 wide texels. A real male
is 2.4-2.6 m head and body and 1.3-1.6 m at the shoulder (Wikipedia), larger than the brown
bear (our `bear`: 33 x 23 x 14 texels with its hump), so it is longer here, but lower at the
shoulder: it has no hump.

Part list (texels, w x h x l):
  body              shoulders 12x10x9, waist 12x9x9, hips 14x11x9 (note 6: shoulders and hips over the legs
                    a little bigger than the waist (note 9); the hips the widest and highest: the heavy, high hindquarters)
    head            pivot at the neck's base inside the shoulders
      neck          neck 8x6x4, a part of its own resting 15 degrees nose down (the low neck), its end inside the skull
      skull 6x7x6, muzzle 4x3x4 on a jaw 4x1x3 (narrow, long Roman-nosed head; the mouth line, note 3)
      ear_right/left  2x2x1 each, small and round, on the skull's top corners just ahead of the neck
    front_leg_right/left  6x12x6 each (11 below the belly)
    hind_leg_right/left   6x12x6 each
    tail            stub 4x3x2
    fringe_right/left  planes 0x2x8 hanging from the waist's lower edges between the legs: the long belly fur
  16 boxes (the brown bear has 16).

Proportion sheet (against the body length 25 = shoulders 9 + waist 9 + hips 9 - 2 overlap):
  head 10 long (skull + muzzle) = 0.4, plus the neck 4 (about 1-2 showing); brown bear 9/24 = 0.38, vanilla about 0.37
  head width 6 / hips 14 = 0.43, / shoulders 12 = 0.5 (brown bear 8/14 = 0.57): the narrow head
  leg 12 high (11 below the belly) = 0.48 of the body length (brown bear 0.42); body depth 10-11 = 0.44
  back: shoulders top 21, waist 20, hips 22 (brown bear: hump 4 above the rump); head top 19, below the back

Closest mobs: `bear` (16 boxes, legs 6x6, head/body width 0.57, length 0.38) and vanilla's
polar bear (10 boxes, head 7x7x7 with a 5x3x3 mouth, legs 4x10x8 and 4x10x6).

Signature features: the long neck carried low, the narrow long head, no shoulder hump with
the hips the highest point, and thick straight legs with big paws (painted).

Face (front of the skull, 6 wide x 7 high, top row first; M muzzle, E eye):
  . . . . . .   y 18
  . . . . . .   y 17
  E . . . . E   y 16   eyes at x -3 and +2 (columns 0 and 5), 4 apart
  . M M M M .   y 15   muzzle 4 wide, centred (x -2..2), rows y 13..15, 4 long
  . M M M M .   y 14
  . M M M M .   y 13
  . J J J J .   y 12   jaw (J) under it, 1 shorter: the mouth line
"""

from brutalvanilla.build import Box, Model, Part, mirror

SHOULDERS = (12, 10, 9)           # over the forelegs
WAIST = (12, 9, 9)                # only a little smaller (note 9): top 20, 1 under the shoulders; 1 in from the hips' sides
HIPS = (14, 11, 9)                # over the hind legs, the widest and highest
LEG = (6, 12, 6)                  # every leg; 1 of it inside the body
NECK = (8, 6, 4)                  # its end 1.9 inside the skull, so the head never separates (notes 2, 3, 7)
NECK_DROP = -15                   # the neck's rest angle: nose down
SKULL = (6, 7, 6)                 # 7 high, so the sloping neck (6.4 high across) ends inside it
MUZZLE = (4, 3, 4)
JAW = (4, 1, 3)
EYES = ((-3, 16), (2, 16))        # the eyes' texels on the skull's front (x of the texel's left edge, y)


def build(form=None):
    mob = Model("polar_bear")

    body = mob.add(Part("body", pivot=(0, 16, 0)))
    # Three boxes (note 6): shoulders and hips over the legs, a smaller waist between them.
    shoulders = body.add(Box("shoulders", SHOULDERS)).at((-6, 11, -13))
    waist = body.add(Box("waist", WAIST)).attach(shoulders, "back", align=["bottom"], inset=1)
    hips = body.add(Box("hips", HIPS)).attach(waist, "back", align=["bottom"], inset=1)

    head = body.add(Part("head", pivot=(0, 17, -11)))   # the neck's base, inside the shoulders
    neck = head.add(Part("neck", pivot=(0, 19, -12), rotation=(NECK_DROP, 0, 0)))
    neck.add(Box("neck", NECK)).at((-4, 13, -16))   # meets the skull's back at y 12.3..18.5, inside its 12..19; lowest corner 12.16 (notes 4, 5, 7)
    # The neck's lowered front end (z -15.9 after the turn) ends 1.9 inside the skull; 1 of its top shows (note 5).
    skull = head.add(Box("skull", SKULL)).at((-3, 12, -20))
    head.add(Box("muzzle", MUZZLE)).attach(skull, "front", align=["bottom"], offset={"top": 1})
    head.add(Box("jaw", JAW)).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 3})   # clear of the neck
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, hip, end in (("front_leg", shoulders, "front"), ("hind_leg", hips, "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        if end == "front":
            inward["right"] = 1   # flush with the hips's side, 1 out of the narrower shoulders: elbows out, 2 apart
        box = leg.add(Box(f"{name}_right", LEG)).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", (4, 3, 2))).attach(hips, "back", align=["top"], inset=1, offset={"bottom": 2})
    tail.pivot = tail_box.point("top", "front")

    fringe = Part("fringe_right")   # long belly fur between the legs
    fringe_plane = fringe.add(Box("fringe_right", (0, 2, 8))).attach(waist, "bottom", align=["right", "back"])
    fringe.pivot = fringe_plane.point("top")
    body.add(fringe)
    body.add(mirror(fringe))
    return mob
