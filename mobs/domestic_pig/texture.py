"""The domestic pig's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: pig_skin (7 shades, 0 dark mauve .. 6 light warm pink) for the skin, the snout, the ears and
the eyes; bear_fur (7 shades of brown) for the trotters' hooves (note 4: brown). Light from the top left; tops
lighter, bottoms and backs darker; calm bands from the light back to the darker belly, their borders moved
by smooth clumps; the face a touch lighter than the flanks round the rosier snout disc with its two dark
nostrils; the inner ears are darker; the tail's curl is painted on its box.

Coats, a texture of their own in every model: dark (boar_bristle, near-black skin and bristles, the
snout as dark), spotted (the pink skin with a few black patches from boar_bristle, drawn by hand, as an Old
Spots pig) and highland (the woolly coat: lynx_cream in short ringlets, with a dark boar_snout snout and
eyes, as a blonde woolly pig). Forms: the boar's tusks are boar_tusk ivory, darker at the lip; the
piglet has a two-row nose disc, small two-row inner ears and its eyes at the edges of its narrower
face. The rules scale the height terms by each model's own torso and legs.
"""

import numpy as np

from brutalvanilla.build import Box
from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("pig_skin")
HOOF = ramp("bear_fur")
DARK = ramp("boar_bristle")
WOOL = ramp("lynx_cream")
SNOUT_DARK = ramp("boar_snout")
TUSK = ramp("boar_tusk")
COATS = (None, "dark", "spotted", "highland")

# Skull front, from the model stage's grid: eyes at row 1 (y 11), columns 1 and 6.
EYE = """
    a0
"""
LID = {None: ("a2", SKIN), "dark": ("a2", DARK), "spotted": ("a2", SKIN), "highland": ("a0", WOOL)}   # the coat, darker
# Snout front, 4 x 3: the flat disc, two nostrils on the middle row.
NOSE = """
    a4 a4 a4 a4
    a1 a3 a3 a1
    a3 a3 a3 a3
"""
# Inner ear (front face of each ear, 2 x 3 above the skull): darker towards the opening at the bottom.
EAR = """
    a4 a4
    a3 a3
    a2 a3
"""
# The piglet's: a nose disc of two rows on its 4 x 2 snout, inner ears of 2 x 2.
NOSE_YOUNG = """
    a1 a3 a3 a1
    a3 a3 a3 a3
"""
EAR_YOUNG = """
    a4 a4
    a2 a3
"""
# The tail from its left side, the rump at the left: the curl, and the gaps in it two shades darker.
CURL = ("###",
        "#.#",
        "###")
CURL_YOUNG = ("##",
              ".#")
# The spotted coat's black patches, the front at the left: the flanks from the back down, the back from the
# left flank's edge to the right one's, and the right cheek. None low on the haunch, where the hind leg lies in sleep.
SPOTS = {
    "right": ("......###.....",
              "......####....",
              ".......###....",
              ".......##..#..",
              "..........###.",
              "..........##..",
              "..............",
              "..............",
              ".............."),
    "left": ("..##..........",
             ".####.........",
             ".#####....##..",
             "..###....####.",
             ".........###..",
             "..............",
             "....##........",
             "...###........",
             ".............."),
    "top": ("..##..........",
            "..###.........",
            "...##.........",
            "..............",
            "..........##..",
            ".........####.",
            ".........###..",
            "..............",
            "......##......",
            "......###....."),
    "cheek": (".....",
              "..##.",
              ".####",
              ".###.",
              "..#..",
              ".....",
              "....."),
}
SPOTS_YOUNG = {
    "right": ("...##..",
              "...##..",
              ".......",
              ".......",
              "......."),
    "left": (".##....",
             ".###...",
             "..#....",
             ".....#.",
             "......."),
    "top": (".##....",
            ".......",
            ".......",
            ".....#.",
            "....##.",
            "...#..."),
    "cheek": ("....",
              ".##.",
              ".###",
              "..#.",
              "...."),
}


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


SEED = 168     # of the clumps: chosen so that no patch of one colour grows large


