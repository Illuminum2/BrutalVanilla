"""The order in which the kit draws a model's boxes where two lie in one plane (`bb2java.draw_order`)."""
import unittest

import helpers  # noqa: F401  (puts the tools on the path)

import bb2java
from bb2java import Cube, Group, Model


def box(low, high, inflate=0.0):
    return Cube("box", low, high, (0, 0), inflate=inflate)


def order(*roots):
    return bb2java.draw_order(Model(64, 64, list(roots)))


class DrawOrderTests(unittest.TestCase):
    def body(self, *children, inflate=0.0):
        return Group("body", cubes=[box((0, 8, 0), (10, 18, 20), inflate)], children=list(children))

    def test_a_part_comes_before_the_parts_in_it(self):
        self.assertEqual({"body": [0], "leg": [1]}, order(self.body(Group("leg", cubes=[box((0, 0, 0), (3, 9, 3))]))))

    def test_a_box_that_grows_comes_first(self):
        leg = Group("leg", cubes=[box((0, 0, 0), (3, 9, 3), 0.05)])
        self.assertEqual({"body": [1], "leg": [0]}, order(self.body(leg)))

    def test_boxes_far_apart_share_a_place(self):
        legs = [Group(name, cubes=[box((0, 0, z), (3, 9, z + 3))]) for name, z in (("front", 0), ("hind", 17))]
        self.assertEqual({"body": [0], "front": [1], "hind": [1]}, order(self.body(*legs)))

    def test_boxes_that_may_come_to_meet_do_not(self):
        legs = [Group(name, cubes=[box((0, 0, z), (3, 9, z + 3))]) for name, z in (("front", 0), ("hind", 6))]
        self.assertEqual({"body": [0], "front": [1], "hind": [2]}, order(self.body(*legs)))

    def test_a_turned_part_counts_where_it_lies(self):
        def tail(turn):
            return Group("tail", origin=(5, 18, 20), rotation=(turn, 0, 0), cubes=[box((4, 18, 26), (6, 20, 40))])
        self.assertEqual([0], order(self.body(tail(0)))["tail"])
        self.assertEqual([1], order(self.body(tail(180)))["tail"])


if __name__ == "__main__":
    unittest.main()
