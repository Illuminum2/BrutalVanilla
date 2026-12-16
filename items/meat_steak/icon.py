"""Steak: a long slab lying from the lower left to the upper right, as vanilla's meats lie, the
cut face towards the viewer, light from the top left, a dark rim. A pale fat band runs along the
upper left edge; no marbling dots. Cooked members lose the wet
highlight; the lean animals (moose, red deer, ostrich) have their fat painted over with flesh."""
from brutalvanilla.sprite import Sprite

LEGEND = {
    "o": ("flesh", 0), "a": ("flesh", 1), "b": ("flesh", 2), "c": ("flesh", 3), "d": ("flesh", 4),
    "i": ("fat", 3), "j": ("fat", 4),
}

ICON = """
................
................
...........ooo..
.........oojiio.
.......oojicbbao
.....oojicdcbbao
...oojicdccbcbao
..ojicdcccbbbbao
.ojicccbcbbbbao.
.oiccccbbbbbao..
.ocdcbbbbbaao...
.obcbbbbaaoo....
.oabbaaaoo......
..oaaooo........
...ooo..........
................
"""


def only(chars, into):
    """An overlay from the drawing: the given texels turned into others, the rest left alone."""
    table = {ord(ch): "." for ch in set(ICON) - set(chars) - {"\n"}}
    table.update({ord(a): b for a, b in zip(chars, into)})
    return Sprite().rows(ICON.translate(table), LEGEND)


def build():
    sprite = Sprite().rows(ICON, LEGEND).overlay("cooked", only("d", "c"))  # no wet highlight
    for lean in ("moose", "red_deer", "common_ostrich"):
        sprite = sprite.overlay(lean, only("ji", "dc"))
    return sprite
