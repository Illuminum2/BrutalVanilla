import json
import unittest

import numpy as np
from helpers import BEAR

from brutalvanilla import bbmodel, geometry, render
from brutalvanilla.build import Box, Model, Part


def quad(cube, face):
    return next(q for q in geometry.cube_quads(cube) if q.face == face)


def uv_at(q, point):
    """The UV of the quad's corner at a point."""
    i = int(np.argmin(np.linalg.norm(q.points - np.array(point), axis=1)))
    return tuple(q.uvs[i])


class BoxUV(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)
        cls.raw = json.loads(BEAR.read_text(encoding="utf-8"))
        cls.cubes = {c.name: c for c in cls.model.cubes}

    def test_rectangles_match_blockbench(self):
        # Blockbench stores the face UVs it computed from the box-UV offset; ours must agree.
        for element, cube in zip(self.raw["elements"], self.model.cubes):
            rects = geometry.face_rects(cube)
            for face, data in element["faces"].items():
                u0, v0, u1, v1 = data["uv"]
                with self.subTest(cube=cube.name, face=face):
                    self.assertEqual((min(u0, u1), min(v0, v1), max(u0, u1), max(v0, v1)), rects[face])

    def test_quads_use_their_rectangles(self):
        for cube in self.model.cubes:
            for q in geometry.cube_quads(cube):
                self.assertEqual(q.rect, geometry.face_rects(cube)[q.face], (cube.name, q.face))

    def test_front_face_orientation(self):
        # Skull (-4..4, 14..22, -16..-9), offset (64, 24), depth 7: the front's top-left texel
        # (64+7, 24+7) as seen from the front lies at the bear's right (+x) top corner.
        q = quad(self.cubes["skull"], "north")
        self.assertEqual(uv_at(q, (4, 22, -16)), (71.0, 31.0))
        self.assertEqual(uv_at(q, (-4, 14, -16)), (79.0, 39.0))
        np.testing.assert_array_equal(q.normal, (0, 0, -1))

    def test_top_face_orientation(self):
        # The top's first row is at the back (+z), its last row at the front edge.
        q = quad(self.cubes["snout"], "up")          # (-2..2, 14..17, -20..-16), offset (94, 24), depth 4
        self.assertEqual(uv_at(q, (2, 17, -16)), (98.0, 24.0))
        self.assertEqual(uv_at(q, (-2, 17, -20)), (102.0, 28.0))

    def test_side_faces(self):
        q = quad(self.cubes["rump"], "east")         # +x side, rectangle (50, 11)-(61, 21)
        self.assertEqual(uv_at(q, (7, 20, 12)), (50.0, 11.0))   # seen from +x, the back is on the left
        q = quad(self.cubes["rump"], "west")
        self.assertEqual(uv_at(q, (-7, 20, 1)), (75.0, 11.0))

    def test_mirror(self):
        cube = self.cubes["rump"]
        mirrored = bbmodel.Cube(**{**cube.__dict__, "mirror": True})
        east = quad(mirrored, "east")
        # Mirrored, the +x side shows the rectangle the -x side had, flipped left to right.
        self.assertEqual(east.rect, geometry.face_rects(cube)["west"])
        np.testing.assert_array_equal(east.normal, (1, 0, 0))
        self.assertTrue(np.all(east.points[:, 0] == 7))
        front = quad(mirrored, "north")
        self.assertEqual(uv_at(front, (-7, 20, 1)), (61.0, 11.0))

    def test_inflate_keeps_uv(self):
        cube = bbmodel.Cube(**{**self.cubes["tail"].__dict__, "inflate": 0.5})
        q = quad(cube, "north")
        self.assertEqual(q.rect, geometry.face_rects(self.cubes["tail"])["north"])
        self.assertAlmostEqual(q.points[:, 0].max() - q.points[:, 0].min(), 3.0)


def keyframes(*items):
    return [bbmodel.Keyframe("rotation", t, interp, [(float(v), 0.0, 0.0)]) for t, v, interp in items]


