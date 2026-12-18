"""Vanilla's assets read at run time from a client jar on this computer (vanilla.py): finding the jar, an item's
sprite through its definition and model, the ignored cache, and the review page's use of them."""
import io
import json
import os
import subprocess
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest import mock

from PIL import Image

import helpers  # noqa: F401  (puts the tools on sys.path)
from brutalvanilla import vanilla


def png(colour) -> bytes:
    out = io.BytesIO()
    Image.new("RGBA", (16, 16), colour).save(out, "PNG")
    return out.getvalue()


def fake_jar(path: Path) -> Path:
    """A client jar with a few items: plain (beef), drawn by a condition (goat_horn), a block's (stone)."""
    files = {
        "textures/item/stick.png": png((120, 80, 40, 255)),
        "textures/item/beef.png": png((200, 40, 40, 255)),
        "textures/item/goat_horn.png": png((220, 220, 200, 255)),
        "items/beef.json": {"model": {"type": "minecraft:model", "model": "minecraft:item/beef"}},
        "items/goat_horn.json": {"model": {"type": "minecraft:condition", "property": "minecraft:using_item",
                                           "on_false": {"type": "minecraft:model", "model": "minecraft:item/goat_horn"},
                                           "on_true": {"type": "minecraft:model", "model": "minecraft:item/tooting"}}},
        "items/stone.json": {"model": {"type": "minecraft:model", "model": "minecraft:block/stone"}},
        "models/item/beef.json": {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/beef"}},
        "models/item/goat_horn.json": {"parent": "minecraft:item/horn"},
        "models/item/horn.json": {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/goat_horn"}},
        "models/item/generated.json": {"parent": "builtin/generated"},
        "models/block/stone.json": {"parent": "minecraft:block/cube_all", "textures": {"all": "minecraft:block/stone"}},
    }
    with zipfile.ZipFile(path, "w") as z:
        for name, data in files.items():
            z.writestr(vanilla.ASSETS + name, data if isinstance(data, bytes) else json.dumps(data))
    return path


class Vanilla(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name) / "repo"
        self.root.mkdir()
        self.jar = fake_jar(Path(self.tmp.name) / "client.jar")
        env = mock.patch.dict(os.environ, {vanilla.JAR_ENV: str(self.jar)})
        env.start()
        self.addCleanup(env.stop)
        self.addCleanup(self.tmp.cleanup)

    def test_the_version_is_the_game_kits(self):
        self.assertEqual(vanilla.version(self.root), vanilla.DEFAULT_VERSION)
        (self.root / "game").mkdir()
        (self.root / "game" / "gradle.properties").write_text("minecraft_version=27.1\n")
        self.assertEqual(vanilla.version(self.root), "27.1")

    def test_the_jar_named_is_the_only_one_tried(self):
        self.assertEqual(vanilla.source(self.root), self.jar)
        with mock.patch.dict(os.environ, {vanilla.JAR_ENV: str(self.root / "none.jar")}):
            self.assertIsNone(vanilla.source(self.root))
            self.assertIsNone(vanilla.item_sprite(self.root, "beef"))

    def test_without_the_variable_loom_and_the_launcher_are_tried(self):
        home = Path(self.tmp.name) / "home"
        with mock.patch.dict(os.environ, {vanilla.JAR_ENV: ""}):
            places = vanilla.candidates(self.root, home)
            self.assertEqual(places[0], home / ".gradle" / "caches" / "fabric-loom" / "26.3" / "minecraft-client.jar")
            self.assertIn(home / ".minecraft" / "versions" / "26.3" / "26.3.jar", places)
            self.assertIsNone(vanilla.source(self.root, home))
            launcher = home / ".minecraft" / "versions" / "26.3"
            launcher.mkdir(parents=True)
            fake_jar(launcher / "26.3.jar")
            self.assertEqual(vanilla.source(self.root, home), launcher / "26.3.jar")

    def test_an_items_sprite_through_its_definition_and_model(self):
        self.assertEqual(vanilla.item_texture(self.root, "beef"), "item/beef")
        self.assertEqual(vanilla.item_texture(self.root, "goat_horn"), "item/goat_horn")   # a condition's first, a parent's layer
        self.assertIsNone(vanilla.item_texture(self.root, "stone"))      # a block's item has no flat sprite
        self.assertIsNone(vanilla.item_texture(self.root, "bison_steak"))
        self.assertEqual(Image.open(io.BytesIO(vanilla.item_sprite(self.root, "beef"))).getpixel((0, 0)), (200, 40, 40, 255))

    def test_files_read_are_kept_in_the_ignored_cache(self):
        vanilla.item_sprite(self.root, "beef")
        cached = self.root / ".cache" / "vanilla" / "26.3" / "textures" / "item" / "beef.png"
        self.assertTrue(cached.is_file())
        self.assertIsNotNone(vanilla.read(self.root, "textures/item/beef.png"))

    def test_the_cache_is_ignored_by_git(self):
        repo = Path(__file__).resolve().parents[1]
        ignored = subprocess.run(["git", "check-ignore", "-q", str(vanilla.CACHE / "26.3" / "textures" / "item" / "beef.png")],
                                 cwd=repo, check=False).returncode
        self.assertEqual(ignored, 0)

    def test_paths_out_of_the_assets_are_refused(self):
        for path in ("../secret.png", "/etc/passwd", "textures//x.png", ""):
            self.assertIsNone(vanilla.read(self.root, path), path)
        self.assertIsNone(vanilla.item_texture(self.root, "../beef"))


if __name__ == "__main__":
    unittest.main()
