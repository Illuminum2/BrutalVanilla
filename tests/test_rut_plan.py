"""Rut fights compile from the real plans' interact behaviours and [[interaction]] tables."""
import copy
import unittest
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import rut_plan

BISON = ROOT / "mobs/bison/behaviour.toml"
DONE, LOSER = "new Until.ActionDone()", 'new Step(Role.LIGHTER, new Slot(false, "run"), new Until.Moved(16))'


def act(role, clip, until):
    return f'new Step(Role.{role}, new Slot(true, "{clip}"), {until})'


def go(role, gait, until):
    return f'new Step(Role.{role}, new Slot(false, "{gait}"), new Until.{until})'


# sight, seasons, forms, urge, steps
FIGHTS = {
    "bison": (24, '"autumn", "summer"', '"main", "old"', 0.7, [
        act("BOTH", "warn", DONE), go("BOTH", "walk", "Within(2)"),
        act("BOTH", "attack", "new Until.Time(new Duration(60, 160))"), LOSER]),
    "musk_ox": (32, '"summer"', '"main"', 0.7, [
        act("SELF", "warn", DONE), act("OTHER", "warn", DONE), go("BOTH", "walk", "Beyond(16)"),
        go("BOTH", "run", "Within(2)"), act("BOTH", "attack", DONE), LOSER]),
    "moose": (16, '"autumn"', '"main", "old"', 0.7, [
        act("BOTH", "warn", DONE), go("BOTH", "walk", "Within(3)"),
        act("BOTH", "thrust", "new Until.Time(new Duration(80, 200))"), LOSER.replace("run", "trot")]),
    "red_deer": (32, '"autumn"', '"main", "old"', 0.7, [
        act("SELF", "roar", DONE), act("OTHER", "roar", DONE), go("BOTH", "walk", "Within(2)"),
        act("BOTH", "clash", "new Until.Time(new Duration(80, 200))"), LOSER]),
    "reindeer": (32, '"autumn"', '"main"', 0.6, [
        go("BOTH", "walk", "Within(2)"), go("BOTH", "walk", "Time(new Duration(80, 200))"), LOSER]),
}


def compile_changed(change):
    """compile_rut of the bison with its plan changed."""
    plan = copy.deepcopy(bc.load_toml(BISON))
    change(plan["behaviours"]["fight_rival"], plan["interaction"][0])
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: plan if p == BISON else load(p)):
        return rut_plan.compile_rut(ROOT, "bison")