class Interpolation(unittest.TestCase):
    def value(self, ks, t):
        return float(geometry._channel_value(ks, t)[0])

    def test_linear(self):
        ks = keyframes((0, 0, "linear"), (1, 10, "linear"))
        self.assertAlmostEqual(self.value(ks, 0.25), 2.5)

    def test_holds_outside(self):
        ks = keyframes((0.5, 4, "linear"), (1, 10, "linear"))
        self.assertEqual(self.value(ks, 0), 4)
        self.assertEqual(self.value(ks, 3), 10)

    def test_catmull_rom(self):
        ks = keyframes((0, 0, "catmullrom"), (1, 10, "catmullrom"), (2, 0, "catmullrom"), (3, 10, "catmullrom"))
        self.assertAlmostEqual(self.value(ks, 1), 10)
        # Mth.catmullrom(0.5, 0, 10, 0, 10) for the segment 1..2.
        self.assertAlmostEqual(self.value(ks, 1.5), 5.0)
        self.assertAlmostEqual(self.value(ks, 0.5), float(geometry.catmull_rom(0.5, 0, 0, 10, 0)))

    def test_segment_uses_next_keyframe_mode(self):
        ks = keyframes((0, 0, "catmullrom"), (1, 10, "linear"), (2, 0, "catmullrom"))
        self.assertAlmostEqual(self.value(ks, 0.5), 5.0)            # linear: the end keyframe decides
        self.assertNotAlmostEqual(self.value(ks, 1.25), 7.5)        # catmull-rom

    def test_two_data_points(self):
        ks = [bbmodel.Keyframe("rotation", 0, "linear", [(0.0, 0.0, 0.0)]),
              bbmodel.Keyframe("rotation", 1, "linear", [(10.0, 0.0, 0.0), (20.0, 0.0, 0.0)]),
              bbmodel.Keyframe("rotation", 2, "linear", [(20.0, 0.0, 0.0)])]
        self.assertAlmostEqual(self.value(ks, 0.5), 5.0)            # towards the pre value
        self.assertAlmostEqual(self.value(ks, 1.5), 20.0)           # from the post value

    def test_sample_times(self):
        model = bbmodel.load(BEAR)
        walk = next(a for a in model.animations if a.name.endswith("walk"))
        rear = next(a for a in model.animations if a.name.endswith("rear"))
        self.assertEqual(geometry.sample_times(walk, 4), [0, 0.3, 0.6, 0.8999999999999999])
        self.assertEqual(geometry.sample_times(rear, 3), [0, 1.5, 3])


class Posing(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)

    def extent(self, offsets, cube, axis):
        pts = np.concatenate([q.points for q in geometry.posed_quads(self.model, offsets) if q.cube.name == cube])
        return pts[:, axis].min(), pts[:, axis].max()

    def test_rest_feet_on_ground(self):
        pts = np.concatenate([q.points for q in geometry.posed_quads(self.model)])
        self.assertEqual(pts[:, 1].min(), 0)

    def test_positive_x_rotation_lifts_the_front(self):
        # The rear animation turns the body +62 degrees about x at the hind hips; the
        # snout (a child of body through head) must go up, the hind legs stay.
        z, o = np.zeros(3), np.ones(3)
        offsets = {"body": (np.array([62.0, 0, 0]), z, o)}
        self.assertGreater(self.extent(offsets, "snout", 1)[0], self.extent({}, "snout", 1)[0] + 15)
        self.assertEqual(self.extent(offsets, "hind_leg_left", 1), self.extent({}, "hind_leg_left", 1))

    def test_positive_x_rotation_swings_a_leg_forward(self):
        z, o = np.zeros(3), np.ones(3)
        offsets = {"front_leg_right": (np.array([18.0, 0, 0]), z, o)}
        # The foot moves towards -z, where the head is.
        self.assertLess(self.extent(offsets, "front_leg_right", 2)[0], self.extent({}, "front_leg_right", 2)[0] - 2)

    def test_position_and_scale(self):
        z, o = np.zeros(3), np.ones(3)
        moved = {"tail": (z, np.array([0, 2.0, 0]), o)}
        self.assertEqual(self.extent(moved, "tail", 1)[0], self.extent({}, "tail", 1)[0] + 2)
        scaled = {"tail": (z, z, np.array([2.0, 1, 1]))}
        lo, hi = self.extent(scaled, "tail", 0)
        self.assertAlmostEqual(hi - lo, 4.0)

    def test_y_rotation_turns_the_head_left(self):
        # Right-handed about y: positive y turns the snout (at -z) towards -x, the bear's left.
        z, o = np.zeros(3), np.ones(3)
        turned = {"head": (np.array([0, 30.0, 0]), z, o)}
        lo, hi = self.extent(turned, "snout", 0)
        self.assertLess(lo + hi, 0)   # the snout (at -z) swings towards -x


