"""Regression tests for the GitHub Actions path router."""
import unittest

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
            {"behaviour"}, mobs={"reindeer"},
        )

    def test_behaviour_plan_only(self):
        self.assert_route(["mobs/reindeer/behaviour.toml"], {"behaviour"})

    def test_behaviour_docs_route_to_plan_check(self):
        self.assert_route(["docs/behaviour/format.md"], {"behaviour"})

    def test_game_only(self):
        self.assert_route(["game/lab/build.gradle"], {"game"})

    def test_play_metadata(self):
        self.assert_route(["mobs/reindeer/reindeer.play.json"], {"game", "behaviour"})

    def test_mixed_mob_and_item(self):
        self.assert_route(
            ["mobs/bison/mob.toml", "items/horn/icon.py"],
            {"game", "behaviour"}, mobs={"bison"}, items={"horn"},
        )

    def test_shared_and_manual(self):
        self.assert_route(["tools/brutalvanilla/texture.py"], {"full", "tests", "game", "behaviour"})
        stages, _ = classify([], full=True)
        self.assertTrue(all(stages.values()))
