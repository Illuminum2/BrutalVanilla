"""Fish fillet: one side of a large fish, flesh side up.

A long slab tapering from the blunt cut end at the upper right to the
tip at the lower left, flake lines across it, a strip of skin along the
lower edge. Cooked swaps the flesh ramp.
"""

from brutalvanilla.sprite import Sprite

LEGEND = {
    "j": ("skin", 1),
    "k": ("skin", 3),
    "0": ("flesh", 0),
    "2": ("flesh", 2),
    "3": ("flesh", 3),
    "4": ("flesh", 4),
}

ICON = """
................
................
..........00....
.........0440...
........042330..
......0443323kj.
.....04432332kj.
.....0423323kj..
....0433233kj...
....042332kj....
...043323kj.....
..042333kj......
..0432kj........
.043kj..........
0kj.............
................
"""


def build():
    return Sprite().rows(ICON, LEGEND)
