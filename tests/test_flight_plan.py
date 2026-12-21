"""The flight compiler reads the soaring plans through the plan checker, like the ground one (#473)."""
import unittest
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import flight_plan


def compile_changed(mob, change):
    """Compile a plan after change(behaviours) edits its loaded TOML."""
    plan = ROOT / f"mobs/{mob}/behaviour.toml"
    changed = bc.load_toml(plan)
    change(changed["behaviours"])
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
        return flight_plan.compile_plan(ROOT, mob)


class FlightPlanTests(unittest.TestCase):
    def test_griffon_vulture(self):
        parts, deferred = flight_plan.compile_plan(ROOT, "griffon_vulture")
        self.assertEqual(parts, {
            "routine": 'new FlightRoutine(new Soar("soar", 40, new Duration(1200, 6000), 0.3), '
                       'new Feed(new Action("feed", "eat_ground", new Duration(80, 400)), 0.3, 96), '
                       'new FlyTo("fly_to_ledge", "ledge", 0.5), '
                       'new Rest(new Action("sleep", "sleep", new Duration(1200, 6000)), 0.6, true))',
            "times": 'new Times(Gate.of(List.of("day")), Gate.of(List.of("night")), Gate.of(List.of("dusk")))',
            "soar": 'new Gait("glide", 8.8F)',
            "fly": 'new Gait("fly", 7.0F)',
            "walk": "0.43F",
            "home": "ledge",
        })
        for name in ("feed.starts.signal", "feed.sends", "squabble", "guard_carcass", "bask", "flee"):
            self.assertTrue(any(d.startswith(name) for d in deferred), name)

    def test_golden_eagle_defers_its_now_and_then_and_hunt(self):
        parts, deferred = flight_plan.compile_plan(ROOT, "golden_eagle")
        # No soar time in the plan: the template's 30 to 120 s.
        self.assertIn('new Soar("soar", 32, new Duration(600, 2400), 0.3)', parts["routine"])
        self.assertIn('new FlyTo("fly_to_perch", "ledge", 0.5)', parts["routine"])
        self.assertTrue(parts["times"].endswith("Gate.ANY.not())"))
        self.assertIn('new Gait("glide", 8.2F)', parts["soar"])
        for name in ("fly_to_perch.starts.now_and_then", "hunt", "eat_kill", "guard_kill", "preen", "flee"):
            self.assertTrue(any(d.startswith(name) for d in deferred), name)

    def test_gull_has_no_place_to_fly_to(self):
        with self.assertRaisesRegex(ValueError, "behaviours.fly_about.to"):
            flight_plan.compile_plan(ROOT, "european_herring_gull")

    def test_ground_plan_is_no_flight_plan(self):
        with self.assertRaisesRegex(ValueError, "bison/behaviour.toml: no soar"):
            flight_plan.compile_plan(ROOT, "bison")

    def test_travel_to_the_ledge_is_not_starting_there(self):
        # It must fly to where it sleeps: a rest elsewhere, or no flight there, never runs.
        with self.assertRaisesRegex(ValueError, "behaviours.sleep.at"):
            compile_changed("griffon_vulture", lambda b: b["fly_to_ledge"].update(to="roost"))
        with self.assertRaisesRegex(ValueError, "behaviours.fly_to: expected one fly_to, not 0"):
            compile_changed("griffon_vulture", lambda b: b.pop("fly_to_ledge"))

    def test_rejected_combinations(self):
        cases = {
            "soar.starts": lambda b: b.update(soar={**b["soar"], "starts": {"time_is": "day"}}),
            "feed.source": lambda b: b["feed"].update(source="insects"),
            "fly_to_ledge.leave.action": lambda b: b["fly_to_ledge"].update(leave={"action": "land"}),
            "sleep.starts": lambda b: b.update(sleep={**b.get("sleep", {}), "lie": {"action": "sleep"}, "at": "ledge",
                                                     "starts": {"all": [{"tired_above": 0.6}, {"time_is": "night"}]}}),
            "fly_to_ledge.starts": lambda b: b["fly_to_ledge"].update(starts={"any": [{"tired_above": 0.5},
                                                                                     {"hurt": 5}]}),
            "soar.move.gait": lambda b: b.update(soar={**b["soar"], "move": {"gait": "walk"}}),
        }
        for field, change in cases.items():
            with self.subTest(field), self.assertRaisesRegex(ValueError, f"behaviours.{field}"):
                compile_changed("griffon_vulture", change)


if __name__ == "__main__":
    unittest.main()
