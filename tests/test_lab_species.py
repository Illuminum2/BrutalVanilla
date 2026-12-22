"""The lab's generated renderers name only textures that exist and sleep in the plan's own action, and each plan
runs on the driver that takes it."""
import io
import json
import shutil
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from helpers import ROOT

import behaviour_check as bc
import lab_species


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
        plan = (out / "main/brutalvanilla/lab/gen/DonkeyPlan.java").read_text(encoding="utf-8")
        return call, plan, {p.name for p in out.rglob("*.png")}

    def test_a_pair_is_extracted_and_named(self):
        call, _, textures = self.generate()
        self.assertIn('LabMod.id("textures/entity/donkey_blink.png")', call)
        self.assertLessEqual({"donkey.png", "donkey_blink.png"}, textures)

    def test_a_missing_pair_passes_null(self):
        call, _, textures = self.generate(blink=False)
        self.assertNotIn("blink", call)
        self.assertIn("null, Set.of(", call)
        self.assertIn("donkey.png", textures)
        self.assertNotIn("donkey_blink.png", textures)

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
            with patch.object(bc, "ROOT", root), patch("sys.stdout", new_callable=io.StringIO) as log:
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
        self.assertRegex(log.getvalue(), "Skipping crocodile: .*stay_in")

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
