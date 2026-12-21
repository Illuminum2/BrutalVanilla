"""The coverage report classifies each plan by what the ground compiler does with it."""
import unittest
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import routine_coverage as rc


def cover(mob, change=None):
    """One plan's row, optionally with its behaviour.toml changed in memory first."""
    plan = ROOT / "mobs" / mob / "behaviour.toml"
    changed = bc.load_toml(plan)
    if change:
        change(changed)
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
        return rc.cover(ROOT, mob, bc.check(ROOT, [mob]))


class RoutineCoverageTests(unittest.TestCase):
    def test_compiled_plan_names_what_it_defers(self):
        row = cover("red_deer")
        self.assertEqual("compiled", row["class"])
        self.assertEqual(dict.fromkeys(rc.BASIC, "compiled"), row["routines"])
        self.assertIn("fight_rival", row["deferred"])          # its rut fight has no template yet
        self.assertIsNone(row["reason"])

    def test_rejected_ground_plan_keys_its_reason_by_template(self):
        row = cover("spotted_hyena")
        self.assertEqual("unsupported ground", row["class"])
        # Its scavenge reads now (#450 row B), but carcass_within needs a move gait its plan does not give.
        self.assertEqual("feed.move.gait: carcass_within needs a gait to walk to the carcass in", row["reason"])
        self.assertIn("behaviours.scavenge.move.gait", row["rejection"])
        self.assertEqual("declared", row["routines"]["feed"])   # declared, never running

    def test_swimming_and_missing_ground_are_other_locomotion(self):
        self.assertEqual("other locomotion", cover("grey_seal")["class"])          # rejected in its swim gait
        row = cover("great_white_shark")                                          # no ground mode at all
        self.assertEqual("other locomotion", row["class"])
        self.assertEqual("absent", row["routines"]["rest"])
        row = cover("golden_eagle")                                               # flies; no wander on the ground
        self.assertEqual(("other locomotion", "absent"), (row["class"], row["routines"]["wander"]))

    def test_checker_error_is_invalid_data(self):
        row = cover("bison", lambda p: p["behaviours"]["graze"].update(template="no_such_template"))
        self.assertEqual("invalid", row["class"])
        self.assertIn("behaviours.graze", row["rejection"])

    def test_report_counts_classes_and_reasons(self):
        rows = [{"mob": m, "class": c, "routines": dict.fromkeys(rc.BASIC, "declared"), "deferred": [],
                 "rejection": f"mobs/{m}/behaviour.toml behaviours.graze.source: only grass is available",
                 "reason": "feed.source: only grass is available"} for m, c in
                [("a", "unsupported ground"), ("b", "other locomotion")]]
        text = rc.report(rows)
        self.assertIn("2 plans checked: 0 compiled, 0 invalid, 1 unsupported ground, 1 other locomotion", text)
        self.assertIn("  2 feed.source: only grass is available", text)
        self.assertEqual(rc.reason("behaviours.x.starts.group_beyond", "within its sight (16)",
                                   {"x": {"template": "follow_group"}}),
                         "follow_group.starts.group_beyond: within its sight (N)")


if __name__ == "__main__":
    unittest.main()
