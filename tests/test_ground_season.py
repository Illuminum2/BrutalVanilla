"""Season gates of ground behaviours, against the plans that wait for a season (#385)."""
import unittest

from helpers import ROOT

import behaviour_check as bc
import ground_season as gs
import ground_time as gt


class SplitTests(unittest.TestCase):
    def test_vocabulary(self):
        self.assertEqual(set(gs.SEASONS), set(bc.Vocab(ROOT).names("season")))

    def test_unrestricted(self):
        self.assertEqual(gs.split({"idle": True}, {}), (None, {"idle": True}))
        self.assertEqual(gs.java(None), "GroundSeason.ANY")

    def test_plan_names_and_calendar_names(self):
        named = {"rut": "autumn", "migration": ["autumn", "spring"]}
        self.assertEqual(gs.split({"season": "rut"}, named), (["autumn"], {}))
        self.assertEqual(gs.split({"season": "migration"}, named), (["spring", "autumn"], {}))
        self.assertEqual(gs.split({"season": "winter"}, named), (["winter"], {}))
        self.assertEqual(gs.java(["spring", "autumn"]), 'GroundSeason.of(List.of("spring", "autumn"))')

    def test_combined(self):
        starts = {"all": [{"idle": True}, {"not": {"season": "winter"}},
                          {"any": [{"season": "summer"}, {"season": "winter"}]}]}
        self.assertEqual(gs.split(starts, {}), (["summer"], {"idle": True}))

    def test_refused(self):
        for starts in ({"any": [{"hunger_above": 0.3}, {"season": "winter"}]},
                       {"all": [{"idle": True}, {"season": "summer"}, {"season": "winter"}]},
                       {"season": "mast"}):
            with self.subTest(starts=starts), self.assertRaises(ValueError):
                gs.split(starts, {})


class PlanTests(unittest.TestCase):
    def test_feeds(self):
        for mob, name, season, hunger in (("red_squirrel", "feed_nuts", "autumn", 0.3),
                                          ("moose", "wade_feed", "summer", 0.3),
                                          ("reindeer", "crater", "winter", 0.3),
                                          ("wild_boar", "mast", "autumn", 0.2),
                                          ("western_capercaillie", "feed_berries", "summer", 0.3)):
            with self.subTest(mob=mob):
                self.assertEqual(gs.gates(ROOT, mob)[name], ([season], {"hunger_above": hunger}))

    def test_migrations(self):
        for mob in ("reindeer", "saiga_antelope"):
            with self.subTest(mob=mob):
                self.assertEqual(gs.gates(ROOT, mob)["migrate"], (["spring", "autumn"], {"idle": True}))

    def test_season_then_time(self):
        """The two splits compose: what the season split leaves, the time split takes."""
        season, rest = gs.gates(ROOT, "red_deer")["roar"]
        hours, rest = gt.split(rest)
        self.assertEqual((season, hours), (["autumn"], ["dusk"]))
        self.assertEqual(rest, {"all": [{"sex_is": "male"}, {"urge_above": 0.5}]})

    def test_season_or_signal_is_kept(self):
        self.assertIsInstance(gs.gates(ROOT, "walrus")["bellow"], ValueError)


if __name__ == "__main__":
    unittest.main()
