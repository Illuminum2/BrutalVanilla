"""The lab uses the plan checker and the same archetype overrides as the catalogue."""
import unittest
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import ground_plan


class GroundPlanTests(unittest.TestCase):
    def test_inherited_and_overridden_threshold(self):
        plan = ROOT / "mobs/bison/behaviour.toml"
        changed = bc.load_toml(plan)
        changed["behaviours"]["graze"]["starts"] = {"hunger_above": 0.85}
        load = bc.load_toml
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            routines, deferred = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn("0.85", routines["feed"])
        self.assertIn("fight_rival", deferred)
        changed["behaviours"]["graze"]["ends"] = {"idle": True}
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            with self.assertRaisesRegex(ValueError, "bison/behaviour.toml behaviours.graze.ends"):
                ground_plan.compile_plan(ROOT, "bison")

    def test_second_species_uses_the_same_routines(self):
        routines, _ = ground_plan.compile_plan(ROOT, "red_deer")
        self.assertIn("Time.DAY", routines["rest"])
        self.assertNotIn("pastime", routines)
