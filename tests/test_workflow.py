"""next, claim and ship against temporary git repositories: a bare repository is the remote.
No network and no GitHub; the gh calls are replaced by a recorder (they are not tested)."""
import json
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from helpers import FEEDBACK, ROOT

from brutalvanilla import check, review, workflow

IDEA = """# {name}

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "{id}"
name = "{name}"
rig = "quadruped"
tier = "common"
real_animal = "Red fox (Vulpes vulpes)"
habitat = "Woods and field edges"
size = {{ length = 1.0, height = 0.7, width = 0.4 }}
neighbours = ["fox"]

[variants]
pale = "Paler fur, for cold places"
```

## What it does

Trots along hedges.
"""


def run(cwd, *args):
    subprocess.run(["git", *args], cwd=cwd, check=True, capture_output=True, text=True)


class Repos(unittest.TestCase):
    """A remote with two ideas, and two contributors' clones of it."""

    def setUp(self):
        self._dir = tempfile.TemporaryDirectory()
        self.addCleanup(self._dir.cleanup)
        top = Path(self._dir.name)
        self.remote = top / "remote.git"
        run(top, "init", "--bare", "-b", "main", str(self.remote))
        seed = top / "seed"
        seed.mkdir()
        run(seed, "init", "-b", "main")
        shutil.copytree(ROOT / "rigs", seed / "rigs")
        shutil.copytree(ROOT / "style" / "palettes", seed / "style" / "palettes")
        for name in ("animations.toml", "variants.toml"):
            shutil.copy(ROOT / "style" / name, seed / "style" / name)
        (seed / "backlog").mkdir()
        shutil.copy(ROOT / "backlog" / "TEMPLATE.md", seed / "backlog" / "TEMPLATE.md")
        for mob_id, name in (("red_fox", "Red fox"), ("badger", "Badger")):
            (seed / "backlog" / f"{mob_id}.md").write_text(IDEA.format(id=mob_id, name=name), encoding="utf-8")
        self.configure(seed)
        run(seed, "add", ".")
        run(seed, "commit", "-m", "seed")
        run(seed, "push", str(self.remote), "main")
        self.a, self.b = top / "a", top / "b"
        for clone in (self.a, self.b):
            run(top, "clone", str(self.remote), str(clone))
            self.configure(clone)
        self.gh = []
        patcher = mock.patch.object(workflow, "run_gh", lambda root, *args: self.gh.append(args) and False)
        patcher.start()
        self.addCleanup(patcher.stop)

    @staticmethod
    def configure(repo):
        run(repo, "config", "user.name", "Tester")
        run(repo, "config", "user.email", "tester@example.invalid")

    def branch(self, repo):
        return workflow.git(repo, "rev-parse", "--abbrev-ref", "HEAD").stdout.strip()

    def remote_branches(self):
        out = workflow.git(self.remote, "for-each-ref", "--format=%(refname)", "refs/heads/").stdout
        return sorted(out.split())


class Next(Repos):
    def test_lists_ideas_not_templates(self):
        self.assertEqual(workflow.free_ideas(self.a), ["badger", "red_fox"])

    def test_hides_claimed_ideas(self):
        workflow.claim(self.a, "red_fox")
        self.assertEqual(workflow.free_ideas(self.b), ["badger"])

    def test_no_remote(self):
        run(self.a, "remote", "remove", "origin")
        with self.assertRaisesRegex(workflow.WorkflowError, "there is no remote 'origin'"):
            workflow.free_ideas(self.a)


