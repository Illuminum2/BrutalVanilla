"""A hunter's carry comes from its real plan (#450)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import carry_plan

CAT = ROOT / "mobs/domestic_cat/behaviour.toml"


def carry(place, zone, speed, within="null"):
    return f'new CarryKill("carry", new GroundRestPlace("{place}", "{zone}"), new Gait("walk", {speed}F), {within})'


REAL = {
    "domestic_cat": carry("cover", "ground", 0.4),
    "ocelot": carry("cover", "ground", 0.4),
    "eurasian_lynx": carry("cover", "ground", 0.5),
    "tiger": carry("cover", "ground", 0.5),
    "sabre_toothed_tiger": carry("cover", "ground", 0.4),
    # Lions eat where they kill unless something comes at them.
    "lion": carry("cover", "ground", 0.6, "16.0"),
    # A burrow's mouth is where it stops; going in is not drawn.
    "sand_cat": carry("burrow", "burrow", 0.4),
}


@contextmanager
def changed_cat(change):
    plan = copy.deepcopy(bc.load_toml(CAT))
    change(plan)
    load = bc.load_toml
    # The checker has its own word on a broken plan; these ask the compiler alone.
    with patch.object(bc, "load_toml", lambda p: plan if p == CAT else load(p)), patch.object(bc, "check", lambda *_: []):
        yield


class CarryPlanTests(unittest.TestCase):
    def test_the_seven_ground_hunters(self):
        for mob, expected in REAL.items():
            with self.subTest(mob):
                java, deferred = carry_plan.compile_carry(ROOT, mob)
                self.assertEqual(java, expected)
                self.assertTrue(any(d.startswith("carry in its mouth") for d in deferred), deferred)

    def test_a_plan_without_a_carry(self):
        self.assertIsNone(carry_plan.compile_carry(ROOT, "bison"))

    def test_the_otter_swims_its_catch_to_the_bank(self):
        with self.assertRaisesRegex(ValueError, r"behaviours\.carry\.move\.gait: swim needs a positive"):
            carry_plan.compile_carry(ROOT, "eurasian_otter")

    def test_its_starts_must_wait_for_its_own_place(self):
        def elsewhere(plan):
            plan["behaviours"]["carry"]["starts"] = {"all": [{"has_food": True}, {"not": {"at_place": "den"}}]}
        with changed_cat(elsewhere), self.assertRaisesRegex(ValueError, r"starts\.not\.at_place: .* from den, but it carries to cover"):
            carry_plan.compile_carry(ROOT, "domestic_cat")

    def test_other_starts_are_refused(self):
        def hungry(plan):
            plan["behaviours"]["carry"]["starts"] = {"all": [{"has_food": True}, {"hunger_above": 0.5}]}
        with changed_cat(hungry), self.assertRaisesRegex(ValueError, r"behaviours\.carry\.starts: expected all of"):
            carry_plan.compile_carry(ROOT, "domestic_cat")

    def test_a_place_off_the_ground_is_refused(self):
        def roost(plan):
            plan["behaviours"]["carry"]["to"] = "roost"
            plan["behaviours"]["carry"]["starts"] = {"all": [{"has_food": True}, {"not": {"at_place": "roost"}}]}
        with changed_cat(roost), self.assertRaisesRegex(ValueError, r"behaviours\.carry\.to: roost is in perch"):
            carry_plan.compile_carry(ROOT, "domestic_cat")

    def test_unknown_keys_are_refused(self):
        def hold(plan):
            plan["behaviours"]["carry"]["hold"] = [1, 2]
        with changed_cat(hold), self.assertRaisesRegex(ValueError, r"behaviours\.carry\.hold: not supported"):
            carry_plan.compile_carry(ROOT, "domestic_cat")


if __name__ == "__main__":
    unittest.main()
