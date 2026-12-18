"""Vanilla Minecraft's own assets, read at run time from a client jar on this computer, never committed.

The review pages show vanilla's sprites and textures beside ours (an item's vanilla neighbours, the item a
member retextures). The repository never holds them: they are read from the game's client jar that a Fabric
build (Loom's cache) or the Minecraft launcher left on this computer, and each file read is kept under
.cache/vanilla/<version>/ (ignored), as it lies in the jar under assets/minecraft/.

The jar is $BRUTALVANILLA_MINECRAFT_JAR when that is set (and then nothing else is tried); otherwise the
first found of Loom's caches (~/.gradle and the game kit's own game/.gradle) and the launcher's versions
folder (macOS, Linux, Windows). The version is the game kit's minecraft_version (game/gradle.properties).

    vanilla.source(root)                  the jar read from, or None: nothing found
    vanilla.read(root, "textures/item/beef.png")   a file under assets/minecraft/, or None
    vanilla.texture(root, "item/beef")    a texture's PNG, or None
    vanilla.item_sprite(root, "beef")     an item's flat sprite (layer0 of its model), or None
"""
import functools
import json
import os
import zipfile
from pathlib import Path

JAR_ENV = "BRUTALVANILLA_MINECRAFT_JAR"
CACHE = Path(".cache") / "vanilla"
ASSETS = "assets/minecraft/"
DEFAULT_VERSION = "26.3"
NAMESPACE = "minecraft:"


def version(root: Path) -> str:
    """The game version the game kit targets (minecraft_version in game/gradle.properties)."""
    try:
        for line in (Path(root) / "game" / "gradle.properties").read_text(encoding="utf-8").splitlines():
            key, _, value = line.partition("=")
            if key.strip() == "minecraft_version" and value.strip():
                return value.strip()
    except OSError:
        pass
    return DEFAULT_VERSION


def candidates(root: Path, home: Path | None = None) -> list:
    """Every place a client jar of the version may lie, in the order they are tried: only $BRUTALVANILLA_MINECRAFT_JAR
    when it is set."""
    if os.environ.get(JAR_ENV):
        return [Path(os.environ[JAR_ENV])]
    home = Path(home or Path.home())
    v = version(root)
    found = []
    for gradle in (home / ".gradle", Path(root) / "game" / ".gradle"):
        found += [gradle / "caches" / "fabric-loom" / v / "minecraft-client.jar",
                  gradle / "loom-cache" / v / "minecraft-client.jar"]
    launchers = [home / "Library" / "Application Support" / "minecraft", home / ".minecraft"]
    if os.environ.get("APPDATA"):
        launchers.append(Path(os.environ["APPDATA"]) / ".minecraft")
    found += [launcher / "versions" / v / f"{v}.jar" for launcher in launchers]
    return found


@functools.lru_cache(maxsize=8)
def _names(jar: Path, stamp: int) -> frozenset:
    """The files in a jar (as of its file time stamp), empty if it is no zip."""
    try:
        with zipfile.ZipFile(jar) as z:
            return frozenset(z.namelist())
    except (OSError, zipfile.BadZipFile):
        return frozenset()


def _files(jar: Path) -> frozenset:
    try:
        return _names(jar, jar.stat().st_mtime_ns)
    except OSError:
        return frozenset()


def source(root: Path, home: Path | None = None) -> Path | None:
    """The first client jar there is that holds the game's assets, or None."""
    return next((path for path in candidates(root, home) if ASSETS + "textures/item/stick.png" in _files(path)), None)


def _safe(path: str) -> bool:
    parts = path.split("/")
    return bool(path) and not path.startswith("/") and all(p not in ("", ".", "..") for p in parts)


def read(root: Path, path: str, home: Path | None = None) -> bytes | None:
    """The file at assets/minecraft/<path> of the client jar, kept in .cache/vanilla/<version>/<path> once read;
    None when there is no jar or the jar has no such file."""
    if not _safe(path):
        return None
    cached = Path(root) / CACHE / version(root) / path
    if cached.is_file():
        return cached.read_bytes()
    jar = source(root, home)
    if jar is None or ASSETS + path not in _files(jar):
        return None
    try:
        with zipfile.ZipFile(jar) as z:
            data = z.read(ASSETS + path)
    except (OSError, KeyError, zipfile.BadZipFile):
        return None
    cached.parent.mkdir(parents=True, exist_ok=True)
    cached.write_bytes(data)
    return data


def _json(root: Path, path: str, home: Path | None) -> dict | None:
    data = read(root, path, home)
    try:
        return json.loads(data) if data is not None else None
    except ValueError:
        return None


def texture(root: Path, name: str, home: Path | None = None) -> bytes | None:
    """A texture's PNG by its name in a model ("item/beef", "minecraft:block/stone")."""
    return read(root, f"textures/{name.removeprefix(NAMESPACE)}.png", home)


def _first_model(node) -> str | None:
    """The first plain model an item definition's model tree names (the default of a condition or select)."""
    if not isinstance(node, dict):
        return None
    if isinstance(node.get("model"), str):
        return node["model"]
    for key in ("model", "fallback", "on_false", "on_true"):
        found = _first_model(node.get(key))
        if found:
            return found
    for case in node.get("cases") or node.get("entries") or []:
        found = _first_model(case.get("model") if isinstance(case, dict) else None)
        if found:
            return found
    return None


def item_texture(root: Path, item_id: str, home: Path | None = None) -> str | None:
    """The texture an item is drawn with in the inventory: layer0 of the first model its definition names,
    following the models' parents; None for an item without a flat sprite (a block's item) or one not found."""
    if not _safe(item_id):
        return None
    model = _first_model((_json(root, f"items/{item_id}.json", home) or {}).get("model"))
    for _ in range(8):
        if not model:
            return None
        data = _json(root, f"models/{model.removeprefix(NAMESPACE)}.json", home)
        if data is None:
            return None
        layer = (data.get("textures") or {}).get("layer0")
        if isinstance(layer, str) and not layer.startswith("#"):
            return layer.removeprefix(NAMESPACE)
        model = data.get("parent")
    return None


def item_sprite(root: Path, item_id: str, home: Path | None = None) -> bytes | None:
    """An item's flat sprite as PNG (item_texture), or None."""
    name = item_texture(root, item_id, home)
    return texture(root, name, home) if name else None
