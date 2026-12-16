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

    def test_threat_responses_and_wake_come_from_the_plan(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn('new Alert("alert", "alert", 16, true, true, 200)', routines["threats"])
        self.assertIn('new Defend("defend", "attack", 8.2F, 20, 100, 16)', routines["threats"])
        self.assertIn("Time.NIGHT, true, 0.6)", routines["rest"])
        self.assertNotIn("defend", deferred)
        _, deferred = ground_plan.compile_plan(ROOT, "red_deer")
        self.assertIn("threat responses (wait for flee)", deferred)

    def test_solitary_flee_compiles_for_the_donkey(self):
        """#355: its alert and flee run, and only the calls wait for their template."""
        _, deferred = ground_plan.compile_plan(ROOT, "donkey")
        self.assertEqual({"bray", "bray_at_threat"}, set(deferred))

    def test_call_at_a_threat_does_not_hold_back_the_responses(self):
        plan = ROOT / "mobs/bison/behaviour.toml"
        changed = bc.load_toml(plan)
        changed["behaviours"]["snort"] = {"template": "call", "call": {"action": "alert"},
                                          "starts": {"threat_within": 12}}
        load = bc.load_toml
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            routines, deferred = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn("threats", routines)
        self.assertIn("snort", deferred)
        _, deferred = ground_plan.compile_plan(ROOT, "donkey")
        self.assertIn("bray_at_threat", deferred)
        self.assertIn("threat responses (wait for flee)", deferred)

    def test_unsupported_threat_key_names_the_mob_and_key(self):
        plan = ROOT / "mobs/bison/behaviour.toml"
        load = bc.load_toml
        for behaviour, field, value, key in [
            ("defend", "bluff", 0.5, "behaviours.defend.bluff"),
            ("warn", "starts", {"hurt": 3}, "behaviours.warn.starts"),
            ("alert", "ends", {"beyond": 3}, "behaviours.alert.ends"),
            ("defend", "starts", {"hurt": 8}, "behaviours.defend.starts.hurt"),
        ]:
            changed = bc.load_toml(plan)
            changed["behaviours"][behaviour][field] = value
            with self.subTest(key=key), \
                    patch.object(bc, "load_toml", lambda p, c=changed: c if p == plan else load(p)), \
                    self.assertRaisesRegex(ValueError, f"bison/behaviour.toml {key}"):
                ground_plan.compile_plan(ROOT, "bison")

    def test_regrouping_comes_from_the_plan_and_its_archetype(self):
        routines, _ = ground_plan.compile_plan(ROOT, "cattle")
        self.assertEqual('new Follow("follow_herd", "walk", 0.6F, "trot", 12, 12, 24)', routines["follow_group"])
        routines, _ = ground_plan.compile_plan(ROOT, "domestic_sheep")   # its own keep_within, sight good
        self.assertEqual('new Follow("follow_herd", "walk", 0.7F, "run", 6, 6, 32)', routines["follow_group"])
        routines, deferred = ground_plan.compile_plan(ROOT, "woolly_rhinoceros")
        self.assertNotIn("follow_group", routines)
        self.assertIn("follow_herd (social.form is alone)", deferred)

    def test_regrouping_that_could_not_work_names_the_key(self):
        plan = ROOT / "mobs/cattle/behaviour.toml"
        load = bc.load_toml
        for field, value, key in [
            ("keep_within", 20, "behaviours.follow_herd.keep_within"),
            ("starts", {"group_beyond": 30}, "behaviours.follow_herd.starts.group_beyond"),
            ("starts", {"idle": True}, "behaviours.follow_herd.starts"),
        ]:
            changed = bc.load_toml(plan)
            changed["behaviours"]["follow_herd"][field] = value
            with self.subTest(key=key), \
                    patch.object(bc, "load_toml", lambda p, c=changed: c if p == plan else load(p)), \
                    self.assertRaisesRegex(ValueError, f"cattle/behaviour.toml {key}"):
                ground_plan.compile_plan(ROOT, "cattle")
