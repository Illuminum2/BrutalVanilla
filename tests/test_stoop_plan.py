"""The inputs of a raptor's hunt from the air come from its real plan (#385, #450)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import flight_plan
import stoop_plan

EAGLE = ROOT / "mobs/golden_eagle/behaviour.toml"
EAGLE_JAVA = (
    'new StoopDriver.Plan(new HuntRoutine(new Hunt("hunt", 0.5, 96, null, "golden_eagle", '
    'Set.of("air", "cliff", "ground", "perch"), List.of(new Diet(0.3, 10, Map.of("ground", 14F), How.STOOP, '
    'List.of(new Selector("archetype", "raptor")), '
    'List.of(new Selector("kind", "rodent")), false)), null, new Chase(new Gait("glide", 10.0F), 96), "stoop", false, '
    'new Duration(600, 1200)), new Action("eat_kill", "eat_ground", new Duration(400, 1200))).weighs(4.5), 14F, "mantle")')


@contextmanager
def changed_eagle(change):
    plan = copy.deepcopy(bc.load_toml(EAGLE))
    change(plan)
    load = bc.load_toml
    # The checker has its own word on a broken plan; these ask the compiler alone.
    with patch.object(bc, "load_toml", lambda p: plan if p == EAGLE else load(p)), \
            patch.object(bc, "check", lambda *_: []):
        yield


class StoopPlanTests(unittest.TestCase):
    maxDiff = None

    def test_the_golden_eagle(self):
        java, runs, deferred = stoop_plan.compile_stoop(ROOT, "golden_eagle")
        self.assertEqual(java, EAGLE_JAVA)
        self.assertEqual(runs, {"hunt", "eat_kill"})
        self.assertFalse([d for d in deferred if d.startswith(("eat_kill.sends", "giving way"))], deferred)
        # StoopDriver chooses through HuntRoutine.choose, which grades prey by its appeal.
        self.assertFalse([d for d in deferred if "appeal" in d], deferred)

    def test_plans_without_a_stoop_are_not_its(self):
        for mob in ("griffon_vulture", "eurasian_lynx", "crocodile", "bison"):
            with self.subTest(mob):
                self.assertIsNone(stoop_plan.compile_stoop(ROOT, mob))

    def test_the_plans_own_numbers_are_used(self):
        def change(plan):
            plan["behaviours"]["hunt"]["start_within"] = 70
            plan["behaviours"]["hunt"].pop("finish")
            plan["behaviours"]["eat_kill"]["hold"] = 10
        with changed_eagle(change):
            java = stoop_plan.compile_stoop(ROOT, "golden_eagle")[0]
        self.assertIn('new Hunt("hunt", 0.5, 70, null', java)
        self.assertIn('new Duration(200, 200))).weighs(4.5), 14F, null)', java)

    def test_rejected_combinations(self):
        cases = {
            "behaviours.hunt.dive.action": lambda p: p["behaviours"]["hunt"].update(dive={"action": "mantle"}),
            "behaviours.hunt.dive.gait": lambda p: p["behaviours"]["hunt"].update(dive={"gait": "fly"}),
            "behaviours.hunt.time": lambda p: p["behaviours"]["hunt"].update(time=20),
            "behaviours.hunt.starts": lambda p: p["behaviours"]["hunt"].update(starts={"prey_within": 48}),
            "behaviours.hunt.starts.hunger_above": lambda p: p["behaviours"]["hunt"].update(
                starts={"all": [{"hunger_above": 0.7}, {"prey_within": 48}]}),
            r"diet\[0\].where": lambda p: p["diet"][0].update(where=["ground", "water"]),
            "behaviours.eat_kill.eat.action": lambda p: p["behaviours"]["eat_kill"].update(eat={"action": "stoop"}),
        }
        for key, change in cases.items():
            with self.subTest(key), changed_eagle(change), self.assertRaisesRegex(ValueError, key):
                stoop_plan.compile_stoop(ROOT, "golden_eagle")

    def test_it_sees_its_prey_from_the_height_it_soars_at(self):
        with changed_eagle(lambda plan: plan["behaviours"]["hunt"].update(start_within=50)):
            with self.assertRaisesRegex(ValueError, "expected more than the 50 blocks it soars at"):
                stoop_plan.compile_stoop(ROOT, "golden_eagle")

    def test_a_hunt_that_does_not_run_is_deferred_with_its_guard(self):
        with changed_eagle(lambda p: p["behaviours"]["hunt"].update(time=20)):
            parts, deferred = flight_plan.compile_plan(ROOT, "golden_eagle")
        self.assertEqual("null", parts["stoop"])
        self.assertNotIn("Guard", parts["threats"])
        text = ", ".join(deferred)
        self.assertIn("behaviours.hunt.time: not supported by the stoop", text)
        self.assertIn("guard_kill (has_food: it makes no kill)", text)
        self.assertIn("eat_kill", deferred)


if __name__ == "__main__":
    unittest.main()
