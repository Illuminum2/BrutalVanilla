"""The swimmer inputs come from the real plans, by the input agreement on #448."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import swim_plan

TURTLE = ROOT / "mobs/green_sea_turtle/behaviour.toml"


@contextmanager
def changed_turtle(change):
    plan = copy.deepcopy(bc.load_toml(TURTLE))
    change(plan)
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: plan if p == TURTLE else load(p)):
        yield


class SwimPlanTests(unittest.TestCase):
    def test_green_sea_turtle(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "green_sea_turtle")
        self.assertEqual(fields["SWIM"], (
            'new SwimRoutine(Set.of("water"), 32, '
            'new SwimRoutine.Feed(new Action("feed", "graze", new Duration(80, 400)), new GroundFood(List.of('
            'new GroundFood.Diet("seagrass", null))), new GroundFood.Source("seagrass", Set.of("deep", "water")), 0.3), '
            'new SwimRoutine.Rest(new Action("sleep", "sleep", new Duration(1200, 6000)), 0.6, '
            'SwimRoutine.RestRule.TIRED_OR_WINDOW, null))'))
        self.assertEqual(fields["SWIM_WINDOW"], "GroundTime.Gate.is(GroundTime.Phase.NIGHT)")
        self.assertEqual(fields["SWIM_SPEED"], "1.7F")
        for name in ("surface", "nest", "alert", "flee"):
            self.assertTrue(any(d.startswith(name) for d in deferred), name)

    def test_rest_rules_and_windows(self):
        def tired_only(plan):
            plan["behaviours"]["sleep"]["starts"] = {"tired_above": 0.5}

        def by_day(plan):
            plan["behaviours"]["sleep"]["starts"] = {"all": [{"tired_above": 0.5}, {"time_is": "day"}]}

        for change, rule, window in ((tired_only, "TIRED_ONLY", "GroundTime.Gate.ANY"),
                                     (by_day, "TIRED_AND_WINDOW", "GroundTime.Gate.is(GroundTime.Phase.DAY)")):
            with changed_turtle(change):
                fields, _ = swim_plan.compile_swim(ROOT, "green_sea_turtle")
            self.assertIn(f"0.5, SwimRoutine.RestRule.{rule}, null", fields["SWIM"])
            self.assertEqual(fields["SWIM_WINDOW"], window)

    def test_explicit_range(self):
        with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(range=12)):
            fields, _ = swim_plan.compile_swim(ROOT, "green_sea_turtle")
        self.assertIn('Set.of("water"), 12, ', fields["SWIM"])

    def test_wander_with_other_starts_is_unsupported(self):
        for starts in ({"all": [{"idle": True}, {"time_is": "night"}]}, {"time_is": "night"}):
            with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(starts=starts)):
                with self.assertRaisesRegex(ValueError, "behaviours.wander.starts: expected idle"):
                    swim_plan.compile_swim(ROOT, "green_sea_turtle")
        with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(starts={"idle": True})):
            swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_bank_rest_is_unsupported(self):
        with changed_turtle(lambda plan: plan["behaviours"]["sleep"].update(at="bank")):
            with self.assertRaisesRegex(ValueError, "behaviours.sleep.at: .*needs leaving the water"):
                swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_food_outside_its_zones(self):
        with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(stay_in=["shallows"])):
            with self.assertRaisesRegex(ValueError, "behaviours.feed.source: seagrass only in deep, water"):
                swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_rest_with_other_conditions(self):
        def tide(plan):
            plan["behaviours"]["sleep"]["starts"] = {"all": [{"tired_above": 0.5}, {"time_is": "dusk"}]}

        with changed_turtle(tide):
            with self.assertRaisesRegex(ValueError, "behaviours.sleep.starts"):
                swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_walker_is_not_a_swimmer(self):
        with self.assertRaisesRegex(ValueError, "bison/behaviour.toml behaviours.wander.move.gait"):
            swim_plan.compile_swim(ROOT, "bison")


if __name__ == "__main__":
    unittest.main()
