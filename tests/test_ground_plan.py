"""The lab uses the plan checker and the same archetype overrides as the catalogue."""
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import ground_plan
import hunt_plan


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
        self.assertIn("fight_rival", deferred)
        changed["behaviours"]["graze"]["ends"] = {"idle": True}
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            with self.assertRaisesRegex(ValueError, "bison/behaviour.toml behaviours.graze.ends"):
                ground_plan.compile_plan(ROOT, "bison")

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
            ("moose", "graze", {"source": "water_plants"}, "graze.source: water_plants only in shallows"),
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

    def test_home_and_the_feeding_range_are_deferred_by_their_keys(self):
        """wander.range runs round the spawn point, which is no return to the burrow; a feed has no radius at all."""
        routines, deferred = ground_plan.compile_plan(ROOT, "european_rabbit")
        self.assertEqual('new Wander("wander", "walk", 0.4F, 20)', routines["wander"])
        self.assertIn("wander.home (going back to its burrow waits; wander only keeps near its spawn point)", deferred)
        self.assertIn("feed.home (going back to its burrow waits; wander only keeps near its spawn point)", deferred)
        self.assertIn("feed.range (feeds where it stands; keeping within 16 blocks of home waits)", deferred)
        _, deferred = ground_plan.compile_plan(ROOT, "cattle")
        self.assertFalse([d for d in deferred if ".home" in d or ".range" in d])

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
            'new GroundFood(List.of(new GroundFood.Diet("grass", null)))))', routines["feed"])
        self.assertIn("wade_feed (starts.season: only plain hunger feeds run)", deferred)
        # Equal thresholds keep the plan's order, which then decides.
        routines, _ = self.compiled_with("moose", "graze_low", {"starts": {"hunger_above": 0.3}})
        self.assertLess(routines["feed"].index('"graze", "browse"'), routines["feed"].index('"graze_low", "graze"'))

    def test_one_feed_is_a_list_of_one(self):
        routines, _ = ground_plan.compile_plan(ROOT, "cattle")
        self.assertTrue(routines["feed"].startswith("List.of(new Feed("))
        self.assertEqual(1, routines["feed"].count("new Feed("))

    def test_every_feed_must_run_or_the_plan_is_refused(self):
        """A second feed is never dropped in silence: its own key names why it cannot run."""
        for mob, behaviour, changes, text in [
            ("moose", "graze_low", {"starts": {"all": [{"hunger_above": 0.5}, {"idle": True}]}},
             "graze_low.starts: expected hunger_above"),
            ("moose", "graze_low", {"source": "water_plants"}, "graze_low.source: water_plants only in shallows"),
            ("moose", "graze_low", {"range": -1}, "graze_low.range: expected a positive number"),
        ]:
            with self.subTest(text=text), self.assertRaisesRegex(ValueError, f"{mob}/behaviour.toml behaviours.{text}"):
                self.compiled_with(mob, behaviour, changes)

    def test_a_gated_feed_is_deferred_while_a_plain_feed_runs(self):
        """Owner, #375: a feed waiting for a season, a time or another behaviour does not hold back the plain one."""
        routines, deferred = ground_plan.compile_plan(ROOT, "wild_boar")
        self.assertIn('new Action("forage"', routines["feed"])
        self.assertIn("mast (starts.season: only plain hunger feeds run)", deferred)
        for gate, starts in [
            ("season", {"all": [{"hunger_above": 0.3}, {"season": "summer"}]}),
            ("after", {"after": "graze"}),
            ("now_and_then", {"all": [{"hunger_above": 0.3}, {"now_and_then": 2}]}),
            ("in_zone", {"all": [{"hunger_above": 0.3}, {"in_zone": "water"}]}),
            ("in_zone", {"all": [{"hunger_above": 0.3}, {"in_zone": "shallows"}]}),
            ("place_within", {"all": [{"hunger_above": 0.3}, {"place_within": {"place": "tree", "blocks": 12}}]}),
        ]:
            with self.subTest(gate=gate):
                routines, deferred = self.compiled_with(
                    "cattle", "browse", {"template": "feed", "source": "grass", "feed": {"action": "graze"}, "starts": starts})
                self.assertIn('new Action("graze"', routines["feed"])
                self.assertIn(f"browse (starts.{gate}: only plain hunger feeds run)", deferred)
                with self.assertRaisesRegex(ValueError, f"cattle/behaviour.toml behaviours.graze.starts.{gate}: no plain"):
                    self.compiled_with("cattle", "graze", {"starts": starts})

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

    def test_the_ordinary_feed_runs_beside_an_occasional_or_water_feed(self):
        """Owner, #385 and #375: now_and_then for these four, in_zone = "water" for the capybara."""
        for mob, source, waits in [
            ("badger", "insects", "root_out (starts.now_and_then"),
            ("fennec_fox", "insects", "forage (starts.now_and_then"),
            ("striped_skunk", "insects", "forage (starts.now_and_then"),
            ("three_banded_armadillo", "insects", "dig (starts.now_and_then"),
            ("capybara", "grass", "feed_in_water (starts.in_zone"),
        ]:
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                self.assertEqual(1, routines["feed"].count("new Feed("))
                self.assertIn(f'new GroundFood.Source("{source}"', routines["feed"])
                self.assertIn(f"{waits}: only plain hunger feeds run)", deferred)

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
        self.assertIn("shade (starts.time_is: only the basic rest runs)", deferred)
        routines, deferred = ground_plan.compile_plan(ROOT, "saiga_antelope")
        self.assertIn('new Wander("wander", ', routines["wander"])
        self.assertIn("migrate (starts.season: only the basic wander runs)", deferred)
        for kind, extra in self.SECOND.items():
            for gate, test in [("season", {"season": "summer"}), ("time_is", {"not": {"time_is": "day"}}),
                               ("after", {"after": "graze"})]:
                with self.subTest(kind=kind, gate=gate):
                    _, deferred = self.compiled_with("cattle", "extra", {**extra, "starts": {"all": [{"idle": True}, test]}})
                    self.assertIn(f"extra (starts.{gate}: only the basic {kind} runs)", deferred)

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
        routines, deferred = ground_plan.compile_plan(ROOT, "bear")
        self.assertNotIn("pastime", routines)
        self.assertIn("rub (at: not supported by the solitary ground routine)", deferred)
        routines, deferred = self.compiled_with("bison", "wallow", {"starts": {"idle": True}})
        self.assertNotIn("pastime", routines)
        self.assertIn("wallow (starts: expected idle and now_and_then)", deferred)

    def test_threat_responses_and_wake_come_from_the_plan(self):
        routines, deferred = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn('new Alert("alert", "alert", 16, true, true, 200)', routines["threats"])
        self.assertIn('new Defend("defend", "attack", 8.2F, 20, 100, 16)', routines["threats"])
        self.assertIn("Time.NIGHT, true, 0.6, ", routines["rest"])
        self.assertNotIn("defend", deferred)
        _, deferred = ground_plan.compile_plan(ROOT, "red_deer")
        self.assertIn("threat responses (wait for flee.starts.group_state)", deferred)

    def test_deferred_threat_responses_still_recover_from_a_hit_by_the_alert(self):
        """#477: woken by a hit, it rests again only after its alert's threat_gone, although the responses wait."""
        routines, deferred = ground_plan.compile_plan(ROOT, "red_deer")
        self.assertNotIn("threats", routines)
        # Its alert: starts at threat_within 24, ends threat_gone 10 s (or a threat within 12, handing over to flee).
        self.assertEqual("new Recovery(24, 200)", routines["recovery"])

    def test_a_running_alert_keeps_its_own_recovery_and_no_alert_gives_none(self):
        routines, _ = ground_plan.compile_plan(ROOT, "bison")
        self.assertIn("new Alert(", routines["threats"])
        self.assertNotIn("recovery", routines)   # GroundPlan's six-argument constructor takes the alert's
        routines, _ = self.bear_without_alert()
        self.assertNotIn("recovery", routines)

    def test_the_bears_alert_gives_it_a_recovery(self):
        """#385: the owner's 16 blocks and 10 threat-free seconds; its warn and defend still wait."""
        routines, _ = ground_plan.compile_plan(ROOT, "bear")
        self.assertNotIn("threats", routines)
        self.assertEqual("new Recovery(16, 200)", routines["recovery"])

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
        routines, deferred = self.compiled_with("red_deer", "alert", {"ends": {"threat_within": 12}})
        self.assertNotIn("recovery", routines)
        self.assertTrue(any(d.startswith("recovery after a hit") and "alert.ends.threat_gone" in d for d in deferred), deferred)

    def test_the_written_plan_passes_the_recovery_last(self):
        routines, _ = ground_plan.compile_plan(ROOT, "red_deer")
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "RedDeerPlan.java"
            ground_plan.write_plan(out, "red_deer", routines)
            self.assertIn(f"\n\t\t\t{routines['recovery']});\n}}", out.read_text())

    def test_solitary_flee_compiles_for_the_donkey(self):
        """#355: its alert and flee run; the calls wait for their template, and alert.hold is named as not played."""
        routines, deferred = ground_plan.compile_plan(ROOT, "donkey")
        self.assertEqual({"bray", "bray_at_threat", "alert.hold (ends.threat_gone decides)"}, set(deferred))
        self.assertEqual('new Threats(new Alert("alert", null, 24, true, true, 200), null, null, new Flee('
                         'new GroundFlee.Plan("flee", "run", 7.6F, 3, 100, 12, new Duration(80, 160)), true))',
                         routines["threats"])

    SCAVENGE = {"template": "feed", "source": "carrion", "feed": {"action": "eat_ground"}, "move": {"gait": "walk"},
                "starts": {"all": [{"hunger_above": 0.7}, {"carcass_within": 16}]}}

    def test_a_carrion_feed_compiles_to_the_routines_carrion_feed(self):
        """#450 row B: a feed on carrion is GroundPlan.Carrion, not a feed at the feet, with its reach, zones and walk."""
        routines, deferred = self.compiled_with("bear", "scavenge", self.SCAVENGE)
        walk = bc.load_toml(ROOT / "mobs/bear/behaviour.toml")["profile"]["moves"]["ground"]["walk"]
        self.assertRegex(routines["carrion"], r'^new Carrion\(new Action\("scavenge", "eat_ground", .*\), new PredatorFeed\.'
                         r'CarrionFeed\("scavenge", 0\.7, 16\.0, Set\.of\("ground", "shallows"\)\), ' + f"{walk}F\\)$")
        self.assertNotIn("scavenge", routines["feed"])
        self.assertFalse(any(d.startswith("scavenge") for d in deferred), deferred)

    def test_a_carrion_feed_without_reach_eats_only_where_it_stands_and_one_with_reach_needs_a_gait(self):
        still = {k: v for k, v in self.SCAVENGE.items() if k != "move"}
        routines, _ = self.compiled_with("bear", "scavenge", {**still, "starts": {"hunger_above": 0.7}})
        self.assertIn('0.7, null, Set.of("ground", "shallows")), 0F)', routines["carrion"])
        with self.assertRaisesRegex(ValueError, "behaviours.scavenge.move.gait: carcass_within needs a gait"):
            self.compiled_with("bear", "scavenge", still)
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
            self.assertIn(f"\n\t\t\tnull,\n\t\t\t{routines['carrion']});\n}}", text)
            self.assertIn("import brutalvanilla.kit.PredatorFeed;", text)
            ground_plan.write_plan(out, "bear", ground_plan.compile_plan(ROOT, "bear")[0])
            self.assertNotIn("PredatorFeed", out.read_text())     # unchanged without one

    # They hunt for their only food.
    HUNTERS = ("domestic_cat", "eurasian_lynx", "goblin", "grey_wolf", "lion", "ocelot",
               "sabre_toothed_tiger", "tiger")

    def test_a_hunt_stands_in_for_a_missing_feed(self):
        """#450: their hunt is HuntRoutine's, with no feed at the feet; the hunt and its meal are not deferred."""
        for mob in self.HUNTERS:
            with self.subTest(mob=mob):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
                hunt, waits = hunt_plan.compile_hunt(ROOT, mob)
                self.assertEqual(hunt, routines["hunt"])
                self.assertEqual("List.of()", routines["feed"])
                self.assertFalse({"hunt", "eat_kill"} & set(deferred), deferred)
                self.assertIn("giving way at its kill", deferred)
                self.assertEqual(any(d.startswith("carry") for d in waits), deferred.count("carry") == 1)
                self.assertNotIn("carry (carry)", deferred)     # named once

    def test_a_plan_that_feeds_keeps_its_hunt_deferred(self):
        for mob in ("bear", "wild_boar", "spotted_hyena"):
            with self.subTest(mob=mob), patch.object(hunt_plan, "compile_hunt", side_effect=AssertionError("asked")):
                routines, deferred = ground_plan.compile_plan(ROOT, mob)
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
            self.assertIn(f"\n\t\t\tnull,\n\t\t\tnull,\n\t\t\t{routines['hunt']});\n}}", text)     # recovery, carrion
            for name in ("FlightDriver.Gait", "HuntRoutine", "HuntRoutine.*"):
                self.assertIn(f"import brutalvanilla.kit.{name};", text)
            ground_plan.write_plan(out, "bear", ground_plan.compile_plan(ROOT, "bear")[0])
            self.assertNotIn("Hunt", out.read_text())

    def test_a_hunter_whose_threat_responses_run_keeps_its_alerts_recovery(self):
        """The constructor without a recovery takes it from the alert; a hunt's names it."""
        routines, _ = self.compiled_with("eurasian_lynx", "alert", {
            "template": "alert", "starts": {"threat_within": 12}, "ends": {"threat_gone": 5}})
        alert = routines["recovery"].removeprefix("Recovery.of(").removesuffix(")")
        self.assertRegex(alert, r"^new Alert\(.*, 100\)$")
        self.assertTrue(routines["threats"].startswith(f"new Threats({alert}, "), routines["threats"])

    def test_a_wander_out_of_a_zone_it_never_enters_is_idle_and_its_tree_wander_waits(self):
        """Red squirrel: 'not in a tree' always holds on the ground, and scamper (stay_in tree) is deferred by name."""
        routines, deferred = ground_plan.compile_plan(ROOT, "red_squirrel")
        self.assertIn('new Wander("wander", "walk"', routines["wander"])
        self.assertIn("scamper (stay_in tree: the ground routine never goes there)", deferred)
        with self.assertRaisesRegex(ValueError, "behaviours.wander.starts: expected idle"):   # it does walk the ground
            self.compiled_with("red_squirrel", "wander", {"starts": {"all": [{"idle": True}, {"not": {"in_zone": "ground"}}]}})
        with self.assertRaisesRegex(ValueError, "behaviours.wander.stay_in: not supported"):   # its only wander swims
            ground_plan.compile_plan(ROOT, "crocodile")

    def compiled_with(self, mob, behaviour, changes, **more):
        plan = ROOT / "mobs" / mob / "behaviour.toml"
        load = bc.load_toml
        changed = load(plan)
        for name, keys in {behaviour: changes, **more}.items():
            changed["behaviours"].setdefault(name, {}).update(keys)
        with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
            return ground_plan.compile_plan(ROOT, mob)

    def test_unsupported_flee_defers_the_threat_responses_and_names_the_key(self):
        for behaviour, changes, key in [
            ("flee", {"starts": {"any": [{"hurt": 5}, {"group_state": "fleeing"}]}}, "flee.starts.group_state"),
            ("flee", {"starts": {"all": [{"hurt": 5}, {"threat_within": 3}]}}, "flee.starts.all"),
            ("flee", {"into": "water"}, "flee.into"),
            ("warn", {"template": "warn", "display": {"action": "roar"}, "starts": {"threat_within": 8}},
             "warn beside flee"),
            ("panic", {"template": "flee", "move": {"gait": "run"}, "starts": {"hurt": 5}}, "only one flee runs"),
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
        self.assertIn("snort", deferred)
        _, deferred = ground_plan.compile_plan(ROOT, "donkey")
        self.assertIn("bray_at_threat", deferred)

    def test_an_unsupported_threat_condition_defers_the_responses_by_its_key(self):
        for behaviour, changes, key in [
            ("defend", {"bluff": 0.5}, "defend.bluff"),
            ("defend", {"starts": {"all": [{"hurt": 5}]}}, "defend.starts.all"),
            ("defend", {"ends": {"any": [{"beyond": 16}, {"group_beyond": 9}]}}, "defend.ends.group_beyond"),
            ("warn", {"starts": {"hurt": 3}}, "warn.starts.hurt"),
            ("alert", {"starts": {"any": [{"threat_within": 9}, {"signal": "noise"}, {"signal": "alarm"}]}},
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
