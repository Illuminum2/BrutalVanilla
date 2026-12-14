import json
import os
import shutil
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from helpers import BEAR, ROOT, BearCopy, animation

from brutalvanilla import bbmodel, check, geometry
from brutalvanilla.build import BuildError, Box, Model, Part, mirror, run_script

BEAR_SCRIPT = BEAR.parent / "build.py"


def target() -> Box:
    """A 10 x 8 x 6 box from (-5, 2, -3) to (5, 10, 3)."""
    return Box("target", (10, 8, 6)).at((-5, 2, -3))


class RestRotationComparison(unittest.TestCase):
    @staticmethod
    def model(angle, origin=(0, 0, 0), cube_angle=0):
        model = Model("precision_test", (16, 16))
        part = model.add(Part("head", pivot=origin, rotation=(angle, 0, 0)))
        part.add(Box("tip", (1, 2, 1))).at((0, 0, 0))
        parsed = model.read()
        parsed.cubes[0].rotation = (cube_angle, 0, 0)
        return parsed

    def test_roundoff_in_rotations_is_ignored(self):
        a = self.model(30, cube_angle=10)
        b = self.model(30 + 1e-12, cube_angle=10 - 1e-12)
        self.assertEqual(check.content_differences(a, b), [])

    def test_real_geometry_changes_still_fail(self):
        original = self.model(30)
        for edited in (self.model(30.001), self.model(30, cube_angle=0.001),
                       self.model(30, origin=(1, 0, 0))):
            self.assertEqual(check.content_differences(original, edited), ["parts and cubes"])


class Attach(unittest.TestCase):
    def test_each_face_centred(self):
        t = target()
        expected = {   # face -> low corner of a centred 2 x 2 x 2 box
            "right": (5, 5, -1), "left": (-7, 5, -1),
            "top": (-1, 10, -1), "bottom": (-1, 0, -1),
            "back": (-1, 5, 3), "front": (-1, 5, -5),
        }
        for face, corner in expected.items():
            with self.subTest(face=face):
                self.assertEqual(Box("b", (2, 2, 2)).attach(t, face).from_, corner)

    def test_align_inset_offset(self):
        t = target()
        b = Box("leg", (4, 6, 2)).attach(t, "bottom", align=["right", "front"], inset=1, offset={"left": 1})
        self.assertEqual((b.from_, b.to), ((0, -3, -3), (4, 3, -1)))
        b = Box("lid", (10, 1, 6)).attach(t, "top", inset=-2)
        self.assertEqual(b.from_, (-5, 12, -3))

    def test_point(self):
        t = target()
        self.assertEqual(t.point("top"), (0, 10, 0))
        self.assertEqual(t.point("bottom", "front", "left"), (-5, 2, -3))
        self.assertEqual(t.point("right", offset={"top": 1}), (5, 7, 0))

    def test_part_attach_moves_boxes_and_pivot(self):
        t = target()
        leg = Part("leg_right")
        box = leg.add(Box("leg_right", (2, 4, 2))).at((0, 0, 0))
        leg.pivot = box.point("top")
        leg.attach(t, "bottom", align=["right"])
        self.assertEqual((box.from_, leg.pivot), ((3, -2, -1), (4, 2, 0)))


class Mirror(unittest.TestCase):
    def test_twin(self):
        leg = Part("leg_right", rotation=(10, 20, 30))
        leg.add(Box("paw_right", (2, 3, 1))).at((1, 0, -2))
        leg.add(Part("toe_right", pivot=(3, 0, -2)))
        leg.pivot = (2, 3, -1)
        twin = mirror(leg)
        self.assertEqual((twin.name, twin.pivot, twin.rotation), ("leg_left", (-2, 3, -1), (10, -20, -30)))
        paw = twin.boxes()[0]
        self.assertEqual((paw.name, paw.from_, paw.to), ("paw_left", (-3, 0, -2), (-1, 3, -1)))
        self.assertEqual(twin.parts()[1].name, "toe_left")

    def test_right_is_positive_x(self):
        """The mob's right is Blockbench's +x, as in the bear (ear_right at x = 3)."""
        t = target()
        self.assertGreater(Box("b", (2, 2, 2)).attach(t, "right").from_[0], 0)
        self.assertLess(Box("b", (2, 2, 2)).attach(t, "front").from_[2], 0)

    def test_needs_side_word(self):
        head = Part("head", pivot=(0, 0, 0))
        head.add(Box("skull", (2, 2, 2))).at((0, 0, 0))
        with self.assertRaisesRegex(BuildError, "no side word"):
            mirror(head)


