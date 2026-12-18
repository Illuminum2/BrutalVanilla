"""The item base: the sprite builder, an item's build into sprites and game files, and its check."""
import io
import json
import os
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

import numpy as np
from PIL import Image

import helpers  # noqa: F401  (puts the tools on sys.path)
from brutalvanilla import bbmodel, cli, held, items, review, sheets, sprite, vanilla
from brutalvanilla.build import BuildError
from test_vanilla import fake_jar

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


MEAT_RAMPS = {"test_beef_raw": "5a1010\n8a2020\nb83a3a\n", "test_beef_cooked": "3a2010\n5c3a20\n7d5634\n",
              "test_bison_raw": "4a0c10\n701a20\n983030\n", "test_bison_cooked": "2e1a10\n4a3020\n664430\n",
              "test_fat": "c8bc9c\nf0e8d0\n", "test_char": "1a1008\n"}
MEAT_CARD = '''id = "meat_steak"
name = "Steak"
what = "A thick slab of meat, raw and cooked, one per animal"
neighbours = ["beef", "cooked_beef"]
palettes = ["test_beef_raw", "test_beef_cooked", "test_bison_raw", "test_bison_cooked", "test_fat", "test_char"]
parts = ["icon"]
stage = "icon"
authors = ["A"]
tools = "icon.py with a coding agent"
ids = "{state}_{source}_steak"
mob_axis = "source"

[roles]
flesh = "test_beef_raw"
fat = "test_fat"
char = "test_char"

[axes.source]
cattle = { flesh = "test_beef_raw", cooked = "test_beef_cooked" }
bison = { flesh = "test_bison_raw", cooked = "test_bison_cooked" }

[axes.state]
raw = { word = "" }
cooked = { flesh = "@cooked" }

[combinations]
cattle.raw = "beef"
cattle.cooked = "cooked_beef"
'''
MEAT_SCRIPT = '''from brutalvanilla.sprite import Sprite

LEGEND = {"f": ("flesh", 0), "F": ("flesh", 2), "w": ("fat", 1), "c": ("char", 0)}


def build():
    rows = ["." * 16] * 16
    rows[6] = "....wwwwww......"
    rows[7] = "....FFFFFF......"
    rows[8] = "....ffffff......"
    grill = ["." * 16] * 16
    grill[7] = "......c........."
    grill[9] = "......c........."
    return Sprite().rows("\\n".join(rows), LEGEND).overlay("cooked", Sprite().rows("\\n".join(grill), LEGEND))
'''


class Steak(Knife):
    """A temporary repository with the steak family along two axes (source x state), a mob and an idea for
    its sources, and the knife family beside it."""

    def __init__(self, built: bool = True):
        super().__init__(built=built)
        for name, text in MEAT_RAMPS.items():
            self.write(Path("style") / "palettes" / f"{name}.hex", text)
        (self.root / "mobs" / "bison").mkdir(parents=True)
        self.write(Path("backlog") / "cattle.md", "# Cattle\n")
        self.folder = self.root / "items" / "meat_steak"
        self.write("item.toml", MEAT_CARD)
        self.write("concept.md", "A thick slab, raw and cooked.\n")
        self.write("icon.py", MEAT_SCRIPT)
        if built:
            items.build_item(self.root, "meat_steak")

    def check(self, warnings=None) -> list:
        return items.check_item(self.root, "meat_steak", warnings)

    def add_pelt(self, built: bool = True) -> None:
        """items/pelt: a family along the axis source (bison, moose) drawn like the raw steak, so its bison
        member is the raw bison steak's sprite."""
        card = MEAT_CARD.split("ids =")[0].replace('"meat_steak"', '"pelt"')
        self.write(Path("items") / "pelt" / "item.toml", card + 'ids = "{source}_pelt"\n\n[roles]\nflesh = "test_beef_raw"\n'
                   'fat = "test_fat"\nchar = "test_char"\n\n[axes.source]\nbison = { flesh = "test_bison_raw" }\nmoose = {}\n')
        self.write(Path("items") / "pelt" / "concept.md", "A pelt.\n")
        self.write(Path("items") / "pelt" / "icon.py", MEAT_SCRIPT.split(".overlay(")[0] + "\n")
        if built:
            items.build_item(self.root, "pelt")


