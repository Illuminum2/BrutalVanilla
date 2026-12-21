import contextlib
import io
import json
import os
import re
import shutil
import signal
import tempfile
import threading
import time
import types
import unittest
import urllib.error
import urllib.request
from pathlib import Path
from unittest import mock

import numpy as np
from helpers import BEAR, BearCopy, element, layered_bear
from PIL import Image

from brutalvanilla import bbmodel, camera, cli, geometry, measure, play, preview, render, review, sketch


def run(args) -> str:
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        cli.main(args)
    return out.getvalue()


class Camera(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)

    def test_named_views_are_camera_angles(self):
        right, up, toward = render.view_basis("left")
        np.testing.assert_array_equal(toward, [-1, 0, 0])            # the camera on the mob's left
        right, up, toward = render.view_basis("top")
        np.testing.assert_array_equal(up, [0, 0, -1])                # the mob's front at the top of the image

    def test_markers_name_the_sides(self):
        self.assertEqual(render.visible_sides(render.view_basis("front")), ["front"])
        edges = render.edge_labels(render.view_basis("front"))
        self.assertEqual((edges["left"], edges["right"]), ("mob's right", "mob's left"))
        edges = render.edge_labels(render.view_basis("three_quarter"))
        self.assertEqual((edges["left"], edges["right"]), ("front", "mob's left"))
        self.assertEqual(render.edge_labels(render.view_basis("top"))["up"], "front")

    def test_camera_view_has_fixed_size_and_zoom(self):
        a = render.camera_view(self.model, "bear", 30, 20, 1.0)
        b = render.camera_view(self.model, "bear", 30, 20, 2.0)
        self.assertEqual(a.rgb.shape, (480, 640, 3))
        self.assertAlmostEqual(b.ppu, 2 * a.ppu)
        self.assertGreater((b.ids >= 0).sum(), 3 * (a.ids >= 0).sum())

    def test_side_shading_is_readable(self):
        self.assertGreaterEqual(render.shade(np.array([1.0, 0.0, 0.0])), 0.5)
        self.assertGreaterEqual(render.shade(np.array([0.0, -1.0, 0.0])), 0.5)
        self.assertEqual(render.shade(np.array([0.0, 1.0, 0.0])), 1.0)

    def test_shot_command_and_file(self):
        shot = camera.Shot(30, -20, 1.5, animation="walk", time=0.3, grid=True)
        self.assertEqual(shot.command("bear"),
                         "python tools/assets.py preview bear --camera 30,-20 --zoom 1.5 --animation walk "
                         "--time 0.3 --grid")
        self.assertEqual(shot.filename(), "camera_30_m20_1.5_walk_0.3.png")
        self.assertEqual(camera.Shot.from_dict(json.loads(json.dumps(shot.to_dict()))), shot)
        self.assertNotIn("over", shot.to_dict())                     # an animation alone is kept as before
        added = camera.Shot(30, -20, animation="whistle", time=0.3, over="lookout", standing=True, clock=2)
        self.assertEqual(added.command("bear"), "python tools/assets.py preview bear --camera 30,-20 "
                         "--animation whistle --time 0.3 --over lookout --standing --clock 2")
        self.assertEqual(added.filename(), "camera_30_m20_1_whistle_0.3_over_lookout_standing_clock_2.png")
        self.assertEqual(camera.Shot.from_dict(json.loads(json.dumps(added.to_dict()))), added)
        for bad in ({"yaw": 0, "pitch": 91}, {"yaw": "nan", "pitch": 0}, {"yaw": 0, "pitch": 0, "width": 9},
                    {"yaw": 0, "pitch": 0, "over": "walk"}, {"yaw": 0, "pitch": 0, "animation": "walk", "clock": -1}):
            with self.assertRaises(ValueError):
                camera.Shot.from_dict(bad)

    def test_preview_camera_writes_the_server_image(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        run(["--root", str(bear.root), "preview", "bear", "--camera", "30,20", "--animation", "walk",
             "--time", "0.3"])
        written = np.array(Image.open(bear.folder / "preview" / "work" / "camera_30_20_1_walk_0.3.png"))
        app = review.App(bear.root, "bear")
        reply = app.handle("GET", "/api/render", {"yaw": "30", "pitch": "20", "animation": "walk", "time": "0.3"})
        served = np.array(Image.open(io.BytesIO(reply.body)).convert("RGB"))
        np.testing.assert_array_equal(written, served)


class IdBuffer(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)
        cls.canvas = render.camera_view(cls.model, "bear", 0, 0)     # the front

    def test_pick_names_cube_face_and_texel(self):
        c = self.canvas
        ys, xs = np.nonzero(c.ids >= 0)
        hit = c.pick(int(xs[len(xs) // 2]), int(ys[len(ys) // 2]))
        self.assertEqual(hit["side"], "front")                       # the front view shows only front faces
        cube = next(q.cube for q in c.quads if q.cube.name == hit["cube"])
        u0, v0, u1, v1 = geometry.face_rects(cube)["north"]
        self.assertTrue(u0 <= hit["texel"][0] < u1 and v0 <= hit["texel"][1] < v1)

    def test_snout_and_parts(self):
        c = self.canvas
        found = {c.pick(x, y)["cube"] for y, x in zip(*np.nonzero(c.ids >= 0))}
        self.assertIn("snout", found)
        snout = next(c.pick(x, y) for y, x in zip(*np.nonzero(c.ids >= 0)) if c.pick(x, y)["cube"] == "snout")
        self.assertEqual(snout["part"], "body/head")
        self.assertAlmostEqual(snout["position"][2], -20)

    def test_background_is_nothing(self):
        self.assertIsNone(self.canvas.pick(1, 1))
        self.assertIsNone(self.canvas.pick(-5, 10_000))


class Measure(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)

    def test_model_numbers(self):
        lines = measure.model_report(self.model, "bear.bbmodel", {"length": 2.1, "height": 1.5, "width": 0.9})
        text = "\n".join(lines)
        self.assertIn("overall: 14 x 24 x 34 texels = 0.88 x 1.5 x 2.12 blocks", text)
        self.assertIn("card size: 0.9 x 1.5 x 2.1 blocks", text)
        self.assertIn("head / body (own cubes of the groups 'head' and 'body'): height 8/13", text)
        self.assertIn("front_leg_right      length 11", text)
        self.assertIn("cube snout: 4 x 3 x 4  from (-2, 14, -20) to (2, 17, -16)", text)

    def test_animation_numbers(self):
        walk = preview.find_animation(self.model, "bear", "walk")
        lines = measure.animation_report(self.model, walk, 8)
        self.assertEqual(lines, measure.animation_report(self.model, walk, 8))
        self.assertIn("0.30   tail                 (0, -10, 0)", lines)
        self.assertTrue(lines[-1].startswith("slide (feet moving over the ground while down) is measured for walk"))
        self.assertFalse(any("planted" in line for line in lines))

    def test_walk_contacts_at_a_stride(self):
        """The bear's walk from gait.walk: at its own stride the feet are down for the gait's
        duty and stay put; at a stride the swing does not match, they slide."""
        walk = preview.find_animation(self.model, "bear", "walk")
        def row(stride):
            lines = measure.animation_report(self.model, walk, 4, stride)
            return next(line.split() for line in lines if line.startswith("  hind_leg_left "))
        self.assertAlmostEqual(float(row(0.613)[2]), 0.65, places=2)    # duty
        self.assertLess(float(row(0.613)[3]), 0.3)                       # slide
        self.assertGreater(float(row(0.9)[3]), 0.3)

    def test_cli(self):
        out = run(["--root", str(BEAR.parents[2]), "measure", "bear", "--animation", "walk", "--frames", "4"])
        self.assertIn("animation.bear.walk: 1.2 s, loop; 4 frames every 0.3 s", out)


class Server(unittest.TestCase):
    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")

    def post(self, path, data):
        return self.app.handle("POST", path, {}, json.dumps(data).encode())

    def test_ids_are_validated(self):
        for bad in ("../bear", "Bear", "bear/..", "", "wolf"):
            with self.assertRaises(ValueError):
                review.App(self.bear.root, bad)
        for bad in ("../../x.bbmodel", "bear.json", "other.bbmodel"):
            reply = self.app.handle("GET", "/api/info", {"model": bad})
            self.assertEqual(reply.status, 400)

    def test_render_and_pick(self):
        reply = self.app.handle("GET", "/api/render", {"yaw": "0", "pitch": "0", "width": "320", "height": "240"})
        self.assertEqual((reply.status, reply.content_type), (200, "image/png"))
        self.assertEqual(Image.open(io.BytesIO(reply.body)).size, (320, 240))
        hit = json.loads(self.app.handle("GET", "/api/pick", {"yaw": "0", "pitch": "0", "x": "320",
                                                              "y": "260"}).body)
        self.assertEqual(hit["side"], "front")
        self.assertIsNone(json.loads(self.app.handle("GET", "/api/pick", {"yaw": "0", "pitch": "0", "x": "1",
                                                                          "y": "1"}).body))
        self.assertEqual(self.app.handle("GET", "/api/render", {"yaw": "0", "pitch": "120"}).status, 400)

    def test_notes_save_and_load(self):
        cam = {"yaw": 0, "pitch": 0}
        reply = self.post("/api/notes", {"text": "Snout shorter", "camera": cam, "pixel": [320, 260]})
        self.assertEqual(reply.status, 201)
        self.post("/api/notes", {"text": "Too dark overall", "camera": cam, "pixel": None, "stage": "texture"})
        raw = (self.bear.folder / "review" / "notes.json").read_bytes()
        self.assertTrue(raw.endswith(b"}\n") and b"\r" not in raw)
        data = json.loads(self.app.handle("GET", "/api/notes", {}).body)
        first, second = data["notes"]
        self.assertEqual((first["number"], first["stage"], first["model"]), (1, "animated", "bear.bbmodel"))
        self.assertEqual(first["point"]["side"], "front")
        part = first["point"]["part"].split("/")[-1]                 # what it turns about, for "pitch +10" and the like
        pivot = next(c.parent.origin for c in bbmodel.load(self.bear.folder / "bear.bbmodel").cubes
                     if c.parent is not None and c.parent.name == part)
        self.assertEqual(first["point"]["pivot"], list(pivot))
        self.assertIn(f"pivot ({', '.join(f'{c:g}' for c in pivot)})", "\n".join(review.note_text(first, "bear")))
        self.assertIsNone(second["point"])
        self.assertEqual(self.post("/api/notes/1", {"status": "resolved"}).status, 400)   # only the agent answers
        self.assertEqual(self.post("/api/notes/1", {"status": "accepted"}).status, 400)   # nothing to accept yet
        self.assertEqual(self.app.handle("DELETE", "/api/notes/2", {}).status, 200)
        data = review.load_notes(self.bear.folder)
        self.assertEqual([(n["number"], n["status"]) for n in data["notes"]], [(1, "open")])
        self.assertEqual(data["next"], 3)                       # numbers are never reused
        self.assertEqual(self.post("/api/notes", {"text": " ", "camera": cam}).status, 400)
        self.assertEqual(self.post("/api/notes/9", {"status": "open"}).status, 400)

    def test_events(self):
        self.post("/api/notes", {"text": "x", "camera": {"yaw": 0, "pitch": 0}})
        self.bear.listen()
        event = json.loads(self.post("/api/events", {"kind": "ship"}).body)
        self.assertEqual((event["kind"], event["stage"], event["open_notes"]), ("ship", "animated", [1]))
        self.assertEqual(self.post("/api/events", {"kind": "approve"}).status, 400)

    def test_refs_serve_only_images_of_that_folder(self):
        refs = self.bear.folder / "refs"
        refs.mkdir()
        Image.new("RGB", (4, 4)).save(refs / "side.png")
        (refs / "sources.json").write_text(json.dumps({"side.png": {"source": "https://example.org/a",
                                                                    "licence": "CC BY 4.0"}}))
        (refs / "notes.txt").write_text("secret")
        listed = json.loads(self.app.handle("GET", "/api/refs", {}).body)
        self.assertEqual(listed, [{"file": "side.png", "licence": "CC BY 4.0", "source": "https://example.org/a"}])
        self.assertEqual(self.app.handle("GET", "/refs/side.png", {}).content_type, "image/png")
        for bad in ("notes.txt", "sources.json", "../mob.toml", "..%2Fmob.toml"):
            self.assertEqual(self.app.handle("GET", "/refs/" + bad, {}).status, 404)
        self.assertEqual(self.app.handle("GET", "/api/../mob.toml", {}).status, 404)

    def test_notes_command(self):
        self.post("/api/notes", {"text": "Snout shorter", "camera": {"yaw": 30, "pitch": 20, "zoom": 2},
                                 "pixel": [320, 300]})
        root = ["--root", str(self.bear.root)]
        out = run(root + ["notes", "bear", "--render"])
        self.assertIn("#1  [animated]", out)
        self.assertIn("    Snout shorter", out)
        self.assertIn("re-render: python tools/assets.py preview bear --camera 30,20 --zoom 2", out)
        self.assertIn("at: part ", out)
        self.assertTrue((self.bear.folder / "preview" / "work" / "note_1.png").exists())
        with self.assertRaises(SystemExit) as refused:             # nothing changed yet
            run(root + ["notes", "bear", "--resolve", "1", "--reply", "Snout 4 -> 3 texels long"])
        self.assertIn("0/4096 px changed in the 64x64 region", str(refused.exception))
        self.bear.edit_model(shorten_snout)
        out = run(root + ["notes", "bear", "--resolve", "1", "--reply", "Snout 4 -> 3 texels long"])
        self.assertIn("resolved #1", out)
        self.assertIn("evidence: ", out)
        out = run(root + ["notes", "bear"])
        self.assertIn("0 open note(s)", out)
        self.assertIn("#1 resolved: Snout shorter", out)
        self.assertEqual(review.load_notes(self.bear.folder)["notes"][0]["reply"]["text"], "Snout 4 -> 3 texels long")

    def test_review_folder_does_not_upset_check(self):
        run(["--root", str(self.bear.root), "preview", "bear"])
        self.post("/api/notes", {"text": "x", "camera": {"yaw": 0, "pitch": 0}})
        out = run(["--root", str(self.bear.root), "check", "bear"])
        self.assertNotIn("review", out)

    def test_a_note_on_several_points(self):
        """Shift-clicks: the pixels of one view; one with nothing of the model is left out, as is a repeat."""
        reply = self.post("/api/notes", {"text": "These two", "camera": {"yaw": 0, "pitch": 0},
                                         "pixels": [[320, 260], [1, 1], [350, 300], [320, 260]]})
        note = json.loads(reply.body)
        self.assertEqual([p["pixel"] for p in note["points"]], [[320, 260], [350, 300]])
        self.assertEqual(note["point"], note["points"][0])
        self.assertEqual(note["points"][1]["cube"], "front_leg_left")
        text = "\n".join(review.note_text(note, "bear"))
        self.assertIn("at: 2 points, all meant together: 1. part ", text)
        self.assertIn("2. part body/front_leg_left, cube front_leg_left", text)
        self.assertIn("clicked pixels (320, 260), (350, 300)", text)
        with self.assertRaisesRegex(review.Unverified, "did not change around any of the clicked points"):
            review.resolve(self.bear.folder, 1, "done")
        self.bear.edit_model(shorten_snout)
        evidence = review.resolve(self.bear.folder, 1, "snout 4 -> 3 texels")["reply"]["evidence"]
        self.assertEqual([r["region"] for r in evidence["regions"]], [[288, 228, 352, 292], [318, 268, 382, 332]])
        self.assertGreater(evidence["regions"][0]["region_changed"], 0)
        self.assertIn("around the clicked points: 1. ", review.evidence_text(evidence))
        one = json.loads(self.post("/api/notes", {"text": "One", "camera": {"yaw": 0, "pitch": 0},
                                                  "pixels": [[320, 260], [1, 1]]}).body)
        self.assertNotIn("points", one)                         # a single point is kept as before
        self.assertEqual(self.post("/api/notes", {"text": "x", "camera": {"yaw": 0, "pitch": 0},
                                                  "pixels": [[1, 1]] * 21}).status, 400)

    def test_evidence_before_after_reopen_accept(self):
        self.post("/api/notes", {"text": "Snout shorter", "camera": {"yaw": 0, "pitch": 0}, "pixel": [320, 260]})
        before = self.bear.folder / "review" / "shots" / "note_1_before.png"
        self.assertTrue(before.is_file())
        self.assertEqual(self.app.handle("GET", "/shots/note_1_before.png", {}).content_type, "image/png")
        for bad in ("note_1_x.png", "../notes.json", "note_9_before.png"):
            self.assertEqual(self.app.handle("GET", "/shots/" + bad, {}).status, 404)
        with self.assertRaises(review.Unverified):
            review.resolve(self.bear.folder, 1, "done")
        self.bear.edit_model(shorten_snout)
        note = review.resolve(self.bear.folder, 1, "snout 4 -> 3 texels")
        evidence = note["reply"]["evidence"]
        self.assertGreater(evidence["region_changed"], 0)
        self.assertEqual(evidence["region"], [288, 228, 352, 292])
        self.assertEqual((evidence["region_pixels"], evidence["view_pixels"]), (4096, 640 * 480))
        self.assertNotIn("unverified", note["reply"])
        after = self.bear.folder / "review" / "shots" / "note_1_after.png"
        self.assertTrue(after.is_file())
        after_bytes = after.read_bytes()
        self.assertEqual(self.post("/api/notes/1", {"status": "open"}).status, 400)    # no reopen without words
        note = json.loads(self.post("/api/notes/1", {"status": "open", "text": "a texel more"}).body)
        self.assertEqual((note["status"], note["reply"]["text"], note["rounds"][0]["text"]),
                         ("open", "snout 4 -> 3 texels", "a texel more"))
        before2 = self.bear.folder / "review" / "shots" / "note_1_r2_before.png"
        self.assertEqual(before2.read_bytes(), after_bytes)                  # the answer's after is the round's before
        self.assertTrue(after.exists())                                          # round 1 keeps its pictures
        note = review.resolve(self.bear.folder, 1, "walk speed, no visible change", force=True)
        reply = note["rounds"][0]["reply"]
        self.assertIn("did not change", reply["unverified"])
        self.assertEqual(reply["evidence"]["region_changed"], 0)
        self.assertEqual(self.app.handle("GET", "/shots/note_1_r2_after.png", {}).content_type, "image/png")
        self.assertEqual(json.loads(self.post("/api/notes/1", {"status": "accepted"}).body)["status"], "accepted")
        self.assertEqual(self.post("/api/notes/1", {"status": "done"}).status, 400)
        self.app.handle("DELETE", "/api/notes/1", {})
        self.assertFalse(list((self.bear.folder / "review" / "shots").iterdir()))

    def test_general_notes_resolve_without_evidence(self):
        self.post("/api/notes", {"text": "Walk a bit slower", "camera": {"yaw": 0, "pitch": 0}})
        note = review.resolve(self.bear.folder, 1, "walk 1.2 -> 1.4 s")
        self.assertEqual(set(note["reply"]), {"at", "text"})
        self.assertFalse((self.bear.folder / "review" / "shots").exists())

    def test_wait_wakes_on_further_instructions(self):
        self.post("/api/notes", {"text": "x", "camera": {"yaw": 0, "pitch": 0}})
        review.resolve(self.bear.folder, 1, "done")
        timer = threading.Timer(0.1, lambda: self.post("/api/notes/1", {"status": "open", "text": "more"}))
        timer.start()
        self.addCleanup(timer.cancel)
        notes, events, _ = review.wait(self.bear.folder, 0.1, poll=0.02)
        self.assertEqual(([n["number"] for n in notes], events), ([1], []))


def shorten_snout(data):
    snout = element(data, "snout")
    snout["from"][2] += 1


class Concept(unittest.TestCase):
    """A claimed mob without a model: the page shows the card, the texts and the references."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        (self.bear.folder / "bear.bbmodel").unlink()
        self.bear.edit_card('stage = "animated"', 'stage = "concept"')
        self.bear.write("behaviour.md", "# Bear\n\nWanders.\n\n## Walk\n\n- slow\n\n```\n# not a heading\n```\n")
        refs = self.bear.folder / "refs"
        refs.mkdir()
        Image.new("RGB", (40, 30)).save(refs / "side.png")
        self.app = review.App(self.bear.root, "bear")

    def post(self, data):
        return self.app.handle("POST", "/api/notes", {}, json.dumps(data).encode())

    def test_starts_without_a_model(self):
        info = json.loads(self.app.handle("GET", "/api/info", {}).body)
        self.assertEqual((info["model"], info["models"], info["stage"]), (None, [], "concept"))
        concept = json.loads(self.app.handle("GET", "/api/concept", {}).body)
        self.assertEqual(concept["card"]["stage"], "concept")
        self.assertIn("## Walk", concept["docs"]["behaviour.md"])
        self.assertIsNone(concept["docs"]["idea.md"])
        (self.bear.folder / "mob.toml").unlink()
        with self.assertRaises(ValueError):
            review.App(self.bear.root, "bear")

    def test_notes_on_references_and_headings(self):
        note = json.loads(self.post({"text": "Use this for the hump", "target": {"kind": "ref", "file": "side.png",
                                                                               "pixel": [12, 7]}}).body)
        self.assertEqual((note["target"], note["model"], note["camera"], note["stage"]),
                         ({"kind": "ref", "file": "side.png", "pixel": [12, 7]}, None, None, "concept"))
        note = json.loads(self.post({"text": "Bears also amble", "target": {"kind": "heading", "file": "behaviour.md",
                                                                           "heading": "Walk"}}).body)
        self.assertEqual(note["target"]["heading"], "Walk")
        self.assertEqual(self.post({"text": "General", "camera": None}).status, 201)
        for bad in ({"kind": "ref", "file": "side.png", "pixel": [40, 0]},
                    {"kind": "ref", "file": "x.png", "pixel": [0, 0]},
                    {"kind": "heading", "file": "behaviour.md", "heading": "not a heading"},
                    {"kind": "heading", "file": "mob.toml", "heading": "Bear"}, {"kind": "model"}):
            self.assertEqual(self.post({"text": "x", "target": bad}).status, 400, bad)
        Image.new("RGB", (40, 30)).save(self.bear.folder / "refs" / "top.png")
        both = json.loads(self.post({"text": "Like these", "target": {"kind": "ref", "file": "side.png", "pixel": [12, 7]},
                                     "refs": [{"file": "top.png", "pixel": [1, 2]}, {"file": "side.png", "pixel": [12, 7]}],
                                     "view": {"tab": "concept", "ref": "enlarged"}}).body)
        self.assertEqual(both["refs"], [{"file": "top.png", "pixel": [1, 2]}])        # the target is not repeated
        text = "\n".join(review.note_text(both, "bear"))
        self.assertIn("    at: 2 points, all meant together: 1. reference image refs/side.png, pixel (12, 7); "
                      "2. reference image refs/top.png, pixel (1, 2)\n", text)
        self.assertIn("    where: reference images refs/side.png, refs/top.png, enlarged, on the Concept tab", text)
        self.assertEqual(self.post({"text": "x", "target": {"kind": "heading", "file": "behaviour.md", "heading": "Walk"},
                                    "refs": [{"file": "top.png", "pixel": [1, 2]}]}).status, 400)
        out = run(["--root", str(self.bear.root), "notes", "bear"])
        self.assertIn("at: reference image refs/side.png, pixel (12, 7)", out)
        self.assertIn('at: behaviour.md, heading "Walk"', out)
        self.assertEqual(review.resolve(self.bear.folder, 1, "hump 2 texels higher")["status"], "resolved")

    def test_summary_and_card_blocks(self):
        self.bear.write("behaviour.md", "# Bear\n\n## Summary\n\n- Ambles, head low.\n- Walk: lateral\n  sequence, 1.2 s.\n"
                                        "\n```\n## Summary\n```\n\n## Walk\n\n- not in the summary\n")
        concept = json.loads(self.app.handle("GET", "/api/concept", {}).body)
        self.assertEqual(concept["summary"], ["Ambles, head low.", "Walk: lateral sequence, 1.2 s."])
        self.assertEqual(review.summary("# Bear\n\nNo summary.\n"), [])
        note = json.loads(self.post({"text": "Add a sniff", "target": {"kind": "card", "table": "animations"}}).body)
        self.assertEqual(note["target"], {"kind": "card", "table": "animations"})
        for table in ("variants", "walk", "stage"):                 # no [variants] in this card; walk is not shown
            self.assertEqual(self.post({"text": "x", "target": {"kind": "card", "table": table}}).status, 400, table)
        self.assertIn("at: mob.toml, [animations]", run(["--root", str(self.bear.root), "notes", "bear"]))

    def test_german_texts_and_notes(self):
        self.assertEqual(json.loads(self.app.handle("GET", "/api/de", {}).body), {})
        review_dir = self.bear.folder / "review"
        review_dir.mkdir()
        (review_dir / "de.json").write_text(json.dumps({"Bear": "Bär", "bad": 3}), encoding="utf-8")
        self.assertEqual(json.loads(self.app.handle("GET", "/api/de", {}).body), {"Bear": "Bär"})
        (review_dir / "de.json").write_text("not json", encoding="utf-8")
        self.assertEqual(json.loads(self.app.handle("GET", "/api/de", {}).body), {})
        note = json.loads(self.post({"text": "Schnauze kürzer", "lang": "de"}).body)
        self.assertNotIn("lang", note)          # the page's language says nothing about the note's
        root = ["--root", str(self.bear.root)]
        out = run(root + ["notes", "bear", "--english", "1", "--text", "Shorter snout"])
        self.assertIn("#1 in English: Shorter snout", out)
        run(root + ["notes", "bear", "--english", "1", "--text", "Snout shorter by a texel"])
        note = review.load_notes(self.bear.folder)["notes"][0]
        self.assertEqual((note["text"], note["original"]), ("Snout shorter by a texel", "Schnauze kürzer"))
        self.assertIn("original: Schnauze kürzer", run(root + ["notes", "bear"]))
        with self.assertRaises(SystemExit):
            run(root + ["notes", "bear", "--english", "9", "--text", "x"])

    def test_approval_takes_the_cards_stage(self):
        self.bear.listen()
        event = json.loads(self.app.handle("POST", "/api/events", {}, b'{"kind": "stage_ok"}').body)
        self.assertEqual((event["kind"], event["stage"]), ("stage_ok", "concept"))
        self.assertIn("approved: stage 'concept'", run(["--root", str(self.bear.root), "notes", "bear"]))

    def test_the_model_appears_without_a_restart(self):
        shutil.copy(BEAR, self.bear.folder / "bear.bbmodel")
        info = json.loads(self.app.handle("GET", "/api/info", {}).body)
        self.assertEqual((info["model"], info["models"]), ("bear.bbmodel", ["bear.bbmodel"]))
        self.assertEqual(self.app.handle("GET", "/api/render", {"yaw": "0", "pitch": "0"}).status, 200)


class Variants(unittest.TestCase):
    def test_only_the_mobs_own_models(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        bear.write("mob.toml", bear.card() + '\n[variants]\ngrizzly = "Paler"\nmissing = "Not built yet"\n')
        for name in ("bear_grizzly.bbmodel", "bear_other.bbmodel", "wolf.bbmodel"):
            shutil.copy(BEAR, bear.folder / name)
        app = review.App(bear.root, "bear")
        info = json.loads(app.handle("GET", "/api/info", {"model": "bear_grizzly.bbmodel"}).body)
        self.assertEqual(info["models"], ["bear.bbmodel", "bear_grizzly.bbmodel"])
        self.assertEqual(sorted(info["stamps"]), info["models"])
        for bad in ("bear_other.bbmodel", "wolf.bbmodel", "bear_missing.bbmodel"):
            self.assertEqual(app.handle("GET", "/api/info", {"model": bad}).status, 400, bad)
        reply = app.handle("POST", "/api/notes", {}, json.dumps({"text": "paler", "model": "bear_grizzly.bbmodel",
                                                                 "camera": {"yaw": 0, "pitch": 0}}).encode())
        self.assertEqual(json.loads(reply.body)["model"], "bear_grizzly.bbmodel")

class Scene(unittest.TestCase):
    """What the browser's viewer draws: the server's own geometry, cube by cube, so both pictures agree."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.model = bbmodel.load(self.bear.folder / "bear.bbmodel")

    def get(self, path, query=None):
        reply = self.app.handle("GET", path, query or {})
        self.assertEqual(reply.status, 200, reply.body[:200])
        return reply

    @staticmethod
    def placed(scene_cubes, matrices=None):
        """Every face's corners through its cube's matrix (column-major), in the scene's order."""
        out = []
        for i, cube in enumerate(scene_cubes):
            flat = cube["matrix"] if matrices is None else matrices[16 * i:16 * i + 16]
            m = np.array(flat).reshape(4, 4).T
            for face in cube["faces"]:
                corners = np.array(face["corners"]).reshape(4, 3)
                out.append((np.c_[corners, np.ones(4)] @ m.T)[:, :3])
        return out

    @staticmethod
    def drawn(quads):
        return [q.points for q in quads if q.rect[2] > q.rect[0] and q.rect[3] > q.rect[1]]

    def test_scene_places_the_faces_the_renderer_draws(self):
        scene = json.loads(self.get("/api/scene").body)
        for got, want in zip(self.placed(scene["cubes"]), self.drawn(geometry.posed_quads(self.model)), strict=True):
            np.testing.assert_allclose(got, want, atol=1e-4)
        centre, radius = render.framing(geometry.posed_quads(self.model))
        np.testing.assert_allclose(scene["frame"]["centre"], centre)
        self.assertAlmostEqual(scene["frame"]["radius"], radius)
        self.assertEqual((scene["frame"]["header"], scene["frame"]["margin"]), (render.HEADER_HEIGHT, render.MARGIN))
        self.assertEqual(scene["shade"]["bottom"], render.BOTTOM)
        texture = Image.open(io.BytesIO(self.get("/api/texture").body))
        self.assertEqual(texture.size, (scene["texture"]["width"], scene["texture"]["height"]))
        np.testing.assert_array_equal(np.array(texture), render.texture_array(self.model, "bear"))

    def test_frames_use_the_renderers_sampler(self):
        scene = json.loads(self.get("/api/scene").body)
        frames = json.loads(self.get("/api/frames", {"animation": "walk", "fps": "30"}).body)
        walk = preview.find_animation(self.model, "bear", "walk")
        self.assertEqual((frames["fps"], frames["loop"], len(frames["times"])), (30, "loop", round(walk.length * 30)))
        i = 7
        self.assertAlmostEqual(frames["times"][i], 7 / 30)
        posed = geometry.posed_quads(self.model, geometry.pose_offsets(walk, frames["times"][i]))
        for got, want in zip(self.placed(scene["cubes"], frames["matrices"][i]), self.drawn(posed), strict=True):
            np.testing.assert_allclose(got, want, atol=1e-4)
        rear = json.loads(self.get("/api/frames", {"animation": "rear", "fps": "60"}).body)
        self.assertEqual(rear["times"][-1], rear["length"])                 # a once animation keeps its end
        for bad in ({"animation": "walk", "fps": "24"}, {"animation": "fly"}):
            self.assertEqual(self.app.handle("GET", "/api/frames", bad).status, 400)

    def test_cubes_carry_their_parts_pivot(self):
        # The rotation overlay sits at a part's pivot in the shown frame: each cube's matrix takes its pivot there,
        # also for a cube with a rotation of its own.
        def turn_snout(data):
            snout = next(e for e in data["elements"] if e["name"] == "snout")
            snout["rotation"], snout["origin"] = [0, 0, 22.5], [0, 15, -18]
        self.bear.edit_model(turn_snout)
        scene = json.loads(self.get("/api/scene").body)
        frames = json.loads(self.get("/api/frames", {"animation": "walk", "fps": "30"}).body)
        cubes = {c["name"]: (i, c) for i, c in enumerate(scene["cubes"])}

        def placed(name, frame=None):
            i, cube = cubes[name]
            flat = cube["matrix"] if frame is None else frames["matrices"][frame][16 * i:16 * i + 16]
            return (np.array(flat).reshape(4, 4).T @ np.r_[cube["pivot"], 1.0])[:3]

        np.testing.assert_allclose(placed("snout"), [0, 18, -10], atol=1e-4)
        np.testing.assert_allclose(placed("skull"), [0, 18, -10], atol=1e-4)
        np.testing.assert_allclose(placed("snout", 7), placed("skull", 7), atol=1e-4)

    def test_page_files_are_served(self):
        files = sorted(p.relative_to(review.PAGE).as_posix() for p in review.PAGE.rglob("*")
                       if p.suffix in (".html", ".js", ".css"))
        self.assertIn("mob/main.js", files)
        for path in ["/", *("/" + name for name in files)]:
            self.assertGreater(len(self.get(path).body), 100, path)
        for path, ctype in (("/", "text/html"), ("/mob/main.js", "text/javascript"), ("/core/review.css", "text/css")):
            self.assertTrue(self.get(path).content_type.startswith(ctype), path)

    def test_page_paths_out_of_the_folder_are_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            page = Path(tmp).resolve() / "page"           # as PAGE is: resolved
            (page / "core").mkdir(parents=True)
            (page / "index.html").write_text("<!doctype html>")
            (page / "notes.md").write_text("not a page file")
            (Path(tmp) / "secret.js").write_text("secret")
            (page / "core" / "link.js").symlink_to(Path(tmp) / "secret.js")
            with mock.patch.object(review, "PAGE", page):
                self.assertEqual(self.get("/").body, b"<!doctype html>")
                for path in ("/../secret.js", "/core/../../secret.js", "/core/../index.html", "//" + tmp + "/secret.js",
                             "/core/link.js", "/core\\..\\..\\secret.js", "/missing.js"):
                    self.assertEqual(self.app.handle("GET", path, {}).status, 404, path)
                self.assertEqual(self.app.handle("GET", "/notes.md", {}).status, 404)


class PageTexts(unittest.TestCase):
    """Every text of the page is there in English and German: the tables at the top of its scripts."""

    PAGE = Path(review.__file__).resolve().parents[1] / "review"
    STRING = re.compile(r'"(?:[^"\\]|\\.)*"|`(?:[^`\\]|\\.)*`')
    KEY = re.compile(r'(?:^|[\s,{])([a-z][a-z0-9_]*):', re.M)

    def tables(self, source: str, opening: str, closing: str) -> dict:
        """The keys of the English and the German table, each from its opening line to the first closing after
        (the texts emptied first, so that a colon in one is no key)."""
        keys = {}
        for lang in ("en", "de"):
            start = source.index(opening.format(lang)) + len(opening.format(lang))
            table = self.STRING.sub('""', source[start:source.index(closing, start)])
            keys[lang] = set(self.KEY.findall(table))
        return keys

    def test_every_english_text_has_german(self):
        """The tables are either additions (Object.assign(TEXT.en, {...}), parts.js and editor.js) or a whole
        {en, de} object (the core's in i18n.js, a pipeline's in its texts.js)."""
        found = {}
        for path in sorted(self.PAGE.rglob("*.js")):
            text = path.read_text(encoding="utf-8")
            name = path.relative_to(self.PAGE).as_posix()
            if "Object.assign(TEXT.en, {" in text:
                found[name] = self.tables(text, "Object.assign(TEXT.{0}, {{", "\n});")
            elif "\n  en: {" in text:
                found[name] = self.tables(text, "\n  {0}: {{", "\n  },")
        self.assertEqual(sorted(found), ["core/editor.js", "core/i18n.js", "core/parts.js", "item/texts.js", "mob/texts.js",
                                       "objects/texts.js"])
        for name, keys in found.items():
            with self.subTest(name):
                self.assertGreater(len(keys["en"]), 10)
                self.assertEqual(sorted(keys["en"] - keys["de"]), [], "English without German")
                self.assertEqual(sorted(keys["de"] - keys["en"]), [], "German without English")


class Layers(unittest.TestCase):
    """A clip as the game adds to it: over a gait or a held action, with the ambients, by the play data."""

    def setUp(self):
        self.bear = layered_bear()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.model = bbmodel.load(self.bear.folder / "bear.bbmodel")
        self.clips = review.play_clips(self.bear.folder, self.model)

    def get(self, path, query):
        reply = self.app.handle("GET", path, query)
        self.assertEqual(reply.status, 200, reply.body[:200])
        return reply

    def frames(self, **query):
        return json.loads(self.get("/api/frames", {"fps": "30", **query}).body)

    def note(self, data):
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "x", "stage": "animated", **data}).encode())
        self.assertEqual(reply.status, 201, reply.body)
        return json.loads(reply.body)

    def test_info_names_each_clips_kind_and_what_it_plays_over(self):
        info = json.loads(self.get("/api/info", {}).body)
        clips = {a["name"]: a for a in info["animations"]}
        self.assertEqual({name: a["play"] for name, a in clips.items()},
                         {"rear": "action", "walk": "gait", "idle": "base", "graze": "action", "lookout": "action",
                          "breathe": "ambient", "whistle": "gesture"})
        self.assertEqual(clips["graze"], {"name": "graze", "length": 4.0, "loop": "once", "play": "action",
                                          "over": ["walk"], "ambients": ["breathe"], "section": [1.5, 2.5]})
        self.assertEqual((clips["whistle"]["over"], clips["breathe"]["over"]), (["walk", "lookout"], ["graze"]))
        self.assertNotIn("section", clips["rear"])
        self.assertEqual((clips["idle"]["over"], clips["idle"]["ambients"]), ([], []))
        self.bear.edit_card('loop = [1.5, 2.5], ', "")                 # the card alone changes what plays
        again = json.loads(self.get("/api/info", {}).body)
        self.assertNotEqual(again["plays"], info["plays"])
        self.assertNotIn("section", next(a for a in again["animations"] if a["name"] == "graze"))

    def test_frames_add_what_the_game_adds(self):
        scene = json.loads(self.get("/api/scene", {}).body)
        alone = self.frames(animation="whistle")
        self.assertNotIn("heard", alone)
        frames = self.frames(animation="whistle", over="lookout", standing="1", clock="1.5")
        self.assertEqual((frames["over"], frames["standing"], frames["clock"]), ("lookout", True, 1.5))
        self.assertEqual((frames["heard"], frames["quiet"], frames["period"]), (["lookout"], ["breathe"], 2.0))
        self.assertEqual(frames["times"], alone["times"])
        self.assertNotEqual(frames["matrices"], alone["matrices"])
        i = 9
        posed = geometry.posed_quads(self.model, play.layered(self.model, self.clips, "whistle", [frames["times"][i]],
                                                              "lookout", True, 1.5)[0])
        for got, want in zip(Scene.placed(scene["cubes"], frames["matrices"][i]), Scene.drawn(posed), strict=True):
            np.testing.assert_allclose(got, want, atol=1e-4)
        start = self.frames(animation="whistle", over="lookout")
        self.assertNotEqual(start["matrices"], frames["matrices"])                    # the lookout is elsewhere
        self.assertEqual(self.frames(animation="whistle", over="lookout", clock="2")["matrices"], start["matrices"])
        graze = self.frames(animation="graze", over="walk", standing="1")
        self.assertEqual((graze["heard"], graze["quiet"], graze["period"]), (["walk"], ["breathe"], 1.2))
        standing = self.frames(animation="graze", standing="1")
        self.assertEqual((standing["over"], standing["heard"], standing["period"]), (None, ["breathe"], 2.0))
        self.assertIsNone(self.frames(animation="lookout", standing="1")["period"])   # it claims the breath's anchor

    def test_frames_follow_the_card(self):
        self.frames(animation="whistle", over="lookout")
        self.bear.edit_card('claims = ["body", ', 'claims = ["head", "body", ')        # the lookout takes the head
        reply = self.app.handle("GET", "/api/frames", {"animation": "whistle", "over": "lookout"})
        self.assertEqual(reply.status, 400)
        self.assertIn("'whistle' does not play over 'lookout': it plays over walk", json.loads(reply.body)["error"])

    def test_only_what_the_play_data_allows(self):
        for bad in ({"animation": "whistle", "over": "graze"}, {"animation": "lookout", "over": "walk"},
                    {"animation": "breathe", "over": "walk"}, {"animation": "whistle", "over": "fly"},
                    {"animation": "whistle", "over": "lookout", "clock": "-1"},
                    {"animation": "whistle", "standing": "1", "clock": "nan"}):
            self.assertEqual(self.app.handle("GET", "/api/frames", bad).status, 400, bad)
        shot = {**CAMERA, "animation": "whistle", "time": 0.3, "over": "graze"}
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "x", "camera": shot}).encode())
        self.assertEqual(reply.status, 400)
        self.assertEqual(self.app.handle("GET", "/api/render", {**CAMERA, "over": "walk"}).status, 400)

    def test_a_mob_without_play_data_plays_as_before(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        app = review.App(bear.root, "bear")
        info = json.loads(app.handle("GET", "/api/info", {}).body)
        self.assertEqual([(a["name"], a["over"], a["ambients"]) for a in info["animations"]],
                         [("rear", [], []), ("walk", [], []), ("idle", [], [])])
        self.assertTrue(all("section" not in a for a in info["animations"]))
        frames = json.loads(app.handle("GET", "/api/frames", {"animation": "walk", "standing": "1"}).body)
        alone = json.loads(app.handle("GET", "/api/frames", {"animation": "walk"}).body)
        self.assertEqual((frames["heard"], frames["period"], frames["matrices"]), ([], None, alone["matrices"]))

    def test_the_picture_and_the_command_show_the_layers(self):
        query = {"yaw": "30", "pitch": "20", "animation": "whistle", "time": "0.3", "over": "lookout", "standing": "1"}
        served = np.array(Image.open(io.BytesIO(self.get("/api/render", query).body)).convert("RGB"))
        shot = camera.Shot(30, 20, animation="whistle", time=0.3, over="lookout", standing=True)
        np.testing.assert_array_equal(served, shot.render(self.model, "bear", self.clips).rgb)
        alone = camera.Shot(30, 20, animation="whistle", time=0.3).render(self.model, "bear").rgb
        self.assertTrue((served != alone).any())                             # the bear sits up under the whistle
        run(["--root", str(self.bear.root), "preview", "bear", "--camera", "30,20", "--animation", "whistle",
             "--time", "0.3", "--over", "lookout", "--standing"])
        written = self.bear.folder / "preview" / "work" / "camera_30_20_1_whistle_0.3_over_lookout_standing.png"
        np.testing.assert_array_equal(np.array(Image.open(written)), served)
        with self.assertRaises(SystemExit):
            with contextlib.redirect_stderr(io.StringIO()):
                run(["--root", str(self.bear.root), "preview", "bear", "--camera", "30,20", "--over", "lookout"])

    def test_a_note_records_the_layers(self):
        shot = {**CAMERA, "animation": "whistle", "time": 0.4, "over": "lookout", "standing": True, "clock": 2}
        note = self.note({"camera": shot, "pixel": [320, 200],
                          "view": {"tab": "animated", "frame": 12, "fps": 30, "held": True}})
        self.assertEqual({key: note["camera"][key] for key in ("animation", "time", "over", "standing", "clock")},
                         {"animation": "whistle", "time": 0.4, "over": "lookout", "standing": True, "clock": 2.0})
        self.assertNotIn("held", note["playback"])                           # the whistle has no loop section
        text = "\n".join(review.note_text(note, "bear", "animated", self.bear.folder))
        self.assertIn("    animation: whistle over lookout with the ambients at 0.40 s of 0.60 s "
                      "(frame 12 of 19 at 30 fps, paused)", text)
        self.assertIn("--animation whistle --time 0.4 --over lookout --standing --clock 2", text)
        before = np.array(Image.open(self.bear.folder / "review" / "shots" / "note_1_before.png").convert("RGB"))
        again = np.array(review.render_note(note, "bear", self.model, self.bear.folder).convert("RGB"))
        np.testing.assert_array_equal(before, again)                         # the view is rendered with its layers
        alone = dict(note, camera={**CAMERA, "animation": "whistle", "time": 0.4})
        self.assertTrue((np.array(review.render_note(alone, "bear", self.model).convert("RGB")) != before).any())
        self.assertIn("with the ambients at 0.40 s", run(["--root", str(self.bear.root), "notes", "bear"]))

    def test_a_note_says_the_loop_section_was_held(self):
        view = {"tab": "animated", "playing": True, "frame": 60, "fps": 30, "held": True}
        held = self.note({"camera": {**CAMERA, "animation": "graze", "time": 2.0, "standing": True}, "view": view})
        self.assertIs(held["playback"]["held"], True)
        self.assertIn("    animation: graze with the ambients at 2.00 s of 4.00 s (frame 60 of 121 at 30 fps, "
                      "playing, its loop section held)", "\n".join(review.note_text(held, "bear")))
        plain = self.note({"camera": {**CAMERA, "animation": "graze", "time": 2.0}, "view": {**view, "held": False}})
        self.assertNotIn("held", plain["playback"])
        self.assertEqual(set(plain["camera"]) & {"over", "standing", "clock"}, set())
        self.assertIn("    animation: graze at 2.00 s of 4.00 s (frame 60 of 121 at 30 fps, playing)",
                      "\n".join(review.note_text(plain, "bear")))

    def test_a_clip_keeps_its_end_at_any_length(self):
        odd = types.SimpleNamespace(length=0.25, loop="once")                # 7.5 frames at 30 fps
        times = review.frame_times(odd, 30)
        self.assertEqual((len(times), times[-1]), (9, 0.25))
        self.assertAlmostEqual(times[-2], 7 / 30)
        whole = types.SimpleNamespace(length=3.0, loop="once")
        self.assertEqual((review.frame_count(whole, 30), review.frame_times(whole, 30)[-1]), (91, 3.0))
        loop = types.SimpleNamespace(length=1.2, loop="loop")
        self.assertEqual(review.frame_count(loop, 30), 36)
        self.assertAlmostEqual(review.frame_times(loop, 30)[-1], 35 / 30)


class Agent(unittest.TestCase):
    """The agent's messages on the page and whether it waits for the reviewer."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")

    def agent(self):
        return json.loads(self.app.handle("GET", "/api/agent", {}).body)

    def test_ask_shows_on_the_page_newest_first(self):
        self.assertEqual(self.agent(), {"handling": None, "messages": [], "waiting": False})
        question = "The model is ready; is the hump high enough?"
        out = run(["--root", str(self.bear.root), "notes", "bear", "--ask", question])
        self.assertIn("notes bear --wait", out)
        review.add_message(self.bear.folder, "Zweite Frage")
        messages = self.agent()["messages"]
        self.assertEqual([m["text"] for m in messages], ["Zweite Frage", question])
        self.assertEqual(messages[0]["stage"], "animated")
        with self.assertRaises(ValueError):
            review.add_message(self.bear.folder, "  ")
        self.assertFalse(review.notes_path(self.bear.folder).exists())       # not in the committed notes

    def test_wait_shows_the_agent_waiting(self):
        seen = []
        timer = threading.Timer(0.15, lambda: seen.append(self.agent()["waiting"]))
        timer.start()
        self.addCleanup(timer.cancel)
        self.assertIsNone(review.wait(self.bear.folder, 0.005, poll=0.05))
        self.assertEqual(seen, [True])
        self.assertFalse(self.agent()["waiting"])
        self.assertFalse(review.heartbeat_path(self.bear.folder).exists())


class Http(unittest.TestCase):
    """The page's requests through a real socket: the checks of the handler, and stopping the server."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        app = review.App(self.bear.root, "bear")
        self.server = review.serve(app, 0)
        self.port = self.server.server_address[1]
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()
        self.addCleanup(self.server.server_close)

    def request(self, method, path, body=None, json_type=True):
        headers = {"Content-Type": "application/json"} if json_type else {}
        req = urllib.request.Request(f"http://127.0.0.1:{self.port}{path}", method=method, headers=headers,
                                     data=None if body is None else json.dumps(body).encode())
        try:
            with urllib.request.urlopen(req, timeout=5) as reply:
                return reply.status
        except urllib.error.HTTPError as e:
            return e.code

    def test_delete_and_json_posts(self):
        self.assertEqual(self.request("POST", "/api/notes", {"text": "x", "camera": {"yaw": 0, "pitch": 0}}), 201)
        self.assertEqual(self.request("POST", "/api/notes", {"text": "y"}, json_type=False), 403)
        self.assertEqual(self.request("DELETE", "/api/notes/1", json_type=False), 200)     # as old pages sent it
        self.request("POST", "/api/notes", {"text": "z", "camera": {"yaw": 0, "pitch": 0}})
        self.assertEqual(self.request("DELETE", "/api/notes/2", {}), 200)                    # as the page sends it
        self.assertEqual(review.load_notes(self.bear.folder)["notes"], [])

    def test_stop(self):
        self.assertEqual(json.loads(review.server_path(self.bear.folder).read_text())["port"], self.port)
        self.assertEqual(self.request("POST", "/api/stop", {"mob": "wolf"}), 400)
        self.assertIn("stopped the review page of bear", review.stop_server(self.bear.folder))
        self.thread.join(5)
        self.assertFalse(self.thread.is_alive())
        review.forget_server(self.bear.folder, self.port)
        self.assertIn("no review page", review.stop_server(self.bear.folder))


class Choice(unittest.TestCase):
    """Two options side by side: offered with notes --options, answered on the page, read with notes --wait."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        options = self.bear.folder / "options"
        options.mkdir()
        shutil.copy(BEAR, options / "a.bbmodel")
        self.bear.edit_model(shorten_snout)
        shutil.copy(self.bear.folder / "bear.bbmodel", options / "b.bbmodel")
        self.app = review.App(self.bear.root, "bear")
        self.root = ["--root", str(self.bear.root)]

    def answer(self, data):
        return self.app.handle("POST", "/api/choice", {}, json.dumps(data).encode())

    def test_offer_show_answer(self):
        out = run(self.root + ["notes", "bear", "--options", "mobs/bear/options/a.bbmodel", "options/b.bbmodel",
                               "--labels", "short", "--ask", "Which snout?"])
        self.assertIn("A: options/a.bbmodel, B: options/b.bbmodel", out)
        info = json.loads(self.app.handle("GET", "/api/info", {}).body)
        self.assertEqual([(o["file"], o["label"]) for o in info["choice"]["options"]],
                         [("options/a.bbmodel", "short"), ("options/b.bbmodel", "")])
        self.assertIn("walk", [a["name"] for a in info["choice"]["options"][1]["animations"]])
        self.assertEqual(self.app.handle("GET", "/api/scene", {"model": "options/b.bbmodel"}).status, 200)
        self.assertEqual(self.app.handle("GET", "/api/frames", {"model": "options/a.bbmodel",
                                                                "animation": "walk"}).status, 200)
        with self.assertRaises(SystemExit):                        # one open choice at a time
            run(self.root + ["notes", "bear", "--options", "options/a.bbmodel", "options/b.bbmodel", "--ask", "x"])
        self.assertEqual(self.answer({"answer": "C"}).status, 400)
        note = json.loads(self.answer({"answer": "B", "text": "but a texel shorter"}).body)
        self.assertEqual((note["choice"]["answer"], note["text"], note["status"]), ("B", "but a texel shorter", "open"))
        self.assertIsNone(json.loads(self.app.handle("GET", "/api/info", {}).body)["choice"])
        self.assertEqual(self.app.handle("GET", "/api/scene", {"model": "options/b.bbmodel"}).status, 400)
        self.assertEqual(self.answer({"answer": "A"}).status, 400)                # answered already
        notes, events, _ = review.wait(self.bear.folder, 0.01, poll=0.01)
        lines = "\n".join(review.note_text(notes[0], "bear"))
        self.assertIn("choice: Which snout?", lines)
        self.assertIn("answer: took B (options/b.bbmodel)", lines)
        self.assertEqual(review.resolve(self.bear.folder, note["number"], "snout from B, 1 texel shorter")["status"],
                         "resolved")

    def test_neither_without_text(self):
        review.offer_choice(self.bear.folder, ["options/a.bbmodel", "options/b.bbmodel"], "Which?")
        note = json.loads(self.answer({"answer": "none"}).body)
        self.assertEqual((note["text"], note["choice"]["answer"]), ("", "none"))
        self.assertIn("answer: neither option", "\n".join(review.note_text(note, "bear")))

    def test_letters_name_the_options(self):
        out = run(self.root + ["notes", "bear", "--options", "options/a.bbmodel", "options/b.bbmodel",
                               "--letters", "N", "M2", "--ask", "Which snout now?"])
        self.assertIn("N: options/a.bbmodel, M2: options/b.bbmodel", out)
        self.assertEqual([o["letter"] for o in review.load_choice(self.bear.folder)["options"]], ["N", "M2"])
        info = json.loads(self.app.handle("GET", "/api/info", {}).body)
        self.assertEqual([o["letter"] for o in info["choice"]["options"]], ["N", "M2"])
        self.assertIn("N: options/a.bbmodel  M2: options/b.bbmodel", run(self.root + ["notes", "bear"]))
        self.assertEqual(self.answer({"answer": "A"}).status, 400)                # not this choice's letter
        note = json.loads(self.answer({"answer": "M2"}).body)
        self.assertEqual(note["choice"]["answer"], "M2")
        lines = "\n".join(review.note_text(note, "bear"))
        self.assertIn("N: options/a.bbmodel", lines)
        self.assertIn("answer: took M2 (options/b.bbmodel)", lines)

    def test_letters_must_be_two_short_different_names(self):
        files = ["options/a.bbmodel", "options/b.bbmodel"]
        for letters in (["N"], ["N", "M", "O"], ["N", "n"], ["NNNN", "M"], ["", "M"], ["none", "M"], ["N!", "M"],
                        ["N\n", "M"], ["Ä", "M"]):
            with self.assertRaises(ValueError, msg=letters):
                review.offer_choice(self.bear.folder, files, "Which?", letters=letters)
        self.assertIsNone(review.load_choice(self.bear.folder))
        with self.assertRaises(SystemExit):
            run(self.root + ["notes", "bear", "--options", *files, "--letters", "A", "a", "--ask", "Which?"])

    def test_a_choice_without_letters_reads_as_a_and_b(self):
        review.offer_choice(self.bear.folder, ["options/a.bbmodel", "options/b.bbmodel"], "Which?")
        path = review.choice_path(self.bear.folder)
        older = json.loads(path.read_text())
        for option in older["options"]:
            del option["letter"]                                   # as written before options had letters
        path.write_text(json.dumps(older))
        info = json.loads(self.app.handle("GET", "/api/info", {}).body)
        self.assertEqual([o["letter"] for o in info["choice"]["options"]], ["A", "B"])
        note = json.loads(self.answer({"answer": "A"}).body)
        self.assertIn("answer: took A (options/a.bbmodel)", "\n".join(review.note_text(note, "bear")))

    def test_options_must_be_models_inside_the_mob(self):
        (self.bear.root / "outside.bbmodel").write_bytes((self.bear.folder / "bear.bbmodel").read_bytes())
        (self.bear.folder / "options" / "c.txt").write_text("x")
        for files in (["options/a.bbmodel"], ["options/a.bbmodel", "options/a.bbmodel"],
                      ["options/a.bbmodel", "../../outside.bbmodel"], ["options/a.bbmodel", "options/c.txt"],
                      ["options/a.bbmodel", "options/missing.bbmodel"]):
            with self.assertRaises(ValueError, msg=files):
                review.offer_choice(self.bear.folder, files, "Which?")
        with self.assertRaises(ValueError):
            review.offer_choice(self.bear.folder, ["options/a.bbmodel", "options/b.bbmodel"], " ")
        self.assertIsNone(review.load_choice(self.bear.folder))


class Stages(unittest.TestCase):
    """Approvals, Ship and the detour of a reopened stage, as the page sends them and the agent reads them."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")             # the card is in the animated stage

    def event(self, data):
        self.bear.listen()
        reply = self.app.handle("POST", "/api/events", {}, json.dumps(data).encode())
        return reply.status, json.loads(reply.body)

    def test_progress(self):
        e = lambda kind, stage, **more: {"kind": kind, "stage": stage, "at": "t", **more}
        back = {"stage": "animated", "shipped": True}
        events = [e("stage_ok", "concept"), e("stage_ok", "model"), e("stage_ok", "texture"), e("ship", "animated")]
        self.assertEqual(review.progress(events), {"approved": ["concept", "model", "texture"], "shipped": True,
                                                   "detour": None})
        events.append(e("reopen", "texture", back=back, note=7))
        done = review.progress(events)
        self.assertEqual((done["approved"], done["shipped"]), (["concept", "model", "texture"], True))
        self.assertEqual((done["detour"]["stage"], done["detour"]["back"], done["detour"]["notes"]), ("texture", back, [7]))
        events.append(e("reopen", "model", back=back))              # further back in the same detour
        self.assertEqual(review.progress(events)["detour"]["stage"], "model")
        events.append(e("confirm", "model", back=back))
        self.assertEqual(review.progress(events), review.progress(events[:4]))

    def test_reopen_and_confirm(self):
        for kind, stage in (("stage_ok", "model"), ("stage_ok", "texture"), ("ship", None)):
            self.assertEqual(self.event({"kind": kind, "stage": stage})[0], 201)
        self.assertEqual(self.event({"kind": "confirm"})[0], 400)                   # nothing reopened
        status, event = self.event({"kind": "reopen", "stage": "texture", "text": "Muzzle lighter"})
        self.assertEqual((status, event["back"]), (201, {"stage": "animated", "shipped": True}))
        note = review.find_note(review.load_notes(self.bear.folder), event["note"])
        self.assertEqual((note["stage"], note["text"], note["status"]), ("texture", "Muzzle lighter", "open"))
        self.assertEqual(self.event({"kind": "ship"})[0], 400)                      # confirm first
        self.assertIn("reopened: stage 'texture' with note #1", review.event_text(event))
        out = run(["--root", str(self.bear.root), "notes", "bear"])
        self.assertIn("written on the texture tab", out)
        self.assertIn("stage 'texture' reopened (a detour)", out)
        status, event = self.event({"kind": "confirm"})
        self.assertEqual((status, event["stage"]), (201, "texture"))
        self.assertIn("back to stage 'animated', shipped", review.event_text(event))
        notes = json.loads(self.app.handle("GET", "/api/notes", {}).body)
        self.assertEqual(notes["progress"], {"approved": ["model", "texture"], "shipped": True, "detour": None})

    def test_only_finished_stages_reopen(self):
        self.bear.edit_card('stage = "animated"', 'stage = "texture"')
        self.assertEqual(self.event({"kind": "reopen", "stage": "texture"})[0], 400)
        self.assertEqual(self.event({"kind": "reopen", "stage": "animated"})[0], 400)
        self.assertEqual(self.event({"kind": "reopen", "stage": "model"})[0], 201)   # an earlier stage


