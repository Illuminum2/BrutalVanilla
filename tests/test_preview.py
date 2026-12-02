import hashlib
import io
import unittest

import numpy as np
from helpers import BEAR, BearCopy

from brutalvanilla import bbmodel, cli, render


def png_bytes(image):
    buffer = io.BytesIO()
    image.save(buffer, format="PNG")
    return buffer.getvalue()


class Deterministic(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)

    def test_turnaround_twice_is_identical(self):
        a = png_bytes(render.turnaround(self.model, "bear"))
        b = png_bytes(render.turnaround(bbmodel.load(BEAR), "bear"))
        self.assertEqual(hashlib.sha256(a).hexdigest(), hashlib.sha256(b).hexdigest())

    def test_strip_twice_is_identical(self):
        walk = next(a for a in self.model.animations if a.name.endswith("walk"))
        a = np.array(render.animation_strip(self.model, "bear", walk, 4))
        b = np.array(render.animation_strip(self.model, "bear", walk, 4))
        np.testing.assert_array_equal(a, b)

    def test_preview_does_not_rewrite_unchanged_files(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        args = ["--root", str(bear.root), "preview", "bear"]
        cli.main(args)
        path = bear.folder / "preview" / "turnaround.png"
        before = path.stat().st_mtime_ns, path.read_bytes()
        cli.main(args)
        self.assertEqual((path.stat().st_mtime_ns, path.read_bytes()), before)


class Content(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)

    def test_textured_front_shows_texture_colours(self):
        canvas_colours = set(map(tuple, np.array(render.turnaround(self.model, "bear")).reshape(-1, 3)))
        texture = np.array(self.model.textures[0].image())[..., :3].reshape(-1, 3)
        # The front faces are lit at 0.4 + 0.6 * 0.566; at least some texel colours show shaded that way.
        s = render.shade(np.array([0.0, 0.0, -1.0]))
        shaded = {tuple(np.floor(c * s + 0.5).astype(int)) for c in texture}
        self.assertTrue(canvas_colours & shaded)

    def test_untextured_is_grey(self):
        self.model.textures, textures = [], self.model.textures
        try:
            image = np.array(render.turnaround(self.model, "bear"))
        finally:
            self.model.textures = textures
        top = tuple(int(c) for c in render.UNTEXTURED)            # up faces are lit fully
        self.assertTrue((image.reshape(-1, 3) == top).all(axis=1).any())

    def test_strip_has_one_cell_per_frame(self):
        rear = next(a for a in self.model.animations if a.name.endswith("rear"))
        three = render.animation_strip(self.model, "bear", rear, 3)
        six = render.animation_strip(self.model, "bear", rear, 6)
        self.assertEqual(six.size[0], three.size[0] * 2)

    def test_scale(self):
        small = render.single_view(self.model, "bear", "front", 2)
        large = render.single_view(self.model, "bear", "front", 4)
        self.assertGreater(large.size[0], small.size[0] * 1.5)

    def test_close_up(self):
        whole = render.single_view(self.model, "bear", "left", 6)
        head = render.single_view(self.model, "bear", "left", 6, part="head", margin=2)
        self.assertLess(head.size[0], whole.size[0] / 2)
        ear = render.single_view(self.model, "bear", "left", 6, part="ear_left", margin=2)
        self.assertLess(ear.size[1], head.size[1])        # the width has a floor for the markers
        with self.assertRaises(KeyError):
            render.single_view(self.model, "bear", "left", 6, part="jaw")

    def test_uv_map(self):
        image = render.uv_map(self.model)
        self.assertEqual(image.size[0], 1024)


if __name__ == "__main__":
    unittest.main()
