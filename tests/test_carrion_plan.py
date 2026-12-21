"""The carrion compiler reads a ground plan's feed on carrion through the plan checker, like the ground one (#450)."""
import unittest
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import carrion_plan


def compile_changed(mob, change):
    """Compile a plan after change(plan) edits its loaded TOML."""
    path = ROOT / f"mobs/{mob}/behaviour.toml"
    changed = bc.load_toml(path)
    change(changed)
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: changed if p == path else load(p)):
        return carrion_plan.compile_carrion(ROOT, mob)


def scavenge(**fields):
    return lambda plan: plan["behaviours"]["scavenge"].update(fields)


def carrion_diet(plan):
    return next(d for d in plan["diet"] if d.get("source") == "carrion")


class CarrionPlanTests(unittest.TestCase):
    def test_spotted_hyena(self):
        # 32.0, not 32: Java does not box an int into the record's Double.
        self.assertEqual(carrion_plan.compile_carrion(ROOT, "spotted_hyena"), (
            'new GroundPlan.Carrion(new Action("scavenge", "eat_ground", new Duration(80, 400)), '
            'new PredatorFeed.CarrionFeed("scavenge", 0.3, 32.0, Set.of("ground", "shallows")), '
            '0.5F, GroundTime.Gate.ANY)', []))

    def test_polar_bear_eats_only_where_it_stands(self):
        value, _ = carrion_plan.compile_carrion(ROOT, "polar_bear")
        self.assertIn('CarrionFeed("forage", 0.3, null, ', value)

    def test_no_carrion_feed_is_never_fed_carrion(self):
        # The bear and the skunk have carrion in their diet but no feed on it; the wolf eats only its own kills.
        for mob in ("bear", "striped_skunk", "grey_wolf", "bison"):
            with self.subTest(mob):
                self.assertEqual(carrion_plan.compile_carrion(ROOT, mob), (None, []))

    def test_diet_narrows_the_zones(self):
        value, _ = compile_changed("spotted_hyena", lambda p: carrion_diet(p).update(where=["ground"]))
        self.assertIn('32.0, Set.of("ground"))', value)

    def test_move_hold_and_time_of_day(self):
        value, _ = compile_changed("spotted_hyena", scavenge(move={"gait": "run"}, hold=[2, 3], starts={
            "all": [{"hunger_above": 0.4}, {"time_is": "night"}]}))
        self.assertEqual(value, 'new GroundPlan.Carrion(new Action("scavenge", "eat_ground", new Duration(40, 60)), '
                                'new PredatorFeed.CarrionFeed("scavenge", 0.4, null, Set.of("ground", "shallows")), '
                                '9.0F, GroundTime.Gate.is(GroundTime.Phase.NIGHT))')

    def test_its_signal_is_deferred(self):
        _, deferred = compile_changed("spotted_hyena", scavenge(sends="food"))
        self.assertEqual(deferred, ["scavenge.sends (the food signal waits)"])

    def test_unsupported_plans_name_their_key(self):
        hungry = {"hunger_above": 0.3}
        cases = {
            "no hunger": ("scavenge.starts", scavenge(starts={"carcass_within": 32})),
            "either is enough": ("scavenge.starts", scavenge(starts={"any": [hungry, {"carcass_within": 32}]})),
            "a gate it cannot keep": ("scavenge.starts", scavenge(starts={"all": [hungry, {"now_and_then": 3}]})),
            "a test twice": ("scavenge.starts", scavenge(starts={"all": [hungry, {"hunger_above": 0.5}]})),
            "a home": ("scavenge.home", scavenge(home="den")),
            "only in the shallows": ("scavenge.source", lambda p: carrion_diet(p).update(where=["shallows"])),
            "a second one": ("scavenge_again.source", lambda p: p["behaviours"].update(
                scavenge_again=dict(p["behaviours"]["scavenge"]))),
        }
        for case, (field, change) in cases.items():
            with self.subTest(case), self.assertRaisesRegex(ValueError, f"behaviours.{field}"):
                compile_changed("spotted_hyena", change)


if __name__ == "__main__":
    unittest.main()
