"""The inputs of a hunter that takes its prey from the water come from its real plan (#450, #448)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import water_hunt_plan

CROCODILE = ROOT / "mobs/crocodile/behaviour.toml"
CROCODILE_JAVA = (
    'new WaterHuntDriver.Plan(new HuntRoutine(new Hunt("hunt", 0.6, 8, null, "crocodile", '
    'Set.of("ground", "shallows", "water"), List.of(new Diet(1, 500, Map.of("shallows", 6.2F, "water", 6.2F), '
    'How.AMBUSH, List.of(), List.of(new Selector("kind", "hoofed")), false)), null, '
    'new Chase(new Gait("swim", 6.2F), 12), "attack", false, new Duration(60, 160)), '
    'new Action("eat_kill", "eat_ground", new Duration(600, 2400))).weighs(400), '
    'new WaterHuntDriver.Roll("death_roll", "death_roll", Set.of("water")), 0.4F)')


@contextmanager
def changed_crocodile(change):
    plan = copy.deepcopy(bc.load_toml(CROCODILE))
    change(plan)
    load = bc.load_toml
    # The checker has its own word on a broken plan; these ask the compiler alone.
    with patch.object(bc, "load_toml", lambda p: plan if p == CROCODILE else load(p)), \
            patch.object(bc, "check", lambda *_: []):
        yield


class WaterHuntPlanTests(unittest.TestCase):
    maxDiff = None

    def test_the_crocodile(self):
        java, deferred = water_hunt_plan.compile_water_hunt(ROOT, "crocodile")
        self.assertEqual(java, CROCODILE_JAVA)
        for name in ("eat_kill.returns ", "eat_kill.sends ", "giving way at its kill"):
            with self.subTest(name):
                self.assertTrue(any(d.startswith(name) for d in deferred), deferred)

    def test_ground_hunters_and_plans_without_a_hunt_are_not_its(self):
        for mob in ("eurasian_lynx", "grey_wolf", "bear", "bison", "golden_eagle", "northern_pike"):
            with self.subTest(mob):
                self.assertIsNone(water_hunt_plan.compile_water_hunt(ROOT, mob))

    def test_the_orca_and_shark_eat_in_bites(self):
        """Their attack has no loop to hold; the orca's chase is heard, the shark's gills need no breath."""
        orca, deferred = water_hunt_plan.compile_water_hunt(ROOT, "orca")
        self.assertIn('new Action("eat_kill", "attack", new Duration(400, 1200))).heard().weighs(5000), null, 0F)', orca)
        self.assertFalse(any(d.startswith("hunt.sends") for d in deferred), deferred)
        shark = water_hunt_plan.compile_water_hunt(ROOT, "great_white_shark")[0]
        self.assertIn('new Chase(new Gait("charge", 6.9F), 30), "attack", true, new Duration(80, 200)), '
                      'new Action("eat_kill", "attack", new Duration(400, 1200))).weighs(1100), null, 0F, true)', shark)

    def test_the_other_swimming_hunters_say_what_they_lack(self):
        """Their fish feeds run without it; their hunts wait for these, named."""
        for mob, key in (("eurasian_otter", "behaviours.hunt.finish.action"),
                         ("grey_seal", "behaviours.hunt.finish.action")):
            with self.subTest(mob), self.assertRaises(ValueError) as caught:
                water_hunt_plan.compile_water_hunt(ROOT, mob)
            self.assertTrue(str(caught.exception).startswith(f"mobs/{mob}/behaviour.toml {key}: "), str(caught.exception))

    def test_without_a_roll_it_eats_on_has_food(self):
        def change(p):
            p["behaviours"]["death_roll"] = False
            p["behaviours"]["eat_kill"]["starts"] = {"has_food": True}
        with changed_crocodile(change):
            java = water_hunt_plan.compile_water_hunt(ROOT, "crocodile")[0]
        self.assertIn("))).weighs(400), null, 0.4F)", java)

    def test_what_it_does_not_play_is_named(self):
        def behaviour(name, **keys):
            return lambda p: p["behaviours"][name].update(keys)

        for change, key in (
                (behaviour("hunt", carry=1), "behaviours.hunt.carry"),
                (behaviour("hunt", starts={"all": [{"hunger_above": 0.6}, {"prey_within": 8}, {"time_is": "night"}]}),
                 "behaviours.hunt.starts"),
                (behaviour("hunt", finish={"action": "hiss"}), "behaviours.hunt.finish.action"),
                (behaviour("hunt", finish={"action": "attack", "gait": "run"}), "behaviours.hunt.finish.gait"),
                (behaviour("hunt", chase_max=0), "behaviours.hunt.chase_max"),
                (behaviour("death_roll", steps=[{"action": "death_roll"}]), "behaviours.death_roll.steps"),
                (behaviour("death_roll", steps=[{"action": "hiss", "until": {"action_done": True}}]),
                 "behaviours.death_roll.steps"),
                (behaviour("death_roll", starts={"all": [{"has_food": True}, {"in_zone": "water"}]}),
                 "behaviours.death_roll.starts"),
                (behaviour("eat_kill", starts={"has_food": True}), "behaviours.eat_kill.starts"),
                (lambda p: p["diet"][0].update(where=["air"]), "diet[0].where"),
                (lambda p: p["diet"][0].update(how="stoop"), "diet")):
            with self.subTest(key), changed_crocodile(change):
                with self.assertRaises(ValueError) as caught:
                    water_hunt_plan.compile_water_hunt(ROOT, "crocodile")
                self.assertTrue(str(caught.exception).startswith(f"mobs/crocodile/behaviour.toml {key}: "),
                                str(caught.exception))


if __name__ == "__main__":
    unittest.main()