class Claim(Repos):
    def test_claim_makes_the_card_and_pushes_the_branch(self):
        self.assertEqual(workflow.claim(self.a, "red_fox"), "mob/red_fox")
        self.assertEqual(self.branch(self.a), "mob/red_fox")
        self.assertIn("refs/heads/mob/red_fox", self.remote_branches())
        self.assertFalse((self.a / "backlog" / "red_fox.md").exists())
        self.assertTrue((self.a / "mobs" / "red_fox" / "idea.md").exists())
        card = (self.a / "mobs" / "red_fox" / "mob.toml").read_text(encoding="utf-8")
        self.assertIn('stage = "concept"', card)
        self.assertIn('authors = ["Tester"]', card)
        self.assertEqual(check.check_mob(self.a, "red_fox"), [])
        self.assertEqual(self.gh[0][:2], ("pr", "create"))
        self.assertIn("--draft", self.gh[0])

    def test_claim_links_and_moves_the_issue(self):
        idea = self.a / "backlog" / "red_fox.md"
        text = idea.read_text(encoding="utf-8").replace("\n\n", "\n\nIssue: https://github.com/o/r/issues/7\n\n", 1)
        idea.write_text(text, encoding="utf-8")
        run(self.a, "commit", "-am", "issue")
        run(self.a, "push", "origin", "main")
        workflow.claim(self.a, "red_fox")
        self.assertTrue(self.gh[0][-1].endswith("Closes #7."))
        self.assertEqual(self.gh[1][:3], ("issue", "edit", "7"))
        self.assertIn("status: concept", self.gh[1])

    def test_claim_takes_the_concept_image_along(self):
        concepts = self.a / "backlog" / "concepts"
        concepts.mkdir()
        (concepts / "red_fox.png").write_bytes(b"png")
        run(self.a, "add", ".")
        run(self.a, "commit", "-m", "concept")
        run(self.a, "push", "origin", "main")
        workflow.claim(self.a, "red_fox")
        self.assertFalse((concepts / "red_fox.png").exists())
        self.assertEqual((self.a / "mobs" / "red_fox" / "concept.png").read_bytes(), b"png")

    def test_second_claim_after_fetch_is_refused(self):
        workflow.claim(self.a, "red_fox")
        with self.assertRaisesRegex(workflow.WorkflowError, "already claimed"):
            workflow.claim(self.b, "red_fox")
        self.assertEqual(self.branch(self.b), "main")

    def test_race_the_second_push_fails(self):
        """B looked before A pushed: its own push is the lock, and B is left as it was. (B is another
        person: two claims by one author in the same second would be the same commit, and git
        would take the second push as already done.)"""
        run(self.b, "config", "user.name", "Other")
        workflow.claim(self.a, "red_fox")
        with mock.patch.object(workflow, "claimed", lambda root, remote, kind=None: set()):
            with self.assertRaisesRegex(workflow.WorkflowError, "push of mob/red_fox was refused"):
                workflow.claim(self.b, "red_fox")
        self.assertEqual(self.branch(self.b), "main")
        self.assertTrue((self.b / "backlog" / "red_fox.md").exists())
        self.assertEqual(workflow.git(self.b, "branch", "--list", "mob/red_fox").stdout.strip(), "")

    def test_claim_in_a_worktree_of_its_own(self):
        """Each mob in its own worktree, made detached at the remote's main; a refused claim leaves it there."""
        tree = self.a / ".worktrees" / "red_fox"
        run(self.a, "worktree", "add", "--detach", str(tree), "origin/main")
        self.configure(tree)
        with self.assertRaisesRegex(workflow.WorkflowError, "no idea backlog/otter.md"):
            workflow.claim(tree, "otter")
        self.assertEqual(self.branch(tree), "HEAD")
        self.assertEqual(workflow.claim(tree, "red_fox"), "mob/red_fox")
        self.assertEqual(self.branch(tree), "mob/red_fox")
        self.assertEqual(self.branch(self.a), "main")

    def test_unknown_idea(self):
        with self.assertRaisesRegex(workflow.WorkflowError, "no idea backlog/otter.md"):
            workflow.claim(self.a, "otter")
        self.assertEqual(self.branch(self.a), "main")

    def test_uncommitted_changes(self):
        (self.a / "backlog" / "badger.md").write_text("changed", encoding="utf-8")
        with self.assertRaisesRegex(workflow.WorkflowError, "uncommitted changes"):
            workflow.claim(self.a, "red_fox")


