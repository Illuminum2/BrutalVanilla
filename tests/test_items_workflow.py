"""next, claim, status and ship for items, against temporary git repositories as in test_workflow."""
import json
import unittest
from unittest import mock

from helpers import FEEDBACK, ROOT
from test_items import RAMPS, SCRIPT
from test_workflow import Repos, run

from brutalvanilla import items, workflow

IDEA = """# Knife

Issue: https://github.com/example/assets/issues/7

```toml
# Copy these into items/<id>/item.toml when you claim the idea.
id = "knife"
name = "Knife"
what = "A short blade for cutting meat and hide"
neighbours = ["shears"]
parts = ["icon", "held"]
held = "handheld"

[members]
flint_knife = {}
```

## What it is

A flint blade lashed to a wooden grip.
"""


class ItemRepos(Repos):
    """The remote of test_workflow with an item idea beside its mob ideas."""

    def setUp(self):
        super().setUp()
        folder = self.a / "backlog" / "items"
        folder.mkdir()
        (folder / "knife.md").write_text(IDEA, encoding="utf-8")
        (folder / "TEMPLATE.md").write_text((ROOT / "backlog" / "items" / "TEMPLATE.md").read_text(encoding="utf-8"),
                                            encoding="utf-8")
        for name, text in RAMPS.items():
            (self.a / "style" / "palettes" / f"{name}.hex").write_text(text, encoding="utf-8")
        run(self.a, "add", ".")
        run(self.a, "commit", "-m", "an item idea")
        run(self.a, "push", "origin", "main")
        run(self.b, "pull")
        patcher = mock.patch.object(workflow, "gh_json", lambda root, *args: None)
        patcher.start()
        self.addCleanup(patcher.stop)
        self.folder = self.a / "items" / "knife"

    def claim(self):
        return workflow.claim(self.a, "knife", kind=workflow.kind_of(self.a, "knife"))

    def make(self, stage="held"):
        """The claimed knife made: concept, ramps and sprite, built, with the card in the given stage."""
        card = (self.folder / "item.toml").read_text(encoding="utf-8")
        card = card.replace('stage = "concept"', f'stage = "{stage}"').replace(
            "palettes = []", 'palettes = ["test_wood", "test_flint"]')
        card = card.replace("[members]", '[roles]\nhandle = "test_wood"\nblade = "test_flint"\n\n[members]')
        (self.folder / "item.toml").write_text(card, encoding="utf-8")
        (self.folder / "concept.md").write_text("A flint blade on a wooden grip.\n", encoding="utf-8")
        (self.folder / "icon.py").write_text(SCRIPT, encoding="utf-8")
        items.build_item(self.a, "knife")

    def events(self, *kinds):
        data = {"events": [{"at": f"2026-12-01T1{i}:00:00Z", "kind": kind, "open_notes": [], "stage": stage}
                           for i, (kind, stage) in enumerate(kinds)], "mob": "knife", "next": 1, "notes": []}
        (self.folder / "review").mkdir(exist_ok=True)
        (self.folder / "review" / "notes.json").write_text(json.dumps(data), encoding="utf-8")