class ItemCase(unittest.TestCase):
    def setUp(self):
        # no vanilla client jar unless a test names one (test_vanilla.fake_jar): the results do not depend on the computer
        env = mock.patch.dict(os.environ, {vanilla.JAR_ENV: str(Path(tempfile.gettempdir()) / "no-client.jar")})
        env.start()
        self.addCleanup(env.stop)

    def knife(self, **kwargs) -> Knife:
        knife = Knife(**kwargs)
        self.addCleanup(knife.close)
        return knife

    def steak(self, **kwargs) -> Steak:
        steak = Steak(**kwargs)
        self.addCleanup(steak.close)
        return steak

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


class Axes(ItemCase):
    MEMBERS = {"beef": {"source": "cattle", "state": "raw"}, "cooked_beef": {"source": "cattle", "state": "cooked"},
               "bison_steak": {"source": "bison", "state": "raw"},
               "cooked_bison_steak": {"source": "bison", "state": "cooked"}}

    def card(self, steak) -> dict:
        import tomllib
        return tomllib.loads((steak.folder / "item.toml").read_text(encoding="utf-8"))

    def test_the_members_are_the_combinations(self):
        steak = self.steak()
        card = self.card(steak)
        self.assertEqual(items.axes(card), {"source": ["cattle", "bison"], "state": ["raw", "cooked"]})
        self.assertEqual(items.member_values(card, "meat_steak"), self.MEMBERS)
        self.assertEqual(steak.check(), [])

    def test_a_value_refers_to_the_other_axis_for_its_ramp(self):
        members = items.members(self.card(self.steak()), "meat_steak")
        self.assertEqual(members["bison_steak"], {"flesh": "test_bison_raw", "fat": "test_fat", "char": "test_char"})
        self.assertEqual(members["cooked_bison_steak"]["flesh"], "test_bison_cooked")
        self.assertEqual(members["cooked_beef"]["flesh"], "test_beef_cooked")

    def test_each_combination_is_built_with_the_overlay_of_its_values(self):
        steak = self.steak()
        self.assertEqual(steak.texel("bison_steak", 6, 7), (0x98, 0x30, 0x30, 255))
        self.assertEqual(steak.texel("cooked_bison_steak", 6, 7), (0x1a, 0x10, 0x08, 255))   # the grill line
        self.assertEqual(steak.texel("cooked_bison_steak", 7, 7), (0x66, 0x44, 0x30, 255))   # the cooked ramp
        self.assertEqual(steak.texel("cooked_bison_steak", 6, 9), (0x1a, 0x10, 0x08, 255))   # an overlay may add texels
        self.assertEqual(steak.texel("bison_steak", 6, 9)[3], 0)
        self.assertEqual(steak.texel("beef", 4, 8), (0x5a, 0x10, 0x10, 255))
        names = sorted(p.name for p in (steak.folder / "game" / "models" / "item").iterdir())
        self.assertEqual(names, sorted(f"{m}.json" for m in self.MEMBERS))

    def test_a_combination_left_out(self):
        steak = self.steak(built=False)
        steak.edit_card('cattle.cooked = "cooked_beef"', "cattle.cooked = false")
        self.assertNotIn("cooked_beef", items.member_values(self.card(steak), "meat_steak"))
        items.build_item(steak.root, "meat_steak")
        self.assertEqual(steak.check(), [])

    def test_the_same_value_across_folders(self):
        steak = self.steak()
        pelt = MEAT_CARD.split("ids =")[0].replace('"meat_steak"', '"pelt"')
        steak.write(Path("items") / "pelt" / "item.toml", pelt + 'ids = "{source}_pelt"\n\n[roles]\nfur = "test_fat"\n\n'
                    '[axes.source]\nbison = {}\nmoose = {}\n')
        self.assertEqual(items.members_with(steak.root, "source", "bison"),
                         [("meat_steak", "bison_steak"), ("meat_steak", "cooked_bison_steak"), ("pelt", "bison_pelt")])
        self.assertEqual(items.members_with(steak.root, "source", "moose"), [("pelt", "moose_pelt")])
        self.assertEqual(items.members_with(steak.root, "state", "cooked"),
                         [("meat_steak", "cooked_beef"), ("meat_steak", "cooked_bison_steak")])
        self.assertEqual(items.members_with(steak.root, "source", "elk"), [])

    def test_the_plain_family_is_unchanged(self):
        knife = self.knife()
        card = self.card(knife)
        self.assertEqual(items.axes(card), {})
        self.assertEqual(items.member_values(card, "knife"), {"flint_knife": {}, "bone_knife": {}})
        self.assertEqual(items.members(card, "knife"), {"flint_knife": {"handle": "test_wood", "blade": "test_flint"},
                                                        "bone_knife": {"handle": "test_wood", "blade": "test_bone"}})
        self.assertEqual(knife.texel("bone_knife", 6, 9), (0xf0, 0xea, 0xd6, 255))
        self.assertEqual(knife.check(), [])

    def test_an_overlay_no_value_has(self):
        steak = self.steak(built=False)
        steak.write("icon.py", MEAT_SCRIPT.replace('overlay("cooked"', 'overlay("grilled"'))
        with self.assertRaisesRegex(BuildError, "overlay 'grilled' is not a value of the card's \\[axes\\]"):
            items.build_item(steak.root, "meat_steak")

    def test_card_rules(self):
        for old, new, problem in (
                ('bison = { flesh = "test_bison_raw", cooked = "test_bison_cooked" }', 'bison = { flesh = "test_bison_raw" }',
                 "[axes.state] cooked swaps flesh for '@cooked', but source bison give(s) no 'cooked'"),
                ('cooked = { flesh = "@cooked" }', 'cooked = { skin = "test_char" }',
                 "[axes.state] cooked swaps 'skin', which is not in [roles]"),
                ('bison = { flesh = "test_bison_raw"', 'bison = { flesh = "test_gold"',
                 "[axes.source] bison takes 'test_gold' for flesh, which is not in palettes"),
                ('bison = {', 'moose = {', "[axes.source] 'moose' is no mob: there is neither mobs/moose/ nor backlog/moose.md"),
                ('mob_axis = "source"', 'mob_axis = "animal"', "mob_axis is 'animal', which is not an axis"),
                ('cattle.raw = "beef"', 'cattle.boiled = "beef"', "[combinations] cattle has 'boiled', which is not a value"),
                ('cattle.raw = "beef"', 'cattle.raw = "cooked_beef"',
                 "source cattle, state raw and source cattle, state cooked both make 'cooked_beef'"),
                ('ids = "{state}_{source}_steak"', 'ids = "{source}_steak"',
                 "source bison, state raw and source bison, state cooked both make 'bison_steak'"),
                ('ids = "{state}_{source}_steak"', 'ids = "{state}_{animal}_steak"', "ids has {animal}, which is not an axis"),
                ('raw = { word = "" }', 'bison = {}', "value 'bison' is in [axes.source] and [axes.state]"),
                ('cooked = { flesh = "@cooked" }', 'cooked = { flesh = "@cooked", cooked = "@x" }',
                 "[axes.state] cooked gives cooked = '@x'"),
                ('\n[roles]', '\n[members]\nbeef = {}\n\n[roles]', "the card has both [members] and [axes]")):
            with self.subTest(problem):
                steak = self.steak()
                steak.edit_card(old, new)
                self.assertProblem(steak.check(), problem)

    def test_axis_fields_need_axes(self):
        knife = self.knife()
        knife.edit_card('tools = "icon.py with a coding agent"', 'tools = "icon.py with a coding agent"\nids = "{x}"')
        self.assertProblem(knife.check(), "'ids' is given without [axes]")


