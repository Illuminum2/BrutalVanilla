"""The inputs of a lone ground hunter come from its real plan (#450)."""
import copy
import tomllib
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import ground_plan
import hunt_plan

LYNX = ROOT / "mobs/eurasian_lynx/behaviour.toml"
CARNIVORE = 'List.of(new Selector("kind", "carnivore"))'
HOOFED = 'List.of(new Selector("kind", "hoofed"))'
RODENT = 'List.of(new Selector("kind", "rodent"))'
NONE = "List.of()"
# Where a hunter can follow prey besides the ground.
ZONES = {"domestic_cat": 'Set.of("ground", "tree")', "ocelot": 'Set.of("ground", "tree")',
         "eurasian_lynx": 'Set.of("ground", "tree")', "tiger": 'Set.of("ground", "water")',
         "sand_cat": 'Set.of("burrow", "ground")'}


def carry(speed, to="cover", zone="ground", threat="null", returns=0):
    """What follows its eat_kill action: its carry and returns."""
    place = lambda p, z: f'new GroundRestPlace("{p}", "{z}")'
    return (f', new Carry("carry", new Gait("walk", {speed}F), {place(to, zone)}, {threat}), '
            f'{returns}')


def stalker(mob, within, mass, where, never, prefers, stalk, run, chase, hold, tail=""):
    zones = ZONES.get(mob, 'Set.of("ground")')
    walk = tomllib.loads((ROOT / "mobs" / mob / "behaviour.toml").read_text())["profile"]["moves"]["ground"]["walk"]
    return (f'new HuntRoutine(new Hunt("hunt", 0.6, {within}, null, "{mob}", '
            f'{zones}, '
            f'List.of(new Diet({mass}, Map.of({where}), How.AMBUSH, {never}, {prefers}, false)), '
            f'new Stalk(new Gait("stalk", {stalk}F), "pounce", 4, true, new Gait("walk", {walk}F)), new Chase(new Gait("run", {run}F), {chase}), '
            f'"attack", false, new Duration(1200, 1800)), new Action("eat_kill", "eat_ground", new Duration({hold})){tail})')


REAL = {
    "domestic_cat": stalker("domestic_cat", 16, "0.01, 1", '"ground", 7.9F', NONE, RODENT, 0.12, 7.9, 30, "400, 1200", carry(0.4)),
    "eurasian_lynx": stalker("eurasian_lynx", 24, "1, 60", '"cliff", 8.5F, "ground", 8.5F', CARNIVORE, HOOFED, 0.25, 8.5, 30, "600, 1800", carry(0.5, returns=2)),
    "sabre_toothed_tiger": stalker("sabre_toothed_tiger", 20, "100, 1500", '"ground", 7.6F', CARNIVORE, HOOFED, 0.15, 7.6, 12, "600, 1800", carry(0.4)),
    "lion": stalker("lion", 24, "30, 600", '"ground", 8.5F', CARNIVORE, HOOFED, 0.15, 8.5, 30, "600, 1800", carry(0.6, threat=16.0)),
    "tiger": stalker("tiger", 24, "20, 900", '"ground", 8.5F, "shallows", 8.5F', CARNIVORE, HOOFED, 0.2, 8.5, 30, "600, 1800", carry(0.5, returns=2)),
    "ocelot": stalker("ocelot", 24, "0.05, 10", '"ground", 7.3F', NONE, 'List.of(new Selector("kind", "bird"))', 0.2, 7.3, 16, "400, 1200", carry(0.4)),
    "sand_cat": stalker("sand_cat", 16, "0.01, 2", '"ground", 7.3F', NONE, RODENT, 0.1, 7.3, 30, "400, 1200", carry(0.4, to="burrow", zone="burrow")),
    "grey_wolf": ('new HuntRoutine(new Hunt("hunt", 0.6, 32, null, "grey_wolf", Set.of("ground", "water"), '
                  'List.of(new Diet(1, 500, Map.of("cliff", 8.5F, "ground", 8.5F, "shallows", 8.5F), How.PURSUIT, '
                  f'{CARNIVORE}, {HOOFED}, false)), null, new Chase(new Gait("run", 8.5F), 200), "attack", true, '
                  'new Duration(600, 1800), true), new Action("eat_kill", "eat_ground", new Duration(600, 1800)), null, 1)'),
    "goblin": ('new HuntRoutine(new Hunt("hunt", 0.6, 32, 10.0, "goblin", Set.of("ground"), '
               'List.of(new Diet(0.5, 30, Map.of("ground", 5.8F), How.PURSUIT, List.of(), List.of(), false)), '
               'null, new Chase(new Gait("run", 5.8F), 200), "attack", false, new Duration(600, 1800), true), '
               'new Action("eat_kill", "eat_held", new Duration(400, 1200)))'),
}
MASS = {"domestic_cat": 4.5, "eurasian_lynx": 22, "sabre_toothed_tiger": 280, "lion": 190, "tiger": 220, "ocelot": 11,
        "sand_cat": 2.5, "grey_wolf": 40, "goblin": 30}