class Ship(Repos):
    def setUp(self):
        super().setUp()
        workflow.claim(self.a, "red_fox")
        self.folder = self.a / "mobs" / "red_fox"
        self.feedback(FEEDBACK)

    def feedback(self, text):
        (self.a / "feedback").mkdir(exist_ok=True)
        (self.a / "feedback" / "red_fox.md").write_text(text, encoding="utf-8")

    def notes(self, notes=(), ship=True):
        events = [{"at": "2026-12-01T10:00:00Z", "kind": "ship", "open_notes": [], "stage": "animated"}] if ship else []
        data = {"events": events, "mob": "red_fox", "next": len(notes) + 1,
                "notes": [{"number": i + 1, "status": status} for i, status in enumerate(notes)]}
        (self.folder / "review").mkdir(exist_ok=True)
        (self.folder / "review" / "notes.json").write_text(json.dumps(data), encoding="utf-8")

    def test_refused_without_ship(self):
        self.notes(ship=False)
        with self.assertRaisesRegex(workflow.WorkflowError, "has not pressed Ship"):
            workflow.ship(self.a, "red_fox")

    def test_refused_with_open_notes(self):
        self.notes(["resolved", "open"])
        with self.assertRaisesRegex(workflow.WorkflowError, "note #2 is open"):
            workflow.ship(self.a, "red_fox")

    def test_refused_with_a_revert_request(self):
        self.notes(["resolved", "revert", "reverted"])
        with self.assertRaisesRegex(workflow.WorkflowError, "note #2 has a revert request") as refused:
            workflow.ship(self.a, "red_fox")
        self.assertNotIn("#3", str(refused.exception))                # reverted is closed

    def test_refused_during_a_detour_and_shipped_again_after_the_confirm(self):
        self.notes(["resolved"])
        path = self.folder / "review" / "notes.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        back = {"stage": "animated", "shipped": True}
        data["events"].append({"at": "2026-12-01T11:00:00Z", "kind": "reopen", "stage": "texture", "back": back})
        path.write_text(json.dumps(data), encoding="utf-8")
        with self.assertRaisesRegex(workflow.WorkflowError, "reopened stage 'texture'"):
            workflow.ship(self.a, "red_fox")
        data["events"].append({"at": "2026-12-01T12:00:00Z", "kind": "confirm", "stage": "texture", "back": back})
        path.write_text(json.dumps(data), encoding="utf-8")
        workflow.ship(self.a, "red_fox")                    # shipped again, without a second Ship

    def test_refused_when_check_fails(self):
        self.notes()
        card = self.folder / "mob.toml"
        card.write_text(card.read_text(encoding="utf-8").replace('tier = "common"', 'tier = "rare"'), encoding="utf-8")
        with self.assertRaisesRegex(workflow.WorkflowError, "field 'tier' is 'rare'"):
            workflow.ship(self.a, "red_fox")

    def test_refused_on_another_branch(self):
        self.notes()
        run(self.a, "switch", "main")
        with self.assertRaisesRegex(workflow.WorkflowError, "ship from the mob.s worktree on mob/red_fox"):
            workflow.ship(self.a, "red_fox")

    def test_ships(self):
        self.notes(["resolved"])
        workflow.ship(self.a, "red_fox")
        log = workflow.git(self.remote, "log", "--format=%s", "mob/red_fox").stdout.split("\n")
        self.assertEqual(log[:2], ["Ship red_fox", "Claim red_fox"])
        self.assertEqual(self.gh[-1], ("pr", "ready", "mob/red_fox"))
        shipped = json.loads(workflow.git(self.remote, "show", "mob/red_fox:mobs/red_fox/review/notes.json").stdout)
        self.assertIn("committed", shipped["events"][-1])                     # the agent cannot take it back now

    def test_ships_the_mobs_feedback(self):
        self.notes(["resolved"])
        (self.a / "feedback" / "red_fox-slow-preview.md").write_text("# Slow\n", encoding="utf-8")
        (self.a / "feedback" / "badger-other.md").write_text("# Other\n", encoding="utf-8")
        (self.a / "feedback" / "badger.md").write_text(FEEDBACK, encoding="utf-8")
        workflow.ship(self.a, "red_fox")
        shipped = workflow.git(self.remote, "show", "--name-only", "--format=", "mob/red_fox").stdout.split()
        self.assertIn("feedback/red_fox.md", shipped)
        self.assertIn("feedback/red_fox-slow-preview.md", shipped)
        self.assertNotIn("feedback/badger-other.md", shipped)
        self.assertNotIn("feedback/badger.md", shipped)

    def test_refused_without_the_feedback_note(self):
        self.notes(["resolved"])
        (self.a / "feedback" / "red_fox.md").unlink()
        with self.assertRaises(workflow.WorkflowError) as refused:
            workflow.ship(self.a, "red_fox")
        message = str(refused.exception)
        self.assertIn("feedback/red_fox.md is missing", message)
        for heading in workflow.FEEDBACK_HEADINGS:
            self.assertIn(f"'## {heading}'", message)
        self.assertIn("feedback/README.md", message)
        log = workflow.git(self.remote, "log", "--format=%s", "mob/red_fox").stdout.split("\n")
        self.assertEqual(log[0], "Claim red_fox")                            # nothing committed or pushed

    def test_refused_with_a_heading_missing_or_empty(self):
        self.notes(["resolved"])
        self.feedback(FEEDBACK.replace("## Tips and tricks", "## Tips"))
        with self.assertRaisesRegex(workflow.WorkflowError, "feedback/red_fox.md has no heading '## Tips and tricks'"):
            workflow.ship(self.a, "red_fox")
        self.feedback(FEEDBACK.replace("Nothing.\n", "").replace("None.\n", ""))
        with self.assertRaisesRegex(workflow.WorkflowError, "feedback/red_fox.md has nothing under "
                                    "'## What did not work', '## Problems found'"):
            workflow.ship(self.a, "red_fox")
        self.feedback(FEEDBACK.replace("Nothing.", "### Asides\n\nNothing."))     # a subheading is text under it
        workflow.ship(self.a, "red_fox")

    def test_an_update_ship_commits_the_changed_feedback_note(self):
        self.notes(["resolved"])
        workflow.ship(self.a, "red_fox")
        self.feedback(FEEDBACK + "\nThe walk took two rounds.\n")
        (self.folder / "behaviour.md").write_text("Trots along hedges.\n", encoding="utf-8")
        workflow.ship(self.a, "red_fox")
        changed = workflow.git(self.remote, "show", "--name-only", "--format=", "mob/red_fox").stdout.split()
        self.assertIn("feedback/red_fox.md", changed)
        self.assertIn("mobs/red_fox/behaviour.md", changed)


