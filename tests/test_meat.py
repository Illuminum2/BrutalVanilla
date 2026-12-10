"""The cook rule for meat ramps, and the meat ramps against the palette rules (docs/items/meat.md)."""
import colorsys
import io
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

from helpers import ROOT

from brutalvanilla import cli, meat
from brutalvanilla.texture import ramp

PALETTES = ROOT / "style" / "palettes"
ANCHORS = ("beef", "porkchop", "mutton", "chicken", "rabbit", "cod", "salmon")
NEW_RAMPS = ("meat_bison_raw", "meat_bison_cooked", "meat_fat_white", "meat_fat_yellow", "meat_fat_blubber",
             "meat_fat_cooked", "meat_browning", "meat_bone", "meat_skin_bird", "meat_skin_dark")


def hls(colour) -> tuple:
    """Hue in degrees, lightness and saturation."""
    h, l, s = colorsys.rgb_to_hls(*(c / 255 for c in colour))
    return h * 360, l, s


def warmth(colour) -> float:
    """How close the hue is to warm orange (40°), the way the palette rule shifts highlights."""
    return -abs((hls(colour)[0] - 40 + 180) % 360 - 180)


def mean(values) -> float:
    values = list(values)
    return sum(values) / len(values)


class Cook(unittest.TestCase):
    def test_red_meat_turns_brown_duller_and_darker(self):
        raw = ramp("meat_bison_raw")
        for before, after in zip(raw, meat.cook(raw, "red")):
            h0, l0, s0 = hls(before)
            h1, l1, s1 = hls(after)
            self.assertTrue(10 <= h1 <= 25, f"{after} is not brown")
            self.assertLess(s1, s0)
            self.assertLessEqual(l1, l0 + 0.01)

    def test_white_meat_turns_warmer_and_paler_but_not_darker(self):
        raw = ramp("porkchop")
        for before, after in zip(raw, meat.cook(raw, "white")):
            self.assertGreater(warmth(after), warmth(before))
            self.assertLess(hls(after)[2], hls(before)[2])
            self.assertAlmostEqual(hls(after)[1], hls(before)[1], delta=0.01)

    def test_sea_mammal_meat_stays_near_black(self):
        raw = [(0x3d, 0x0a, 0x10), (0x58, 0x14, 0x18)]
        self.assertTrue(all(hls(c)[1] < 0.25 for c in meat.cook(raw, "dark")))

    def test_keeps_the_order_dark_to_light(self):
        for kind in meat.KINDS:
            cooked = meat.cook(ramp("beef"), kind)
            lightness = [hls(c)[1] for c in cooked]
            self.assertEqual(lightness, sorted(lightness), kind)

    def test_cooking_vanilla_beef_lands_near_vanilla_cooked_beef(self):
        proposed, cooked = meat.cook(ramp("beef"), "red"), ramp("cooked_beef")
        for part in (0, 1, 2):
            self.assertAlmostEqual(mean(hls(c)[part] for c in proposed), mean(hls(c)[part] for c in cooked),
                                   delta=(5, 0.05, 0.08)[part])

    def test_command_prints_and_writes_the_proposal(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "style" / "palettes").mkdir(parents=True)
            (root / "style" / "palettes" / "meat_test_raw.hex").write_text("5f161e\n8f2427\nb53530\n", encoding="utf-8")
            out = io.StringIO()
            with redirect_stdout(out):
                self.assertEqual(cli.main(["--root", str(root), "cook", "meat_test_raw", "--write"]), 0)
            written = ramp("meat_test_cooked", root)
            self.assertEqual(written, meat.cook(ramp("meat_test_raw", root), "red"))
            self.assertIn("->", out.getvalue())
            with redirect_stdout(io.StringIO()), self.assertRaises(SystemExit):
                cli.main(["--root", str(root), "cook", "meat_test_raw", "--write"])
            with self.assertRaises(SystemExit):
                cli.main(["--root", str(root), "cook", "meat_test_cooked"])


class Ramps(unittest.TestCase):
    readme = (PALETTES / "README.md").read_text(encoding="utf-8")

    def test_anchors_are_vanilla_ramps_dark_to_light(self):
        for name in ANCHORS + tuple(f"cooked_{a}" for a in ANCHORS):
            lightness = [hls(c)[1] for c in ramp(name)]
            self.assertEqual(lightness, sorted(lightness), name)
            self.assertIn(f"| `{name}.hex` | Vanilla |", self.readme)

    def test_new_meat_ramps_are_built_the_vanilla_way(self):
        for name in NEW_RAMPS:
            colours = ramp(name)
            lightness = [hls(c)[1] for c in colours]
            self.assertTrue(4 <= len(colours) <= 8, name)
            self.assertEqual(lightness, sorted(set(lightness)), f"{name} is not dark to light")
            self.assertNotIn((0, 0, 0), colours, name)
            self.assertGreater(warmth(colours[-1]), warmth(colours[0]), f"{name}: the highlight is not warmer")
            self.assertIn(f"| `{name}.hex` | New |", self.readme)

    def test_bison_sits_darker_than_beef(self):
        bison, beef = ramp("meat_bison_raw"), ramp("beef")
        self.assertLess(mean(hls(c)[1] for c in bison), mean(hls(c)[1] for c in beef))
        self.assertLess(mean(hls(c)[1] for c in ramp("meat_bison_cooked")),
                        mean(hls(c)[1] for c in ramp("cooked_beef")))


if __name__ == "__main__":
    unittest.main()
