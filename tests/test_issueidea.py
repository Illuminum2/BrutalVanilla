"""The idea file written from a mob or item issue's form (the GitHub Action idea-from-issue)."""
import shutil
import tempfile
import unittest
from pathlib import Path

from helpers import ROOT

from brutalvanilla import issueidea, items, workflow

URL = "https://github.com/o/r/issues/30"
STEAK = (ROOT / "tests" / "issues" / "198-meat_steak.md").read_text(encoding="utf-8")   # issue #198's body


def form(**changes) -> str:
    """An issue body as GitHub writes a filled Mob (owner) form."""
    answers = {"Name": "Rhinoceros", "Id": "rhinoceros", "Real animal": "White rhinoceros (Ceratotherium simum)",
               "Where it lives": "Dry savanna and open grassland", "Rig": "quadruped", "Tier": "signature",
               "Size in blocks": "length 3.2, height 1.7, width 1.2", "Vanilla neighbours": "ravager, cow",
               "Forms": "old: a long worn front horn, greyer skin",
               "Coats": "muddy_red: dried red mud; near waterholes",
               "What it does": "Grazes in small groups and charges when\ncornered.",
               "Animations wanted": "walk, idle (grazing), charge.",
               "References": "https://en.wikipedia.org/wiki/White_rhinoceros"}
    answers.update(changes)
    return "\n\n".join(f"### {label}\n\n{value}" for label, value in answers.items())