class Update(Repos):
    """A mob shipped and merged into main, then updated on a branch update/<id>-<n>."""

    def setUp(self):
        super().setUp()
        patcher = mock.patch.object(workflow, "gh_json", lambda root, *args: None)
        patcher.start()
        self.addCleanup(patcher.stop)
        workflow.claim(self.a, "red_fox")
        self.folder = self.a / "mobs" / "red_fox"
        (self.a / "feedback").mkdir(exist_ok=True)
        (self.a / "feedback" / "red_fox.md").write_text(FEEDBACK, encoding="utf-8")
        stages = ("concept", "model", "texture")
        events = [{"at": "2026-12-01T10:00:00Z", "kind": "stage_ok", "open_notes": [], "stage": s} for s in stages]
        events.append({"at": "2026-12-01T11:00:00Z", "kind": "ship", "open_notes": [], "stage": "animated"})
        data = {"events": events, "mob": "red_fox", "next": 1, "notes": []}
        (self.folder / "review").mkdir(exist_ok=True)
        (self.folder / "review" / "notes.json").write_text(json.dumps(data), encoding="utf-8")
        workflow.ship(self.a, "red_fox")
        self.merge("mob/red_fox")

    def merge(self, branch):
        """What the owner does on GitHub."""
        run(self.a, "switch", "main")
        run(self.a, "pull", "origin", "main")
        run(self.a, "merge", "--no-ff", "-m", f"Merge {branch}", f"origin/{branch}")
        run(self.a, "push", "origin", "main")

    def events(self):
        return json.loads((self.folder / "review" / "notes.json").read_text(encoding="utf-8"))["events"]

    def press_ship(self):
        path = self.folder / "review" / "notes.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        data["events"].append({"at": "2026-12-03T10:00:00Z", "kind": "ship", "open_notes": [], "stage": "animated"})
        path.write_text(json.dumps(data), encoding="utf-8")

    def test_update_takes_the_mob_back_to_just_before_ship(self):
        self.assertEqual(workflow.update(self.a, "red_fox", "A longer tail"), "update/red_fox-1")
        self.assertEqual(self.branch(self.a), "update/red_fox-1")
        self.assertIn("refs/heads/update/red_fox-1", self.remote_branches())
        last = self.events()[-1]
        self.assertEqual((last["kind"], last["text"]), ("update", "A longer tail"))
        done = review.progress(self.events())
        self.assertEqual(done["approved"], ["concept", "model", "texture"])          # the approvals stand
        self.assertFalse(done["shipped"])                                            # Ship is to be pressed again
        self.assertEqual(review.load_handling(self.folder)["events_seen"], len(self.events()))   # history
        create = self.gh[-1]
        self.assertEqual(create[:3], ("pr", "create", "--draft"))
        self.assertIn("Red fox (red_fox): update", create)
        log = workflow.git(self.remote, "log", "--format=%s", "update/red_fox-1").stdout.split("\n")
        self.assertEqual(log[0], "Start an update of red_fox")

    def test_ship_on_the_update_branch(self):
        workflow.update(self.a, "red_fox", "A longer tail")
        with self.assertRaisesRegex(workflow.WorkflowError, "has not pressed Ship"):
            workflow.ship(self.a, "red_fox")
        self.press_ship()
        workflow.ship(self.a, "red_fox")
        log = workflow.git(self.remote, "log", "--format=%s", "update/red_fox-1").stdout.split("\n")
        self.assertEqual(log[0], "Ship the update of red_fox")
        self.assertEqual(self.gh[-1], ("pr", "ready", "update/red_fox-1"))

    def test_one_open_update_at_a_time_then_the_next_number(self):
        workflow.update(self.a, "red_fox", "A longer tail")
        run(self.b, "switch", "main")
        run(self.b, "pull", "origin", "main")
        with self.assertRaisesRegex(workflow.WorkflowError, "open on update/red_fox-1; continue it"):
            workflow.update(self.b, "red_fox", "Darker fur")
        self.assertEqual(self.branch(self.b), "main")
        self.press_ship()
        workflow.ship(self.a, "red_fox")
        self.merge("update/red_fox-1")
        self.assertEqual(workflow.update(self.b, "red_fox", "Darker fur"), "update/red_fox-2")

    def squash(self, branch):
        """What the owner does on GitHub with a squash merge: one new commit on main, the branch left behind."""
        run(self.a, "switch", "main")
        run(self.a, "pull", "origin", "main")
        run(self.a, "merge", "--squash", f"origin/{branch}")
        run(self.a, "commit", "-m", f"{branch} (squashed)")
        run(self.a, "push", "origin", "main")

    def merged_pull(self, branch, into="main"):
        """gh as it answers once a pull request of the branch, at its current tip, was merged into a branch. Like gh,
        it lists the pull requests into every branch unless --base names one."""
        tip = workflow.git(self.remote, "rev-parse", branch).stdout.strip()

        def gh_json(root, *args):
            if args[:2] == ("pr", "list") and args[args.index("--head") + 1] == branch \
                    and ("--base" not in args or args[args.index("--base") + 1] == into):
                return [{"headRefOid": tip}]
            return []
        return mock.patch.object(workflow, "gh_json", gh_json)

    def shipped_update(self, reason):
        workflow.update(self.a, "red_fox", reason)
        self.press_ship()
        workflow.ship(self.a, "red_fox")

    def test_a_squash_merged_update_is_not_open(self):
        # #406: the branch's own commits never reach main, but its pull request was merged as it stands.
        self.shipped_update("A longer tail")
        self.squash("update/red_fox-1")
        run(self.b, "switch", "main")
        run(self.b, "pull", "origin", "main")
        with self.merged_pull("update/red_fox-1"):
            self.assertEqual(workflow.update(self.b, "red_fox", "Darker fur"), "update/red_fox-2")

    def test_an_update_merged_only_into_another_branch_stays_open(self):
        # The same tip, but main never received it.
        self.shipped_update("A longer tail")
        run(self.b, "switch", "main")
        run(self.b, "pull", "origin", "main")
        with self.merged_pull("update/red_fox-1", into="staging"):
            with self.assertRaisesRegex(workflow.WorkflowError, "open on update/red_fox-1; continue it"):
                workflow.update(self.b, "red_fox", "Darker fur")

    def test_a_squash_merged_update_counts_as_open_without_gh(self):
        self.shipped_update("A longer tail")
        self.squash("update/red_fox-1")
        run(self.b, "switch", "main")
        run(self.b, "pull", "origin", "main")
        with self.assertRaisesRegex(workflow.WorkflowError, "If it was merged, gh must be installed and logged in"):
            workflow.update(self.b, "red_fox", "Darker fur")

    def test_a_commit_after_the_squash_merge_keeps_the_update_open(self):
        self.shipped_update("A longer tail")
        with self.merged_pull("update/red_fox-1"):      # the tip gh knows as merged
            self.squash("update/red_fox-1")
            run(self.a, "switch", "update/red_fox-1")
            (self.folder / "later.txt").write_text("after the merge\n", encoding="utf-8")
            run(self.a, "add", ".")
            run(self.a, "commit", "-m", "Later work")
            run(self.a, "push", "origin", "update/red_fox-1")
            run(self.b, "switch", "main")
            run(self.b, "pull", "origin", "main")
            with self.assertRaisesRegex(workflow.WorkflowError, "open on update/red_fox-1; continue it"):
                workflow.update(self.b, "red_fox", "Darker fur")

    def test_refused_before_the_mob_is_merged(self):
        workflow.claim(self.a, "badger")
        with self.assertRaisesRegex(workflow.WorkflowError, "'badger' is not merged yet; it is in work on mob/badger"):
            workflow.update(self.a, "badger", "Anything")
        with self.assertRaisesRegex(workflow.WorkflowError, "there is no mob 'otter'"):
            workflow.update(self.a, "otter", "Anything")

    def test_refused_without_a_reason(self):
        with self.assertRaisesRegex(workflow.WorkflowError, "say what the update is for"):
            workflow.update(self.a, "red_fox", "  ")
        self.assertEqual(self.branch(self.a), "main")


