"""Forms, coats and the old variants: checked like the main model, made after it, shipped with it
(docs/mobs/layout.md#forms-and-coats)."""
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
        self.assertIn("shaggy not built", json.loads(self.event("ship").body)["error"])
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
        self.assertIn(f"    on the form 'shaggy' ({VARIANT}): change that, not the main model", lines)


FORM = "bear_female.bbmodel"


def add_texture(data, name):
    """A copy of the model's first texture under another name."""
    data["textures"].append({**data["textures"][0], "name": name, "uuid": f"uuid-{name}"})


class FormsAndCoats(unittest.TestCase):
    """A clean bear at stage animated with the form 'female' and the coat 'dark'."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.bear.edit_card("[animations]", '[forms]\nfemale = "Smaller, a slimmer head"\n\n'
                                            '[coats]\ndark = "Near-black brown; deep forests"\n\n[animations]')
        self.write_form(lambda data: None)

    def write_form(self, change):
        data = json.loads((self.bear.folder / "bear.bbmodel").read_text(encoding="utf-8"))
        data["textures"][0]["name"] = "bear_female"
        data["textures"][1]["name"] = "bear_female_blink"
        change(data)
        (self.bear.folder / FORM).write_text(json.dumps(data), encoding="utf-8")

    def add_coats(self, main=True, form=True, blink=True):
        if main:
            self.bear.edit_model(lambda data: [add_texture(data, n) for n in ["bear_dark"] + ["bear_dark_blink"] * blink])
        if form:
            self.write_form(lambda data: [add_texture(data, n) for n in ["bear_female_dark"] + ["bear_female_dark_blink"] * blink])

    def problems(self, warnings=None):
        return check.check_mob(self.bear.root, "bear", warnings)


class CheckFormsAndCoats(FormsAndCoats):
    def test_clean(self):
        self.add_coats()
        warnings = []
        self.assertEqual(self.problems(warnings), [])
        self.assertEqual([w for w in warnings if "forms" in w or "coat" in w or FORM in w], [])

    def test_a_form_may_change_the_rig_parts(self):
        self.write_form(lambda data: element(data, "chest")["to"].__setitem__(1, element(data, "chest")["to"][1] + 1))
        warnings = []
        self.assertEqual([p for p in self.problems(warnings) if FORM in p], [])
        self.assertEqual([w for w in warnings if FORM in w], [])

    def test_a_form_is_checked_like_the_main_model(self):
        self.write_form(lambda data: element(data, "chest").update({"box_uv": False}))
        self.assertIn("cube 'chest' uses per-face UV", " ".join(p for p in self.problems() if FORM in p))

    def test_coats_not_made_yet_are_not_a_problem(self):
        self.assertEqual(self.problems(), [])

    def test_every_model_has_every_coat(self):
        self.add_coats(form=False)
        problems = self.problems()
        self.assertEqual(len(problems), 1)
        self.assertIn(f"{FORM}: no texture 'bear_female_dark' of the coat 'dark'", problems[0])

    def test_a_coat_has_its_blink(self):
        self.add_coats(blink=False)
        self.assertIn("no texture 'bear_dark_blink' beside 'bear_blink'", " ".join(self.problems()))

    def test_a_coat_group_of_no_coat(self):
        self.bear.edit_model(lambda data: next(g for g in data["groups"] if g["name"] == "ear_left").update(
            {"name": "coat_pale_ear"}))
        self.assertIn("group 'coat_pale_ear' belongs to no coat of the card", " ".join(self.problems()))

    def test_names_from_the_vocabulary(self):
        self.bear.edit_card('female = "Smaller', 'hind = "Smaller')
        (self.bear.folder / FORM).rename(self.bear.folder / "bear_hind.bbmodel")
        warnings = []
        self.problems(warnings)
        self.assertIn("[forms] 'hind' is called 'female' in the vocabulary", " ".join(warnings))
        self.bear.edit_card('dark = "Near-black', 'female = "Near-black')
        self.assertIn("[coats] 'female' is one of the forms in the vocabulary", " ".join(self.problems()))
        self.bear.edit_card('female = "Near-black', 'tartan = "Near-black')
        self.assertIn("[coats] 'tartan' is not in the variant vocabulary", " ".join(self.problems()))
        self.bear.edit_card('hind = "Smaller', 'giant = "Smaller')
        self.assertIn("[forms] 'giant' is not a form of the vocabulary", " ".join(self.problems()))

    def test_old_variants_say_where_they_go(self):
        self.bear.edit_card("[animations]", '[variants]\ncow = "No antlers"\nautumn_fat = "Fat"\ncalf = "Small"\nmuddy = "Mud"\n'
                                            'woolly = "Shaggy"\n\n[animations]')
        warnings = []
        self.problems(warnings)
        text = " ".join(warnings)
        self.assertIn("'cow' is split into [forms] and [coats] now", text)
        self.assertIn("make it the form 'female'", text)
        self.assertIn("make it the coat 'autumn'", text)
        self.assertIn("make it the form 'young'", text)
        self.assertIn("'muddy' is split", text)
        self.assertIn("it is not made for now", text)
        self.assertIn("or an ecotype, a mob of its own with ecotype_of", text)

    def test_ecotype_of(self):
        self.bear.edit_card('rig = "quadruped"', 'rig = "quadruped"\necotype_of = "bear"')
        self.assertIn("ecotype_of names the mob itself", " ".join(self.problems()))
        self.bear.edit_card('ecotype_of = "bear"', 'ecotype_of = "cave_bear"')
        warnings = []
        self.assertEqual(self.problems(warnings), [])
        self.assertIn("ecotype_of names 'cave_bear', which is not in mobs/", " ".join(warnings))


class LooksOnThePage(FormsAndCoats):
    def setUp(self):
        super().setUp()
        self.add_coats()
        self.app = review.App(self.bear.root, "bear")

    def test_info_lists_forms_coats_and_looks(self):
        info = json.loads(self.app.handle("GET", "/api/info", {}).body)
        self.assertEqual(info["models"], ["bear.bbmodel", "bear.bbmodel:dark", FORM, f"{FORM}:dark"])
        self.assertEqual([v["name"] for v in info["variants"]], ["dark", "female", "female, dark"])
        self.assertTrue(all(v["built"] for v in info["variants"]))
        self.assertEqual(info["forms"], [{"name": "female", "file": FORM}])
        self.assertEqual(info["coats"], ["dark"])

    def test_a_coat_shows_its_texture_and_its_parts_only(self):
        self.bear.edit_model(lambda data: next(g for g in data["groups"] if g["name"] == "ear_left").update(
            {"name": "coat_dark_ear"}))
        plain = self.app.model("bear.bbmodel")
        dark = self.app.model("bear.bbmodel:dark")
        self.assertNotIn("coat_dark_ear", [g.name for g in plain.groups()])
        self.assertIn("coat_dark_ear", [g.name for g in dark.groups()])
        self.assertLess(len(plain.cubes), len(dark.cubes))
        self.assertEqual([t.name for t in dark.textures], ["bear_dark", "bear_dark_blink"])

    def test_ship_waits_for_every_look(self):
        self.bear.listen()
        post = lambda kind: self.app.handle("POST", "/api/events", {}, json.dumps({"kind": kind}).encode())
        self.assertEqual(post("stage_ok").status, 201)
        self.write_form(lambda data: None)                    # the form without its coat
        self.assertIn("female, dark not built", json.loads(post("ship").body)["error"])
        self.add_coats(main=False)
        self.assertEqual(post("ship").status, 201)

    def test_ship_refused_while_a_coat_is_missing(self):
        self.bear.listen()
        self.app.handle("POST", "/api/events", {}, json.dumps({"kind": "stage_ok"}).encode())
        self.app.handle("POST", "/api/events", {}, json.dumps({"kind": "ship"}).encode())
        self.bear.write_feedback()
        self.assertEqual(workflow.ship_refusals(self.bear.root, "bear"), [])
        self.write_form(lambda data: None)
        refusals = " ".join(workflow.ship_refusals(self.bear.root, "bear"))
        self.assertIn(f"{FORM} has no texture of the coat 'dark'", refusals)

    def test_a_note_on_a_coat(self):
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps(
            {"text": "darker legs", "model": f"{FORM}:dark", "camera": {"yaw": 0, "pitch": 0}}).encode())
        self.assertEqual(reply.status, 201, reply.body)
        lines = review.note_text(json.loads(reply.body), "bear")
        self.assertIn(f"    on the coat 'dark' of the form 'female' ({FORM}): change that, not the main model", lines)


class BuildAForm(unittest.TestCase):
    def test_build_without_the_form_parameter(self):
        with tempfile.TemporaryDirectory() as d:
            script = Path(d) / "build.py"
            script.write_text("def build():\n    return None\n", encoding="utf-8")
            with self.assertRaisesRegex(build.BuildError, "takes no parameter form"):
                build.run_script(script, form="female")


if __name__ == "__main__":
    unittest.main()
