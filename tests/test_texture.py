import contextlib
import io
import tempfile
import unittest
import unittest.mock
from pathlib import Path

import numpy as np
from helpers import FIXTURE, ROOT, BearCopy

from brutalvanilla import cli, modelspace, texture
from brutalvanilla.build import Box, Model, Part, mirror


class Ramps(unittest.TestCase):
    def test_read(self):
        fur = texture.ramp("bear_fur", ROOT)
        self.assertEqual(fur[0], (0x2f, 0x21, 0x1d))
        self.assertEqual(len(fur), 7)

    def test_bad_line(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / "x.hex"
            path.write_text("2f211d\n#412d25\n", encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "line 2"):
                texture.read_ramp(path)


class Painting(unittest.TestCase):
    def setUp(self):
        self.sheet = texture.Sheet.for_mob("bear", FIXTURE)
        self.fur = texture.ramp("bear_fur", ROOT)

    def test_faces(self):
        self.assertEqual(self.sheet.faces("skull")["north"], (71, 31, 79, 39))

    def test_fill_shades(self):
        self.sheet.fill("rump", self.fur, base=3)
        px = self.sheet.pixels
        u0, v0, u1, v1 = self.sheet.faces("rump")["north"]
        self.assertEqual(tuple(px[v0, u0, :3]), self.fur[4])          # top row lighter
        self.assertEqual(tuple(px[v0 + 4, u0, :3]), self.fur[3])
        self.assertEqual(tuple(px[v1 - 1, u0, :3]), self.fur[2])      # bottom row darker
        u0, v0, _, _ = self.sheet.faces("rump")["up"]
        self.assertEqual(tuple(px[v0, u0, :3]), self.fur[4])
        u0, v0, _, _ = self.sheet.faces("rump")["down"]
        self.assertEqual(tuple(px[v0, u0, :3]), self.fur[2])

    def test_only_ramp_colours_and_deterministic(self):
        for cube in ("chest", "rump", "skull"):
            self.sheet.fill(cube, self.fur, base=3, seed=4, noise=0.3)
        colours = {tuple(c) for c in self.sheet.pixels[self.sheet.pixels[..., 3] > 0][:, :3]}
        self.assertLessEqual(colours, set(self.fur))
        again = texture.Sheet.for_mob("bear", FIXTURE)
        for cube in ("chest", "rump", "skull"):
            again.fill(cube, self.fur, base=3, seed=4, noise=0.3)
        np.testing.assert_array_equal(self.sheet.pixels, again.pixels)

    def test_pixel(self):
        self.sheet.pixel("skull", "north", 1, 2, "#2f211d")
        self.assertEqual(tuple(self.sheet.pixels[33, 72]), (0x2f, 0x21, 0x1d, 255))
        with self.assertRaises(IndexError):
            self.sheet.pixel("skull", "north", 8, 0, "#2f211d")
        with self.assertRaises(KeyError):
            self.sheet.pixel("jaw", "north", 0, 0, "#2f211d")

    def test_paint_and_read_back(self):
        grid = np.array([[0, 1, 2, 9]] * 3)                            # the snout's 4x3 front; 9 clamps to 6
        self.sheet.paint("snout", "north", grid, self.fur)
        np.testing.assert_array_equal(self.sheet.shades("snout", "north", self.fur), np.array([[0, 1, 2, 6]] * 3))
        self.assertTrue((self.sheet.shades("skull", "north", self.fur) == -1).all())   # unpainted
        with self.assertRaisesRegex(ValueError, "4x3"):
            self.sheet.paint("snout", "north", grid.T, self.fur)

    def test_cube(self):
        self.assertEqual(self.sheet.cube("skull").to[1], 22)

    def test_save(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / "bear.png"
            self.sheet.save(path)
            self.assertTrue(path.read_bytes().startswith(b"\x89PNG"))


class Strokes(unittest.TestCase):
    def test_clumps_in_range_and_fixed(self):
        grid = np.full((13, 14), 3)
        texture.strokes(grid, (0, 0), lo=1, hi=5)
        self.assertLessEqual(set(np.unique(grid)), {2, 3})
        changed = np.argwhere(grid != 3)
        self.assertGreater(len(changed), 0)
        for y, x in changed[(changed > 0).all(1) & (changed < (12, 13)).all(1)]:
            near = grid[max(0, y - 1):y + 2, max(0, x - 1):x + 2]      # strokes, not lone texels,
            self.assertGreater((near != 3).sum(), 1)                   # except where cut by the edge
        again = np.full((13, 14), 3)
        texture.strokes(again, (0, 0), lo=1, hi=5)
        np.testing.assert_array_equal(grid, again)

    def test_light_ground_and_bounds(self):
        grid = np.full((8, 8), 5)
        texture.strokes(grid, (2, 4), light=4, lo=1, hi=5)
        self.assertLessEqual(set(np.unique(grid)), {4, 5})
        dark = np.full((8, 8), 1)
        texture.strokes(dark, (2, 4), lo=1, hi=5)
        self.assertTrue((dark == 1).all())


class Ascii(unittest.TestCase):
    def test_face(self):
        sheet = texture.Sheet.for_mob("bear", FIXTURE)
        fur, dark = texture.ramp("bear_fur", ROOT), texture.ramp("panda_brown", ROOT)
        sheet.paint("snout", "north", np.full((3, 4), 3), fur)
        sheet.pixel("snout", "north", 1, 0, dark[0])
        sheet.pixel("snout", "north", 2, 0, "#ff0000")
        text = texture.ascii_face(sheet, "snout", "north", {"a": fur, "c": dark})
        self.assertEqual(text.splitlines(), ["a3 c0 ?? a3", "a3 a3 a3 a3", "a3 a3 a3 a3"])
        self.assertEqual(texture.ascii_face(sheet, "tail", "up", {"a": fur}), ".. ..\n.. ..\n.. ..")

    def test_command(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            cli.main(["--root", str(bear.root), "ascii", "bear", "--cube", "snout", "--face", "north"])
        self.assertIn("snout north: 12 texels seen: largest one-colour patch 4 (33%), square 1x1; 5 colours\n"
                      "b2 c0 c0 b2\nb1 c1 c1 b1\nb0 b0 b0 b0", out.getvalue())
        self.assertIn("11 colours in the texture", out.getvalue())


def model_of(*boxes, rotation=(0, 0, 0), texture_size=None):
    """A model with one part at the origin holding boxes given as (name, size, corner)."""
    m = Model("m", texture_size=texture_size)
    part = m.add(Part("body", pivot=(0, 0, 0), rotation=rotation))
    for name, size, corner in boxes:
        part.add(Box(name, size)).at(corner)
    return m


def texel(p, cube, face, fx, fy):
    """(position, normal) of one texel of the field."""
    i = np.nonzero((p.cube == cube) & (p.face == face) & (p.fx == fx) & (p.fy == fy))[0]
    assert len(i) == 1, (cube, face, fx, fy)
    return (p.x[i[0]], p.y[i[0]], p.z[i[0]]), tuple(p.normal[i[0]])


class Field(unittest.TestCase):
    def test_box(self):
        p = modelspace.texel_field(model_of(("a", (4, 2, 3), (0, 0, 0))).read())
        self.assertEqual(len(p), 2 * (4 * 2 + 4 * 3 + 2 * 3))
        # Front, seen from the front: column 0 at the mob's right (+x), row 0 at the top.
        self.assertEqual(texel(p, "a", "north", 0, 0), ((3.5, 1.5, 0), (0, 0, -1)))
        self.assertEqual(texel(p, "a", "north", 3, 1), ((0.5, 0.5, 0), (0, 0, -1)))
        # Right side, seen from the right: column 0 at the back.
        self.assertEqual(texel(p, "a", "east", 0, 0), ((4, 1.5, 2.5), (1, 0, 0)))
        # Top, seen from above: row 0 at the back, column 0 at the right.
        self.assertEqual(texel(p, "a", "up", 0, 0), ((3.5, 2, 2.5), (0, 1, 0)))
        self.assertEqual(texel(p, "a", "down", 0, 0)[1], (0, -1, 0))

    def test_mirrored_pair_exact(self):
        for rotation in ((0, 0, 0), (20, 15, -10)):
            m = Model("m")
            body = m.add(Part("body", pivot=(0, 0, 0)))
            leg = body.add(Part("leg_right", pivot=(3, 5, 1), rotation=rotation))
            leg.add(Box("leg_right", (3, 5, 2))).at((2, 0, 0))
            body.add(mirror(leg))
            p = modelspace.texel_field(m.read())
            right, left = p[p.cube == "leg_right"], p[p.cube == "leg_left"]
            image = lambda q, s: {(s * x, y, z, s * n[0], n[1], n[2])
                                  for x, y, z, n in zip(q.x, q.y, q.z, q.normal.tolist())}
            self.assertEqual(image(right, 1), image(left, -1), rotation)    # bit for bit, no tolerance

    def test_rotated_part(self):
        p = modelspace.texel_field(model_of(("a", (2, 2, 2), (0, 0, 0)), rotation=(30, 0, 0)).read())
        (x, y, z), normal = texel(p, "a", "north", 0, 0)        # (1.5, 1.5, 0) before the turn
        c, s = np.cos(np.radians(30)), np.sin(np.radians(30))
        np.testing.assert_allclose((x, y, z), (1.5, 1.5 * c, 1.5 * s), atol=1e-4)
        np.testing.assert_allclose(normal, (0, s, -c), atol=1e-4)  # +x tips the top backwards

    def test_plane_both_sides(self):
        p = modelspace.texel_field(model_of(("fin", (4, 2, 0), (0, 0, 0))).read())
        self.assertEqual(sorted(set(p.face)), ["north", "south"])
        self.assertEqual(texel(p, "fin", "north", 0, 0), ((3.5, 1.5, 0), (0, 0, -1)))
        self.assertEqual(texel(p, "fin", "south", 0, 0), ((0.5, 1.5, 0), (0, 0, 1)))   # seen from behind
        front, back = p[p.face == "north"], p[p.face == "south"]
        self.assertEqual(set(zip(front.x, front.y)), set(zip(back.x, back.y)))

    def test_continuous_across_edges_and_boxes(self):
        m = model_of(("a", (4, 6, 4), (0, 0, 0)), ("b", (4, 6, 4), (4, 0, 0)))
        sheet = texture.Sheet(m.read())
        p = sheet.texels
        ramp = [(i, i, i) for i in range(10)]
        sheet.shade(ramp, lambda p: p.y // 2)
        pairs = [(("a", "north", 3, r), ("a", "west", 0, r)) for r in range(6)]    # an edge of one box
        pairs += [(("a", "north", 0, r), ("b", "north", 3, r)) for r in range(6)]  # across two boxes
        noise = dict(zip(zip(p.cube, p.face, p.fx, p.fy), p.noise(6, seed=3)))
        for one, two in pairs:
            shade = [sheet.shades(c, f, ramp)[y, x] for c, f, x, y in (one, two)]
            self.assertEqual(shade[0], shade[1], (one, two))
            self.assertLess(abs(noise[one] - noise[two]), 0.25, (one, two))

    def test_shade_limits_clamps_and_skips(self):
        sheet = texture.Sheet(model_of(("a", (2, 2, 2), (0, 0, 0)), ("b", (2, 2, 2), (4, 0, 0))).read())
        fur = texture.ramp("bear_fur", ROOT)
        sheet.shade(fur, 2)
        sheet.shade(fur, lambda p: np.where(p.fx == 0, 99, np.nan), cubes="a", faces=["north"])
        np.testing.assert_array_equal(sheet.shades("a", "north", fur), [[6, 2], [6, 2]])
        np.testing.assert_array_equal(sheet.shades("b", "north", fur), [[2, 2], [2, 2]])
        with self.assertRaisesRegex(KeyError, "jaw"):
            sheet.shade(fur, 1, cubes=["jaw"])

    def test_shade_where(self):
        sheet = texture.Sheet(model_of(("a", (2, 2, 2), (0, 0, 0))).read())
        fur = texture.ramp("bear_fur", ROOT)
        sheet.shade(fur, 2)
        sheet.shade(fur, 5, faces="north", where=lambda p: p.fy == 1)
        np.testing.assert_array_equal(sheet.shades("a", "north", fur), [[2, 2], [5, 5]])


class Hidden(unittest.TestCase):
    def test_sunk_box(self):
        sheet = texture.Sheet(model_of(("a", (4, 4, 4), (0, 0, 0)), ("b", (2, 2, 2), (1, 3, 1))).read())
        # b's bottom and the lower row of its sides are inside a; a's top under b is covered.
        self.assertEqual(sheet.hidden(), {"a": 4, "b": 4 + 4 * 2})
        p = sheet.texels
        self.assertEqual(p.joint[(p.cube == "b") & (p.face == "north") & (p.fy == 0)].tolist(), [0.5, 0.5])
        top = p[(p.cube == "a") & (p.face == "up")]
        self.assertEqual(top.joint.reshape(4, 4)[0].tolist(), [np.hypot(0.5, 0.5), 0.5, 0.5, np.hypot(0.5, 0.5)])
        sheet.pixel("b", "down", 0, 0, "#2f211d")
        sheet.pixel("b", "up", 0, 0, "#2f211d")
        self.assertEqual(sheet.warnings, ["b down (0, 0) is hidden inside another cube"])

    def test_joint_at_an_edge(self):
        # c stands on a, flush: its sides meet a at their bottom edge; d beside a, tops flush: no joint.
        p = modelspace.texel_field(model_of(("a", (4, 4, 4), (0, 0, 0)), ("c", (2, 2, 2), (1, 4, 1)),
                                            ("d", (4, 4, 4), (-4, 0, 0))).read())
        side = p[(p.cube == "c") & (p.face == "north")]
        self.assertEqual(side.joint.reshape(2, 2).tolist(), [[1.5, 1.5], [0.5, 0.5]])
        top = p[(p.cube == "d") & (p.face == "up")]
        self.assertTrue(np.isinf(top.joint).all())

    def test_coplanar_faces_alike_both_show(self):
        p = modelspace.texel_field(model_of(("a", (4, 4, 4), (0, 0, 0)), ("b", (2, 2, 2), (0, 0, 0))).read())
        self.assertFalse(p.hidden[(p.cube == "b") & (p.face == "north")].any())


class Joints(unittest.TestCase):
    def test_far_boxes_change_nothing(self):
        """Only boxes near a face are tested for joints; testing every box gives the same distances."""
        model = texture.Sheet.for_mob("bear", FIXTURE).model
        near = modelspace.texel_field(model).joint
        with unittest.mock.patch.object(modelspace, "REACH", np.inf):
            self.assertEqual(near.tobytes(), modelspace.texel_field(model).joint.tobytes())


class Noise(unittest.TestCase):
    def test_hash_matches_texel_noise(self):
        keys = [(0,), (1, 2, 3), (-5, 7, 2**31, -1), (4, 0, 0, 9, 13)]
        for key in keys:
            self.assertEqual(float(modelspace.hash_noise(*key)), texture.texel_noise(*key), key)

    def test_value_noise_fixed(self):
        """Pinned values: integer lattice hashing and plain arithmetic give these on every platform."""
        got = modelspace.value_noise([0.5, -3.25, 17.5], [1.5, 2.0, 30.25], [-2.5, 0.0, 4.75], 4, 7)
        self.assertEqual(got.tolist(), [0.5745222905898117, 0.5356967747211456, 0.5995267056064364])
        self.assertTrue(((got >= 0) & (got < 1)).all())

    def test_independent_of_layout(self):
        boxes = (("a", (6, 4, 3), (0, 0, 0)), ("b", (2, 8, 2), (6, 0, 0)), ("c", (3, 3, 3), (0, 4, 0)))
        shades = []
        for size in (None, (64, 64)):
            sheet = texture.Sheet(model_of(*boxes, texture_size=size).read())
            ramp = [(i, i, i) for i in range(8)]
            sheet.shade(ramp, lambda p: p.noise(3, seed=1) * 4 + p.grain(seed=2) * 4)
            shades.append({(c, f): sheet.shades(c, f, ramp).tolist() for c in "abc" for f in sheet.faces(c)})
        self.assertNotEqual(texture.Sheet(model_of(*boxes).read()).faces("c"),
                            texture.Sheet(model_of(*boxes, texture_size=(64, 64)).read()).faces("c"))
        self.assertEqual(shades[0], shades[1])

    def test_mirror_symmetric_on_request(self):
        m = Model("m")
        body = m.add(Part("body", pivot=(0, 0, 0)))
        leg = body.add(Part("leg_right", pivot=(0, 0, 0)))
        leg.add(Box("leg_right", (3, 5, 2))).at((2, 0, 0))
        body.add(mirror(leg))
        p = modelspace.texel_field(m.read())
        for values in (p.noise(2, mirror=True), p.grain(mirror=True)):
            right = sorted(zip(p.x[p.x > 0].tolist(), p.y[p.x > 0], p.z[p.x > 0], values[p.x > 0]))
            left = sorted(zip((-p.x[p.x < 0]).tolist(), p.y[p.x < 0], p.z[p.x < 0], values[p.x < 0]))
            self.assertEqual([r[3] for r in right], [l[3] for l in left])
        self.assertFalse(np.array_equal(p.noise(2)[p.x > 0], p.noise(2)[p.x < 0]))      # the default


class Feature(unittest.TestCase):
    def setUp(self):
        m = Model("m")
        body = m.add(Part("body", pivot=(0, 0, 0)))
        body.add(Box("skull", (6, 4, 4))).at((-3, 0, 0))
        leg = body.add(Part("leg_right", pivot=(0, 0, 0)))
        leg.add(Box("leg_right", (3, 5, 2))).at((4, 0, 0))
        body.add(mirror(leg))
        self.sheet = texture.Sheet(m.read())
        self.fur, self.dark = texture.ramp("bear_fur", ROOT), texture.ramp("panda_brown", ROOT)
        self.ramps = {"a": self.fur, "b": self.dark}
        self.sheet.shade(self.fur, 3)

    def test_round_trip(self):
        template = """
            b0 ..
            a1 a5
        """
        self.sheet.feature("skull", "north", template, self.ramps, at=(1, 1))
        rows = texture.ascii_face(self.sheet, "skull", "north", self.ramps).splitlines()
        self.assertEqual(rows[1:3], ["a3 b0 a3 a3 a3 a3", "a3 a1 a5 a3 a3 a3"])

    def test_mirror_on_a_middle_face_and_on_the_twin(self):
        self.sheet.feature("skull", "north", "b0 a1", self.ramps, at=(0, 1), mirror=True)
        self.assertEqual(texture.ascii_face(self.sheet, "skull", "north", self.ramps).splitlines()[1],
                         "b0 a1 a3 a3 a1 b0")
        self.sheet.feature("leg_right", "north", "b1", self.ramps, at=(0, 4), mirror=True)
        self.assertEqual(texture.ascii_face(self.sheet, "leg_left", "north", self.ramps).splitlines()[4],
                         "a3 a3 b1")

    def test_errors_and_hidden(self):
        with self.assertRaises(IndexError):
            self.sheet.feature("leg_right", "north", "a1 a1 a1 a1", self.ramps)
        with self.assertRaisesRegex(ValueError, "'z1'"):
            self.sheet.feature("skull", "north", "z1", self.ramps)
        with self.assertRaisesRegex(ValueError, "'a9'"):
            self.sheet.feature("skull", "north", "a9", self.ramps)
        self.assertEqual(self.sheet.warnings, [])


class Flatness(unittest.TestCase):
    def setUp(self):
        self.model = model_of(("a", (12, 12, 12), (2, 0, -6)), ("b", (12, 12, 12), (-14, 0, -6))).read()
        self.fur = texture.ramp("bear_fur", ROOT)

    def stats(self, sheet, cube, face):
        return next(s for s in texture.face_stats(sheet) if (s.cube, s.face) == (cube, face))

    def test_uniform_face(self):
        sheet = texture.Sheet(self.model)
        sheet.shade(self.fur, 3)
        s = self.stats(sheet, "a", "north")
        self.assertEqual((s.drawn, s.patch, s.square, s.colours), (144, 144, 12, 1))
        self.assertEqual(texture.colour_count(sheet.pixels), 1)

    def test_break_up(self):
        sheet = texture.Sheet(self.model)
        sheet.shade(self.fur, texture.break_up(3))
        stats = texture.face_stats(sheet)
        self.assertLess(max(s.square for s in stats), 6)
        self.assertLessEqual(max(s.colours for s in stats), 5)
        a = sheet.shades("a", "north", self.fur)
        self.assertEqual(set(np.unique(a)) - {1, 5}, {2, 3, 4})        # neighbouring steps; 1 and 5 only as speckle
        self.assertGreater((a == 3).mean(), 0.5)
        # The sides differ by default; with mirror=True b, a's mirror image, has a's north face, flipped.
        self.assertFalse(np.array_equal(sheet.shades("b", "north", self.fur), a[:, ::-1]))
        alike = texture.Sheet(self.model)
        alike.shade(self.fur, texture.break_up(3, mirror=True))
        np.testing.assert_array_equal(alike.shades("b", "north", self.fur),
                                      alike.shades("a", "north", self.fur)[:, ::-1])
        again = texture.Sheet(self.model)
        again.shade(self.fur, texture.break_up(3))
        np.testing.assert_array_equal(again.pixels, sheet.pixels)
        nan = texture.Sheet(self.model)
        nan.shade(self.fur, texture.break_up(lambda p: np.where(p.x > 0, np.nan, 3)))
        self.assertTrue((nan.shades("a", "north", self.fur) == -1).all())

    def test_clear_is_not_counted(self):
        sheet = texture.Sheet(self.model)
        sheet.shade(self.fur, 3)
        sheet.clear(cubes="a", where=lambda p: p.y < 6)
        self.assertEqual(sheet.shades("a", "north", self.fur)[6:].tolist(), [[-1] * 12] * 6)
        self.assertTrue((sheet.pixels[..., 3][sheet.texels.v[sheet.texels.cube == "b"],
                                              sheet.texels.u[sheet.texels.cube == "b"]] == 255).all())
        s = self.stats(sheet, "a", "north")
        self.assertEqual((s.drawn, s.patch, s.square), (72, 72, 6))

    def test_compare_command(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        script = FIXTURE / "mobs" / "bear" / "build.py"
        for name in ("build.py", "texture.py"):
            (bear.folder / name).write_bytes((script.parent / name).read_bytes())
        cli.main(["--root", str(bear.root), "build", "bear"])
        (bear.folder / "build.py").write_text(
            (bear.folder / "build.py").read_text(encoding="utf-8").replace('Box("tail", (2, 3, 3))', 'Box("tail", (2, 4, 3))'),
            encoding="utf-8")
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            cli.main(["--root", str(bear.root), "build", "bear", "--compare"])
        self.assertIn("size changed: tail 2x3x3 -> 2x4x3", out.getvalue())
        self.assertIn("cubes of the same size unchanged", out.getvalue())

    def test_compare(self):
        old = model_of(("a", (4, 4, 4), (0, 0, 0)), ("b", (2, 2, 2), (4, 0, 0)))
        sheet = texture.Sheet(old.read())
        sheet.shade(self.fur, 3)
        old.add_texture("m", sheet.image)
        new = model_of(("a", (4, 4, 4), (0, 0, 0)), ("b", (2, 3, 2), (4, 0, 0)))
        sheet = texture.Sheet(new.read())
        sheet.shade(self.fur, lambda p: 3 - ((p.cube == "a") & (p.face == "up")))
        new.add_texture("m", sheet.image)
        self.assertEqual(texture.compare(old.read(), new.read()),
                         ["texture: 0 of 1 cubes of the same size unchanged; changed: a 83% unchanged",
                          "size changed: b 2x2x2 -> 2x3x2"])
        self.assertEqual(texture.compare(old.read(), old.read())[0],
                         "texture: 2 of 2 cubes of the same size unchanged")


if __name__ == "__main__":
    unittest.main()