class Status(Update):
    def text(self, repo, mob_id="red_fox"):
        return "\n".join(workflow.status(repo, mob_id))

    def test_merged(self):
        self.assertIn("red_fox: merged into main; nothing is in work", self.text(self.a))

    def test_a_squash_merged_update_leaves_nothing_in_work(self):
        self.shipped_update("A longer tail")
        self.squash("update/red_fox-1")
        with self.merged_pull("update/red_fox-1"):
            self.assertIn("red_fox: merged into main; nothing is in work", self.text(self.b))

    def test_an_open_update_elsewhere(self):
        workflow.update(self.a, "red_fox", "A longer tail")
        text = self.text(self.b)
        self.assertIn("an update is open on update/red_fox-1", text)
        self.assertIn("git worktree add .worktrees/red_fox update/red_fox-1", text)

    def test_on_the_update_branch(self):
        workflow.update(self.a, "red_fox", "A longer tail")
        text = self.text(self.a)
        self.assertIn("approved on the page: concept, model, texture; not shipped", text)
        self.assertIn("update started: A longer tail", text)
        self.assertIn("next: an update", text)

    def test_a_free_idea_then_a_fresh_claim(self):
        self.assertIn("badger: a free idea in backlog/", self.text(self.a, "badger"))
        workflow.claim(self.a, "badger")
        text = self.text(self.a, "badger")
        self.assertIn("claimed, in work on mob/badger", text)
        self.assertIn("next: stage 'concept' is in work: go on with the mob-concept skill", text)
        with self.assertRaisesRegex(workflow.WorkflowError, "no mob, item or idea 'otter'"):
            workflow.status(self.a, "otter")

    def test_open_notes_come_first(self):
        workflow.update(self.a, "red_fox", "A longer tail")
        path = self.folder / "review" / "notes.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        data["notes"].append({"number": 1, "status": "open", "stage": "model", "text": "Tail"})
        path.write_text(json.dumps(data), encoding="utf-8")
        self.assertIn("next: answer the open notes #1", self.text(self.a))


if __name__ == "__main__":
    unittest.main()
