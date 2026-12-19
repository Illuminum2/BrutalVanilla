"""Work discovery against GitHub issue and PR data."""
import json
import subprocess
import unittest
from unittest import mock

from helpers import ROOT
import work


def issue(number, *labels, owners=()):
    return dict(number=number, title="Task", state="open", body="Read the handoff",
                labels=[dict(name=name) for name in labels], html_url="https://example.org",
                assignees=[dict(login=name) for name in owners])


class WorkTest(unittest.TestCase):
    def test_collaboration_precedes_free_and_prs_never_count_as_issues(self):
        rows = [issue(375), issue(1, "collaboration", "status: free", owners=["lead"]),
                issue(2, "status: free"), issue(3, "status: free", owners=["busy"]),
                issue(4), dict(issue(5, "status: free"), pull_request={}, draft=True)]
        text = work.queue(rows)
        self.assertIn("Read the handoff", text)
        self.assertIn("#1 Task", text.split("Exclusive candidates")[0])
        self.assertIn("@lead", text)
        self.assertIn("#2 Task", text.split("Exclusive candidates")[1].split("Other issues")[0])
        other, prs = text.split("Other issues")[1].split("Open PRs")
        self.assertIn("#3 Task", other)
        self.assertIn("#4 Task", other)
        self.assertIn("Draft #5 Task", prs)
        self.assertEqual(text.count("#5 Task"), 1)

    def test_full_history_keeps_late_claims(self):
        comment = dict(created_at="today", user=dict(login="lead"), body="x" * 170 + " released B")
        self.assertIn("--full", work.detail(issue(1), [comment], False))
        self.assertIn("released B", work.detail(issue(1), [comment], True))

    @mock.patch("work.subprocess.run")
    def test_pages_and_failure(self, run):
        run.return_value.stdout = json.dumps([[issue(1)], [issue(2)]])
        self.assertEqual(work.fetch("issues"), [issue(1), issue(2)])
        run.return_value.stdout = json.dumps([issue(1)])
        self.assertEqual(work.fetch("issues/1"), [issue(1)])
        run.side_effect = subprocess.CalledProcessError(1, "gh")
        with self.assertRaisesRegex(SystemExit, "Cannot read GitHub"):
            work.fetch("issues")
