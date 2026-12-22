"""The lab's generated renderers name only textures that exist and sleep in the plan's own action."""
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

    def test_a_swimmer_is_registered_with_its_own_routine(self):
        """A plan no ground routine takes, but the swimmer compiler does (#448); one neither takes is left out."""
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            shutil.copytree(ROOT / "style", root / "style")
            for mob in ("bison", "green_sea_turtle", "orca"):
                shutil.copytree(ROOT / "mobs" / mob, root / "mobs" / mob,
                                ignore=shutil.ignore_patterns("preview", "refs"))
            with patch.object(bc, "ROOT", root):
                lab_species.generate(root / "out")
                swim = lab_species.compile_swim(root, "green_sea_turtle")[0]
            main = root / "out/main/brutalvanilla/lab"
            species = (main / "Species.java").read_text(encoding="utf-8")
            written = (main / "gen/GreenSeaTurtleSwim.java").read_text(encoding="utf-8")
            renderers = (root / "out/client/brutalvanilla/lab/client/SpeciesRenderers.java").read_text(encoding="utf-8")
            rigs = (main / "gen/Rigs.java").read_text(encoding="utf-8")
            self.assertFalse((main / "gen/GreenSeaTurtlePlan.java").exists())
        self.assertIn("LabRoutine.swimmer(GreenSeaTurtleSwim.SWIM, GreenSeaTurtleSwim.SWIM_WINDOW, "
                      "GreenSeaTurtleSwim.SWIM_SPEED)", species)
        for field, value in swim.items():
            self.assertIn(f" {field} = {value};", written)
        self.assertIn("Set.of(GreenSeaTurtleSwim.SWIM.rest().action().clip())", renderers)
        self.assertIn('"green_sea_turtle"', rigs)
        self.assertNotIn("ORCA", species)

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
