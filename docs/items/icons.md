# Drawing an icon

An item's sprite is drawn by `items/<id>/icon.py`, texel by texel. A
texel does not name a colour: it names a **role**, a material of the
item such as its handle or its blade, and a **step** of that role's
ramp, 0 the darkest. The card's `[roles]` gives each role its ramp, and
a member of a family swaps ramps, so one drawing gives every member
([the card](layout.md#the-item-card-itemtoml)). This guide holds for
items only.

```python
from brutalvanilla.sprite import Sprite

LEGEND = {"h": ("handle", 0), "H": ("handle", 2), "b": ("blade", 1), "B": ("blade", 3)}

ICON = """
................
................
.............bB.
............bBb.
...........bBb..
..........bBb...
.........bBb....
........bBb.....
.......bBb......
......hbb.......
.....hHh........
....hHh.........
...hHh..........
..hHh...........
..hh............
................
"""


def build():
    return Sprite().rows(ICON, LEGEND)
```

- `Sprite().rows(drawing, legend)` takes the whole sprite as text: 16
  lines of 16 characters, the first line the top row. `.` is empty; any
  other character is looked up in the legend, `{character: (role,
  step)}`.
- `put(x, y, role, step)` sets one texel, `x` from the left and `y` from
  the top, both 0 to 15. Use it for what a rule places (a seeded
  speckle, a row of rivets).
- `build()` returns the `Sprite`.

`python tools/assets.py build <id>` runs the script and writes each
member's sprite, its game files and `preview/icons.png`
([the folder](layout.md#an-item-folder)). It refuses a role the card
does not have and a step past the end of the role's ramp.

**A member's ramp of another length.** Steps count in the ramps of
`[roles]`. A member whose ramp for a role is longer or shorter gets the
step at the same place between darkest and lightest: step 3 of 4 is the
lightest of any ramp.
