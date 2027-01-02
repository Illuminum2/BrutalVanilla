"""The hair's breadth that keeps two boxes in one plane from flickering in the game."""
import unittest

import helpers  # noqa: F401

from brutalvanilla import build, geometry, planes


def model(leg_side=0, moves=True):
    m = build.Model("block")
    body = m.add(build.Part("body", pivot=(0, 10, 0)))
    body.add(build.Box("torso", (8, 6, 12)).at((-4, 6, -6)))
    leg = body.add(build.Part("leg_left", pivot=(-3, 8, 0)))
    leg.add(build.Box("leg_left", (2, 8, 2)).at((-4 + leg_side, 0, -1)))
    if moves:
        walk = m.animation("walk", 1.0)
        for time, turn in ((0, 0), (0.5, 30), (1, 0)):
            walk.key("leg_left", "rotation", time, (turn, 0, 0))
    return m


class PlanesTest(unittest.TestCase):
    def test_a_flush_leg_shares_a_plane(self):
        self.assertIn(("leg_left", "torso"), planes.shared(geometry.posed_quads(model(moves=False).read())))

    def test_one_of_the_two_grows(self):
        read = model(moves=False).read()
        grown = planes.growth(read)
        self.assertEqual(len(grown), 1)
        for cube in read.cubes:
            cube.inflate = grown.get(cube.name, 0.0)
        self.assertEqual(planes.shared(geometry.posed_quads(read)), {})

    def test_it_stays_in_front_while_the_leg_swings(self):
        read = model().read()
        grown = planes.growth(read)
        for cube in read.cubes:
            cube.inflate = grown.get(cube.name, 0.0)
        for offsets in geometry.poses_over(read.animations[0], [0.2, 0.5]):
            self.assertEqual(planes.shared(geometry.posed_quads(read, offsets)), {})

    def test_an_inset_leg_leaves_the_boxes_alone(self):
        self.assertEqual(planes.growth(model(leg_side=1, moves=False).read()), {})

    def test_boxes_side_by_side_do_not_grow_alike(self):
        m = build.Model("block")
        for side, name in ((-4, "front"), (0, "back")):                   # level tops that touch at x = 0
            part = m.add(build.Part(name, pivot=(side, 10, 0)))
            part.add(build.Box(name, (4, 6, 12)).at((side, 6, -6)))
            part.add(build.Box(f"{name}_strap", (2, 6, 2)).at((side + 1, 6, -1)))
        grown = planes.growth(m.read())
        self.assertNotEqual(grown.get("front", 0), grown.get("back", 0))


if __name__ == "__main__":
    unittest.main()
