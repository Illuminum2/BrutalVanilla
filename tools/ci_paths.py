"""Classify repository paths for the Linux CI workflow."""
import re
import sys
import tomllib
from pathlib import Path


def dependent_assets(root, palettes, rigs):
    """Expand shared data edits only to cards that declare those inputs."""
    for family, card_name in (("mobs", "mob.toml"), ("items", "item.toml")):
        for path in (root / family).glob(f"*/{card_name}"):
            if not re.fullmatch(r"[a-z0-9_]+", path.parent.name):
                continue
            try:
                card = tomllib.loads(path.read_text(encoding="utf-8"))
            except (UnicodeDecodeError, tomllib.TOMLDecodeError):
                continue  # An edited malformed card is checked directly.
            names = card.get("palettes")
            rig = card.get("rig")
            if (
                isinstance(names, list) and any(isinstance(name, str) and name in palettes for name in names)
                or family == "mobs" and isinstance(rig, str) and rig in rigs
            ):
                yield family, path.parent.name


def classify(paths, full=False, root=Path(".")):
    # scenarios: the headless reference scenes in tests/ai_scenarios/, for what the runtime reads from plans
    scopes = dict(full=full, tests=full, behaviour=full, game=full, scenarios=full, drops=full)
    assets = {"mobs": set(), "items": set(), "blocks": set(), "previews": set()}
    palettes, rigs = set(), set()
    for path in paths:
        if path.startswith("docs/behaviour/"):
            scopes["behaviour"] = True
            continue
        if path in {
            "style/archetypes.toml", "style/conditions.toml", "style/places.toml", "style/profile.toml",
            "style/signals.toml", "style/sounds.toml", "style/sources.toml", "style/templates.toml",
        }:
            scopes.update(behaviour=True, game=True, scenarios=True)
            continue
        if path.startswith(("docs/", "feedback/", "backlog/", ".github/ISSUE_TEMPLATE/")) or path in {
            ".github/pull_request_template.md", "LICENSE",
        } or ("/" not in path and path.endswith(".md")):
            continue
        palette = re.fullmatch(r"style/palettes/([a-z0-9_]+)\.hex", path)
        if palette:
            palettes.add(palette[1])
            continue
        rig = re.fullmatch(r"rigs/([a-z0-9_]+)\.toml", path)
        if rig:
            rigs.add(rig[1])
            continue
        if path == "style/drops.toml":
            scopes["drops"] = True
            continue
        if path in {"tools/bb2java.py", "tools/brutalvanilla/bbmodel.py", "requirements.txt"}:
            scopes.update(tests=True, game=True)
        if path in {".github/workflows/check.yml", "tools/ground_plan.py", "tools/lab_species.py", "tools/behaviour_check.py",
                    "tools/swim_plan.py", "tools/air_threats_plan.py", "tools/flight_plan.py", "tools/flit_plan.py", "tools/climb_plan.py",
                    "tools/recovery_plan.py", "tools/ground_time.py", "tools/ground_season.py", "tools/rut_plan.py",
                    "tools/pastime_plan.py", "tools/threat_start.py", "tools/air_escape_plan.py", "tools/steps_plan.py",
                    "tools/ground_climb.py", "tools/hunt_plan.py"}:
            scopes.update(tests=True, behaviour=True, game=True, scenarios=True)
            continue
        if path in {"tools/ci_behaviour.py", "tools/ci_paths.py"}:
            scopes.update(tests=True, behaviour=True)
            continue
        if path.startswith("game/"):
            scopes.update(game=True, scenarios=True)
            continue
        if path == "tools/lab.py" or re.fullmatch(r"tests/ai_scenarios/[^/]+\.json", path):
            scopes.update(tests=True, game=True, scenarios=True)
            continue
        m = re.fullmatch(r"(mobs|items|blocks)/([a-z0-9_]+)/(.+)", path)
        if m:
            family, name, subpath = m.groups()
            if subpath.startswith(("review/", "preview/")) or subpath in {"idea.md", "behaviour.md"}:
                continue
            if family == "mobs" and (subpath == "behaviour.toml" or subpath.endswith(".play.json")):
                scopes.update(behaviour=True, game=True, scenarios=True)
                assets["previews"].add(name)
            else:
                assets[family].add(name)
                if family == "mobs":
                    if subpath.endswith(".bbmodel"):
                        scopes["game"] = True
                        assets["previews"].add(name)
                    # The cross-mob plan checker reads cards, model clips, and play data.
                    if subpath == "mob.toml" or subpath.endswith(".bbmodel"):
                        scopes["behaviour"] = True
            continue
        # Tools, tests, and other shared changes run tool tests, not the catalog.
        # Keep the complete rebuild available on demand for cross-cutting changes.
        scopes["tests"] = True
    if palettes or rigs:
        for family, name in dependent_assets(root, palettes, rigs):
            assets[family].add(name)
    if "bison" in assets["mobs"]:
        scopes["game"] = True
    return scopes, assets


if __name__ == "__main__":
    scopes, assets = classify(
        filter(None, sys.stdin.buffer.read().decode("utf-8", "surrogateescape").split("\0")),
        full="--full" in sys.argv[1:],
    )
    scopes["python"] = any(scopes[k] for k in ("tests", "behaviour", "drops")) or bool(assets["mobs"] or assets["items"])
    for key, value in scopes.items():
        print(f"{key}={str(value).lower()}")
    for key, ids in assets.items():
        print(f"{key}={' '.join(sorted(ids))}")
