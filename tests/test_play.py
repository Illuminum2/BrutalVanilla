"""How the game plays the clips (docs/mobs/animating.md#how-the-game-plays-a-clip): the vocabulary's `play`,
the card's [play] table, the rules on actions, loop sections and gestures, and the play-data file."""
import json
import tomllib
import unittest
from unittest import mock

import numpy as np
from helpers import BEAR, ROOT, BearCopy, clip, layered_bear

from brutalvanilla import bbmodel, check, geometry, play


GRAZE = {"head": [(0, 0), (1, 30), (3, 30), (4, 0)]}          # down, held, up: any stretch of the hold closes
NODDING = {"head": [(0, 0), (1, 30), (2, 20), (3, 30), (4, 0)]}


class Layers(unittest.TestCase):
    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)

    def check(self):
        warnings = []
        return check.check_mob(self.bear.root, "bear", warnings), warnings

    def assertOnly(self, *fragments):
        problems = self.check()[0]
        self.assertEqual(len(problems), len(fragments), "\n".join(problems))
        for fragment, line in zip(fragments, problems):
            self.assertIn(fragment, line)

    def add(self, name, length, keys, card_line, play_line=None, loop="once"):
        self.bear.edit_model(lambda d: clip(d, name, length, keys, loop))
        if card_line:
            self.bear.edit_card('rear = "Rising', f'{card_line}\nrear = "Rising')
        if play_line:
            self.bear.edit_card("[walk]", f"[play]\n{play_line}\n\n[walk]")

    # Actions

    def test_action_with_a_closed_loop_section_passes(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', "graze = { loop = [1.5, 2.5] }")
        self.assertOnly()

    def test_action_must_end_at_rest(self):
        self.add("graze", 4.0, {"head": [(0, 0), (1, 30), (4, 2)]}, 'graze = "Head down"')
        self.assertOnly("animation 'graze' ends off the rest pose ('head' rotation by 2 degrees)")

    def test_action_must_start_at_rest(self):
        self.add("graze", 4.0, {"head": [(0, 5), (1, 30), (4, 0)]}, 'graze = "Head down"')
        self.assertOnly("animation 'graze' starts off the rest pose")

    def test_whole_turns_are_rest(self):
        """A roll that ends two turns on shows the rest pose; a loop section may be one turn long."""
        self.add("death_roll", 4.0, {"body": [(0, 0), (1, 180), (2, 540), (3, 700), (4, 720)]},
                 'death_roll = "Spinning"', "death_roll = { loop = [1.0, 2.0] }")
        self.assertOnly()

    def test_vocabulary_may_name_the_pose_an_action_ends_in(self):
        """Taking off ends in the pose 'fly' starts with, not at rest."""
        self.add("take_off", 1.0, {"head": [(0, 0), (1, 40)]}, 'take_off = "Into the air"')
        self.assertOnly()
        self.add("fly", 1.0, {"head": [(0, 10), (0.5, 20), (1, 10)]}, 'fly = "Flapping"', loop="loop")
        problems, warnings = self.check()
        self.assertEqual(problems, [])
        self.assertIn("animation 'take_off' ends off the pose 'fly' starts with", "\n".join(warnings))

    def test_loop_section_must_close(self):
        self.add("graze", 4.0, NODDING, 'graze = "Head down"', "graze = { loop = [1.5, 3.0] }")
        self.assertOnly("the loop section 1.5 to 3 s of 'graze' does not close: 'head' rotation by 5 degrees")

    def test_loop_section_inside_the_clip(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', "graze = { loop = [1.5, 4.0] }")
        self.assertOnly("[play] 'graze' loop ends at 4 s, but the animation is 4 s long")

    def hold_warnings(self):
        problems, warnings = self.check()
        self.assertEqual(problems, [])
        return [w for w in warnings if "the loop section of 'graze' is short" in w]

    def test_a_hold_under_a_second_warns(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', "graze = { loop = [1.5, 2.2] }")
        self.assertEqual(len(self.hold_warnings()), 1)
        self.assertIn("(way in 0 to 1.5 s (1.5 s); hold 1.5 to 2.2 s (0.7 s); way out 2.2 to 4 s (1.8 s))",
                      self.hold_warnings()[0])

    def test_a_hold_under_a_third_of_the_longer_way_warns(self):
        """A 1.2 s hold after a 3.7 s way in: a sliver, though over a second."""
        self.add("graze", 6.0, {"head": [(0, 0), (1, 30), (5, 30), (6, 0)]}, 'graze = "Head down"',
                 "graze = { loop = [3.7, 4.9] }")
        self.assertEqual(len(self.hold_warnings()), 1)
        self.bear.edit_card("loop = [3.7, 4.9]", "loop = [1.2, 4.9]")
        self.assertEqual(self.hold_warnings(), [])

    def test_looping_action_warns(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', loop="loop")
        problems, warnings = self.check()
        self.assertEqual(problems, [])
        self.assertIn("animation 'graze' is 'loop', the vocabulary says 'once' (action). Make it once, from rest",
                      "\n".join(warnings))

    def test_charge_is_the_rush_alone(self):
        """'charge' is a gait: it loops, and nothing asks it to start at rest."""
        self.add("charge", 1.0, {"head": [(0, 20), (1, 20)]}, 'charge = "A rush"', loop="loop")
        problems, warnings = self.check()
        self.assertEqual(problems, [])
        self.assertNotIn("charge", "\n".join(warnings))

    # The [play] table

    def test_play_shapes(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"',
                 'graze = { loop = [2, 1], base = 3, claims = "tail", marks = { bite = "soon" }, speed = 2, '
                 'travel = { forward = 1, from = 0.5, to = 0.2 } }\nrear = 3')
        self.assertOnly("[play] 'graze' loop is [2, 1]", "[play] 'graze' base is 3", "[play] 'graze' claims is 'tail'",
                        "[play] 'graze' marks is", "[play] 'graze' has an unknown key 'speed'", "[play] 'graze' travel is",
                        "[play] 'rear' is 3")

    def test_travel_inside_the_clip(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', "graze = { travel = { forward = 1.0, from = 0.5, to = 4.5 } }")
        self.assertOnly("[play] 'graze' travel ends at 4.5 s, after the animation's 4 s")

    def test_travel_needs_a_gait_under_it(self):
        """The rear moves the legs, so its generated `with` is empty: nothing would move the feet."""
        self.bear.edit_card("[walk]", "[play]\nrear = { travel = { forward = 1.0, from = 0.5, to = 1.0 } }\n\n[walk]")
        self.assertOnly("[play] 'rear' has travel, but no gait plays under it")

    # Hurry stretches

    def hurry(self, stretch, loop="loop = [1.5, 2.5], "):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', f"graze = {{ {loop}hurry = {{ {stretch} }} }}")

    def test_hurry_from_the_loop_end_to_rest_passes(self):
        self.hurry("from = 2.5, to = 4.0, least = 1.0")
        self.assertOnly()
        self.assertEqual(self.write_play()["clips"]["graze"]["hurry"], {"from": 2.5, "to": 4.0, "least": 1.0})

    def test_hurry_shape(self):
        self.hurry("from = 3.0, to = 4.0, least = 0")
        self.assertOnly("[play] 'graze' hurry is {'from': 3.0, 'to': 4.0, 'least': 0}")

    def test_hurry_needs_a_loop_section(self):
        self.hurry("from = 3.0, to = 4.0, least = 1.0", loop="")
        self.assertOnly("[play] 'graze' has hurry, but no loop section")

    def test_hurry_starts_after_the_loop_section(self):
        self.hurry("from = 2.0, to = 4.0, least = 1.0")
        self.assertOnly("[play] 'graze' hurry starts at 2 s, inside the loop section (it ends at 2.5 s)")

    def test_hurry_inside_the_clip(self):
        self.hurry("from = 3.0, to = 4.5, least = 1.0")
        self.assertOnly("[play] 'graze' hurry ends at 4.5 s, after the animation's 4 s")

    def test_hurry_ends_near_rest(self):
        """The head is still 15 degrees down at 3.5 s; at 3.9 s it is 3 degrees down, which the fade hides."""
        self.hurry("from = 3.0, to = 3.5, least = 1.0")
        self.assertOnly("[play] 'graze' hurry ends at 3.5 s off the rest pose ('head' rotation by 15 degrees)")
        self.bear.edit_card("to = 3.5", "to = 3.9")
        self.assertOnly()

    def test_hurry_on_the_wrong_kind(self):
        self.bear.edit_card("[walk]", "[play]\nwalk = { hurry = { from = 0.2, to = 0.5, least = 1 } }\n\n[walk]")
        self.assertOnly("[play] 'walk' has hurry, but 'walk' is a gait")

    def test_base_is_ignored_with_a_warning(self):
        self.bear.edit_card("[walk]", "[play]\nrear = { base = 0 }\n\n[walk]")
        problems, warnings = self.check()
        self.assertEqual(problems, [])
        self.assertIn("[play] 'rear' has base, which the game no longer uses", "\n".join(warnings))
        self.assertNotIn("base", self.write_play()["clips"]["rear"])

    def test_play_names_an_animation_of_the_card(self):
        self.bear.edit_card("[walk]", "[play]\ngraze = { loop = [1, 2] }\n\n[walk]")
        self.assertOnly("[play] 'graze' is not in [animations]")

    def test_key_on_the_wrong_kind(self):
        self.bear.edit_card("[walk]", "[play]\nwalk = { loop = [0.2, 0.5] }\nrear = { every = [3, 10] }\n\n[walk]")
        self.assertOnly("[play] 'walk' has loop, but 'walk' is a gait", "[play] 'rear' has every, but 'rear' is a action")
        self.bear.edit_card("walk = { loop = [0.2, 0.5] }", "walk = { every = [3, 10] }")
        self.assertOnly("[play] 'walk' has every, but 'walk' is a gait", "[play] 'rear' has every")
        self.add("ear_flick_right", 0.4, self.FLICK, 'ear_flick = "An ear flicks back"')
        self.bear.edit_card("walk = { every = [3, 10] }", 'ear_flick = { claims = ["tail"] }')
        self.assertOnly("[play] 'ear_flick' has claims, but 'ear_flick' is a gesture", "[play] 'rear' has every")

    def test_claims_are_parts(self):
        self.bear.edit_card("[walk]", '[play]\nrear = { claims = ["tail", "jaw"], base = 0 }\n\n[walk]')
        self.assertOnly("[play] 'rear' claims 'jaw', which is not a part of the model")

    def test_mark_inside_the_clip(self):
        self.bear.edit_card("[walk]", "[play]\nrear = { marks = { top = 1.5, late = 9 } }\n\n[walk]")
        self.assertOnly("[play] 'rear' mark 'late' is at 9 s, after the animation's 3 s")

    # Gestures

    FLICK = {"ear_right": [(0, 0), (0.1, -18), (0.4, 0)]}

    def test_gesture_with_two_sides_is_one_name(self):
        self.add("ear_flick_right", 0.4, self.FLICK, 'ear_flick = "An ear flicks back"', "ear_flick = { every = [3, 10] }")
        self.bear.edit_model(lambda d: clip(d, "ear_flick_left", 0.4, {"ear_left": self.FLICK["ear_right"]}))
        self.assertOnly()

    def test_one_side_is_not_a_card_name(self):
        self.add("ear_flick_right", 0.4, self.FLICK, 'ear_flick_right = "The right ear flicks back"')
        self.assertOnly("[animations] 'ear_flick_right' is one side of the gesture 'ear_flick'",
                        "the model's animation 'ear_flick_right' is not in [animations]")

    def test_gesture_rules(self):
        keys = {"ear_right": [(0, 0), (0.1, -18), (2.5, 0)], "ear_left": [(0, 0), (0.1, -18), (2.5, 0)]}
        self.add("ear_flick_right", 2.5, keys, 'ear_flick = "An ear flicks back"', loop="loop")
        self.assertOnly("animation 'ear_flick_right' is 'loop', but a gesture plays once",
                        "animation 'ear_flick_right' is 2.5 s long, a gesture at most 2 s",
                        "animation 'ear_flick_right' moves ear_left, a part of the other side")

    # Ambients and gaits

    BREATH = {"body": [(0, 1), (2, 1.02), (4, 1)]}

    def test_ambient_loops(self):
        self.add("breathe", 4.0, {"head": [(0, 0), (2, 3), (4, 0)]}, 'breathe = "Breathing"', loop="once")
        self.assertOnly("animation 'breathe' is 'once', but an ambient loops")

    def test_gait_keys_no_scale(self):
        self.bear.edit_model(lambda d: clip(d, "trot", 1.0, self.BREATH, "loop", "scale"))
        self.bear.edit_card('rear = "Rising', 'trot = "Trotting"\nrear = "Rising')
        self.assertOnly("animation 'trot' scales body, but a gait keys no scale")

    def test_gesture_ends_at_rest(self):
        self.add("tail_swish", 1.0, {"tail": [(0, 0), (0.2, 25), (1, 3)]}, 'tail_swish = "Against flies"')
        self.assertOnly("animation 'tail_swish' ends off the rest pose")

    # The play-data file

    def write_play(self):
        card = tomllib.loads(self.bear.card())
        vocabulary = tomllib.loads((self.bear.root / check.VOCABULARY).read_text(encoding="utf-8"))
        data = play.play_data("bear", card, bbmodel.load(self.bear.folder / "bear.bbmodel"), vocabulary)
        self.bear.write("bear.play.json", play.dumps(data))
        return data

    def test_play_file_missing_warns(self):
        problems, warnings = self.check()
        self.assertEqual(problems, [])
        self.assertIn("mobs/bear/bear.play.json: missing. Run: python tools/assets.py play bear", "\n".join(warnings))

    def test_play_file_content(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', 'graze = { loop = [1.5, 2.5], claims = ["tail"], '
                 'travel = { forward = 1.0, from = 0.5, to = 1.0 } }')
        self.add("ear_flick_right", 0.4, self.FLICK, 'ear_flick = "An ear flicks back"')
        self.add("breathe", 4.0, {"body": [(0, 0), (2, 2), (4, 0)], "head": [(0, 0), (2, -2), (4, 0)],
                                  "tail": [(0, 0), (4, 0)]}, 'breathe = "Breathing"', loop="loop")
        self.bear.edit_card("graze = { loop", "ear_flick = { every = [3, 10] }\ngraze = { loop")
        self.bear.edit_card("[play]", '[play]\nrear = { marks = { top = 1.5 } }')
        clips = self.write_play()["clips"]
        self.assertEqual(clips["walk"], {"play": "gait", "length": 1.2, "loops": True, "stride": 0.613,
                                         "parts": clips["walk"]["parts"], "claims": [
                                             "body", "front_leg_left", "front_leg_right", "hind_leg_left",
                                             "hind_leg_right"]})
        self.assertEqual(clips["graze"], {"play": "action", "length": 4.0, "loops": False, "parts": ["head"],
                                          "claims": ["tail"], "loop": [1.5, 2.5], "with": ["walk"],
                                          "travel": {"forward": 1.0, "from": 0.5, "to": 1.0}})
        self.assertEqual(clips["rear"]["with"], [])                    # the rear moves the legs
        self.assertEqual(clips["rear"]["claims"], [])
        self.assertEqual(clips["ear_flick_right"], {"of": "ear_flick", "play": "gesture", "length": 0.4, "loops": False,
                                                    "parts": ["ear_right"], "claims": ["ear_right"],
                                                    "anchor": "ear_right", "every": [3, 10]})
        self.assertEqual(clips["breathe"], {"play": "ambient", "length": 4.0, "loops": True,
                                            "parts": ["body", "head"], "anchor": "body"})   # the tail never leaves rest
        problems, warnings = self.check()
        self.assertEqual(problems, [])
        self.assertNotIn("play.json", "\n".join(warnings))

    def test_a_gait_claims_what_the_card_adds(self):
        """Parts that carry the mob without being legs (wings, a tail fin): an action that moves one does not
        play over that gait."""
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', 'walk = { claims = ["head"] }')
        self.bear.edit_model(lambda d: clip(d, "swim", 1.0, {"tail": [(0, 0), (0.5, 5), (1, 0)]}, loop="loop"))
        self.bear.edit_card('rear = "Rising', 'swim = "Paddling"\nrear = "Rising')
        clips = self.write_play()["clips"]
        self.assertEqual(clips["walk"]["claims"], ["body", "front_leg_left", "front_leg_right", "head",
                                                   "hind_leg_left", "hind_leg_right"])
        self.assertEqual(clips["swim"]["claims"], ["body", "front_leg_left", "front_leg_right", "hind_leg_left",
                                                  "hind_leg_right"])
        self.assertEqual(clips["graze"]["with"], ["swim"])
        self.assertEqual(self.check()[0], [])

    def test_a_gait_that_claims_nothing_warns(self):
        """A model without legs (a fish): the card names what carries it."""
        with mock.patch.object(play, "support", return_value=[]):
            self.assertIn("animation 'walk' claims nothing", "\n".join(self.check()[1]))
            self.bear.edit_card("[walk]", '[play]\nwalk = { claims = ["tail"] }\n\n[walk]')
            problems, warnings = self.check()
        self.assertEqual(problems, [])
        self.assertNotIn("claims nothing", "\n".join(warnings))

    def test_no_travel_on_what_a_gait_claims_from_the_card(self):
        self.add("graze", 4.0, GRAZE, 'graze = "Head down"', 'walk = { claims = ["head"] }\n'
                 'graze = { travel = { forward = 1.0, from = 0.5, to = 1.0 } }')
        self.assertOnly("[play] 'graze' has travel, but no gait plays under it")

    def test_play_file_must_be_current(self):
        self.write_play()
        self.bear.edit_card("[walk]", '[play]\nrear = { claims = ["tail"] }\n\n[walk]')
        self.assertOnly("mobs/bear/bear.play.json: differs from what the card, the vocabulary and the model say")


class Claims(unittest.TestCase):
    """What the play data generates: a gait's support, an adder's anchor, the parts that leave rest."""

    def setUp(self):
        self.model = bbmodel.load(BEAR)

    def test_support_is_the_legs_and_what_they_hang_from(self):
        self.assertEqual(play.support(self.model), ["body", "front_leg_left", "front_leg_right", "hind_leg_left",
                                                    "hind_leg_right"])
        self.assertEqual(play.legs(self.model), ["front_leg_right", "front_leg_left", "hind_leg_right",
                                                 "hind_leg_left"])

    def test_anchor_is_the_root_most_part(self):
        self.assertEqual(play.anchor(self.model, ["ear_right", "head"]), "head")
        self.assertEqual(play.anchor(self.model, ["head", "body", "tail"]), "body")
        self.assertEqual(play.anchor(self.model, ["tail", "head"]), "head")      # neither: first in outliner order

    def test_a_channel_at_rest_moves_nothing(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        bear.edit_model(lambda d: clip(d, "graze", 4.0, {"head": GRAZE["head"], "tail": [(0, 0), (4, 0)]}))
        graze = next(a for a in bbmodel.load(bear.folder / "bear.bbmodel").animations if play.short(a) == "graze")
        self.assertEqual(play.moved_parts(graze), ["head"])


class Adding(unittest.TestCase):
    """A clip with what the game adds to it: the clip it plays over and the ambients, by the claims."""

    @classmethod
    def setUpClass(cls):
        bear = layered_bear()
        cls.addClassCleanup(bear.close)
        cls.model = bbmodel.load(bear.folder / "bear.bbmodel")
        card = tomllib.loads(bear.card())
        names = tomllib.loads((bear.root / "style" / "animations.toml").read_text(encoding="utf-8"))
        cls.clips = play.play_data("bear", card, cls.model, names)["clips"]

    def clip(self, name):
        return next(a for a in self.model.animations if play.short(a) == name)

    def layered(self, clip, time, **layers):
        return play.layered(self.model, self.clips, clip, [time], **layers)[0]

    def test_what_a_clip_plays_over(self):
        self.assertEqual(play.under(self.clips, "graze"), ["walk"])                 # an action: its `with`
        self.assertEqual(play.under(self.clips, "lookout"), [])
        self.assertEqual(play.under(self.clips, "whistle"), ["walk", "lookout"])    # they leave the head free
        self.assertEqual(play.under(self.clips, "breathe"), ["graze"])              # the others claim the body
        self.assertEqual(play.under(self.clips, "walk"), [])
        self.assertEqual(play.under(self.clips, "rear"), [])                        # no loop section to hold
        tail_too = {**self.clips, "whistle": {**self.clips["whistle"], "parts": ["head", "front_leg_left"]}}
        self.assertEqual(play.under(tail_too, "whistle"), [])                       # a gesture needs all its parts
        self.assertEqual(play.ambients(self.clips, "graze"), ["breathe"])
        self.assertEqual(play.ambients(self.clips, "breathe"), [])
        self.assertEqual(play.ambients(self.clips, "idle"), [])                     # all of standing in one clip
        self.assertEqual(play.section(self.clips["graze"]), [1.5, 2.5])
        self.assertIsNone(play.section(self.clips["walk"]))

    def test_alone_is_the_clip_itself(self):
        for name, time in (("walk", 0.4), ("graze", 2.0), ("breathe", 0.5), ("whistle", 0.3)):
            alone, own = self.layered(name, time), geometry.pose_offsets(self.clip(name), time)
            self.assertEqual(sorted(alone), sorted(self.clips[name]["parts"]), name)
            for part, offsets in alone.items():
                np.testing.assert_allclose(np.concatenate(offsets), np.concatenate(own[part]), err_msg=name)

    def test_a_gesture_adds_to_the_held_action(self):
        self.assertEqual(play.heard(self.clips, "whistle", "lookout"), {"whistle": ["head"], "lookout": ["body", "head"]})
        posed = self.layered("whistle", 0.3, over="lookout")
        self.assertAlmostEqual(posed["head"][0][0], 10 - 20 + 0.3 * 10)       # the jerk on the section's head turn
        self.assertAlmostEqual(posed["body"][0][0], 40)
        # The lookout goes round its loop section while the whistle is played again: 2.3 s on it is back at 0.3 s.
        later = self.layered("whistle", 0.3, over="lookout", clock=1.5)
        self.assertAlmostEqual(later["head"][0][0], 10 - 10 - 0.8 * 10)
        again = self.layered("whistle", 0.3, over="lookout", clock=2.0)
        np.testing.assert_allclose(again["head"][0], posed["head"][0])
        self.assertEqual(play.period(self.clips, self.model, "whistle", "lookout"), 2.0)

    def test_claims_quiet_the_others(self):
        walk = geometry.pose_offsets(self.clip("walk"), 0.4)
        self.assertTrue(walk["head"][0].any())                                # the walk nods the head
        heard = play.heard(self.clips, "graze", "walk", standing=True)
        self.assertNotIn("head", heard["walk"])                               # the graze claims it
        self.assertEqual(heard["breathe"], [])                                # the walk claims its anchor, the body
        posed = self.layered("graze", 2.0, over="walk", standing=True, clock=0.4)
        np.testing.assert_allclose(posed["head"][0], [30, 0, 0])
        np.testing.assert_allclose(posed["body"][0], walk["body"][0])         # 2.4 s is two rounds of the walk
        np.testing.assert_allclose(posed["body"][2], [1, 1, 1])
        self.assertEqual(play.period(self.clips, self.model, "graze", "walk", True), 1.2)
        # Standing, the breath is heard on the body and quiet on the head the graze claims.
        self.assertEqual(play.heard(self.clips, "graze", standing=True), {"graze": ["head"], "breathe": ["body"]})
        standing = self.layered("graze", 1.0, standing=True)
        np.testing.assert_allclose(standing["body"][2], [1.04, 1, 1])
        np.testing.assert_allclose(standing["head"][2], [1, 1, 1])
        self.assertIsNone(play.period(self.clips, self.model, "lookout", standing=True))     # nothing else is heard

    def test_scale_adds_as_its_difference_from_one(self):
        posed = self.layered("whistle", 0.3, standing=True, clock=0.7)        # breathe at 1 s: head 0.96
        np.testing.assert_allclose(posed["head"][0], [10, 0, 0])
        np.testing.assert_allclose(posed["head"][2], [0.96, 1, 1])
        np.testing.assert_allclose(posed["body"][2], [1.04, 1, 1])

    def test_only_what_the_play_data_allows(self):
        for clip, over in (("whistle", "graze"), ("breathe", "walk"), ("lookout", "walk"), ("whistle", "rear"),
                           ("walk", "graze"), ("graze", "fly")):
            with self.assertRaises(ValueError, msg=f"{clip} over {over}"):
                play.heard(self.clips, clip, over)
        with self.assertRaisesRegex(ValueError, "'whistle' does not play over 'graze': it plays over walk, lookout"):
            play.layered(self.model, self.clips, "whistle", [0.0], over="graze")
        with self.assertRaises(KeyError):
            play.heard(self.clips, "fly")


class Seam(unittest.TestCase):
    def test_jump_and_kink(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        bear.edit_model(lambda d: clip(d, "graze", 4.0, {"head": [(0, 0), (1, 30), (2, 20), (3, 30), (4, 0)]}))
        graze = next(a for a in bbmodel.load(bear.folder / "bear.bbmodel").animations if play.short(a) == "graze")
        closed = play.seam(graze, 1.0, 3.0)                       # 30 at both ends; arriving at +10/s, leaving at -10/s
        self.assertAlmostEqual(closed["jump"].get("rotation", (0, ""))[0], 0, places=6)
        self.assertAlmostEqual(closed["kink"]["rotation"][0], 20, places=4)
        self.assertEqual(closed["kink"]["rotation"][1], "head")
        self.assertAlmostEqual(play.seam(graze, 1.5, 2.5)["jump"].get("rotation", (0, ""))[0], 0, places=6)   # 25 and 25
        self.assertAlmostEqual(play.seam(graze, 1.0, 2.0)["jump"]["rotation"][0], 10, places=6)
        self.assertIn("  split: way in 0 to 1 s (1 s); hold 1 to 3 s (2 s); way out 3 to 4 s (1 s)",
                      play.seam_lines(graze, 1.0, 3.0))


class Vocabulary(unittest.TestCase):
    """style/animations.toml: every name sorted into a layer."""

    def setUp(self):
        self.names = tomllib.loads((ROOT / "style" / "animations.toml").read_text(encoding="utf-8"))

    def test_play_kinds(self):
        for name, entry in self.names.items():
            self.assertIn(entry.get("play"), play.LOOP_MODE, name)
            self.assertNotIn("loop", entry, f"{name}: the loop mode follows from play")
            if entry.get("by_distance"):
                self.assertEqual(entry.get("play"), "gait", name)
        self.assertEqual([n for n, e in self.names.items() if "play" not in e], [])
        self.assertEqual(self.names["charge"]["play"], "gait")
        self.assertEqual(self.names["whistle"]["play"], "gesture")
        self.assertEqual((self.names["browse"]["kind"], self.names["browse"]["play"]), ("core", "action"))
        self.assertNotIn("browse", self.names["graze"]["replaces"])

    def test_from_and_to_name_loops(self):
        for name, entry in self.names.items():
            for key in ("from", "to"):
                if key in entry:
                    self.assertEqual(entry["play"], "action", name)
                    self.assertIn(self.names[entry[key]]["play"], ("base", "gait"), f"{name}.{key}")

    def test_sleep_is_one_action(self):
        self.assertEqual(self.names["sleep"]["play"], "action")
        for old in ("fall_asleep", "wake_up"):
            self.assertNotIn(old, self.names)
            self.assertIn(old, self.names["sleep"]["replaces"])

    def test_one_side_of_a_gesture(self):
        self.assertEqual(play.vocabulary_name("ear_flick_left", self.names), "ear_flick")
        self.assertEqual(play.vocabulary_name("front_leg_left", self.names), "front_leg_left")
        self.assertEqual(play.vocabulary_name("land", self.names), "land")


if __name__ == "__main__":
    unittest.main()
