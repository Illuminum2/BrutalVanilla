"""Each rule of docs/mobs/layout.md, broken once in a clean copy of the bear."""
import base64
import io
import unittest

from helpers import APPROVED, BearCopy, animation, element
import numpy as np
from PIL import Image

from brutalvanilla import bbmodel, check, texture


def png_data_url(width, height, colour=(0x88, 0x61, 0x3f, 255)):
    buffer = io.BytesIO()
    Image.new("RGBA", (width, height), colour).save(buffer, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buffer.getvalue()).decode()


class Rules(unittest.TestCase):
    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)

    def problems(self):
        return check.check_mob(self.bear.root, "bear")

    def assertOnly(self, *fragments):
        """Exactly one problem per fragment, each containing it."""
        problems = self.problems()
        self.assertEqual(len(problems), len(fragments), "\n".join(problems))
        for fragment, line in zip(fragments, problems):
            self.assertIn(fragment, line)

    def test_clean_copy_passes(self):
        self.assertEqual(self.problems(), [])

    # The mob card

    def test_missing_field(self):
        self.bear.edit_card('habitat = "Cool forests and mountain slopes"\n', "")
        self.assertOnly("mob.toml: field 'habitat' is missing")

    def test_unknown_field(self):
        self.bear.edit_card('tier = "common"', 'tier = "common"\ncolour = "brown"')
        self.assertOnly("unknown field 'colour'")

    def test_bad_value(self):
        self.bear.edit_card('tier = "common"', 'tier = "rare"')
        self.assertOnly("field 'tier' is 'rare'")

    def test_bad_size(self):
        self.bear.edit_card("height = 1.5", "height = 0")
        self.assertOnly("field 'size'")

    def test_id_mismatch(self):
        self.bear.edit_card('id = "bear"', 'id = "brown_bear"')
        self.assertOnly("id is 'brown_bear' but the folder is 'bear'")

    def test_unknown_rig(self):
        self.bear.edit_card('rig = "quadruped"', 'rig = "hexapod"')
        self.assertOnly("rig 'hexapod' has no file")

    def test_unknown_palette(self):
        self.bear.edit_card('"bear_dark"]', '"bear_dark", "moss"]')
        self.assertOnly("palette 'moss' has no file")

    def test_stages_need_no_approval(self):
        self.bear.edit_card(APPROVED, "[approved]\n")
        self.assertEqual(self.problems(), [])

    def test_approval_of_unknown_stage(self):
        self.bear.edit_card("model = 2026-11-08", "rigging = 2026-11-08")
        self.assertOnly("[approved] has 'rigging'")

    def test_texture_needs_palettes(self):
        self.bear.edit_card('stage = "animated"', 'stage = "model"')
        self.bear.edit_card('palettes = ["bear_fur", "bear_muzzle", "panda_brown", "bear_dark"]', "palettes = []")
        self.assertEqual(self.problems(), [])
        self.bear.edit_card('stage = "model"', 'stage = "texture"')
        self.assertTrue(any("palettes is empty" in line for line in self.problems()))

    def test_variants(self):
        self.bear.edit_card("[animations]", '[variants]\nshaggy = "Long fur tufts on the shoulders"\n\n[animations]')
        (self.bear.folder / "bear_shaggy.bbmodel").write_bytes(
            (self.bear.folder / "bear.bbmodel").read_bytes().replace(b'"textures":[{"name":"bear"', b'"textures":[{"name":"bear_shaggy"'))
        self.assertEqual(self.problems(), [])
        self.bear.edit_card('shaggy = "Long fur tufts on the shoulders"', 'Shaggy = ""')
        self.assertOnly("[variants] name 'Shaggy' is not snake_case", "[variants] 'Shaggy' has no description")

    def test_planned_animations(self):
        self.bear.edit_card("[animations]", '[planned]\ndig = "Digs for roots"\n\n[animations]')
        self.assertEqual(self.problems(), [])
        self.bear.edit_card('dig = "Digs for roots"', 'walk = "Again"\nFish = ""')
        self.assertOnly("[planned] name 'Fish' is not snake_case", "[planned] 'Fish' has no description",
                        "'walk' is in both [animations] and [planned]",
                        "[planned] 'Fish' is not in the animation vocabulary")

    def test_walk_table(self):
        """[walk] length must be the walk animation's (the bear's is 1.2 s)."""
        self.assertEqual(self.problems(), [])
        self.bear.edit_card("length = 1.2", "length = 1.0")
        self.assertOnly("[walk] length is 1 s but the walk animation is 1.2 s")
        self.bear.edit_card("stride = 0.613\n", "")
        self.assertOnly("[walk] is {'length': 1.0}")

    def test_approval_not_a_date(self):
        self.bear.edit_card("model = 2026-11-08", 'model = "soon"')
        self.assertOnly("[approved] model is 'soon', not a date")

    def test_unreadable_card(self):
        self.bear.write("mob.toml", "id = \n")
        self.assertOnly("is not valid TOML")

    # Model rules

    def test_format(self):
        self.bear.edit_model(lambda d: d["meta"].update(model_format="bedrock"))
        self.assertOnly("format is 'bedrock', not Modded Entity")

    def test_per_face_uv(self):
        self.bear.edit_model(lambda d: element(d, "tail").update(box_uv=False))
        self.assertOnly("cube 'tail' uses per-face UV")

    def test_uv_offset(self):
        self.bear.edit_model(lambda d: element(d, "tail").update(uv_offset=[110.5, 24]))
        self.assertOnly("cube 'tail' has UV offset 110.5, 24")

    def test_whole_texels(self):
        self.bear.edit_model(lambda d: element(d, "tail").update(to=[1, 19, 14.5]))
        self.assertOnly("cube 'tail' spans")

    def test_group_pivot(self):
        self.bear.edit_model(lambda d: next(g for g in d["groups"] if g["name"] == "tail").update(origin=[0, 19.5, 12]))
        self.assertOnly("group 'tail' has its pivot at 0, 19.5, 12")

    def test_mesh(self):
        self.bear.edit_model(lambda d: element(d, "tail").update(type="mesh"))
        self.assertOnly("cube 'tail' is a mesh")

    def test_loose_cube(self):
        def loosen(d):
            tail = element(d, "tail")["uuid"]
            tail_group = next(g for g in d["outliner"][0]["children"] if tail in g.get("children", []))
            tail_group["children"].remove(tail)
            d["outliner"].append(tail)
        self.bear.edit_model(loosen)
        self.assertOnly("cube 'tail' is not in a group")

    def test_feet_on_ground(self):
        def lift(d):
            for e in d["elements"]:
                e["from"][1] += 1
                e["to"][1] += 1
        self.bear.edit_model(lift)
        self.assertOnly("the lowest point is at y = 1")

    def test_part_names(self):
        def rename(d):
            next(g for g in d["groups"] if g["name"] == "tail")["name"] = "root"
            next(g for g in d["groups"] if g["name"] == "ear_left")["name"] = "ear_right"
            for a in d["animations"]:      # keep the animators pointing at existing names
                for an in a["animators"].values():
                    an["name"] = {"tail": "root", "ear_left": "ear_right"}.get(an["name"], an["name"])
        self.bear.edit_model(rename)
        self.assertOnly("2 groups are named 'ear_right'", "a group is named 'root'")

    def test_rig_part_missing(self):
        def rename(d):
            next(g for g in d["groups"] if g["name"] == "head")["name"] = "skull_part"
            for a in d["animations"]:
                for an in a["animators"].values():
                    if an["name"] == "head":
                        an["name"] = "skull_part"
        self.bear.edit_model(rename)
        self.assertOnly("the rig's part 'head' is missing")

    # Textures

    def test_texture_not_png(self):
        self.bear.edit_model(lambda d: d["textures"][1].update(source="data:image/jpeg;base64,AAAA"))
        self.assertOnly("texture 'bear_blink' is not an embedded PNG")

    def test_texture_linked(self):
        self.bear.edit_model(lambda d: d["textures"][1].pop("source"))
        self.assertOnly("texture 'bear_blink' is not an embedded PNG")

    def test_texture_size(self):
        self.bear.edit_model(lambda d: d["textures"][1].update(source=png_data_url(256, 128)))
        self.assertOnly("texture 'bear_blink' is 256x128")

    def test_texture_name(self):
        self.bear.edit_model(lambda d: d["textures"][1].update(name="blink"))
        self.assertOnly("texture 'blink' is not named 'bear' or 'bear_<variant>'")

    def test_main_texture_needed(self):
        self.bear.edit_model(lambda d: d["textures"][0].update(name="bear_brown"))
        self.assertOnly("no texture named 'bear'")

    def test_colours_from_ramps(self):
        self.bear.edit_model(lambda d: d["textures"][1].update(source=png_data_url(128, 64, (1, 2, 3, 255))))
        problems = self.problems()
        self.assertEqual(len(problems), 1, problems)
        self.assertIn("texture 'bear_blink' has 1 colours not in the card's ramps", problems[0])
        self.assertIn("#010203 (8192 texels, e.g. chest up 0,0)", problems[0])

    def test_flush_faces(self):
        # The tail sunk into the rump with its back flush with the rump's back: both backs flicker.
        def sink(d):
            rump, tail = element(d, "rump"), element(d, "tail")
            depth = tail["to"][2] - tail["from"][2]
            tail["to"][2], tail["from"][2] = rump["to"][2], rump["to"][2] - depth
        self.bear.edit_model(sink)
        self.assertOnly("cubes 'rump' and 'tail' have faces in one plane looking the same way, painted differently")

    def test_flush_faces_painted_alike_pass(self):
        """A leg's top row on the body's side is the usual build: fine once both carry the same colours."""
        def sink(d):
            rump, tail = element(d, "rump"), element(d, "tail")
            depth = tail["to"][2] - tail["from"][2]
            tail["to"][2], tail["from"][2] = rump["to"][2], rump["to"][2] - depth
        self.bear.edit_model(sink)
        path = self.bear.folder / "bear.bbmodel"
        model = bbmodel.load(path)
        sheet = texture.Sheet(model)
        sheet.pixels[:] = np.array(model.textures[0].image().convert("RGBA"))
        self.assertGreater(sheet.match_flush(), 0)
        self.assertEqual(sheet.match_flush(), 0)
        out = io.BytesIO()
        sheet.image.save(out, "PNG")
        def paint(d):
            d["textures"][0]["source"] = "data:image/png;base64," + base64.b64encode(out.getvalue()).decode()
        self.bear.edit_model(paint)
        self.assertFalse([l for l in self.problems() if "one plane" in l])

    def test_flat_texture_warns(self):
        warnings = []
        self.bear.edit_card('stage = "animated"', 'stage = "texture"')
        self.assertEqual(check.check_mob(self.bear.root, "bear", warnings), [])
        warnings = [w for w in warnings if "texture" in w]
        self.assertEqual(warnings, [])
        self.bear.edit_model(lambda d: d["textures"][0].update(source=png_data_url(128, 64, (0x88, 0x61, 0x3f, 255))))
        self.assertEqual(check.check_mob(self.bear.root, "bear", warnings), [])
        warnings = [w for w in warnings if "texture" in w]
        self.assertEqual(len(warnings), 1, warnings)
        self.assertIn("texture 'bear': ", warnings[0])
        self.assertIn("one-colour block of 6x6 texels or more: chest", warnings[0])

    def test_transparent_texels_ignored(self):
        self.bear.edit_model(lambda d: d["textures"][1].update(source=png_data_url(128, 64, (1, 2, 3, 0))))
        self.assertEqual(self.problems(), [])

    # Animations

    def test_animation_name(self):
        self.bear.edit_model(lambda d: animation(d, "rear").update(name="rear"))
        self.assertOnly("animation 'rear' is not named animation.bear.<name>",
                        "animation 'rear' from the card is missing")

    def test_interpolation(self):
        def step(d):
            for an in animation(d, "idle")["animators"].values():
                for k in an.get("keyframes", []):
                    if an["name"] == "tail":
                        k["interpolation"] = "step"
        self.bear.edit_model(step)
        self.assertOnly("uses step keyframes on 'tail'")

    def test_molang(self):
        def molang(d):
            an = next(a for a in animation(d, "walk")["animators"].values() if a["name"] == "tail")
            an["keyframes"][1]["data_points"][0]["y"] = "math.sin(query.anim_time * 300) * 10"
        self.bear.edit_model(molang)
        self.assertOnly("has Molang on 'tail'")

    def test_effect_keyframes(self):
        def effect(d):
            animation(d, "rear")["animators"]["effects"] = {
                "name": "Effects", "type": "effect",
                "keyframes": [{"channel": "sound", "time": 0.5, "interpolation": "linear",
                               "data_points": [{"effect": "roar"}]}]}
        self.bear.edit_model(effect)
        self.assertOnly("has effect keyframes")

    def test_animation_moves_missing_part(self):
        def ghost(d):
            an = next(a for a in animation(d, "walk")["animators"].values() if a["name"] == "tail")
            an["name"] = "jaw"
        self.bear.edit_model(ghost)
        self.assertOnly("moves 'jaw', which is not a part of the model")

    def test_model_animation_not_on_card(self):
        self.bear.edit_card('rear = "Rising on the hind legs before an attack"\n', "")
        self.assertOnly("the model's animation 'rear' is not in [animations]")

    def test_card_animation_missing_from_model(self):
        self.bear.edit_card('rear = "Rising', 'shake = "Shaking the head"\nrear = "Rising')
        self.assertOnly("animation 'shake' from the card is missing")

    def test_rig_animation_on_card(self):
        self.bear.edit_model(lambda d: d["animations"].remove(animation(d, "idle")))
        self.bear.edit_card('idle = "Standing still"\n', "")
        self.assertOnly("the rig's animation 'breathe' is not in [animations]")

    def test_an_old_idle_stands_for_breathe_with_a_warning(self):
        """A mob from before the ambients keeps its idle until its animations are next updated."""
        self.assertOnly()
        self.assertIn("mobs/bear/mob.toml: 'idle' is the old way to stand", "\n".join(self.warnings()))

    def test_breathe_needs_no_idle(self):
        self.bear.edit_model(lambda d: animation(d, "idle").update(name="animation.bear.breathe"))
        self.bear.edit_card('idle = "Standing still"', 'breathe = "Breathing"')
        self.assertOnly()
        self.assertNotIn("the old way to stand", "\n".join(self.warnings()))

    # The animation vocabulary (style/animations.toml) and the rig's wanted animations

    def warnings(self):
        found = []
        self.assertEqual(check.check_mob(self.bear.root, "bear", found), [])
        return found

    def test_name_not_in_vocabulary(self):
        self.bear.edit_card('[walk]', '[planned]\nsomersault = "Head over heels"\n\n[walk]')
        self.assertOnly("[planned] 'somersault' is not in the animation vocabulary")

    def test_old_name_warns_with_the_new_one(self):
        self.bear.edit_card('[walk]', '[planned]\ntakeoff = "Into the air"\n\n[walk]')
        self.assertIn("[planned] 'takeoff' is called 'take_off' in the vocabulary", "\n".join(self.warnings()))

    def test_rig_wants_run_sleep_and_one_way_to_eat(self):
        """The bear has walk, idle and rear: the quadruped rig wants run, sleep and one way of eating."""
        wanted = [w for w in self.warnings() if "the rig wants" in w]
        self.assertEqual(len(wanted), 3, wanted)
        self.assertIn("one of graze, browse, eat_held, eat_ground", wanted[-1])
        self.bear.edit_card('[walk]', '[planned]\neat_ground = "Tearing at food"\n\n[walk]')
        self.assertEqual(len([w for w in self.warnings() if "the rig wants" in w]), 3)
        self.bear.edit_card('[planned]\neat_ground', 'eat_ground')
        self.bear.edit_model(lambda d: d["animations"].append(dict(animation(d, "rear"), name="animation.bear.eat_ground")))
        self.assertEqual(len([w for w in self.warnings() if "the rig wants" in w]), 2)

    def test_run_table_is_optional(self):
        """The stride is read from the clip; a table the card still has must agree with it."""
        def add_run(d):
            d["animations"].append(dict(animation(d, "walk"), name="animation.bear.run", length=0.6))
        self.bear.edit_model(add_run)
        self.bear.edit_card('rear = "Rising', 'run = "Running"\nrear = "Rising')
        self.assertNotIn("[run]", "\n".join(self.warnings()))
        self.bear.edit_card("[walk]", "[run]\nstride = 0.452\nlength = 0.6\n\n[walk]")   # within 1 %
        self.assertNotIn("[run]", "\n".join(self.warnings()))
        self.bear.edit_card("stride = 0.452\nlength = 0.6", "stride = 0.46\nlength = 0.6")
        self.assertIn("[run] stride is 0.46, but the run animation's feet travel 0.449 blocks per cycle",
                      "\n".join(self.warnings()))
        self.bear.edit_card("length = 0.6", "length = 0.5")
        self.assertOnly("[run] length is 0.5 s but the run animation is 0.6 s")

    def test_core_loop_mode(self):
        self.bear.edit_model(lambda d: animation(d, "walk").update(loop="once"))
        self.assertIn("animation 'walk' is 'once', the vocabulary says 'loop'", "\n".join(self.warnings()))

    # Stages

    def test_animated_needs_behaviour(self):
        (self.bear.folder / "behaviour.md").unlink()
        self.assertOnly("behaviour.md: missing")

    def test_model_stage_needs_no_texture(self):
        self.bear.edit_card('stage = "animated"', 'stage = "model"')

        def untextured(d):
            d["textures"] = []
            for e in d["elements"]:
                for face in e["faces"].values():
                    face.pop("texture", None)
        self.bear.edit_model(untextured)
        self.assertEqual(self.problems(), [])

    def test_texture_stage_needs_texture(self):
        self.bear.edit_card('stage = "animated"', 'stage = "texture"')
        self.bear.edit_model(lambda d: d.update(textures=[]))
        problems = self.problems()
        self.assertTrue(any("no texture named 'bear'" in line for line in problems), problems)

    def test_concept_needs_no_model_and_no_behaviour(self):
        self.bear.edit_card('stage = "animated"', 'stage = "concept"')
        (self.bear.folder / "bear.bbmodel").unlink()
        (self.bear.folder / "behaviour.md").unlink()
        self.assertEqual(self.problems(), [])

    def test_model_stage_needs_behaviour(self):
        self.bear.edit_card('stage = "animated"', 'stage = "model"')
        (self.bear.folder / "behaviour.md").unlink()
        self.assertOnly("behaviour.md: missing")

    def test_model_missing(self):
        (self.bear.folder / "bear.bbmodel").unlink()
        self.assertOnly("bear.bbmodel: missing")

    # Previews

    def test_previews(self):
        from brutalvanilla import cli
        self.assertEqual(cli.main(["--root", str(self.bear.root), "preview", "bear"]), 0)
        self.assertEqual(self.problems(), [])
        self.bear.edit_model(lambda d: element(d, "tail").update(to=[1, 19, 15]))
        (self.bear.folder / "preview" / "notes.txt").write_text("x", encoding="utf-8")
        self.assertOnly("notes.txt: is not an image the preview tool makes",
                        "turnaround.png: is out of date")

    def test_previews_keep_their_scale_and_work_is_ignored(self):
        from brutalvanilla import cli
        root = str(self.bear.root)
        cli.main(["--root", root, "preview", "bear", "--sheet-scale", "2", "--scale", "3"])
        cli.main(["--root", root, "preview", "bear", "--animation", "walk", "--frames", "2", "--scale", "3"])
        work = self.bear.folder / "preview" / "work"
        self.assertTrue((work / "front.png").exists() and (work / "anim_walk_1_left.png").exists())
        (work / "scratch.txt").write_text("x", encoding="utf-8")
        self.assertEqual(self.problems(), [])


