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
    'new Action("eat_kill", "eat_ground", new Duration(600, 2400)), null, 2).weighs(400), '
    'new WaterHuntDriver.Roll("death_roll", "death_roll", Set.of("water")), 0.4F)'
    '.with(new FoodSignal.Comes(new GroundCalls.Sends("food", Set.of(SignalDelivery.Channel.SEEN), 16, '
    'Map.of(SignalDelivery.Relation.EATS_IT, "come_if_heavier")), Map.of()))')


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
        self.assertFalse([d for d in deferred if "coming to a kill" in d], deferred)
        self.assertFalse([d for d in deferred if d.startswith("eat_kill")], deferred)

    def test_ground_hunters_and_plans_without_a_hunt_are_not_its(self):
        for mob in ("eurasian_lynx", "grey_wolf", "bear", "bison", "golden_eagle", "heron"):
            with self.subTest(mob):
                self.assertIsNone(water_hunt_plan.compile_water_hunt(ROOT, mob))

    def test_the_orca_and_shark_eat_in_bites(self):
        """Their attack has no loop to hold; the orca's chase is heard, the shark's gills need no breath."""
        orca, deferred = water_hunt_plan.compile_water_hunt(ROOT, "orca")
        self.assertIn('new Action("eat_kill", "attack", new Duration(400, 1200))).heard().weighs(5000), null, 0F)', orca)
        self.assertFalse(any(d.startswith("hunt.sends") for d in deferred), deferred)
        shark = water_hunt_plan.compile_water_hunt(ROOT, "great_white_shark")[0]
        self.assertIn('new Chase(new Gait("charge", 6.9F), 30), "attack", true, new Duration(80, 200)), '
                      'new Action("eat_kill", "attack", new Duration(400, 1200)), null, 2).weighs(1100), null, 0F, true)', shark)

    def test_only_the_orca_hunts_together(self):
        """Its plan says so on the chase; the grey seal lives in a colony and hunts for itself."""
        orca, deferred = water_hunt_plan.compile_water_hunt(ROOT, "orca")
        self.assertIn('"attack", true, new Duration(600, 1800), true), ', orca)
        self.assertFalse([d for d in deferred if "each hunts for itself" in d], deferred)
        for mob in ("grey_seal", "great_white_shark", "crocodile"):
            with self.subTest(mob):
                self.assertNotRegex(water_hunt_plan.compile_water_hunt(ROOT, mob)[0], r"new Duration\(\d+, \d+\), true\)")
        self.assertIn("group hunting (each hunts for itself)", water_hunt_plan.compile_water_hunt(ROOT, "grey_seal")[1])

    def test_the_pike_lurks_and_swallows(self):
        """Its stalk is its wait; no eat_kill, so none is compiled."""
        java, deferred = water_hunt_plan.compile_water_hunt(ROOT, "northern_pike")
        self.assertIn('How.STRIKE, ', java)
        self.assertIn('new Stalk(new Gait("swim", 3.4F), "lurk", 2), new Chase(new Gait("swim", 3.4F), 8), '
                      '"attack", true, new Duration(200, 1200)), null).weighs(5), null, 0F, true)', java)
        self.assertFalse(any(d.startswith(("eat_kill", "hunt")) for d in deferred), deferred)

    def test_the_otter_and_seal_eat_with_the_clip_that_kills(self):
        otter, deferred = water_hunt_plan.compile_water_hunt(ROOT, "eurasian_otter")
        self.assertIn('"eat_ground", false, new Duration(200, 400)), new Action("eat_kill", "eat_ground", '
                      'new Duration(300, 800)), new Carry("carry", new Gait("swim", 2.6F), '
                      'new GroundRestPlace("bank", "ground"), null), 0).weighs(8), null, 0.5F)', otter)
        self.assertFalse([d for d in deferred if d.startswith("carry")], deferred)
        seal = water_hunt_plan.compile_water_hunt(ROOT, "grey_seal")[0]
        self.assertIn('"eat_ground", true, new Duration(200, 400)), new Action("eat_kill", "eat_ground", ', seal)

    def test_without_a_roll_it_eats_on_has_food(self):
        def change(p):
            p["behaviours"]["death_roll"] = False
            p["behaviours"]["eat_kill"]["starts"] = {"has_food": True}
        with changed_crocodile(change):
            java = water_hunt_plan.compile_water_hunt(ROOT, "crocodile")[0]
        self.assertIn(")), null, 2).weighs(400), null, 0.4F)", java)

    def test_only_a_carrion_eater_comes_to_anothers_kill(self):
        def change(plan):
            plan["diet"] = [d for d in plan["diet"] if d.get("source") != "carrion"]
        with changed_crocodile(change):
            self.assertNotIn("FoodSignal", water_hunt_plan.compile_water_hunt(ROOT, "crocodile")[0])
        for mob in ("great_white_shark", "orca", "grey_seal"):
            self.assertNotIn("FoodSignal", water_hunt_plan.compile_water_hunt(ROOT, mob)[0], mob)

        def come(plan):
            plan["reactions"] = {"food": {"eats_it": "come"}}
        with changed_crocodile(come):
            self.assertIn('Map.of(SignalDelivery.Relation.EATS_IT, "come")))',
                          water_hunt_plan.compile_water_hunt(ROOT, "crocodile")[0])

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
