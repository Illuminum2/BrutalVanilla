"""The lab uses the plan checker and the same archetype overrides as the catalogue."""
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import ground_plan
import hunt_plan
import pastime_plan


class GroundPlanTests(unittest.TestCase):
    # A second rest and wander for cattle, to give a starts.
    SECOND = {"rest": {"template": "rest", "lie": {"action": "sleep"}},
              "wander": {"template": "wander", "move": {"gait": "walk"}}}

    def test_inherited_and_overridden_threshold(self):
        plan = ROOT / "mobs/bison/behaviour.toml"
        changed = bc.load_toml(plan)
        changed["behaviours"]["graze"]["starts"] = {"hunger_above": 0.85}
        load = bc.load_toml
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            routines, deferred = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn("0.85", routines["feed"])
        self.assertIn("new Rut(new RutDriver.Plan(\"fight_rival\"", routines["rut"])
        self.assertIn('Map.of("female", 400.0, "main", 600.0, "old", 700.0)', routines["rut"])
        changed["behaviours"]["graze"]["ends"] = {"idle": True}
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            with self.assertRaisesRegex(ValueError, "bison/behaviour.toml behaviours.graze.ends"):
                ground_plan.compile_plan(ROOT, "bison")

    def test_owner_tame_goes_into_the_plan(self):
        for mob, java in (("grey_wolf", 'new Owner(true, "sit", null, null, true)'),
                          ("domestic_cat", 'new Owner(true, "sit", "rub", null, false)'), ("horse", "new Owner(false, null, null, null, false)"),
                          ("parrot", 'new Owner(true, null, null, "perch", false)'),
                          ("ocelot", "new Owner(false, null, null, null, false)")):
            self.assertEqual(java, ground_plan.compile_plan(ROOT, mob)[0]["owner"])
        self.assertNotIn("owner", ground_plan.compile_plan(ROOT, "plains_zebra")[0])

    def test_owner_tempt_goes_into_the_plan(self):
        routines, _ = ground_plan.compile_plan(ROOT, "cattle")
        self.assertEqual('List.of("minecraft:wheat")', routines["tempt"])
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "CattlePlan.java"
            ground_plan.write_plan(out, "cattle", routines)
            self.assertIn('.tempting(List.of("minecraft:wheat"))', out.read_text(encoding="utf-8"))

    def test_second_species_uses_the_same_routines(self):
        routines, _ = ground_plan.compile_plan(ROOT, "red_deer")
        self.assertIn("Time.DAY", routines["rest"])
        self.assertNotIn("pastime", routines)

    def test_source_and_rest_place_come_from_the_plan_and_the_vocabularies(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "reticulated_giraffe")
        self.assertIn('new GroundFood.Source("browse", Set.of("ground", "tree"))', routines["feed"])
        self.assertIn('new GroundFood.Diet("browse", null)', routines["feed"])
        self.assertFalse([d for d in deferred if d.startswith("graze.source")])    # it walks to it (#509)
        routines, deferred = ground_plan.compile_plan(ROOT, "alpine_ibex")
        self.assertIn('new GroundRestPlace("ledge", "cliff")', routines["rest"])
        self.assertFalse([d for d in deferred if d.startswith("sleep.at")])    # it walks to it (#503)
        routines, deferred = ground_plan.compile_plan(ROOT, "cattle")
        self.assertIn("GroundRestPlace.ANYWHERE", routines["rest"])
        self.assertFalse([d for d in deferred if ".source" in d or ".at" in d])

    def test_food_and_places_the_ground_routine_never_reaches_name_the_key(self):
        for mob, behaviour, changes, text in [
            ("cattle", "graze", {"source": "browse"}, "graze.source: browse needs one"),                # not in its diet
            ("cattle", "sleep", {"at": "den"}, "sleep.at: den is in burrow, not one of its zones"),
            ("cattle", "sleep", {"at": "burrow"}, "sleep.at: burrow is in burrow, not one of its zones"),
            ("cattle", "sleep", {"at": "roost"}, "sleep.at: roost is in perch, not one of its zones"),
            ("alpine_marmot", "sleep", {"at": "roost"}, "sleep.at: roost is in perch, not one of its zones"),
            ("cattle", "sleep", {"at": "ledge"}, "sleep.at: ledge is in cliff, not one of its zones"),   # cliff is walked
        ]:
            with self.subTest(text=text), self.assertRaisesRegex(ValueError, f"{mob}/behaviour.toml behaviours.{text}"):
                self.compiled_with(mob, behaviour, changes)

    def test_food_outside_its_zones_names_the_key(self):
        plan = ROOT / "mobs/cattle/behaviour.toml"
        load = bc.load_toml
        changed = load(plan)
        changed["diet"].append({"source": "lichen", "where": ["cliff"]})
        changed["behaviours"]["graze"]["source"] = "lichen"
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)), \
                self.assertRaisesRegex(ValueError, "cattle/behaviour.toml behaviours.graze.source: lichen only in cliff, none"):
            ground_plan.compile_plan(ROOT, "cattle")

    def test_a_burrow_or_den_is_slept_at_in_view_of_its_entrance(self):
        """Owner, #375: the lab animal sleeps visibly at the marked entrance, and that stands for the burrow zone."""
        for place in ("burrow", "den"):
            with self.subTest(place=place):
                routines, deferred = self.compiled_with("alpine_marmot", "sleep", {"at": place})
                self.assertIn(f'new GroundRestPlace("{place}", "burrow")', routines["rest"])
                self.assertIn(f"sleep.at (sleeps visibly at the entrance of a {place}; "
                              "going inside waits)", deferred)

    def test_a_bird_sleeps_at_its_roost_tired_or_at_night(self):
        """Owner, #375: the lab shows it asleep at a marked roost off the ground, in the perch zone."""
        routines, deferred = ground_plan.compile_plan(ROOT, "parrot")
        self.assertIn('0.6, Time.NIGHT, true, ', routines["rest"])
        self.assertIn('new GroundRestPlace("roost", "perch")', routines["rest"])
        self.assertFalse([d for d in deferred if d.startswith("sleep.at")])
        self.assertNotIn("Time.NIGHT, true, true", ground_plan.compile_plan(ROOT, "cattle")[0]["rest"])    # tired and night

    def test_a_rest_that_makes_do_with_the_ground(self):
        for mob, place in (("chicken", '"roost", "perch"'), ("alpine_chamois", '"ledge", "cliff"'),
                           ("european_rabbit", '"burrow", "burrow"')):    # the rabbit's place is its archetype's
            with self.subTest(mob=mob):
                rest = ground_plan.compile_plan(ROOT, mob)[0]["rest"]
                self.assertIn(f"new GroundRestPlace({place}).orGround()", rest)
        for mob in ("parrot", "alpine_marmot"):
            with self.subTest(mob=mob):
                self.assertNotIn("orGround", ground_plan.compile_plan(ROOT, mob)[0]["rest"])

    def test_the_marmot_keeps_to_its_colony_and_no_other_burrower_is_herded(self):
        follows = 'new Follow("follow_colony"'
        self.assertIn(follows, str(ground_plan.compile_plan(ROOT, "alpine_marmot")[0]))
        for mob in ("badger", "fennec_fox", "bear", "striped_skunk", "three_banded_armadillo"):
            with self.subTest(mob=mob):
                self.assertNotIn("follow_group", ground_plan.compile_plan(ROOT, mob)[0])

    def test_only_tired_or_one_time_of_day_is_either(self):
        tired, night = {"tired_above": 0.6}, {"time_is": "night"}
        for starts in ([tired], [night], [tired, night, {"idle": True}], [tired, {"time_is": "dusk"}], [tired, tired],
                       [night, {"all": [{"time_is": "day"}, {"tired_above": 0.3}]}], [{**tired, **night}],
                       [tired, {"all": [{"tired_above": 0.3}]}], [tired, {"all": [{"time_is": "day"}]}]):
            with self.subTest(starts=starts):
                self.assertIsNone(ground_plan.rest_tests({"any": starts}))
        self.assertEqual({**tired, **night}, ground_plan.rest_tests({"any": [night, tired]}))

    def test_tired_at_any_time_or_less_so_by_day(self):
        lion = [{"tired_above": 0.6}, {"all": [{"time_is": "day"}, {"tired_above": 0.3}]}]
        self.assertEqual({"tired_above": 0.6, "time_is": "day", "tired_in_time": 0.3},
                         ground_plan.rest_tests({"any": lion}))
        routines, _ = self.compiled_with("cattle", "sleep", {"starts": {"any": lion}})
        self.assertIn("0.6, Time.DAY, true, 0.3, ", routines["rest"])

    def test_food_in_a_burrow_stays_refused(self):
        plan = ROOT / "mobs/alpine_marmot/behaviour.toml"
        load = bc.load_toml
        changed = load(plan)
        changed["diet"][0]["where"] = ["burrow"]
        vocab = bc.Vocab(ROOT)
        vocab.sources["grass"]["where"] = ["ground", "burrow"]
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)), \
                patch.object(bc, "Vocab", lambda root: vocab), \
                self.assertRaisesRegex(ValueError, "behaviours.feed.source: grass only in burrow, where the ground"):
            ground_plan.compile_plan(ROOT, "alpine_marmot")

    def test_home_and_the_feeding_range_compile(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "european_rabbit")
        self.assertEqual('new Wander("wander", "walk", 0.4F, 20, Gate.ANY, new GroundRestPlace("burrow", "burrow"))',
                         routines["wander"])
        self.assertIn('new GroundFood.Diet("grass", null))), Gate.ANY, 16)', routines["feed"])
        self.assertFalse([d for d in deferred if ".home" in d or ".range" in d])

    def test_a_feed_home_that_is_not_the_wanders_is_deferred(self):
        _, deferred = self.compiled_with("european_rabbit", "feed", {"home": "den"})
        self.assertIn("feed.home (going back to its den waits; wander only keeps near its spawn point)", deferred)

    def test_broken_home_or_range_names_the_key(self):
        for behaviour, changes, key in [
            ("feed", {"range": -1}, "feed.range"),
            ("feed", {"range": [8, 16]}, "feed.range"),
            ("feed", {"range": "far"}, "feed.range"),
            ("wander", {"range": 0}, "wander.range"),
            ("feed", {"home": "nowhere"}, "feed.home"),
            ("wander", {"home": "nowhere"}, "wander.home"),
        ]:
            with self.subTest(key=key, changes=changes), \
                    self.assertRaisesRegex(ValueError, f"european_rabbit/behaviour.toml behaviours.{key}: "):
                self.compiled_with("european_rabbit", behaviour, changes)

    def test_several_plain_feeds_compile_in_plan_order(self):
        """Owner, #375: the routine picks the highest passed threshold, the first in plan order on ties."""
        routines, deferred = ground_plan.compile_plan(ROOT, "moose")
        self.assertEqual(
            'List.of(new Feed(new Action("graze", "browse", new Duration(80, 400)), 0.3, 1.1F, '
            'new GroundFood.Source("browse", Set.of("ground", "tree")), '
            'new GroundFood(List.of(new GroundFood.Diet("browse", null)))), '
            'new Feed(new Action("graze_low", "graze", new Duration(80, 400)), 0.5, 0F, '
            'new GroundFood.Source("grass", Set.of("ground")), '
            'new GroundFood(List.of(new GroundFood.Diet("grass", null)))), '
            'new Feed(new Action("wade_feed", "browse", new Duration(80, 400)), 0.3, 0F, '
            'new GroundFood.Source("water_plants", Set.of("shallows", "water")), '
            'new GroundFood(List.of(new GroundFood.Diet("water_plants", Set.of("shallows")))), '
            'Gate.ANY, 0, 0, GroundSeason.of(List.of("summer"))))', routines["feed"])
        self.assertFalse([d for d in deferred if d.startswith("wade_feed")])
        # Equal thresholds keep the plan's order, which then decides.
        routines, _ = self.compiled_with("moose", "graze_low", {"starts": {"hunger_above": 0.3}})
        self.assertLess(routines["feed"].index('"graze", "browse"'), routines["feed"].index('"graze_low", "graze"'))

    def test_a_feed_in_the_shallows_runs_for_an_animal_that_wades(self):
        """The moose wades in for water plants in summer, and shakes after it. One that never goes into the shallows cannot."""
        routines, _ = ground_plan.compile_plan(ROOT, "moose")
        self.assertIn('new GroundFood.Source("water_plants", Set.of("shallows", "water")), '
                      'new GroundFood(List.of(new GroundFood.Diet("water_plants", Set.of("shallows")))), '
                      'Gate.ANY, 0, 0, GroundSeason.of(List.of("summer")))', routines["feed"])
        plan = ROOT / "mobs/moose/behaviour.toml"
        load = bc.load_toml
        dry = load(plan)
        dry["profile"]["zones"] = ["ground"]
        with patch.object(bc, "load_toml", lambda p: dry if p == plan else load(p)):
            _, deferred = ground_plan.compile_plan(ROOT, "moose")
        self.assertIn("wade_feed (starts.season: only plain hunger feeds run)", deferred)
        self.assertIn("shake (starts.after: wade_feed does not run, so it never just ended)", deferred)

    def test_one_feed_is_a_list_of_one(self):
        routines, _ = ground_plan.compile_plan(ROOT, "cattle")
        self.assertTrue(routines["feed"].startswith("List.of(new Feed("))
        self.assertEqual(1, routines["feed"].count("new Feed("))

    def test_every_feed_must_run_or_the_plan_is_refused(self):
        """A second feed is never dropped in silence: its own key names why it cannot run."""
        for mob, behaviour, changes, text in [
            ("moose", "graze_low", {"starts": {"all": [{"hunger_above": 0.5}, {"idle": True}]}},
             "graze_low.starts: expected hunger_above"),
            ("moose", "graze_low", {"range": -1}, "graze_low.range: expected a positive number"),
        ]:
            with self.subTest(text=text), self.assertRaisesRegex(ValueError, f"{mob}/behaviour.toml behaviours.{text}"):
                self.compiled_with(mob, behaviour, changes)

    def test_a_gated_feed_is_deferred_while_a_plain_feed_runs(self):
        """Owner, #375: a feed waiting for another behaviour or a zone does not hold back the plain one."""
        for gate, starts in [
            ("after", {"all": [{"hunger_above": 0.3}, {"after": "graze"}]}),
            ("in_zone", {"all": [{"hunger_above": 0.3}, {"in_zone": "water"}]}),
            ("in_zone", {"all": [{"hunger_above": 0.3}, {"in_zone": "shallows"}]}),
            ("place_within", {"all": [{"hunger_above": 0.3}, {"place_within": {"place": "tree", "blocks": 12}},
                                      {"idle": True}]}),
        ]:
            with self.subTest(gate=gate):
                routines, deferred = self.compiled_with(
                    "cattle", "browse", {"template": "feed", "source": "grass", "feed": {"action": "graze"}, "starts": starts})
                self.assertIn('new Action("graze"', routines["feed"])
                self.assertIn(f"browse (starts.{gate}: only plain hunger feeds run)", deferred)
                alone = starts if gate != "after" else {"after": "graze"}
                with self.assertRaisesRegex(ValueError, f"cattle/behaviour.toml behaviours.graze.starts.{gate}: no plain"):
                    self.compiled_with("cattle", "graze", {"starts": alone})

    def test_a_feed_follows_right_after_another(self):
        """The reindeer grazes the lichen in the crater it dug, and not after what does not run."""
        routines, deferred = ground_plan.compile_plan(ROOT, "reindeer")
        self.assertIn('List.of(new Then("crater", new Feed(new Action("graze_crater", "graze", ', routines["chained"])
        self.assertNotIn("graze_crater", routines["feed"])
        self.assertFalse([d for d in deferred if d.startswith("graze_crater")])
        _, deferred = self.compiled_with("reindeer", "graze_crater", {"starts": {"after": "migrate"}})
        self.assertIn("graze_crater (starts.after: migrate is no feed or rest that runs)", deferred)

    def test_a_feed_waits_for_a_place_near(self):
        """The elephant browses with a tree within 12 blocks; a plain feed must run beside it."""
        routines, deferred = ground_plan.compile_plan(ROOT, "african_bush_elephant")
        self.assertIn('new GroundFood.Diet("browse", null)))).near("tree", 12)', routines["feed"])
        self.assertFalse([d for d in deferred if d.startswith("browse")])
        hidden = {"all": [{"hunger_above": 0.3}, {"place_within": {"place": "den", "blocks": 12}}]}
        with self.assertRaisesRegex(ValueError, "cattle/behaviour.toml behaviours.graze.starts.place_within: den is in"):
            self.compiled_with("cattle", "graze", {"starts": hidden})

    def test_a_season_gates_a_feed_beside_one_for_any_season(self):
        """#385: the plan's own season name becomes calendar seasons. The season may be unknown, so a plan needs more."""
        for mob, feed, season in (("wild_boar", "mast", "autumn"), ("red_squirrel", "feed_nuts", "autumn"),
                                  ("reindeer", "crater", "winter"), ("western_capercaillie", "feed_berries", "summer")):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(f'new Action("{feed}"', routines["feed"])
                self.assertEqual(1, routines["feed"].count(f', 0, GroundSeason.of(List.of("{season}")))'))
                self.assertFalse([d for d in deferred if d.startswith(feed)])
        summer = {"all": [{"hunger_above": 0.3}, {"season": "summer"}]}
        with self.assertRaisesRegex(ValueError, "cattle/behaviour.toml behaviours.graze.starts.season: no plain"):
            self.compiled_with("cattle", "graze", {"starts": summer})

    def test_a_time_of_day_gates_a_wander_or_feed_instead_of_deferring_it(self):
        """#447 and #474: hippo and frog wander and feed only at their hours; their rest keeps its own time."""
        for mob, phases in (("common_hippopotamus", '"night"'), ("common_frog", '"dawn", "dusk", "night"')):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertTrue(routines["wander"].endswith(f", Gate.of(List.of({phases})))"), routines["wander"])
                self.assertTrue(routines["feed"].endswith(f", Gate.of(List.of({phases}))))"), routines["feed"])
                self.assertIn("Time.DAY", routines["rest"])
        # A plain feed beside it keeps any hour, and a second feed at night runs instead of waiting.
        night = {"all": [{"hunger_above": 0.3}, {"not": {"time_is": "day"}}]}
        routines, deferred = self.compiled_with(
            "cattle", "browse", {"template": "feed", "source": "grass", "feed": {"action": "graze"}, "starts": night})
        self.assertEqual(2, routines["feed"].count("new Feed("))
        self.assertEqual(1, routines["feed"].count('Gate.of(List.of("dawn", "dusk", "night"))'))
        self.assertFalse(any(d.startswith("browse") for d in deferred))
        self.assertNotIn("Gate", routines["wander"])                       # cattle wander at any hour
        # A time mixed with other tests in an any cannot become a gate, and the key says so.
        mixed = {"any": [{"hunger_above": 0.3}, {"time_is": "night"}]}
        with self.assertRaisesRegex(ValueError, "cattle/behaviour.toml behaviours.graze.starts: time_is is combined"):
            self.compiled_with("cattle", "graze", {"starts": mixed})

    def test_the_capybara_eats_water_plants_afloat_beside_its_ordinary_feed(self):
        """Owner, #385 and #375: in_zone = "water"."""
        routines, deferred = ground_plan.compile_plan(ROOT, "capybara")
        self.assertEqual(2, routines["feed"].count("new Feed("))
        self.assertIn('new GroundFood.Source("water_plants", ', routines["feed"])
        self.assertTrue(routines["feed"].endswith(".floating())"), routines["feed"])
        self.assertFalse([d for d in deferred if d.startswith("feed_in_water")])

    def test_the_gull_eats_shellfish_of_the_shallows_afloat(self):
        """A block of water is deeper than it is tall; its float keeps it afloat, and without one the feed waits."""
        routines, deferred = ground_plan.compile_plan(ROOT, "european_herring_gull")
        self.assertRegex(routines["feed"], r'new Action\("forage_shore", "eat_ground"[^)]*\)\), 0\.3, 0F, .*?\)\.floating\(\)')
        self.assertEqual(1, routines["feed"].count(".floating()"))
        self.assertEqual([], deferred)
        _, deferred = self.compiled_with("european_herring_gull", "float", {"starts": {"in_zone": "water"}})
        self.assertIn("forage_shore (starts.in_zone: only plain hunger feeds run)", deferred)

    def test_the_skunk_scavenges_beside_its_insects_and_fruit(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "striped_skunk")
        self.assertIn('new Carrion(new Action("scavenge", "eat_ground"', routines["carrion"])
        self.assertIn('new GroundFood.Source("insects", ', routines["feed"])
        self.assertFalse([d for d in deferred if d.startswith("scavenge")])

    def test_threat_choice_and_refuges_run_together(self):
        """#533 and #544 both changed how a flee compiles, so each species is named here."""
        for mob in ("alpine_marmot", "fennec_fox", "alpine_ibex", "alpine_chamois", "european_rabbit"):
            with self.subTest(mob=mob):
                routines, _ = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(".to(new GroundRefuge.Plan(", routines["threats"])
        second = {"template": "flee", "move": {"gait": "run"}, "starts": {"hurt": 5}}
        routines, deferred = self.compiled_with("alpine_marmot", "panic", second)
        self.assertNotIn("threats", routines)
        self.assertIn("a refuge beside a second flight", " ".join(deferred))

    def test_reactions_to_signals_compile_from_the_plan(self):
        # The badger only looks at its group's alarm; the deer's noise reaction alarms it.
        for mob, ends in [("badger", "GroundPlan.Noise.IGNORED, GroundPlan.AlarmFlight.GROUP_LOOKS)"),
                          ("red_deer", "GroundPlan.Noise.THREAT_ALARMS, GroundPlan.AlarmFlight.NOBODY)")]:
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(ends, routines["threats"])
                self.assertFalse([d for d in deferred if d.startswith("reactions.")])
        # Coming to a hurt animal is a default: the hunt alone carries it.
        routines, deferred = ground_plan.compile_plan(ROOT, "grey_wolf")
        self.assertIn("hunt", routines)
        self.assertFalse([d for d in deferred if d.startswith("reactions.")])

    def test_an_occasional_feed_compiles_with_its_minutes(self):
        for mob, action, tail in [
            ("badger", "root_out", "Gate.ANY, 20, 2)"),
            ("chicken", "scratch_for_insects", "Gate.ANY, 0, 2)"),
            ("fennec_fox", "forage", "Gate.ANY, 20, 3)"),
            ("parrot", "feed_seeds", "Gate.ANY, 0, 3)"),
            ("striped_skunk", "forage", "Gate.ANY, 24, 3)"),
            ("three_banded_armadillo", "dig", "Gate.ANY, 20, 2)"),
        ]:
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertEqual(2, routines["feed"].count("new Feed("))
                self.assertIn(f'new Action("{action}"', routines["feed"])
                self.assertTrue(routines["feed"].endswith(f", {tail})"), routines["feed"])
                self.assertFalse([d for d in deferred if d.startswith(f"{action} (")])

    def test_an_occasional_feed_that_cannot_run_is_deferred_by_its_key(self):
        starts = {"all": [{"hunger_above": 0.3}, {"now_and_then": 2}, {"idle": True}]}
        routines, deferred = self.compiled_with("badger", "root_out", {"starts": starts})
        self.assertEqual(1, routines["feed"].count("new Feed("))
        self.assertIn("root_out (starts: expected hunger_above and now_and_then)", deferred)

    def test_only_water_and_shallows_gate_a_feed_by_zone(self):
        hungry, water = {"hunger_above": 0.3}, {"in_zone": "water"}
        for starts in [{"all": [hungry, {"in_zone": "ground"}]},
                       {"all": [hungry, {"not": water}]}, {"any": [hungry, water]}]:
            with self.subTest(starts=starts), \
                    self.assertRaisesRegex(ValueError, "cattle/behaviour.toml behaviours.extra.starts: expected hunger_above"):
                self.compiled_with("cattle", "extra", {"template": "feed", "source": "grass",
                                                       "feed": {"action": "graze"}, "starts": starts})

    def test_a_gated_second_rest_or_wander_is_deferred_while_the_basic_one_runs(self):
        """Owner, #375: the rule for gated feeds holds for a second rest or wander too."""
        routines, deferred = ground_plan.compile_plan(ROOT, "addax")
        self.assertIn("0.6, Time.NIGHT", routines["rest"])                  # sleep, not shade
        self.assertNotIn("shade", " ".join(deferred))                       # it runs as a nap (below)
        for kind, extra in self.SECOND.items():
            for gate, test in [("season", {"season": "summer"}), ("time_is", {"not": {"time_is": "day"}}),
                               ("after", {"after": "graze"})]:
                with self.subTest(kind=kind, gate=gate):
                    _, deferred = self.compiled_with("cattle", "extra", {**extra, "starts": {"all": [{"idle": True}, test]}})
                    if (kind, gate) == ("wander", "season"):
                        continue    # it runs: test_a_second_wander_runs_in_its_season
                    self.assertIn(f"extra (starts.{gate}: only the basic {kind} runs)", deferred)

    def test_a_second_rest_by_day_and_not_hungry_is_a_nap_beside_the_basic_one(self):
        """The addax's shade (#385): its night sleep stays the rest, the nap asks no tiredness."""
        routines, _ = ground_plan.compile_plan(ROOT, "addax")
        self.assertIn('.napping(new Rest(new Action("shade", "sleep", new Duration(2400, 12000)), 1.0, Time.DAY, '
                      'true, true, 0.4, new GroundRestPlace("cover", "ground")), 0.5)', routines["rest"])
        nap = {**self.SECOND["rest"], "starts": {"all": [{"time_is": "day"}, {"hunger_below": 0}]}}
        with self.assertRaisesRegex(ValueError, "cattle/behaviour.toml behaviours.extra.starts.hunger_below"):
            self.compiled_with("cattle", "extra", nap)

    def test_the_hippo_wanders_in_water_by_day_and_never_needs_to_surface(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "common_hippopotamus")
        self.assertIn('.wandering(new brutalvanilla.kit.GroundWaterWander.Plan("day_in_water", "swim", 1.9F, 16, '
                      'Gate.of(List.of("dawn", "day", "dusk"))))', routines["crossing"])
        self.assertEqual(["surface (it swims afloat with its head out, so it never runs low on air)",
                          "young.bold (0.2: only 0.1 and less, one that always runs, is read)"], deferred)
        _, deferred = self.compiled_with("common_hippopotamus", "day_in_water", {"move": {"gait": "walk"}})
        self.assertIn("day_in_water (move.gait: walk has no profile.moves.swim speed)", deferred)

    def test_the_gull_floats_on_water_it_got_into_and_swims_ashore_in_the_same_gait(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "european_herring_gull")
        self.assertEqual('new Crossing("float", "swim", 0.86F).wandering(new brutalvanilla.kit.GroundWaterWander.Plan('
                         '"float", "swim", 0.86F, 16, Gate.ANY, false))', routines["crossing"])
        self.assertFalse(any(d.startswith("float") for d in deferred), deferred)
        _, deferred = self.compiled_with("european_herring_gull", "float", {"starts": {"in_zone": "water"}})
        self.assertIn("float (starts: expected idle, alone or with in_zone water or a time of day)", deferred)

    def test_a_second_wander_runs_in_its_season(self):
        """The saiga and reindeer migrate: the plan's season name becomes calendar seasons."""
        for mob in ("saiga_antelope", "reindeer"):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn('new Wander("wander", "walk", ', routines["wander"])
                self.assertRegex(routines["wanders"], r'new Wander\("migrate", "trot", [0-9.]+F, 256, Gate.ANY, '
                                 r'GroundRestPlace.ANYWHERE, GroundSeason.of\(List.of\("spring", "autumn"\)\)\)')
                self.assertFalse([d for d in deferred if d.startswith("migrate")])
        night = {"all": [{"season": "summer"}, {"time_is": "night"}]}
        routines, deferred = self.compiled_with("cattle", "extra", {**self.SECOND["wander"], "starts": night})
        self.assertNotIn("wanders", routines)
        self.assertIn("extra (starts.season: only the basic wander runs)", deferred)

    def test_a_gated_rest_or_wander_never_stands_in_for_the_basic_one(self):
        gated = {"starts": {"season": "summer"}}
        for kind, basic in (("rest", "sleep"), ("wander", "wander")):
            with self.subTest(kind=kind, alone=True), \
                    self.assertRaisesRegex(ValueError, f"cattle/behaviour.toml behaviours.{basic}.starts: expected"):
                self.compiled_with("cattle", basic, gated)
            # Two of them, both gated: deferring both would leave none.
            with self.subTest(kind=kind, alone=False), \
                    self.assertRaisesRegex(ValueError, f"cattle/behaviour.toml behaviours.{basic}.starts.season: no basic {kind}"):
                self.compiled_with("cattle", basic, gated, extra={**self.SECOND[kind], **gated})

    def test_competing_basic_rests_and_wanders_still_reject_the_plan(self):
        for kind, starts in [
            ("wander", {"idle": True}),
            ("rest", {"tired_above": 0.8}),
            ("rest", {"all": [{"tired_above": 0.8}, {"time_is": "day"}]}),   # basic: the routine runs these hours
            ("rest", {"hunger_below": 0.5}),                                # waits for nothing the rule names
            ("wander", {"all": [{"idle": True}, {"now_and_then": 2}]}),     # these two gate a feed only
            ("rest", {"all": [{"tired_above": 0.8}, {"in_zone": "water"}]}),
        ]:
            with self.subTest(kind=kind, starts=starts), \
                    self.assertRaisesRegex(ValueError, f"cattle/behaviour.toml behaviours.extra.template: only one {kind}"):
                self.compiled_with("cattle", "extra", {**self.SECOND[kind], "starts": starts})

    def test_a_pastime_that_cannot_run_is_deferred_by_its_key(self):
        routines, deferred = self.compiled_with("bison", "wallow", {"starts": {"all": [{"idle": True}, {"in_zone": "water"}]}})
        self.assertNotIn("pastime", routines)
        self.assertIn("wallow (starts.in_zone: not supported by the solitary ground routine)", deferred)
        _, deferred = self.compiled_with("bison", "wallow", {"starts": {"not": {"idle": True}}})
        self.assertIn("wallow (starts.not: not supported by the solitary ground routine)", deferred)
        _, deferred = self.compiled_with("bison", "wallow", {"starts": {"all": [{"now_and_then": 3}, {"now_and_then": 4}]}})
        self.assertIn("wallow (starts.now_and_then: only one now_and_then runs in a pastime)", deferred)

    def test_a_pastime_with_no_hold_loop_plays_once(self):
        """The moose shakes after wading. A rest cannot do without a loop."""
        routines, deferred = ground_plan.compile_plan(ROOT, "moose")
        self.assertIn('new Pastime(new Action("shake", "shake", new Duration(20, 40)), 0, '
                      'new GroundPastimes.After("wade_feed"), GroundRestPlace.ANYWHERE)', routines["pastime"])
        self.assertFalse([d for d in deferred if d.startswith("shake")], deferred)
        with self.assertRaisesRegex(ValueError, "lie.action: shake needs a hold loop"):
            self.compiled_with("moose", "sleep", {"lie": {"action": "shake"}})

    def test_a_pastime_leaves_out_what_never_ends_beside_what_does(self):
        """The wolf shakes after its sleep and its swim; after a swim that does not run it waits by name."""
        routines, deferred = ground_plan.compile_plan(ROOT, "grey_wolf")
        self.assertIn('new Crossing("swim", "trot", 1F)', routines["crossing"])
        self.assertIn('new Pastime(new Action("shake", "shake", new Duration(20, 40)), 0, new GroundPastimes.Any('
                      'List.of(new GroundPastimes.After("sleep"), new GroundPastimes.After("swim"))), ', routines["pastime"])
        self.assertFalse([d for d in deferred if d.startswith(("shake", "swim"))], deferred)
        routines, deferred = self.compiled_with("grey_wolf", "swim", {"move": {"gait": "run"}})
        self.assertIn('new GroundPastimes.Any(List.of(new GroundPastimes.After("sleep"))), ', routines["pastime"])
        self.assertIn("shake.starts.after (swim does not run, so it never just ended)", deferred)
        # With none that runs it is refused as before.
        _, deferred = self.compiled_with("grey_wolf", "shake", {"starts": {"any": [{"after": "howl"}]}})
        self.assertIn("shake (starts.after: howl does not run, so it never just ended)", deferred)

    def test_listen_is_a_pastime_that_prey_ends(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "sand_cat")
        self.assertIn('new Pastime(new Action("listen", "listen", new Duration(60, 200)), 0, new GroundPastimes.All('
                      'List.of(new GroundPastimes.HungerAbove(0.4), new GroundPastimes.Time(Gate.of(List.of("night"))), '
                      'new GroundPastimes.NoPrey(16))), GroundRestPlace.ANYWHERE, 16)', routines["pastime"])
        self.assertFalse(any(d.startswith("listen") for d in deferred), deferred)

    def test_not_prey_within_needs_a_hunt_that_senses_prey(self):
        starts, asked = {"not": {"prey_within": 16}}, []
        java, _ = pastime_plan.condition(starts, set(), lambda ok, *_: self.assertTrue(ok), prey=True)
        self.assertEqual("new GroundPastimes.NoPrey(16)", java)
        pastime_plan.condition(starts, set(), lambda ok, field, _: ok or asked.append(field))
        self.assertEqual(["starts.not"], asked)

    def test_a_bisons_pastime_is_what_it_was(self):
        routines, _ = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn('new Pastime(new Action("wallow", "wallow", new Duration(100, 300)), 10, '
                      'new GroundPastimes.All(List.of(new GroundPastimes.Idle(), new GroundPastimes.Paced())), '
                      'GroundRestPlace.ANYWHERE)', routines["pastime"])

    def test_pastimes_run_with_their_own_pacing_conditions_and_place(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "capybara")    # idle alone: no pacing of its own
        self.assertIn('new Pastime(new Action("sit", "sit", new Duration(400, 1800)), 0, new GroundPastimes.Idle(), '
                      'GroundRestPlace.ANYWHERE)', routines["pastime"])
        routines, _ = ground_plan.compile_plan(ROOT, "dromedary")    # only gates
        self.assertIn("new GroundPastimes.HungerBelow(0.3), new GroundPastimes.TiredAbove(0.3)", routines["pastime"])
        routines, _ = ground_plan.compile_plan(ROOT, "reticulated_giraffe")    # a place and place_within
        self.assertIn('new GroundPastimes.Near("bank", 48)', routines["pastime"])
        self.assertIn('new GroundRestPlace("bank", "ground"))', routines["pastime"])
        routines, _ = ground_plan.compile_plan(ROOT, "white_rhinoceros")    # now_and_then and the day, at the bank
        self.assertIn('new GroundPastimes.Time(Gate.of(List.of("day")))', routines["pastime"])

    def test_a_sentry_is_a_pastime_that_looks_at_its_group(self):
        for mob, clip, feeds in [("alpine_marmot", "lookout", False), ("european_rabbit", "lookout", False),
                                 ("plains_zebra", "alert", True)]:
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(f'new Pastime(new Action("lookout", "{clip}", new Duration(100, 800)), 2, ', routines["pastime"])
                self.assertIn('new GroundPastimes.NoneRunning("lookout", 32)', routines["pastime"])
                self.assertIn(").watching()", routines["pastime"])
                self.assertEqual(feeds, "new GroundPastimes.GroupFeeds(32)" in routines["pastime"])
                self.assertFalse([d for d in deferred if d.startswith("lookout")])

    def test_several_pastimes_and_after_a_behaviour_that_runs(self):
        routines, deferred = self.compiled_with("bison", "shake", {"template": "pastime", "act": {"action": "wallow"},
                                                                   "starts": {"any": [{"after": "sleep"}, {"now_and_then": 3}]}})
        self.assertEqual(2, routines["pastime"].count("new Pastime("))
        self.assertIn('new GroundPastimes.After("sleep")', routines["pastime"])
        self.assertFalse([d for d in deferred if d.startswith("shake")])
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "BisonPlan.java"
            ground_plan.write_plan(out, "bison", routines)
            text = out.read_text()
        self.assertIn(f".withPastimes({routines['pastime']})\n\t\t\t.with({routines['rut']});\n}}", text)
        self.assertIn("import brutalvanilla.kit.GroundPastimes;", text)

    def test_a_call_now_and_then_carries_its_signal_as_far_as_its_sound(self):
        """#385: the hyena's whoop is a far sound (64 blocks), the donkey's bray a roar, which is far by default."""
        routines, deferred = ground_plan.compile_plan(ROOT, "spotted_hyena")
        contact = 'new Sends("contact", Set.of(Channel.HEARD), 64, Map.of(Relation.GROUP, "move_nearer"))'
        self.assertEqual(f'List.of(new Call("whoop", "whoop", 8, Gate.of(List.of("night")), {contact}))', routines["calls"])
        self.assertFalse([d for d in deferred if d.startswith("whoop")])
        routines, deferred = ground_plan.compile_plan(ROOT, "donkey")
        company = "new Only(GroundSeason.ANY, Set.of(), -1, 0.6)"
        self.assertIn(f'List.of(new Call("bray", "roar", 15, Gate.ANY, {contact}).only({company}), ', routines["calls"])
        self.assertEqual(["bray.state (nothing shows a public state yet)", "bray.call.gait (it stands to call)"],
                         [d for d in deferred if d.startswith("bray.")])

    def test_a_rutting_call_waits_for_its_season_sex_and_urge(self):
        """#385: the red deer's roar at dusk in autumn and the capercaillie's display at dawn in spring, the males only."""
        for mob, call, phase, season, forms in (("red_deer", "roar", "dusk", "autumn", '"main", "old"'),
                                                ("western_capercaillie", "display", "dawn", "spring", '"main"')):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(f'new Call("{call}", "{call}", 0, Gate.of(List.of("{phase}")), new Sends("courting"',
                              routines["calls"])
                self.assertIn(f'new Only(GroundSeason.of(List.of("{season}")), Set.of({forms}), 0.5, 1)', routines["calls"])
                gait = ["roar.call.gait (it stands to call)"] if mob == "red_deer" else []
                self.assertEqual([f"{call}.state (nothing shows a public state yet)", *gait],
                                 [d for d in deferred if d.startswith((f"{call} ", f"{call}."))])
                with tempfile.TemporaryDirectory() as tmp:
                    out = Path(tmp) / "Plan.java"
                    ground_plan.write_plan(out, mob, routines)
                    self.assertIn("import brutalvanilla.kit.GroundCalls.Only;", out.read_text())

    def test_a_call_without_a_signal_tells_nobody_and_an_alarm_starts_it_too(self):
        """#385: the gull's long call, now and then or at an alarm."""
        routines, deferred = ground_plan.compile_plan(ROOT, "european_herring_gull")
        self.assertEqual('List.of(new Call("long_call", "call", 3, Gate.ANY, Sends.NOTHING), '
                         'new Call("long_call", "call", 0, Gate.ANY, Sends.NOTHING).at(new AtAlert(0, null, true, false)))',
                         routines["calls"])
        self.assertFalse([d for d in deferred if d.startswith("long_call")])
        # At night only, the alarm's way waits by name, as an alert does not ask the clock.
        routines, deferred = self.compiled_with("european_herring_gull", "long_call", {
            "starts": {"all": [{"time_is": "night"}, {"any": [{"now_and_then": 3}, {"signal": "alarm"}]}]}})
        self.assertNotIn("AtAlert", routines["calls"])
        self.assertTrue([d for d in deferred if d.startswith("long_call.starts.signal")])

    def test_a_call_that_cannot_run_is_deferred_by_its_key(self):
        _, deferred = self.compiled_with("donkey", "bray", {"starts": {"tired_above": 0.5}})
        self.assertIn("bray (starts: expected now_and_then, urge_above or company_above, with season, time_is and sex_is)",
                      deferred)
        _, deferred = self.compiled_with("alpine_marmot", "whistle", {"starts": {"now_and_then": 2}})
        self.assertIn("whistle (call.gesture: only a call during an alert plays a gesture)", deferred)

    def test_a_whistle_is_a_gesture_at_a_threat_an_alarm_or_a_fleeing_group(self):
        """#385: the marmot's and the chamois's whistle, over the alert or the flight."""
        for mob, at, waits in (("alpine_marmot", "new AtAlert(32, null, true, false)).asGesture()", []),
                               ("alpine_chamois", "new AtAlert(24, null, false, false).orWithGroup()).asGesture()",
                                ["whistle.state (nothing shows a public state yet)"])):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(".at(" + at, routines["calls"])
                self.assertEqual(waits, [d for d in deferred if d.startswith("whistle")])
        for changes, why in (({"starts": {"any": [{"threat_within": 24}, {"group_state": "resting"}]}},
                              "starts.group_state: only fleeing can be told"),
                             ({"call": {"action": "alert"}},
                              "starts.group_state: only a gesture calls while the group flees")):
            _, deferred = self.compiled_with("alpine_chamois", "whistle", changes)
            self.assertIn(f"whistle ({why})", deferred)

    def test_it_hibernates_at_its_place_through_its_seasons(self):
        """#385: the marmot gives no action, so it lies as in its rest; the bear's den needs no zone of its profile."""
        routines, deferred = ground_plan.compile_plan(ROOT, "alpine_marmot")
        self.assertEqual('new Hibernate(new Action("hibernate", "sleep", new Duration(1, 1)), '
                         'new GroundRestPlace("burrow", "burrow"), GroundSeason.of(List.of("autumn", "winter")))',
                         routines["winter"])
        self.assertIn("hibernate.at (sleeps visibly at the entrance of a burrow; going inside waits)", deferred)
        routines, _ = ground_plan.compile_plan(ROOT, "bear")
        self.assertIn('new GroundRestPlace("den", "burrow"), GroundSeason.of(List.of("winter"))', routines["winter"])

    def test_the_written_plan_hibernates(self):
        routines, _ = ground_plan.compile_plan(ROOT, "bear")
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "BearPlan.java"
            ground_plan.write_plan(out, "bear", routines)
            self.assertIn(f"\n\t\t\t.with({routines['winter']})", out.read_text())   # a crossing may follow

    def test_a_hibernation_without_a_season_is_deferred(self):
        _, deferred = self.compiled_with("alpine_marmot", "hibernate", {"starts": {"tired_above": 0.5}})
        self.assertIn("hibernate (starts: expected a season)", deferred)

    def test_a_strike_that_names_its_charges_gait_is_made_on_the_run(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "woolly_rhinoceros")
        self.assertRegex(routines["threats"], r'new Defend\("defend", "attack", 7\.3F, [^\n]*?\)\.onTheRun\(\)')
        self.assertFalse([d for d in deferred if d.startswith("defend")], deferred)
        # Any other gait than its charge's waits by name.
        routines, deferred = self.compiled_with("woolly_rhinoceros", "defend", {"strike": {"action": "attack", "gait": "walk"}})
        self.assertNotIn("onTheRun", routines["threats"])
        self.assertIn("defend.strike.gait (it stops to strike)", deferred)

    def test_threat_responses_and_wake_come_from_the_plan(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn('new Alert("alert", "alert", 16, true, true, 200)', routines["threats"])
        self.assertIn('new Defend("defend", "attack", 8.2F, 20, 100, 16)', routines["threats"])
        self.assertIn("Time.NIGHT, true, 0.6, ", routines["rest"])
        self.assertNotIn("defend", deferred)
        routines, deferred = ground_plan.compile_plan(ROOT, "horse")   # beside its flee, by its own starts (#385)
        self.assertIn('new Defend("buck", "rear", 1.0F, 60, 6, 0.5, ThreatStart.any(ThreatStart.all('
                      'ThreatStart.hurt(60), ThreatStart.within(3)))).hindFirst()', routines["threats"])
        self.assertEqual([], deferred)

    def test_only_a_strike_behind_turns_the_hindquarters(self):
        routines, _ = ground_plan.compile_plan(ROOT, "common_ostrich")   # it kicks forward
        self.assertNotIn("hindFirst", routines["threats"])
        with self.assertRaisesRegex(ValueError, "behaviours.defend.strike.gait: a blow behind it"):
            self.compiled_with("woolly_rhinoceros", "defend", {"behind": True})

    def test_a_strike_without_its_hit_mark_is_refused(self):
        with self.assertRaisesRegex(ValueError, "striped_skunk.*behaviours.spray.strike.action: 'spray' has no mark 'hit'"):
            self.compiled_with("striped_skunk", "spray", {"harmless": False})

    def test_of_two_flees_the_slower_comes_first_and_only_it_follows_the_group(self):
        routines, _ = ground_plan.compile_plan(ROOT, "cattle")
        trot, gallop = (routines["threats"].index(f'GroundFlee.Plan("{name}"') for name in ("flee", "panic"))
        self.assertLess(trot, gallop)
        with self.assertRaisesRegex(ValueError, "behaviours.flee: of two flees one must be faster"):
            self.compiled_with("cattle", "panic", {"move": {"gait": "trot"}})

    def test_a_flee_without_a_distance_reaches_as_far_as_the_alert(self):
        routines, _ = self.compiled_with("donkey", "flee", {"starts": {"fear_above": 0.7}, "distance": 30})
        self.assertIn('new GroundFlee.Plan("flee", "run", 7.6F, 24, 0, 30, ', routines["threats"])
        self.assertIn("null, 0, ThreatStart.any(ThreatStart.all(ThreatStart.fearAbove(0.7)))", routines["threats"])

    def test_deferred_threat_responses_still_recover_from_a_hit_by_the_alert(self):
        """#477: woken by a hit, it rests again only after its alert's threat_gone, although the responses wait."""
        routines, deferred = self.compiled_with("capybara", "flee", {"then": {"gait": "walk"}})
        self.assertNotIn("threats", routines)
        self.assertIn("threat responses (wait for flee.then)", deferred)   # in water it swims, whatever `then` says
        # Its alert: starts at threat_within 20, ends threat_gone 10 s (or a threat within 10, handing over to flee).
        self.assertEqual("new Recovery(20, 200)", routines["recovery"])

    def test_a_running_alert_keeps_its_own_recovery_and_no_alert_gives_none(self):
        routines, _ = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn("new Alert(", routines["threats"])
        self.assertNotIn("recovery", routines)   # GroundPlan's six-argument constructor takes the alert's
        routines, _ = self.bear_without_alert()
        self.assertNotIn("recovery", routines)
        self.assertTrue(routines["threats"].startswith("new Threats(null, new Warn("), routines["threats"])

    def test_the_bears_alert_gives_it_a_recovery(self):
        """#385: the owner's 16 blocks and 10 threat-free seconds; its running alert carries them."""
        routines, _ = ground_plan.compile_plan(ROOT, "bear")
        self.assertIn('new Alert("alert", null, 16, true, true, 200)', routines["threats"])
        self.assertNotIn("recovery", routines)

    def bear_without_alert(self, **behaviours):
        """The bear's plan with its alert taken out, plus the behaviours given: a compiled plan with no alert."""
        plan = ROOT / "mobs" / "bear" / "behaviour.toml"
        load = bc.load_toml
        changed = load(plan)
        del changed["behaviours"]["alert"]
        changed["behaviours"].update({name: dict(keys) for name, keys in behaviours.items()})
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            return ground_plan.compile_plan(ROOT, "bear")

    def test_an_alert_the_recovery_cannot_read_is_named_not_fatal(self):
        routines, deferred = self.compiled_with("capybara", "alert", {"ends": {"threat_within": 10}},
                                               flee={"then": {"gait": "walk"}})
        self.assertNotIn("recovery", routines)
        self.assertTrue(any(d.startswith("recovery after a hit") and "alert.ends.threat_gone" in d for d in deferred), deferred)

    def test_the_written_plan_passes_the_recovery_last(self):
        routines, _ = self.compiled_with("capybara", "flee", {"then": {"gait": "walk"}})
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "CapybaraPlan.java"
            ground_plan.write_plan(out, "capybara", routines)
            self.assertIn(f"\n\t\t\t{routines['recovery']})", out.read_text())

    def test_solitary_flee_compiles_for_the_donkey(self):
        """#355: its alert and flee run; what is not played is named."""
        routines, deferred = ground_plan.compile_plan(ROOT, "donkey")
        self.assertEqual({"alert.hold (ends.threat_gone decides)",
                          "bray.state (nothing shows a public state yet)", "bray.call.gait (it stands to call)",
                          "bray_at_threat.state (nothing shows a public state yet)",
                          "young.bold (0.2: only 0.1 and less, one that always runs, is read)"}, set(deferred))
        self.assertEqual('new Threats(new Alert("alert", null, 24, true, true, 200), null, null, new Flee('
                         'new GroundFlee.Plan("flee", "run", 7.6F, 3, 100, 12, new Duration(80, 160)), true))',
                         routines["threats"])

    def test_a_herds_flee_also_starts_from_its_group_and_is_seen_as_far_as_its_sight(self):
        """#381: group_state with the sight range a member is seen in; the alert's threat_within hands over to it."""
        routines, deferred = ground_plan.compile_plan(ROOT, "reticulated_giraffe")
        self.assertIn('new Flee(new GroundFlee.Plan("flee", "run", 8.8F, 14, 100, 32, new Duration(200, 400)), true, '
                      '"fleeing", 48))', routines["threats"])
        self.assertFalse(any(d.startswith("threat responses") for d in deferred), deferred)
        _, deferred = self.compiled_with("red_deer", "flee", {"starts": {"any": [{"hurt": 5}, {"group_state": "alert"}]}})
        self.assertIn("threat responses (wait for flee.starts.group_state)", deferred)   # only a fleeing group is seen
        with self.assertRaisesRegex(ValueError, "behaviours.alert.ends.threat_within: hands over to a flee"):
            self.compiled_with("bison", "alert", {"ends": {"any": [{"threat_gone": 10}, {"threat_within": 5}]}})

    SCAVENGE = {"template": "feed", "source": "carrion", "feed": {"action": "eat_ground"}, "move": {"gait": "walk"},
                "starts": {"all": [{"hunger_above": 0.7}, {"carcass_within": 16}]}}

    def test_a_carrion_feed_compiles_to_the_routines_carrion_feed(self):
        """#450 row B: a feed on carrion is GroundPlan.Carrion, not a feed at the feet, with its reach, zones and walk."""
        routines, deferred = self.compiled_with("bear", "scavenge", self.SCAVENGE)
        walk = bc.load_toml(ROOT / "mobs/bear/behaviour.toml")["profile"]["moves"]["ground"]["walk"]
        self.assertRegex(routines["carrion"], r'^new Carrion\(new Action\("scavenge", "eat_ground", .*\), new PredatorFeed\.'
                         r'CarrionFeed\("scavenge", 0\.7, 16\.0, Set\.of\("ground", "shallows"\)\), ' + f"{walk}F\\)\\.with\\(new FoodSignal\\.Comes")
        self.assertNotIn("scavenge", routines["feed"])
        self.assertFalse(any(d.startswith("scavenge") for d in deferred), deferred)

    def test_a_carrion_feed_answers_food_by_the_signal_and_the_plans_own_reaction(self):
        """#385: an animal at its kill sends food; the hyena comes to any, the others only to a lighter one's."""
        signal = ('.with(new FoodSignal.Comes(new Sends("food", Set.of(Channel.SEEN), 16, '
                  'Map.of(Relation.EATS_IT, "come_if_heavier")), Map.of(%s)))')
        for mob, own in (("spotted_hyena", 'Relation.EATS_IT, "come"'), ("polar_bear", "")):
            routines, _ = ground_plan.compile_plan(ROOT, mob)
            self.assertTrue(routines["carrion"].endswith(signal % own), routines["carrion"])
            with tempfile.TemporaryDirectory() as tmp:
                out = Path(tmp) / "Plan.java"
                ground_plan.write_plan(out, mob, routines)
                for name in ("FoodSignal", "GroundCalls.Sends", "SignalDelivery.Channel", "SignalDelivery.Relation"):
                    self.assertEqual(1, out.read_text().count(f"import brutalvanilla.kit.{name};"), name)

    def test_the_bear_and_the_boar_scavenge_beside_their_other_feeds_and_their_hunt(self):
        """#385: hungrier than for fruit or roots, so a kill comes before those, and below the bear's fishing."""
        for mob, clip, others in (("bear", "eat_ground", ("forage",)), ("wild_boar", "graze", ("forage", "mast"))):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(f'new Carrion(new Action("scavenge", "{clip}"', routines["carrion"])
                self.assertIn('Map.of(Relation.EATS_IT, "come_if_heavier")), Map.of()))', routines["carrion"])
                for feed in others:
                    self.assertIn(f'new Action("{feed}"', routines["feed"])
                self.assertIn("hunt", routines)
                self.assertEqual(mob == "bear", "strike" in routines)
                self.assertFalse({"scavenge", "hunt", "fish"} & {d.split(" ")[0] for d in deferred}, deferred)

    def test_a_carrion_feed_without_reach_eats_only_where_it_stands_and_one_with_reach_needs_a_gait(self):
        still = {k: v for k, v in self.SCAVENGE.items() if k != "move"}     # in place of the bear's own, which has one
        routines, _ = self.bear_without_alert(scavenge={**still, "starts": {"hunger_above": 0.7}})
        self.assertIn('0.7, null, Set.of("ground", "shallows")), 0F)', routines["carrion"])
        with self.assertRaisesRegex(ValueError, "behaviours.scavenge.move.gait: carcass_within needs a gait"):
            self.bear_without_alert(scavenge=still)
        with self.assertRaisesRegex(ValueError, "behaviours.scavenge.starts: expected hunger_above"):
            self.compiled_with("bear", "scavenge", {**self.SCAVENGE, "starts": {"carcass_within": 16}})
        with self.assertRaisesRegex(ValueError, "behaviours.second.source: only one carrion feed"):
            self.compiled_with("bear", "scavenge", self.SCAVENGE, second=self.SCAVENGE)

    def test_the_written_plan_passes_the_carrion_feed_after_the_recovery(self):
        routines, _ = self.bear_without_alert(scavenge=self.SCAVENGE)
        self.assertNotIn("recovery", routines)
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "BearPlan.java"
            ground_plan.write_plan(out, "bear", routines)
            text = out.read_text()
            self.assertIn(f"\n\t\t\tnull,\n\t\t\t{routines['carrion']})\n\t\t\t.with({routines['young']})"
                          f"\n\t\t\t.withPastimes({routines['pastime']})\n\t\t\t.with({routines['climb']})\n\t\t\t.with({routines['winter']})"
                          f"\n\t\t\t.withCrossing({routines['crossing']});\n}}", text)   # the bear also swims, last
            self.assertIn("import brutalvanilla.kit.PredatorFeed;", text)
            ground_plan.write_plan(out, "bison", ground_plan.compile_plan(ROOT, "bison")[0])
            self.assertNotIn("PredatorFeed", out.read_text())     # unchanged without one

    # They hunt for their only food.
    HUNTERS = ("domestic_cat", "eurasian_lynx", "goblin", "grey_wolf", "lion", "ocelot",
               "sabre_toothed_tiger", "sand_cat", "tiger")

    def test_a_hunt_stands_in_for_a_missing_feed(self):
        """#450: their hunt is HuntRoutine's, with no feed at the feet; the hunt and its meal are not deferred."""
        for mob in self.HUNTERS:
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                hunt, waits = hunt_plan.compile_hunt(ROOT, mob)
                self.assertEqual(hunt, routines["hunt"])
                self.assertEqual("List.of()", routines["feed"])
                self.assertFalse({"hunt", "eat_kill"} & set(deferred), deferred)
                self.assertFalse([d for d in deferred if "food is not sent" in d or "giving way" in d], deferred)
                self.assertEqual(any(d.startswith("carry") for d in waits), deferred.count("carry") == 1)
                self.assertNotIn("carry (carry)", deferred)     # named once

    def test_a_behaviour_of_its_own_steps_runs(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "goblin")
        self.assertIn('new PlanSteps.Plan("skulk"', routines["steps"])
        self.assertIn("ThreatStart.all(ThreatStart.distress())), 16)", routines["threats"])    # defend.ends.group_beyond
        self.assertFalse({"skulk", "warn", "defend", "flee"} & set(deferred), deferred)
        routines, deferred = ground_plan.compile_plan(ROOT, "red_squirrel")
        self.assertIn('new PlanSteps.Plan("cache"', routines["steps"])
        self.assertNotIn("cache", deferred)

    def test_a_step_to_a_threat_waits_with_the_threat_responses(self):
        routines, deferred = self.compiled_with("goblin", "warn", {"starts": {"in_zone": "cliff"}})
        self.assertNotIn("steps", routines)
        self.assertIn("skulk", deferred)

    def test_a_hunt_beside_a_feed_must_start_at_a_higher_hunger(self):
        for mob, feed in (("bear", "forage"), ("polar_bear", "forage"), ("spotted_hyena", "scavenge"), ("wild_boar", "forage"),
                          ("fennec_fox", "forage")):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn("hunt", routines)
                self.assertFalse({"hunt", "eat_kill"} & set(deferred), deferred)
                routines, deferred = self.compiled_with(mob, feed, {"starts": {"hunger_above": 0.8}})
                self.assertNotIn("hunt", routines)
                self.assertIn("hunt", deferred)

    def test_a_hunt_that_does_not_compile_leaves_the_feed_missing_and_says_why(self):
        with patch.object(hunt_plan, "compile_hunt", side_effect=ValueError("no hit mark")), \
                self.assertRaisesRegex(ValueError, "missing feed routine, and its hunt does not run: no hit mark"):
            ground_plan.compile_plan(ROOT, "eurasian_lynx")
        with patch.object(hunt_plan, "compile_hunt", return_value=None), \
                self.assertRaisesRegex(ValueError, "missing feed routine$"):
            ground_plan.compile_plan(ROOT, "eurasian_lynx")

    def test_the_written_plan_passes_the_hunt_last(self):
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "LynxPlan.java"
            routines, _ = ground_plan.compile_plan(ROOT, "eurasian_lynx")
            ground_plan.write_plan(out, "eurasian_lynx", routines)
            text = out.read_text()
            self.assertIn(f"\n\t\t\tnull,\n\t\t\tnull,\n\t\t\tList.of(),\n\t\t\t{routines['hunt']})\n", text)    # recovery, carrion, calls
            for name in ("FlightDriver.Gait", "HuntRoutine", "HuntRoutine.*"):
                self.assertIn(f"import brutalvanilla.kit.{name};", text)
            ground_plan.write_plan(out, "bison", ground_plan.compile_plan(ROOT, "bison")[0])
            self.assertNotIn("Hunt", out.read_text())

    def test_a_plan_whose_only_feed_is_fishing_takes_its_strike_feed(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "heron")
        self.assertTrue(routines["feed"].startswith('new StrikeFeed.Plan("feed", 0.3, "shallows"'), routines["feed"])
        self.assertNotIn("feed", deferred)
        with tempfile.TemporaryDirectory() as folder:
            out = Path(folder) / "HeronPlan.java"
            ground_plan.write_plan(out, "heron", routines)
            self.assertIn("import brutalvanilla.kit.StrikeFeed;", out.read_text())

    def test_a_fishing_feed_runs_beside_the_other_feeds_at_a_higher_hunger(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "bear")
        self.assertIn('new Feed(new Action("forage"', routines["feed"])
        self.assertIn('"walk", 0.5F', routines["strike"])
        self.assertNotIn("fish", deferred)
        with tempfile.TemporaryDirectory() as folder:
            out = Path(folder) / "BearPlan.java"
            ground_plan.write_plan(out, "bear", routines)
            self.assertIn(f".with({routines['strike']});", out.read_text())
        routines, deferred = self.compiled_with("bear", "fish", {"starts": {"all": [
            {"hunger_above": 0.3}, {"in_zone": "shallows"}, {"season": "autumn"}]}})
        self.assertNotIn("strike", routines)
        self.assertIn("fish (starts.hunger_above: must be above its other feeds')", deferred)

    def test_a_wander_out_of_a_zone_it_never_enters_is_idle_and_a_tree_wander_it_cannot_run_waits(self):
        """Red squirrel: 'not in a tree' always holds on the ground, and a scamper with other starts is named."""
        routines, deferred = self.compiled_with("red_squirrel", "scamper", {"starts": {"now_and_then": 3}})
        self.assertIn('new Wander("wander", "walk"', routines["wander"])
        self.assertNotIn("GroundClimb.About", routines["climb"])
        self.assertIn("scamper (stay_in tree: the ground routine never goes there)", deferred)
        with self.assertRaisesRegex(ValueError, "behaviours.wander.starts: expected idle"):   # it does walk the ground
            self.compiled_with("red_squirrel", "wander", {"starts": {"all": [{"idle": True}, {"not": {"in_zone": "ground"}}]}})
        with self.assertRaisesRegex(ValueError, "behaviours.wander.stay_in: not supported"):   # its only wander swims
            ground_plan.compile_plan(ROOT, "great_white_shark")

    def compiled_with(self, mob, behaviour, changes, **more):
        plan = ROOT / "mobs" / mob / "behaviour.toml"
        load = bc.load_toml
        changed = load(plan)
        for name, keys in {behaviour: changes, **more}.items():
            changed["behaviours"].setdefault(name, {}).update(keys)
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            return ground_plan.compile_plan(ROOT, mob)

    def test_change_mode_compiles_into_the_plan(self):
        """The ibex and chamois leap onto rock, the polar bear shakes after the water; each is written last."""
        for mob, modes in [("alpine_ibex", 'new ChangeMode.Hop("ledge_hop", "leap", "cliff"), null'),
                           ("polar_bear", 'null, new ChangeMode.Shake("shake_off", "shake")')]:
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertEqual(routines["modes"], f"new ChangeMode.Plan({modes})")
                self.assertFalse(any("change_mode" in d for d in deferred), deferred)
                with tempfile.TemporaryDirectory() as tmp:
                    out = Path(tmp) / "Plan.java"
                    ground_plan.write_plan(out, mob, routines)
                    text = out.read_text()
                    self.assertIn("import brutalvanilla.kit.ChangeMode;\n", text)
                    self.assertTrue(text.endswith(f"\n\t\t\t.with({routines['modes']});\n}}\n"), text[-300:])
        self.assertNotIn("ChangeMode", ground_plan.compile_plan(ROOT, "donkey")[0].get("modes", ""))

    def test_a_pastime_starts_by_sex_and_form(self):
        """The chicken lays as a hen of the main form; sex_is is the forms of that sex, form_is the one named."""
        routines, deferred = ground_plan.compile_plan(ROOT, "chicken")
        self.assertIn('new GroundPastimes.All(List.of(new GroundPastimes.FormIs(Set.of("main")), '
                      'new GroundPastimes.FormIs(Set.of("main")), new GroundPastimes.Paced()))', routines["pastime"])
        self.assertFalse(any("lay_egg" in d for d in deferred), deferred)
        for starts, forms in [({"sex_is": "male"}, '"male"'), ({"form_is": "young"}, '"young"')]:
            with self.subTest(starts=starts):
                routines, _ = self.compiled_with("chicken", "lay_egg", {"starts": starts})
                self.assertIn(f"new GroundPastimes.FormIs(Set.of({forms}))", routines["pastime"])

    def test_a_flee_to_a_refuge_names_its_place_or_zone(self):
        for mob, refuge in [
            ("alpine_marmot", 'GroundRefuge.Plan("burrow", "burrow", new Duration(200, 1200), null)'),
            ("alpine_ibex", 'GroundRefuge.Plan(null, "cliff", new Duration(600, 2400), null)'),
            ("alpine_chamois", 'GroundRefuge.Plan(null, "cliff", new Duration(400, 1800), "leap")'),
        ]:
            with self.subTest(mob=mob):
                routines, _ = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(f".to(new {refuge})", routines["threats"])
        self.assertNotIn("GroundRefuge", ground_plan.compile_plan(ROOT, "donkey")[0]["threats"])

    def test_water_is_a_refuge_only_for_an_animal_that_crosses_it(self):
        """The hippo runs for the water while on land; the chamois, which does not swim, still waits for it."""
        routines, deferred = ground_plan.compile_plan(ROOT, "common_hippopotamus")
        self.assertIn('.to(new GroundRefuge.Plan(null, "water", new Duration(600, 2400), null))', routines["threats"])
        self.assertIn("ThreatStart.not(ThreatStart.inWater())", routines["threats"])
        self.assertFalse(any(d.startswith("threat responses") for d in deferred), deferred)
        behaviours = {"flee": {"template": "flee", "into": "water"}, "alert": {"template": "alert"}}
        self.assertIn("flee.into", ground_plan.threat_blockers(behaviours, {}))
        behaviours["cross"] = {"template": "cross_water"}
        self.assertNotIn("flee.into", ground_plan.threat_blockers(behaviours, {}))

    def test_it_swims_on_in_the_water_and_may_play_an_action_there(self):
        water = 'Plan(null, "water", new Duration(200, 1200), null'
        for mob, refuge in (("capybara", water + "))"), ("common_frog", water + "))"),
                            ("eurasian_beaver", water + ', "tail_slap"))')):
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertIn(refuge, routines["threats"])
                self.assertFalse([d for d in deferred if d.startswith("threat responses")])

    def test_a_refuge_it_cannot_walk_into_defers_the_responses(self):
        for changes, key in [({"to": "tree", "into": "tree"}, "flee.into"), ({"to": "roost"}, "flee.to"),
                             ({"into": "water", "leave": {"action": "leap"}}, "flee.leave")]:
            with self.subTest(key=key):
                routines, deferred = self.compiled_with("alpine_chamois", "flee", changes)
                self.assertNotIn("threats", routines)
                self.assertTrue(any(d.startswith("threat responses") and key in d for d in deferred), deferred)

    def test_unsupported_flee_defers_the_threat_responses_and_names_the_key(self):
        for behaviour, changes, key in [
            ("flee", {"starts": {"all": [{"hurt": 5}, {"in_zone": "ground"}]}}, "flee.starts.in_zone"),
            ("flee", {"into": "water"}, "flee.into"),
        ]:
            with self.subTest(key=key):
                routines, deferred = self.compiled_with("donkey", behaviour, changes)
                self.assertNotIn("threats", routines)
                self.assertTrue(any(d.startswith("threat responses") and key in d for d in deferred), deferred)

    def test_broken_flee_value_names_the_mob_and_key(self):
        for changes, key in [
            ({"distance": 2}, "behaviours.flee.distance"),
            ({"starts": {"hurt": 8}}, "behaviours.flee.starts.hurt"),
            ({"time": [8, 4]}, "behaviours.flee.time"),
        ]:
            with self.subTest(key=key), self.assertRaisesRegex(ValueError, f"donkey/behaviour.toml.*{key}"):
                self.compiled_with("donkey", "flee", changes)

    def test_call_at_a_threat_does_not_hold_back_the_responses(self):
        plan = ROOT / "mobs/bison/behaviour.toml"
        changed = bc.load_toml(plan)
        changed["behaviours"]["snort"] = {"template": "call", "call": {"action": "alert"},
                                          "starts": {"threat_within": 12}}
        load = bc.load_toml
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            routines, deferred = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn("threats", routines)
        self.assertTrue([d for d in deferred if d.startswith("snort (")])

    def test_the_beaver_slaps_an_alarm_in_the_water(self):
        """#385: at a threat within 20 or a neighbour's alarm, only in the water."""
        routines, deferred = ground_plan.compile_plan(ROOT, "eurasian_beaver")
        self.assertIn(".at(new AtAlert(20, null, true, true))", routines["calls"])
        self.assertFalse([d for d in deferred if d.startswith("slap_alarm")])
        starts = {"all": [{"in_zone": "shallows"}, {"any": [{"threat_within": 20}, {"signal": "alarm"}]}]}
        _, deferred = self.compiled_with("eurasian_beaver", "slap_alarm", {"starts": starts})
        self.assertIn("slap_alarm (starts.in_zone: only water can be told)", deferred)

    def test_the_donkey_brays_at_a_threat_as_its_freeze_ends(self):
        """#385: after its alert's hold, with the threat within 16; not over an action of the alert."""
        routines, deferred = ground_plan.compile_plan(ROOT, "donkey")
        self.assertIn(".at(new AtAlert(16, new Duration(120, 400), false, false))", routines["calls"])
        self.assertEqual(["bray_at_threat.state (nothing shows a public state yet)"],
                         [d for d in deferred if d.startswith("bray_at_threat")])
        _, deferred = self.compiled_with("donkey", "alert", {"watch": {"action": "graze"}})
        self.assertIn("bray_at_threat (starts.after: alert plays an action while it watches)", deferred)

    def test_a_plan_without_an_alert_still_answers_threats(self):
        for mob in ("domestic_cat", "eurasian_lynx", "grey_wolf", "lion", "sabre_toothed_tiger", "spotted_hyena", "tiger"):
            with self.subTest(mob=mob):
                routines, _ = ground_plan.compile_plan(ROOT, mob)
                self.assertTrue(routines["threats"].startswith("new Threats(null, "), routines["threats"])
        routines, _ = ground_plan.compile_plan(ROOT, "tiger")    # its roar has no hold loop: it warns by playing out
        self.assertIn('new Warn(new Action("warn", "roar", new Duration(1, 1)), 8)', routines["threats"])

    def test_a_squirrel_flees_to_a_tree_and_climbs_it(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "red_squirrel")
        inf = "Double.POSITIVE_INFINITY"
        self.assertEqual('new GroundClimb.Plan("climb", "climb", 3.5F, 4.3F, 0.5F, List.of('
                         f"new GroundClimb.Start(true, {inf}, -1, 0, {inf}, false), "
                         "new GroundClimb.Start(false, 12, -1, 0, 2, false), "
                         f"new GroundClimb.Start(false, {inf}, 0.5, 0, {inf}, false)), new Duration(20, 40), "
                         'new GroundClimb.About("scamper", 12))',
                         routines["climb"])
        self.assertIn('new Alert("alert", "alert", 24, true, true, 200)', routines["threats"])
        self.assertIn('new GroundFlee.Plan("flee", "run", 4.3F, 12, 0, 32, new Duration(200, 400))', routines["threats"])
        self.assertEqual([], deferred)

    def test_a_bear_climbs_beside_its_threat_responses(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "bear")
        inf = "Double.POSITIVE_INFINITY"
        self.assertEqual('new GroundClimb.Plan("climb", "climb", 1.3F, 7.9F, 0.5F, List.of('
                         f"new GroundClimb.Start(false, 16, -1, 0, {inf}, true), "
                         f"new GroundClimb.Start(false, {inf}, -1, 30, {inf}, false)), null)", routines["climb"])
        self.assertIn('new Defend("defend", ', routines["threats"])
        self.assertIn("winter", routines)
        self.assertFalse(any(d.startswith(("climb", "threat")) for d in deferred), deferred)

    def test_a_climb_with_a_height_goes_no_higher(self):
        routines, _ = self.compiled_with("bear", "climb", {"height": 4})
        self.assertTrue(routines["climb"].endswith(", null).upTo(4)"), routines["climb"])
        routines, deferred = self.compiled_with("bear", "climb", {"height": [2, 4]})
        self.assertNotIn("climb", routines)
        self.assertIn("climb.height", deferred)

    def test_a_climb_start_it_cannot_run_waits_by_its_key(self):
        tired = {"tired_above": 0.5}
        for start, key in (({"season": "winter"}, "season"), ({"form_is": "old", "tired_above": 0.5}, "form_is"),
                           ({"after": "wander"}, "after"), ({"not": {"in_zone": "tree"}}, "not"),
                           ({"tired_above": 0.5, "place_within": {"place": "den", "blocks": 2}}, "place_within")):
            start = {"all": [{k: v} for k, v in start.items()]} if len(start) > 1 else start
            with self.subTest(key=key):
                routines, deferred = self.compiled_with("bear", "climb", {"starts": {"any": [tired, start]}})
                self.assertEqual(1, routines["climb"].count("GroundClimb.Start("))
                self.assertIn(f"climb.starts.{key}", deferred)
                routines, deferred = self.compiled_with("bear", "climb", {"starts": start})
                self.assertNotIn("climb", routines)
                self.assertIn("climb", deferred)

    def test_an_unsupported_threat_condition_defers_the_responses_by_its_key(self):
        for behaviour, changes, key in [
            ("defend", {"starts": {"all": [{"hurt": 5}, {"in_zone": "cliff"}]}}, "defend.starts.in_zone"),
            ("defend", {"ends": {"any": [{"beyond": 16}, {"fear_above": 0.9}]}}, "defend.ends.fear_above"),
            ("warn", {"starts": {"group_state": "fleeing"}}, "warn.starts.group_state"),
            ("alert", {"starts": {"any": [{"threat_within": 9}, {"signal": "food"}, {"signal": "alarm"}]}},
             "alert.starts.signal"),
            ("alert", {"ends": {"beyond": 3}}, "alert.ends.beyond"),
        ]:
            with self.subTest(key=key):
                routines, deferred = self.compiled_with("bison", behaviour, changes)
                self.assertNotIn("threats", routines)
                self.assertTrue(any(d.startswith("threat responses (wait for ") and key in d for d in deferred), deferred)

    def test_unsupported_threat_key_names_the_mob_and_key(self):
        plan = ROOT / "mobs/bison/behaviour.toml"
        load = bc.load_toml
        for behaviour, field, value, key in [
            ("warn", "starts", {"threat_within": -1}, "behaviours.warn.starts.threat_within"),
            ("alert", "ends", {"threat_gone": -1}, "behaviours.alert.ends.threat_gone"),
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
        self.assertEqual('new Follow("follow_herd", "walk", 0.6F, new Hurry("trot", 1.2F), 12, 12, 24)', routines["follow_group"])
        routines, _ = ground_plan.compile_plan(ROOT, "domestic_sheep")   # its own keep_within, sight good
        self.assertEqual('new Follow("follow_herd", "walk", 0.7F, new Hurry("run", 6.9F), 6, 6, 32)', routines["follow_group"])
        routines, deferred = ground_plan.compile_plan(ROOT, "woolly_rhinoceros")
        self.assertNotIn("follow_group", routines)
        self.assertIn("follow_herd (social.form is alone)", deferred)

    def test_a_hurry_from_beyond_its_sight_is_named(self):
        """It hurries from 20 blocks (owner), and the white rhino sees only 16."""
        for mob, waits in (("white_rhinoceros", ["follow_herd.hurry (from 20 blocks, and it sees its group to 16)"]),
                           ("cattle", []), ("saiga_antelope", []), ("reindeer", []), ("bison", [])):
            with self.subTest(mob=mob):
                deferred = ground_plan.compile_plan(ROOT, mob)[1]
                self.assertEqual(waits, [d for d in deferred if ".hurry" in d])

    def test_the_hurry_starts_where_the_kit_starts_it(self):
        kit = (ROOT / "game/kit/src/main/java/brutalvanilla/kit/GroundPlan.java").read_text(encoding="utf-8")
        self.assertIn(f"HURRY_BEYOND = {ground_plan.HURRY_BEYOND};", kit)

    def test_ibex_chamois_and_saiga_sleep_only_at_night(self):
        for mob in ("alpine_ibex", "alpine_chamois", "saiga_antelope"):
            with self.subTest(mob=mob):
                self.assertIn(", 0.6, Time.NIGHT, true, 0.4, ", ground_plan.compile_plan(ROOT, mob)[0]["rest"])

    def test_young_name_the_form_they_follow(self):
        self.assertTrue(ground_plan.compile_plan(ROOT, "bison")[0]["young"].endswith('.after("female")'))
        self.assertNotIn(".after(", ground_plan.compile_plan(ROOT, "cattle")[0]["young"])

    def test_the_young_that_only_swim_name_their_water(self):
        self.assertTrue(ground_plan.compile_plan(ROOT, "common_frog")[0]["young"].endswith('.in(Set.of("shallows", "water"))'))
        self.assertNotIn(".in(", ground_plan.compile_plan(ROOT, "cattle")[0]["young"])

    def test_a_den_in_winter_names_its_state(self):
        _, deferred = self.compiled_with("bear", "den", {"state": "resting"})
        self.assertIn("den.state (nothing shows a public state yet)", deferred)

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

    def test_the_young_come_from_the_profile(self):
        routines, _ = ground_plan.compile_plan(ROOT, "cattle")   # 80 of 600 kg, sight fair
        self.assertEqual('new Young(0.511, new Follow("follow_parent", "walk", 0.6F, null, 6, 3, 24), Young.Stand.WITH_GROUP)',
                         routines["young"])
        routines, _ = ground_plan.compile_plan(ROOT, "bear")     # lives alone, but its cubs follow it
        self.assertNotIn("follow_group", routines)
        self.assertIn('new Follow("follow_parent", ', routines["young"])
        with tempfile.TemporaryDirectory() as folder:
            out = Path(folder) / "BearPlan.java"
            ground_plan.write_plan(out, "bear", routines)
            self.assertIn(f"\n\t\t\t.with({routines['young']})\n", out.read_text())

    def test_young_on_their_own_or_carried_follow_nobody(self):
        plan = ROOT / "mobs/cattle/behaviour.toml"
        load = bc.load_toml
        for care, waits in (("none", False), ("carried", True)):
            changed = bc.load_toml(plan)
            changed["profile"]["young"]["care"] = care
            if care == "none":
                del changed["profile"]["young"]["follows"]
            with self.subTest(care=care), \
                    patch.object(bc, "load_toml", lambda p, c=changed: c if p == plan else load(p)):
                routines, deferred = ground_plan.compile_plan(ROOT, "cattle")
                self.assertRegex(routines["young"], r"^new Young\([\d.]+, null, Young\.Stand\.WITH_GROUP\)$")
                self.assertEqual(waits, any(d.startswith("young.care") for d in deferred))

    def test_the_young_stand_their_ground_as_their_plan_says(self):
        for young, stand, waits in (
                ({}, "NEVER", []),
                ({"defence": []}, "NEVER", []),
                ({"defence": ["group"]}, "WITH_GROUP", []),
                ({"defence": ["group"], "bold": 0.1}, "NEVER", []),
                ({"bold": 0.1}, "NEVER", []),
                ({"defence": ["group", "horns"]}, "AS_GROWN", []),
                ({"bold": 0.2}, "NEVER", ["young.bold (0.2: "]),
                ({"defence": [], "bold": 0.2}, "NEVER", ["young.bold (0.2: "]),
                ({"defence": ["group"], "bold": 0.2}, "WITH_GROUP", ["young.bold (0.2: "])):
            with self.subTest(young=young):
                got, deferred = ground_plan.young_stand(young)
                self.assertEqual(stand, got)
                self.assertEqual(len(waits), len(deferred))
                self.assertTrue(all(d.startswith(w) for d, w in zip(deferred, waits)))

    def test_only_young_that_may_stand_say_so(self):
        self.assertNotIn("Stand", ground_plan.compile_plan(ROOT, "lion")[0]["young"])
        self.assertIn("Stand.AS_GROWN", ground_plan.compile_plan(ROOT, "striped_skunk")[0]["young"])

    def test_a_driver_that_reads_no_defence_of_the_young_says_so(self):
        self.assertEqual([], ground_plan.unread_stand({"mass": 1}))
        self.assertEqual(["young.defence", "young.bold"],
                         [d.split(" ")[0] for d in ground_plan.unread_stand({"defence": [], "bold": 0.1})])

    def test_sex_is_a_matter_of_forms(self):
        profile = lambda mob: bc.load_toml(ROOT / f"mobs/{mob}/behaviour.toml")["profile"]
        self.assertEqual({"main"}, bc.forms_of_sex(profile("chicken"), "female"))
        self.assertEqual({"male"}, bc.forms_of_sex(profile("chicken"), "male"))
        self.assertEqual({"main", "old"}, bc.forms_of_sex(profile("moose"), "male"))
        self.assertEqual({"main"}, bc.forms_of_sex(profile("parrot"), "male"))   # any: not told apart

    def test_a_leap_before_a_run_is_a_second_flight(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "saiga_antelope")
        self.assertIn('new Flee(new GroundFlee.Plan("spring_up", "run", 10.3F, 20, 0, 52, new Duration(63, 63)), true, '   # 32 blocks
                      'null, 0, ThreatStart.any(ThreatStart.all(ThreatStart.alerted(), ThreatStart.within(20))), "leap")',
                      routines["threats"])
        self.assertFalse([d for d in deferred if "threat responses" in d])

    def test_hiding_until_the_threat_has_gone(self):
        plan = ROOT / "mobs/saiga_antelope/behaviour.toml"
        load = bc.load_toml
        hide = {"steps": [{"action": "sleep", "until": {"threat_gone": 8}}], "state": "hiding",
                "starts": {"any": [{"threat_within": 4}, {"hurt": 5}]}}
        for changes, waits in (
            ({}, None),
            ({"starts": {"in_zone": "cliff"}}, "spring_up.starts.in_zone"),
            ({"starts": {"after": "graze"}}, "spring_up.starts.after"),
            ({"state": "threatening"}, "spring_up"),
        ):
            changed = bc.load_toml(plan)
            changed["behaviours"]["spring_up"] = {**hide, **changes}
            with self.subTest(changes=changes), \
                    patch.object(bc, "load_toml", lambda p, c=changed: c if p == plan else load(p)):
                routines, deferred = ground_plan.compile_plan(ROOT, "saiga_antelope")
                if waits:
                    self.assertIn(f"threat responses (wait for {waits})", deferred)
                else:
                    self.assertIn('null, new Hide("spring_up", "sleep", 160, ThreatStart.any(', routines["threats"])
