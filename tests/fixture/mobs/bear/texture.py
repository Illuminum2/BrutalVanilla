"""The bear's texture, painted by fixed rules on the built model; build.py calls paint(model).

Fur is the bear_fur ramp (0 darkest .. 6 lightest). Side faces are mid fur (3), their top
rows lighter with a few highlights at the top left (light from the top left); fur darkens
towards the belly and, on the legs, under the belly and towards the paws, by height in the
world so neighbouring boxes line up. Tops are light, bottoms dark, soles dark brown. Short
fur strokes break up the flat areas, and each box's right side mirrors its left. Then the
face, ears, claws and tail tip are placed by hand. The noise is seeded: reruns are identical.
"""
import numpy as np

from brutalvanilla.texture import Sheet, ramp, strokes, texel_noise

FUR, MUZZLE, DARK = ramp("bear_fur"), ramp("bear_muzzle"), ramp("panda_brown")
FACES = ("north", "east", "south", "west", "up", "down")   # a face's number in the noise keys
# Noise seed per box: the box order of the approved texture (6 and 7 were eyelids, now gone).
SEED = {name: i for i, name in enumerate(["chest", "rump", "skull", "snout", "ear_right", "ear_left", "", "",
                                          "tail", "front_leg_right", "front_leg_left", "hind_leg_right",
                                          "hind_leg_left"])}
EYES = [(1, 2), (6, 2)]                     # on the skull's front; column 0 is the bear's right
EAR = [[5, 5, 5], [4, 1, 4], [3, 1, 3]]     # the ear's front: light rim, dark inside


def grid(w: int, h: int, rule) -> np.ndarray:
    return np.array([[rule(x, y) for x in range(w)] for y in range(h)])


def side(seed: int, face: int, x: int, row: int, width: int, top: float, leg: bool) -> int:
    """Shade of a side texel; `top` is the box's top in the world, rows count down from it."""
    y, n, shade = top - row - 0.5, texel_noise(seed, face, x, row), 3
    if leg:
        shade = 2 if y >= 9 or (y >= 8 and n < 0.35) else 3        # in the shadow of the belly
        return 1 if y < 1 else 2 if y < 3 or (y < 4 and n < 0.35) else shade
    if row < 2 or (row == 2 and n < 0.3):
        shade = 5 if x < width / 3 and row == 0 and n < 0.45 else 4
    return 2 if y < 12.5 or (y < 13.5 and n < 0.35) else shade


def fur(sheet: Sheet, box: str) -> None:
    seed, top, leg, grids = SEED[box], sheet.cube(box).to[1], "leg" in box, {}
    for f, face in enumerate(FACES):
        u0, v0, u1, v1 = sheet.faces(box)[face]
        w, h = u1 - u0, v1 - v0
        if face == "down":
            grids[face] = grid(w, h, lambda x, y: 1 if texel_noise(seed, 9, x, y) < 0.12 else 2)
            continue
        if face == "up":
            g = grid(w, h, lambda x, y: 5 if texel_noise(seed, 7, x, y) < (0.06 if x < w / 2 else 0.02) else 4)
        else:
            g = grid(w, h, lambda x, y: side(seed, f, x, y, w, top, leg))
        strokes(g, (seed, f), light=4, lo=1, hi=5)
        if face == "up":                    # a few single dark dots on the back
            g[(g == 4) & grid(w, h, lambda x, y: texel_noise(seed, 15, x, y) < 0.03)] = 3
        grids[face] = g
    grids["east"] = grids["west"][:, ::-1]
    for face, g in grids.items():
        sheet.paint(box, face, g, FUR)
    if leg:
        sheet.paint(box, "down", np.ones_like(grids["down"]), DARK)


def paint(model) -> None:
    """Paint the bear on the built model and embed it as `bear` and `bear_blink`."""
    sheet = Sheet(model.read())
    for box in SEED:
        if box and box != "snout":
            fur(sheet, box)
    for face in FACES:                      # the snout: muzzle, lighter on top, darker below
        u0, v0, u1, v1 = sheet.faces("snout")[face]
        rows = {"up": [2] * 4, "down": [0] * 4}.get(face, [2, 1, 0])
        sheet.paint("snout", face, np.repeat([[r] for r in rows], u1 - u0, axis=1), MUZZLE)
    for x, y, colour in [(1, 0, DARK[0]), (2, 0, DARK[0]), (1, 1, DARK[1]), (2, 1, DARK[1])]:
        sheet.pixel("snout", "north", x, y, colour)               # the nose, the mouth line below it
    for x in range(4):
        sheet.pixel("snout", "up", x, 0, FUR[4])                   # the bridge blends into the head
    for x in (1, 2):
        sheet.pixel("snout", "up", x, 3, DARK[1])                  # the nose wraps over the edge
    for x, y in [(1, 1), (2, 1), (5, 1), (6, 1)]:
        sheet.pixel("skull", "north", x, y, FUR[2])                # brow shadow above each eye
    for ear in ("ear_right", "ear_left"):
        sheet.paint(ear, "north", EAR, FUR)
    for leg in ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"):
        for x, shade in enumerate([2, 3, 3, 2]):
            sheet.pixel(leg, "north", x, 10, MUZZLE[shade])         # pale claws
    for x in (0, 1):
        sheet.pixel("tail", "south", x, 0, FUR[5])                  # lighter tail tip
    for x, y in EYES:
        sheet.pixel("skull", "north", x, y, DARK[0])
    model.add_texture("bear", sheet.image)
    for x, y in EYES:                       # the blink: the eyes closed, a shade-dark lid
        sheet.pixel("skull", "north", x, y, FUR[2])
    model.add_texture("bear_blink", sheet.image)
