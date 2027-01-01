"""The lab's generated renderers name only textures that exist and sleep in the plan's own action, and each plan
runs on the driver that takes it."""
import io
import json
import re
import shutil
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from helpers import ROOT

import bb2java
import behaviour_check as bc
import hunt_plan
import lab_species
import swim_plan
import water_hunt_plan


class LabSpeciesTests(unittest.TestCase):
    def generate(self, blink=True, sleep="sleep"):
        """Generates from a copy with the bison and the donkey; returns the donkey's renderer call and the textures."""
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        root = Path(folder.name)
        shutil.copytree(ROOT / "style", root / "style")
        for mob in ("bison", "donkey"):
            shutil.copytree(ROOT / "mobs" / mob, root / "mobs" / mob, ignore=shutil.ignore_patterns("preview", "refs"))
        donkey = root / "mobs/donkey"
        if not blink:
            model = donkey / "donkey.bbmodel"
            data = json.loads(model.read_text(encoding="utf-8"))
            data["textures"] = [t for t in data["textures"] if t["name"] != "donkey_blink"]
            model.write_text(json.dumps(data), encoding="utf-8")
        if sleep != "sleep":
            plan = donkey / "behaviour.toml"
            text = plan.read_text(encoding="utf-8")
            self.assertIn('lie = { action = "sleep" }', text)
            plan.write_text(text.replace('lie = { action = "sleep" }', f'lie = {{ action = "{sleep}" }}'), encoding="utf-8")
        out = root / "out"
        with patch.object(bc, "ROOT", root):
            lab_species.generate(out)
        renderers = (out / "client/brutalvanilla/lab/client/SpeciesRenderers.java").read_text(encoding="utf-8")
        call = renderers[renderers.index("Species.DONKEY"):].split(";")[0]
        self.models = (out / "client/brutalvanilla/lab/client/gen/FormModels.java").read_text(encoding="utf-8")
        self.classes = {p.name: p.read_text(encoding="utf-8") for p in out.rglob("Bison*.java")}
        plan = (out / "main/brutalvanilla/lab/gen/DonkeyPlan.java").read_text(encoding="utf-8")
        self.prey = (out / "main/brutalvanilla/lab/gen/PreyProfiles.java").read_text(encoding="utf-8")
        self.childhoods = (out / "main/brutalvanilla/lab/gen/Childhoods.java").read_text(encoding="utf-8")
        return call, plan, {p.name for p in out.rglob("*.png")}

    def test_a_pair_is_extracted_and_named(self):
        _, _, textures = self.generate()
        self.assertIn('FormModel.of(id("donkey"), "main", "donkey", true, ', self.models)
        self.assertLessEqual({"donkey.png", "donkey_blink.png"}, textures)

    def test_a_missing_pair_is_not_named(self):
        _, _, textures = self.generate(blink=False)
        self.assertIn('FormModel.of(id("donkey"), "main", "donkey", false, ', self.models)
        self.assertIn("donkey.png", textures)
        self.assertNotIn("donkey_blink.png", textures)

    def test_a_form_is_drawn_with_its_own_model_textures_and_differing_clips(self):
        """The bison: its bull is main, its cow and calf move some parts about other points, its old bull does not."""
        _, _, textures = self.generate()
        self.assertLessEqual({f"bison_{form}{blink}.png" for form in ("female", "old", "young") for blink in ("", "_blink")},
                             textures)
        self.assertIn('FormModel.of(id("bison"), "female", "bison_female", true, BisonFemaleModel::createBodyLayer, BisonFemaleModel.DRAW_ORDER, '
                      'FormModel.clips(BisonAnimations.BY_NAME, BisonFemaleAnimations.BY_NAME), 1.0F, ', self.models)
        self.assertIn("BisonOldModel::createBodyLayer, BisonOldModel.DRAW_ORDER, BisonAnimations.BY_NAME, 1.0F, ", self.models)
        self.assertNotIn("BisonOldAnimations.java", self.classes)
        self.assertLess(self.classes["BisonFemaleAnimations.java"].count("withLength"),
                        self.classes["BisonAnimations.java"].count("withLength"))

    def test_a_young_model_is_drawn_at_the_main_ones_bulk(self):
        """The kit's scale by mass is then the only one that makes it small."""
        self.generate()
        scale = float(re.search(r"BisonYoungAnimations.BY_NAME\), ([\d.]+)F", self.models)[1])
        main, young = (lab_species.bulk(bb2java.load(ROOT / f"mobs/bison/{name}.bbmodel", None, bb2java.Log(quiet=True), False))
                       for name in ("bison", "bison_young"))
        self.assertAlmostEqual(main, young * scale ** 3, delta=main / 1000)

    def test_a_young_one_without_a_model_is_drawn_as_the_form_it_follows(self):
        """The red deer's calf as a hind, not as a stag."""
        with tempfile.TemporaryDirectory() as folder:
            forms = lab_species.write_forms("red_deer", "Plan", "RedDeer", True, ["female", "young"], "female", Path(folder),
                                            Path(folder), "example")
            self.assertIn('"red_deer_female", true, RedDeerFemaleModel::', forms["young"])
            self.assertNotIn("young", lab_species.write_forms("red_deer", "Plan", "RedDeer", True, ["young"], "main", Path(folder),
                                                              Path(folder), "example"))

    def test_prey_is_judged_by_its_form(self):
        self.generate()
        prey = self.prey
        self.assertIn('Map.entry("bison", new Profile("bison", "bold_grazer", 600, ', prey)
        for form, mass in (("female", 400), ("old", 700), ("young", 90)):
            self.assertIn(f'Map.entry("bison/{form}", new Profile("bison", "bold_grazer", {mass}, ', prey)
        self.assertNotIn("bison/main", prey)

    def test_the_sleeping_action_is_the_plans(self):
        """As the pipistrelle's roost: any action the rest lies in, not one named sleep."""
        call, plan, _ = self.generate(sleep="graze")
        self.assertIn("Set.of(DonkeyPlan.PLAN.rest().action().clip())", call)
        self.assertIn('new Rest(new Action("sleep", "graze"', plan)

    def test_a_plan_the_ground_routine_refuses_runs_on_the_first_driver_that_takes_it(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            shutil.copytree(ROOT / "style", root / "style")
            for mob in ("bison", "grey_seal", "golden_eagle", "common_pipistrelle", "crocodile"):
                shutil.copytree(ROOT / "mobs" / mob, root / "mobs" / mob,
                                ignore=shutil.ignore_patterns("preview", "refs"))
            out = root / "out"
            # Without its hunt from the water no compiler takes the crocodile: it stands for a plan the lab leaves out.
            with patch.object(bc, "ROOT", root), patch("sys.stdout", new_callable=io.StringIO) as log, \
                    patch.object(swim_plan, "compile_water_hunt", lambda *_: None):
                lab_species.generate(out)
            species = (out / "main/brutalvanilla/lab/Species.java").read_text(encoding="utf-8")
            renderers = (out / "client/brutalvanilla/lab/client/SpeciesRenderers.java").read_text(encoding="utf-8")
            classes = {p.name for p in (out / "main/brutalvanilla/lab/gen").glob("*.java")}
        for call in ("LabRoutines.swim(GreySealSwim.SWIM, GreySealSwim.SWIM_WINDOW, GreySealSwim.SWIM_SPEED, GreySealSwim.SWIM_THREATS)",
                     "LabRoutines.flight(GoldenEagleFlight.PLAN)", "LabRoutines.flit(CommonPipistrelleFlit.PLAN)"):
            self.assertIn(call, species)
        for clip in ("GreySealSwim.SWIM.rest()", "GoldenEagleFlight.PLAN.routine().rest()",
                     "CommonPipistrelleFlit.PLAN.routine().rest()"):
            self.assertIn(f"Set.of({clip}.action().clip())", renderers)
        self.assertLessEqual({"BisonPlan.java", "GreySealSwim.java", "GoldenEagleFlight.java",
                              "CommonPipistrelleFlit.java"}, classes)
        self.assertNotIn("CROCODILE", species)
        self.assertRegex(log.getvalue(), "Skipping crocodile: .*expected one feed")

    def test_a_swimmer_that_feeds_by_its_hunt_runs_it_and_finds_its_prey(self):
        """The crocodile (#450): its hunt from the water goes to its swimmer's routine, and the lab's mobs are its prey."""
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            shutil.copytree(ROOT / "style", root / "style")
            for mob in ("bison", "crocodile", "plains_zebra"):
                shutil.copytree(ROOT / "mobs" / mob, root / "mobs" / mob,
                                ignore=shutil.ignore_patterns("preview", "refs"))
            out = root / "out"
            with patch.object(bc, "ROOT", root), patch("sys.stdout", new_callable=io.StringIO):
                lab_species.generate(out)
            main = out / "main/brutalvanilla/lab"
            species = (main / "Species.java").read_text(encoding="utf-8")
            crocodile = (main / "gen/CrocodileSwim.java").read_text(encoding="utf-8")
            prey = (main / "gen/PreyProfiles.java").read_text(encoding="utf-8")
        self.assertIn("LabRoutines.swim(CrocodileSwim.SWIM, CrocodileSwim.SWIM_WINDOW, CrocodileSwim.SWIM_SPEED, "
                      "CrocodileSwim.SWIM_THREATS, CrocodileSwim.WATER_HUNT)", species)
        self.assertIn("public static final WaterHuntDriver.Plan WATER_HUNT = "
                      + water_hunt_plan.compile_water_hunt(ROOT, "crocodile")[0] + ";", crocodile)
        for name in ("import brutalvanilla.kit.HuntRoutine.*;", "import brutalvanilla.kit.WaterHuntDriver;",
                     "import java.util.Map;"):
            self.assertIn(name, crocodile)
        self.assertIn('Map.entry("plains_zebra", ' + hunt_plan.prey_profiles(ROOT, "plains_zebra")["main"] + ")", prey)

    def test_a_mod_gets_every_species_in_its_own_package(self):
        """One of each driver, the squirrel with its climbing rig, and the bison, which the lab registers by hand."""
        mobs = ["bison", "brown_throated_sloth", "common_pipistrelle", "golden_eagle", "grey_seal", "red_squirrel"]
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            shutil.copytree(ROOT / "style", root / "style")
            for mob in mobs:
                shutil.copytree(ROOT / "mobs" / mob, root / "mobs" / mob,
                                ignore=shutil.ignore_patterns("preview", "refs"))
            out = root / "out"
            with patch.object(bc, "ROOT", root), patch("sys.stdout", new_callable=io.StringIO):
                lab_species.generate_mod("com.example.animals", "example", out)
            java = {p.relative_to(out).as_posix(): p.read_text(encoding="utf-8") for p in out.rglob("*.java")}
            textures = {p.name for p in (out / "resources/assets/example/textures/entity").iterdir()}
        animals = java["main/com/example/animals/Animals.java"]
        models = java["client/com/example/animals/client/AnimalModels.java"]
        for mob, kind, factory in (("bison", "GROUND", "ground(world, BisonPlan.PLAN)"),
                                   ("brown_throated_sloth", "CLIMB", "climb(world, BrownThroatedSlothClimb.ROUTINE)"),
                                   ("common_pipistrelle", "FLIT", "flit(world, CommonPipistrelleFlit.PLAN)"),
                                   ("golden_eagle", "FLIGHT", "flight(world, GoldenEagleFlight.PLAN)"),
                                   ("grey_seal", "SWIM", "swim(world, GreySealSwim.SWIM, ")):
            self.assertIn(f'new AnimalSpecies("{mob}", Kind.{kind}, ', animals)
            self.assertIn(f"AnimalRoutines.{factory}", animals)
            self.assertIn(f'new AnimalModel("{mob}", ', models)
        self.assertIn('"red_squirrel", Kind.GROUND, RedSquirrelPlay.RIG, null, RedSquirrelPlay.CLIMB_RIG,', animals)
        self.assertIn('"bison", Kind.GROUND, BisonPlay.RIG, null, null,', animals)
        prey = hunt_plan.prey_profiles(ROOT, "bison")
        self.assertIn(prey["main"], animals)
        self.assertIn(f'Map.entry("young", {prey["young"]})), 1536000, "female", new GroupMakeup(', animals)
        self.assertRegex(models, r'BY_MOB\.get\("bison"\),\s+Set\.of\(BisonPlan\.PLAN\.rest\(\)\.action\(\)\.clip\(\)\)')
        self.assertLessEqual({mob + suffix for mob in mobs for suffix in (".png", "_blink.png")}, textures)
        for path, text in java.items():
            package = "com.example.animals" + (".client" if path.startswith("client") else "")
            self.assertIn(f"\npackage {package};\n", "\n" + text, path)
            self.assertNotIn("brutalvanilla.lab", text, path)

    def test_owner_ride_is_a_mount_on_the_ground_only(self):
        ride = {"seats": 2, "saddle": True, "sprint": {"action": "dash"}}
        self.assertEqual(('new Ride.Plan(2, true, "dash", false, null, false)', []), lab_species.ride_plan({"ride": ride}, "Plan"))
        java, deferred = lab_species.ride_plan({"tame": {"by": "ride"}, "ride": {"saddle": True}, "carry": ["chest"]},
                                               "Plan")
        self.assertEqual("new Ride.Plan(1, true, null, true, null, true)", java)
        self.assertEqual("null", lab_species.ride_plan({"ride": ride}, "Swim")[0])
        self.assertEqual(("null", []), lab_species.ride_plan({}, "Plan"))

    def test_a_group_is_made_up_by_the_social_form_the_young_and_the_forms(self):
        self.assertEqual("new GroupMakeup(GroupMakeup.Form.HERD, true, 1.000, true)",
                         lab_species.group_makeup(bc.load_toml(ROOT / "mobs/red_deer/behaviour.toml")["profile"]))

    def test_the_young_grow_up_after_their_months_a_year_at_most(self):
        """A month is 5 1/3 days of the 64-day year: the pipistrelle takes one, the sloth 6, the bison's 36 are a year."""
        self.assertEqual([128_000, 768_000, 1_536_000, 1_536_000], [lab_species.childhood(m) for m in (1, 6, 12, 36)])
        self.generate()
        self.assertIn('Map.entry("bison", 1536000)', self.childhoods)

    def test_mobs_the_lab_does_not_register_get_their_pair_for_the_tests(self):
        """The orca (no sleep in its plan) and the pipistrelle (asleep in its roost), as the client's eye test uses them."""
        with tempfile.TemporaryDirectory() as folder:
            out = Path(folder)
            lab_species.fixtures(out, ["orca", "common_pipistrelle"])
            pictures = {p.name: p.read_bytes() for p in out.rglob("*.png")}
            classes = {p.name for p in out.rglob("*.java")}
        self.assertEqual({"orca.png", "orca_blink.png", "common_pipistrelle.png", "common_pipistrelle_blink.png"},
                         set(pictures))
        self.assertNotEqual(pictures["orca.png"], pictures["orca_blink.png"])
        self.assertNotEqual(pictures["common_pipistrelle.png"], pictures["common_pipistrelle_blink.png"])
        self.assertLessEqual({"OrcaModel.java", "OrcaPlay.java", "CommonPipistrelleModel.java"}, classes)


if __name__ == "__main__":
    unittest.main()
