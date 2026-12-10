"""The drops table: its format, and its check against the mobs and the item families."""
import io
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

from helpers import ROOT
from brutalvanilla import cli, drops

TABLE = '''[bison]
meat = ["steak"]
other = ["pelt"]

[cattle]
meat = ["steak"]
vanilla = ["leather"]

[goblin]
nothing = true
'''
STEAK = '''id = "meat_steak"
name = "Steak"
what = "Steak"
neighbours = []
palettes = []
parts = ["icon"]
stage = "concept"
authors = ["A"]
tools = "t"
ids = "{source}_steak"
mob_axis = "source"

[axes.source]
bison = {}
cattle = {}
'''


class Drops(unittest.TestCase):
    """A temporary repository with a mob, two mob ideas, the steak family claimed and the pelt an idea."""

    def setUp(self):
        self._dir = tempfile.TemporaryDirectory()
        self.addCleanup(self._dir.cleanup)
        self.root = Path(self._dir.name)
        (self.root / "mobs" / "bison").mkdir(parents=True)
        self.write("backlog/cattle.md", "# Cattle\n")
        self.write("backlog/goblin.md", "# Goblin\n")
        self.write("backlog/items/pelt.md", "# Pelt\n")
        self.write("items/meat_steak/item.toml", STEAK)
        self.write(drops.TABLE, TABLE)

    def write(self, path, text: str) -> None:
        path = self.root / path
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8", newline="\n")

    def edit(self, path, old: str, new: str) -> None:
        text = (self.root / path).read_text(encoding="utf-8")
        self.assertIn(old, text)
        self.write(path, text.replace(old, new))

    def run_check(self):
        warnings = []
        return drops.check_drops(self.root, warnings), warnings

    def assertWarns(self, text: str) -> None:
        problems, warnings = self.run_check()
        self.assertEqual(problems, [])
        self.assertTrue(any(text in line for line in warnings), f"no '{text}' in {warnings}")

    def assertProblem(self, text: str) -> None:
        problems, _ = self.run_check()
        self.assertTrue(any(text in line for line in problems), f"no '{text}' in {problems}")

    def test_clean(self):
        self.assertEqual(self.run_check(), ([], []))

    def test_families_of_an_entry(self):
        self.assertEqual(drops.families({"meat": ["steak", "ribs"], "other": ["pelt"], "vanilla": ["leather"]}),
                         ["meat_steak", "meat_ribs", "pelt"])

    def test_missing_table_is_a_warning(self):
        (self.root / drops.TABLE).unlink()
        self.assertWarns("style/drops.toml: missing")

    def test_bad_toml(self):
        self.write(drops.TABLE, "[bison\n")
        self.assertProblem("is not valid TOML")

    def test_unknown_key(self):
        self.edit(drops.TABLE, "nothing = true", "nothing = true\ncount = 2")
        self.assertProblem("[goblin] has 'count'")

    def test_a_list_of_ids(self):
        self.edit(drops.TABLE, 'vanilla = ["leather"]', 'vanilla = "leather"')
        self.assertProblem("[cattle] vanilla is 'leather'")
        self.edit(drops.TABLE, 'vanilla = "leather"', 'vanilla = ["Leather"]')
        self.assertProblem("[cattle] vanilla is ['Leather']")

    def test_an_id_twice(self):
        self.edit(drops.TABLE, 'other = ["pelt"]', 'other = ["pelt", "pelt"]')
        self.assertProblem("[bison] other names an id twice")

    def test_nothing_must_be_said(self):
        self.edit(drops.TABLE, "nothing = true", "")
        self.assertProblem("[goblin] drops nothing. Write nothing = true")
        self.edit(drops.TABLE, "[goblin]", "[goblin]\nmeat = []")
        self.assertProblem("[goblin] drops nothing")

    def test_nothing_with_drops(self):
        self.edit(drops.TABLE, "nothing = true", 'nothing = true\nvanilla = ["bone"]')
        self.assertProblem("[goblin] has drops and nothing = true")

    def test_nothing_is_true(self):
        self.edit(drops.TABLE, "nothing = true", "nothing = false")
        self.assertProblem("[goblin] nothing is False")

    def test_a_mob_without_an_entry(self):
        self.write("backlog/heron.md", "# Heron\n")
        self.assertWarns("mob 'heron' has no entry")

    def test_an_entry_that_is_no_mob(self):
        self.edit(drops.TABLE, "[goblin]", "[dragon]\nnothing = true\n\n[goblin]")
        self.assertWarns("[dragon] is no mob")

    def test_a_drop_no_item_makes(self):
        self.edit(drops.TABLE, 'other = ["pelt"]', 'other = ["pelt", "horn"]')
        self.assertWarns("[bison] drops horn, which no item makes")
        self.edit(drops.TABLE, 'meat = ["steak"]\nother', 'meat = ["steak", "ribs"]\nother')
        self.assertWarns("[bison] drops meat_ribs, which no item makes")

    def test_a_value_whose_mob_does_not_drop_the_family(self):
        self.edit(drops.TABLE, 'meat = ["steak"]\nvanilla', "vanilla")
        self.assertWarns("items/meat_steak/item.toml: [axes.source] has 'cattle', but style/drops.toml [cattle] "
                         "does not drop meat_steak")

    def test_a_left_out_value_counts_as_none(self):
        self.edit("items/meat_steak/item.toml", "cattle = {}\n", "cattle = {}\n\n[combinations]\ncattle = false\n")
        self.assertWarns("[cattle] drops meat_steak, but items/meat_steak/item.toml has no 'cattle' in "
                         "[axes.source]")

    def test_a_drop_the_family_has_no_value_for(self):
        self.edit("items/meat_steak/item.toml", "cattle = {}\n", "")
        self.assertWarns("[cattle] drops meat_steak, but items/meat_steak/item.toml has no 'cattle'")

    def test_a_family_without_mob_axis_is_not_compared(self):
        self.edit("items/meat_steak/item.toml", 'mob_axis = "source"\n', "")
        self.edit("items/meat_steak/item.toml", "cattle = {}\n", "")
        self.assertEqual(self.run_check(), ([], []))

    def test_check_all_runs_it(self):
        self.edit(drops.TABLE, "nothing = true", "nothing = 1")
        out = io.StringIO()
        with redirect_stdout(out):
            self.assertEqual(cli.main(["--root", str(self.root), "check", "--all"]), 1)
        self.assertIn("style/drops.toml: [goblin] nothing is 1", out.getvalue())


class Repository(unittest.TestCase):
    def test_the_table_reads(self):
        self.assertEqual(drops.check_drops(ROOT), [])


if __name__ == "__main__":
    unittest.main()
