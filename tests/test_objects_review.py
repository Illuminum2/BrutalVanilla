"""The objects review bridge and server against the fake library process (tests/fixture/objects/fake_library.py)."""
import json
import sys
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path

from helpers import ROOT
from objects_bridge import BridgeError, ObjectBridge
from objects_review import Definitions, Review, fresh_seed, serve

FIXTURE = ROOT / "tests" / "fixture" / "objects"
FAKE = [sys.executable, str(FIXTURE / "fake_library.py")]
BIG_SEED = "9007199254740993"           # 2^53 + 1: a JavaScript number would round it


def fir(seed="482917362", age=0.65, **environment):
    return {"definition": "aoa:fir", "seed": seed, "age": age, "environment": environment}


class BridgeTests(unittest.TestCase):
    def setUp(self):
        self.bridge = ObjectBridge(FAKE, timeout=3)
        self.addCleanup(self.bridge.close)
        self.tmp = Path(tempfile.mkdtemp())

    def test_batch_round_trip(self):
        results = self.bridge.generate([fir(), fir(age=0.25), {"definition": "aoa:mixed_boulder", "seed": "7",
                                                               "environment": {}}])
        self.assertEqual([r["ok"] for r in results], [True, True, True])
        self.assertEqual(results[0]["object"]["meta"]["seed"], "482917362")
        self.assertGreater(len(results[0]["object"]["blocks"]), len(results[1]["object"]["blocks"]))
        self.assertEqual(results[2]["object"]["branches"], [])

    def test_structured_error_per_object(self):
        ok, bad = self.bridge.generate([fir(), {"definition": "aoa:nothing", "seed": "1", "environment": {}}])
        self.assertTrue(ok["ok"])
        self.assertEqual(bad, {"ok": False, "error": {"code": "unknown_definition",
                                                       "message": "no definition aoa:nothing", "path": "definition"}})

    def test_malformed_response_is_an_error_and_the_next_batch_works(self):
        with self.assertRaises(BridgeError) as caught:
            self.bridge.generate([fir(fake="garbage")])
        self.assertEqual(caught.exception.error["code"], "malformed_response")
        self.assertTrue(self.bridge.generate([fir()])[0]["ok"])

    def test_crash_restarts_and_retries_once(self):
        results = self.bridge.generate([fir(fake="crash_once", marker=str(self.tmp / "crashed"))])
        self.assertTrue(results[0]["ok"])
        self.assertEqual(self.bridge.restarts, 1)

    def test_hang_restarts_and_retries_once(self):
        self.bridge.timeout = 1
        self.assertTrue(self.bridge.generate([fir(fake="hang_once", marker=str(self.tmp / "hung"))])[0]["ok"])
        self.assertEqual(self.bridge.restarts, 1)

    def test_crashing_twice_fails_the_batch(self):
        with self.assertRaises(BridgeError) as caught:
            self.bridge.generate([fir(fake="crash")])
        self.assertEqual(caught.exception.error["code"], "process_lost")
        self.assertIn("crashing as asked", caught.exception.error["message"])
        self.assertTrue(self.bridge.generate([fir()])[0]["ok"])

    def test_a_crash_says_why_even_when_its_last_words_come_late(self):
        late = ("import os, sys, time; sys.stdin.readline(); os.close(1); time.sleep(0.2); "
                "sys.stderr.write('late words\\n'); sys.stderr.flush(); os._exit(3)")
        bridge = ObjectBridge([sys.executable, "-c", late], timeout=3)
        self.addCleanup(bridge.close)
        with self.assertRaises(BridgeError) as caught:
            bridge.generate([fir()])
        self.assertIn("it exited (exit code 3: late words)", caught.exception.error["message"])

    def test_big_seed_survives(self):
        self.assertEqual(self.bridge.generate([fir(seed=BIG_SEED)])[0]["object"]["meta"]["seed"], BIG_SEED)


class ServerTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.bridge = ObjectBridge(FAKE, timeout=3)
        cls.server = serve(Review(cls.bridge, Definitions(FIXTURE / "definitions")), 0)
        cls.url = f"http://127.0.0.1:{cls.server.server_address[1]}"
        threading.Thread(target=cls.server.serve_forever, daemon=True).start()

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()
        cls.bridge.close()

    def post(self, path, body) -> tuple[str, dict]:
        request = urllib.request.Request(self.url + path, json.dumps(body).encode(), method="POST")
        with urllib.request.urlopen(request) as reply:
            text = reply.read().decode()
        return text, json.loads(text)

    def test_definitions_and_page(self):
        with urllib.request.urlopen(self.url + "/api/definitions") as reply:
            listing = json.load(reply)
        self.assertIn({"id": "aoa:fir", "family": "tree"}, listing["definitions"])
        for page in ("/", "/?age=0.25"):
            with urllib.request.urlopen(self.url + page) as reply:
                self.assertIn(b"main.js", reply.read())
        with self.assertRaises(urllib.error.HTTPError):
            urllib.request.urlopen(self.url + "/../objects_review.py")

    def test_regenerate_then_replay_equals_grid_entry(self):
        _, batch = self.post("/api/batch", {"definition": "aoa:fir", "age": 0.65, "count": 9})
        self.assertEqual(len(batch["results"]), 9)
        self.assertEqual(len({r["input"]["seed"] for r in batch["results"]}), 9)
        chosen = batch["results"][4]
        _, replay = self.post("/api/replay", {"input": chosen["input"]})
        self.assertEqual(replay["results"][0]["object"], chosen["object"])

    def test_batch_with_given_seeds_keeps_them_at_another_age(self):
        _, first = self.post("/api/batch", {"definition": "aoa:fir", "age": 0.25, "count": 3})
        seeds = [r["input"]["seed"] for r in first["results"]] + [BIG_SEED]
        _, again = self.post("/api/batch", {"definition": "aoa:fir", "age": 1.0, "seeds": seeds})
        self.assertEqual([r["input"]["seed"] for r in again["results"]], seeds)
        self.assertEqual({r["input"]["age"] for r in again["results"]}, {1.0})
        with self.assertRaises(urllib.error.HTTPError):
            self.post("/api/batch", {"definition": "aoa:fir", "age": 1.0, "seeds": [12]})

    def test_boulder_has_no_age(self):
        _, batch = self.post("/api/batch", {"definition": "aoa:mixed_boulder", "age": 0.65, "count": 2})
        self.assertNotIn("age", batch["results"][0]["input"])

    def test_big_seed_end_to_end_as_text(self):
        text, replay = self.post("/api/replay", {"input": fir(seed=BIG_SEED)})
        self.assertIn(f'"seed": "{BIG_SEED}"', text)         # a string on the wire, never a number
        self.assertEqual(replay["results"][0]["object"]["meta"]["seed"], BIG_SEED)

    def test_fresh_seeds_are_longs(self):
        seeds = [int(fresh_seed()) for _ in range(200)]
        self.assertTrue(all(-2**63 <= s < 2**63 for s in seeds))
        self.assertTrue(any(abs(s) > 2**53 for s in seeds))


if __name__ == "__main__":
    unittest.main()