class Compare(ItemCase):
    """Members side by side: the grid by two axes, the captions, the sets across folders, the contact sheets and
    the closeness warning."""

    def test_the_grid_by_two_axes(self):
        card = items.read_card(self.steak().root, "meat_steak")
        self.assertEqual(items.grid(card, "meat_steak"), {
            "down": "source", "across": "state", "rows": ["cattle", "bison"], "columns": ["raw", "cooked"],
            "cells": [[["beef"], ["cooked_beef"]], [["bison_steak"], ["cooked_bison_steak"]]]})
        swapped = items.grid(card, "meat_steak", down="state", across="source")
        self.assertEqual(swapped["cells"], [[["beef"], ["bison_steak"]], [["cooked_beef"], ["cooked_bison_steak"]]])
        self.assertEqual(items.grid(card, "meat_steak", across="source")["down"], "state")
        for down, across, problem in (("animal", None, "'animal' is not an axis of meat_steak; it has source, state"),
                                      ("state", "state", "'state' cannot go both down and across")):
            with self.subTest(problem), self.assertRaisesRegex(ValueError, problem):
                items.grid(card, "meat_steak", down, across)

    def test_a_combination_left_out_is_an_empty_cell(self):
        steak = self.steak(built=False)
        steak.edit_card('cattle.cooked = "cooked_beef"', "cattle.cooked = false")
        cells = items.grid(items.read_card(steak.root, "meat_steak"), "meat_steak")["cells"]
        self.assertEqual(cells[0], [["beef"], []])

    def test_one_axis_lies_across_and_a_third_shares_a_cell(self):
        card = items.read_card(self.steak().root, "meat_steak")
        only = items.grid(card, "meat_steak", only={"source": "bison"})
        self.assertEqual((only["down"], only["across"], only["rows"]), (None, "state", [None]))
        self.assertEqual(only["cells"], [[["bison_steak"], ["cooked_bison_steak"]]])
        card["axes"]["cut"] = {"loin": {}, "rump": {}}
        card["ids"] = "{state}_{source}_{cut}"
        card.pop("combinations")
        cell = items.grid(card, "meat_steak", down="source", across="state")["cells"][1][0]
        self.assertEqual(cell, ["bison_loin", "bison_rump"])

    def test_a_plain_family_is_one_cell(self):
        card = items.read_card(self.knife().root, "knife")
        self.assertEqual(items.grid(card, "knife"), {"down": None, "across": None, "rows": [None], "columns": [None],
                                                     "cells": [[["flint_knife", "bone_knife"]]]})

    def test_captions_name_the_values_and_the_ramps(self):
        steak = self.steak()
        caption = items.captions(steak.root, items.read_card(steak.root, "meat_steak"), "meat_steak")["cooked_bison_steak"]
        self.assertEqual(caption["values"], {"source": "bison", "state": "cooked"})
        self.assertEqual(caption["ramps"][0], {"role": "flesh", "ramp": "test_bison_cooked",
                                               "colours": ["2e1a10", "4a3020", "664430"]})
        self.assertEqual(sheets.caption_lines("cooked_bison_steak", caption)[:4], [
            ([], "cooked_bison_steak"), ([], "source: bison"), ([], "state: cooked"),
            (["2e1a10", "4a3020", "664430"], "flesh: test_bison_cooked")])
        knife = items.captions(steak.root, items.read_card(steak.root, "knife"), "knife")["bone_knife"]
        self.assertEqual((knife["values"], [r["role"] for r in knife["ramps"]]), ({}, ["handle", "blade"]))

    def test_the_neighbours_have_their_anchor_ramp_and_say_if_vanillas_sprite_is_there(self):
        steak = self.steak()
        steak.write(Path("style") / "palettes" / "beef.hex", "4a0a06\nad1d17\n")
        card = items.read_card(steak.root, "meat_steak")
        self.assertEqual(items.neighbours(steak.root, card),
                         [{"id": "beef", "colours": ["4a0a06", "ad1d17"], "sprite": False},
                          {"id": "cooked_beef", "colours": [], "sprite": False}])
        with mock.patch.dict(os.environ, {vanilla.JAR_ENV: str(fake_jar(steak.root / "client.jar"))}):
            self.assertEqual([n["sprite"] for n in items.neighbours(steak.root, card)], [True, False])

    def slots(self, image) -> list:
        """The top-left corners of the slots on a sheet, row by row: where a slot-grey square of a sprite's size
        begins (a sprite's top row and left column are empty in the fixtures)."""
        side = sprite.SIZE * sheets.SCALE
        grey = (np.array(image.convert("RGB")) == sheets.SLOT).all(axis=-1)
        return [(y, x) for y, x in zip(*np.nonzero(grey)) if (y == 0 or not grey[y - 1, x]) and (x == 0 or not grey[y, x - 1])
                and grey[y, x:x + side].all() and grey[y:y + side, x].all()]

    def enlarged(self, image) -> np.ndarray:
        side = sprite.SIZE * sheets.SCALE
        on_slot = Image.new("RGBA", image.size, sheets.SLOT + (255,))
        on_slot.alpha_composite(image)
        return np.array(on_slot.convert("RGB").resize((side, side), Image.NEAREST))

    def test_the_icons_sheet_is_the_grid(self):
        steak = self.steak()
        sheet = Image.open(steak.folder / "preview" / "icons.png").convert("RGB")
        corners = self.slots(sheet)
        self.assertEqual(len(corners), 6)                   # four members and the two neighbours' placeholders
        (top, left), right, below = corners[0], corners[1], corners[2]
        self.assertEqual((right[0], below[1]), (top, left))  # raw next to cooked, cattle above bison
        side = sprite.SIZE * sheets.SCALE
        pixels = np.array(sheet)
        for (y, x), member in zip(corners, ["beef", "cooked_beef", "bison_steak", "cooked_bison_steak"]):
            image = Image.open(steak.folder / "game" / "textures" / "item" / f"{member}.png").convert("RGBA")
            self.assertTrue(np.array_equal(pixels[y:y + side, x:x + side], self.enlarged(image)), member)
        self.assertEqual(steak.check(), [])

    def test_changed_neighbours_make_the_sheet_out_of_date(self):
        steak = self.steak()
        steak.write(Path("items") / "knife" / "item.toml", CARD.replace('neighbours = ["iron_sword", "shears"]', 'neighbours = ["shears"]'))
        self.assertProblem(items.check_item(steak.root, "knife"), "items/knife/preview/icons.png: missing or out of date")

    def test_a_set_across_folders(self):
        steak = self.steak()
        steak.add_pelt()
        groups = items.set_groups(steak.root, "source", "bison")
        self.assertEqual([(item_id, laid["cells"]) for item_id, _, laid in groups],
                         [("meat_steak", [[["bison_steak"], ["cooked_bison_steak"]]]), ("pelt", [[["bison_pelt"]]])])
        self.assertEqual(items.all_values(steak.root), {"source": ["cattle", "bison", "moose"], "state": ["raw", "cooked"]})
        self.assertEqual(len(self.slots(items.set_sheet(steak.root, "source", "bison"))), 3)
        with self.assertRaisesRegex(ValueError, "no item folder has a member with source = elk"):
            items.set_sheet(steak.root, "source", "elk")
        with redirect_stdout(io.StringIO()) as out:
            self.assertEqual(cli.main(["--root", str(steak.root), "build", "meat_steak", "--set", "source=bison"]), 0)
        self.assertIn("wrote items/meat_steak/preview/work/set_source_bison.png", out.getvalue())

    def test_a_set_is_axis_equals_value(self):
        self.assertEqual(items.parse_set("source=bison"), ("source", "bison"))
        for text in ("source", "source=", "Source=bison", "source=bison=x"):
            with self.subTest(text), self.assertRaisesRegex(ValueError, "a set is <axis>=<value>"):
                items.parse_set(text)

    def test_the_difference_of_two_sprites(self):
        steak = self.steak()
        sprite_of = lambda m: Image.open(steak.folder / "game" / "textures" / "item" / f"{m}.png").convert("RGBA")
        self.assertEqual(items.difference(sprite_of("beef"), sprite_of("beef")), 0.0)
        self.assertGreater(items.difference(sprite_of("beef"), sprite_of("cooked_beef")), items.CLOSE)
        self.assertLess(items.difference(sprite_of("beef"), sprite_of("bison_steak")), items.CLOSE)
        empty = Image.new("RGBA", (16, 16))
        self.assertEqual(items.difference(empty, empty), 0.0)
        self.assertAlmostEqual(items.lab(np.array([255, 255, 255]))[0], 100, places=2)

    def test_close_sprites_warn(self):
        steak = self.steak()
        steak.add_pelt()
        warnings = []
        self.assertEqual(steak.check(warnings), [])
        self.assertProblem(warnings, "items/meat_steak: beef and bison_steak differ by dE 6.")
        self.assertProblem(warnings, "items/meat_steak: bison_steak and items/pelt's bison_pelt differ by dE 0.0")
        self.assertFalse(any("cooked_beef and" in w and "bison_steak" in w and "cooked_bison" not in w for w in warnings))
        knife = []
        self.assertEqual(items.check_item(steak.root, "knife", knife), [])
        self.assertEqual(knife, [])                          # flint and bone are far apart
        with redirect_stdout(io.StringIO()) as out:
            cli.main(["--root", str(steak.root), "check", "--all"])
        self.assertEqual(out.getvalue().count("bison_steak and items/pelt's bison_pelt"), 1)


