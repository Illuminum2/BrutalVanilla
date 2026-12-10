"""The item base: the sprite builder, an item's build into sprites and game files, and its check."""
import io
import json
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

import numpy as np
from PIL import Image

import helpers  # noqa: F401  (puts the tools on sys.path)
from brutalvanilla import cli, items, sprite
from brutalvanilla.build import BuildError

RAMPS = {"test_wood": "3b2a1a\n5c4326\n7d5c34\n", "test_flint": "22252b\n3a3f48\n565c68\n7b8290\n",
         "test_bone": "8a8068\nb8ae93\nd9d1b8\nf0ead6\n", "test_gold": "8a6a12\nd9b02a\n"}
CARD = '''id = "knife"
name = "Knife"
what = "A short blade for cutting meat and hide"
neighbours = ["iron_sword", "shears"]
palettes = ["test_wood", "test_flint", "test_bone"]
parts = ["icon", "held"]
held = "handheld"
stage = "icon"
authors = ["A"]
tools = "icon.py with a coding agent"

[roles]
handle = "test_wood"
blade = "test_flint"

[members]
flint_knife = {}
bone_knife = { blade = "test_bone" }
'''
SCRIPT = '''from brutalvanilla.sprite import Sprite

LEGEND = {"h": ("handle", 0), "H": ("handle", 2), "b": ("blade", 1), "B": ("blade", 3)}


def build():
    rows = ["." * 16] * 16
    rows[10] = "....hH.........."
    rows[9] = ".....bB........."
    rows[8] = "......bB........"
    return Sprite().rows("\\n".join(rows), LEGEND)
'''


class Knife:
    """A temporary repository with test ramps and the knife family, built."""

    def __init__(self, built: bool = True):
        self._dir = tempfile.TemporaryDirectory()
        self.root = Path(self._dir.name)
        for name, text in RAMPS.items():
            self.write(Path("style") / "palettes" / f"{name}.hex", text)
        self.folder = self.root / "items" / "knife"
        self.write("item.toml", CARD)
        self.write("concept.md", "A flint blade lashed to a wooden grip.\n")
        self.write("icon.py", SCRIPT)
        if built:
            items.build_item(self.root, "knife")

    def write(self, name, text: str) -> None:
        path = (self.root / name) if isinstance(name, Path) else self.folder / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8", newline="\n")

    def edit_card(self, old: str, new: str) -> None:
        text = (self.folder / "item.toml").read_text(encoding="utf-8")
        assert old in text, old
        self.write("item.toml", text.replace(old, new))

    def check(self, warnings=None) -> list:
        return items.check_item(self.root, "knife", warnings)

    def texel(self, member: str, x: int, y: int) -> tuple:
        image = Image.open(self.folder / "game" / "textures" / "item" / f"{member}.png").convert("RGBA")
        return image.getpixel((x, y))

    def close(self) -> None:
        self._dir.cleanup()


class ItemCase(unittest.TestCase):
    def knife(self, **kwargs) -> Knife:
        knife = Knife(**kwargs)
        self.addCleanup(knife.close)
        return knife

    def assertProblem(self, lines: list, text: str) -> None:
        self.assertTrue(any(text in line for line in lines), f"no '{text}' in {lines}")


class SpriteRules(unittest.TestCase):
    def test_rows_need_the_full_grid(self):
        with self.assertRaisesRegex(sprite.SpriteError, "16 lines of 16"):
            sprite.Sprite().rows("....", {})

    def test_unknown_character(self):
        with self.assertRaisesRegex(sprite.SpriteError, "'x' in row 0 is not in the legend"):
            sprite.Sprite().rows("\n".join(["x" + "." * 15] + ["." * 16] * 15), {})

    def test_put_outside(self):
        with self.assertRaisesRegex(sprite.SpriteError, "outside"):
            sprite.Sprite().put(16, 0, "blade", 0)

    def test_a_ramp_of_another_length_keeps_the_place_between_dark_and_light(self):
        drawn = sprite.Sprite().put(0, 0, "blade", 3).put(1, 0, "blade", 0)
        image = drawn.render({"blade": [(1, 1, 1), (9, 9, 9)]}, {"blade": 4})
        self.assertEqual([image.getpixel((0, 0)), image.getpixel((1, 0))], [(9, 9, 9, 255), (1, 1, 1, 255)])


