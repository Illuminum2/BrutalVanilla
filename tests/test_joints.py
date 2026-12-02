import math
import unittest
from pathlib import Path

import numpy as np
from helpers import BEAR

from brutalvanilla import bbmodel, geometry, joints, render

ERROR = joints.SPACING / math.sqrt(2)          # the stated sampling error of gap and penetration


def model(parts: dict):
    """parts: name -> (pivot, [(from, to)]); every group at the root."""
    elements, groups, outliner = [], [], []
    for name, (pivot, cubes) in parts.items():
        children = []
        for i, (lo, hi) in enumerate(cubes):
            uuid = f"{name}-{i}"
            elements.append({"name": name if i == 0 else f"{name}{i}", "uuid": uuid, "type": "cube",
                             "from": list(lo), "to": list(hi), "origin": list(pivot)})
            children.append(uuid)
        groups.append({"name": name, "uuid": name, "origin": list(pivot)})
        outliner.append({"uuid": name, "children": children})
    data = {"meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
            "elements": elements, "groups": groups, "outliner": outliner}
    return bbmodel.parse(data, Path("test.bbmodel"))


def turned(name, axis, degrees):
    rot = np.zeros(3)
    rot[axis] = degrees
    return {name: (rot, np.zeros(3), np.ones(3))}


def contact(m, offsets=None):
    boxes = joints.boxes(m)
    joints.pose(m, boxes, offsets)
    return joints.Contact(*boxes)


A = ((0, 0, 0), (4, 4, 4))


class Contacts(unittest.TestCase):
    def test_gap_between_apart_boxes(self):
        c = contact(model({"a": ((0, 0, 0), [A]), "b": ((0, 0, 0), [((5, 0, 0), (9, 4, 4))])}))
        self.assertAlmostEqual(c.gap, 1.0)
        self.assertEqual(c.depth, 0.0)
        self.assertFalse(c.touching)

    def test_overlap_depth(self):
        c = contact(model({"a": ((0, 0, 0), [A]), "b": ((0, 0, 0), [((3, 1, 1), (7, 3, 3))])}))
        self.assertAlmostEqual(c.depth, 1.0)
        self.assertEqual(c.gap, 0.0)

    def test_flush_boxes_touch(self):
        c = contact(model({"a": ((0, 0, 0), [A]), "b": ((0, 0, 0), [((4, 0, 0), (8, 4, 4))])}))
        self.assertTrue(c.touching)
        self.assertAlmostEqual(c.depth, 0.0)

    def test_hinge_on_the_shared_edge_opens_no_gap(self):
        m = model({"a": ((0, 0, 0), [A]), "b": ((4, 0, 0), [((4, 0, 0), (8, 4, 4))])})
        c = contact(m, turned("b", 2, -30))     # b swings away from a about their shared bottom edge
        self.assertTrue(c.touching)
        self.assertAlmostEqual(c.gap, 0.0)
        # The other way b's side face cuts into a: the deepest point of its edge from (4, 0) to
        # (2, 3.46) lies at min(2s, 4 - 3.46s), 1.46 texels from a's nearest face.
        c = contact(m, turned("b", 2, 30))
        self.assertAlmostEqual(c.depth, 4 / (1 + math.sqrt(3)), delta=ERROR)

    def test_hinge_with_the_pivot_off_the_edge_opens_a_gap(self):
        m = model({"a": ((0, 0, 0), [A]), "b": ((6, 0, 0), [((4, 0, 0), (8, 4, 4))])})
        c = contact(m, turned("b", 2, -30))     # b's corner (4, 0) moves to (6 - 2 cos 30, 2 sin 30)
        self.assertAlmostEqual(c.gap, 2 - 2 * math.cos(math.radians(30)), delta=1e-9)
        self.assertFalse(c.touching)

    def test_scan_and_sweep_report_the_off_pivot_gap(self):
        rest = joints.Rest(model({"a": ((0, 0, 0), [A]), "b": ((6, 0, 0), [((4, 0, 0), (8, 4, 4))])}))
        self.assertEqual(len(rest.joints), 1)
        worst, others = joints.scan(rest, [("1", turned("b", 2, -30)), ("2", turned("b", 2, -10))])
        gap, pen, _ = worst[id(rest.joints[0])]
        self.assertAlmostEqual(gap.value, 2 - 2 * math.cos(math.radians(30)))
        self.assertEqual(gap.when, "1")
        self.assertEqual(others, {})
        text = "\n".join(joints.sweep_report(rest, 30))
        self.assertIn("z roll", text)
        self.assertIn("0.27 at -30, a", text)


class Rest(unittest.TestCase):
    def test_buried_and_floating(self):
        rest = joints.Rest(model({"a": ((0, 0, 0), [A]), "b": ((0, 0, 0), [((1, 1, 1), (2, 2, 2))]),
                                  "c": ((0, 0, 0), [((10, 0, 0), (12, 2, 2))])}))
        self.assertEqual([(a.label, b.label) for a, b in rest.buried], [("b", "a")])
        self.assertEqual([p.name for p in rest.floating], ["c"])
        text = "\n".join(joints.rest_report(rest, "test"))
        self.assertIn("floating parts (no cube touches another part's cube): c", text)
        self.assertIn("buried cubes (entirely inside another cube): b in a", text)

    def test_contact_area_is_the_cross_section(self):
        rest = joints.Rest(model({"a": ((0, 0, 0), [A]), "b": ((0, 0, 0), [((1, 3, 1), (3, 9, 4))])}))
        self.assertAlmostEqual(rest.joints[0].contact_area, 2 * 3)


class Bear(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)

    def test_matrices_match_the_posed_quads(self):
        walk = next(a for a in self.model.animations if a.name.endswith("walk"))
        offsets = geometry.pose_offsets(walk, 0.3)
        boxes = {id(b.cube): b for b in joints.boxes(self.model)}
        joints.pose(self.model, list(boxes.values()), offsets)
        rest = {id(q.cube): [] for q in geometry.posed_quads(self.model)}
        for cube in self.model.cubes:
            rest[id(cube)] = geometry.cube_quads(cube)
        for posed in geometry.posed_quads(self.model, offsets):
            r = next(q for q in rest[id(posed.cube)] if q.face == posed.face)
            np.testing.assert_allclose(boxes[id(posed.cube)].world(r.points), posed.points, atol=1e-9)

    def test_rest_joints(self):
        text = "\n".join(joints.rest_report(joints.Rest(self.model), "bear.bbmodel"))
        self.assertRegex(text, r"front_leg_right - body/chest +overlap 1 +contact 24")
        self.assertIn("floating parts (no cube touches another part's cube): none", text)


class Distance(unittest.TestCase):
    def test_pixels_per_block(self):
        # 1080 / (2 d tan 35 deg)
        self.assertEqual([round(render.pixels_per_block(d), 1) for d in render.DISTANCES],
                         [192.8, 96.4, 48.2, 24.1])

    def test_sheet_is_deterministic_and_small(self):
        m = bbmodel.load(BEAR)
        a, b = render.distance_sheet(m, "bear"), render.distance_sheet(m, "bear")
        self.assertTrue(np.array_equal(np.array(a), np.array(b)))
        self.assertLess(a.size[0] * a.size[1], 600_000)


if __name__ == "__main__":
    unittest.main()
