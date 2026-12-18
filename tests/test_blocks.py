"""The block base: a block's build into textures and game files, its check, the built views and the review page's
endpoints for it (blockreview.BlockApp)."""
import io
import json
import os
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

from PIL import Image

import helpers  # noqa: F401  (puts the tools on sys.path)
from brutalvanilla import blocks, cli, review, vanilla
from brutalvanilla.blockreview import BlockApp

RAMPS = {"test_bark": "2b2424\n4b3c33\n71604d\n", "test_wood": "71522f\n9b7a46\nc1a46f\n",
         "test_leaf": "1a3227\n315333\n5a7843\n"}
LOG = '''id = "test_log"
name = "Test log"
what = "A log for the tests"
model = "cube_column"
stage = "texture"
palettes = ["test_bark", "test_wood"]
neighbours = ["spruce_log"]
authors = ["A"]
tools = "texture.py with a coding agent"

[roles]
bark = "test_bark"
wood = "test_wood"
'''
LOG_SCRIPT = '''from brutalvanilla.sprite import Sprite


def build():
    side, end = Sprite(), Sprite()
    for y in range(16):
        for x in range(16):
            side.put(x, y, "bark", (x + y) % 3)
            end.put(x, y, "wood", 2 if 4 <= x < 12 and 4 <= y < 12 else 0)
    return {"side": side, "end": end}
'''
LEAVES = '''id = "test_leaves"
name = "Test leaves"
what = "Leaves for the tests"
model = "leaves"
stage = "concept"
palettes = ["test_leaf"]
authors = ["A"]
tools = "texture.py with a coding agent"

[roles]
leaf = "test_leaf"
'''
LEAVES_SCRIPT = '''from brutalvanilla.sprite import Sprite


def build():
    leaves = Sprite()
    for y in range(16):
        for x in range(16):
            if (x * 3 + y) % 4:
                leaves.put(x, y, "leaf", (x + y) % 3)
    return {"all": leaves}
'''


class BlockTest(unittest.TestCase):
    def setUp(self):
        self._dir = tempfile.TemporaryDirectory()
        self.root = Path(self._dir.name)
        for name, text in RAMPS.items():
            self.write(Path("style") / "palettes" / f"{name}.hex", text)
        self.write(Path("blocks") / "test_log" / "block.toml", LOG)
        self.write(Path("blocks") / "test_log" / "texture.py", LOG_SCRIPT)
        self.write(Path("blocks") / "test_log" / "concept.md", "# Test log\n\nGrey bark.\n")
        self.write(Path("blocks") / "test_leaves" / "block.toml", LEAVES)
        self.write(Path("blocks") / "test_leaves" / "texture.py", LEAVES_SCRIPT)
        # no vanilla jar: the neighbours show the missing-texture checker
        patcher = mock.patch.dict(os.environ, {vanilla.JAR_ENV: str(self.root / "no.jar")})
        patcher.start()
        self.addCleanup(patcher.stop)

    def tearDown(self):
        self._dir.cleanup()

    def write(self, rel: Path, text: str) -> None:
        path = self.root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def folder(self, block_id: str) -> Path:
        return self.root / "blocks" / block_id


class BuildTest(BlockTest):
    def test_column_writes_textures_and_game_files(self):
        done = blocks.build_block(self.root, "test_log")
        game = self.folder("test_log") / "game"
        names = sorted(p.relative_to(game).as_posix() for p, _ in done)
        self.assertEqual(names, ["blockstates/test_log.json", "items/test_log.json", "models/block/test_log.json",
                                 "textures/block/test_log.png", "textures/block/test_log_top.png"])
        state = json.loads((game / "blockstates" / "test_log.json").read_text())
        self.assertEqual(sorted(state["variants"]), ["axis=x", "axis=y", "axis=z"])
        model = json.loads((game / "models" / "block" / "test_log.json").read_text())
        self.assertEqual(model["parent"], "minecraft:block/cube_column")
        self.assertEqual(model["textures"]["end"], "brutalvanilla:block/test_log_top")
        side = Image.open(game / "textures" / "block" / "test_log.png")
        self.assertEqual(side.size, (16, 16))
        self.assertEqual(side.convert("RGB").getpixel((0, 0)), (0x2b, 0x24, 0x24))
        self.assertEqual([w for _, w in blocks.build_block(self.root, "test_log")], [False] * 5)   # the same again

    def test_leaves_keep_their_gaps(self):
        blocks.build_block(self.root, "test_leaves")
        image = Image.open(self.folder("test_leaves") / "game" / "textures" / "block" / "test_leaves.png").convert("RGBA")
        self.assertEqual(image.getpixel((0, 0))[3], 0)
        self.assertEqual(image.getpixel((1, 0))[3], 255)

    def test_colour_outside_the_roles_ramp_fails(self):
        self.write(Path("blocks") / "test_log" / "texture.py", LOG_SCRIPT.replace('"bark", (x + y) % 3', '"bark", 5'))
        with self.assertRaises(Exception):
            blocks.build_block(self.root, "test_log")


class CheckTest(BlockTest):
    def test_built_block_is_clean(self):
        blocks.build_block(self.root, "test_log")
        warnings = []
        self.assertEqual(blocks.check_block(self.root, "test_log", warnings), [])

    def test_unbuilt_block_and_bad_card_are_problems(self):
        self.assertTrue(blocks.check_block(self.root, "test_log"))       # textures not built
        self.write(Path("blocks") / "test_log" / "block.toml", LOG.replace('model = "cube_column"', 'model = "stairs"'))
        problems = blocks.check_block(self.root, "test_log")
        self.assertTrue(any("stairs" in p for p in problems), problems)

    def test_cli_check_and_build_take_a_block(self):
        out = io.StringIO()
        with redirect_stdout(out):
            self.assertEqual(cli.main(["--root", str(self.root), "build", "test_log"]), 0)
            self.assertEqual(cli.main(["--root", str(self.root), "check", "test_log"]), 0)
        self.assertIn("0 problem(s) in 1 block(s)", out.getvalue())


