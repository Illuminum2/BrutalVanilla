import json
import unittest

from helpers import BEAR, BearCopy

from brutalvanilla import bbmodel


class ReadBear(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = bbmodel.load(BEAR)

    def test_meta(self):
        m = self.model
        self.assertEqual((m.format_version, m.model_format, m.resolution), ("5.0", "modded_entity", (128, 64)))

    def test_tree(self):
        roots = {g.name for g in self.model.roots}
        self.assertEqual(roots, {"body", "hind_leg_right", "hind_leg_left"})
        groups = {g.name: g for g in self.model.groups()}
        self.assertEqual(len(groups), 9)
        self.assertEqual(groups["ear_left"].parent.name, "head")
        self.assertEqual(groups["head"].origin, (0.0, 18.0, -10.0))
        body_cubes = [c.name for c in groups["body"].children if isinstance(c, bbmodel.Cube)]
        self.assertEqual(body_cubes, ["chest", "rump"])

    def test_cubes(self):
        cubes = {c.name: c for c in self.model.cubes}
        self.assertEqual(len(cubes), 11)
        self.assertEqual(cubes["chest"].uv_offset, (0.0, 0.0))      # absent in the file: Blockbench's default
        self.assertEqual(cubes["rump"].uv_offset, (50.0, 0.0))
        self.assertEqual(cubes["rump"].size, (14.0, 10.0, 11.0))
        self.assertTrue(all(c.box_uv and c.parent for c in cubes.values()))

    def test_textures(self):
        self.assertEqual([t.name for t in self.model.textures], ["bear", "bear_blink"])
        self.assertEqual(self.model.textures[0].image().size, (128, 64))

    def test_animations(self):
        anims = {a.name: a for a in self.model.animations}
        walk = anims["animation.bear.walk"]
        self.assertEqual((walk.loop, walk.length), ("loop", 1.2))
        tail = next(a for a in walk.animators if a.name == "tail")
        self.assertEqual(len(tail.keyframes), 9)
        self.assertEqual(tail.keyframes[2].points, [(0.0, -10.0, 0.0)])
        self.assertEqual(tail.keyframes[2].interpolation, "catmullrom")
        idle = anims["animation.bear.idle"]
        self.assertIn("scale", {k.channel for a in idle.animators for k in a.keyframes})


class ReadOlderLayout(unittest.TestCase):
    def test_nested_groups_and_old_keyframe_signs(self):
        bear = BearCopy()
        self.addCleanup(bear.close)

        def to_old_layout(data):
            groups = {g["uuid"]: g for g in data.pop("groups")}

            def nest(entry):
                if isinstance(entry, str):
                    return entry
                g = dict(groups[entry["uuid"]])
                g["children"] = [nest(c) for c in entry["children"]]
                return g
            data["outliner"] = [nest(e) for e in data["outliner"]]
            data["meta"]["format_version"] = "4.10"
        bear.edit_model(to_old_layout)
        old = bbmodel.load(bear.folder / "bear.bbmodel")
        new = bbmodel.load(BEAR)
        self.assertEqual([(g.name, g.origin, g.parent and g.parent.name) for g in old.groups()],
                         [(g.name, g.origin, g.parent and g.parent.name) for g in new.groups()])
        rear_old = next(a for a in old.animations if a.name.endswith("rear")).animators[0].keyframes[3]
        rear_new = next(a for a in new.animations if a.name.endswith("rear")).animators[0].keyframes[3]
        self.assertEqual(rear_old.points[0][0], -rear_new.points[0][0])

    def test_not_a_model(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        path = bear.folder / "bear.bbmodel"
        path.write_text(json.dumps({"elements": []}), encoding="utf-8")
        with self.assertRaises(bbmodel.ModelError):
            bbmodel.load(path)


if __name__ == "__main__":
    unittest.main()