class Build(ItemCase):
    def test_a_member_per_file_in_its_own_ramps(self):
        knife = self.knife()
        self.assertEqual(knife.texel("flint_knife", 6, 9), (0x7b, 0x82, 0x90, 255))
        self.assertEqual(knife.texel("bone_knife", 6, 9), (0xf0, 0xea, 0xd6, 255))
        self.assertEqual(knife.texel("bone_knife", 4, 10), (0x3b, 0x2a, 0x1a, 255))   # the handle is not swapped
        self.assertEqual(knife.texel("bone_knife", 0, 0)[3], 0)

    def test_game_files(self):
        knife = self.knife()
        game = knife.folder / "game"
        self.assertEqual(json.loads((game / "items" / "bone_knife.json").read_text(encoding="utf-8")),
                         {"model": {"type": "minecraft:model", "model": "brutalvanilla:item/bone_knife"}})
        self.assertEqual(json.loads((game / "models" / "item" / "bone_knife.json").read_text(encoding="utf-8")),
                         {"parent": "minecraft:item/handheld", "textures": {"layer0": "brutalvanilla:item/bone_knife"}})

    def test_an_item_alone_is_its_own_member(self):
        knife = self.knife(built=False)
        knife.edit_card('\n[members]\nflint_knife = {}\nbone_knife = { blade = "test_bone" }\n', "")
        written = [path.relative_to(knife.folder).as_posix() for path, _ in items.build_item(knife.root, "knife")]
        self.assertEqual(written, ["game/textures/item/knife.png", "game/items/knife.json",
                                   "game/models/item/knife.json", "preview/icons.png"])
        self.assertEqual(knife.check(), [])

    def test_without_the_held_part_it_is_held_flat(self):
        knife = self.knife(built=False)
        knife.edit_card('parts = ["icon", "held"]\nheld = "handheld"\n', 'parts = ["icon"]\n')
        items.build_item(knife.root, "knife")
        model = json.loads((knife.folder / "game" / "models" / "item" / "flint_knife.json").read_text(encoding="utf-8"))
        self.assertEqual(model["parent"], "minecraft:item/generated")

    def test_building_again_writes_nothing(self):
        knife = self.knife()
        self.assertFalse(any(written for _, written in items.build_item(knife.root, "knife")))

    def test_a_step_past_the_ramp(self):
        knife = self.knife(built=False)
        knife.write("icon.py", SCRIPT.replace('("handle", 2)', '("handle", 3)'))
        with self.assertRaisesRegex(BuildError, "role 'handle' uses step 3, but its ramp test_wood has steps 0 to 2"):
            items.build_item(knife.root, "knife")

    def test_a_role_the_card_does_not_have(self):
        knife = self.knife(built=False)
        knife.write("icon.py", SCRIPT.replace('("blade", 1)', '("edge", 1)'))
        with self.assertRaisesRegex(BuildError, "role 'edge' is not in the card's \\[roles\\]"):
            items.build_item(knife.root, "knife")

    def test_the_command(self):
        knife = self.knife(built=False)
        out = io.StringIO()
        with redirect_stdout(out):
            self.assertEqual(cli.main(["--root", str(knife.root), "build", "knife"]), 0)
            self.assertEqual(cli.main(["--root", str(knife.root), "check", "knife"]), 0)
        self.assertIn("wrote items/knife/game/textures/item/flint_knife.png", out.getvalue())
        self.assertIn("0 problem(s) in 1 item(s)", out.getvalue())


class Check(ItemCase):
    def test_clean(self):
        self.assertEqual(self.knife().check(), [])

    def test_in_the_concept_stage_nothing_is_built_yet(self):
        knife = self.knife(built=False)
        knife.edit_card('stage = "icon"', 'stage = "concept"')
        self.assertEqual(knife.check(), [])

    def test_concept_is_needed(self):
        knife = self.knife()
        (knife.folder / "concept.md").unlink()
        self.assertProblem(knife.check(), "items/knife/concept.md: missing or empty")

    def test_not_built(self):
        self.assertProblem(self.knife(built=False).check(), "flint_knife.png: missing. Run: python tools/assets.py build knife")

    def test_sprite_changed_by_hand(self):
        knife = self.knife()
        path = knife.folder / "game" / "textures" / "item" / "flint_knife.png"
        pixels = np.array(Image.open(path).convert("RGBA"))
        pixels[0, 0] = (255, 0, 255, 255)
        Image.fromarray(pixels).save(path)
        lines = knife.check()
        self.assertProblem(lines, "uses #ff00ff, which is in none of the card's ramps")
        self.assertProblem(lines, "is not what icon.py builds")

    def test_half_transparent(self):
        knife = self.knife()
        (knife.folder / "icon.py").unlink()     # painted by hand: only the sprite's own rules hold
        path = knife.folder / "game" / "textures" / "item" / "flint_knife.png"
        pixels = np.array(Image.open(path).convert("RGBA"))
        pixels[10, 4, 3] = 128
        Image.fromarray(pixels).save(path)
        self.assertProblem(knife.check(), "has half-transparent texels")

    def test_card_changed_after_the_build(self):
        knife = self.knife()
        knife.edit_card('held = "handheld"', 'held = "handheld_rod"')
        self.assertProblem(knife.check(), "game/models/item/flint_knife.json: missing or out of date")

    def test_a_leftover_game_file(self):
        knife = self.knife()
        knife.edit_card('bone_knife = { blade = "test_bone" }\n', "")
        self.assertProblem(knife.check(), "game/items/bone_knife.json: belongs to no member of the item")

    def test_card_rules(self):
        for old, new, problem in (
                ('parts = ["icon", "held"]', 'parts = ["icon", "held", "placed"]', "parts has 'placed'. That stage is not open yet"),
                ('held = "handheld"\n', "", "'held' is in parts without the field held"),
                ('stage = "icon"', 'stage = "placed"', "stage is 'placed', which this item does not have"),
                ('blade = "test_flint"', 'blade = "test_gold"', "[roles] blade takes 'test_gold', which is not in palettes"),
                ('{ blade = "test_bone" }', '{ edge = "test_bone" }', "[members] bone_knife swaps 'edge', which is not in [roles]"),
                ('"test_bone"]', '"test_bone", "test_iron"]', "palette 'test_iron' has no file"),
                ('what = "A short blade for cutting meat and hide"\n', "", "field 'what' is missing"),
                ('id = "knife"', 'id = "dagger"', "id is 'dagger' but the folder is 'knife'")):
            with self.subTest(problem):
                knife = self.knife()
                knife.edit_card(old, new)
                self.assertProblem(knife.check(), problem)

    def test_an_id_two_folders_make(self):
        knife = self.knife()
        knife.write(Path("items") / "flint_knife" / "item.toml", CARD.replace('id = "knife"', 'id = "flint_knife"'))
        self.assertProblem(knife.check(), "'flint_knife' is also made by items/flint_knife")

    def test_an_id_a_mob_has(self):
        knife = self.knife()
        (knife.root / "mobs" / "knife").mkdir(parents=True)
        self.assertProblem(knife.check(), "'knife' is also a mob")


if __name__ == "__main__":
    unittest.main()