class Held(ItemCase):
    def test_a_cube_per_texel_and_the_arm(self):
        knife = self.knife()
        items.write_held(knife.root, "knife")
        model = bbmodel.load(knife.folder / "held" / "flint_knife.bbmodel")
        self.assertEqual(sorted(c.name for c in model.cubes),
                         sorted(["arm", "t_4_10", "t_5_10", "t_5_9", "t_6_9", "t_6_8", "t_7_8"]))
        self.assertEqual([g.name for g in model.groups()], ["hold", "item", "arm"])
        self.assertTrue(all(c.size == (1.0, 1.0, 1.0) for c in model.cubes if c.name != "arm"))

    def test_the_tool_pose_points_forward_and_up(self):
        """A tool's sprite runs from the grip at its lower left to the tip at its upper right: in the hand the
        tip is ahead of the grip (-z is the front) and, with the holding arm raised, above it."""
        knife = self.knife()
        items.write_held(knife.root, "knife")
        model = bbmodel.load(knife.folder / "held" / "flint_knife.bbmodel")
        from brutalvanilla import geometry
        centre = {cube.name: (matrix @ np.array([*np.add(cube.from_, cube.to) / 2, 1]))[:3]
                  for cube, matrix in geometry.cube_matrices(model)}
        grip, tip = centre["t_4_10"], centre["t_7_8"]
        self.assertLess(tip[2], grip[2])
        self.assertGreater(tip[1], grip[1])

    def test_only_written_when_the_sprite_or_the_card_is_newer(self):
        knife = self.knife()
        items.write_held(knife.root, "knife")
        path = knife.folder / "held" / "bone_knife.bbmodel"
        before = path.stat().st_mtime_ns
        items.write_held(knife.root, "knife")
        self.assertEqual(path.stat().st_mtime_ns, before)
        knife.edit_card('bone_knife = { blade = "test_bone" }\n', "")
        items.write_held(knife.root, "knife")
        self.assertFalse(path.exists())

    def test_every_pose_is_a_rotation(self):
        for preset in held.DISPLAY:
            origin, turn, grow = held.pose(preset)
            self.assertEqual(len(origin), 3)
            self.assertAlmostEqual(grow, 1 / held.DISPLAY[preset][2])


