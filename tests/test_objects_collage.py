"""The objects collage against the fake library process (tests/fixture/objects/fake_library.py)."""
import io
import sys
import tempfile
import unittest
from pathlib import Path

from PIL import Image

from helpers import ROOT
import objects_collage

FIXTURE = ROOT / "tests" / "fixture" / "objects"
FAKE = f'"{sys.executable}" "{FIXTURE / "fake_library.py"}"'


def run(definition, *extra) -> bytes:
    with tempfile.TemporaryDirectory() as tmp:
        out = Path(tmp) / "collage.png"
        objects_collage.main([definition, "--java-cmd", FAKE, "--definitions", str(FIXTURE / "definitions"),
                              "--out", str(out), *extra])
        return out.read_bytes()


def drawn(image: Image.Image, box) -> int:
    """How many pixels in the box differ from the background."""
    crop = image.crop(box).convert("RGB")
    return sum(1 for p in crop.getdata() if p != objects_collage.BACKGROUND)


class CollageTests(unittest.TestCase):
    def test_tree_grid_has_every_cell_drawn(self):
        image = Image.open(io.BytesIO(run("aoa:fir", "--ages", "0.25,0.65,1.0", "--seeds", "2")))
        self.assertLessEqual(image.width, objects_collage.MAX_WIDTH)
        self.assertGreater(image.height, image.width / 3)
        cell = (image.width - objects_collage.LABEL_COLUMN - objects_collage.PAD) / 3
        rows = (image.height - 64) / 2
        for c in range(3):
            for r in range(2):
                left = objects_collage.LABEL_COLUMN + c * cell
                box = (round(left), round(64 + r * rows), round(left + cell), round(64 + (r + 1) * rows))
                self.assertGreater(drawn(image, box), 500, f"cell {c}, {r} is blank")

    def test_boulder_takes_one_row_of_seeds(self):
        image = Image.open(io.BytesIO(run("aoa:mixed_boulder", "--seeds", "4")))
        self.assertGreater(image.width, image.height)

    def test_same_inputs_give_the_same_bytes(self):
        self.assertEqual(run("aoa:fir", "--seeds", "1"), run("aoa:fir", "--seeds", "1"))

    def test_unknown_role_has_a_stable_colour(self):
        roles, _ = objects_collage.role_palette()
        self.assertEqual(roles["foliage"], (0x3f, 0x6b, 0x3a))
        self.assertEqual(objects_collage.role_colour("rotten_wood", roles),
                         objects_collage.role_colour("rotten_wood", roles))
        self.assertNotEqual(objects_collage.role_colour("rotten_wood", roles),
                            objects_collage.role_colour("exposed_wood", roles))


if __name__ == "__main__":
    unittest.main()
