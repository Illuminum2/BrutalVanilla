"""The inputs of an animal that lives on the wing come from its real plan (#449)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import flit_plan
import young_plan

BAT = ROOT / "mobs/common_pipistrelle/behaviour.toml"


@contextmanager
def changed_bat(change):
    plan = copy.deepcopy(bc.load_toml(BAT))
    change(plan["behaviours"])
    load = bc.load_toml
    # The checker has its own word on a broken plan; these ask the compiler alone.
    with patch.object(bc, "load_toml", lambda p: plan if p == BAT else load(p)), patch.object(bc, "check", lambda *_: []):
        yield


class FlitPlanTests(unittest.TestCase):
    def test_common_pipistrelle(self):
        parts, deferred = flit_plan.compile_flit(ROOT, "common_pipistrelle")
        self.assertEqual(parts, {
            "routine": 'new FlitRoutine(new Flit("wander", 32), new Hawk("hawk_insects", 0.3, new Duration(400, 1200)), '
                       'new Rest(new Action("sleep", "roost", new Duration(1200, 6000)), 0.6, "roost", true, new GroundPlan.Recovery(20, 200)), '
                       'new Airborne("get_airborne", 1, 5, 20))',
            "rest": "Gate.is(Phase.DAY)",
            "fly": 'new Gait("fly", 5.2F)',
            "home": "roost",
            "threats": 'new FlightThreats.Plan(0.005, 70, new FlightThreats.Flee("flee", 5.2F, 12, false, 100, 20, 60, '
                       'new Duration(200, 400), false), new GroundPlan.Alert("alert", null, 20, true, false, 200), null, 0.8)',
            "ground": 'new FlitGround(new FlitGround.Crawl("crawl", 2, 0.17F), '
                      'new FlitGround.ComeDown("come_down", 0.85, 48, 3, 10))',
            "young": 'new GroundPlan.Young(0.843, new GroundPlan.Follow("follow_parent", "fly", 5.2F, null, 6, 3, 48))',
        })
        self.assertFalse(any(d.startswith("young.care") for d in deferred), deferred)
        self.assertFalse(any(d.startswith(("alert", "wander", "hawk_insects", "get_airborne", "sleep.wake", "recovery", "crawl",
                                          "come_down"))
                             for d in deferred), deferred)

    def test_young_that_do_not_follow(self):
        """Young on their own follow nobody, and riding on a parent waits by its name."""
        plan = bc.load_toml(BAT)
        for care, waits in (("none", []), ("carried", ["young.care (carried: riding on its parent waits)"])):
            with self.subTest(care=care):
                plan["profile"]["young"]["care"] = care
                self.assertEqual(("new GroundPlan.Young(0.843, null)", waits),
                                 young_plan.compile_flying_young(plan, bc.Vocab(ROOT), "fly", 5.2))

    def test_a_rest_without_a_time_of_day(self):
        with changed_bat(lambda b: b["sleep"].update(starts={"tired_above": 0.5})):
            parts, _ = flit_plan.compile_flit(ROOT, "common_pipistrelle")
        self.assertEqual(parts["rest"], "Gate.ANY.not()")
        self.assertIn('0.5, "roost", true,', parts["routine"])

    def test_a_second_tiredness_for_a_time_of_day_is_refused(self):
        starts = {"any": [{"tired_above": 0.6}, {"all": [{"time_is": "day"}, {"tired_above": 0.3}]}]}
        with changed_bat(lambda b: b["sleep"].update(starts=starts)), \
                self.assertRaisesRegex(ValueError, "behaviours.sleep.starts: expected tired_above"):
            flit_plan.compile_flit(ROOT, "common_pipistrelle")

    def test_young_that_follow_another_form_than_main_say_so(self):
        plan = bc.load_toml(BAT)
        plan["profile"]["young"]["follows"] = "female"
        self.assertEqual(["young.follows (female: it follows the parent named at its birth, else the nearest grown one of any form)"],
                         young_plan.compile_flying_young(plan, bc.Vocab(ROOT), "fly", 5.2)[1])

    def test_a_hit_wakes_it_as_its_plan_says(self):
        with changed_bat(lambda b: b["sleep"].update(wake="release")):
            parts, _ = flit_plan.compile_flit(ROOT, "common_pipistrelle")
        self.assertIn('0.6, "roost", false, new GroundPlan.Recovery(20, 200)),', parts["routine"])

    def test_without_an_alert_recovery_is_deferred_by_name(self):
        merged = bc.merged_behaviours
        # The archetype gives it the alert, so it is taken out after the merge.
        with patch.object(bc, "merged_behaviours",
                          lambda *a: {n: b for n, b in merged(*a).items() if b.get("template") != "alert"}):
            parts, deferred = flit_plan.compile_flit(ROOT, "common_pipistrelle")
        self.assertIn('0.6, "roost", true, null),', parts["routine"])
        self.assertIn("recovery after a hit (expected one alert, found 0)", deferred)

    def test_what_it_does_not_play_is_named(self):
        def two_steps(b):
            b["hawk_insects"]["steps"].append({"action": "land"})

        for change, key in (
                (lambda b: b["wander"].update(starts={"idle": True}), "wander.starts"),
                (lambda b: b["wander"].update(stay_in=["air"]), "wander.stay_in"),
                (two_steps, "hawk_insects.steps"),
                (lambda b: b["hawk_insects"].update(starts={"hunger_above": 0.3}), "hawk_insects.starts"),
                (lambda b: b.pop("hawk_insects"), "steps"),
                (lambda b: b["sleep"].update(at="burrow"), "sleep.at"),
                (lambda b: b["sleep"].update(starts={"all": [{"tired_above": 0.6}, {"time_is": "day"}]}), "sleep.starts"),
                (lambda b: b["sleep"].update(lie={"action": "land"}), "sleep.lie.action"),
                (lambda b: b.pop("get_airborne"), "fly_to"),
                (lambda b: b["get_airborne"].update(to="roost"), "get_airborne.to")):
            with self.subTest(key), changed_bat(change):
                with self.assertRaisesRegex(ValueError, f"common_pipistrelle/behaviour.toml behaviours.{key}: "):
                    flit_plan.compile_flit(ROOT, "common_pipistrelle")

    def test_other_animals_are_not_its(self):
        for mob, key in (("griffon_vulture", "soar"), ("bison", "wander.move.gait")):
            with self.subTest(mob), self.assertRaisesRegex(ValueError, f"{mob}/behaviour.toml behaviours.{key}: "):
                flit_plan.compile_flit(ROOT, mob)


if __name__ == "__main__":
    unittest.main()
