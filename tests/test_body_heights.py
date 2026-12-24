"""How deep an animal floats comes from its model, not from its box."""
import unittest

import helpers  # noqa: F401  (puts tools/ on the path)

import body_heights
from bb2java import KF, Animation, Channel
from body_heights import Box


def box(*bones, low, high):
    return Box(list(bones), (high[1] - low[1]) * (high[2] - low[2]), (0, low[1], low[2]), (0, high[1], high[2]))


class WaterlineTests(unittest.TestCase):
    LEG = box("body", "leg_left", low=(0, 0, 4), high=(0, 4, 6))
    BODY = box("body", low=(0, 4, 0), high=(0, 12, 16))

    def head(self, top):
        return box("body", "head", low=(0, top - 3, -6), high=(0, top, 0))

    def test_nostrils_stay_out(self):
        self.assertEqual(body_heights.waterline([self.LEG, self.BODY, self.head(10)], False), 9)

    def test_the_nostrils_are_at_the_very_front(self):
        # A skull that begins close behind the muzzle and stands higher.
        skull = box("body", "head", low=(0, 9, -5), high=(0, 16, 0))
        self.assertEqual(body_heights.waterline([self.LEG, self.BODY, self.head(10), skull], False), 9)

    def test_a_clip_turns_the_head_as_the_game_does(self):
        # The game gets the clip's values; round x and y they run against the model's own.
        head = Channel("head", "rotation", [KF(0, (10, 4, 2), (10, 4, 2), "linear", None)])
        self.assertEqual(body_heights.mean_pose(Animation("swim", 1, "loop", [head])), {("head", "rotation"): (-10, -4, 2)})

    def test_the_back_stays_out_under_a_high_head(self):
        self.assertEqual(body_heights.waterline([self.LEG, self.BODY, self.head(20)], False), 11)

    def test_half_the_body_is_under_with_a_low_head(self):
        self.assertEqual(body_heights.waterline([self.LEG, self.BODY, self.head(5)], False), 8)

    def test_a_bird_floats_high(self):
        self.assertAlmostEqual(body_heights.waterline([self.LEG, self.BODY, self.head(20)], True), 4 + 8 / 3)

    def test_an_otter_has_more_than_its_legs_under(self):
        # Its box is 7 pixels high and its legs 2.
        self.assertAlmostEqual(body_heights.afloat("eurasian_otter") * 16, 4.8, delta=0.3)

    def test_only_a_bird_of_the_shallows_wades_to_its_belly(self):
        # Its back is 10.6 pixels up and its box 17.6.
        self.assertAlmostEqual(body_heights.belly("heron") * 16, 4.8, delta=0.3)
        self.assertIsNone(body_heights.belly("golden_eagle"))
        self.assertIsNone(body_heights.belly("bear"))

    def test_a_strike_reaches_as_far_as_its_lunge(self):
        # The snout is 1.5 blocks ahead of the middle at rest, and the bite lunges.
        self.assertAlmostEqual(body_heights.strike("crocodile"), 1.76, delta=0.02)

    def test_what_is_foremost_strikes(self):
        # Tusks, not the head behind them.
        self.assertAlmostEqual(body_heights.strike("african_bush_elephant"), 3.55, delta=0.02)

    def test_a_strike_goes_on_with_its_travel(self):
        # 3.20 blocks to the snout, and 1.5 forward.
        self.assertAlmostEqual(body_heights.strike("orca"), 4.70, delta=0.02)

    def test_one_without_a_strike_has_none(self):
        self.assertIsNone(body_heights.strike("alpine_marmot"))


class MouthTests(unittest.TestCase):
    def test_a_bill_swept_over_the_bed_hangs_below_the_feet(self):
        self.assertAlmostEqual(body_heights.mouth("platypus") * 16, 2.2, delta=0.1)

    def test_the_tusks_of_a_walrus_touch_the_bed_by_its_belly(self):
        self.assertAlmostEqual(body_heights.mouth("walrus") * 16, 1.0, delta=0.1)

    def test_one_that_snaps_or_waits_in_open_water_has_none(self):
        for mob in ("orca", "great_white_shark", "northern_pike", "crocodile"):
            self.assertIsNone(body_heights.mouth(mob), mob)


if __name__ == "__main__":
    unittest.main()
