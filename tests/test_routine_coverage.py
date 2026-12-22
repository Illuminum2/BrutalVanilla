"""The coverage report classifies each plan by what the ground compiler does with it."""
import unittest
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import routine_coverage as rc
from ground_plan import compile_plan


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
        self.assertIn("fight_rival.state (nothing shows a public state yet)", row["deferred"])
        self.assertIsNone(row["reason"])

    def test_rejected_ground_plan_keys_its_reason_by_template(self):
        row = cover("spotted_hyena", lambda p: p["behaviours"]["scavenge"].pop("move"))
        self.assertEqual("unsupported ground", row["class"])
        # Without a move gait it could not walk to the carcass it senses (#450 row B).
        self.assertEqual("feed.move.gait: carcass_within needs a gait to walk to the carcass in", row["reason"])
        self.assertIn("behaviours.scavenge.move.gait", row["rejection"])
        self.assertEqual("declared", row["routines"]["feed"])   # declared, never running

    def test_carrion_may_be_a_plans_only_feed(self):
        """The hyena scavenges until it hunts; the kit takes an empty feed list with carrion (#487)."""
        self.assertEqual("compiled", cover("spotted_hyena")["class"])
        self.assertEqual("List.of()", compile_plan(ROOT, "spotted_hyena")[0]["feed"])

    def test_a_hunt_may_be_a_plans_only_feed(self):
        """Counted only while the hunt compiles (#450)."""
        row = cover("grey_wolf")
        self.assertEqual("compiled", row["class"])
        self.assertNotIn("hunt", row["deferred"])
        row = cover("grey_wolf", lambda p: p["behaviours"]["hunt"].update(finish={"action": "howl"}))
        self.assertEqual("unsupported ground", row["class"])
        self.assertIn("missing feed routine, and its hunt does not run", row["rejection"])

    def test_swimming_and_missing_ground_are_other_locomotion(self):
        # Its only food is its kill from the water (#450); with a finish that lands no hit, its swim plan has none.
        refused = cover("crocodile", lambda p: p["behaviours"]["hunt"]["finish"].update(action="eat_ground"))
        self.assertEqual("other locomotion", refused["class"])                     # rejected in its swim gait
        self.assertEqual(("swims", "compiled"), (cover("crocodile")["class"], cover("crocodile")["routines"]["feed"]))
        row = cover("great_white_shark")                                          # no ground mode at all, never rests
        self.assertEqual(("swims", "absent", "compiled"), (row["class"], row["routines"]["rest"], row["routines"]["feed"]))

    def test_swimmers_and_fliers_are_counted_apart_from_the_ground(self):
        for mob, runs, waits in (("grey_seal", "swims", "hunt"), ("golden_eagle", "soars", "hunt"),
                                 ("common_pipistrelle", "flits", None), ("brown_throated_sloth", "climbs", "recovery after a hit")):
            with self.subTest(mob=mob):
                row = cover(mob)
                self.assertEqual((runs, None), (row["class"], row["reason"]))
                self.assertEqual(dict.fromkeys(rc.BASIC, "compiled"), row["routines"])
                if waits is None:
                    self.assertEqual([], row["deferred"])
                else:
                    self.assertIn(waits, " ".join(row["deferred"]))    # what waits is still named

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
        self.assertIn("2 plans checked: 0 compiled, 0 swims, 0 soars, 0 flits, 0 climbs, 0 invalid, "
                      "1 unsupported ground, 1 other locomotion; 0 run", text)
        self.assertIn("  2 feed.source: only grass is available", text)
        self.assertEqual(rc.reason("behaviours.x.starts.group_beyond", "within its sight (16)",
                                   {"x": {"template": "follow_group"}}),
                         "follow_group.starts.group_beyond: within its sight (N)")


if __name__ == "__main__":
    unittest.main()
