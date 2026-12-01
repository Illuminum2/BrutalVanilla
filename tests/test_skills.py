"""The stage skills: Codex reads .agents/skills/, Claude Code .claude/skills/; both hold the same files."""
import unittest

from helpers import ROOT

SOURCE, COPY = ROOT / ".agents" / "skills", ROOT / ".claude" / "skills"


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


if __name__ == "__main__":
    unittest.main()