class Refusals(unittest.TestCase):
    def test_not_whole(self):
        with self.assertRaisesRegex(BuildError, r"Box\('b', \(2, 2.5, 1\)\): size .* not whole texels"):
            Box("b", (2, 2.5, 1))
        with self.assertRaisesRegex(BuildError, "not whole"):
            Box("b", (2, 2, 2)).at((0, 0.5, 0))
        with self.assertRaisesRegex(BuildError, "pivot"):
            Part("p", pivot=(0, 0.5, 0))

    def test_odd_centring(self):
        with self.assertRaisesRegex(BuildError, r"centred on x .* align=\['left'\]"):
            Box("b", (3, 2, 2)).attach(target(), "top")

    def test_bad_words(self):
        with self.assertRaisesRegex(BuildError, "not a side"):
            Box("b", (2, 2, 2)).attach(target(), "up")
        with self.assertRaisesRegex(BuildError, "own axis"):
            Box("b", (2, 2, 2)).attach(target(), "top", align=["bottom"])

    def test_names(self):
        with self.assertRaisesRegex(BuildError, "'root' is taken"):
            Part("root")
        with self.assertRaisesRegex(BuildError, "snake_case"):
            Part("FrontLeg")
        m = Model("m")
        body = m.add(Part("body", pivot=(0, 0, 0)))
        body.add(Part("leg_right"))
        with self.assertRaisesRegex(BuildError, "part name.* leg_right already used"):
            body.add(Part("leg_right"))
        body.add(Box("fur", (1, 1, 1)))
        loose = Part("arm_right")
        loose.add(Box("fur", (1, 1, 1)))
        with self.assertRaisesRegex(BuildError, "box name.* fur already used"):
            m.add(loose)

    def test_flat_and_line(self):
        self.assertEqual(Box("plane", (4, 3, 0)).size, (4, 3, 0))
        with self.assertRaisesRegex(BuildError, "two sizes above 0"):
            Box("line", (4, 0, 0))

    def test_unplaced_and_no_pivot(self):
        m = Model("m")
        m.add(Part("body")).add(Box("b", (1, 1, 1))).at((0, 0, 0))
        with self.assertRaisesRegex(BuildError, "no pivot"):
            m.data()
        m.part("body").pivot = (0, 0, 0)
        m.part("body").add(Box("c", (1, 1, 1)))
        with self.assertRaisesRegex(BuildError, "'c' is not placed"):
            m.data()

    def test_keyframes(self):
        m = Model("m")
        m.add(Part("body", pivot=(0, 0, 0))).add(Box("b", (1, 1, 1))).at((0, 0, 0))
        walk = m.animation("walk", 1)
        walk.key("body", "rotation", 0, (0, 0, 0))
        for args, message in (
                (("tail", "rotation", 0, (0, 0, 0)), "no part 'tail'"),
                (("body", "spin", 0, (0, 0, 0)), "channel"),
                (("body", "rotation", 2, (0, 0, 0)), "between 0"),
                (("body", "rotation", 0, (1, 0, 0)), "already a keyframe"),
                (("body", "rotation", 0.5, (0, 0)), "three plain numbers")):
            with self.subTest(args=args), self.assertRaisesRegex(BuildError, message):
                walk.key(*args)
        with self.assertRaisesRegex(BuildError, "interpolation"):
            walk.key("body", "rotation", 0.5, (0, 0, 0), "step")

    def test_a_channel_at_rest_is_not_written(self):
        m = Model("m")
        m.add(Part("body", pivot=(0, 0, 0))).add(Box("b", (1, 1, 1))).at((0, 0, 0))
        nod = m.animation("nod", 1)
        for t, x in ((0, 0), (0.5, 10), (1, 0)):
            nod.key("body", "rotation", t, (x, 0, 0))
            nod.key("body", "position", t, (0, 0, 0))
            nod.key("body", "scale", t, (1, 1, 1))
        animator = m.read().animations[0].animators[0]
        self.assertEqual({k.channel for k in animator.keyframes}, {"rotation"})


