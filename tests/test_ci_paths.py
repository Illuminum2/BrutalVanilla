"""Regression tests for the GitHub Actions path router."""
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

from tools.ci_paths import classify


class ClassifyTests(unittest.TestCase):
    def assert_route(self, paths, flags=(), **assets):
        actual, groups = classify(paths)
        self.assertEqual({name for name, enabled in actual.items() if enabled}, set(flags))
        self.assertEqual({name: ids for name, ids in groups.items() if ids}, assets)

    def test_metadata_and_review_notes_do_not_trigger_asset_checks(self):
        self.assert_route([
            ".github/ISSUE_TEMPLATE/config.yml",
            ".github/pull_request_template.md",
            "CONTRIBUTING.md", "docs/layout.md",
            "mobs/reindeer/review/notes.json", "items/horn/review/notes.json",
        ])

    def test_item_and_block(self):
        self.assert_route(
            ["items/horn/icon.py", "blocks/granite/model.json"],
            items={"horn"}, blocks={"granite"},
        )

    def test_mob_art(self):
        self.assert_route(
            ["mobs/reindeer/build.py", "mobs/reindeer/reindeer.bbmodel"],
            {"behaviour", "game"}, mobs={"reindeer"}, previews={"reindeer"},
        )

    def test_behaviour_plan_only(self):
        self.assert_route(["mobs/reindeer/behaviour.toml"], {"behaviour", "game", "scenarios"}, previews={"reindeer"})
        self.assert_route(["mobs/bison/behaviour.toml"], {"behaviour", "game", "scenarios"}, previews={"bison"})
        for compiler in ("ground_plan", "air_escape_plan", "strike_plan", "ground_climb"):
            self.assert_route([f"tools/{compiler}.py"], {"behaviour", "game", "scenarios", "tests"})

    def test_behaviour_vocabulary(self):
        for name in ("archetypes", "conditions", "places", "profile", "signals", "sounds", "sources", "templates"):
            self.assert_route([f"style/{name}.toml"], {"behaviour", "game", "scenarios"})

    def test_behaviour_ci(self):
        self.assert_route(["tools/ci_behaviour.py"], {"tests", "behaviour"})

    def test_behaviour_docs_route_to_plan_check(self):
        self.assert_route(["docs/behaviour/format.md"], {"behaviour"})

    def test_game_only(self):
        self.assert_route(["game/lab/build.gradle"], {"game", "scenarios"})

    def test_play_metadata(self):
        self.assert_route(["mobs/reindeer/reindeer.play.json"], {"game", "behaviour", "scenarios"}, previews={"reindeer"})

    def test_mixed_mob_and_item(self):
        self.assert_route(
            ["mobs/bison/mob.toml", "items/horn/icon.py"],
            {"game", "behaviour"}, mobs={"bison"}, items={"horn"},
        )

    def test_shared_tools_and_workflow_do_not_rebuild_catalog(self):
        self.assert_route(["tools/brutalvanilla/texture.py", ".github/workflows/check.yml",
                           "tests/test_ci_paths.py"], {"tests", "behaviour", "game", "scenarios"})

    def test_scenarios_and_their_runner_run_the_scenes(self):
        self.assert_route(["tests/ai_scenarios/routines.json"], {"tests", "game", "scenarios"})
        self.assert_route(["tools/lab.py"], {"tests", "game", "scenarios"})
        self.assert_route(["tests/ai_scenarios/README.md"], {"tests"})

    def test_tooling_and_one_mob_build_only_that_mob(self):
        self.assert_route(["tools/brutalvanilla/check.py", "mobs/reticulated_giraffe/build.py"],
                          {"tests"}, mobs={"reticulated_giraffe"})

    def test_only_model_changes_render_previews(self):
        self.assert_route(["mobs/reindeer/preview/turnaround.png"])
        self.assert_route(["mobs/reindeer/mob.toml"], {"behaviour"}, mobs={"reindeer"})

    def test_drop_data_does_not_rebuild_assets(self):
        self.assert_route(["style/drops.toml"], {"drops"})

    def test_game_generator(self):
        self.assert_route(["tools/bb2java.py"], {"game", "tests"})

    def test_shared_palette_and_rig_route_only_to_their_users(self):
        with TemporaryDirectory() as directory:
            root = Path(directory)
            for path, card in {
                "mobs/elk/mob.toml": 'rig = "deer"\npalettes = ["rust"]',
                "mobs/wolf/mob.toml": 'rig = "wolf"\npalettes = ["grey"]',
                "items/horn/item.toml": 'palettes = ["rust"]',
                "items/fang/item.toml": 'palettes = ["ivory"]',
            }.items():
                file = root / path
                file.parent.mkdir(parents=True)
                file.write_text(card, encoding="utf-8")
            flags, assets = classify(["style/palettes/rust.hex", "rigs/wolf.toml"], root=root)
        self.assertFalse(any(flags.values()))
        self.assertEqual(assets["mobs"], {"elk", "wolf"})
        self.assertEqual(assets["items"], {"horn"})
        self.assertEqual(assets["previews"], set())

    def test_manual_run_can_still_check_everything(self):
        stages, _ = classify([], full=True)
        self.assertTrue(all(stages.values()))
