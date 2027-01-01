"""Climb and hang clips are flat, like a gait of the ground: the game turns the whole animal to the bark or branch."""
import unittest

import numpy as np
from helpers import ROOT

from brutalvanilla import bbmodel, geometry

MOBS = ["bear", "brown_throated_sloth", "domestic_cat", "eurasian_lynx", "lion", "ocelot", "red_squirrel", "tiger"]
GROUND = 0.05                                  # texels a paw may miss the bark by
CLAW = 0.15                                    # the same for each claw in a hang, between its keys
LIMBS = {"arm right": {"front_leg_right", "claws_right"}, "arm left": {"front_leg_left", "claws_left"},
         "leg right": {"hind_leg_right", "hind_claws_right"}, "leg left": {"hind_leg_left", "hind_claws_left"}}
PITCH = 5.0                                    # degrees the body may sway


def climbs(mob, clip="climb"):
    for path in sorted((ROOT / "mobs" / mob).glob("*.bbmodel")):
        model = bbmodel.load(path)
        for anim in model.animations:
            if anim.name.split(".")[-1] == clip:
                yield path.name, model, anim


class ClimbClip(unittest.TestCase):
    def test_paws_are_on_the_bark(self):
        """At every moment something grips at the height of the ground, and nothing goes into the bark."""
        for mob in MOBS:
            for clip in [*climbs(mob), *climbs(mob, "scramble")]:
                self.grips(*clip, GROUND)

    def test_claws_hold_the_branch_in_a_hang(self):
        """Every limb by itself, all the time."""
        for name, model, anim in climbs("brown_throated_sloth", "hang"):
            for limb in LIMBS:
                self.grips(name, model, anim, CLAW, limb)

    def grips(self, name, model, anim, miss, limb=None):
        lows = [min(q.points[:, 1].min() for q in geometry.posed_quads(model, offsets)
                    if limb is None or q.cube.name in LIMBS[limb])
                for offsets in geometry.poses_over(anim, geometry.sample_times(anim, 24))]
        with self.subTest(name, limb=limb):
            self.assertLess(np.abs(lows).max(), miss)

    def test_body_lies_along_the_bark(self):
        for mob in MOBS:
            for name, _, anim in climbs(mob):
                pitches = [abs(offsets["body"][0][0]) for offsets in geometry.poses_over(anim, geometry.sample_times(anim, 24))
                           if "body" in offsets]
                with self.subTest(name):
                    self.assertLess(max(pitches, default=0.0), PITCH)


if __name__ == "__main__":
    unittest.main()
