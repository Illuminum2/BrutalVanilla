"""The behaviour plan checker: the exemplar plans pass, broken plans are caught."""
import shutil
import tempfile
import unittest
from pathlib import Path

from helpers import ROOT

import behaviour_check as bc


def copy_with_plan(mob, plan_text):
    """A throwaway root with style/ and one mob whose behaviour.toml is plan_text."""
    root = Path(tempfile.mkdtemp())
    shutil.copytree(ROOT / "style", root / "style")
    folder = root / "mobs" / mob
    folder.mkdir(parents=True)
    for name in ("mob.toml", f"{mob}.play.json"):
        shutil.copy(ROOT / "mobs" / mob / name, folder / name)
    (folder / "behaviour.toml").write_text(plan_text, encoding="utf-8")
    return root


def errors(problems):
    return [(key, text) for level, _, key, text in problems if level == "error"]


class ExemplarPlans(unittest.TestCase):
    def test_exemplars_have_no_errors(self):
        self.assertEqual(errors(bc.check(ROOT, [])), [])

    def test_web_signals_and_wishes_run(self):
        self.assertIn("| Prey row (kg) |", bc.web(ROOT))
        self.assertIn("| Sender, signal (from) |", bc.signals(ROOT))
        self.assertIn("## ", bc.wishes(ROOT))


class BrokenPlans(unittest.TestCase):
    def setUp(self):
        self.plan = (ROOT / "mobs" / "red_deer" / "behaviour.toml").read_text(encoding="utf-8")
        self.plan = self.plan.split("[[answer]]")[0]    # its wish lives in another plan

    def check(self, text):
        root = copy_with_plan("red_deer", text)
        self.addCleanup(shutil.rmtree, root)
        return errors(bc.check(root, ["red_deer"]))

    def test_copy_passes(self):
        self.assertEqual(self.check(self.plan), [])

    def test_unknown_action_is_caught(self):
        found = self.check(self.plan.replace('watch = { action = "alert" }', 'watch = { action = "stare" }'))
        self.assertIn("behaviours.alert.watch.action", [k for k, _ in found])

    def test_gait_not_allowed_with_action(self):
        found = self.check(self.plan.replace('call = { action = "roar", gait = "walk" }', 'call = { action = "alert", gait = "walk" }'))
        self.assertIn("behaviours.roar.call.gait", [k for k, _ in found])

    def test_unknown_condition_is_caught(self):
        found = self.check(self.plan.replace("{ urge_above = 0.5 }", "{ randy = 0.5 }"))
        self.assertIn("behaviours.roar.starts.all[2].randy", [k for k, _ in found])

    def test_missing_form_is_caught(self):
        start = self.plan.index("[profile.forms.old]")
        found = self.check(self.plan[:start] + self.plan[self.plan.index("[profile.young]"):])
        self.assertIn("profile.forms.old", [k for k, _ in found])

    def test_young_as_a_form_is_caught(self):
        found = self.check(self.plan.replace("[profile.young]", "[profile.forms.young]\n\n[profile.young]"))
        self.assertIn("profile.forms.young", [k for k, _ in found])

    def test_dropping_a_behaviour_removes_its_required_slot(self):
        start = self.plan.index("[behaviours.sleep]")
        end = self.plan.index("[behaviours.roar]")
        text = self.plan[:start] + self.plan[end:]
        self.assertIn("behaviours.sleep.hold", [k for k, _ in self.check(text)])
        text = text.replace('archetype = "herd_grazer"', 'archetype = "herd_grazer"\nbehaviours.sleep = false')
        self.assertEqual(self.check(text), [])

    def test_archetype_slot_left_empty_is_caught(self):
        start = self.plan.index("[behaviours.graze]")
        end = self.plan.index("[behaviours.follow_herd]")
        found = self.check(self.plan[:start] + self.plan[end:])
        self.assertIn("behaviours.graze.feed", [k for k, _ in found])


class Merge(unittest.TestCase):
    def test_false_drops_and_other_template_replaces(self):
        vocab = bc.Vocab(ROOT)
        plan = {"archetype": "herd_grazer", "behaviours": {"wander": False, "flee": {"template": "pastime"}}}
        merged = bc.merged_behaviours(plan, vocab)
        self.assertNotIn("wander", merged)
        self.assertEqual(merged["flee"], {"template": "pastime"})
        self.assertEqual(merged["graze"]["template"], "feed")


if __name__ == "__main__":
    unittest.main()
