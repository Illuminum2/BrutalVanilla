"""Both short rounds must replay as one file each."""
import json
import unittest

import helpers  # noqa: F401  (puts tools/ on sys.path)
import lab
import lab_round


class RoundTest(unittest.TestCase):
    def test_rounds(self):
        for kind in lab.KINDS:
            scenes = list(lab_round.scenes(kind, lab_round.MOBS))
            lab.check_scenes(json.dumps(scenes), kind)
            self.assertEqual({s["mob"] for s in scenes}, set(lab_round.MOBS))
            self.assertTrue(all(lab.kind(s) == kind for s in scenes))

    def test_deer_rests_by_day(self):
        deer, donkey = lab_round.scenes("behaviour", ["red_deer", "donkey"])
        self.assertIn("auto tired", deer["setup"])
        self.assertIn("auto night", donkey["setup"])