class Wait(unittest.TestCase):
    """notes --wait hands over everything unanswered, at once if it is already there."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.root = ["--root", str(self.bear.root)]

    def post(self, path, data):
        return self.app.handle("POST", path, {}, json.dumps(data).encode())

    def test_returns_at_once_with_all_open_notes(self):
        self.post("/api/notes", {"text": "first", "camera": {"yaw": 0, "pitch": 0}})
        self.post("/api/notes", {"text": "second", "camera": {"yaw": 0, "pitch": 0}})
        notes, events, _ = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual([n["number"] for n in notes], [1, 2])
        review.resolve(self.bear.folder, 1, "done")
        notes, _, _ = review.wait(self.bear.folder, 0.001, poll=0.01)    # the one not answered yet, again
        self.assertEqual([n["number"] for n in notes], [2])
        self.assertEqual(review.load_handling(self.bear.folder)["notes"], [2])

    def test_a_note_waiting_on_questions_waits_for_the_answers(self):
        """An agent that asked about an open note waits for the answers, not for itself."""
        self.post("/api/notes", {"text": "the tail", "camera": {"yaw": 0, "pitch": 0}})
        notes, _, _ = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual([n["number"] for n in notes], [1])
        review.ask_questions(self.bear.folder, [{"header": "Tail", "question": "How long?"}])
        self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))
        review.questions_path(self.bear.folder).unlink()                  # answered (or taken back)
        notes, _, _ = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual([n["number"] for n in notes], [1])

    def test_events_are_handed_over_once(self):
        self.bear.listen()
        self.post("/api/events", {"kind": "stage_ok", "stage": "texture"})
        _, events, _ = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual([e["kind"] for e in events], ["stage_ok"])
        self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))

    def test_accepting_an_answer_is_handed_over(self):
        """After Ship the agent must learn that its answers were accepted, or it waits for ever."""
        self.post("/api/notes", {"text": "first", "camera": {"yaw": 0, "pitch": 0}})
        self.bear.listen()
        self.post("/api/events", {"kind": "ship"})
        review.wait(self.bear.folder, 0.001, poll=0.01)
        review.resolve(self.bear.folder, 1, "done")
        self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))
        self.post("/api/notes/1", {"status": "accepted"})
        notes, events, accepted = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual((notes, events, accepted), ([], [], [1]))
        self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))

    def test_command_exit_codes(self):
        with contextlib.redirect_stdout(io.StringIO()) as out:
            self.assertEqual(cli.main(self.root + ["notes", "bear", "--wait", "--timeout", "0.001"]), 3)
        self.assertIn("NOTHING YET", out.getvalue())
        self.post("/api/notes", {"text": "Tail shorter", "camera": {"yaw": 0, "pitch": 0}})
        with contextlib.redirect_stdout(io.StringIO()) as out:
            self.assertEqual(cli.main(self.root + ["notes", "bear", "--wait", "--timeout", "0.001"]), 0)
        self.assertIn("ARRIVED: 1 open note(s)", out.getvalue())
        self.assertIn("Tail shorter", out.getvalue())


class FlatGrey(unittest.TestCase):
    def test_boxes_have_outlines(self):
        model = bbmodel.load(BEAR)
        flat = render.camera_view(model, "bear", 0, 0, textured=False)
        grey = np.array(render.UNTEXTURED, dtype=np.float64)
        drawn = flat.rgb[flat.ids >= 0].astype(np.float64)
        darker = (drawn < grey * (render.EDGE_DARKEN + 0.05)).all(axis=1).sum()
        self.assertGreater(darker, 100)                                  # the head's outline in front of the chest
        self.assertLess(darker, 0.3 * len(drawn))


class Questions(unittest.TestCase):
    """The agent's questions: asked with notes --question or --questions-file, answered over the page, read with
    notes --wait."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.root = ["--root", str(self.bear.root)]

    def shown(self):
        return json.loads(self.app.handle("GET", "/api/questions", {}).body)["questions"]

    def answer(self, answers, asked=None):
        asked = asked or self.shown()["at"]
        return self.app.handle("POST", "/api/questions", {}, json.dumps({"asked": asked, "answers": answers}).encode())

    def test_one_question_from_the_flags(self):
        self.assertIsNone(self.shown())
        out = run(self.root + ["notes", "bear", "--question", "How long should the tail be?", "--header", "Tail",
                               "--option", "Short", "a stub, as a bear's", "--option", "Long", "--recommend", "1"])
        self.assertIn("1 question(s)", out)
        self.assertIn("1. [Tail] How long should the tail be?  (one option)", out)
        self.assertIn("options: Short (recommended) - a stub, as a bear's | Long", out)
        item = self.shown()["items"][0]
        self.assertEqual((item["kind"], item["options"][0]),
                         ("single", {"label": "Short", "description": "a stub, as a bear's", "recommended": True}))
        self.assertIn("not answered yet", run(self.root + ["notes", "bear"]))
        with self.assertRaises(SystemExit):                        # one set of questions at a time
            run(self.root + ["notes", "bear", "--question", "Again?", "--header", "Again"])
        for bad in ([], [{"picked": ["Short", "Long"]}], [{"picked": ["Medium"]}], [{"picked": ["Short"], "text": "x"}],
                    [{}]):
            self.assertEqual(self.answer(bad).status, 400, bad)
        self.assertEqual(self.answer([{"picked": ["Long"]}], asked="2000-01-01T00:00:00Z").status, 400)
        note = json.loads(self.answer([{"picked": ["Long"]}]).body)
        self.assertEqual((note["status"], note["text"], note["questions"]["items"][0]["answer"]),
                         ("open", "", {"picked": ["Long"], "text": ""}))
        self.assertIsNone(self.shown())
        self.assertFalse(review.questions_path(self.bear.folder).exists())
        self.assertEqual(self.answer([{"picked": ["Long"]}], asked="x").status, 400)      # answered already
        with contextlib.redirect_stdout(io.StringIO()) as out:
            self.assertEqual(cli.main(self.root + ["notes", "bear", "--wait", "--timeout", "0.001"]), 0)
        self.assertIn("ARRIVED: 1 open note(s)", out.getvalue())
        self.assertIn("ANSWER: Long", out.getvalue())
        self.assertEqual(review.resolve(self.bear.folder, note["number"], "tail 2 -> 6 texels")["status"], "resolved")

    def test_several_questions_from_a_file(self):
        questions = {"questions": [
            {"header": "Ears", "question": "Which ear shapes?", "kind": "multiple",
             "options": ["Round", {"label": "Pointed", "recommended": True}, "Tufted"]},
            {"header": "Fur", "question": "Which fur?", "options": ["Short", "Shaggy"]},
            {"header": "Sound", "question": "What does it sound like?"}]}
        path = self.bear.root / "questions.json"
        path.write_text(json.dumps(questions), encoding="utf-16")                     # as Windows PowerShell writes
        out = run(self.root + ["notes", "bear", "--questions-file", str(path), "--ask", "Das Modell ist fertig."])
        self.assertIn("3 question(s) over the model and your message", out)
        self.assertEqual([i["kind"] for i in self.shown()["items"]], ["multiple", "single", "text"])
        self.assertEqual(review.load_messages(self.bear.folder)[0]["text"], "Das Modell ist fertig.")
        self.assertEqual(self.answer([{"picked": ["Round"]}, {"picked": ["Short"]}, {"text": ""}]).status, 400)
        note = json.loads(self.answer([{"picked": ["Tufted", "Round"], "text": "wie ein Luchs"},
                                       {"text": "dicht, aber kurz"}, {"text": "Ein tiefes Brummen"}]).body)
        answers = [i["answer"] for i in note["questions"]["items"]]
        self.assertEqual(answers[0], {"picked": ["Round", "Tufted"], "text": "wie ein Luchs"})    # in the options' order
        with self.assertRaises(SystemExit):                        # a note of answers takes --answer
            run(self.root + ["notes", "bear", "--english", str(note["number"]), "--text", "like a lynx"])
        out = run(self.root + ["notes", "bear", "--english", str(note["number"]), "--answer", "1",
                               "--text", "like a lynx"])
        self.assertIn("answer 1 in English: like a lynx", out)
        lines = "\n".join(review.note_text(review.find_note(review.load_notes(self.bear.folder), note["number"]),
                                            "bear"))
        self.assertIn('ANSWER: Round, Tufted; other: "like a lynx"', lines)
        self.assertIn('original: "wie ein Luchs"', lines)
        self.assertIn('ANSWER: other: "dicht, aber kurz"', lines)
        self.assertIn('3. [Sound] What does it sound like?  (free text)', lines)
        self.assertIn('ANSWER: "Ein tiefes Brummen"', lines)

    def test_questions_are_checked(self):
        options = ["A", "B"]
        for items in ([], [{"header": "H", "question": "Q?"}] * 5,
                      [{"header": "H", "question": "Q?", "options": ["A"]}],
                      [{"header": "H", "question": "Q?", "options": ["A", "B", "C", "D", "E"]}],
                      [{"header": "A header far too long to be one", "question": "Q?"}],
                      [{"header": "H", "question": "Q?", "options": ["A", "A"]}],
                      [{"header": "H", "question": "Q?", "kind": "text", "options": options}],
                      [{"header": "H", "question": "Q?", "kind": "pick", "options": options}],
                      [{"header": "H", "question": "Q?",
                        "options": [{"label": "A", "recommended": True}, {"label": "B", "recommended": True}]}],
                      [{"header": "H", "question": "Q?", "colour": "red"}],
                      [{"header": "", "question": "Q?"}], [{"header": "H", "question": "Q?\nAnd?"}]):
            with self.assertRaises(ValueError, msg=items):
                review.ask_questions(self.bear.folder, items)
        self.assertIsNone(review.load_questions(self.bear.folder))
        for flags in (["--question", "Q?"], ["--header", "H"], ["--question", "Q?", "--header", "H", "--multiple"],
                      ["--question", "Q?", "--header", "H", "--option", "A", "B", "C", "--option", "D"],
                      ["--question", "Q?", "--header", "H", "--option", "A", "--option", "B", "--recommend", "3"]):
            with self.assertRaises(SystemExit, msg=flags):
                run(self.root + ["notes", "bear"] + flags)
        self.assertIsNone(review.load_questions(self.bear.folder))



