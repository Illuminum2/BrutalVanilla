"""The strike feed comes from the real heron and pike plans (#450)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import strike_plan

HERON = ROOT / "mobs/heron/behaviour.toml"


@contextmanager
def changed_heron(change):
    plan = copy.deepcopy(bc.load_toml(HERON))
    change(plan)
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: plan if p == HERON else load(p)):
        yield


class StrikePlanTests(unittest.TestCase):
    def test_heron(self):
        expression, deferred = strike_plan.compile_strike(ROOT, "heron")
        self.assertEqual(expression, (
            'new StrikeFeed.Plan("feed", 0.3, "shallows", new GroundFood.Source("water_catch", Set.of("shallows")), '
            '"walk", 0.52F, 2, new GroundPlan.Duration(200, 1200), "strike", null, "eat_ground")'))
        self.assertIn("hunt (wait_and_strike)", deferred)
        self.assertFalse([d for d in deferred if d.startswith("feed ")])

    def test_northern_pike(self):
        expression, deferred = strike_plan.compile_strike(ROOT, "northern_pike")
        self.assertEqual(expression, (
            'new StrikeFeed.Plan("fish", 0.3, null, new GroundFood.Source("water_catch", Set.of("water")), '
            '"swim", 3.4F, 2, new GroundPlan.Duration(200, 1200), "lurk", "attack", null)'))
        self.assertIn("hunt (wait_and_strike)", deferred)

    def test_plan_numbers_override_the_template(self):
        with changed_heron(lambda plan: plan["behaviours"]["feed"].update(hold=[5, 8], strike_within=1.5)):
            expression, _ = strike_plan.compile_strike(ROOT, "heron")
        self.assertIn("0.52F, 1.5, new GroundPlan.Duration(100, 160), ", expression)

    def test_no_such_feed(self):
        self.assertIsNone(strike_plan.compile_strike(ROOT, "bison"))
        with changed_heron(lambda plan: plan["behaviours"].update(feed=False)):
            self.assertIsNone(strike_plan.compile_strike(ROOT, "heron"))

    def test_unsupported_keys_are_named(self):
        def feed(**keys):
            return lambda plan: plan["behaviours"]["feed"].update(keys)

        for change, key in (
                (feed(sends="food"), "feed.sends"),
                (feed(starts={"any": [{"hunger_above": 0.3}, {"season": "autumn"}]}), "feed.starts"),
                (feed(starts={"any": [{"hunger_above": 0.3}, {"in_zone": "shallows"}]}), "feed.starts"),
                (feed(starts={"all": [{"hunger_above": 0.3}, {"in_zone": "water"}]}), "feed.starts.in_zone"),
                (feed(wait={"action": "strike", "until": {"time_is": "day"}}), "feed.wait.until"),
                (feed(finish={"action": "preen", "gait": "walk"}), "feed.finish.gait"),
                (feed(wait={"action": "take_off"}), "feed.wait.action"),
                (feed(hold=0), "feed.hold"),
                (feed(strike_within=0), "feed.strike_within"),
                (lambda plan: plan["diet"].pop(), "feed.source")):
            # The checker has its own word on some of these; this asks the compiler alone.
            with self.subTest(key), changed_heron(change), patch.object(bc, "check", lambda *_: []):
                with self.assertRaisesRegex(ValueError, f"heron/behaviour.toml behaviours.{key}: "):
                    strike_plan.compile_strike(ROOT, "heron")

    def test_the_bear_keeps_its_season_and_walks_to_its_zone(self):
        expression, _ = strike_plan.compile_strike(ROOT, "bear", ("walk", 0.5))
        self.assertEqual(expression, (
            'new StrikeFeed.Plan("fish", 0.4, null, new GroundFood.Source("water_catch", Set.of("shallows")), '
            '"walk", 0.5F, 2, new GroundPlan.Duration(200, 1200), "pounce", null, "eat_ground")'
            '.during(GroundSeason.of(List.of("autumn"))).in("shallows")'))

    def test_without_a_walk_it_stays_in_its_zone(self):
        expression, _ = strike_plan.compile_strike(ROOT, "bear")
        self.assertIn('"shallows", new GroundFood.Source', expression)
        self.assertIn("null, 0F, 2, ", expression)


if __name__ == "__main__":
    unittest.main()