class Stacks(unittest.TestCase):
    """A stack of transforms gives the very numbers of the single ones: a check must not depend on the batching."""

    def test_rotations(self):
        angles = np.r_[np.random.default_rng(1).uniform(-400, 400, (200, 3)), [(0, 90, -180), (-0.0, 30, 270)]]
        single = np.array([geometry.rotation(*a) for a in angles])
        self.assertEqual(geometry.rotations(angles).tobytes(), single.tobytes())

    def test_cube_matrices(self):
        model = bbmodel.load(BEAR)
        for animation in model.animations:
            times = geometry.sample_times(animation, 7)
            stacked = geometry.cube_matrices(model, geometry.stacked_poses(animation, times))
            for i, t in enumerate(times):
                for (_, many), (cube, one) in zip(
                        stacked, geometry.cube_matrices(model, geometry.pose_offsets(animation, t)), strict=True):
                    self.assertEqual((many[i] if many.ndim == 3 else many).tobytes(), one.tobytes(), cube.name)


class Notation(unittest.TestCase):
    """The rotation notation of the review page and the notes: what a positive pitch, yaw and roll do."""

    PIVOT = (0, 10, 0)
    NOSE, RIGHT = (0, 10, -8), (8, 10, 0)       # in front of the pivot (-z), on the mob's right (+x)

    def test_positive_turns_go_where_the_words_say(self):
        nose_up = geometry.turned(self.NOSE, self.PIVOT, "pitch", 10)
        self.assertGreater(nose_up[1], 10)                                     # pitch +: nose up
        nose_left = geometry.turned(self.NOSE, self.PIVOT, "yaw", 10)
        self.assertLess(nose_left[0], 0)                                       # yaw +: nose to the mob's left (-x)
        right_up = geometry.turned(self.RIGHT, self.PIVOT, "roll", 10)
        self.assertGreater(right_up[1], 10)                                    # roll +: right side up
        self.assertEqual([geometry.NOTATION[n][0] for n in ("pitch", "yaw", "roll")], [0, 1, 2])

    def test_positive_is_counter_clockwise_seen_from_the_side_named(self):
        views = {"the mob's right": "right", "above": "top", "behind": "back"}
        for name, (axis, _, side) in geometry.NOTATION.items():
            right, up, _ = render.view_basis(views[side])
            point = np.array(self.PIVOT, float) + np.roll([0, 6.0, 3.0], axis)   # off the axis
            a, b = (np.array([p @ right, p @ up]) - [np.array(self.PIVOT) @ right, np.array(self.PIVOT) @ up]
                    for p in (point, geometry.turned(point, self.PIVOT, name, 10)))
            self.assertGreater(a[0] * b[1] - a[1] * b[0], 0, name)          # screen y up: positive cross is ccw

    def test_builder_and_animation_turn_the_same_way(self):
        model = Model("probe")
        for name, (axis, _, _) in geometry.NOTATION.items():
            degrees = [0, 0, 0]
            degrees[axis] = 10
            part = model.add(Part(f"rest_{name}", pivot=self.PIVOT, rotation=degrees))
            part.add(Box(f"rest_{name}", (1, 1, 1))).at((0, 10, -8))
            model.add(Part(f"moved_{name}", pivot=self.PIVOT)).add(Box(f"moved_{name}", (1, 1, 1))).at((0, 10, -8))
            model.animation(name, 1).key(f"moved_{name}", "rotation", 0, degrees)
        read = model.read()
        for name in geometry.NOTATION:
            animation = next(a for a in read.animations if a.name.endswith(name))
            moved = {c.name: m for c, m in geometry.cube_matrices(read, geometry.pose_offsets(animation, 0))}
            corner = np.array([0, 10, -8, 1.0])
            want = geometry.turned(corner[:3], self.PIVOT, name, 10)
            for cube, matrix in geometry.cube_matrices(read):
                if cube.name == f"rest_{name}":
                    np.testing.assert_allclose((matrix @ corner)[:3], want, atol=1e-9, err_msg=name)
                if cube.name == f"moved_{name}":
                    np.testing.assert_allclose((moved[cube.name] @ corner)[:3], want, atol=1e-9, err_msg=name)


if __name__ == "__main__":
    unittest.main()
