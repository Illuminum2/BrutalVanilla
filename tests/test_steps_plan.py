"""Behaviours written as steps come from the real red squirrel and goblin plans (#385)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import steps_plan


@contextmanager
def changed(mob, change):
    path = ROOT / "mobs" / mob / "behaviour.toml"
    plan = copy.deepcopy(bc.load_toml(path))
    change(plan["behaviours"])
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: plan if p == path else load(p)):
        yield


class StepsPlanTests(unittest.TestCase):
    def test_red_squirrel_cache(self):
        self.assertEqual(steps_plan.compile_steps(ROOT, "red_squirrel"), (
            'List.of(new PlanSteps.Plan("cache", "feeding", 0.3, 2, GroundSeason.of(List.of("autumn")), '
            'Double.POSITIVE_INFINITY, 0, PlanSteps.Step.action("bury")))', []))

    def test_goblin_skulk(self):
        self.assertEqual(steps_plan.compile_steps(ROOT, "goblin"), (
            'List.of(new PlanSteps.Plan("skulk", "stalking", Double.POSITIVE_INFINITY, 0, GroundSeason.ANY, 24, 16, '
            'PlanSteps.Step.approach("stalk", 0.26F, new GroundPlan.Duration(100, 300), 10)))', []))

    def test_the_others_are_deferred_by_key(self):
        for mob, key in {"crocodile": "death_roll.starts.has_food", "sand_cat": "listen.starts.hunger_above",
                         "common_pipistrelle": "hawk_insects.starts.hunger_above",
                         "saiga_antelope": "spring_up.sends",
                         "three_banded_armadillo": "roll_up.sends"}.items():
            with self.subTest(mob):
                expression, deferred = steps_plan.compile_steps(ROOT, mob)
                self.assertEqual(expression, "List.of()")
                self.assertEqual([d.split(":")[0] for d in deferred], [key])

    def test_no_steps(self):
        self.assertIsNone(steps_plan.compile_steps(ROOT, "bison"))

    def test_what_cannot_run_is_named(self):
        def skulk(**change):
            with changed("goblin", lambda b: b["skulk"].update(change)):
                expression, deferred = steps_plan.compile_steps(ROOT, "goblin")
            self.assertEqual(expression, "List.of()")
            return deferred[0].split(":")[0]

        step = {"gait": "stalk", "until": {"time": [5, 15]}}
        self.assertEqual(skulk(steps=[step]), "skulk.steps.until")
        self.assertEqual(skulk(steps=[step, step]), "skulk.steps")
        self.assertEqual(skulk(steps=[{"gait": "stalk", "until": {"moved": 3}}]), "skulk.steps.until.moved")
        self.assertEqual(skulk(starts={"group_beyond": 16}), "skulk.steps.until")
        self.assertEqual(skulk(starts={"any": [{"threat_within": 24}, {"group_beyond": 16}]}), "skulk.starts.any")


if __name__ == "__main__":
    unittest.main()
