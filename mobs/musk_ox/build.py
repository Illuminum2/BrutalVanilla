"""The musk ox: the main model, the bull.

Size: card 2.2 x 1.3 x 0.9 blocks -> about 35 long, 21 high, 14 wide texels (without horns).
Real bulls are 200-250 cm long and 1.1-1.5 m at the withers (Wikipedia); against the bison
(3 m -> 42 texels, 1.88 m -> 29) the card fits: 21 / 29 = 0.72 against 1.35 / 1.88 = 0.72.

Part list (texels, w x h x l):
  body              chest 14x14x14 (the shoulders, 2 higher than the rump), rump 14x12x13
    head            skull 8x8x7, muzzle 6x5x3, boss 12x2x3 across the skull's top,
                    horn 2x5x2 down each cheek + tip 1x3x1 hooking out and up
      beard         plane 6x4 hanging under the skull: the throat hair
    skirt_right/left  planes 0x4x26 hanging from the body's lower side edges, flared out 10 degrees
    front_leg_right/left  4x9x4 each
    hind_leg_right/left   4x10x4 each
  15 boxes. No tail and no ears: both are hidden in the coat (behaviour.md).

Proportion sheet (against the body length 26 = chest 14 + rump 13 - 1 overlap):
  head 10 long (skull + muzzle) = 0.38; cow 6/18 = 0.33, bison 11/30 = 0.37
  leg 7 visible under the body = 0.27, 3 of it below the skirt; bison 11/30 = 0.37, cow 0.67:
    short legs, mostly hidden in hair
  shoulder top 21, rump top 19: a low hump; bison 29 against 23
  head top 19 (the boss), below the shoulders; the muzzle's bottom 9, at the chest's lower third
  closest mobs: bison (23 boxes, legs 6x6 and 4x6, head/body 0.37), wild boar (14 boxes, 0.47)

Signature features: the hair skirt nearly to the ground, the broad boss with the horns sweeping
down the cheeks and hooking up, the boxy body with a low shoulder hump on short pale legs.

Face (front of the skull, 8 wide x 8 high, top row first; B boss above, E eye, M muzzle, h horn beside):
  B B B B B B B B B B B B   y 18   the boss, 12 wide (x -6..6), y 17..19, over the skull's back 3
  h . . . . . . . . h       y 16   horns at x -6..-4 and 4..6 beside the skull, y 12..17, behind the face
    E . . . . . . E         y 14   eyes at x -4 and 3 (columns 0 and 7), the skull's front corners
    . M M M M M M .         y 13   muzzle 6 wide, rows y 9..13, 3 long; nostrils on its front at y 12
    . M M M M M M .         ...
    . M M M M M M .         y 9
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


# The bull (texels, w x h x l). belly: the body's underside; front: the chest's front face;
# head_up, skull_up: the head's pivot and the skull's underside above the belly.
BULL = dict(pivot=(0, 13, -1), chest=(14, 14, 14), rump=(14, 12, 13), belly=7, front=-14, head_up=7, skull_up=2,
            skull=(8, 8, 7), muzzle=(6, 5, 3), boss=(12, 2, 3), horn=(2, 5, 2), horn_tip=(1, 3, 1),
            fore=(4, 9, 4), hind=(4, 10, 4), beard=(6, 4), skirt=4, skirt_flare=10)


def leg(name, size, hip, end):
    part = Part(name)
    inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end and side
    box = part.add(Box(name, size)).attach(hip, "bottom", align=["right", end], inset=size[1] - 7,
                                           offset={**inward, "left": 1})
    part.pivot = box.point("top")
    return part


def build(form=None):
    mob = Model("musk_ox")
    size = BULL
    (chest_w, chest_h, chest_l), (rump_w, rump_h, rump_l) = size["chest"], size["rump"]
    (skull_w, skull_h, skull_l), belly, front = size["skull"], size["belly"], size["front"]

    body = mob.add(Part("body", pivot=size["pivot"]))
    chest = body.add(Box("chest", size["chest"])).at((-chest_w // 2, belly, front))
    rump = body.add(Box("rump", size["rump"])).at((-rump_w // 2, belly, front - 1 + chest_l))

    # the head hangs low from the chest's front, its pivot a texel inside it
    head = body.add(Part("head", pivot=(0, belly + size["head_up"], front + 1)))
    skull = head.add(Box("skull", size["skull"])).at((-skull_w // 2, belly + size["skull_up"], front + 1 - skull_l))
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    boss = head.add(Box("boss", size["boss"])).attach(skull, "top", align=["back"], inset=1)
    horn_w, horn_h, horn_l = size["horn"]
    for side, sign in (("right", 1), ("left", -1)):
        # down the cheek from under the boss's end, then the tip hooks out and up beside its lower end
        x = skull_w // 2 if sign > 0 else -skull_w // 2 - horn_w
        horn = head.add(Box(f"horn_{side}", size["horn"])).at((x, boss.from_[1] - horn_h, boss.from_[2]))
        tip_x = horn.to[0] if sign > 0 else horn.from_[0] - 1
        head.add(Box(f"horn_tip_{side}", size["horn_tip"])).at((tip_x, horn.from_[1] - 1, horn.from_[2]))
    beard_w, beard_h = size["beard"]
    beard = head.add(Part("beard"))
    plane = beard.add(Box("beard", (beard_w, beard_h, 0))).attach(skull, "bottom", align=["back"], offset={"front": 2})
    beard.pivot = plane.point("top")

    # the hair skirt: a plane along each lower side edge of the body, flared out a little
    length = chest_l + rump_l - 1
    skirt = body.add(Part("skirt_right", rotation=(0, 0, size["skirt_flare"])))
    plane = skirt.add(Box("skirt_right", (0, size["skirt"], length))).at((chest_w // 2, belly - size["skirt"], front))
    skirt.pivot = plane.point("top")
    body.add(mirror(skirt))

    for name, hip, end, leg_size in (("front_leg", chest, "front", size["fore"]), ("hind_leg", rump, "back", size["hind"])):
        right = body.add(leg(f"{name}_right", leg_size, hip, end))
        body.add(mirror(right))

    mob.add_texture("musk_ox", texture.paint(mob))
    mob.add_texture("musk_ox_blink", texture.paint(mob, blink=True))
    return mob
