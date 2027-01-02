"""One authoring contract for both the lab and generated game registrations."""
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from helpers import ROOT
import behaviour_check as bc
import ground_plan


class MovementTests(unittest.TestCase):
    LEAP = {"span": 2.0, "rise": 0.6, "ticks": 8}

    def compile(self, mob: str, movement: object) -> tuple[dict, list[str]]:
        path = ROOT / "mobs" / mob / "behaviour.toml"
        load = bc.load_toml
        source = load(path) | {"movement": movement}
        with patch.object(bc, "load_toml", lambda p: source if p == path else load(p)):
            return ground_plan.compile_plan(ROOT, mob)

    def test_options_are_generated_without_changing_the_other_bindings(self):
        for mob, options, expected in (
                ("african_bush_elephant", {"ground": True}, "new GroundMovement(null)"),
                ("african_bush_elephant", {"ground": True, "ground_feeds": ["graze"]},
                 'new GroundMovement(null, Set.of("graze"))'),
                ("red_squirrel", {"ground": True, "leap": self.LEAP},
                 "new GroundMovement(new GroundMovement.Leap(2.0, 0.6, 8))")):
            before, deferred = ground_plan.compile_plan(ROOT, mob)
            after, waiting = self.compile(mob, options)
            self.assertEqual(waiting, deferred)
            self.assertEqual({k: v for k, v in before.items() if k != "wander"},
                             {k: v for k, v in after.items() if k != "wander"})
            with tempfile.TemporaryDirectory() as tmp:
                out = Path(tmp) / "ExamplePlan.java"
                ground_plan.write_plan(out, mob, after)
                source = out.read_text(encoding="utf-8")
                self.assertIn("import brutalvanilla.kit.GroundMovement;", source)
                self.assertIn(".withMovement(" + expected + ")", source)

    def test_control_plan_retains_its_generated_source(self):
        control, _ = ground_plan.compile_plan(ROOT, "woolly_rhinoceros")
        self.assertNotIn("withMovement", control["wander"])
        self.assertIn(".sweeping(", control["threats"])

    def test_bad_field_names_and_unexecutable_limits_fail_at_the_field(self):
        for movement, key in (
                (False, ""), ({}, ".ground"), ({"ground": 1}, ".ground"),
                ({"ground": True, "wings": True}, ".wings"),
                ({"ground": True, "leap": 4}, ".leap"),
                ({"ground": True, "leap": {"span": 2, "rise": 0.5}}, ".leap.ticks"),
                *[({"ground": True, "leap": self.LEAP | {k: v}}, ".leap." + k)
                  for k, v in (("range", 3), ("ticks", 7.5), ("ticks", True), ("span", 10),
                               ("rise", float("nan")), ("rise", 0), ("rise", 0.95),
                               ("ticks", 4), ("ticks", 99))]):
            with self.subTest(movement=movement), self.assertRaisesRegex(ValueError, "movement" + key + ":"):
                self.compile("red_squirrel", movement)

    def test_a_leap_needs_an_actual_climb(self):
        with self.assertRaisesRegex(ValueError, "movement.leap: .*climb"):
            self.compile("african_bush_elephant", {"ground": True, "leap": self.LEAP})

    def test_ground_feeds_need_a_unique_measured_clip(self):
        for clips in ("graze", [], [[]], ["warn"], ["graze", "graze"], ["browse"]):
            with self.subTest(clips=clips), self.assertRaisesRegex(ValueError, "movement.ground_feeds:"):
                self.compile("african_bush_elephant", {"ground": True, "ground_feeds": clips})