SMALL_SCRIPT = """from brutalvanilla.build import Box, Model, Part


def build():
    mob = Model("bear")
    mob.add(Part("body", pivot=(0, 0, 0))).add(Box("torso", (2, 2, 2))).at((-1, 0, -1))
    return mob
"""


class Source(unittest.TestCase):
    """source = "script" compares the model with build.py; "blockbench" (hand-edited) does not."""

    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.bear.write("build.py", SMALL_SCRIPT)   # builds something other than the bear

    def problems(self):
        return [line for line in check.check_mob(self.bear.root, "bear") if "build.py" in line]

    def test_script_by_default_when_there_is_a_build_script(self):
        self.assertIn("differs from what build.py builds", "".join(self.problems()))

    def test_script(self):
        self.bear.edit_card('tier = "common"', 'tier = "common"\nsource = "script"')
        self.assertIn("differs from what build.py builds", "".join(self.problems()))

    def test_blockbench_is_not_compared(self):
        self.bear.edit_card('tier = "common"', 'tier = "common"\nsource = "blockbench"')
        self.assertEqual(self.problems(), [])

    def test_script_without_build_script(self):
        (self.bear.folder / "build.py").unlink()
        self.bear.edit_card('tier = "common"', 'tier = "common"\nsource = "script"')
        self.assertEqual(len(self.problems()), 1)
        self.assertIn("missing, but the card says source", self.problems()[0])

    def test_bad_source(self):
        self.bear.edit_card('tier = "common"', 'tier = "common"\nsource = "hand"')
        self.assertTrue(any("field 'source' is 'hand'" in line for line in check.check_mob(self.bear.root, "bear")))


class AllMobs(unittest.TestCase):
    def test_check_all_exit_code(self):
        from brutalvanilla import cli
        bear = BearCopy()
        self.addCleanup(bear.close)
        self.assertEqual(cli.main(["--root", str(bear.root), "check", "--all"]), 0)
        bear.edit_card('tier = "common"', 'tier = "rare"')
        self.assertEqual(cli.main(["--root", str(bear.root), "check", "--all"]), 1)


if __name__ == "__main__":
    unittest.main()
