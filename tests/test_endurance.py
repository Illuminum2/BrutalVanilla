"""How long an animal holds its run, worked out from its plan (tools/endurance.py)."""
import unittest

from helpers import ROOT

import behaviour_check as bc
import endurance

VOCAB = bc.Vocab(ROOT)


def plan(kinds=("mammal",), how=None, mass=100, own=None, moves=None):
    profile = {"kinds": list(kinds), "mass": mass, "moves": moves or {"ground": {"walk": 1, "run": 8}}}
    if own:
        profile["endurance"] = own
    return {"profile": profile, "diet": [{"source": "carrion"}] + ([{"takes": "animal", "how": how}] if how else [])}


class EnduranceTests(unittest.TestCase):
    def test_a_pursuer_tires_before_its_prey_and_then_keeps_more_of_its_speed(self):
        _, sprint, spent, _ = endurance.endurance(plan(how="ambush"), VOCAB)
        _, prey, held, _ = endurance.endurance(plan(("mammal", "hoofed")), VOCAB)
        _, hunt, long, _ = endurance.endurance(plan(how="pursuit"), VOCAB)
        self.assertTrue(sprint < hunt < prey and spent < held < long)

    def test_a_heavier_one_lasts_longer(self):
        bursts = [endurance.endurance(plan(mass=mass), VOCAB)[1] for mass in (1, 20, 300)]
        self.assertEqual(bursts, sorted(set(bursts)))

    def test_its_own_figures_go_first(self):
        self.assertEqual(endurance.endurance(plan(own={"burst": 40, "drop": 6}), VOCAB)[1:],
                         (40, VOCAB.profile["endurance"]["other"]["stamina"], 6))

    def test_one_that_does_not_run_does_not_tire(self):
        self.assertEqual(endurance.java(plan(moves={"swim": {"swim": 2}}), VOCAB), "")
        self.assertIn(".running(new Endurance(8F, ", endurance.java(plan(), VOCAB))


if __name__ == "__main__":
    unittest.main()