CAMERA = {"yaw": 0, "pitch": 0}


class Listening(unittest.TestCase):
    """The page shows the agent waiting, and takes approvals, Ship, reopen and confirm, only while it listens."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.beat = review.heartbeat_path(self.bear.folder)

    def event(self, data):
        reply = self.app.handle("POST", "/api/events", {}, json.dumps(data).encode())
        return reply.status, json.loads(reply.body)

    def age(self, seconds):
        stamp = time.time() - seconds
        os.utime(self.beat, (stamp, stamp))

    def test_sign_off_only_while_the_agent_listens(self):
        status, reply = self.event({"kind": "stage_ok"})
        self.assertEqual((status, reply["error"]), (409, review.NOT_LISTENING))
        result = []
        thread = threading.Thread(target=lambda: result.append(review.wait(self.bear.folder, 0.05, poll=0.01)))
        thread.start()
        for _ in range(200):                                    # until the wait listens
            if review.agent_waiting(self.bear.folder):
                break
            time.sleep(0.01)
        self.assertEqual(self.event({"kind": "stage_ok"})[0], 201)
        thread.join(5)
        self.assertEqual([e["kind"] for e in result[0][1]], ["stage_ok"])   # the wait took it: the agent works
        self.assertFalse(review.agent_waiting(self.bear.folder))
        self.assertEqual(self.event({"kind": "ship"})[0], 409)
        note = self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "x", "camera": CAMERA}).encode())
        self.assertEqual(note.status, 201)                     # notes are taken while the agent works

    def test_a_stale_heartbeat_is_not_listening(self):
        self.bear.listen()
        self.assertTrue(review.agent_waiting(self.bear.folder))
        self.age(review.HEARTBEAT + 1)                         # a wait killed before it could clean up
        self.assertFalse(review.agent_waiting(self.bear.folder))
        self.assertEqual(self.event({"kind": "stage_ok"})[0], 409)

    def test_a_wait_with_something_to_hand_over_never_listens(self):
        self.beat.parent.mkdir(parents=True)
        self.beat.write_text(review.AGAIN)                     # an earlier wait ran out
        self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "x", "camera": CAMERA}).encode())
        written, write = [], Path.write_text
        def spy(path, *args, **kwargs):
            if path == self.beat:
                written.append(args)
            return write(path, *args, **kwargs)
        with mock.patch.object(Path, "write_text", spy), mock.patch.object(Path, "touch") as touch:
            notes, _, _ = review.wait(self.bear.folder, 1, poll=0.01)
        self.assertEqual(([n["number"] for n in notes], written), ([1], []))
        self.assertFalse([c for c in touch.call_args_list if c.args and c.args[0] == self.beat])
        self.assertFalse(self.beat.exists())

    def test_a_wait_that_ran_out_listens_while_it_is_run_again(self):
        self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))     # a check: no grace
        self.assertFalse(review.agent_waiting(self.bear.folder))
        with mock.patch.object(review, "MIN_LISTEN", 0):
            self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))
        self.assertEqual(self.beat.read_text(), review.AGAIN)
        self.age(review.HEARTBEAT + 1)
        self.assertTrue(review.agent_waiting(self.bear.folder))
        self.age(review.RERUN + 1)
        self.assertFalse(review.agent_waiting(self.bear.folder))

    @unittest.skipUnless(hasattr(signal, "SIGTERM") and os.name == "posix", "POSIX signals")
    def test_a_wait_stopped_by_the_shell_cleans_up(self):
        timer = threading.Timer(0.3, lambda: os.kill(os.getpid(), signal.SIGTERM))
        timer.start()
        self.addCleanup(timer.cancel)
        with contextlib.redirect_stdout(io.StringIO()), self.assertRaises(SystemExit):
            cli.main(["--root", str(self.bear.root), "notes", "bear", "--wait", "--timeout", "0.5"])
        self.assertFalse(self.beat.exists())
        self.assertIsNot(signal.getsignal(signal.SIGTERM), None)


def png(size=(4, 4), noise=False, fmt="PNG") -> bytes:
    pixels = np.random.default_rng(1).integers(0, 255, (size[1], size[0], 3), dtype=np.uint8) if noise \
        else np.full((size[1], size[0], 3), 200, np.uint8)
    buffer = io.BytesIO()
    Image.fromarray(pixels).save(buffer, format=fmt)
    return buffer.getvalue()


class Attachments(unittest.TestCase):
    """Images the reviewer attaches to a note: uploaded, named by the note, shown, printed for the agent."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")

    def upload(self, data):
        reply = self.app.handle("POST", review.UPLOAD, {}, data)
        return reply.status, json.loads(reply.body)

    def note(self, data):
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps({"camera": CAMERA, **data}).encode())
        return reply.status, json.loads(reply.body)

    def test_upload_note_show_and_print(self):
        status, first = self.upload(png())
        self.assertEqual(status, 201)
        self.assertRegex(first["file"], r"^[0-9a-f]{16}\.png$")
        self.assertEqual(self.upload(png()), (201, first))                     # the same image is kept once
        _, second = self.upload(png(fmt="JPEG"))
        self.assertTrue(second["file"].endswith(".jpg"))
        status, note = self.note({"text": "Like this", "attachments": [first["file"], second["file"]]})
        self.assertEqual((status, note["attachments"]), (201, [first["file"], second["file"]]))
        shown = self.app.handle("GET", f"/attachments/{second['file']}", {})
        self.assertEqual((shown.status, shown.content_type), (200, "image/jpeg"))
        self.assertEqual(self.app.handle("GET", "/attachments/../notes.json", {}).status, 404)
        out = run(["--root", str(self.bear.root), "notes", "bear"])
        self.assertIn(f"attached image: mobs/bear/review/attachments/{first['file']}", out)
        self.assertTrue((self.bear.root / f"mobs/bear/review/attachments/{second['file']}").is_file())

    def test_answers_to_questions_carry_images(self):
        _, image = self.upload(png())
        review.ask_questions(self.bear.folder, [{"header": "Tail", "question": "How long?"}])

        def answer(names):
            asked = review.load_questions(self.bear.folder)["at"]
            body = {"asked": asked, "answers": [{"picked": [], "text": "Shorter, like this"}], "attachments": names}
            reply = self.app.handle("POST", "/api/questions", {}, json.dumps(body).encode())
            return reply.status, json.loads(reply.body)
        self.assertEqual(answer(["0123456789abcdef.png"])[0], 400)                # not uploaded
        self.assertIsNotNone(review.load_questions(self.bear.folder))             # still open
        status, note = answer([image["file"]])
        self.assertEqual((status, note["attachments"]), (201, [image["file"]]))
        out = run(["--root", str(self.bear.root), "notes", "bear"])
        self.assertIn(f"attached image: mobs/bear/review/attachments/{image['file']}", out)

    def test_only_readable_images_of_the_four_types(self):
        for data in (b"not an image", png(fmt="BMP"), png()[:20]):
            self.assertEqual(self.upload(data)[0], 400)
        self.assertEqual(self.upload(png(fmt="GIF"))[0], 201)
        self.assertEqual(self.upload(png(fmt="WEBP"))[0], 201)
        with mock.patch.object(review, "MAX_ATTACHMENT", 50):
            status, reply = self.upload(png())
        self.assertEqual(status, 400)
        self.assertIn("larger than", reply["error"])
        self.assertFalse((review.attachments_path(self.bear.folder) / "x.tmp").exists())

    def test_a_note_names_only_uploaded_images(self):
        _, image = self.upload(png())
        for names in (["0123456789abcdef.png"], ["../waiting"], "x.png", [image["file"]] * (review.MAX_ATTACHMENTS + 1)):
            self.assertEqual(self.note({"text": "x", "attachments": names})[0], 400, names)
        self.assertEqual(review.load_notes(self.bear.folder)["notes"], [])

    def test_deleting_a_note_removes_images_no_other_note_names(self):
        _, a = self.upload(png())
        _, b = self.upload(png(fmt="JPEG"))
        self.note({"text": "one", "attachments": [a["file"], b["file"]]})
        self.note({"text": "two", "attachments": [a["file"]]})
        folder = review.attachments_path(self.bear.folder)
        self.app.handle("DELETE", "/api/notes/1", {})
        self.assertEqual(sorted(p.name for p in folder.iterdir()), [a["file"]])
        self.app.handle("DELETE", "/api/notes/2", {})
        self.assertEqual(list(folder.iterdir()), [])


