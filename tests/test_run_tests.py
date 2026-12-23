"""The parallel test runner must never report a broken module as a success."""
import contextlib
import io
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

import run_tests  # noqa: E402

CASE = "import unittest\nclass T(unittest.TestCase):\n    def test_it(self):\n        self.assertTrue({})\n"


class RunTests(unittest.TestCase):
    def outcome(self, **modules):
        with tempfile.TemporaryDirectory() as folder, contextlib.redirect_stdout(io.StringIO()) as out:
            for name, text in modules.items():
                (Path(folder) / f"test_{name}.py").write_text(text, encoding="utf-8")
            return run_tests.main([], Path(folder)), out.getvalue()

    def test_all_pass(self):
        code, out = self.outcome(a=CASE.format(True), b=CASE.format(True))
        self.assertEqual((code, out), (0, "2 tests in 2 modules, all passed\n"))

    def test_one_failure_fails_the_run_and_is_shown(self):
        code, out = self.outcome(a=CASE.format(True), b=CASE.format(False))
        self.assertEqual(code, 1)
        self.assertIn("False is not true", out)
        self.assertIn("FAILED: test_b", out)

    def test_a_module_that_does_not_load_or_holds_no_test_fails(self):
        self.assertEqual(self.outcome(a="import nothing_of_the_sort")[0], 1)
        self.assertEqual(self.outcome(a="")[0], 1)
        self.assertEqual(self.outcome()[0], 1)


if __name__ == "__main__":
    unittest.main()
