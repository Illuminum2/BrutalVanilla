"""The kit's Sentry, compiled from the plans that keep one (#385)."""
import unittest
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import sentry_plan


class SentryPlanTests(unittest.TestCase):
    def test_the_plans_with_a_sentry(self):
        for mob, clip, state in (("alpine_marmot", "lookout", "null"), ("european_rabbit", "lookout", "null"),
                                 ("plains_zebra", "alert", '"feeding"')):
            with self.subTest(mob=mob):
                self.assertEqual(f'new Sentry(new Action("lookout", "{clip}", new Duration(100, 800)), 2, {state})',
                                 sentry_plan.compile_sentry(ROOT, mob))
        self.assertIsNone(sentry_plan.compile_sentry(ROOT, "cattle"))

    def test_what_it_cannot_run_names_the_key(self):
        merged = bc.merged_behaviours
        for change, text in (({"starts": {"now_and_then": 2}}, "starts: expected now_and_then and none_running"),
                             ({"starts": {"all": [{"now_and_then": 2}, {"none_running": "graze"}]}},
                              "starts.none_running: only the sentry itself"),
                             ({"sends": "alarm"}, "sends: not supported by a sentry")):
            with self.subTest(text=text), \
                    patch.object(bc, "check", lambda *_: []), \
                    patch.object(bc, "merged_behaviours", lambda p, v: {
                        n: b | change if b.get("template") == "sentry" else b for n, b in merged(p, v).items()}), \
                    self.assertRaisesRegex(ValueError, f"alpine_marmot/behaviour.toml behaviours.lookout.{text}"):
                sentry_plan.compile_sentry(ROOT, "alpine_marmot")


if __name__ == "__main__":
    unittest.main()
