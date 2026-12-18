"""Fir needles: diagonal needle sprays with small gaps, every texel by a fixed rule and a seeded pattern
(texel_noise). Not tinted: the colours are the needles' own. Light from the top left."""
from brutalvanilla.sprite import Sprite
from brutalvanilla.texture import texel_noise

SIZE = 16


def needles() -> Sprite:
    leaves = Sprite()
    for y in range(SIZE):
        for x in range(SIZE):
            clump = texel_noise(1, x // 3, y // 3)
            if texel_noise(2, x, y) < (0.22 if clump < 0.3 else 0.06):
                continue                                    # a gap: the sky through the spray
            step = 2 if clump < 0.5 else 3
            if (x + y) % 4 == 0:
                step -= 1                                   # the shadow between two needles, running diagonally
            elif (x - y) % 5 == 0 and texel_noise(3, x, y) > 0.4:
                step += 1                                   # a lit needle across them
            if x + y < 12 and texel_noise(4, x, y) > 0.6:
                step += 1                                   # light from the top left
            if texel_noise(5, x, y) > 0.95:
                step = 0                                    # a deep hole in the spray
            leaves.put(x, y, "needles", max(0, min(5, step)))
    return leaves


def build():
    return {"all": needles()}
