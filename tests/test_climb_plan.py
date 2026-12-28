"""The inputs of an animal that lives in the crowns come from its real plan."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import climb_plan

SLOTH = ROOT / "mobs/brown_throated_sloth/behaviour.toml"


@contextmanager
def changed_sloth(change):
    plan = copy.deepcopy(bc.load_toml(SLOTH))
    change(plan)
    load = bc.load_toml
    # The checker has its own word on a broken plan; these ask the compiler alone.
    with patch.object(bc, "load_toml", lambda p: plan if p == SLOTH else load(p)), patch.object(bc, "check", lambda *_: []):
        yield


class ClimbPlanTests(unittest.TestCase):
    def test_brown_throated_sloth(self):
        parts, deferred = climb_plan.compile_climb(ROOT, "brown_throated_sloth")
        self.assertEqual(parts, {
            "routine": 'new ClimbRoutine("climb", new Wander("wander", "climb", 0.26F, 12), 3, '
                       'new Feed(new Action("feed", "browse", new Duration(400, 1200)), 0.3, 0F, '
                       'new GroundFood.Source("browse", Set.of("ground", "tree")), '
                       'new GroundFood(List.of(new GroundFood.Diet("browse", Set.of("tree"))))), '
                       'new Rest(new Action("sleep", "sleep", new Duration(12000, 36000)), 0.6, Gate.ANY, false, false, '
                       '1.0, GroundRestPlace.ANYWHERE), new GroundPlan.Recovery(8, 200), new Wander("crawl", "walk", 0.06F, 8), '
                       'new Crossing("swim", "swim", 0.43F), '
                       'new Defend("defend", "attack", 0.06F, 100, 2, 0, '
                       'ThreatStart.any(ThreatStart.all(ThreatStart.hurt(100), ThreatStart.within(2)))), '
                       'new Action("hang", "hang", new Duration(600, 2400)), new GroundPlan.Young(0.511, null), "main")'})
        self.assertEqual([], deferred)

    def test_an_alert_that_does_more_than_stay_awake_says_what_waits(self):
        for change, waits in (({"watch": {"action": "hang"}}, ["alert.watch (a climber only stays awake)"]),
                              ({"sends": "alarm"}, ["alert.sends (a climber sends no alarm)"]),
                              ({"hold": [2, 8]}, ["alert.hold (ends.threat_gone decides)"])):
            with self.subTest(change), changed_sloth(lambda plan: plan["behaviours"]["alert"].update(change)):
                self.assertEqual(waits, climb_plan.compile_climb(ROOT, "brown_throated_sloth")[1])

    def test_a_second_tiredness_for_a_time_of_day_is_refused(self):
        starts = {"any": [{"tired_above": 0.6}, {"all": [{"time_is": "day"}, {"tired_above": 0.3}]}]}
        with changed_sloth(lambda plan: plan["behaviours"]["sleep"].update(starts=starts)), \
                self.assertRaisesRegex(ValueError, "behaviours.sleep.starts: expected tired_above"):
            climb_plan.compile_climb(ROOT, "brown_throated_sloth")

    def test_only_carried_young_ride(self):
        for change, carrier, waits in (({"follows": "male"}, '"male"', []), ({"care": "follow"}, "null", ["follow"]),
                                       ({"care": "none"}, "null", [])):
            with self.subTest(change), changed_sloth(lambda plan: plan["profile"]["young"].update(change)):
                parts, deferred = climb_plan.compile_climb(ROOT, "brown_throated_sloth")
                self.assertTrue(parts["routine"].endswith(f", new GroundPlan.Young(0.511, null), {carrier})"), parts["routine"])
                self.assertEqual([d for d in deferred if d.startswith("young.care")],
                                 [f"young.care ({care}: following a parent in the crowns waits)" for care in waits])

    def test_a_crawl_it_cannot_play_stays_deferred(self):
        with changed_sloth(lambda plan: plan["behaviours"]["crawl"].update(starts={"now_and_then": 3})):
            parts, deferred = climb_plan.compile_climb(ROOT, "brown_throated_sloth")
        self.assertIn(', new GroundPlan.Recovery(8, 200), null, new Crossing("swim", "swim", 0.43F), ', parts["routine"])
        self.assertIn("crawl", deferred)
        self.assertIn("climb to a trunk that is not beside it (it does not crawl there)", deferred)

    def test_a_swim_without_a_speed_in_water_stays_deferred(self):
        with changed_sloth(lambda plan: plan["profile"]["moves"].pop("swim")):
            parts, deferred = climb_plan.compile_climb(ROOT, "brown_throated_sloth")
        self.assertIn(", 8), null, new Defend(", parts["routine"])
        self.assertIn("swim", deferred)

    def test_a_defence_that_needs_more_than_a_hit_stays_deferred(self):
        for change in ({"starts": {"threat_within": 2}}, {"starts": {"hurt": 5, "with_young": True}},
                       {"starts": {"any": [{"hurt": 5}, {"threat_within": 2}]}}, {"ends": {"threat_gone": 5}},
                       {"move": {"gait": "climb"}}):
            with self.subTest(change), changed_sloth(lambda plan: plan["behaviours"]["defend"].update(change)):
                parts, deferred = climb_plan.compile_climb(ROOT, "brown_throated_sloth")
                self.assertTrue(', new Crossing("swim", "swim", 0.43F), null, new Action("hang", ' in parts["routine"], parts["routine"])
                self.assertIn("defend", deferred)

    def test_a_pastime_that_does_not_hang_idle_in_the_tree_stays_deferred(self):
        for change in ({"starts": {"idle": True}}, {"starts": {"all": [{"now_and_then": 3}, {"in_zone": "tree"}]}},
                       {"act": {"action": "browse"}}, {"at": "tree_trunk"}):
            with self.subTest(change), changed_sloth(lambda plan: plan["behaviours"]["hang"].update(change)):
                parts, deferred = climb_plan.compile_climb(ROOT, "brown_throated_sloth")
                self.assertTrue(parts["routine"].endswith(', null, new GroundPlan.Young(0.511, null), "main")'), parts["routine"])
                self.assertIn("hang", deferred)

    def test_what_it_does_not_play_is_named(self):
        for change, key in (
                (lambda b: b["wander"].update(starts={"idle": True}), "wander.starts"),
                (lambda b: b["wander"].update(home="den"), "wander.home"),
                (lambda b: b["wander"].update(stay_in=["ground"]), "wander"),
                (lambda b: b["climb"].update(starts={"threat_within": 12}), "climb.starts"),
                (lambda b: b["feed"].update(starts={"now_and_then": 3}), "feed.starts"),
                (lambda b: b["feed"].update(source="roots"), "feed.source"),
                (lambda b: b["crawl"].update(home="den"), "crawl.home"),
                (lambda b: b["sleep"].update(at="den"), "sleep.at"),
                (lambda b: b["sleep"].update(lie={"action": "attack"}), "sleep.lie.action")):
            with self.subTest(key), changed_sloth(lambda plan: change(plan["behaviours"])):
                with self.assertRaisesRegex(ValueError, f"brown_throated_sloth/behaviour.toml behaviours.{key}: "):
                    climb_plan.compile_climb(ROOT, "brown_throated_sloth")

    def test_food_it_takes_only_on_the_ground_is_refused(self):
        with changed_sloth(lambda plan: plan["diet"][0].update(where=["ground"])):
            with self.assertRaisesRegex(ValueError, "feed.source: browse is never taken in the tree"):
                climb_plan.compile_climb(ROOT, "brown_throated_sloth")

    def test_other_animals_are_not_its(self):
        for mob in ("bison", "bear", "common_pipistrelle"):
            with self.subTest(mob), self.assertRaisesRegex(ValueError, f"{mob}/behaviour.toml behaviours.wander: "):
                climb_plan.compile_climb(ROOT, mob)


if __name__ == "__main__":
    unittest.main()
