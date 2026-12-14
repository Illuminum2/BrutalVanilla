"""The contact sheets of items: sprites enlarged and laid out as a grid by two axes (items.grid), each with its
caption (the member's id, its value on each axis, its ramp per role drawn as swatches), and the vanilla
neighbours as named placeholders. Text is the built-in pixel font, so a sheet is the same on every system."""
import numpy as np
from PIL import Image

from . import font, sprite

SCALE = 8                      # pixels per texel of a sprite
TEXT = 2                       # pixels per pixel of the font
LINE = 7 * TEXT                # a line of text with its spacing
SWATCH = 5 * TEXT              # the side of one colour of a ramp
PAD = 8                        # between blocks, and around the sheet
PANEL = (198, 198, 198)        # the inventory's grey around the slots
SLOT = (139, 139, 139)         # an inventory slot's grey, under a sprite
INK = (34, 34, 34)
FAINT = (96, 96, 96)           # labels of rows, columns and axes
NEIGHBOURS = "vanilla"         # the row of the neighbours: vanilla's sprites are never in the repository


class Block:
    """One sprite or placeholder with its caption lines, each (colours, text): swatches before the text."""

    def __init__(self, image, lines: list, mark: str = ""):
        self.image, self.lines, self.mark = image, lines, mark
        self.width = max([sprite.SIZE * SCALE] + [_line_width(*line) for line in lines])
        self.height = sprite.SIZE * SCALE + PAD // 2 + LINE * len(lines)

    def draw(self, out: np.ndarray, x: int, y: int) -> None:
        side = sprite.SIZE * SCALE
        out[y:y + side, x:x + side] = SLOT
        if self.image is not None:
            on_slot = Image.new("RGBA", self.image.size, SLOT + (255,))
            on_slot.alpha_composite(self.image.convert("RGBA"))
            out[y:y + side, x:x + side] = np.array(on_slot.convert("RGB").resize((side, side), Image.NEAREST))
        if self.mark:
            font.draw_text(out, x + (side - font.text_width(self.mark, TEXT)) // 2, y + side // 2 - 5 * TEXT // 2,
                           self.mark, PANEL, TEXT)
        for n, (colours, text) in enumerate(self.lines):
            _draw_line(out, x, y + side + PAD // 2 + n * LINE, colours, text)


def _line_width(colours: list, text: str) -> int:
    swatches = len(colours) * SWATCH + (TEXT * 2 if colours and text else 0)
    return swatches + font.text_width(text, TEXT)


def _draw_line(out: np.ndarray, x: int, y: int, colours: list, text: str, ink=INK) -> None:
    for colour in colours:
        out[y:y + SWATCH, x:x + SWATCH] = [int(colour[i:i + 2], 16) for i in (0, 2, 4)]
        x += SWATCH
    font.draw_text(out, x + (TEXT * 2 if colours else 0), y, text, ink, TEXT)


def caption_lines(member: str, caption: dict) -> list:
    """The member's id, a line per axis ("source: bison") and a line per role: its ramp's swatches and
    "flesh: meat_bison_raw"."""
    return ([([], member)] + [([], f"{axis}: {value}") for axis, value in caption["values"].items()]
            + [(ramp["colours"], f"{ramp['role']}: {ramp['ramp']}") for ramp in caption["ramps"]])


def grid_sheet(grid: dict, images: dict, captions: dict, neighbours: list = (), title: str = "") -> Image.Image:
    """The members of a grid (items.grid) at their places, the down axis's values left of the rows and the
    across axis's above the columns, the axes named in the corner; a cell's members side by side, an empty
    cell blank; a member not built yet an empty slot. Below, the neighbours as placeholder slots named after
    them, with the swatches of their ramp of the same name (the anchor of a vanilla meat)."""
    blocks = [[[Block(images.get(m), caption_lines(m, captions[m]), "" if m in images else "not built") for m in cell]
               for cell in row] for row in grid["cells"]]
    cell_width = lambda cell: sum(b.width for b in cell) + PAD * max(0, len(cell) - 1)
    label = lambda value: "" if value is None else str(value)
    corner = " / ".join(axis for axis in (grid["down"], grid["across"]) if axis)
    strip = [Block(None, [([], n["id"]), (n["colours"], "anchor ramp" if n["colours"] else "no ramp")], "vanilla")
             for n in neighbours]
    names = [label(v) for v in grid["rows"]] + [corner] + ([NEIGHBOURS] if strip else [])
    left = max(font.text_width(name, TEXT) for name in names) + 2 * PAD
    widths = [max([cell_width(row[c]) for row in blocks] + [font.text_width(label(grid["columns"][c]), TEXT)])
              for c in range(len(grid["columns"]))]
    heights = [max([max([b.height for b in cell], default=0) for cell in row] + [LINE]) for row in blocks]
    top = PAD + (LINE + PAD if title else 0)
    head = LINE + PAD if grid["across"] or corner else 0
    width = max(left + sum(widths) + PAD * len(widths), left + sum(b.width + PAD for b in strip)) + PAD
    height = top + head + sum(h + PAD for h in heights) + (max(b.height for b in strip) + PAD if strip else 0) + PAD
    out = np.zeros((height, width, 3), dtype=np.uint8)
    out[:] = PANEL
    if title:
        font.draw_text(out, PAD, PAD, title, INK, TEXT)
    font.draw_text(out, PAD, top, corner, FAINT, TEXT)
    x = PAD + left
    for c, column in enumerate(grid["columns"]):
        font.draw_text(out, x, top, label(column), FAINT, TEXT)
        x += widths[c] + PAD
    y = top + head
    for r, row in enumerate(blocks):
        font.draw_text(out, PAD, y, label(grid["rows"][r]), FAINT, TEXT)
        x = PAD + left
        for c, cell in enumerate(row):
            at = x
            for block in cell:
                block.draw(out, at, y)
                at += block.width + PAD
            x += widths[c] + PAD
        y += heights[r] + PAD
    if strip:
        font.draw_text(out, PAD, y, NEIGHBOURS, FAINT, TEXT)
        x = PAD + left
        for block in strip:
            block.draw(out, x, y)
            x += block.width + PAD
    return Image.fromarray(out)


def stack(sheets: list) -> Image.Image:
    """Sheets one under the other, on the panel grey."""
    out = Image.new("RGB", (max(s.width for s in sheets), sum(s.height for s in sheets)), PANEL)
    y = 0
    for s in sheets:
        out.paste(s, (0, y))
        y += s.height
    return out