class Port(unittest.TestCase):
    """Each mob's page has a port of its own in the dynamic range, so pages in several worktrees run at once."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")

    def serve(self):
        server = review.serve_free(self.app)
        self.addCleanup(server.server_close)
        return server.server_address[1]

    def test_the_same_port_at_every_start(self):
        self.assertIn(review.mob_port("bear"), review.DYNAMIC_PORTS)
        self.assertEqual(review.mob_port("bear"), review.mob_port("bear"))
        self.assertNotEqual(review.mob_port("bear"), review.mob_port("red_fox"))

    def test_a_free_port_of_the_range_when_it_is_taken(self):
        first = self.serve()
        second = self.serve()                              # the mob's port is taken now
        self.assertIn(second, review.DYNAMIC_PORTS)
        self.assertNotEqual(first, second)


class Upload(unittest.TestCase):
    """The upload through a real socket: an image body, with a body limit of its own."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.server = review.serve(review.App(self.bear.root, "bear"), 0)
        self.port = self.server.server_address[1]
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.addCleanup(self.server.server_close)
        self.addCleanup(self.server.shutdown)

    def request(self, path, data, ctype):
        req = urllib.request.Request(f"http://127.0.0.1:{self.port}{path}", method="POST", data=data,
                                     headers={"Content-Type": ctype})
        try:
            with urllib.request.urlopen(req, timeout=5) as reply:
                return reply.status, json.loads(reply.read())
        except urllib.error.HTTPError as e:
            return e.code, json.loads(e.read() or b"{}")

    def test_the_upload_alone_takes_a_large_image_body(self):
        image = png((300, 300), noise=True)
        self.assertGreater(len(image), review.MAX_BODY)
        status, reply = self.request(review.UPLOAD, image, "image/png")
        self.assertEqual(status, 201)
        self.assertEqual(self.request(review.UPLOAD, image, "application/json")[0], 403)
        self.assertEqual(self.request(review.UPLOAD, image, "text/plain")[0], 403)      # as a cross-site form
        big = json.dumps({"text": "x" * review.MAX_BODY}).encode()
        self.assertEqual(self.request("/api/notes", big, "application/json")[0], 413)
        with mock.patch.object(review, "MAX_ATTACHMENT", 1000):
            status, reply = self.request(review.UPLOAD, image, "image/png")
        self.assertEqual(status, 413)
        self.assertIn("larger than", reply["error"])


