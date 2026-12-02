"""Mob asset tools: python tools/assets.py check|preview|uvmap ... (see --help)."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from brutalvanilla.cli import main  # noqa: E402

if __name__ == "__main__":
    sys.exit(main())