class ViewsTest(BlockTest):
    def test_views_follow_the_kind_and_the_neighbours(self):
        self.assertEqual(blocks.views(blocks.read_card(self.root, "test_log")),
                         list(blocks.KIND_VIEWS["cube_column"]) + ["beside"])
        self.assertNotIn("beside", blocks.views(blocks.read_card(self.root, "test_leaves")))

    def test_views_are_written_once_built_and_removed_without_textures(self):
        views = self.folder("test_log") / blocks.VIEWS_FOLDER
        blocks.write_views(self.root, "test_log")
        self.assertFalse(views.exists() and any(views.iterdir()))       # nothing built yet
        blocks.build_block(self.root, "test_log")
        blocks.write_views(self.root, "test_log")
        self.assertEqual(sorted(p.stem for p in views.glob("*.bbmodel")), sorted(blocks.views(blocks.read_card(self.root, "test_log"))))
        (self.folder("test_log") / "game" / "textures" / "block" / "test_log_top.png").unlink()
        blocks.write_views(self.root, "test_log")
        self.assertEqual(list(views.glob("*.bbmodel")), [])

    def test_no_vanilla_jar_degrades_to_the_checker(self):
        self.assertIsNone(vanilla.source(self.root))
        faces, jar = blocks.neighbour_faces(self.root, blocks.read_card(self.root, "test_log"))
        self.assertIsNone(jar)
        self.assertEqual(len(faces), 1)                                   # the neighbour is still placed


class PageTest(BlockTest):
    def setUp(self):
        super().setUp()
        blocks.build_block(self.root, "test_log")
        self.app = BlockApp(self.root, "test_log")

    def get(self, path, query=None):
        reply = self.app.handle("GET", path, query or {})
        self.assertEqual(reply.status, 200, reply.body[:200])
        return reply

    def test_page_and_info(self):
        self.assertIn(b"/block/main.js", self.get("/").body)
        info = json.loads(self.get("/api/info").body)
        self.assertEqual((info["pipeline"], info["stage"], info["stages"]), ("block", "texture", list(blocks.STAGES)))
        self.assertEqual(info["model"], "block.bbmodel")
        self.assertIn("beside.bbmodel", info["models"])
        self.assertEqual((info["variants"], info["animations"]), ([], []))

    def test_scene_texture_and_block(self):
        for view in ("block.bbmodel", "beside.bbmodel"):
            scene = json.loads(self.get("/api/scene", {"model": view}).body)
            self.assertTrue(scene["cubes"])
            self.assertTrue(self.get("/api/texture", {"model": view}).body.startswith(b"\x89PNG"))
        block = json.loads(self.get("/api/block").body)
        self.assertIsNone(block["jar"])
        self.assertEqual(block["missing"], ["spruce_log"])
        self.assertIn({"block": "test_log", "face": "up", "texture": "test_log_top", "rect": [16, 0, 32, 16]},
                      block["regions"])

    def test_textures_listed_and_served(self):
        block = json.loads(self.get("/api/block").body)
        self.assertEqual([(t["name"], t["faces"]) for t in block["textures"]],
                         [("test_log", ["north", "east", "south", "west"]), ("test_log_top", ["up", "down"])])
        self.assertEqual(block["size"], [16, 16, 16])
        self.assertTrue(self.get("/textures/test_log_top.png").body.startswith(b"\x89PNG"))
        self.assertEqual(self.app.handle("GET", "/textures/stone.png", {}).status, 404)

    def test_texel_note_keeps_texels_and_sketch(self):
        paint = [{"x": 3, "y": 4, "colour": "1d1a1c", "ramp": "fir_bark", "step": 0}]
        target = {"kind": "texel", "item": "test_log", "texels": [[3, 4], [4, 4]], "paint": paint}
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "darker", "stage": "texture", "target": target}).encode())
        self.assertEqual(reply.status, 201, reply.body)
        note = json.loads((self.folder("test_log") / "review" / "notes.json").read_text())["notes"][-1]
        self.assertEqual((note["target"]["item"], note["target"]["texels"], note["target"]["paint"]), ("test_log", [[3, 4], [4, 4]], paint))
        self.assertEqual(note["target"]["faces"], ["north", "east", "south", "west"])
        self.assertTrue(review._point_text(note).startswith("the texture test_log (north, east, south, west), texels (3, 4), (4, 4)"))
        for bad in ({**target, "item": "stone"}, {**target, "texels": [[16, 0]]}):
            reply = self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "x", "target": bad}).encode())
            self.assertEqual(reply.status, 400, bad)

    def test_notes_and_ship(self):
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "lighter rings", "camera": {"yaw": 45, "pitch": 30}}).encode())
        self.assertEqual(reply.status, 201, reply.body)
        (self.folder("test_log") / "review" / "waiting").write_text("", encoding="utf-8")   # the agent listens
        event = json.loads(self.app.handle("POST", "/api/events", {}, b'{"kind": "ship"}').body)
        self.assertEqual((event["kind"], event["stage"], event["open_notes"]), ("ship", "texture", [1]))

    def test_review_folder_helpers(self):
        folder = self.folder("test_log")
        self.assertTrue(review.is_block(folder))
        self.assertEqual(review.asset_folder(self.root, "test_log"), folder)
        self.assertEqual(review.stages_of(folder), blocks.STAGES)
        self.assertEqual(review.model_folder(folder), folder / blocks.VIEWS_FOLDER)


if __name__ == "__main__":
    unittest.main()