@contextmanager
def changed_lynx(change):
    plan = copy.deepcopy(bc.load_toml(LYNX))
    change(plan)
    load = bc.load_toml
    # The checker has its own word on a broken plan; these ask the compiler alone.
    with patch.object(bc, "load_toml", lambda p: plan if p == LYNX else load(p)), patch.object(bc, "check", lambda *_: []):
        yield


class HuntPlanTests(unittest.TestCase):
    maxDiff = None

    def test_the_nine_hunters(self):
        for mob, expected in REAL.items():
            with self.subTest(mob):
                self.assertEqual(hunt_plan.compile_hunt(ROOT, mob)[0], f"{expected}.heard().weighs({MASS[mob]})")

    def test_a_wait_takes_live_prey_within_its_strike(self):
        """The heron's: no stalk, its strike is the way out of its wait, and its finish is the meal."""
        hunt, deferred = hunt_plan.compile_hunt(ROOT, "heron")
        self.assertIn('new Hunt("hunt", 0.5, 2, null, "heron"', hunt)
        self.assertIn('How.STRIKE, List.of(), List.of(), false)), null, new Chase(new Gait("walk", 0.52F), 2), "strike", false',
                      hunt)
        self.assertTrue(hunt.endswith('new Action("hunt", "eat_ground", new Duration(400, 1200))).weighs(1.5)'), hunt)
        self.assertTrue([d for d in deferred if d.startswith("hunt.wait")], deferred)
        # Beside it the fishing goes on; a wait on a source is no hunt.
        routines, _ = ground_plan.compile_plan(ROOT, "heron")
        self.assertIn("StrikeFeed", routines["feed"])
        self.assertEqual(hunt, routines["hunt"])
        self.assertEqual(hunt_plan.hunts_in({"fish": {"template": "wait_and_strike", "source": "water_catch"}}), [])

    def test_the_fennec_fox_digs_out_what_it_pounced_on(self):
        hunt, _ = hunt_plan.compile_hunt(ROOT, "fennec_fox")
        self.assertIn('new Stalk(new Gait("walk", 0.3F), "pounce", 2, true), new Chase(new Gait("run", 6.3F), 8), "dig"', hunt)

    def test_a_stalk_ends_by_spotted_only_when_its_plan_says_so(self):
        self.assertFalse(any("spotted" in d for d in hunt_plan.compile_hunt(ROOT, "eurasian_lynx")[1]))

        def change(p):
            p["behaviours"].setdefault("hunt", {})["ends"] = {"time": [60, 90]}
        with changed_lynx(change):
            java, _ = hunt_plan.compile_hunt(ROOT, "eurasian_lynx")
        self.assertIn('"pounce", 4, false, new Gait(', java)

    def test_what_waits_is_named(self):
        for mob, names in {
            "sand_cat": ("diet[1] ", "dig_prey ", "listen "),
            "goblin": ("group hunting roles",),
            "grey_wolf": ("group hunting ",),
            "lion": ("group hunting (not together",),
        }.items():
            deferred = hunt_plan.compile_hunt(ROOT, mob)[1]
            for name in names:
                with self.subTest(mob, name=name):
                    self.assertTrue(any(d.startswith(name) for d in deferred), deferred)
        self.assertFalse(any(d.startswith("group hunting") for d in hunt_plan.compile_hunt(ROOT, "tiger")[1]))

    def test_carry_and_returns_are_compiled_not_deferred(self):
        for mob in ("eurasian_lynx", "tiger", "lion", "sand_cat", "grey_wolf"):
            deferred = hunt_plan.compile_hunt(ROOT, mob)[1]
            self.assertFalse(any(d.startswith(("carry ", "eat_kill.returns")) for d in deferred), deferred)

    def test_a_carry_it_cannot_walk_stays_deferred(self):
        def change(p):
            p["behaviours"].setdefault("carry", {})["move"] = {"gait": "swim"}
        with changed_lynx(change):
            java, deferred = hunt_plan.compile_hunt(ROOT, "eurasian_lynx")
        self.assertNotIn("new Carry", java)
        self.assertTrue(any(d.startswith("carry (carry in the swim gait") for d in deferred), deferred)

    def test_a_plan_without_a_ground_hunt(self):
        for mob in ("bison", "golden_eagle"):
            self.assertIsNone(hunt_plan.compile_hunt(ROOT, mob))

    def test_what_it_does_not_play_is_named(self):
        def hunt(**keys):
            return lambda p: p["behaviours"]["hunt"].update(keys)

        for change, key in (
                (hunt(carry=1), "behaviours.hunt.carry"),
                (hunt(starts={"any": [{"hunger_above": 0.6}, {"prey_within": 24}]}), "behaviours.hunt.starts"),
                (hunt(starts={"all": [{"hunger_above": 0.6}, {"prey_within": 24}, {"time_is": "night"}]}), "behaviours.hunt.starts"),
                (hunt(starts={"all": [{"hunger_above": 0.6}, {"prey_within": 24}, {"group_beyond": 10}]}), "behaviours.hunt.starts"),
                (hunt(ends={"threat_within": 8}), "behaviours.hunt.ends"),
                (hunt(strike={"gait": "run"}), "behaviours.hunt.strike"),
                (hunt(finish={"action": "pounce"}), "behaviours.hunt.finish.action"),
                (hunt(finish={"action": "attack", "gait": "walk"}), "behaviours.hunt.finish.gait"),
                (hunt(approach={"gait": "swim"}), "behaviours.hunt.approach.gait"),
                (hunt(chase_max=0), "behaviours.hunt.chase_max"),
                (lambda p: p["behaviours"].update(eat_kill=False), "behaviours.eat_kill"),
                (lambda p: p["behaviours"]["eat_kill"].update(eat={"action": "attack"}), "behaviours.eat_kill.eat.action"),
                (lambda p: p["behaviours"]["eat_kill"].update(starts={"hunger_above": 0.2}), "behaviours.eat_kill.starts"),
                (lambda p: p["behaviours"].setdefault("carry", {}).update(starts={"has_food": True}), "behaviours.carry.starts"),
                (lambda p: p["behaviours"].setdefault("carry", {}).update(starts={"all": [{"has_food": True}, {"not": {"at_place": "cover"}}, {"hurt": 5}]}),
                 "behaviours.carry.starts"),
                (lambda p: p["behaviours"]["eat_kill"].update(returns=-1), "behaviours.eat_kill.returns"),
                (lambda p: p["diet"][0].update(how="stoop"), "diet"),
                (lambda p: p["diet"][0].update(where=["water"]), "diet[0].where")):
            with self.subTest(key), changed_lynx(change):
                with self.assertRaises(ValueError) as caught:
                    hunt_plan.compile_hunt(ROOT, "eurasian_lynx")
                self.assertTrue(str(caught.exception).startswith(f"mobs/eurasian_lynx/behaviour.toml {key}: "),
                                str(caught.exception))

    def test_own_species_and_start_within_come_through(self):
        def change(p):
            p["diet"][0]["own_species"] = True
            p["behaviours"]["hunt"]["start_within"] = 30    # its starts' 24 still holds
        with changed_lynx(change):
            java = hunt_plan.compile_hunt(ROOT, "eurasian_lynx")[0]
        self.assertIn(f"{HOOFED}, true)", java)
        self.assertIn('0.6, 24, null', java)

    def test_prey_profiles(self):
        self.assertEqual(hunt_plan.prey_profiles(ROOT, "european_rabbit")["main"],
                         self.profile("european_rabbit", "main"))
        lynx = hunt_plan.prey_profiles(ROOT, "eurasian_lynx")
        self.assertEqual(lynx["main"], 'new Profile("eurasian_lynx", "stalker", 22, Set.of("carnivore", "mammal"), '
                                       'Set.of("claws"), 8.5F, Set.of("tree"), 0.6, Set.of(), 0.4, Set.of())')
        self.assertIn('"stalker", 2, ', lynx["young"])

    def profile(self, mob, form):
        """The same facts read from the food web's own row, with a burrow it can hide in."""
        plan = bc.load_toml(ROOT / "mobs" / mob / "behaviour.toml")
        row = next(r for r in bc.rows_of(mob, plan, bc.Vocab(ROOT)) if r.form == form)
        self.assertIn("burrow", row.zones)
        words = lambda names: "Set.of(" + ", ".join(f'"{n}"' for n in sorted(names)) + ")"
        return (f'new Profile("{mob}", "{plan["archetype"]}", {row.mass}, {words(row.kinds)}, {words(row.defence)}, '
                f'{row.speeds["ground"]}F, {words((row.zones & bc.REFUGE_ZONES) - row.escape)}, 0.48, Set.of(), {row.bold}, '
                'Set.of("burrow"))')

    def test_a_profile_has_its_appeal_and_its_short_escape(self):
        """What the food web makes of its defences and group, whoever hunts it; nothing of the pair."""
        chicken = hunt_plan.prey_profiles(ROOT, "chicken")["main"]
        self.assertTrue(', Set.of("air"), 0.' in chicken, chicken)
        vocab = bc.Vocab(ROOT)
        _, rows, _ = bc.web_rows(ROOT, vocab)
        for row in rows:
            exact = bc.own_appeal(row, vocab)
            for pair in (1, 0.5, 1.5, 0.75):    # heavier than the hunter, preferred, both
                with self.subTest(row.name, pair=pair):
                    self.assertEqual(bc.grade(min(1, round(exact, 4) * pair)), bc.grade(min(1, exact * pair)))

    def test_the_appeal_is_no_longer_deferred(self):
        for mob in REAL:
            self.assertFalse(any("appeal" in d for d in hunt_plan.compile_hunt(ROOT, mob)[1]), mob)


if __name__ == "__main__":
    unittest.main()