class ReviewPage(ItemCase):
    def app(self, knife=None):
        knife = knife or self.knife()
        return knife, review.App(knife.root, "knife")

    def call(self, app, method, path, body=None):
        reply = app.handle(method, path, {}, json.dumps(body).encode() if body is not None else b"")
        return reply.status, json.loads(reply.body) if reply.content_type.startswith("application/json") else reply.body

    def test_info_names_the_items_stages_and_held_models(self):
        _, app = self.app()
        status, info = self.call(app, "GET", "/api/info")
        self.assertEqual(status, 200)
        self.assertEqual((info["pipeline"], info["stage"], info["stages"]), ("item", "icon", ["concept", "icon", "held"]))
        self.assertEqual(info["models"], ["flint_knife.bbmodel", "bone_knife.bbmodel"])
        self.assertEqual(info["model"], "flint_knife.bbmodel")

    def test_the_page_is_the_items(self):
        _, app = self.app()
        status, page = self.call(app, "GET", "/")
        self.assertEqual(status, 200)
        self.assertIn(b'src="/item/main.js"', page)

    def test_the_item_and_its_sprites(self):
        _, app = self.app()
        _, item = self.call(app, "GET", "/api/item")
        self.assertEqual([m["id"] for m in item["members"]], ["flint_knife", "bone_knife"])
        self.assertEqual(item["card"]["held"], "handheld")
        status, png = self.call(app, "GET", "/sprites/bone_knife.png")
        self.assertEqual((status, png[:4]), (200, b"\x89PNG"))
        self.assertEqual(self.call(app, "GET", "/sprites/iron_knife.png")[0], 404)

    def test_before_the_sprite_is_built_there_is_no_model(self):
        knife = self.knife(built=False)
        _, app = self.app(knife)
        _, info = self.call(app, "GET", "/api/info")
        self.assertEqual((info["model"], info["models"]), (None, []))
        self.assertEqual(self.call(app, "GET", "/api/item")[1]["members"][0]["stamp"], None)

    def test_a_note_on_texels(self):
        knife, app = self.app()
        status, note = self.call(app, "POST", "/api/notes", {"text": "too dark", "stage": "icon", "target": {
            "kind": "texel", "item": "bone_knife", "texels": [[5, 10], [6, 9], [5, 10]]}})
        self.assertEqual(status, 201)
        self.assertEqual(note["target"], {"kind": "texel", "item": "bone_knife", "texels": [[5, 10], [6, 9]]})
        text = "\n".join(review.note_text(review.load_notes(knife.folder)["notes"][0], "knife"))
        self.assertIn("the sprite of bone_knife, texels (5, 10), (6, 9) (x from the left, y from the top)", text)
        review.resolve(knife.folder, 1, "lightened by one step")
        self.assertEqual(review.load_notes(knife.folder)["notes"][0]["status"], "resolved")

    def test_paint_goes_with_a_note_on_texels(self):
        knife, app = self.app()
        status, note = self.call(app, "POST", "/api/notes", {"text": "lighter", "stage": "icon", "target": {
            "kind": "texel", "item": "bone_knife", "texels": [[5, 10], [6, 9]], "paint": [
                {"x": 5, "y": 10, "colour": "d9d1b8", "ramp": "test_bone", "step": 2},
                {"x": 6, "y": 9, "colour": None}, {"x": 7, "y": 9, "colour": "123456", "ramp": None, "step": None}]}})
        self.assertEqual(status, 201)
        self.assertEqual(note["target"]["paint"][1], {"x": 6, "y": 9, "colour": None, "ramp": None, "step": None})
        text = "\n".join(review.note_text(review.load_notes(knife.folder)["notes"][0], "knife"))
        self.assertIn("painted by the reviewer as a sketch: (5, 10) test_bone step 2 #d9d1b8, (6, 9) transparent, "
                      "(7, 9) off the ramps #123456", text)
        texels = [[x, y] for x in range(16) for y in range(4)]   # a selection may be larger than a note's points
        status, note = self.call(app, "POST", "/api/notes", {"text": "x", "stage": "icon", "target": {
            "kind": "texel", "item": "bone_knife", "texels": texels}})
        self.assertEqual((status, len(note["target"]["texels"])), (201, 64))
        text = "\n".join(review.note_text(review.load_notes(knife.folder)["notes"][1], "knife"))
        self.assertIn("texels 64 within (0, 0) to (15, 3)", text)
        for paint, problem in (([{"x": 16, "y": 0, "colour": None}], "a painted texel needs x and y on the sprite"),
                               ([{"x": 0, "y": 0, "colour": "FFF"}], "a painted texel's colour is RRGGBB in lower case, or null for transparent"),
                               ([{"x": 0, "y": 0, "colour": "ffffff", "ramp": "bone"}], "a painted texel's ramp is a ramp's name with its step")):
            status, reply = self.call(app, "POST", "/api/notes", {"text": "x", "stage": "icon", "target": {
                "kind": "texel", "item": "bone_knife", "texels": [[0, 0]], "paint": paint}})
            self.assertEqual((status, reply["error"]), (400, problem))

    def test_vanillas_sprites_on_the_page(self):
        steak = self.steak()
        app = review.App(steak.root, "meat_steak")
        _, item = self.call(app, "GET", "/api/item")
        self.assertIsNone(item["vanilla"])                       # no jar: the page says so
        self.assertEqual(self.call(app, "GET", "/sprites/minecraft/beef.png")[0], 404)
        jar = fake_jar(steak.root / "client.jar")
        with mock.patch.dict(os.environ, {vanilla.JAR_ENV: str(jar)}):
            _, item = self.call(app, "GET", "/api/item")
            self.assertEqual(item["vanilla"], str(jar))
            self.assertEqual([n["sprite"] for n in item["neighbours"]], [True, False])
            status, data = self.call(app, "GET", "/sprites/minecraft/beef.png")
            self.assertEqual((status, data[:4]), (200, b"\x89PNG"))
            self.assertEqual(self.call(app, "GET", "/sprites/minecraft/bison_steak.png")[0], 404)

    def test_notes_that_do_not_fit_are_refused(self):
        _, app = self.app()
        for body, problem in (
                ({"text": "x", "stage": "model"}, "stage must be one of concept, icon, held"),
                ({"text": "x", "stage": "icon", "target": {"kind": "texel", "item": "iron_knife", "texels": [[0, 0]]}},
                 "the item has no member 'iron_knife'"),
                ({"text": "x", "stage": "icon", "target": {"kind": "texel", "item": "bone_knife", "texels": [[16, 0]]}},
                 "texels must be 1 to 256 [x, y] of the sprite")):
            with self.subTest(problem):
                status, reply = self.call(app, "POST", "/api/notes", body)
                self.assertEqual((status, reply["error"]), (400, problem))

    def test_a_note_on_the_concepts_heading(self):
        knife = self.knife()
        knife.write("concept.md", "# Knife\n\n## Look\n\nNarrow.\n")
        _, app = self.app(knife)
        status, note = self.call(app, "POST", "/api/notes", {"text": "wider", "stage": "concept", "target": {
            "kind": "heading", "file": "concept.md", "heading": "Look"}})
        self.assertEqual((status, note["target"]["heading"]), (201, "Look"))

    def test_the_grid_and_captions_on_the_page(self):
        steak = self.steak()
        app = review.App(steak.root, "meat_steak")
        _, item = self.call(app, "GET", "/api/item")
        self.assertEqual((item["grid"]["down"], item["grid"]["across"]), ("source", "state"))
        self.assertEqual(item["axes"], {"source": ["cattle", "bison"], "state": ["raw", "cooked"]})
        self.assertEqual(item["members"][2]["values"], {"source": "bison", "state": "raw"})
        self.assertEqual(item["members"][2]["ramps"][0]["ramp"], "test_bison_raw")
        self.assertEqual([n["id"] for n in item["neighbours"]], ["beef", "cooked_beef"])
        self.assertEqual(item["sets"], {"source": ["cattle", "bison"], "state": ["raw", "cooked"]})
        reply = app.handle("GET", "/api/item", {"down": "state", "across": "source"})
        self.assertEqual(json.loads(reply.body)["grid"]["rows"], ["raw", "cooked"])
        reply = app.handle("GET", "/api/item", {"down": "state", "across": "state"})
        self.assertEqual(json.loads(reply.body)["grid"]["across"], "source")   # the default beside the axis down

    def test_a_set_on_the_page(self):
        steak = self.steak()
        steak.add_pelt()
        app = review.App(steak.root, "meat_steak")
        reply = app.handle("GET", "/api/set", {"axis": "source", "value": "bison"})
        groups = json.loads(reply.body)["groups"]
        self.assertEqual([(g["item"], g["own"], [m["id"] for m in g["members"]]) for g in groups],
                         [("meat_steak", True, ["bison_steak", "cooked_bison_steak"]), ("pelt", False, ["bison_pelt"])])
        self.assertEqual(groups[1]["members"][0]["values"], {"source": "bison"})
        status, png = self.call(app, "GET", "/sprites/pelt/bison_pelt.png")
        self.assertEqual((status, png[:4]), (200, b"\x89PNG"))
        for path in ("/sprites/pelt/beef.png", "/sprites/../pelt/bison_pelt.png", "/sprites/knives/x.png"):
            self.assertEqual(self.call(app, "GET", path)[0], 404, path)
        status, reply = self.call(app, "POST", "/api/notes", {"text": "x", "stage": "icon", "target": {
            "kind": "texel", "item": "bison_pelt", "texels": [[0, 0]]}})
        self.assertEqual((status, reply["error"]), (400, "the item has no member 'bison_pelt'"))   # notes on its own page

    def test_progress_counts_in_the_items_stages(self):
        knife, app = self.app()
        data = review.load_notes(knife.folder)
        data["events"] += [{"kind": "stage_ok", "stage": "icon", "at": review.now(), "open_notes": []}]
        review.save_notes(knife.folder, data)
        self.assertEqual(self.call(app, "GET", "/api/notes")[1]["progress"]["approved"], ["icon"])


if __name__ == "__main__":
    unittest.main()