class Claim(ItemRepos):
    def test_an_id_is_an_items_by_its_idea(self):
        self.assertIs(workflow.kind_of(self.a, "knife"), workflow.ITEM)
        self.assertIs(workflow.kind_of(self.a, "red_fox"), workflow.MOB)

    def test_next_lists_items_apart_from_mobs(self):
        self.assertEqual(workflow.free_ideas(self.a, kind=workflow.ITEM), ["knife"])
        self.assertEqual(workflow.free_ideas(self.a), ["badger", "red_fox"])

    def test_claim_makes_the_branch_the_card_and_moves_the_idea(self):
        self.assertEqual(self.claim(), "item/knife")
        self.assertIn("refs/heads/item/knife", self.remote_branches())
        self.assertFalse((self.a / "backlog" / "items" / "knife.md").exists())
        self.assertTrue((self.folder / "idea.md").is_file())
        card = (self.folder / "item.toml").read_text(encoding="utf-8")
        self.assertIn('stage = "concept"\npalettes = []\nauthors = ["Tester"]', card)
        self.assertIn("[members]\nflint_knife = {}", card)
        self.assertEqual(items.check_item(self.a, "knife"), [])
        self.assertEqual(workflow.free_ideas(self.b, kind=workflow.ITEM), [])
        self.assertTrue(any("Closes #7" in " ".join(args) for args in self.gh))
        self.assertEqual(self.gh[1][:3], ("issue", "edit", "7"))
        self.assertIn("status: concept", self.gh[1])
        self.assertIn("@me", self.gh[1])

    def test_a_second_claim_is_refused(self):
        self.claim()
        with self.assertRaisesRegex(workflow.WorkflowError, "'knife' is already claimed \\(origin/item/knife\\)"):
            workflow.claim(self.b, "knife", kind=workflow.ITEM)

    def test_a_mob_claim_is_not_an_items(self):
        workflow.claim(self.a, "red_fox")
        self.assertEqual(workflow.free_ideas(self.b, kind=workflow.ITEM), ["knife"])


class Status(ItemRepos):
    def test_a_free_idea(self):
        self.assertEqual(workflow.status(self.a, "knife", kind=workflow.ITEM)[0],
                         "knife: a free idea in backlog/items/, not claimed yet")

    def test_the_stage_in_work_and_the_one_after_an_approval(self):
        self.claim()
        lines = workflow.status(self.a, "knife", kind=workflow.ITEM)
        self.assertEqual(lines[0], "knife: claimed, in work on item/knife")
        self.assertIn('card: stage = "concept"; approved on the page: nothing; not shipped', lines)
        self.assertIn("next: stage 'concept' is in work: write concept.md", lines[-1])
        self.events(("stage_ok", "concept"))
        self.assertIn("stage 'concept' is approved: commit and push it, then set the card's stage to 'icon' and "
                      "draw the sprite", workflow.status(self.a, "knife", kind=workflow.ITEM)[-1])


class Ship(ItemRepos):
    def setUp(self):
        super().setUp()
        self.claim()
        (self.a / "feedback").mkdir(exist_ok=True)

    def ready(self):
        self.make()
        self.events(("stage_ok", "concept"), ("stage_ok", "icon"), ("ship", "held"))
        (self.a / "feedback" / "knife.md").write_text(FEEDBACK, encoding="utf-8")

    def test_ships(self):
        self.ready()
        workflow.ship(self.a, "knife", kind=workflow.ITEM)
        files = workflow.git(self.remote, "ls-tree", "-r", "--name-only", "item/knife").stdout.split()
        self.assertIn("items/knife/game/textures/item/flint_knife.png", files)
        self.assertIn("items/knife/review/notes.json", files)
        self.assertIn("feedback/knife.md", files)
        self.assertEqual(workflow.git(self.a, "log", "-1", "--format=%s").stdout.strip(), "Ship knife")
        self.assertIn("shipped: the owner reviews", workflow.status(self.a, "knife", kind=workflow.ITEM)[-1])

    def test_refusals(self):
        self.make(stage="icon")
        self.events(("stage_ok", "concept"))
        refusals = workflow.ship_refusals(self.a, "knife", workflow.ITEM)
        self.assertIn("the card's stage is 'icon', not the item's last, 'held'; finish the stages first", refusals)
        self.assertTrue(any("has not pressed Ship" in r for r in refusals))
        self.assertTrue(any("feedback/knife.md is missing" in r for r in refusals))

    def test_not_from_another_branch(self):
        self.ready()
        run(self.a, "add", ".")
        run(self.a, "commit", "-m", "work")
        run(self.a, "switch", "main")
        with self.assertRaisesRegex(workflow.WorkflowError, "ship from the item's worktree on item/knife"):
            workflow.ship(self.a, "knife", kind=workflow.kind_of(self.a, "knife"))


if __name__ == "__main__":
    unittest.main()
