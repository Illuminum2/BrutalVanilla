"""The ground's change_mode behaviours come from the real chamois, ibex and bear plans (#385)."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import mode_plan

IBEX = ROOT / "mobs/alpine_ibex/behaviour.toml"


@contextmanager
def changed_ibex(**keys):
    plan = copy.deepcopy(bc.load_toml(IBEX))
    plan["behaviours"]["ledge_hop"].update(keys)
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: plan if p == IBEX else load(p)):
        yield


class ModePlanTests(unittest.TestCase):
    def test_leaps(self):
        for mob in ("alpine_chamois", "alpine_ibex"):
            self.assertEqual(mode_plan.compile_modes(ROOT, mob), (
                'new ChangeMode.Plan(new ChangeMode.Hop("ledge_hop", "leap", "cliff"), null)', []), mob)

    def test_shake(self):
        self.assertEqual(mode_plan.compile_modes(ROOT, "polar_bear"), (
            'new ChangeMode.Plan(null, new ChangeMode.Shake("shake_off", "shake"))', []))

    def test_nothing_the_ground_plays(self):
        self.assertIsNone(mode_plan.compile_modes(ROOT, "bison"))
        self.assertIsNone(mode_plan.compile_modes(ROOT, "walrus"))  # its haul_out is swim_plan's

    def test_what_cannot_run_is_not_compiled(self):
        for keys in ({"starts": {"path_through": "water"}, "into": "water"}, {"into": "ground"},
                     {"starts": {"after": "graze"}}, {"sends": "alarm"}):
            with changed_ibex(**keys):
                self.assertIsNone(mode_plan.compile_modes(ROOT, "alpine_ibex"), keys)


if __name__ == "__main__":
    unittest.main()
