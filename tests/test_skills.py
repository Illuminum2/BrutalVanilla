"""The skills: Codex reads .agents/skills/, Claude Code .claude/skills/; both hold the same files.

Each pipeline (mobs, items, objects) has its own skills and guides, and none leads into another's."""
import re
import unittest
from pathlib import Path

from helpers import ROOT

SOURCE, COPY = ROOT / ".agents" / "skills", ROOT / ".claude" / "skills"
PIPELINES = {"mob": "mobs", "item": "items", "object": "objects"}    # a skill's prefix -> its folder of guides (docs/) and of assets
LINK = re.compile(r"\]\(([^)#\s]+)")


def files(folder):
    return {p.relative_to(folder).as_posix(): p.read_bytes() for p in folder.rglob("*") if p.is_file()}


class Skills(unittest.TestCase):
    def test_claude_copy_matches(self):
        self.assertEqual(files(COPY), files(SOURCE),
                         "copy .agents/skills/ to .claude/skills/ (docs/setup.md, step 8)")

    def test_front_matter(self):
        for skill in SOURCE.iterdir():
            text = (skill / "SKILL.md").read_text(encoding="utf-8")
            self.assertTrue(text.startswith(f"---\nname: {skill.name}\ndescription: "), skill.name)

    def test_named_for_a_pipeline(self):
        for skill in SOURCE.iterdir():
            self.assertIn(skill.name.split("-")[0], PIPELINES, f"{skill.name}: name a skill <pipeline>-<what>")

    def test_no_link_into_another_pipeline(self):
        """A pipeline's skills, guides and agent guide link no other pipeline's: its agent stays in it."""
        for prefix, folder in PIPELINES.items():
            own = [*SOURCE.glob(f"{prefix}-*/SKILL.md"), *(ROOT / "docs" / folder).rglob("*.md"),
                   ROOT / folder / "AGENTS.md"]
            others = [ROOT / kind / other for other in PIPELINES.values() if other != folder
                      for kind in ("docs", ".")]
            for path in filter(Path.is_file, own):
                for target in LINK.findall(path.read_text(encoding="utf-8")):
                    if not re.match(r"[a-z]+:", target):
                        linked = (path.parent / target).resolve()
                        self.assertFalse(any(linked.is_relative_to(o.resolve()) for o in others),
                                         f"{path.relative_to(ROOT).as_posix()} links {target}")


if __name__ == "__main__":
    unittest.main()
