"""Fir log: the side is bark in vertical plates split by dark furrows, the end is growth rings in a rim of
bark. Every texel follows a fixed rule and a seeded pattern (texel_noise), so a build gives the same textures.
Light from the top left: a plate's left column a step lighter, its right column a step darker."""
from brutalvanilla.sprite import Sprite
from brutalvanilla.texture import texel_noise

SIZE = 16
FURROWS = (0, 4, 7, 11, 13)          # the furrow columns; the plates between them are 2 to 3 texels wide


def side() -> Sprite:
    bark = Sprite()
    for y in range(SIZE):
        # a furrow wanders a texel to the right over four rows now and then
        furrows = {(x + (texel_noise(1, x, y // 4) > 0.75)) % SIZE for x in FURROWS}
        for x in range(SIZE):
            if x in furrows:
                n = texel_noise(2, x, y)
                bark.put(x, y, "bark", 0 if n < 0.25 else 2 if n > 0.85 else 1)
                continue
            step = 3
            if (x - 1) % SIZE in furrows:
                step = 4                                    # the lit edge of the plate
            elif (x + 1) % SIZE in furrows:
                step = 2                                    # its shadow edge
            clump = texel_noise(3, x // 2, y // 3)
            step += -1 if clump < 0.2 else 1 if clump > 0.85 else 0
            if texel_noise(4, x, y) > 0.94:
                step += 1                                   # a single lighter fleck
            if texel_noise(5, x // 3, y) < 0.07:
                step = 1                                    # a short crack across the plate
            bark.put(x, y, "bark", max(1, min(5, step)))
    return bark


def end() -> Sprite:
    rings = Sprite()
    for y in range(SIZE):
        for x in range(SIZE):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            if max(dx, dy) > 6.5:
                n = texel_noise(6, x, y)
                rings.put(x, y, "bark", 2 if n < 0.6 else 3 if n < 0.9 else 1)     # the rim: bark seen end-on
                continue
            r = 0.6 * max(dx, dy) + 0.4 * (dx * dx + dy * dy) ** 0.5       # squarish rings, as vanilla's
            step = 2 if int(r + 0.3 * texel_noise(7, x, y)) % 2 else 3        # latewood and earlywood
            if r < 1.2:
                step = 2                                    # the pith
            if x + y < 14 and texel_noise(8, x, y) > 0.7:
                step += 1                                   # light from the top left
            if texel_noise(9, x, y) > 0.95:
                step -= 1
            rings.put(x, y, "wood", max(0, min(5, step)))
    return rings


def build():
    return {"side": side(), "end": end()}
