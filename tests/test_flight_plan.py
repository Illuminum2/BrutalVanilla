"""The flight compiler reads the soaring plans through the plan checker, like the ground one (#473)."""
import re
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import flight_plan


def compile_changed(mob, change):
    """Compile a plan after change(behaviours) edits its loaded TOML."""
    plan = ROOT / f"mobs/{mob}/behaviour.toml"
    changed = bc.load_toml(plan)
    change(changed["behaviours"])
    load = bc.load_toml
    with patch.object(bc, "load_toml", lambda p: changed if p == plan else load(p)):
        return flight_plan.compile_plan(ROOT, mob)


class FlightPlanTests(unittest.TestCase):
    def test_griffon_vulture(self):
        parts, deferred = flight_plan.compile_plan(ROOT, "griffon_vulture")
        self.assertEqual(parts, {
            "routine": 'new FlightRoutine(new Soar("soar", 60, new Duration(1200, 6000), 0.3), '
                       'new Feed(new Action("feed", "eat_ground", new Duration(80, 400)), 0.3, 96, Set.of("ground"), '
                       'new FoodSignal.Comes(new GroundCalls.Sends("food", Set.of(SignalDelivery.Channel.SEEN), 16, '
                       'Map.of(SignalDelivery.Relation.EATS_IT, "come_if_heavier")), Map.of())), '
                       'new FlyTo("fly_to_ledge", "ledge", 0.5), '
                       'new Rest(new Action("sleep", "sleep", new Duration(1200, 6000)), 0.6, true, false, '
                       'new GroundPlan.Recovery(10, 200)), '
                       'new Watch("watch", 64, new Duration(1800, 6000)))',
            "times": 'new Times(Gate.of(List.of("day")), Gate.of(List.of("night")), Gate.of(List.of("dusk")))',
            "soar": 'new Gait("glide", 11.0F)',
            "fly": 'new Gait("fly", 8.5F)',
            "walk": "0.43F",
            "home": "ledge",
            "threats": 'new FlightThreats.Plan(8.0, 70, new FlightThreats.Flee("flee", 8.5F, 10, true, 100, 30, 100, '
                       'new Duration(200, 400), true), new GroundPlan.Alert("alert", null, 10, false, false, 200), '
                       'new FlightThreats.Guard(new Action("guard_carcass", "warn", new Duration(40, 120)), 8, true, 4.0))',
            "pastime": 'new PerchPastime.Plan(new Action("bask", "bask", new Duration(100, 600)), '
                       'Gate.of(List.of("dawn", "day")))',
            "stoop": "null",
            "squabble": 'new Squabble.Plan("squabble", 4, 0.4, "warn", "walk", 3)',
            "young": 'new GroundPlan.Young(0.956, new GroundPlan.Follow("follow_parent", "glide", 11.0F, null, 6, 3, 96), GroundPlan.Young.Stand.AS_GROWN)',
        })
        self.assertFalse(any(d.startswith("young.care") for d in deferred), deferred)
        self.assertEqual(["squabble.state (nothing shows a public state yet)",
                          "interaction[0].state (nothing shows a public state yet)"],
                         [d for d in deferred if d.startswith(("squabble", "interaction"))])
        for name in ("feed.starts.signal", "feed.sends", "guard_carcass.sends"):
            self.assertFalse(any(d.startswith(name) for d in deferred), deferred)

    def test_a_signal_other_than_food_and_threat_is_deferred_by_name(self):
        def other(behaviours):
            behaviours["feed"]["sends"] = "alarm"
            behaviours["feed"]["starts"] = {"all": [{"hunger_above": 0.3},
                                                    {"any": [{"carcass_within": 96}, {"signal": "alarm"}]}]}
            behaviours["guard_carcass"]["sends"] = "alarm"
        _, deferred = compile_changed("griffon_vulture", other)
        for name in ("feed.starts.signal", "feed.sends", "guard_carcass.sends"):
            self.assertTrue(any(d.startswith(name) for d in deferred), name)

    def test_golden_eagle_flies_to_its_perch_now_and_then_and_hunts(self):
        parts, deferred = flight_plan.compile_plan(ROOT, "golden_eagle")
        # No soar time in the plan: the template's 30 to 120 s.
        self.assertIn('new Soar("soar", 50, new Duration(600, 2400), 0.3)', parts["routine"])
        # any [tired_above 0.5, now_and_then 5]: the driver draws the 5 minutes itself, with no time of day.
        self.assertIn('new FlyTo("fly_to_perch", "ledge", 0.5, 5)', parts["routine"])
        self.assertTrue(parts["times"].endswith("Gate.ANY.not())"))
        self.assertIn('new Gait("glide", 10.0F)', parts["soar"])
        self.assertFalse(any(d.startswith("fly_to_perch") for d in deferred), deferred)
        self.assertTrue(parts["stoop"].startswith('new StoopDriver.Plan(new HuntRoutine(new Hunt("hunt", '))
        self.assertIn('new FlightThreats.Guard(new Action("guard_kill", "mantle", new Duration(40, 120)), 10, false, null)',
                      parts["threats"])
        for name in ("hunt", "eat_kill", "guard_kill"):
            self.assertFalse(any(d.split(".")[0].split(" ")[0] == name for d in deferred), deferred)

    def test_a_guard_it_cannot_run_is_deferred_by_name(self):
        def warned(behaviours):
            behaviours["guard_kill"]["starts"] = {"threat_within": 10}
        parts, deferred = compile_changed("golden_eagle", warned)
        self.assertNotIn("Guard", parts["threats"])
        self.assertTrue(any(d.startswith("guard_kill (starts: ") for d in deferred), deferred)
        self.assertNotIn("guard_kill", deferred)

    def test_a_raptor_recovers_from_a_hit_by_its_alert(self):
        for mob, within in (("griffon_vulture", 10), ("golden_eagle", 16)):
            with self.subTest(mob):
                parts, deferred = flight_plan.compile_plan(ROOT, mob)
                self.assertIn(f'0.6, true, false, new GroundPlan.Recovery({within}, 200)), new Watch(', parts["routine"])
                self.assertFalse(any(d.startswith("recovery") for d in deferred), deferred)

    def test_without_an_alert_recovery_is_deferred_by_name(self):
        with patch.object(bc, "check", lambda *_: []):
            parts, deferred = compile_changed("griffon_vulture", lambda behaviours: behaviours.pop("alert"))
        self.assertIn('0.6, true, false, null), new Watch(', parts["routine"])
        self.assertIn("recovery after a hit (expected one alert, found 0)", deferred)

    def test_a_hit_wakes_it_and_recovery_follows_an_alert(self):
        def alerted(behaviours):
            behaviours["sleep"]["wake"] = "hurry"
            behaviours["alert"] = {"template": "alert", "starts": {"threat_within": 9}, "ends": {"threat_gone": 4}}
        with patch.object(bc, "check", lambda *_: []):
            parts, deferred = compile_changed("griffon_vulture", alerted)
        self.assertIn('0.6, true, true, new GroundPlan.Recovery(9, 80)), new Watch(', parts["routine"])
        self.assertNotIn("alert", deferred)
        self.assertFalse(any(d.startswith("recovery") for d in deferred), deferred)
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "GriffonVultureFlight.java"
            flight_plan.write_plan(out, "griffon_vulture", parts)
            self.assertIn("import brutalvanilla.kit.GroundPlan;\n", out.read_text(encoding="utf-8"))

    def test_the_eagle_preens_on_its_perch_at_any_idle_time(self):
        parts, _ = flight_plan.compile_plan(ROOT, "golden_eagle")
        self.assertEqual('new PerchPastime.Plan(new Action("preen", "preen", new Duration(100, 600)), Gate.ANY)',
                         parts["pastime"])

    def test_an_alert_and_the_flee_it_cannot_run(self):
        def alerted(behaviours):
            behaviours["alert"] = {"template": "alert", "starts": {"threat_within": 16}, "ends": {"threat_gone": 10}}
        with patch.object(bc, "check", lambda *_: []):
            parts, deferred = compile_changed("golden_eagle", alerted)
            self.assertIn('new GroundPlan.Alert("alert", null, 16, false, false, 200), ', parts["threats"])
            self.assertFalse(any(d.startswith(("alert", "flee")) for d in deferred), deferred)
            parts, deferred = compile_changed("golden_eagle", lambda b: b["flee"].update(to="ledge"))
        self.assertEqual("null", parts["threats"])
        self.assertIn("threat responses (flee.to: not supported in the air)", deferred)

    def test_now_and_then_needs_positive_minutes(self):
        def never(behaviours):
            behaviours["fly_to_perch"]["starts"] = {"any": [{"tired_above": 0.5}, {"now_and_then": 0}]}
        with self.assertRaisesRegex(ValueError, "fly_to_perch.starts.now_and_then"):
            compile_changed("golden_eagle", never)

    def test_gull_has_no_place_to_fly_to(self):
        with self.assertRaisesRegex(ValueError, "behaviours.fly_about.to"):
            flight_plan.compile_plan(ROOT, "european_herring_gull")

    def test_ground_plan_is_no_flight_plan(self):
        with self.assertRaisesRegex(ValueError, "bison/behaviour.toml: no soar"):
            flight_plan.compile_plan(ROOT, "bison")

    def test_travel_to_the_ledge_is_not_starting_there(self):
        # It must fly to where it sleeps: a rest elsewhere, or no flight there, never runs.
        with self.assertRaisesRegex(ValueError, "behaviours.sleep.at"):
            compile_changed("griffon_vulture", lambda b: b["fly_to_ledge"].update(to="roost"))
        with self.assertRaisesRegex(ValueError, "behaviours.fly_to: expected one fly_to, not 0"):
            compile_changed("griffon_vulture", lambda b: b.pop("fly_to_ledge"))

    def test_rejected_combinations(self):
        cases = {
            "soar.starts": lambda b: b.update(soar={**b["soar"], "starts": {"time_is": "day"}}),
            "feed.source": lambda b: b["feed"].update(source="insects"),
            "fly_to_ledge.leave.action": lambda b: b["fly_to_ledge"].update(leave={"action": "land"}),
            "sleep.starts": lambda b: b.update(sleep={**b.get("sleep", {}), "lie": {"action": "sleep"}, "at": "ledge",
                                                     "starts": {"all": [{"tired_above": 0.6}, {"time_is": "night"}]}}),
            "fly_to_ledge.starts": lambda b: b["fly_to_ledge"].update(starts={"any": [{"tired_above": 0.5},
                                                                                     {"hurt": 5}]}),
            "soar.move.gait": lambda b: b.update(soar={**b["soar"], "move": {"gait": "walk"}}),
        }
        for field, change in cases.items():
            with self.subTest(field), self.assertRaisesRegex(ValueError, f"behaviours.{field}"):
                compile_changed("griffon_vulture", change)

    def test_writes_the_plan_class_the_lab_registers(self):
        """The shared generator (#385) writes one class a soaring plan, with every name its expressions use imported."""
        for mob, name in (("griffon_vulture", "GriffonVultureFlight"), ("golden_eagle", "GoldenEagleFlight")):
            parts, _ = flight_plan.compile_plan(ROOT, mob)
            with self.subTest(mob), tempfile.TemporaryDirectory() as tmp:
                out = Path(tmp) / "gen" / f"{name}.java"
                flight_plan.write_plan(out, mob, parts)
                text = out.read_text(encoding="utf-8")
                self.assertIn(f"from mobs/{mob}/behaviour.toml", text.splitlines()[0])
                self.assertIn("package brutalvanilla.lab.gen;", text)
                self.assertIn(f"public final class {name} {{", text)
                args = ",\n\t\t\t".join(parts[k] for k in flight_plan.PARTS)
                self.assertIn(f"public static final FlightDriver.Plan PLAN = new FlightDriver.Plan(\n\t\t\t{args});", text)
                imported = set(re.findall(r"^import [\w.]+\.(\w+);$", text, re.M))
                body = text.split("public final class", 1)[1]
                used = set(re.findall(r"\bnew (\w+)\(", body)) | set(re.findall(r"(?<![\w.])([A-Z]\w*)\.", body))
                self.assertEqual(set(), used - imported, "used but not imported")
                self.assertEqual(set(), imported - used, "imported but not used")

    def test_the_home_is_where_its_fly_to_goes(self):
        # The lab stands the bird at this place's mark; the record reads it from the routine, so they cannot differ.
        parts, _ = flight_plan.compile_plan(ROOT, "griffon_vulture")
        with self.assertRaisesRegex(ValueError, "home roost, but fly_to goes to ledge"):
            flight_plan.write_plan(Path("unused.java"), "griffon_vulture", {**parts, "home": "roost"})


if __name__ == "__main__":
    unittest.main()
