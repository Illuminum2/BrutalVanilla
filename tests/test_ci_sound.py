"""The sound shortcut must preserve other marks and reject stale playback."""
import tomllib
import unittest

from helpers import BearCopy
from ci_sound import check_sound, without_sound
from brutalvanilla.cli import _write_play


class SoundTests(unittest.TestCase):
    def test_only_sound_is_ignored(self):
        card = tomllib.loads("[play]\nrear = {marks = {sound = 1}}\neat = {marks = {hit = 2, sound = 1}}")
        self.assertEqual(without_sound(card), {"play": {"eat": {"marks": {"hit": 2}}}})

    def test_timing_and_generated_file(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        card = (bear.folder / "mob.toml").read_text(encoding="utf-8")
        bear.write("mob.toml", card + "\n[play]\nrear = {marks = {sound = 0.1}}\n")
        _write_play(bear.root, "bear")
        self.assertEqual(check_sound(bear.root, "bear"), [])
        bear.write("mob.toml", card + "\n[play]\nrear = {marks = {sound = 999}}\n")
        errors = "\n".join(check_sound(bear.root, "bear"))
        self.assertIn("invalid sound mark", errors)
        self.assertIn("differs", errors)