class Context(unittest.TestCase):
    """A note keeps where the reviewer was: the view, the animation's frame and the model's build."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")

    def note(self, data):
        reply = self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "x", **data}).encode())
        self.assertEqual(reply.status, 201, reply.body)
        return json.loads(reply.body)

    def text(self, note):
        return "\n".join(review.note_text(note, "bear", "animated", self.bear.folder))

    def test_animation_frame_and_playing(self):
        note = self.note({"camera": {**CAMERA, "animation": "walk", "time": 0.1667}, "stage": "animated",
                          "view": {"tab": "animated", "playing": True, "frame": 5, "fps": 30}})
        self.assertEqual(note["playback"], {"length": 1.2, "fps": 30, "frame": 5, "frames": 36, "playing": True})
        text = self.text(note)
        self.assertIn("    animation: walk at 0.17 s of 1.20 s (frame 5 of 36 at 30 fps, playing)", text)
        self.assertIn("    where: the Animation tab, on the model", text)
        self.assertNotIn("walk at 0.1667", text.split("camera:")[1])          # no longer on the camera line
        rest = self.note({"camera": CAMERA, "view": {"tab": "model"}})
        self.assertIn("    animation: rest pose", self.text(rest))
        odd = self.note({"camera": {**CAMERA, "animation": "walk", "time": 0.5},
                         "view": {"tab": "animated", "frame": 99, "fps": 60}})
        self.assertEqual((odd["playback"]["frame"], odd["playback"]["frames"]), (30, 72))   # from the time instead

    def test_the_model_build_and_a_rebuild(self):
        note = self.note({"camera": CAMERA, "view": {"tab": "texture"}})
        self.assertEqual(note["version"], review.model_version(self.bear.folder / "bear.bbmodel"))
        self.assertIn(f"    model: the main model (bear.bbmodel), build {note['version']['hash']} of", self.text(note))
        self.assertNotIn("rebuilt", self.text(note))
        coat = {**note, "model": "bear.bbmodel:dark"}       # a note on a coat: the build is the file's, not gone
        self.assertNotIn("gone", self.text(coat))
        self.assertNotIn("rebuilt", self.text(coat))
        self.bear.edit_model(shorten_snout)
        self.assertIn("the model has been rebuilt since this note", self.text(coat))
        self.assertIn("the model has been rebuilt since this note", self.text(note))
        self.assertIn("rebuilt since this note", run(["--root", str(self.bear.root), "notes", "bear"]))
        self.assertEqual(review.model_kind("bear_shaggy.bbmodel", "bear"), "the form 'shaggy' (bear_shaggy.bbmodel)")
        self.assertEqual(review.model_kind("bear.bbmodel:dark", "bear"), "the coat 'dark' of the main model (bear.bbmodel)")
        self.assertEqual(review.model_kind("options/a.bbmodel", "bear"), "the option file options/a.bbmodel")

    def test_where_names_the_view(self):
        flat = self.note({"camera": {**CAMERA, "flat": True, "grid": True}, "stage": "texture",
                          "view": {"tab": "texture", "sheet": True, "compare": "nothing.bbmodel"}})
        self.assertIn("    where: the Texture tab, on the model, in flat grey, texel grid on, texture sheet open beside it",
                      self.text(flat))
        model_tab = self.note({"camera": {**CAMERA, "flat": True}, "stage": "model", "view": {"tab": "model"}})
        self.assertIn("    where: the Model tab, on the model\n", self.text(model_tab) + "\n")     # flat is its default
        refs = self.bear.folder / "refs"
        refs.mkdir()
        Image.new("RGB", (8, 8)).save(refs / "side.png")
        ref = self.note({"target": {"kind": "ref", "file": "side.png", "pixel": [1, 2]}, "stage": "concept",
                         "view": {"tab": "concept", "ref": "enlarged"}})
        self.assertIn("    where: reference image refs/side.png, enlarged, on the Concept tab", self.text(ref))
        self.assertNotIn("model:", self.text(ref))
        self.assertNotIn("view", self.note({"camera": CAMERA, "view": {"tab": "elsewhere"}}))

    def test_notes_written_before_stay_readable(self):
        old = {"number": 3, "text": "Faster", "stage": "animated", "created": "2026-11-01T10:00:00Z",
               "model": "bear.bbmodel", "camera": {**CAMERA, "animation": "walk", "time": 0.1},
               "point": None, "status": "open", "reply": None}
        text = self.text(old)
        self.assertIn("    animation: walk at 0.10 s\n", text + "\n")
        self.assertIn("    model: the main model (bear.bbmodel)\n", text + "\n")
        self.assertNotIn("where:", text)




class Sketch(unittest.TestCase):
    """A sketch on the model (voxels, outlines, painted texels) goes with a note and is printed for the agent."""

    SKULL = {"part": "body/head", "cube": "skull"}

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")

    def post(self, data):
        return self.app.handle("POST", "/api/notes", {}, json.dumps({"text": "x", **data}).encode())

    def voxel(self, at, kind="solid", face="up"):
        return {"kind": kind, **self.SKULL, "face": face, "from": at, "size": [1, 1, 1]}

    def texel(self, sheet, colour, ramp=None, step=None):
        return {**self.SKULL, "face": "north", "sheet": sheet, "colour": colour, "ramp": ramp, "step": step}

    def sketch(self):
        fur = json.loads(self.app.handle("GET", "/api/palettes", {}).body)[0]["colours"]
        return {"voxels": [self.voxel([0, 22, -12]), self.voxel([1, 22, -12]), self.voxel([1, 23, -12]),
                           self.voxel([-1, 18, -17], "outline", "north")],
                "texels": [self.texel([72, 32], fur[3], "bear_fur", 3), self.texel([73, 32], fur[3], "bear_fur", 3),
                           self.texel([75, 32], fur[3], "bear_fur", 3), self.texel([72, 33], "ff0000")]}

    def test_the_card_ramps_for_the_colour_picker(self):
        ramps = json.loads(self.app.handle("GET", "/api/palettes", {}).body)
        self.assertEqual([r["name"] for r in ramps], ["bear_fur", "bear_muzzle", "panda_brown", "bear_dark"])
        self.assertEqual(ramps[-1]["colours"], ["3f342a", "29231c"])

    def test_kept_with_the_note_merged_and_exact(self):
        reply = self.post({"camera": CAMERA, "pixel": [320, 260], "sketch": self.sketch()})
        self.assertEqual(reply.status, 201, reply.body)
        kept = review.load_notes(self.bear.folder)["notes"][0]["sketch"]
        solid, column, outline = kept["voxels"]
        self.assertEqual((solid["from"], solid["size"]), ([0, 22, -12], [2, 1, 1]))        # two cells side by side
        self.assertEqual((column["from"], column["size"]), ([1, 23, -12], [1, 1, 1]))
        self.assertEqual(solid["model"], {"from": [0.0, 22.0, -12.0], "to": [2.0, 23.0, -11.0]})
        self.assertEqual((outline["kind"], outline["face"]), ("outline", "north"))
        painted = kept["texels"]
        self.assertEqual(painted[0], {**self.SKULL, "face": "north", "texel": [1, 1], "sheet": [72, 32],
                                      "colour": painted[0]["colour"], "ramp": "bear_fur", "step": 3})
        self.assertEqual((painted[3]["colour"], painted[3]["ramp"], painted[3]["step"]), ("ff0000", None, None))

    def test_a_rotated_part_keeps_its_own_grid(self):
        def turn_skull(data):
            skull = next(e for e in data["elements"] if e["name"] == "skull")
            skull["rotation"], skull["origin"] = [0, 90, 0], [0, 18, -12]
        self.bear.edit_model(turn_skull)
        note = json.loads(self.post({"camera": CAMERA, "sketch": {"voxels": [self.voxel([4, 14, -16], face="east")]}})
                          .body)
        voxel = note["sketch"]["voxels"][0]
        self.assertEqual(voxel["from"], [4, 14, -16])                       # the cube's own coordinates
        self.assertIn(tuple(voxel["model"]["from"]), {(-4.0, 14.0, -16.0), (4.0, 14.0, -8.0)})   # turned 90 degrees

    def test_refused_when_it_does_not_fit(self):
        bad = [{"voxels": [{**self.voxel([0, 0, 0]), "cube": "nose"}]},
               {"voxels": [{**self.voxel([0, 0, 0]), "face": "front"}]},
               {"voxels": [{**self.voxel([0, 0, 0]), "kind": "dotted"}]},
               {"voxels": [{**self.voxel([0.5, 0, 0])}]},
               {"texels": [self.texel([0, 0], "ff0000")]},                             # not on that face
               {"texels": [self.texel([72, 32], "ff0000", "bear_fur", 3)]},             # not that ramp's colour
               {"texels": [self.texel([72, 32], "red")]}]
        for sketch in bad:
            self.assertEqual(self.post({"camera": CAMERA, "sketch": sketch}).status, 400, sketch)
        self.assertEqual(self.post({"target": {"kind": "card", "table": "animations"}, "sketch": self.sketch()})
                         .status, 400)
        general = json.loads(self.post({"camera": CAMERA, "pixel": None, "sketch": self.sketch()}).body)
        self.assertIsNone(general["point"])                                  # a general note carries one too
        self.assertEqual(len(general["sketch"]["texels"]), 4)
        self.assertNotIn("sketch", json.loads(self.post({"camera": CAMERA, "sketch": {}}).body))

    def test_notes_prints_it(self):
        self.post({"camera": CAMERA, "pixel": [320, 260], "sketch": self.sketch()})
        out = run(["--root", str(self.bear.root), "notes", "bear"])
        fur = self.sketch()["texels"][0]["colour"]
        for line in [
                "    sketch: 3 solid voxel(s), 1 outline voxel(s), 4 painted texel(s)",
                f"      ({sketch.MEANING})",
                "      solid 2 x 1 x 1 texels on body/head/skull, face up, from (0, 22, -12) to (2, 23, -11) in the "
                "cube's coordinates; model (0, 22, -12) to (2, 23, -11)",
                "      outline 1 x 1 x 1 texels on body/head/skull, face north, from (-1, 18, -17) to (0, 19, -16) in "
                "the cube's coordinates; model (-1, 18, -17) to (0, 19, -16)",
                f"      paint 3 texel(s) {fur} (bear_fur step 3) on body/head/skull, face north, at (1..2, 1) (4, 1) "
                "(u, v on the face; the face starts at (71, 31) on the texture sheet)",
                "      paint 1 texel(s) ff0000 (custom, NOT IN THE CARD'S RAMPS) on body/head/skull, face north, at "
                "(1, 2) (u, v on the face; the face starts at (71, 31) on the texture sheet)"]:
            self.assertIn(line + "\n", out)

    def test_a_selection_goes_with_the_note(self):
        """What the reviewer selected (parts, a cube without some cells, single cells) is kept and printed."""
        selection = [{"kind": "group", "part": "body/head"},
                     {"kind": "cube", "part": "body", "cube": "chest", "except": [[0, 15, -5], [0, 15, -5]]},
                     {"kind": "voxel", "part": "body/head", "cube": "snout", "cell": [0, 15, -18]},
                     {"kind": "voxel", "part": "body/head", "cube": "snout", "cell": [1, 15, -18]}]
        reply = self.post({"camera": CAMERA, "pixel": None, "selection": selection})
        self.assertEqual(reply.status, 201)
        kept = json.loads(reply.body)["selection"]
        self.assertEqual(kept[1]["except"], [[0, 15, -5]])                   # each cell once
        self.assertEqual(kept[2]["model"], [0.5, 15.5, -17.5])
        text = "\n".join(review.note_text(json.loads(reply.body), "bear"))
        self.assertIn("    selected: (the reviewer selected these; the note is about them)", text)
        self.assertIn("      part body/head, everything in it", text)
        self.assertIn("      cube body/chest, all but 1 cell(s): (0, 15, -5)", text)
        self.assertIn("      2 cell(s) of cube body/head/snout: (0, 15, -18) [model (0.5, 15.5, -17.5)] (1, 15, -18)", text)
        self.assertNotIn("selection", json.loads(self.post({"camera": CAMERA, "selection": []}).body))
        for bad in ([{"kind": "group", "part": "body/wing"}],
                    [{"kind": "voxel", "part": "body/head", "cube": "snout", "cell": [0, 15, -16]}],   # outside
                    [{"kind": "cube", "part": "body", "cube": "wing"}],
                    [{"kind": "part", "part": "body"}], "body"):
            self.assertEqual(self.post({"camera": CAMERA, "selection": bad}).status, 400, bad)

    def test_paint_on_a_sketched_voxel(self):
        """A face of a solid sketched voxel may be painted; not one of an outline or of no voxel."""
        fur = json.loads(self.app.handle("GET", "/api/palettes", {}).body)[0]["colours"]
        on = lambda cell, face="up": {**self.SKULL, "face": face, "voxel": cell, "colour": fur[2],
                                      "ramp": "bear_fur", "step": 2}
        voxels = [self.voxel([0, 22, -12]), self.voxel([1, 22, -12]), self.voxel([-1, 18, -17], "outline", "north")]
        note = json.loads(self.post({"camera": CAMERA, "sketch": {"voxels": voxels,
                                     "texels": [on([1, 22, -12]), on([1, 22, -12], "east")]}}).body)
        painted = note["sketch"]["texels"]
        self.assertEqual(painted[0], {**self.SKULL, "face": "up", "voxel": [1, 22, -12], "model": [1.5, 22.5, -11.5],
                                      "colour": fur[2], "ramp": "bear_fur", "step": 2})
        self.assertEqual(painted[1]["face"], "east")
        text = "\n".join(review.note_text(note, "bear"))
        self.assertIn(f"      paint 2 face(s) of the sketched voxels {fur[2]} (bear_fur step 2) on body/head/skull: "
                      "up of (1, 22, -12), east of (1, 22, -12) (the voxel's cell in the cube's coordinates)", text)
        for bad in (on([-1, 18, -17]), on([5, 5, 5])):                     # an outline's cell, no voxel
            self.assertEqual(self.post({"camera": CAMERA, "sketch": {"voxels": voxels, "texels": [bad]}}).status,
                             400, bad)

    def test_a_note_on_the_texture_sheet(self):
        """Texels clicked on the texture sheet are kept with the faces they lie on and printed as the note's place."""
        reply = self.post({"camera": CAMERA, "pixel": None, "texels": [[72, 32], [72, 32], [73, 32]],
                           "view": {"tab": "texture", "sheet": True}})
        self.assertEqual(reply.status, 201, reply.body)
        note = json.loads(reply.body)
        self.assertEqual(note["sheet"][0], {"sheet": [72, 32], "faces": [{**self.SKULL, "face": "north",
                                                                          "texel": [1, 1]}]})
        self.assertEqual(len(note["sheet"]), 2)                               # each texel once
        text = "\n".join(review.note_text(note, "bear"))
        self.assertIn("    at: 2 texels of the texture sheet, all meant together: 1. texel (72, 32) of the texture "
                      "sheet: body/head/skull face north texel (1, 1); 2. texel (73, 32)", text)
        self.assertIn("    where: the Texture tab, on the texture sheet", text)
        self.assertNotIn("texture sheet open beside it", text)
        one = json.loads(self.post({"camera": CAMERA, "texels": [[0, 0]]}).body)
        self.assertEqual(review._point_text(one), "texel (0, 0) of the texture sheet: no face uses it")
        for bad in ({"camera": CAMERA, "texels": [[9999, 0]]}, {"camera": CAMERA, "texels": []},
                    {"target": {"kind": "card", "table": "animations"}, "texels": [[72, 32]]}):
            self.assertEqual(self.post(bad).status, 400, bad)

    def test_points_on_the_model_the_sheet_and_references_together(self):
        """Shift-clicks across the model, the texture sheet and reference images make one note on all of them."""
        (self.bear.folder / "refs").mkdir()
        Image.new("RGB", (40, 30)).save(self.bear.folder / "refs" / "side.png")
        reply = self.post({"camera": CAMERA, "pixel": [320, 260], "texels": [[72, 32]],
                           "refs": [{"file": "side.png", "pixel": [12, 7]}, {"file": "side.png", "pixel": [12, 7]}],
                           "view": {"tab": "texture", "sheet": True}})
        self.assertEqual(reply.status, 201, reply.body)
        note = json.loads(reply.body)
        self.assertEqual((note["point"]["cube"], len(note["sheet"]), note["refs"]),
                         ("chest", 1, [{"file": "side.png", "pixel": [12, 7]}]))
        text = "\n".join(review.note_text(note, "bear"))
        self.assertIn("    at: 3 points, all meant together: 1. part body, cube chest, face", text)
        self.assertIn("; 2. texel (72, 32) of the texture sheet: body/head/skull face north texel (1, 1); "
                      "3. reference image refs/side.png, pixel (12, 7)\n", text)
        self.assertIn("    where: the Texture tab, on the model, the texture sheet and reference image "
                      "refs/side.png\n", text)
        for bad in ([{"file": "side.png", "pixel": [40, 0]}], [{"file": "x.png", "pixel": [0, 0]}], {"file": "side.png"}):
            self.assertEqual(self.post({"camera": CAMERA, "refs": bad}).status, 400, bad)

    def test_notes_without_a_sketch_load_unchanged(self):
        old = {"number": 1, "text": "Shorter", "stage": "model", "created": "2026-11-01T10:00:00Z",
               "model": "bear.bbmodel", "camera": CAMERA, "point": None, "status": "open", "reply": None}
        data = review.load_notes(self.bear.folder)
        data["notes"], data["next"] = [old], 2
        review.save_notes(self.bear.folder, data)
        self.assertEqual(json.loads(self.app.handle("GET", "/api/notes", {}).body)["notes"], [old])
        self.assertNotIn("sketch", "\n".join(review.note_text(old, "bear")))
        self.assertNotIn("sketch", json.loads(self.post({"camera": CAMERA}).body))


