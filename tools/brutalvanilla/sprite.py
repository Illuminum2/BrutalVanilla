"""The icon builder: an item's sprite as texels that each name a role and a step of that role's ramp.

A role is a material of the item (the head, the handle); the card says which ramp each role takes, and a
member of a family swaps ramps, so one drawing gives every member (docs/items/icons.md).
"""
import numpy as np
from PIL import Image

SIZE = 16
EMPTY = "."


class SpriteError(ValueError):
    pass


class Sprite:
    def __init__(self):
        self.cells = {}     # (x, y) -> (role, step); x from the left, y from the top

    def put(self, x: int, y: int, role: str, step: int) -> "Sprite":
        """One texel: the step (0 darkest) of the role's ramp."""
        if not (isinstance(x, int) and isinstance(y, int) and 0 <= x < SIZE and 0 <= y < SIZE):
            raise SpriteError(f"put({x}, {y}): outside the {SIZE}x{SIZE} sprite")
        if not (isinstance(step, int) and step >= 0):
            raise SpriteError(f"put({x}, {y}): step {step!r} is not a whole number from 0")
        self.cells[(x, y)] = (role, step)
        return self

    def rows(self, drawing: str, legend: dict) -> "Sprite":
        """The whole sprite as text, a line per row and a character per texel: `.` is empty, any
        other character is looked up in the legend, {character: (role, step)}."""
        lines = [line.strip() for line in drawing.strip().splitlines()]
        if len(lines) != SIZE or any(len(line) != SIZE for line in lines):
            raise SpriteError(f"rows(): the drawing must be {SIZE} lines of {SIZE} characters; it has "
                              + ", ".join(str(len(line)) for line in lines) + " characters in its lines")
        for y, line in enumerate(lines):
            for x, char in enumerate(line):
                if char == EMPTY:
                    continue
                if char not in legend:
                    raise SpriteError(f"rows(): '{char}' in row {y} is not in the legend")
                self.put(x, y, *legend[char])
        return self

    def roles(self) -> dict:
        """Each role with the highest step drawn in it."""
        highest = {}
        for role, step in self.cells.values():
            highest[role] = max(step, highest.get(role, 0))
        return highest

    def render(self, ramps: dict, drawn_in: dict = None) -> Image.Image:
        """The sprite in colour: ramps is {role: colours, dark to light}. A member whose ramp is
        longer or shorter than the one the sprite was drawn in (`drawn_in`, {role: its length})
        gets the step at the same place between darkest and lightest."""
        pixels = np.zeros((SIZE, SIZE, 4), dtype=np.uint8)
        for (x, y), (role, step) in self.cells.items():
            ramp = ramps[role]
            drawn = (drawn_in or {}).get(role, len(ramp))
            if drawn != len(ramp) and drawn > 1:
                step = round(step / (drawn - 1) * (len(ramp) - 1))
            pixels[y, x] = (*ramp[step], 255)
        return Image.fromarray(pixels)
