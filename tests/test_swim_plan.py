"""The swimmer inputs come from the real plans, by the input agreement on #448."""
import copy
import unittest
from contextlib import contextmanager
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import swim_plan
import water_hunt_plan

TURTLE = ROOT / "mobs/green_sea_turtle/behaviour.toml"


@contextmanager
def changed_plan(path, change):
    plan = copy.deepcopy(bc.load_toml(path))
    change(plan)
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: plan if p == path else load(p)):
        yield


def changed_turtle(change):
    return changed_plan(TURTLE, change)


class SwimPlanTests(unittest.TestCase):
    def test_green_sea_turtle(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "green_sea_turtle")
        self.assertEqual(fields["SWIM"], (
            'new SwimRoutine(Set.of("water"), 32, '
            'new SwimRoutine.Feed(new Action("feed", "graze", new Duration(80, 400)), new GroundFood(List.of('
            'new GroundFood.Diet("seagrass", null))), new GroundFood.Source("seagrass", Set.of("deep", "water")), 0.3), '
            'new SwimRoutine.Rest(new Action("sleep", "sleep", new Duration(1200, 6000)), 0.6, '
            'SwimRoutine.RestRule.TIRED_OR_WINDOW, null, false, new GroundPlan.Recovery(12, 200)), 0.2)'
            '.with(new SwimRoutine.Urged(new Pastime(new Action("nest", "dig", new Duration(600, 1800)), 0, '
            'new GroundPastimes.All(List.of(new GroundPastimes.FormIs(Set.of("main")), '
            'new GroundPastimes.Time(Gate.of(List.of("night"))))), new GroundRestPlace("bank", "ground")), '
            'GroundSeason.of(List.of("summer")), 0.6, 0.17F)).with(new GroundPlan.Young(0.058, null))'
            '.tempting(List.of("minecraft:seagrass")).pausing(new Duration(60, 300))'))
        self.assertEqual(fields["SWIM_WINDOW"], "GroundTime.Gate.is(GroundTime.Phase.NIGHT)")
        self.assertEqual(fields["SWIM_SPEED"], "0.52F")   # its cruise; it flees at its top gait
        self.assertEqual(fields["SWIM_THREATS"], (
            'new SwimThreats.Plan(new GroundPlan.Alert("alert", null, 12, true, false, 200), '
            'new SwimThreats.Flee("flee", 0.17F, 1.7F, 10, 100, 32, new Duration(200, 400), false), 1.0)'))
        self.assertFalse([d for d in deferred if d.startswith(("alert", "flee", "threat"))], deferred)
        self.assertFalse([d for d in deferred if d.startswith("nest")], deferred)
        self.assertFalse([d for d in deferred if d.startswith(("surface", "diving"))], deferred)

    def test_a_hit_wakes_and_keeps_awake_by_the_alert(self):
        for mob, hurry, within in (("grey_seal", "true", 20), ("eurasian_otter", "true", 24), ("platypus", "true", 20),
                                   ("green_sea_turtle", "false", 12), ("walrus", "true", 16)):
            fields, deferred = swim_plan.compile_swim(ROOT, mob)
            self.assertIn(f", {hurry}, new GroundPlan.Recovery({within}, 200)), 0.2", fields["SWIM"], mob)
            self.assertFalse([d for d in deferred if d.startswith(("sleep.wake ", "recovery"))], mob)

    def test_a_plan_without_a_surface_does_not_dive(self):
        with changed_turtle(lambda plan: (plan["behaviours"].pop("surface"), plan["profile"].pop("dive"))):
            fields, deferred = swim_plan.compile_swim(ROOT, "green_sea_turtle")
        self.assertIn("new GroundPlan.Recovery(12, 200))).with(", fields["SWIM"])
        self.assertIn("diving (no surface to say when it comes up to breathe)", deferred)

    def test_threats_in_water(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "eurasian_otter")
        # No gait for the water of its own: it swims on in its wander's. Both send their alarm.
        self.assertEqual(fields["SWIM_THREATS"], (
            'new SwimThreats.Plan(new GroundPlan.Alert("lookout", "lookout", 24, true, true, 200, GroundPlan.Noise.LOOKS, '
            'GroundPlan.AlarmFlight.NOBODY), '
            'new SwimThreats.Flee("flee", 2.6F, 2.6F, 10, 100, 32, new Duration(200, 400), true), 0.4)'))
        self.assertFalse([d for d in deferred if d.startswith("sleep.wake")], deferred)
        fields, _ = swim_plan.compile_swim(ROOT, "platypus")
        self.assertIn('new SwimThreats.Flee("flee", 0.95F, 0.86F, 12, 100, 32, ', fields["SWIM_THREATS"])

    def test_the_seal_flees_with_its_group(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "grey_seal")
        # Its senses' fair sight reaches 32 blocks (style/profile.toml).
        self.assertTrue(fields["SWIM_THREATS"].endswith('new Duration(200, 400), true, "fleeing", 32), 0.4)'),
                        fields["SWIM_THREATS"])
        self.assertFalse([d for d in deferred if d.startswith(("alert", "flee", "threat", "sleep.wake"))], deferred)

    def test_it_warns_and_charges(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "great_white_shark")
        self.assertEqual(fields["SWIM_THREATS"], (
            'new SwimThreats.Plan(null, new SwimThreats.Flee("flee", 0F, 6.9F, 32, 0, 64, new Duration(200, 400), false, null, 0, '
            'ThreatStart.any(ThreatStart.all(ThreatStart.heavier(1100), ThreatStart.within(32)))), 1.0, null, '
            'new GroundPlan.Warn(new Action("warn", "warn", new Duration(40, 120)), 8, '
            'ThreatStart.any(ThreatStart.all(ThreatStart.within(8)))), new GroundPlan.Defend("defend", "attack", 0F, 100, 16, 0, '
            'ThreatStart.any(ThreatStart.all(ThreatStart.stays(80)), ThreatStart.all(ThreatStart.hurt(100)))), 6.9F)'))
        self.assertFalse([d for d in deferred if d.startswith(("warn", "defend", "flee", "threat"))], deferred)
        # On land at its run, in the water at its wander's gait; its display is one for land.
        fields, deferred = swim_plan.compile_swim(ROOT, "walrus")
        self.assertIn('new GroundPlan.Defend("defend", "attack", 1.3F, 100, 12, 0, ThreatStart.any(ThreatStart.all('
                      'ThreatStart.stays(80)), ThreatStart.all(ThreatStart.hurt(100), ThreatStart.withYoung()))), 6.2F)',
                      fields["SWIM_THREATS"])
        self.assertIn("warn.display in the water (plays on land only)", deferred)

    def test_threats_that_wait_are_named(self):
        def into_a_den(plan):
            plan["behaviours"]["flee"]["into"] = "burrow"

        def too_near(plan):
            plan["behaviours"]["flee"]["distance"] = 5

        def by_its_group(plan):
            plan["behaviours"]["flee"]["starts"] = {"group_beyond": 9}

        def by_a_place(plan):
            plan["behaviours"]["flee"]["starts"] = {"place_within": {"place": "bank", "blocks": 9}}

        for change, key in ((into_a_den, "flee.into"), (too_near, "flee.distance"),
                            (by_its_group, "flee.starts.group_beyond"),
                            (by_a_place, "flee.starts.place_within")):
            with changed_turtle(change), patch.object(bc, "check", lambda *_: []):
                fields, deferred = swim_plan.compile_swim(ROOT, "green_sea_turtle")
            self.assertEqual(fields["SWIM_THREATS"], "null")
            self.assertIn(f"threat responses (wait for {key})", deferred)

    def test_an_alert_without_an_end_gives_no_recovery(self):
        def change(plan):
            plan["behaviours"]["alert"]["ends"] = {"threat_within": 5}

        with changed_turtle(change):
            fields, deferred = swim_plan.compile_swim(ROOT, "green_sea_turtle")
        self.assertIn(", false, null), 0.2).with(", fields["SWIM"])
        self.assertIn("recovery after a hit (alert: expected any of threat_within and threat_gone)", deferred)

    def test_rest_rules_and_windows(self):
        def tired_only(plan):
            plan["behaviours"]["sleep"]["starts"] = {"tired_above": 0.5}

        def by_day(plan):
            plan["behaviours"]["sleep"]["starts"] = {"all": [{"tired_above": 0.5}, {"time_is": "day"}]}

        for change, rule, window in ((tired_only, "TIRED_ONLY", "GroundTime.Gate.ANY"),
                                     (by_day, "TIRED_AND_WINDOW", "GroundTime.Gate.is(GroundTime.Phase.DAY)")):
            with changed_turtle(change):
                fields, _ = swim_plan.compile_swim(ROOT, "green_sea_turtle")
            self.assertIn(f"0.5, SwimRoutine.RestRule.{rule}, null", fields["SWIM"])
            self.assertEqual(fields["SWIM_WINDOW"], window)

    def test_explicit_range(self):
        with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(range=12)):
            fields, _ = swim_plan.compile_swim(ROOT, "green_sea_turtle")
        self.assertIn('Set.of("water"), 12, ', fields["SWIM"])

    def test_wander_with_other_starts_is_unsupported(self):
        for starts in ({"all": [{"idle": True}, {"time_is": "night"}]}, {"time_is": "night"}):
            with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(starts=starts)):
                with self.assertRaisesRegex(ValueError, "behaviours.wander.starts: expected idle"):
                    swim_plan.compile_swim(ROOT, "green_sea_turtle")
        with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(starts={"idle": True})):
            swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_rests_at_a_place_on_land(self):
        # Fields as written in each plan: the rest, its place and zone, and profile.moves.ground.walk.
        for mob, rest, walk in (
                ("grey_seal", 'SwimRoutine.RestRule.TIRED_ONLY, new SwimRoutine.Ashore('
                              'new GroundRestPlace("bank", "ground"), ', "0.5F"),
                ("eurasian_otter", 'SwimRoutine.RestRule.TIRED_AND_WINDOW, new SwimRoutine.Ashore('
                                   'new GroundRestPlace("den", "burrow"), ', "0.5F"),
                ("platypus", 'SwimRoutine.RestRule.TIRED_AND_WINDOW, new SwimRoutine.Ashore('
                             'new GroundRestPlace("burrow", "burrow"), ', "0.3F")):
            with self.subTest(mob):
                fields, deferred = swim_plan.compile_swim(ROOT, mob)
                self.assertIn(f"0.6, {rest}{walk}), true, ", fields["SWIM"])
                self.assertEqual(any(d.startswith("sleep.at ") for d in deferred), '"burrow"' in rest)

    def test_what_does_not_run_is_deferred_by_name(self):
        _, deferred = swim_plan.compile_swim(ROOT, "grey_seal")
        self.assertIn("group hunting (each hunts for itself)", deferred)

    def test_feed_kept_to_one_zone(self):
        # The otter swims in the shallows too, but its fishing starts only in_zone water.
        fields, _ = swim_plan.compile_swim(ROOT, "eurasian_otter")
        self.assertIn('new SwimRoutine(Set.of("shallows", "water"), 32, ', fields["SWIM"])
        self.assertIn('new GroundFood.Diet("water_catch", Set.of("water"))', fields["SWIM"])

    def test_feed_with_other_conditions(self):
        for starts in ({"all": [{"hunger_above": 0.3}, {"in_zone": "shallows"}]},
                       {"all": [{"hunger_above": 0.3}, {"time_is": "night"}]},
                       {"any": [{"hunger_above": 0.3}, {"in_zone": "water"}]}):
            with self.subTest(starts), changed_turtle(lambda plan: plan["behaviours"]["feed"].update(starts=starts)):
                with self.assertRaisesRegex(ValueError, r"behaviours\.feed\.starts(\.in_zone)?: "):
                    swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_rest_place_it_cannot_reach(self):
        def in_a_burrow(plan):
            plan["behaviours"]["sleep"]["at"] = "burrow"

        def on_a_bank_without_a_walk(plan):
            plan["behaviours"]["sleep"]["at"] = "bank"
            del plan["profile"]["moves"]["ground"]

        for change, message in ((in_a_burrow, "behaviours.sleep.at: burrow is in burrow, not one of its zones"),
                                (on_a_bank_without_a_walk, "behaviours.sleep.at: .*profile.moves.ground.walk")):
            # The checker has its own word on such plans; this asks the compiler alone.
            with changed_turtle(change), patch.object(bc, "check", lambda *_: []):
                with self.assertRaisesRegex(ValueError, message):
                    swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_walrus_hauls_out_to_sleep(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "walrus")
        self.assertIn('0.6, SwimRoutine.RestRule.TIRED_ONLY, new SwimRoutine.Ashore(GroundRestPlace.ANYWHERE, 0.5F, '
                      'new SwimRoutine.HaulOut("haul_out", "haul_out", 0.5)), true, ', fields["SWIM"])
        self.assertEqual(fields["SWIM_WINDOW"], "GroundTime.Gate.ANY")
        self.assertFalse(any(d.startswith("haul_out") for d in deferred), deferred)

    def test_a_rest_out_of_the_water_needs_a_way_out(self):
        path = ROOT / "mobs/walrus/behaviour.toml"

        def elsewhere(plan):
            plan["behaviours"]["haul_out"]["into"] = "shallows"

        def other_starts(plan):
            plan["behaviours"]["haul_out"]["starts"] = {"after": "swim"}

        def later_than_its_sleep(plan):
            plan["behaviours"]["haul_out"]["starts"]["all"][1]["tired_above"] = 0.8

        for change, key in ((lambda plan: plan["behaviours"].pop("haul_out"), "sleep.starts"),
                            (elsewhere, "sleep.starts"), (other_starts, "haul_out.starts"),
                            (later_than_its_sleep, "haul_out.starts")):
            with changed_plan(path, change), patch.object(bc, "check", lambda *_: []):
                with self.assertRaisesRegex(ValueError, f"walrus/behaviour.toml behaviours.{key}: "):
                    swim_plan.compile_swim(ROOT, "walrus")

    def test_food_outside_its_zones(self):
        with changed_turtle(lambda plan: plan["behaviours"]["wander"].update(stay_in=["shallows"])):
            with self.assertRaisesRegex(ValueError, "behaviours.feed.source: seagrass only in deep, water"):
                swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_a_second_tiredness_for_a_time_of_day_is_refused(self):
        """Only the ground routine plays it (the lion's); here its number would be lost."""
        def change(plan):
            plan["behaviours"]["sleep"]["starts"] = {"any": [{"tired_above": 0.6}, {"all": [{"time_is": "day"},
                                                                                            {"tired_above": 0.3}]}]}

        with changed_plan(ROOT / "mobs/platypus/behaviour.toml", change), \
                self.assertRaisesRegex(ValueError, "behaviours.sleep.starts: expected tired_above"):
            swim_plan.compile_swim(ROOT, "platypus")

    def test_rest_with_other_conditions(self):
        def tide(plan):
            plan["behaviours"]["sleep"]["starts"] = {"all": [{"tired_above": 0.5}, {"time_is": "dusk"}]}

        with changed_turtle(tide):
            with self.assertRaisesRegex(ValueError, "behaviours.sleep.starts"):
                swim_plan.compile_swim(ROOT, "green_sea_turtle")

    def test_a_hunter_without_a_rest_fishes_in_bites(self):
        for mob, speed, air in (("orca", "1.98F", ", 0.2"), ("great_white_shark", "0.9F", ", SwimRoutine.GILLS")):
            fields, deferred = swim_plan.compile_swim(ROOT, mob)
            self.assertIn('new SwimRoutine.Feed(new Action("fish", "attack", new Duration(80, 400)), ', fields["SWIM"])
            within = {"orca": 32, "great_white_shark": 24}[mob]
            self.assertIn(f", 0.3, null, {within}), SwimRoutine.Rest.NONE{air}", fields["SWIM"])
            self.assertEqual((speed, "GroundTime.Gate.ANY"), (fields["SWIM_SPEED"], fields["SWIM_WINDOW"]))
            self.assertIn("resting (no rest in its plan)", deferred)
            # With its hunt it senses prey, so not prey_within runs.
            self.assertEqual(fields["WATER_HUNT"], water_hunt_plan.compile_water_hunt(ROOT, mob)[0])
            self.assertFalse([d for d in deferred if d.startswith(("hunt", "eat_kill (", "fish."))], deferred)

    def test_a_hunt_that_cannot_run_waits_beside_the_feed(self):
        def change(plan):
            plan["behaviours"]["hunt"]["finish"] = {"action": "bask"}

        with changed_plan(ROOT / "mobs/grey_seal/behaviour.toml", change), patch.object(bc, "check", lambda *_: []):
            fields, deferred = swim_plan.compile_swim(ROOT, "grey_seal")
        self.assertNotIn("WATER_HUNT", fields)
        for waits in ("hunt (chase)", "eat_kill (eat_kill)",
                      "the hunt from the water (bask has no hit mark for its strike to land at)"):
            self.assertIn(waits, deferred)

    def test_the_swimming_hunters_hunt_beside_their_feed(self):
        for mob in ("grey_seal", "eurasian_otter", "northern_pike"):
            with self.subTest(mob):
                fields, deferred = swim_plan.compile_swim(ROOT, mob)
                self.assertEqual(fields["WATER_HUNT"], water_hunt_plan.compile_water_hunt(ROOT, mob)[0])
                self.assertFalse([d for d in deferred if d.startswith(("hunt (", "eat_kill (", "carry (carry)"))],
                                 deferred)

    def test_the_otter_wanders_on_land_too(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "eurasian_otter")
        self.assertIn('.strolling(new GroundPlan.Wander("walk_bank", "walk", 0.5F, 16, GroundTime.Gate.ANY, '
                      'new GroundRestPlace("bank", "ground"))).with(new GroundPlan.Young(', fields["SWIM"])
        self.assertFalse([d for d in deferred if d.startswith("walk_bank")], deferred)

    def test_the_pike_waits_strikes_and_only_flees(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "northern_pike")
        self.assertIn('new SwimRoutine.Feed(new Action("fish", "lurk", new Duration(200, 1200)), ', fields["SWIM"])
        self.assertTrue(fields["SWIM"].endswith(
            ', 0.3, "attack"), SwimRoutine.Rest.NONE, SwimRoutine.GILLS).with(new GroundPlan.Young(0.215, null))'
            '.pausing(new Duration(300, 1200))'), fields["SWIM"])
        self.assertFalse([d for d in deferred if d.startswith("diving")], deferred)
        # No alert and no gait on land: it moves off in the water at once.
        self.assertEqual(fields["SWIM_THREATS"], (
            'new SwimThreats.Plan(null, new SwimThreats.Flee("flee", 0F, 3.4F, 6, 100, 12, new Duration(200, 400), false), '
            '1.0)'))
        self.assertFalse([d for d in deferred if d.startswith(("flee", "threat"))], deferred)

    def test_the_orca_loses_interest_after_a_time(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "orca")
        self.assertEqual(fields["SWIM_THREATS"], (
            'new SwimThreats.Plan(new GroundPlan.Alert("spyhop", "spyhop", 16, false, false, 200), '
            'new SwimThreats.Flee("flee", 0F, 7.6F, 0, 100, 64, new Duration(200, 400), false), 1.0, new Duration(100, 300))'))
        self.assertFalse([d for d in deferred if d.startswith("spyhop")], deferred)

    def test_a_cruise_slows_only_what_nothing_hurries(self):
        """It wanders at its cruise, keeps up with others at twice that but never above its top gait, and flees at that."""
        orca = ROOT / "mobs/orca/behaviour.toml"
        for cruise, speed, follow in ((2.3, "1.98F", "3.96F"), (6, "5.17F", "7.6F"), (None, "7.6F", "7.6F")):
            def change(plan):
                plan["profile"].pop("cruise")
                if cruise:
                    plan["profile"]["cruise"] = {"swim": cruise}
            with self.subTest(cruise), changed_plan(orca, change):
                fields, _ = swim_plan.compile_swim(ROOT, "orca")
                self.assertEqual(speed, fields["SWIM_SPEED"])
                self.assertIn(f'"follow_pod", "swim", {follow}, ', fields["SWIM"])
                self.assertIn(f'"follow_parent", "swim", {follow}, ', fields["SWIM"])
                self.assertIn('new SwimThreats.Flee("flee", 0F, 7.6F, ', fields["SWIM_THREATS"])

    def test_groups_and_breath(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "orca")
        self.assertIn(', SwimRoutine.Rest.NONE, 0.2, "surface", new GroundPlan.Follow("follow_pod", "swim", 3.96F, null, 24, 24, 32), ',
                      fields["SWIM"])
        self.assertFalse([d for d in deferred if d.startswith(("follow", "surface"))], deferred)
        # The walrus has no breath clip; it follows its colony below the 16 blocks it sees, on land too.
        fields, deferred = swim_plan.compile_swim(ROOT, "walrus")
        self.assertIn(", 0.2, null, new GroundPlan.Follow(", fields["SWIM"])
        self.assertIn('new GroundPlan.Follow("follow_colony", "walk", 3.44F, null, 12, 12, 16)', fields["SWIM"])
        self.assertEqual(["follow_colony.hurry (it follows in its move gait only)"],
                         [d for d in deferred if d.startswith("follow_colony")])

    def test_calls(self):
        fields, deferred = swim_plan.compile_swim(ROOT, "orca")
        self.assertIn('new SwimCalls.Own(new GroundCalls.Call("tail_slap", "tail_slap", 5, Gate.ANY, '
                      'new GroundCalls.Sends("noise", Set.of(SignalDelivery.Channel.HEARD), 64, ', fields["SWIM"])
        self.assertIn(", Set.of(), null)))", fields["SWIM"])
        self.assertEqual([f"{name}.state (nothing shows a public state yet)" for name in ("breach", "tail_slap")],
                         [d for d in deferred if d.startswith(("breach", "tail_slap"))])
        self.assertIn('.after("female")', fields["SWIM"])
        fields, deferred = swim_plan.compile_swim(ROOT, "walrus")
        self.assertIn('new GroundCalls.Call("bellow", "roar", 0, Gate.ANY, new GroundCalls.Sends("courting", ', fields["SWIM"])
        self.assertIn(', Set.of("main"), "threat")))', fields["SWIM"])
        self.assertIn('.only(new GroundCalls.Only(GroundSeason.of(List.of("winter")), Set.of(), 0.5, 1)), Set.of("main")',
                      fields["SWIM"])
        self.assertFalse([d for d in deferred if d.startswith("bellow")], deferred)

    def test_a_call_by_urge_needs_its_season_and_has_its_own_pace(self):
        rut = {"all": [{"season": "rut"}, {"urge_above": 0.5}]}
        for ways, why in (([{"urge_above": 0.5}, {"signal": "threat"}],
                           "bellow.starts.urge_above (an urge needs its season)"),
                          ([rut, {"now_and_then": 5}], "bellow (starts: an urge has its own pace)")):
            def change(plan):
                plan["behaviours"]["bellow"]["starts"] = {"any": ways}

            with self.subTest(why), changed_plan(ROOT / "mobs/walrus/behaviour.toml", change):
                _, deferred = swim_plan.compile_swim(ROOT, "walrus")
                self.assertIn(why, deferred)

    def test_a_call_drops_no_condition(self):
        def change(plan):
            plan["behaviours"]["tail_slap"]["starts"] = {"all": [{"now_and_then": 5}, {"hunger_below": 0.5}]}

        with changed_plan(ROOT / "mobs/orca/behaviour.toml", change):
            fields, deferred = swim_plan.compile_swim(ROOT, "orca")
        self.assertNotIn("SwimCalls", fields["SWIM"])
        self.assertIn("tail_slap (starts: expected one of now_and_then or a signal, alone or with idle and sex_is)",
                      deferred)

    def test_crossing_water_is_what_it_swims_anyway(self):
        _, deferred = swim_plan.compile_swim(ROOT, "walrus")
        self.assertFalse([d for d in deferred if d.startswith("swim ")], deferred)
        with changed_plan(ROOT / "mobs/walrus/behaviour.toml",
                          lambda plan: plan["behaviours"]["swim"].update(starts={"path_through": "water"})):
            _, deferred = swim_plan.compile_swim(ROOT, "walrus")
        self.assertIn("swim (cross_water)", deferred)

    def test_the_young_have_their_size_and_follow_their_parent(self):
        otter = ROOT / "mobs/eurasian_otter/behaviour.toml"
        for care, follow, waits in (
                ("follow", 'new GroundPlan.Follow("follow_parent", "swim", 1.72F, null, 6, 3, 24)', False),
                ("none", "null", False), ("carried", "null", True)):
            def change(plan):
                young = plan["profile"]["young"]
                young["care"] = care
                if care == "none":
                    young.pop("follows", None)
            with self.subTest(care), changed_plan(otter, change):
                fields, deferred = swim_plan.compile_swim(ROOT, "eurasian_otter")
                self.assertTrue(fields["SWIM"].endswith(
                    f".with(new GroundPlan.Young(0.721, {follow})).pausing(new Duration(40, 160))"), fields["SWIM"])
                self.assertEqual("young.care (carried: riding on its parent waits)" in deferred, waits)

    def test_pastimes(self):
        for mob, java in (
                ("orca", 'new Pastime(new Action("breach", "breach", new Duration(100, 600)), 8, new GroundPastimes.All('
                         'List.of(new GroundPastimes.Idle(), new GroundPastimes.Paced())), GroundRestPlace.ANYWHERE)'),
                ("platypus", 'new Pastime(new Action("chew", "float", new Duration(200, 300)), 0, '
                             'new GroundPastimes.After("feed"), GroundRestPlace.ANYWHERE), '
                             'new Pastime(new Action("dig_burrow", "dig", new Duration(200, 600)), 30, new GroundPastimes.All('
                             'List.of(new GroundPastimes.Idle(), new GroundPastimes.Paced())), '
                             'new GroundRestPlace("bank", "ground"))'),
                ("walrus", 'new Pastime(new Action("scratch", "scratch", new Duration(100, 600)), 0, new GroundPastimes.All('
                           'List.of(new GroundPastimes.Idle(), new GroundPastimes.OnLand())), GroundRestPlace.ANYWHERE)'),
                ("grey_seal", 'new Pastime(new Action("bask", "bask", new Duration(1200, 6000)), 0, new GroundPastimes.All('
                              'List.of(new GroundPastimes.HungerBelow(0.5), new GroundPastimes.Time(Gate.of(List.of("day"))))), '
                              'new GroundRestPlace("bank", "ground"))')):
            with self.subTest(mob):
                fields, _ = swim_plan.compile_swim(ROOT, mob)
                self.assertIn(f", List.of({java})", fields["SWIM"])

    def test_a_pastime_on_land_needs_a_way_ashore(self):
        """Without a rest ashore only an urge takes it there, in its season, to a place on the ground."""
        for starts, at, why in (
                ({"idle": True}, "bank", "at: its rest does not take it ashore"),
                ({"urge_above": 0.6}, "bank", "starts: an urge needs its season"),
                ({"all": [{"season": "nesting"}, {"urge_above": 0.6}, {"now_and_then": 5}]}, "bank",
                 "starts.now_and_then: an urge has its own pace"),
                ({"any": [{"season": "nesting"}, {"urge_above": 0.6}]}, "bank",
                 "starts: season is combined with other tests, so it cannot become a gate"),
                ({"all": [{"season": "nesting"}, {"urge_above": 0.6}]}, None,
                 "at: an urge takes it to a place on the ground only")):
            def change(plan):
                nest = plan["behaviours"]["nest"]
                nest["starts"] = starts
                if at is None:
                    del nest["at"]
            with self.subTest(why), changed_turtle(change):
                fields, deferred = swim_plan.compile_swim(ROOT, "green_sea_turtle")
                self.assertNotIn("Urged", fields["SWIM"])
                self.assertIn(f"nest ({why})", deferred)

    def test_a_feed_steps_on_in_its_wanders_gait_only(self):
        with changed_plan(ROOT / "mobs/great_white_shark/behaviour.toml",
                          lambda plan: plan["behaviours"]["fish"].update(move={"gait": "charge"})):
            with self.assertRaisesRegex(ValueError, "behaviours.fish.move: "):
                swim_plan.compile_swim(ROOT, "great_white_shark")

    def test_the_crocodile_feeds_only_by_its_hunt_from_the_water(self):
        """No feed: SWIM has none, and WATER_HUNT is water_hunt_plan's (#450); the hunt's own deferrals come along."""
        fields, deferred = swim_plan.compile_swim(ROOT, "crocodile")
        self.assertIn('new SwimRoutine(Set.of("water"), 32, null, new SwimRoutine.Rest(', fields["SWIM"])
        self.assertEqual(fields["WATER_HUNT"], water_hunt_plan.compile_water_hunt(ROOT, "crocodile")[0])
        self.assertIn('new SwimRoutine.Ashore(new GroundRestPlace("bank", "ground"), 0.4F)', fields["SWIM"])
        for played in ("hunt", "death_roll", "eat_kill"):
            self.assertFalse(any(d.startswith(f"{played} (") for d in deferred), deferred)
        self.assertFalse([d for d in deferred if d.startswith("eat_kill")], deferred)

    def test_the_crocodile_recovers_from_a_hit_by_its_alert(self):
        """Its alert (#385): within its flee's 8 blocks, 10 threat-free seconds, silent; a hit keeps it up meanwhile."""
        fields, deferred = swim_plan.compile_swim(ROOT, "crocodile")
        self.assertIn("SwimRoutine.RestRule.TIRED_AND_WINDOW, new SwimRoutine.Ashore(new GroundRestPlace(\"bank\", "
                      "\"ground\"), 0.4F), true, new GroundPlan.Recovery(8, 200))", fields["SWIM"])
        self.assertIn('new GroundPlan.Alert("alert", null, 8, false, false, 200)', fields["SWIM_THREATS"])
        self.assertFalse(any(d.startswith("recovery") for d in deferred), deferred)

    def test_a_swimmer_with_a_feed_has_no_water_hunt(self):
        for mob in ("green_sea_turtle", "platypus"):
            with self.subTest(mob):
                self.assertNotIn("WATER_HUNT", swim_plan.compile_swim(ROOT, mob)[0])

    def test_a_swimmer_with_neither_feed_nor_hunt_is_refused(self):
        def change(p):
            p["behaviours"]["hunt"] = False
            p["behaviours"]["death_roll"] = False
            p["behaviours"]["eat_kill"] = False
        with changed_plan(ROOT / "mobs/crocodile/behaviour.toml", change), patch.object(bc, "check", lambda *_: []):
            with self.assertRaisesRegex(ValueError, "crocodile/behaviour.toml behaviours.feed: expected one feed, found 0"):
                swim_plan.compile_swim(ROOT, "crocodile")

    def test_walker_is_not_a_swimmer(self):
        with self.assertRaisesRegex(ValueError, "bison/behaviour.toml behaviours.wander.move.gait"):
            swim_plan.compile_swim(ROOT, "bison")


if __name__ == "__main__":
    unittest.main()
