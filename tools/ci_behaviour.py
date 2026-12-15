"""Compare plans against the PR base, using each revision's own checker."""
import subprocess
import sys
from collections import Counter
from pathlib import Path

from behaviour_check import ROOT, Card, load_toml, plan_ids


def warnings(root):
    result = subprocess.run([sys.executable, "tools/behaviour_check.py", "check"],
                            cwd=root, stdout=subprocess.PIPE, text=True)
    if result.returncode:
        print(result.stdout)
        raise SystemExit(result.returncode)
    found = Counter(line for line in result.stdout.splitlines() if line.startswith("warning: "))
    # Use the same selection rule on both revisions, including the first PR adding this check.
    for mob in plan_ids(root):
        folder = root / "mobs" / mob
        card = Card(folder)
        for mode, targets in load_toml(folder / "behaviour.toml")["profile"]["moves"].items():
            for gait, speed in targets.items():
                selected = card.gait_for(targets, speed)
                if selected != gait:
                    found[f"{mob}: profile.moves.{mode}.{gait} selects {selected}"] += 1
    return found


def regressions(base, root):
    # A new mob may arrive before its first plan.
    for mob in sorted(set(plan_ids(base)) - set(plan_ids(root))):
        if (root / "mobs" / mob / "mob.toml").exists():
            yield f"error: mobs/{mob} lost its behaviour.toml"
    yield from (warnings(root) - warnings(base)).elements()


if __name__ == "__main__":
    problems = list(regressions(Path(sys.argv[1]), ROOT))
    print(f"Behaviour: {len(plan_ids(ROOT))} plans, {len(problems)} regressions")
    for problem in problems:
        print("    " + problem)
    sys.exit(bool(problems))
