"""Ground birds that escape by air compile their alert and their flight (tools/air_escape_plan.py)."""
import unittest

from helpers import ROOT

import air_escape_plan
import ground_plan


class AirEscapePlanTests(unittest.TestCase):
    def test_a_flee_in_a_flying_gait_and_a_fly_about(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "parrot")
        self.assertIn('new AirEscape.Flight("flee", "take_off", "fly", 10.8F, "land", 30, 100, true, 6, 100, 0, true, false)',
                      routines["air"])
        self.assertIn('new AirEscape.Flight("fly_about", "take_off", "fly", 10.8F, "land", 15, 50, false, 0, 0, 2, false, false)',
                      routines["air"])
        self.assertIn('new Alert("alert"', routines["threats"])
        self.assertIn(", null, null, null)", routines["threats"])    # it never runs
        self.assertFalse([d for d in deferred if d in ("alert", "flee", "fly_about") or d.startswith("threat")])

    def test_a_flutter_beside_a_run(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "chicken")
        self.assertIn('new AirEscape.Flight("flutter_up", null, "fly", 4.3F, null, 5, 8, false, 3, 0, 0, true, true)',
                      routines["air"])
        self.assertIn('new GroundFlee.Plan("flee", "run", 3.4F, 12, 100, 12,', routines["threats"])
        self.assertFalse([d for d in deferred if d in ("alert", "flee", "flutter_up") or d.startswith("threat")])

    def test_a_burst_into_a_tree(self):
        routines, _ = ground_plan.compile_plan(ROOT, "western_capercaillie")
        self.assertIn('40, 80, true, 12, 100, 0, true, false)', routines["air"])
        self.assertNotIn("recovery", routines)

    def test_a_flight_to_the_zone_it_feeds_in(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "heron")
        self.assertIn('new AirEscape.Flight("fly_to_water", "take_off", "fly", 7.7F, "land", 1, 100, false, 0, 0, 0, '
                      'false, false, 0.4, "shallows")', routines["air"])
        self.assertIn('new AirEscape.Flight("flee", "take_off", "fly", 7.7F, "land", 30, 100, false, 12, 100, 0, true, false)',
                      routines["air"])
        self.assertNotIn("hunt", deferred)

    def test_a_soar_is_a_patrol(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "european_herring_gull")
        self.assertIn('new AirEscape.Flight("patrol_shore", "take_off", "glide", 7.6F, "land", 1, 16, false, 0, 0, 0, '
                      'false, false).patrolling(12, 600, 2400, 0.3, Gate.of(List.of("day")))', routines["air"])
        self.assertNotIn("patrol_shore", deferred)

    def test_a_soar_it_cannot_run_waits(self):
        soar = {"template": "soar", "move": {"gait": "glide"}, "starts": {"now_and_then": 3}}
        plan = {"profile": {"moves": {"fly": {"glide": 6.5}}}}
        numbers = {"soar": {"numbers": {"height": 24, "time": [30, 120]}}}
        self.assertEqual({}, air_escape_plan.flights(plan, {"patrol": soar}, numbers, {}))

    def test_what_a_flight_by_air_would_pass_over_waits(self):
        flee = {"template": "flee", "starts": {"threat_within": 6}}
        plan = {"alert": {"template": "alert"}, "flee": flee}
        places = {"den": {"zone": "burrow"}}
        self.assertEqual([], ground_plan.threat_blockers(plan, places, {"flee"}))
        self.assertEqual(["warn beside a flight by air"], ground_plan.threat_blockers(
            {**plan, "warn": {"template": "warn", "starts": {"threat_within": 3}}}, places, {"flee"}))
        self.assertEqual(["a refuge beside a second flight"], ground_plan.threat_blockers(
            {**plan, "run": {**flee, "to": "den"}}, places, {"flee"}))
        self.assertEqual(["a flight by air without an alert"], ground_plan.threat_blockers({"flee": flee}, places, {"flee"}))


if __name__ == "__main__":
    unittest.main()