class RutPlanTests(unittest.TestCase):
    def test_the_five_plans(self):
        for mob, (sight, seasons, forms, urge, steps) in FIGHTS.items():
            with self.subTest(mob=mob):
                java, deferred = rut_plan.compile_rut(ROOT, mob)
                self.assertEqual(java, (
                    f'new RutDriver.Plan("fight_rival", {sight}, new RutEncounter.Plan(new Starts(Set.of({seasons}), '
                    f'Set.of({forms}), {urge}), new Other(true, Set.of({forms}), 0.3), List.of({", ".join(steps)}), '
                    f'{rut_plan.STEP_LIMIT}))'))
                self.assertEqual([d.split(" ")[0] for d in deferred], ["fight_rival.state", "interaction[0].state"])

    def test_no_fight(self):
        self.assertIsNone(rut_plan.compile_rut(ROOT, "cattle"))

    def test_other_interactions_are_refused_by_key(self):
        with self.assertRaises(ValueError) as error:
            rut_plan.compile_rut(ROOT, "griffon_vulture")
        self.assertIn("behaviour.toml behaviours.squabble.starts: ", str(error.exception))

    def test_cocks_of_any_mass_face_each_other_at_the_lek(self):
        java, deferred = rut_plan.compile_rut(ROOT, "western_capercaillie")
        steps = [act("BOTH", "display", "new Until.Time(new Duration(100, 300))"), go("LIGHTER", "walk", "Moved(6)")]
        self.assertEqual(java, (
            'new RutDriver.Plan("lek_standoff", 32, new RutEncounter.Plan(new Starts(Set.of("spring"), Set.of("main"), '
            f'0.7), new Other(true, Set.of("main"), 1.0), List.of({", ".join(steps)}), {rut_plan.STEP_LIMIT}))'))
        self.assertEqual([d.split(" ")[0] for d in deferred], ["lek_standoff.state", "interaction[0].state"])

    def test_the_ibex_spars_in_its_rut_and_in_play_all_year(self):
        java, deferred = rut_plan.compile_rut(ROOT, "alpine_ibex")
        steps = [go("BOTH", "walk", "Within(2)"), act("BOTH", "clash", "new Until.Time(new Duration(100, 300))"),
                 go("LIGHTER", "walk", "Moved(8)")]
        self.assertEqual(java, (
            'new RutDriver.Plan("spar", 32, new RutEncounter.Plan(new Starts(Set.of("winter"), Set.of("main", "old"), '
            f'0.6), new Other(true, Set.of("main", "old"), 0.3), List.of({", ".join(steps)}), {rut_plan.STEP_LIMIT}), '
            'new RutDriver.Play("play_spar", 20))'))
        self.assertEqual([d.split(" ")[0] for d in deferred], ["spar.state", "play_spar.state", "interaction[0].state"])

    def test_a_bout_in_play_is_refused_by_key(self):
        ibex = ROOT / "mobs/alpine_ibex/behaviour.toml"

        def compile_ibex(change):
            plan = copy.deepcopy(bc.load_toml(ibex))
            change(plan["behaviours"])
            load = bc.load_toml
            with patch.object(bc, "load_toml", lambda p: plan if p == ibex else load(p)):
                return rut_plan.compile_rut(ROOT, "alpine_ibex")

        def starts(*tests):
            return lambda b: b["play_spar"].update(starts={"all": list(tests)})

        for key, change in (
                ("behaviours.play_spar.starts", starts({"sex_is": "male"}, {"now_and_then": 20}, {"idle": True})),
                ("behaviours.play_spar.starts.sex_is", starts({"sex_is": "female"}, {"now_and_then": 20})),
                ("behaviours.play_spar.sends", lambda b: b["play_spar"].update(sends="alarm")),
                ("behaviours", lambda b: b.update(spar_again=copy.deepcopy(b["spar"])))):
            with self.subTest(key=key), self.assertRaises(ValueError) as error:
                compile_ibex(change)
            self.assertIn(f"mobs/alpine_ibex/behaviour.toml {key}: ", str(error.exception))

    def test_refused(self):
        def steps(*rows):
            return lambda fight, inter: inter.update(steps=list(rows))

        warn, walk = {"action": "warn"}, {"gait": "walk"}
        for key, change in (
                ("behaviours.fight_rival.sends", lambda fight, inter: fight.update(sends="alarm")),
                ("behaviours.fight_rival.starts", lambda fight, inter: fight.update(
                    starts={"all": [{"sex_is": "male"}, {"urge_above": 0.7}]})),
                ("behaviours.fight_rival.starts", lambda fight, inter: fight["starts"]["all"].append({"idle": True})),
                ("interaction[0].other.same_group", lambda fight, inter: inter["other"].update(same_group=True)),
                ("interaction[0].other.sex", lambda fight, inter: inter["other"].update(sex="female")),
                ("interaction[0].steps[0]", steps({"self": warn, "other": walk, "until": {"within": 2}})),
                ("interaction[0].steps[0].until", steps({"both": walk})),
                ("interaction[0].steps[0].until.moved", steps({"both": warn, "until": {"moved": 2}})),
                ("interaction[0].steps[0].until.action_done", steps({"both": walk, "until": {"action_done": True}})),
                ("interaction[0].steps[0].until.time", steps({"both": walk, "until": {"time": [4, 60]}})),
                ("interaction[0].steps[0].until.threat_within", steps({"both": walk, "until": {"threat_within": 4}})),
                ("interaction[0].steps", steps())):
            with self.subTest(key=key), self.assertRaises(ValueError) as error:
                compile_changed(change)
            self.assertIn(f"mobs/bison/behaviour.toml {key}: ", str(error.exception))


if __name__ == "__main__":
    unittest.main()
