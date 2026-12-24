"""A climb clip is flat, like a gait of the ground: the game turns the whole animal to the bark."""
import unittest

import numpy as np
from helpers import ROOT

from brutalvanilla import bbmodel, geometry

MOBS = ["bear", "brown_throated_sloth", "red_squirrel"]
GROUND = 0.05                                  # texels a paw may miss the bark by
PITCH = 5.0                                    # degrees the body may sway


def climbs(mob):
    for path in sorted((ROOT / "mobs" / mob).glob("*.bbmodel")):
        model = bbmodel.load(path)
        for anim in model.animations:
            if anim.name.split(".")[-1] == "climb":
                yield path.name, model, anim


class ClimbClip(unittest.TestCase):
    def test_paws_are_on_the_bark(self):
        """At every moment something grips at the height of the ground, and nothing goes into the bark."""
        for mob in MOBS:
            for name, model, anim in climbs(mob):
                lows = [min(q.points[:, 1].min() for q in geometry.posed_quads(model, offsets))
                        for offsets in geometry.poses_over(anim, geometry.sample_times(anim, 24))]
                with self.subTest(name):
                    self.assertLess(np.abs(lows).max(), GROUND)

    def test_body_lies_along_the_bark(self):
        for mob in MOBS:
            for name, _, anim in climbs(mob):
                pitches = [abs(offsets["body"][0][0]) for offsets in geometry.poses_over(anim, geometry.sample_times(anim, 24))
                           if "body" in offsets]
                with self.subTest(name):
                    self.assertLess(max(pitches, default=0.0), PITCH)


if __name__ == "__main__":
    unittest.main()
