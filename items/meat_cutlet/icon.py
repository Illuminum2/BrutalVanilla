"""Fish cutlet: a steak cut across a large fish, seen from the cut face.

Two lobes of flesh around the backbone ring, the belly flaps open at the
bottom, a rim of skin all round. Cooked swaps the flesh ramp.
"""

from brutalvanilla.sprite import Sprite

LEGEND = {
    "j": ("skin", 1),
    "k": ("skin", 2),
    "K": ("skin", 4),
    "0": ("flesh", 0),
    "1": ("flesh", 1),
    "2": ("flesh", 2),
    "3": ("flesh", 3),
    "4": ("flesh", 4),
    "o": ("bone", 0),
    "b": ("bone", 1),
    "B": ("bone", 4),
}

ICON = """
................
................
.....KKKKkk.....
...KK433332kk...
..K4433bb3322k..
.K4433bBBb3221k.
.K4232boob3211k.
.K3232bbbb2111j.
.K33210..02111j.
.K32210..01110j.
..k2210..0110j..
...k21j..j10j...
....kjj..jjj....
................
................
................
"""


def build():
    return Sprite().rows(ICON, LEGEND)
