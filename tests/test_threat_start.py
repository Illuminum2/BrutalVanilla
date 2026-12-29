"""Threat responses' starts, for the kit's ThreatStart (#385)."""
import unittest

from helpers import ROOT

import behaviour_check as bc
import threat_start as ts


class ThreatStartTests(unittest.TestCase):
    def test_nested_conditions_become_alternatives(self):
        starts = {"all": [{"threat_heavier": True}, {"any": [{"threat_within": 8}, {"hurt": 5}]}]}   # the crocodile's
        own, group, unknown, unheard = ts.split(starts)
        self.assertEqual((group, unknown, unheard), (None, set(), []))
        self.assertEqual(ts.java(own, 400), "ThreatStart.any(ThreatStart.all(ThreatStart.heavier(400), ThreatStart.within(8)), "
                                            "ThreatStart.all(ThreatStart.heavier(400), ThreatStart.hurt(100)))")

    def test_a_negated_group_is_every_negation(self):
        self.assertEqual(ts.alternatives({"not": {"any": [{"threat_within": 8}, {"hurt": 5}]}}),
                         [[("threat_within", 8, True), ("hurt", 5, True)]])
        self.assertEqual(ts.alternatives({"not": {"all": [{"threat_within": 8}, {"hurt": 5}]}}),
                         [[("threat_within", 8, True)], [("hurt", 5, True)]])
        self.assertEqual(ts.alternatives({"not": {"not": {"hurt": 5}}}), [[("hurt", 5, False)]])

    def test_false_is_a_negation(self):
        self.assertIn("not(ThreatStart.withYoung())", ts.java([[("with_young", False, False)]], 1))
        self.assertNotIn("not(", ts.java([[("with_young", False, True)]], 1))

    def test_group_unsensed_and_unheard_tests_are_named_apart(self):
        own, group, unknown, unheard = ts.split({"any": [{"hurt": 5}, {"group_state": "fleeing"}, {"signal": "noise"},
                                                         {"all": [{"threat_within": 9}, {"in_zone": "cliff"}]}]})
        self.assertEqual((own, group, unknown, unheard),
                         ([[("hurt", 5, False)]], "fleeing", {"in_zone"}, ["signal noise"]))

    def test_a_defend_hears_its_group_s_distress(self):
        own, _, unknown, unheard = ts.split({"any": [{"hurt": 5}, {"signal": "distress"}]})
        self.assertEqual((unknown, unheard), (set(), []))
        self.assertFalse(ts.is_plain("defend", own))
        self.assertIn("ThreatStart.all(ThreatStart.distress())", ts.java(own, 40))
        self.assertEqual(ts.largest(own, "threat_within", 16), 0)

    def test_of_the_zones_only_water_is_tested(self):
        """The game shows water; the other zones are marked places, which a start cannot test yet (the hippo's)."""
        own, _, unknown, _ = ts.split({"all": [{"not": {"in_zone": "water"}}, {"fear_above": 0.7}]})
        self.assertEqual(unknown, set())
        self.assertEqual(ts.java(own, 1500), "ThreatStart.any(ThreatStart.all(ThreatStart.not(ThreatStart.inWater()), "
                                             "ThreatStart.fearAbove(0.7)))")
        self.assertEqual(ts.split({"all": [{"hurt": 5}, {"in_zone": "ground"}]})[2], {"in_zone"})

    def test_a_place_is_near_or_not(self):
        """The armadillo's: place_beyond is the kit's place_within, negated."""
        cover = {"place": "cover", "blocks": 6}
        for starts, text in (({"place_within": cover}, 'ThreatStart.near("cover", 6)'),
                             ({"place_beyond": cover}, 'ThreatStart.not(ThreatStart.near("cover", 6))'),
                             ({"not": {"place_beyond": cover}}, 'ThreatStart.near("cover", 6)')):
            with self.subTest(starts=starts):
                own, _, unknown, _ = ts.split(starts)
                self.assertEqual((unknown, ts.check(own)), (set(), None))
                self.assertEqual(ts.java(own, 1), f"ThreatStart.any(ThreatStart.all({text}))")
        self.assertIn("positive", ts.check(ts.split({"place_within": {**cover, "blocks": 0}})[0]))

    def test_only_starts_the_kit_has_by_default_are_plain(self):
        self.assertTrue(ts.is_plain("flee", ts.split({"any": [{"threat_within": 12}, {"hurt": 5}]})[0]))
        self.assertFalse(ts.is_plain("flee", ts.split({"all": [{"threat_within": 12}, {"hurt": 5}]})[0]))
        self.assertFalse(ts.is_plain("warn", ts.split({"hurt": 5})[0]))
        self.assertFalse(ts.is_plain("flee", ts.split({"any": [{"threat_within": 12}, {"threat_within": 5}]})[0]))

    def test_a_start_without_a_distance_reaches_as_far_as_the_alert(self):
        self.assertEqual(ts.largest(ts.split({"fear_above": 0.7})[0], "threat_within", 16), 16)
        self.assertEqual(ts.largest(ts.split({"hurt": 5})[0], "threat_within", 16), 0)

    def test_a_plan_s_own_reactions(self):
        def reactions(own, form="herd", hears_noise=False, starts_flee=False, looks=False):
            return ts.reactions({"profile": {"social": {"form": form}}, "reactions": own}, hears_noise, starts_flee, looks)

        def text(noise, runs):
            return f", GroundPlan.Noise.{noise}, GroundPlan.AlarmFlight.{runs}"

        self.assertEqual(reactions({}), ("", []))
        self.assertEqual(reactions({}, hears_noise=True), (text("LOOKS", "NOBODY"), []))
        self.assertEqual(reactions({"alarm": {"group": "flee"}}), (text("IGNORED", "GROUP"), []))
        self.assertEqual(reactions({"alarm": {"group": "flee", "kin": "flee"}}, starts_flee=True),
                         (text("IGNORED", "ANYBODY"), []))
        self.assertEqual(reactions({"noise": {"it_can_take_me": "alert"}}), (text("THREAT_ALARMS", "NOBODY"), []))
        for noise in ({"other": "alert", "it_can_take_me": "alert"}, {"it_can_take_me": "alert", "other": "alert"}):
            self.assertEqual(reactions({"noise": noise}), (text("ALARMS", "NOBODY"), []))
        # What does not run is named: one that lives alone has no group to run with.
        self.assertEqual(reactions({"alarm": {"group": "flee"}}, form="alone"), ("", ["reactions.alarm.group flee"]))
        self.assertEqual(reactions({"alarm": {"group": "look"}, "noise": {"kin": "alert"}}),
                         ("", ["reactions.alarm.group look", "reactions.noise.kin alert"]))
        # The ground routine can look instead of watching; one that lives alone still has no group.
        self.assertEqual(reactions({"alarm": {"group": "look"}}, looks=True), (text("IGNORED", "GROUP_LOOKS"), []))
        self.assertEqual(reactions({"alarm": {"group": "look"}}, form="alone", looks=True),
                         ("", ["reactions.alarm.group look"]))

    def test_every_plan_splits(self):
        vocab = bc.Vocab(ROOT)
        for mob in bc.plan_ids(ROOT):
            for name, b in bc.merged_behaviours(bc.load_toml(ROOT / "mobs" / mob / "behaviour.toml"), vocab).items():
                if b.get("template") in ts.PLAIN:
                    with self.subTest(mob=mob, behaviour=name):
                        own, _, _, _ = ts.split(b.get("starts", {}))
                        self.assertIsNone(ts.check(own))


if __name__ == "__main__":
    unittest.main()