class Withdraw(unittest.TestCase):
    """The agent takes back the reviewer's latest approval or Ship, only before it moved on."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.folder = self.bear.folder

    def events(self, *kinds, stage="animated", at="2026-12-01T10:00:00Z"):
        data = review.load_notes(self.folder)
        data["events"] = [{"kind": k, "stage": s, "at": at, "open_notes": []} for k, s in kinds]
        review.save_notes(self.folder, data)

    def progress(self):
        return review.progress(review.load_notes(self.folder)["events"])

    def test_a_stage_approval_until_the_card_moves_on(self):
        self.bear.edit_card('stage = "animated"', 'stage = "model"')
        self.events(("stage_ok", "concept"), ("stage_ok", "model"))
        self.assertEqual(len(review.wait(self.folder, 0.01, poll=0.01)[1]), 2)    # the agent got the approvals
        event = review.withdraw_approval(self.folder, "The legs float a texel above the ground")
        self.assertEqual((event["kind"], event["of"], event["stage"]), ("withdraw", "stage_ok", "model"))
        self.assertEqual(self.progress()["approved"], ["concept"])
        self.assertIn("you took back the approval of stage 'model': The legs float", review.event_text(event))
        with self.assertRaisesRegex(ValueError, "no approval to take back"):     # not twice in a row
            review.withdraw_approval(self.folder, "Again")
        self.assertIsNone(review.wait(self.folder, 0.01, poll=0.01))            # the agent's own act wakes nothing
        with self.assertRaisesRegex(ValueError, "say why"):
            review.withdraw_approval(self.folder, " ")

    def test_refused_once_in_the_next_stage(self):
        self.bear.edit_card('stage = "animated"', 'stage = "texture"')
        self.events(("stage_ok", "concept"), ("stage_ok", "model"))
        with self.assertRaisesRegex(ValueError, "already in stage 'texture'"):
            review.withdraw_approval(self.folder, "Too late")
        self.assertEqual(self.progress()["approved"], ["concept", "model"])

    def test_ship_until_ship_committed_it(self):
        self.events(("stage_ok", "animated"), ("ship", "animated"))
        review.withdraw_approval(self.folder, "The idle loop jumps at the end")
        self.assertFalse(self.progress()["shipped"])
        self.assertEqual(self.progress()["approved"], ["animated"])
        self.events(("stage_ok", "animated"), ("ship", "animated"))
        review.mark_shipped(self.folder)
        with self.assertRaisesRegex(ValueError, "already committed the Ship"):
            review.withdraw_approval(self.folder, "Too late")
        self.assertTrue(self.progress()["shipped"])

    def test_refused_once_a_variant_is_built_after_the_approval(self):
        self.bear.edit_card("[animations]", '[variants]\nshaggy = "Long fur"\n\n[animations]')
        self.events(("stage_ok", "animated"), at="2020-01-01T00:00:00Z")
        shutil.copy(self.folder / "bear.bbmodel", self.folder / "bear_shaggy.bbmodel")
        with self.assertRaisesRegex(ValueError, "variants step has begun"):
            review.withdraw_approval(self.folder, "Too late")
        os.utime(self.folder / "bear_shaggy.bbmodel", (0, 0))                   # built before the approval
        review.withdraw_approval(self.folder, "The walk needs another pass")

    def test_the_command(self):
        self.bear.edit_card('stage = "animated"', 'stage = "texture"')
        self.events(("stage_ok", "texture"))
        out = run(["--root", str(self.bear.root), "notes", "bear", "--withdraw", "The belly is too flat"])
        self.assertIn("you took back the approval of stage 'texture'", out)
        with self.assertRaises(SystemExit):
            run(["--root", str(self.bear.root), "notes", "bear", "--withdraw", "Again"])



def lengthen_snout(data):
    element(data, "snout")["from"][2] -= 1


CAM = {"yaw": 0, "pitch": 0}


class Threads(unittest.TestCase):
    """A note is a thread: further instructions and revert requests are rounds of the same note."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.root = ["--root", str(self.bear.root)]
        self.shots = self.bear.folder / "review" / "shots"

    def post(self, path, data):
        return self.app.handle("POST", path, {}, json.dumps(data).encode())

    def note_on_the_snout(self):
        self.post("/api/notes", {"text": "Snout shorter", "camera": {"yaw": 0, "pitch": 0}, "pixel": [320, 260]})

    def test_further_instructions_on_the_same_note(self):
        self.note_on_the_snout()
        self.assertEqual(self.post("/api/notes/1", {"status": "open", "text": "more"}).status, 400)   # not answered
        self.bear.edit_model(shorten_snout)
        review.resolve(self.bear.folder, 1, "snout 4 -> 3 texels")
        self.assertEqual(self.post("/api/notes/1", {"status": "open", "text": "  "}).status, 400)     # words needed
        self.assertEqual(self.post(review.UPLOAD, {}).status, 400)
        image = json.loads(self.app.handle("POST", review.UPLOAD, {}, png()).body)["file"]
        note = json.loads(self.post("/api/notes/1", {"status": "open", "text": "one texel more",
                                                     "attachments": [image]}).body)
        self.assertEqual((note["number"], note["status"], note["reply"]["text"]), (1, "open", "snout 4 -> 3 texels"))
        self.assertEqual(review.load_notes(self.bear.folder)["next"], 2)          # no new note number
        self.assertEqual([r["kind"] for r in review.note_rounds(note)], ["note", "instruction"])
        self.assertEqual((self.shots / "note_1_r2_before.png").read_bytes(),
                         (self.shots / "note_1_after.png").read_bytes())
        notes, _, _ = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual([n["number"] for n in notes], [1])
        out = run(self.root + ["notes", "bear"])
        self.assertIn("1 open note(s)", out)
        thread = out[out.index("#1  [animated]"):]
        for line in ("    a thread of 2 rounds, oldest first; round 2 is the latest, open: answer it",
                     "    Snout shorter", "    reply (", "    round 2, further instructions (",
                     "      one texel more", f"      attached image: mobs/bear/review/attachments/{image}",
                     "      >>> the current instruction, not answered yet: python tools/assets.py notes bear "
                     "--resolve 1 --reply \"...\""):
            self.assertIn(line, thread)
        self.assertLess(thread.index("Snout shorter"), thread.index("    round 2, further"))
        with self.assertRaises(review.Unverified):                    # compared with round 1's after: no change
            review.resolve(self.bear.folder, 1, "done")
        self.bear.edit_model(shorten_snout)
        out = run(self.root + ["notes", "bear", "--resolve", "1", "--reply", "snout 3 -> 2 texels"])
        self.assertIn("resolved #1 round 2: snout 3 -> 2 texels", out)
        note = review.load_notes(self.bear.folder)["notes"][0]
        self.assertEqual((note["status"], note["reply"]["text"], note["rounds"][0]["reply"]["text"]),
                         ("resolved", "snout 4 -> 3 texels", "snout 3 -> 2 texels"))
        self.assertTrue((self.shots / "note_1_r2_after.png").is_file())
        self.assertNotIn(">>>", run(self.root + ["notes", "bear"]))
        self.assertEqual(self.post("/api/notes/1", {"status": "accepted"}).status, 200)
        self.assertEqual(self.post("/api/notes/1", {"status": "open", "text": "and rounder"}).status, 200)
        self.assertEqual(len(review.load_notes(self.bear.folder)["notes"][0]["rounds"]), 2)
        self.app.handle("DELETE", "/api/notes/1", {})
        self.assertEqual(list(self.shots.iterdir()), [])
        self.assertEqual(list(review.attachments_path(self.bear.folder).iterdir()), [])

    def test_english_for_a_further_instruction(self):
        self.post("/api/notes", {"text": "Schwanz kürzer", "camera": CAM})
        review.resolve(self.bear.folder, 1, "tail 10 -> 8 texels")
        self.post("/api/notes/1", {"status": "open", "text": "noch etwas kürzer"})
        out = run(self.root + ["notes", "bear", "--english", "1", "--text", "a bit shorter still"])
        self.assertIn("#1 round 2 in English: a bit shorter still", out)
        run(self.root + ["notes", "bear", "--english", "1", "--round", "1", "--text", "Tail shorter"])
        note = review.load_notes(self.bear.folder)["notes"][0]
        self.assertEqual((note["text"], note["original"]), ("Tail shorter", "Schwanz kürzer"))
        self.assertEqual((note["rounds"][0]["text"], note["rounds"][0]["original"]),
                         ("a bit shorter still", "noch etwas kürzer"))
        self.assertIn("      original: noch etwas kürzer", run(self.root + ["notes", "bear"]))
        for bad in (["--round", "3"], ["--round", "0"]):
            with self.assertRaises(SystemExit):
                run(self.root + ["notes", "bear", "--english", "1", "--text", "x"] + bad)
        with self.assertRaises(SystemExit):
            run(self.root + ["notes", "bear", "--round", "2"])                # --round goes with --english

    def test_old_notes_load_and_print_unchanged(self):
        repository = BEAR.parents[4]
        for path in sorted(repository.glob("mobs/*/review/notes.json")):
            raw = path.read_bytes()
            data = json.loads(raw)
            for note in data["notes"]:
                self.assertEqual(review.note_rounds(note)[0]["text"], note["text"])
                lines = review.note_text(note, path.parts[-3], "animated", path.parents[1], data)
                if not note.get("rounds"):                     # a thread prints its rounds; an old note none
                    self.assertFalse(any("round 2" in line for line in lines))
                if note.get("earlier"):
                    self.assertTrue(any(line.startswith("    earlier reply") for line in lines))
            run(["--root", str(repository), "notes", path.parts[-3]])
            self.assertEqual(path.read_bytes(), raw)


