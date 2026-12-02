"""Variants: checked like the main model, made after it, shipped with it (docs/layout.md, Variants)."""
import json
import tempfile
import unittest
from pathlib import Path

from helpers import BearCopy, element

from brutalvanilla import build, check, review, workflow

VARIANT = "bear_shaggy.bbmodel"


class VariantBear(unittest.TestCase):
    """A clean bear at stage animated with a variant 'shaggy': the main model with its texture renamed."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.bear.edit_card("[animations]", '[variants]\nshaggy = "Long fur tufts on the shoulders"\n\n[animations]')
        self.edit_variant(lambda data: None)

    def edit_variant(self, change):
        data = json.loads((self.bear.folder / "bear.bbmodel").read_text(encoding="utf-8"))
        data["textures"][0]["name"] = "bear_shaggy"
        change(data)
        (self.bear.folder / VARIANT).write_text(json.dumps(data), encoding="utf-8")

    def problems(self, warnings=None):
        return [line for line in check.check_mob(self.bear.root, "bear", warnings) if VARIANT in line]


class Check(VariantBear):
    def test_clean_variant(self):
        warnings = []
        self.assertEqual(self.problems(warnings), [])
        self.assertEqual([w for w in warnings if VARIANT in w], [])

    def test_variant_files_are_checked_by_the_model_rules(self):
        self.edit_variant(lambda data: element(data, "chest").update({"box_uv": False}))
        self.assertEqual(len(self.problems()), 1)
        self.assertIn("cube 'chest' uses per-face UV", self.problems()[0])

    def test_texture_named_after_the_variant(self):
        self.edit_variant(lambda data: data["textures"][0].update({"name": "bear"}))
        self.assertIn("no texture named 'bear_shaggy'", " ".join(self.problems()))

    def test_same_animations_as_the_main_model(self):
        def drop_rear(data):
            data["animations"] = [a for a in data["animations"] if not a["name"].endswith(".rear")]
        self.edit_variant(drop_rear)
        self.assertEqual(len(self.problems()), 1)
        self.assertIn("the main model's animation 'animation.bear.rear' is missing", self.problems()[0])

    def test_a_changed_rig_part_is_a_warning(self):
        def taller_chest(data):
            chest = element(data, "chest")
            chest["to"][1] += 1
        self.edit_variant(taller_chest)
        warnings = []
        self.assertEqual(self.problems(warnings), [])
        warnings = [w for w in warnings if VARIANT in w]
        self.assertEqual(len(warnings), 1)
        self.assertIn("the rig's part 'body' has other boxes", warnings[0])

    def test_a_variant_not_built_yet_is_not_a_problem(self):
        (self.bear.folder / VARIANT).unlink()
        self.assertEqual(self.problems(), [])


class Build(unittest.TestCase):
    def test_build_without_the_parameter(self):
        with tempfile.TemporaryDirectory() as d:
            script = Path(d) / "build.py"
            script.write_text("def build():\n    return None\n", encoding="utf-8")
            with self.assertRaisesRegex(build.BuildError, "takes no parameter variant"):
                build.run_script(script, variant="shaggy")


class ShipAndPage(VariantBear):
    def setUp(self):
        super().setUp()
        self.app = review.App(self.bear.root, "bear")

    def event(self, kind):
        self.bear.listen()
        return self.app.handle("POST", "/api/events", {}, json.dumps({"kind": kind}).encode())

    def test_info_lists_the_variants(self):
        info = json.loads(self.app.handle("GET", "/api/info", {}).body)
        self.assertEqual(info["variants"], [{"name": "shaggy", "file": VARIANT, "built": True}])

    def test_ship_after_the_animated_approval_and_the_variants(self):
        reply = self.event("ship")
        self.assertEqual(reply.status, 400)
        self.assertIn("approve the animated stage first", json.loads(reply.body)["error"])
        self.assertEqual(self.event("stage_ok").status, 201)
        (self.bear.folder / VARIANT).unlink()
        self.assertIn("shaggy are not built", json.loads(self.event("ship").body)["error"])
        self.edit_variant(lambda data: None)
        self.assertEqual(self.event("ship").status, 201)
        self.bear.write_feedback()
        self.assertEqual(workflow.ship_refusals(self.bear.root, "bear"), [])

    def test_ship_refused_while_a_variant_is_missing(self):
        self.event("stage_ok")
        self.event("ship")
        self.bear.write_feedback()
        (self.bear.folder / VARIANT).unlink()
        refusals = workflow.ship_refusals(self.bear.root, "bear")
        self.assertEqual(len(refusals), 1)
        self.assertIn("the variant 'shaggy' in the card is not built", refusals[0])

    def test_a_note_says_its_variant(self):
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps(
            {"text": "more tufts", "model": VARIANT, "camera": {"yaw": 0, "pitch": 0}}).encode())
        lines = review.note_text(json.loads(reply.body), "bear")
        self.assertIn(f"    on the variant 'shaggy' ({VARIANT}): change that variant, not the main model", lines)


if __name__ == "__main__":
    unittest.main()
