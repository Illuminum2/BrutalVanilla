"""How deep an animal floats comes from its model, not from its box."""
import unittest

import helpers  # noqa: F401  (puts tools/ on the path)

import body_heights
import lab_species
from bb2java import KF, Animation, Channel
from body_heights import Box
from helpers import ROOT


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

    def test_every_land_animal_swims_with_its_nose_out(self):
        """In each of its forms, with the head raised as the game does it; a horn or a trunk is no nose."""
        no_nose = (*body_heights.CROWN, "trunk")
        for folder in sorted((ROOT / "mobs").iterdir()):
            if not (folder / "behaviour.toml").is_file():
                continue
            mob = folder.name
            try:
                kind = lab_species.compile_any(mob)[0]
            except ValueError:
                continue
            if not lab_species.lives_ashore(mob, kind):
                continue
            follows = body_heights.plan_profile(mob).get("young", {}).get("follows")
            for form in ["main"] + [f.stem[len(mob) + 1:] for f in folder.glob(f"{mob}_*.bbmodel")]:
                with self.subTest(mob=mob, form=form):
                    model = body_heights.load(mob, form)
                    line = body_heights.afloat(mob, form if form == "young" else "main") * 16
                    pose = body_heights.raised(body_heights.swim_pose(model), lab_species.head_raise(mob, kind, form, follows))
                    head = [c for c in body_heights.boxes(model, pose)
                            if "head" in c.bones and not any(part in bone for bone in c.bones for part in no_nose)]
                    front = min(c.low[2] for c in head)
                    self.assertGreaterEqual(max(c.high[1] for c in head if c.low[2] < front + 2.5), line + 1.5)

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
        self.assertAlmostEqual(body_heights.strike("african_bush_elephant"), 3.75, delta=0.02)

    def test_a_strike_goes_on_with_its_travel(self):
        # 3.20 blocks to the snout, and 1.5 forward.
        self.assertAlmostEqual(body_heights.strike("orca"), 4.70, delta=0.02)

    def test_a_kick_behind_reaches_back_to_the_hooves(self):
        # The hind hooves flung out, past the tail; the horse has no strike forward.
        self.assertAlmostEqual(body_heights.kick("horse"), 1.42, delta=0.02)
        self.assertIsNone(body_heights.strike("horse"))
        self.assertIsNone(body_heights.kick("crocodile"))

    def test_a_mouth_is_where_the_clip_holds_it(self):
        # Over its loop: the elephant's trunk swings up, the giraffe's head stays in the crown, the rabbit's at the ground.
        low, high = body_heights.eating("african_bush_elephant", ["browse"])["browse"]
        self.assertAlmostEqual(high.height, 3.32, delta=0.05)
        self.assertAlmostEqual(high.ahead, 4.03, delta=0.05)
        self.assertLess(low.height, 0.5)
        low, _ = body_heights.eating("reticulated_giraffe", ["browse"])["browse"]
        self.assertGreater(low.height, 4)
        _, high = body_heights.eating("european_rabbit", ["graze"])["graze"]
        self.assertLess(high.height, 0.3)

    def test_a_climber_lies_low_on_the_bark(self):
        # The bear's body is 3 pixels lower than on its feet, its underside 9 up there and 12 either way of its middle.
        grip = body_heights.grip("bear")
        self.assertAlmostEqual(grip.underside * 16, 6, delta=0.1)
        self.assertAlmostEqual(grip.hips * 16, 12, delta=0.1)
        for leg, ahead in ((grip.front, 8), (grip.hind, -8)):
            self.assertAlmostEqual(leg.ahead * 16, ahead, delta=0.3)
            self.assertAlmostEqual(leg.height * 16, 7, delta=0.3)
            self.assertAlmostEqual(leg.length * 16, 10, delta=0.1)
        self.assertIsNone(body_heights.grip("horse"))

    def test_one_without_a_strike_has_none(self):
        self.assertIsNone(body_heights.strike("alpine_marmot"))


class MouthTests(unittest.TestCase):
    def test_a_bill_swept_over_the_bed_reaches_below_the_feet(self):
        # SwimDriver sets the depth of the body by the tip of the bill.
        self.assertAlmostEqual(body_heights.grub("platypus") * 16, 1.3, delta=0.1)

    def test_the_tusks_of_a_walrus_touch_the_bed_by_its_belly(self):
        self.assertAlmostEqual(body_heights.grub("walrus") * 16, 0.4, delta=0.1)

    def test_one_that_snaps_or_waits_in_open_water_has_none(self):
        for mob in ("orca", "great_white_shark", "northern_pike", "crocodile"):
            self.assertIsNone(body_heights.grub(mob), mob)


if __name__ == "__main__":
    unittest.main()