class IssueIdea(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        shutil.copytree(ROOT / "rigs", self.root / "rigs")
        (self.root / "backlog").mkdir()

    def test_a_filled_form_writes_an_idea_claim_can_read(self):
        comment = issueidea.run(self.root, form(), "Rhinoceros (rhinoceros)", URL)
        self.assertIn("https://github.com/o/r/blob/main/backlog/rhinoceros.md", comment)
        path = self.root / "backlog" / "rhinoceros.md"
        text = path.read_text(encoding="utf-8")
        self.assertTrue(text.startswith(f"# Rhinoceros\n\nIssue: {URL}\n\n```toml\n"))
        _, fields = workflow.read_idea(path)
        self.assertEqual((fields["id"], fields["rig"], fields["tier"]), ("rhinoceros", "quadruped", "signature"))
        self.assertEqual(fields["size"], {"length": 3.2, "height": 1.7, "width": 1.2})
        self.assertEqual(fields["neighbours"], ["ravager", "cow"])
        self.assertEqual(fields["forms"], {"old": "a long worn front horn, greyer skin"})
        self.assertEqual(fields["coats"], {"muddy_red": "dried red mud; near waterholes"})
        self.assertNotIn("variants", fields)
        self.assertIn("Grazes in small groups and charges when\ncornered.", text)
        self.assertIn("Animations wanted, in order of importance: walk, idle (grazing), charge.\n", text)
        self.assertIn("- <https://en.wikipedia.org/wiki/White_rhinoceros>\n", text)
        self.assertEqual(issueidea.run(self.root, form(), "Rhinoceros (rhinoceros)", URL), "")    # an edit: done

    def test_optional_fields_left_empty(self):
        issueidea.run(self.root, form(Forms="_No response_", Coats="_No response_", References="_No response_"),
                      "", URL)
        _, fields = workflow.read_idea(self.root / "backlog" / "rhinoceros.md")
        self.assertNotIn("forms", fields)
        self.assertNotIn("coats", fields)

    def test_an_ecotype(self):
        issueidea.run(self.root, form(**{"Ecotype of": "rhinoceros", "Id": "woolly_rhinoceros"}), "", URL)
        _, fields = workflow.read_idea(self.root / "backlog" / "woolly_rhinoceros.md")
        self.assertEqual(fields["ecotype_of"], "rhinoceros")

    def test_an_older_form_with_variants(self):
        body = form(Forms="_No response_", Coats="_No response_").replace(
            "### Vanilla neighbours", "### Variants\n\nwoolly: shaggy brown fur; cold steppes\n\n### Vanilla neighbours")
        issueidea.run(self.root, body, "", URL)
        _, fields = workflow.read_idea(self.root / "backlog" / "rhinoceros.md")
        self.assertEqual(fields["variants"], {"woolly": "shaggy brown fur; cold steppes"})

    def test_problems_are_listed_and_nothing_written(self):
        comment = issueidea.run(self.root, form(**{"Tier": "rare", "Size in blocks": "big", "Rig": "snake",
                                                   "What it does": "_No response_"}), "", URL)
        self.assertIn("What it does: missing", comment)
        self.assertFalse((self.root / "backlog" / "rhinoceros.md").exists())
        comment = issueidea.run(self.root, form(**{"Tier": "rare", "Size in blocks": "big", "Rig": "snake"}), "", URL)
        for problem in ("Tier: 'rare'", "Size in blocks:", "Rig: 'snake'"):
            self.assertIn(problem, comment)
        self.assertFalse((self.root / "backlog" / "rhinoceros.md").exists())

    def test_an_existing_idea_gets_the_link(self):
        idea = self.root / "backlog" / "otter.md"
        idea.write_text("# Otter\n\n```toml\nid = \"otter\"\n```\n", encoding="utf-8")
        comment = issueidea.run(self.root, "Made by hand, no form.", "Otter (otter)", URL)
        self.assertIn("Linked the existing idea `backlog/otter.md`", comment)
        self.assertTrue(idea.read_text(encoding="utf-8").startswith(f"# Otter\n\nIssue: {URL}\n\n```toml"))
        self.assertEqual(issueidea.run(self.root, "Made by hand, no form.", "Otter (otter)", URL), "")

    def test_no_form_and_no_id(self):
        self.assertIn("no id to make one from", issueidea.run(self.root, "Just text", "An otter", URL))

    def issue(self, number, body, title="Rhinoceros (rhinoceros)", **changes):
        """An open mob issue as the GitHub API gives it."""
        return {"number": number, "title": title, "body": body, "author_association": "OWNER",
                "html_url": f"https://github.com/o/r/issues/{number}", **changes}

    def test_a_run_covers_every_open_mob_issue(self):
        issues = [self.issue(7, form()),
                  self.issue(8, form(Name="Otter", Id="otter"), "Otter (otter)"),
                  self.issue(9, form(Id="lynx", Tier="rare"), "Lynx (lynx)")]
        comments, changed = issueidea.sweep(self.root, issues, 8)
        self.assertEqual(sorted(comments), [7, 8])                   # 9 did not start the run: no complaint
        self.assertIn("backlog/rhinoceros.md", comments[7])
        self.assertTrue((self.root / "backlog" / "otter.md").is_file())
        self.assertFalse((self.root / "backlog" / "lynx.md").exists())
        self.assertEqual(issueidea.subject(changed), "Backlog: ideas from #7, #8")
        comments, changed = issueidea.sweep(self.root, issues, 9)    # the next run, started by 9
        self.assertEqual(list(comments), [9])
        self.assertIn("Tier: 'rare'", comments[9])
        self.assertEqual(issueidea.subject(changed), "")

    def test_a_run_skips_strangers_and_pull_requests(self):
        issues = [self.issue(7, form(), author_association="NONE"),
                  self.issue(8, form(Name="Otter", Id="otter"), "Otter (otter)", pull_request={})]
        self.assertEqual(issueidea.sweep(self.root, issues, 7), ({}, []))
        self.assertEqual(list((self.root / "backlog").iterdir()), [])
        comments, changed = issueidea.sweep(self.root, [self.issue(7, form())], 7)
        self.assertEqual(issueidea.subject(changed), "Backlog: Rhinoceros (rhinoceros), from #7")

    def test_the_form_and_the_converter_agree(self):
        labels = [line.split("label:", 1)[1].strip()
                  for line in (ROOT / ".github" / "ISSUE_TEMPLATE" / "1-mob.yml").read_text(encoding="utf-8").splitlines()
                  if line.strip().startswith("label:")]
        self.assertEqual(labels, list(issueidea.FIELDS))


def item_form(**changes) -> str:
    """An issue body as GitHub writes a filled Item (owner) form; a change to None leaves the field out."""
    answers = {"Name": "Pelt", "Id": "pelt", "What": "A flat fur pelt: the material for warm clothing",
               "Vanilla neighbours": "leather, rabbit_hide", "Parts": "icon", "Held": "_No response_",
               "Drawing": "A flat stretched pelt seen from the fur side.", "Members": "_No response_",
               "What it is": "One drawing; each member takes its mob's coat ramps.",
               "References": "https://minecraft.wiki/w/Leather"}
    answers.update(changes)
    return "\n\n".join(f"### {label}\n\n{value}" for label, value in answers.items() if value is not None)


def section(text: str, heading: str) -> str:
    """The text under '### <heading>' or '## <heading>' up to the next heading of that level."""
    return text.split(f"{heading}\n\n", 1)[1].split("\n\n#", 1)[0].strip()


class ItemIssueIdea(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)

    def write(self, body, title="Pelt (pelt)") -> str:
        return issueidea.run(self.root, body, title, URL, kind="item")

    def test_the_steak_issue_writes_an_idea_claim_can_read(self):
        comment = self.write(STEAK, "Steak (meat_steak)")
        self.assertIn("https://github.com/o/r/blob/main/backlog/items/meat_steak.md", comment)
        path = self.root / "backlog" / "items" / "meat_steak.md"
        text = path.read_text(encoding="utf-8")
        self.assertTrue(text.startswith(f"# Steak\n\nIssue: {URL}\n\n```toml\n"))
        block, fields = workflow.read_idea(path)
        self.assertEqual(fields, {"id": "meat_steak", "name": "Steak", "what": section(STEAK, "### What"),
                                  "neighbours": ["beef", "cooked_beef"], "parts": ["icon"]})
        for heading in ("What it is", "Cut", "Members"):
            self.assertEqual(section(text, f"## {heading}"), section(STEAK, f"### {heading}"))
        self.assertLess(text.index("## Members"), text.index("## What it is"))     # "the colours above"
        self.assertIn("| grey_seal | `seal_steak` | `cooked_seal_steak` | near-black red, the darkest meat of the "
                      "set | 352°, 0.50, 0.20 |", text)
        self.assertTrue(text.endswith("## References\n\n- <https://minecraft.wiki/w/Food>\n"
                                      "- <https://en.wikipedia.org/wiki/Cut_of_meat>\n"))
        card = self.root / "items" / "meat_steak" / "item.toml"           # as claim writes it
        card.parent.mkdir(parents=True)
        card.write_text(workflow.item_card_text(block, "Tester"), encoding="utf-8")
        self.assertEqual(items.check_item(self.root, "meat_steak"), [])
        self.assertEqual(self.write(STEAK, "Steak (meat_steak)"), "")    # an edit: done

    def test_a_drawing_and_no_members(self):
        self.write(item_form())
        text = (self.root / "backlog" / "items" / "pelt.md").read_text(encoding="utf-8")
        self.assertIn("## Drawing\n\nA flat stretched pelt seen from the fur side.\n", text)
        self.assertNotIn("## Members", text)
        self.assertNotIn("held", workflow.read_idea(self.root / "backlog" / "items" / "pelt.md")[1])

    def test_held(self):
        self.write(item_form(Parts="held, icon", Held="handheld"))
        _, fields = workflow.read_idea(self.root / "backlog" / "items" / "pelt.md")
        self.assertEqual((fields["parts"], fields["held"]), (["icon", "held"], "handheld"))

    def test_problems_are_listed_and_nothing_written(self):
        comment = self.write(item_form(**{"What it is": "_No response_", "Parts": None}))
        self.assertIn("Parts: missing", comment)
        self.assertIn("What it is: missing", comment)
        for changes, problem in (({"Parts": "icon, held"}, "Held: give it when Parts has held"),
                                 ({"Held": "generated"}, "Held: give it when Parts has held"),
                                 ({"Parts": "placed"}, "Parts: 'placed' must be some of icon, held"),
                                 ({"Id": "Pelt"}, "Id: 'Pelt' must be snake_case")):
            self.assertIn(problem, self.write(item_form(**changes)))
        self.assertFalse((self.root / "backlog" / "items").exists())

    def test_an_existing_idea_gets_the_link(self):
        idea = self.root / "backlog" / "items" / "pelt.md"
        idea.parent.mkdir(parents=True)
        idea.write_text("# Pelt\n\n```toml\nid = \"pelt\"\n```\n", encoding="utf-8")
        self.assertIn("Linked the existing idea `backlog/items/pelt.md`", self.write("Made by hand."))
        self.assertTrue(idea.read_text(encoding="utf-8").startswith(f"# Pelt\n\nIssue: {URL}\n\n```toml"))

    def test_no_form_and_no_id(self):
        self.assertIn("Fill in the **Item (owner)** form", self.write("Just text", "A pelt"))

    def test_a_run_covers_mob_and_item_issues(self):
        shutil.copytree(ROOT / "rigs", self.root / "rigs")
        issue = lambda number, body, title, label: {"number": number, "title": title, "body": body,
                                                    "author_association": "OWNER", "labels": [{"name": label}],
                                                    "html_url": f"https://github.com/o/r/issues/{number}"}
        issues = [issue(198, STEAK, "Steak (meat_steak)", "item"), issue(7, form(), "Rhinoceros (rhinoceros)", "mob")]
        comments, changed = issueidea.sweep(self.root, issues, 198)
        self.assertEqual(sorted(comments), [7, 198])
        self.assertTrue((self.root / "backlog" / "items" / "meat_steak.md").is_file())
        self.assertTrue((self.root / "backlog" / "rhinoceros.md").is_file())
        self.assertEqual(issueidea.subject(changed), "Backlog: ideas from #7, #198")
        self.assertEqual(workflow.ideas(self.root, workflow.ITEM), ["meat_steak"])

    def test_the_form_and_the_converter_agree(self):
        labels = [line.split("label:", 1)[1].strip()
                  for line in (ROOT / ".github" / "ISSUE_TEMPLATE" / "7-item.yml").read_text(encoding="utf-8").splitlines()
                  if line.strip().startswith("label:")]
        self.assertEqual(labels, list(issueidea.ITEM_FIELDS))
        self.assertEqual(issueidea.ITEM_PARTS, items.OPEN_PARTS)
        self.assertEqual(issueidea.ITEM_HELD, tuple(items.HELD))


if __name__ == "__main__":
    unittest.main()