def clumps(p, size=2.0, seed=None):
    """-1, 0 or 1 per texel: calm clumps of 2 to 6 texels with uneven edges, running on from box to box."""
    seed = SEED if seed is None else seed
    at = np.stack([p.x, p.y, p.z]) / size
    cell, best, tone = np.floor(at), np.full(len(p), np.inf), np.zeros(len(p))
    for step in np.ndindex(3, 3, 3):
        near = cell + np.array(step)[:, None] - 1
        place = near + np.stack([hash_noise(seed + axis, *near) for axis in range(3)])
        distance = ((at - place) ** 2).sum(axis=0)
        closer = distance < best
        best = np.where(closer, distance, best)
        tone = np.where(closer, np.floor(hash_noise(seed + 3, *near) * 3) - 1, tone)
    return tone


def clumped(rule, top=5):
    """The rule on whole steps, at most `top`, moved up or down a step in clumps."""
    return lambda p: np.clip(np.round(rule(p)), 1, top) + clumps(p)


def skin_rule(top=14, leg=6):
    """The skin everywhere: orientation, height, joints. top: the torso's top, leg: the legs'
    length (the sow's 14 and 6); the height terms scale with them."""
    def skin(p):
        legs, face = is_(p, "leg"), (p.cube == "skull") & (p.nz < -0.5)
        base = np.full(len(p), 4.1)
        base += (p.ny > 0.5) * 0.9                       # tops
        base -= (p.ny < -0.5) * 1.2                      # bottoms (the belly)
        base -= (p.nz > 0.5) * 0.5                       # backs
        base += ((p.y - leg) / (top - leg) - 0.5) * 1.3 * ~legs   # lighter along the back, darker to the belly
        base -= legs * (0.4 + (leg - p.y) / leg * 0.5)   # legs darken a little downwards
        base += face * 0.4
        base -= (p.joint < 1) & face                     # round the snout
        return base
    return skin


