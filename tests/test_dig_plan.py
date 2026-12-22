"""Digging prey out of its burrow comes from the real plan (#450)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import dig_plan

BADGER = ROOT / "mobs/badger/behaviour.toml"
SAND_CAT = ROOT / "mobs/sand_cat/behaviour.toml"
EAT = 'new Action("eat_kill", "eat_ground", new Duration(400, 1200))'

REAL = {
    "badger": ('new DigOut(new DigOut.Dig("dig_out", 0.5, 16, "badger", new Gait("walk", 0.5F), '
               'List.of(new DigOut.Diet(0.05, 2, List.of(), List.of(new HuntRoutine.Selector("kind", "rodent")), false)), '
               f'new Action("dig_out", "dig", new Duration(200, 800)), "attack"), {EAT}).heard()'),
    # No prey_within of its own: the reach of its hunt.
    "sand_cat": ('new DigOut(new DigOut.Dig("dig_prey", 0.5, 16, "sand_cat", new Gait("walk", 0.4F), '
                 'List.of(new DigOut.Diet(0.01, 0.5, List.of(), List.of(), false)), '
                 f'new Action("dig_prey", "dig", new Duration(200, 800)), "attack"), {EAT}).heard()'),
}


@contextmanager
def changed(path, change):
    plan = copy.deepcopy(bc.load_toml(path))
    change(plan)
    load = bc.load_toml
    # The checker has its own word on a broken plan; these ask the compiler alone.
    with patch.object(bc, "load_toml", lambda p: plan if p == path else load(p)), patch.object(bc, "check", lambda *_: []):
        yield


class DigPlanTests(unittest.TestCase):
    maxDiff = None

    def test_the_two_diggers(self):
        for mob, expected in REAL.items():
            with self.subTest(mob):
                self.assertEqual(dig_plan.compile_dig(ROOT, mob)[0], expected)

    def test_what_waits_is_named(self):
        for mob, names in {
            "badger": ("diet[3].where ground ", "the dug ground "),
            "sand_cat": ("carry ", "the dug ground "),
        }.items():
            with self.subTest(mob):
                deferred = dig_plan.compile_dig(ROOT, mob)[1]
                for name in names:
                    self.assertTrue(any(d.startswith(name) for d in deferred), (name, deferred))

    def test_a_dig_that_sends_nothing_is_silent(self):
        with changed(BADGER, lambda p: p["behaviours"]["dig_out"].update(sends="")):
            self.assertNotIn(".heard()", dig_plan.compile_dig(ROOT, "badger")[0])

    def test_another_signal_of_a_dig_waits(self):
        with changed(BADGER, lambda p: p["behaviours"]["dig_out"].update(sends="alarm")):
            expression, deferred = dig_plan.compile_dig(ROOT, "badger")
        self.assertNotIn(".heard()", expression)
        self.assertIn("dig_out.sends (alarm is not sent)", deferred)

    def test_a_plan_without_dig_out_has_none(self):
        for mob in ("bison", "eurasian_lynx", "bear"):
            with self.subTest(mob):
                self.assertIsNone(dig_plan.compile_dig(ROOT, mob))

    def test_a_dig_without_a_finish_is_refused(self):
        with changed(BADGER, lambda p: p["behaviours"]["dig_out"].pop("finish")):
            with self.assertRaisesRegex(ValueError, r"dig_out\.finish: needs a finish"):
                dig_plan.compile_dig(ROOT, "badger")

    def test_a_finish_without_a_hit_is_refused(self):
        with changed(BADGER, lambda p: p["behaviours"]["dig_out"].update(finish={"action": "dig"})):
            with self.assertRaisesRegex(ValueError, r"finish\.action: dig has no hit mark"):
                dig_plan.compile_dig(ROOT, "badger")

    def test_an_authored_hold_is_used(self):
        with changed(BADGER, lambda p: p["behaviours"]["dig_out"].update(hold=[5, 6])):
            self.assertIn('new Action("dig_out", "dig", new Duration(100, 120))', dig_plan.compile_dig(ROOT, "badger")[0])

    def test_without_a_reach_or_a_hunt_it_is_refused(self):
        def change(plan):
            plan["behaviours"]["dig_prey"]["starts"] = {"hunger_above": 0.5}
            plan["behaviours"]["hunt"]["starts"] = {"all": [{"hunger_above": 0.6}]}
        with changed(SAND_CAT, change):
            with self.assertRaisesRegex(ValueError, "needs prey_within"):
                dig_plan.compile_dig(ROOT, "sand_cat")

    def test_a_diet_with_no_burrow_is_deferred(self):
        def change(plan):
            next(d for d in plan["diet"] if d.get("how") == "dig")["where"] = ["ground"]
        with changed(BADGER, change):
            with self.assertRaisesRegex(ValueError, "no animals taken by dig at a burrow"):
                dig_plan.compile_dig(ROOT, "badger")

    def test_other_starts_are_refused(self):
        def change(plan):
            plan["behaviours"]["dig_out"]["starts"] = {"all": [{"hunger_above": 0.5}, {"time_is": "night"}]}
        with changed(BADGER, change):
            with self.assertRaisesRegex(ValueError, "expected hunger_above"):
                dig_plan.compile_dig(ROOT, "badger")


if __name__ == "__main__":
    unittest.main()