class Revert(unittest.TestCase):
    """The reviewer asks the agent to undo what it changed for a note; each answer records its diff."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.root = ["--root", str(self.bear.root)]
        self.bear.write("build.py", "SNOUT = 4\nTAIL = 10\n")

    def post(self, path, data):
        return self.app.handle("POST", path, {}, json.dumps(data).encode())

    def test_diffs_are_recorded_and_shared(self):
        self.post("/api/notes", {"text": "Snout shorter", "camera": CAM})
        self.post("/api/notes", {"text": "Tail shorter", "camera": CAM})
        review.wait(self.bear.folder, 0.001, poll=0.01)                    # a fresh batch: the sources are copied
        self.assertEqual((review.source_path(self.bear.folder) / "build.py").read_text(), "SNOUT = 4\nTAIL = 10\n")
        self.bear.write("build.py", "SNOUT = 3\nTAIL = 8\n")
        review.wait(self.bear.folder, 0.001, poll=0.01)                    # still unanswered: the copy stays
        out = run(self.root + ["notes", "bear", "--resolve", "1", "--reply", "snout 4 -> 3"])
        change = review.load_notes(self.bear.folder)["notes"][0]["reply"]["change"]
        diff = (review.changes_path(self.bear.folder) / f"{change}.diff").read_text()
        self.assertIn("--- a/mobs/bear/build.py\n+++ b/mobs/bear/build.py\n", diff)
        self.assertIn("-SNOUT = 4\n-TAIL = 10\n+SNOUT = 3\n+TAIL = 8\n", diff)
        self.assertIn(f"change recorded: diff: mobs/bear/review/changes/{change}.diff", out)
        review.resolve(self.bear.folder, 2, "tail 10 -> 8")                  # the same build: the same diff
        data = review.load_notes(self.bear.folder)
        self.assertEqual(data["notes"][1]["reply"]["change"], change)
        self.assertIn("changed together with #2", review.change_text(self.bear.folder, data, data["notes"][0]["reply"], 1))
        self.post("/api/notes", {"text": "Ears rounder", "camera": CAM})
        review.wait(self.bear.folder, 0.001, poll=0.01)                    # a new batch shares no earlier diff
        self.assertIsNone(review.resolve(self.bear.folder, 3, "no source change, --force")["reply"]["change"])

    def test_revert_request_and_answer(self):
        self.post("/api/notes", {"text": "Snout shorter", "camera": CAM})
        self.post("/api/notes", {"text": "Tail shorter", "camera": CAM})
        review.wait(self.bear.folder, 0.001, poll=0.01)
        self.bear.write("build.py", "SNOUT = 3\nTAIL = 8\n")
        review.resolve(self.bear.folder, 1, "snout 4 -> 3")
        review.resolve(self.bear.folder, 2, "tail 10 -> 8")
        self.assertEqual(self.post("/api/notes/1", {"status": "accepted"}).status, 200)
        note = json.loads(self.post("/api/notes/1", {"status": "revert", "text": "it looked better before"}).body)
        self.assertEqual((note["status"], note["rounds"][0]["kind"], note["rounds"][0]["reverts"]), ("revert", "revert", 1))
        self.assertEqual([n["number"] for n in review.open_notes(review.load_notes(self.bear.folder))], [1])
        notes, _, _ = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual([n["number"] for n in notes], [1])
        out = run(self.root + ["notes", "bear"])
        change = review.load_notes(self.bear.folder)["notes"][0]["reply"]["change"]
        self.assertIn("1 open note(s) (1 revert request(s))", out)
        for line in ("    round 2, REVERT REQUESTED (", "): undo what you changed for round 1",
                     "      reason: it looked better before",
                     f"      your change then: diff: mobs/bear/review/changes/{change}.diff, changed together with #2",
                     "      keep what later notes changed on top of it; undo only this note's change, build, then "
                     "answer: python tools/assets.py notes bear --resolve 1 --reply \"...\""):
            self.assertIn(line, out)
        self.bear.write("build.py", "SNOUT = 4\nTAIL = 8\n")
        out = run(self.root + ["notes", "bear", "--resolve", "1", "--reply", "snout 3 -> 4 again"])
        self.assertIn("reverted #1 round 2: snout 3 -> 4 again", out)
        note = review.load_notes(self.bear.folder)["notes"][0]
        self.assertEqual(note["status"], "reverted")
        self.assertEqual(review.open_notes(review.load_notes(self.bear.folder)), [])
        self.assertIn("#1 reverted: Snout shorter (a thread of 2 rounds; the latest answer:)", run(self.root + ["notes", "bear"]))
        self.assertEqual(self.post("/api/notes/1", {"status": "revert"}).status, 400)       # not twice
        self.assertEqual(self.post("/api/notes/1", {"status": "accepted"}).status, 400)
        self.assertEqual(self.post("/api/notes/1", {"status": "open", "text": "a texel shorter"}).status, 200)

    def test_a_revert_on_a_point_compares_with_the_reverted_answer(self):
        self.post("/api/notes", {"text": "Snout shorter", "camera": {"yaw": 0, "pitch": 0}, "pixel": [320, 260]})
        self.bear.edit_model(shorten_snout)
        review.resolve(self.bear.folder, 1, "snout 4 -> 3")
        self.post("/api/notes/1", {"status": "revert"})
        shots = self.bear.folder / "review" / "shots"
        self.assertEqual((shots / "note_1_r2_before.png").read_bytes(), (shots / "note_1_after.png").read_bytes())
        self.assertIn("      round 2, REVERT REQUESTED"[2:], run(self.root + ["notes", "bear"]))
        with self.assertRaises(review.Unverified):
            review.resolve(self.bear.folder, 1, "undone")
        self.bear.edit_model(lengthen_snout)
        note = review.resolve(self.bear.folder, 1, "snout 3 -> 4")
        self.assertGreater(note["rounds"][0]["reply"]["evidence"]["region_changed"], 0)
        self.assertEqual(note["status"], "reverted")

    def test_answers_without_a_diff_say_so(self):
        self.post("/api/notes", {"text": "Snout shorter", "camera": CAM})
        review.resolve(self.bear.folder, 1, "snout 4 -> 3")             # no copy of the sources yet: none recorded
        data = review.load_notes(self.bear.folder)
        self.assertNotIn("change", data["notes"][0]["reply"])
        self.assertIn("no diff was recorded for that answer", review.change_text(self.bear.folder, data,
                                                                                  data["notes"][0]["reply"], 1))
        self.assertIn("is not on this computer", review.change_text(self.bear.folder, data, {"change": "abc"}, 1))
        self.post("/api/notes/1", {"status": "revert"})
        self.assertIn("      your change then: no diff was recorded for that answer", run(self.root + ["notes", "bear"]))

    def test_the_review_files_are_not_committed(self):
        ignored = (BEAR.parents[4] / ".gitignore").read_text(encoding="utf-8").splitlines()
        for path in ("mobs/*/review/source/", "mobs/*/review/changes/", "mobs/*/review/language.json"):
            self.assertIn(path, ignored)


class AcceptAll(unittest.TestCase):
    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")

    def post(self, path, data):
        return self.app.handle("POST", path, {}, json.dumps(data).encode())

    def statuses(self):
        return [n["status"] for n in review.load_notes(self.bear.folder)["notes"]]

    def test_all_or_nothing(self):
        for text in ("a", "b", "c", "d"):
            self.post("/api/notes", {"text": text, "camera": CAM})
        for number in (1, 2, 4):
            review.resolve(self.bear.folder, number, "done")
        self.post("/api/notes/4", {"status": "revert"})
        reply = self.post("/api/notes/accept", {"numbers": [1, 2, 3]})
        self.assertEqual(reply.status, 409)
        self.assertIn("#3 is open", json.loads(reply.body)["error"])
        self.assertEqual(self.statuses(), ["resolved", "resolved", "open", "revert"])
        self.assertEqual(json.loads(self.post("/api/notes/accept", {"numbers": [1, 2]}).body), [1, 2])
        self.assertEqual(self.statuses(), ["accepted", "accepted", "open", "revert"])
        for bad in ({}, {"numbers": []}, {"numbers": ["1"]}, {"numbers": [9]}):
            self.assertEqual(self.post("/api/notes/accept", bad).status, 400)
        _, _, accepted = review.wait(self.bear.folder, 0.001, poll=0.01)
        self.assertEqual(accepted, [1, 2])


class Language(unittest.TestCase):
    """The language selected on the page reaches the agent."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.app = review.App(self.bear.root, "bear")
        self.root = ["--root", str(self.bear.root)]

    def post(self, path, data):
        return self.app.handle("POST", path, {}, json.dumps(data).encode())

    def test_stored_outside_the_notes(self):
        self.assertIsNone(review.load_language(self.bear.folder))
        self.assertTrue(review.language_line(self.bear.folder).startswith(
            "REVIEWER'S LANGUAGE: none selected yet: the review page has not been opened."))
        self.assertEqual(self.post("/api/language", {"lang": "fr"}).status, 400)
        self.assertEqual(self.post("/api/language", {"lang": "de"}).status, 200)
        self.assertEqual(review.load_language(self.bear.folder), "de")
        self.assertFalse(review.notes_path(self.bear.folder).exists())
        self.assertEqual(review.language_line(self.bear.folder),
                         "REVIEWER'S LANGUAGE: German (de), selected on the review page. Write everything the reviewer "
                         "reads in German: your --ask messages in German; answers, questions and option labels in "
                         "English with their German in mobs/bear/review/de.json.")
        self.post("/api/language", {"lang": "en"})
        self.assertEqual(review.language_line(self.bear.folder), "REVIEWER'S LANGUAGE: English (en), selected on the "
                         "review page. Write everything the reviewer reads in English.")

    def test_what_is_sent_records_the_pages_language(self):
        self.post("/api/language", {"lang": "en"})
        note = json.loads(self.post("/api/notes", {"text": "Schnauze kürzer", "lang": "de", "camera": CAM}).body)
        self.assertEqual(note["page_lang"], "de")
        self.assertEqual(json.loads(self.post("/api/notes", {"text": "x", "camera": CAM}).body)["page_lang"], "en")   # the stored one
        review.resolve(self.bear.folder, 1, "done")
        self.post("/api/notes/1", {"status": "open", "text": "mehr", "lang": "de"})
        self.bear.listen()
        event = json.loads(self.post("/api/events", {"kind": "stage_ok", "lang": "de"}).body)
        self.assertEqual(event["page_lang"], "de")
        out = run(self.root + ["notes", "bear"])
        self.assertIn("    written with the page in German", out)
        self.assertIn("    round 2, further instructions (", out)
        self.assertIn(", page in German):", out)
        self.assertIn("(WARNING: open notes #1, #2; page in German)", out)

    def test_every_command_says_it_first(self):
        self.post("/api/language", {"lang": "de"})
        self.post("/api/notes", {"text": "x", "camera": CAM})
        first = "REVIEWER'S LANGUAGE: German (de)"
        for args in (["notes", "bear"], ["notes", "bear", "--ask", "Fertig"],
                     ["notes", "bear", "--resolve", "1", "--reply", "done"],
                     ["notes", "bear", "--question", "Wie lang?", "--header", "Schwanz"],
                     ["notes", "bear", "--english", "1", "--text", "x"]):
            self.assertTrue(run(self.root + args).startswith(first), args)
        with contextlib.redirect_stdout(io.StringIO()) as out:
            cli.main(self.root + ["notes", "bear", "--wait", "--timeout", "0.001"])
        self.assertTrue(out.getvalue().startswith(first))

    def test_a_change_ends_the_wait_and_is_named(self):
        self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))     # no page yet: nothing to say
        self.post("/api/language", {"lang": "de"})
        self.assertIn("LANGUAGE CHANGED since your last wait: from no language (the page was not open) to German",
                      run(self.root + ["notes", "bear"]))
        with contextlib.redirect_stdout(io.StringIO()) as out:
            self.assertEqual(cli.main(self.root + ["notes", "bear", "--wait", "--timeout", "0.001"]), 0)
        self.assertIn("ARRIVED: 0 open note(s), 0 new approval/Ship/reopen/confirm event(s), the reviewer's language "
                      "changed", out.getvalue())
        self.assertIsNone(review.wait(self.bear.folder, 0.001, poll=0.01))     # handed over once
        self.assertNotIn("LANGUAGE CHANGED", run(self.root + ["notes", "bear"]))
        timer = threading.Timer(0.1, lambda: self.post("/api/language", {"lang": "en"}))
        timer.start()
        self.addCleanup(timer.cancel)
        with contextlib.redirect_stdout(io.StringIO()) as out:
            self.assertEqual(cli.main(self.root + ["notes", "bear", "--wait", "--timeout", "0.1"]), 0)
        text = out.getvalue()
        self.assertIn("LANGUAGE CHANGED since your last wait: from German to English; write from now on in English.",
                      text)
        self.assertIn("REVIEWER'S LANGUAGE: English (en)", text[text.index("LANGUAGE CHANGED"):])

    def test_ask_warns_about_german_missing(self):
        self.assertNotIn("WARNING", run(self.root + ["notes", "bear", "--ask", "ready"]))
        self.post("/api/language", {"lang": "de"})
        (self.bear.folder / "review" / "de.json").write_text(json.dumps({"Bear": "Bär"}), encoding="utf-8")
        self.post("/api/notes", {"text": "x", "camera": CAM})
        review.resolve(self.bear.folder, 1, "snout 4 -> 3")
        out = run(self.root + ["notes", "bear", "--ask", "Fertig"])
        self.assertIn("WARNING: German is selected, but mobs/bear/review/de.json has no German for", out)
        self.assertIn('"snout 4 -> 3"', out)
        self.assertNotIn('"Bear"', out)


if __name__ == "__main__":
    unittest.main()