class Layout(unittest.TestCase):
    def test_no_overlap(self):
        m = Model("m")
        part = m.add(Part("body", pivot=(0, 0, 0)))
        for i, size in enumerate([(7, 3, 5), (1, 1, 1), (12, 4, 0), (3, 9, 2), (5, 5, 5), (0, 4, 6), (16, 2, 3)]):
            part.add(Box(f"b{i}", size)).at((0, 0, 0))
        uv, (w, h) = m.layout()
        rects = []
        for box in m.boxes():
            u, v = uv[box.name]
            rects.append((u, v, u + 2 * (box.size[0] + box.size[2]), v + box.size[2] + box.size[1]))
        for i, a in enumerate(rects):
            self.assertTrue(a[2] <= w and a[3] <= h, a)
            for b in rects[i + 1:]:
                self.assertFalse(a[0] < b[2] and b[0] < a[2] and a[1] < b[3] and b[1] < a[3], (a, b))

    def test_given_size_too_small(self):
        m = Model("m", texture_size=(16, 16))
        m.add(Part("body", pivot=(0, 0, 0))).add(Box("b", (10, 10, 10))).at((0, 0, 0))
        with self.assertRaisesRegex(BuildError, "texture_size is 16x16"):
            m.layout()


class Bear(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = run_script(BEAR_SCRIPT)
        cls.tmp = tempfile.TemporaryDirectory()
        cls.path = cls.model.save(Path(cls.tmp.name) / "bear.bbmodel")

    @classmethod
    def tearDownClass(cls):
        cls.tmp.cleanup()

    def test_deterministic(self):
        again = run_script(BEAR_SCRIPT).save(Path(self.tmp.name) / "again.bbmodel")
        self.assertEqual(self.path.read_bytes(), again.read_bytes())

    def test_round_trip(self):
        loaded = bbmodel.load(self.path)
        self.assertEqual(check.model_content(loaded), check.model_content(self.model.read()))
        boxes = {b.name: b for b in self.model.boxes()}
        for cube in loaded.cubes:
            self.assertEqual((cube.from_, cube.to), (boxes[cube.name].from_, boxes[cube.name].to))
        pivots = {p.name: p.pivot for top in self.model.parts for p in top.parts()}
        self.assertEqual({g.name: g.origin for g in loaded.groups()}, pivots)

    def test_reproduces_the_committed_bear(self):
        """Same parts, cubes, UV, texture pixels and keyframes as the bear made in Blockbench."""
        self.assertEqual(check.content_differences(bbmodel.load(BEAR), self.model.read()), [])

    def test_fields_as_blockbench_writes_them(self):
        ours, theirs = json.loads(self.path.read_text("utf-8")), json.loads(BEAR.read_text("utf-8"))
        self.assertEqual(list(ours), list(theirs))
        self.assertEqual(ours["meta"], theirs["meta"])
        rump = lambda d: next(e for e in d["elements"] if e["name"] == "rump")
        self.assertEqual(rump(ours)["faces"], rump(theirs)["faces"])

    def test_check_rule(self):
        bear = BearCopy()
        try:
            shutil.copy(BEAR_SCRIPT, bear.folder / "build.py")
            shutil.copy(BEAR_SCRIPT.with_name("texture.py"), bear.folder / "texture.py")
            self.assertEqual([l for l in check.check_mob(bear.root, "bear") if "build.py" in l], [])
            bear.edit_model(lambda d: d["groups"][0]["origin"].__setitem__(1, 12))
            lines = [l for l in check.check_mob(bear.root, "bear") if "build.py" in l]
            self.assertEqual(len(lines), 1)
            self.assertIn("differs from what build.py builds (parts and cubes)", lines[0])
        finally:
            bear.close()

    def test_animations_compared_by_how_they_play(self):
        """Key fitting differs in the last digit between systems, so a key moved a hair is the same
        animation and one moved visibly is not."""
        def nudged(by):
            bear = BearCopy()
            self.addCleanup(bear.close)
            shutil.copy(BEAR_SCRIPT, bear.folder / "build.py")
            shutil.copy(BEAR_SCRIPT.with_name("texture.py"), bear.folder / "texture.py")
            def move(d):
                keys = next(iter(animation(d, "walk")["animators"].values()))["keyframes"]
                point = keys[len(keys) // 2]["data_points"][0]
                axis = next(a for a in ("x", "y", "z") if float(point[a]) != 0 or a == "z")
                point[axis] = float(point[axis]) + by
            bear.edit_model(move)
            return [l for l in check.check_mob(bear.root, "bear") if "build.py" in l]
        self.assertEqual(nudged(0.01), [])
        self.assertIn("(animations)", nudged(8.0)[0])

    def test_a_channel_at_rest_counts_as_absent(self):
        """A model saved before the builder dropped channels that never leave rest still matches its script."""
        bear = BearCopy()
        self.addCleanup(bear.close)
        shutil.copy(BEAR_SCRIPT, bear.folder / "build.py")
        shutil.copy(BEAR_SCRIPT.with_name("texture.py"), bear.folder / "texture.py")
        def still_scale(d):
            keys = next(iter(animation(d, "walk")["animators"].values()))["keyframes"]
            keys.append({"channel": "scale", "data_points": [{"x": "1", "y": "1", "z": "1"}], "uuid": "still",
                         "time": 0, "color": -1, "interpolation": "linear"})
        bear.edit_model(still_scale)
        self.assertEqual([l for l in check.check_mob(bear.root, "bear") if "build.py" in l], [])


class Planes(unittest.TestCase):
    def test_angled_plane_round_trip(self):
        m = Model("planes")
        head = m.add(Part("head", pivot=(0, 0, 0)))
        skull = head.add(Box("skull", (8, 8, 8))).at((-4, 0, -4))
        tuft = head.add(Part("tuft", rotation=(-30, 0, 0)))
        plane = tuft.add(Box("tuft", (6, 3, 0))).attach(skull, "top", align=["front"])
        tuft.pivot = plane.point("bottom")
        read = m.read()
        cube = next(c for c in read.cubes if c.name == "tuft")
        self.assertEqual((cube.from_, cube.to, cube.parent.origin), ((-3, 8, -4), (3, 11, -4), (0, 8, -4)))
        faces = {q.face: q for q in geometry.posed_quads(read) if q.cube.name == "tuft"}
        # The front face now looks forwards and down; front and back use their own rectangles.
        self.assertLess(faces["north"].normal[1], 0)
        self.assertLess(faces["north"].normal[2], 0)
        self.assertNotEqual(faces["north"].rect, faces["south"].rect)


class Variants(unittest.TestCase):
    def test_one_function_many_models(self):
        def build(tufted: bool) -> Model:
            m = Model("bear_tufted" if tufted else "bear_plain")
            body = m.add(Part("body", pivot=(0, 0, 0)))
            torso = body.add(Box("torso", (4, 4, 4))).at((-2, 0, -2))
            if tufted:
                body.add(Box("tuft", (2, 2, 0))).attach(torso, "top")
            return m
        plain, tufted, plain_again = build(False), build(True), build(False)
        self.assertEqual(len(plain.boxes()), 1)
        self.assertEqual(len(tufted.boxes()), 2)
        self.assertEqual(plain.data(), plain_again.data())


class SiblingModules(unittest.TestCase):
    SCRIPT = (
        "from brutalvanilla.build import Box, Model, Part\n"
        "import texture\n\n"
        "def build():\n"
        "    m = Model(texture.NAME)\n"
        "    m.add(Part('body', pivot=(0, 0, 0))).add(Box('torso', (2, 2, 2))).at((0, 0, 0))\n"
        "    return m\n")

    def test_each_mob_imports_its_own_texture(self):
        with tempfile.TemporaryDirectory() as d:
            for mob in ("fox", "owl"):
                folder = Path(d) / mob
                folder.mkdir()
                (folder / "build.py").write_text(self.SCRIPT, encoding="utf-8")
                (folder / "texture.py").write_text(f"NAME = {mob!r}\n", encoding="utf-8")
            path = list(sys.path)
            names = [run_script(Path(d) / mob / "build.py").name for mob in ("fox", "owl", "fox")]
            self.assertEqual(names, ["fox", "owl", "fox"])
            self.assertEqual(sys.path, path)
            self.assertNotIn("texture", sys.modules)

    def test_an_edit_of_the_same_size_in_the_same_second_is_seen(self):
        with tempfile.TemporaryDirectory() as d, mock.patch.object(sys, "dont_write_bytecode", False):
            folder = Path(d) / "fox"
            folder.mkdir()
            (folder / "build.py").write_text(self.SCRIPT, encoding="utf-8")
            texture = folder / "texture.py"
            texture.write_text("NAME = 'fox'\n", encoding="utf-8")
            stamp = texture.stat()
            self.assertEqual(run_script(folder / "build.py").name, "fox")
            texture.write_text("NAME = 'owl'\n", encoding="utf-8")                 # the same size
            os.utime(texture, ns=(stamp.st_atime_ns, stamp.st_mtime_ns))         # and the same time
            self.assertEqual(run_script(folder / "build.py").name, "owl")
            self.assertFalse((folder / "__pycache__").exists())


if __name__ == "__main__":
    unittest.main()
