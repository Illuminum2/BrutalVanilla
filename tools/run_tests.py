"""Run the tests in tests/, each module in its own process, and print only what failed.

python3 tools/run_tests.py [module ...]    such as test_gait; without one, all of them
"""
import os
import re
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def run(path: Path) -> tuple:
    """The module's exit code, how many tests it ran, and its output."""
    done = subprocess.run([sys.executable, "-m", "unittest", "discover", "-s", str(path.parent), "-p", path.name],
                          cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, encoding="utf-8", errors="replace")
    ran = re.search(r"^Ran (\d+) test", done.stdout, re.M)
    return done.returncode, int(ran[1]) if ran else 0, done.stdout


def main(names: list, folder: Path = ROOT / "tests") -> int:
    paths = [folder / f"{Path(name).stem}.py" for name in names] or list(folder.glob("test_*.py"))
    # The largest first, so that no long one is left running alone at the end.
    paths.sort(key=lambda p: -p.stat().st_size if p.exists() else 0)
    failed, total = [], 0
    with ThreadPoolExecutor(min(4, os.cpu_count() or 1)) as pool:
        for path, (code, ran, output) in zip(paths, pool.map(run, paths)):
            total += ran
            if code or not ran:    # a module without tests is a misspelt name or a broken file
                failed.append(path.stem)
                print(f"===== {path.stem}\n{output}", flush=True)
    print(f"{total} tests in {len(paths)} modules" + (f", FAILED: {' '.join(failed)}" if failed else ", all passed"))
    return 1 if failed or not paths else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