def ringlets(p):
    """Wool in short curls: locks a texel or two wide and 3 to 5 long at their own heights, each lit at its
    top and dark at its tip."""
    def lottery(*keys):
        value = np.full(len(p), 7, dtype=np.uint64)
        for key in keys:
            value = (value ^ np.broadcast_to(np.asarray(key), len(p)).astype(np.uint64)) * np.uint64(0x9E3779B97F4A7C15)
            value ^= value >> np.uint64(29)
        return (value >> np.uint64(12)) / 2.0 ** 52
    flat = np.abs(p.ny) > 0.5
    across = np.floor(np.where(np.abs(p.nx) > 0.5, p.z, p.x)) + 100
    down = np.floor(np.where(flat, -p.z, -p.y)) + 100
    side = flat * 1 + (p.nx > 0.5) * 2 + (p.nx < -0.5) * 3 + (p.nz > 0.5) * 4
    column = np.where(lottery(across // 2, side) < 0.7, across // 2 * 2, across)    # most are two texels wide
    length = 3 + np.floor(lottery(column, side, 5) * 3)
    along = down + np.floor(lottery(column, side, 9) * length)
    place = np.mod(along, length)
    return (lottery(column, along // length, side) - 0.5) * 1.2 + (place == 0) * 0.3 - (place == length - 1) * 0.6


def snout(p):
    return 3.4 + (p.ny > 0.5) - (p.ny < -0.5) - (p.joint < 1) * (np.abs(p.nx) > 0.5) * 0.6


def tail(p):
    return 3.5 + (p.fy == 0) * 0.5


def tusk(p):
    return np.where((p.ny > 0.5) | (p.fy == 0) & (np.abs(p.ny) < 0.5), 3, 2)     # ivory, darker at the lip


def drawn(rows, across, down):
    """Whether the map `rows` has a patch at the shares across and down it (0 to 1)."""
    grid = np.array([[c == "#" for c in row] for row in rows])
    pick = lambda share, n: np.clip(np.floor(share * n), 0, n - 1).astype(int)
    return grid[pick(down, len(rows)), pick(across, len(rows[0]))]


def spots_rule(boxes, maps):
    """The black patches of the spotted coat; boxes: the torso and the skull; maps: SPOTS or SPOTS_YOUNG."""
    def spots(p):
        out = np.zeros(len(p), dtype=bool)
        torso, skull = boxes
        share = lambda v, box, axis: (v - box.from_[axis]) / (box.to[axis] - box.from_[axis])
        on = is_(p, "torso")
        along = share(p.z, torso, 2)
        out |= on & (p.nx > 0.5) & drawn(maps["right"], along, 1 - share(p.y, torso, 1))
        out |= on & (p.nx < -0.5) & drawn(maps["left"], along, 1 - share(p.y, torso, 1))
        out |= on & (p.ny > 0.5) & drawn(maps["top"], along, share(p.x, torso, 0))
        out |= (p.cube == "skull") & (p.nx > 0.5) & drawn(maps["cheek"], share(p.z, skull, 2), 1 - share(p.y, skull, 1))
        return out
    return spots


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the
    eyes shut."""
    young = form == "young"
    sheet = Sheet(model.read())
    box = lambda part, name: next(c for c in model.part(part).children if isinstance(c, Box) and c.name == name)
    torso, skull = box("body", "torso"), box("head", "skull")
    skin = skin_rule(torso.to[1], model.part("hind_leg_left").pivot[1])
    spots = spots_rule((torso, skull), SPOTS_YOUNG if young else SPOTS)
    legs = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]

    coat_ramp = {"dark": DARK, "highland": WOOL}.get(coat, SKIN)
    face_ramp = SNOUT_DARK if coat == "highland" else coat_ramp
    if coat == "dark":
        sheet.shade(DARK, clumped(lambda p: skin(p) - 1.2))
        sheet.shade(DARK, break_up(lambda p: tail(p) - 1.0, shift=0.6), cubes="tail")
        sheet.shade(DARK, break_up(lambda p: snout(p) - 0.6, shift=0.4, speckle=0.0), cubes="snout")
    elif coat == "highland":
        sheet.shade(WOOL, lambda p: np.round(skin(p) - 1.7 - (p.ny > 0.5) + ringlets(p)) + clumps(p))
        sheet.shade(WOOL, break_up(lambda p: tail(p) - 1.5, shift=0.6), cubes="tail")
        sheet.shade(SNOUT_DARK, break_up(lambda p: snout(p) - 1.0, shift=0.4, speckle=0.0), cubes="snout")
    else:
        sheet.shade(SKIN, clumped(skin))
        sheet.shade(SKIN, break_up(tail, shift=0.6), cubes="tail")
        sheet.shade(SKIN, break_up(snout, shift=0.4, speckle=0.0), cubes="snout")
        if coat == "spotted":
            sheet.shade(DARK, clumped(lambda p: skin(p) - 2.0), where=spots)
    # The hooves: the lowest row of each leg, brown horn; smooth, so only the front a shade lighter.
    sheet.shade(HOOF, lambda p: np.where(p.y < 1, 2 + (p.nz < -0.5), np.nan), cubes=legs)
    if form == "male":
        sheet.shade(TUSK, tusk, cubes=["tusk_right", "tusk_left"])
    sheet.feature("snout", "north", NOSE_YOUNG if young else NOSE, {"a": face_ramp})
    # the eyes one column in from the edges of the sow's face; at the edges of the piglet's, 6 wide
    eye, eye_ramp = LID[coat] if blink else (EYE, face_ramp)
    sheet.feature("skull", "north", eye, {"a": eye_ramp}, at=(0 if young else 1, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR_YOUNG if young else EAR, {"a": coat_ramp}, mirror=True)
    curl = CURL_YOUNG if young else CURL
    side = lambda p: (np.where(p.face == "west", p.fx, p.fw - 1 - p.fx) + 0.5) / p.fw
    sheet.shade(coat_ramp, {"dark": 0, "highland": 1}.get(coat, 1), cubes="tail", faces=["east", "west"],
                where=lambda p: ~drawn(curl, side(p), (p.fy + 0.5) / p.fh))
    sheet.match_flush()                 # legs' top rows lie against the body: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
