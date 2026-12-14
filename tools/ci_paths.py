"""Classify repository paths for the Linux CI workflow."""
import re
import sys


def classify(paths, full=False):
    scopes = dict(full=full, tests=full, behaviour=full, game=full)
    assets = {"mobs": set(), "items": set(), "blocks": set()}
    for path in paths:
        if path.startswith("docs/behaviour/") or path == "style/profile.toml":
            scopes["behaviour"] = True
            continue
        if path.startswith(("docs/", "feedback/", "backlog/", ".github/ISSUE_TEMPLATE/")) or path in {
            ".github/pull_request_template.md", "LICENSE",
        } or ("/" not in path and path.endswith(".md")):
            continue
        if path == "tools/behaviour_check.py":
            scopes.update(tests=True, behaviour=True)
            continue
        if path.startswith("game/"):
            scopes["game"] = True
            continue
        m = re.fullmatch(r"(mobs|items|blocks)/([a-z0-9_]+)/(.+)", path)
        if m:
            family, name, subpath = m.groups()
            if subpath.startswith("review/") or subpath in {"idea.md", "behaviour.md"}:
                continue
            if family == "mobs" and subpath == "behaviour.toml":
                scopes["behaviour"] = True
            elif family == "mobs" and subpath.endswith(".play.json"):
                scopes["game"] = True
                scopes["behaviour"] = True
            else:
                assets[family].add(name)
                if family == "mobs":
                    if name == "bison":
                        scopes["game"] = True
                    # The cross-mob plan checker reads cards, model clips, and play data.
                    if subpath == "mob.toml" or subpath.endswith(".bbmodel"):
                        scopes["behaviour"] = True
            continue
        # Unclassified/shared changes: retain conservative full coverage.
        scopes.update(full=True, tests=True, behaviour=True, game=True)
    return scopes, assets


if __name__ == "__main__":
    scopes, assets = classify(
        filter(None, sys.stdin.buffer.read().decode("utf-8", "surrogateescape").split("\0")),
        full="--full" in sys.argv[1:],
    )
    for key, value in scopes.items():
        print(f"{key}={str(value).lower()}")
    for key, ids in assets.items():
        print(f"{key}={' '.join(sorted(ids))}")
