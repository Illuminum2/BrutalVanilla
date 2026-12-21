"""Time-of-day gates of ground behaviours, by the #464 contract (#474)."""
import unittest

from helpers import ROOT

import ground_time as gt


class SplitTests(unittest.TestCase):
    def test_unrestricted(self):
        self.assertEqual(gt.split({"idle": True}), (None, {"idle": True}))
        self.assertEqual(gt.java(None), "Gate.ANY")

    def test_each_phase(self):
        for phase in gt.PHASES:
            gate, rest = gt.split({"all": [{"hunger_above": 0.3}, {"time_is": phase}]})
            self.assertEqual((gate, rest), ([phase], {"hunger_above": 0.3}))
            self.assertEqual(gt.java(gate), f'Gate.of(List.of("{phase}"))')

    def test_negated_day(self):
        gate, rest = gt.split({"all": [{"idle": True}, {"not": {"time_is": "day"}}]})
        self.assertEqual((gate, rest), (["dawn", "dusk", "night"], {"idle": True}))
        self.assertEqual(gt.java(gate), 'Gate.of(List.of("dawn", "dusk", "night"))')

    def test_time_alone(self):
        self.assertEqual(gt.split({"time_is": "dusk"}), (["dusk"], {}))

    def test_keeps_other_conditions(self):
        starts = {"all": [{"hunger_above": 0.3}, {"in_zone": "water"}, {"time_is": "night"}]}
        self.assertEqual(gt.split(starts), (["night"], {"all": [{"hunger_above": 0.3}, {"in_zone": "water"}]}))

    def test_combined_time_conditions(self):
        starts = {"all": [{"idle": True}, {"any": [{"time_is": "dusk"}, {"time_is": "dawn"}]}, {"not": {"time_is": "dawn"}}]}
        self.assertEqual(gt.split(starts), (["dusk"], {"idle": True}))

    def test_inseparable(self):
        for starts in ({"any": [{"hunger_above": 0.3}, {"time_is": "night"}]},
                       {"all": [{"idle": True}, {"not": {"all": [{"idle": True}, {"time_is": "day"}]}}]},
                       {"all": [{"idle": True}, {"time_is": "day"}, {"time_is": "night"}]},
                       {"all": [{"idle": True}, {"time_is": "noon"}]}):
            with self.subTest(starts=starts), self.assertRaises(ValueError):
                gt.split(starts)


class PlanTests(unittest.TestCase):
    def test_hippopotamus(self):
        gates = gt.gates(ROOT, "common_hippopotamus")
        self.assertEqual(gates["graze"], (["night"], {"hunger_above": 0.3}))
        self.assertEqual(gates["wander"], (["night"], {"idle": True}))
        self.assertEqual(gates["day_in_water"], (["dawn", "day", "dusk"], {"idle": True}))
        self.assertEqual(gates["sleep"], (["day"], {"tired_above": 0.6}))

    def test_frog(self):
        gates = gt.gates(ROOT, "common_frog")
        self.assertEqual(gates["feed"], (["dawn", "dusk", "night"], {"hunger_above": 0.3}))
        self.assertEqual(gates["wander"], (["dawn", "dusk", "night"], {"idle": True}))
        self.assertEqual(gates["sleep"], (["day"], {"tired_above": 0.6}))

    def test_rest_either_is_kept(self):
        self.assertIsInstance(gt.gates(ROOT, "lion")["sleep"], ValueError)


if __name__ == "__main__":
    unittest.main()
