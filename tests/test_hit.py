"""The card's hit parts ([hit], docs/mobs/hitboxes.md): the rules the tool checks, and how they reach the play
data and the generated Java."""
import tomllib
import unittest

from helpers import BearCopy

import bb2java
from brutalvanilla import bbmodel, check, play

BISON = {"length": 2.6, "height": 1.8, "width": 1.0}
ORCA = {"length": 6.5, "height": 1.4, "width": 1.25}
HEAD = {"along": 0.95, "bottom": 0.8, "top": 1.5, "width": 0.9, "length": 0.9}
RUMP = {"along": -0.7, "bottom": 0.7, "top": 1.45, "width": 0.9, "length": 0.6}


def problems(hit, size=BISON):
    """What check_hit says about a card of `size` with `hit`, and the hit parts it leaves on the card."""
    card = {"size": dict(size)} if hit is None else {"size": dict(size), "hit": hit}
    found = []
    play.check_hit(lambda what, fix: found.append(what), card)
    return found, card.get("hit")


def part(**changes):
    return {**HEAD, **changes}


class Rules(unittest.TestCase):
    def test_bison_passes(self):
        self.assertEqual(problems({"head": dict(HEAD), "rump": dict(RUMP)}), ([], {"head": HEAD, "rump": RUMP}))

    def test_no_table_is_no_parts(self):
        card = {"size": dict(BISON)}
        play.check_hit(lambda what, fix: self.fail(what), card)
        self.assertNotIn("hit", card)

    def test_at_most_two_parts(self):
        found, left = problems({"head": part(), "rump": dict(RUMP), "neck": part(along=0.7)})
        self.assertEqual(found, ["[hit] has 3 parts, at most 2"])
        self.assertIsNone(left)

    def test_not_a_table(self):
        self.assertEqual(problems([HEAD])[0], ["[hit] is not a table"])

    def test_shape(self):
        found, left = problems({"head": {"along": 1}, "rump": part(top="high")})
        self.assertEqual(len(found), 2)
        self.assertTrue(all("is {" in line for line in found), found)
        self.assertEqual(left, {})

    def test_top_above_bottom_above_ground(self):
        self.assertEqual(problems({"head": part(bottom=1.5, top=0.8)})[0], ["[hit] 'head' runs from 1.5 to 0.8"])
        self.assertEqual(problems({"head": part(bottom=-0.1)})[0], ["[hit] 'head' runs from -0.1 to 1.5"])

    def test_least_size(self):
        self.assertIn("0.4 wide", problems({"head": part(width=0.4)})[0][0])
        self.assertIn("0.4 high", problems({"head": part(bottom=1.1)})[0][0])

    def test_head_can_rise_above_the_back_within_reach(self):
        self.assertEqual(problems({"head": part(bottom=1.6, top=2.1)})[0], [])
        self.assertIn("more than the", problems({"head": part(top=4.8)})[0][0])

    def test_within_the_card_length_and_width(self):
        self.assertIn("past the card's size", problems({"head": part(along=1.3, length=0.8)})[0][0])
        self.assertEqual(problems({"head": part(along=1.25, length=0.8)})[0], [])  # 0.35 past the end
        self.assertIn("past the card's size", problems({"head": part(along=0.6, length=0.5, width=1.8)})[0][0])
        self.assertEqual(problems({"head": part(along=0.6, length=0.5, width=1.7)})[0], [])  # 0.35 past each side

    def test_inside_the_collision_box_is_useless(self):
        found = problems({"head": part(along=0.2, length=0.5)})[0]
        self.assertEqual(found, ["[hit] 'head' lies inside the collision box, where it adds nothing"])

    def test_reach_past_the_collision_box(self):
        # 3.2 + 0.4 - 0.625 = 2.975: within the card's length plus the margin, but past what the pick finds.
        found = problems({"head": part(along=3.2, length=0.8, width=0.8, top=1.4)}, ORCA)[0]
        self.assertEqual(len(found), 1)
        self.assertIn("reaches 2.975 past the collision box, more than the 2.9", found[0])

    def test_reach_counts_the_longer_of_width_and_length(self):
        # Turned a quarter, the width lies along the facing: 2.6 + 1.9 / 2 - 0.625 = 2.925.
        found = problems({"head": part(along=2.6, length=0.6, width=1.9, top=1.4)}, ORCA)[0]
        self.assertIn("past the collision box", found[0])

    def test_derived_parts_are_checked(self):
        # Without [hit] the game derives a part at each end, from the end back to the box: the orca's reach 2.625.
        self.assertEqual(problems(None, ORCA), ([], None))
        found = problems(None, {"length": 8.0, "height": 2.0, "width": 1.0})[0]
        self.assertEqual(found, [f"the derived '{end}' part reaches 3.5 past the collision box, more than the 2.9 "
                                 "the game can find" for end in ("head", "rump")])

    def test_derived_parts_reach_from_the_end_to_the_box(self):
        self.assertEqual(play.derived_parts(ORCA)["head"], {"along": 1.9375, "bottom": 0.0, "top": 1.4,
                                                            "width": 1.25, "length": 2.625})
        # An overhang shorter than the box's side: a copy of the box, the overhang away.
        self.assertEqual(play.derived_parts({"length": 2.0, "height": 1.4, "width": 0.7})["rump"],
                         {"along": -0.65, "bottom": 0.0, "top": 1.4, "width": 0.7, "length": 0.7})
        self.assertEqual(play.derived_parts({"length": 1.6, "height": 1.0, "width": 0.7}), {})

    def test_small_mob_uses_the_least_box(self):
        # A thin fish 0.25 wide: its box is 0.5, so a 0.5-wide part is not past its width.
        size = {"length": 1.75, "height": 0.3, "width": 0.25}
        tail = {"along": -0.6, "bottom": 0.0, "top": 0.5, "width": 0.5, "length": 0.5}
        self.assertEqual(problems({"tail": tail}, size)[0], [])


class HeadDown(unittest.TestCase):
    """[play] hit: a part's place while an action holds, the card's part with the keys given changed."""

    def held(self, spec, hit=None):
        card = {"size": dict(BISON), "hit": hit if hit is not None else {"head": dict(HEAD)},
                "play": {"graze": {"loop": [1.0, 2.0], **spec}}}
        found = []
        play.check_hit(lambda what, fix: found.append(what), card)
        return found, card["play"]["graze"].get("hit")

    def test_grazing_head_passes(self):
        self.assertEqual(self.held({"hit": {"head": {"bottom": 0.05, "top": 1.0}}}),
                         ([], {"head": {"bottom": 0.05, "top": 1.0}}))

    def test_unknown_key_is_refused(self):
        card = {"play": {"graze": {"hit": {"head": {"high": 1.0}}}}}
        found = []
        play.check_table(lambda what, fix: found.append(what), card)
        self.assertEqual(found, ["[play] 'graze' hit is {'head': {'high': 1.0}}"])

    def test_names_a_part_of_hit(self):
        self.assertEqual(self.held({"hit": {"neck": {"top": 1.0}}}),
                         (["[play] 'graze' hit names 'neck', which is not a part of [hit]"], None))
        self.assertEqual(self.held({"hit": {"head": {"top": 1.0}}}, hit={})[0],
                         ["[play] 'graze' hit names 'head', which is not a part of [hit]"])

    def test_needs_a_loop(self):
        card = {"size": dict(BISON), "hit": {"head": dict(HEAD)}, "play": {"attack": {"hit": {"head": {"top": 1}}}}}
        found = []
        play.check_hit(lambda what, fix: found.append(what), card)
        self.assertEqual(found, ["[play] 'attack' has hit, but no loop section"])
        self.assertNotIn("hit", card["play"]["attack"])

    def test_merged_part_keeps_the_rules(self):
        self.assertIn("0.3 high", self.held({"hit": {"head": {"bottom": 0.7, "top": 1.0}}})[0][0])
        # Lying at 1.2, the part's top must stay within the lowered box.
        self.assertIn("above the collision box (1.2)", self.held({"height": 1.2, "hit": {"head": {"top": 1.3}}})[0][0])

    def test_play_data_carries_the_whole_part(self):
        bear = BearCopy()
        self.addCleanup(bear.close)
        bear.edit_card("[approved]", "[hit]\nhead = { along = 0.7, bottom = 0.6, top = 1.4, width = 0.8, "
                       "length = 0.7 }\n\n[approved]")
        card = tomllib.loads(bear.card())
        vocabulary = tomllib.loads((bear.root / check.VOCABULARY).read_text(encoding="utf-8"))
        model = bbmodel.load(bear.folder / "bear.bbmodel")
        card["play"] = {"rear": {"loop": [0.5, 1.0], "hit": {"head": {"bottom": 0.1, "top": 0.9}}}}
        play.check_hit(lambda what, fix: self.fail(what), card)
        data = play.play_data("bear", card, model, vocabulary)
        self.assertEqual(data["clips"]["rear"]["hit"], {"head": {"along": 0.7, "bottom": 0.1, "top": 0.9,
                                                                 "width": 0.8, "length": 0.7}})


class OnTheCard(unittest.TestCase):
    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)

    def hit(self, lines):
        self.bear.edit_card("[approved]", f"[hit]\n{lines}\n\n[approved]")

    def test_check_reports_the_card(self):
        self.hit("head = { along = 0.2, bottom = 0.5, top = 1.2, width = 0.5, length = 0.5 }")
        found = check.check_mob(self.bear.root, "bear", [])
        self.assertEqual(len(found), 1, found)
        self.assertIn("mobs/bear/mob.toml: [hit] 'head' lies inside the collision box", found[0])

    def test_play_data_carries_the_parts(self):
        self.hit("head = { along = 0.7, bottom = 0.6, top = 1.4, width = 0.8, length = 0.7 }")
        card = tomllib.loads(self.bear.card())
        vocabulary = tomllib.loads((self.bear.root / check.VOCABULARY).read_text(encoding="utf-8"))
        play.check_hit(lambda what, fix: self.fail(what), card)
        data = play.play_data("bear", card, bbmodel.load(self.bear.folder / "bear.bbmodel"), vocabulary)
        self.assertEqual(data["hit"], {"head": {"along": 0.7, "bottom": 0.6, "top": 1.4, "width": 0.8,
                                                "length": 0.7}})
        self.assertEqual(data["format"], play.FILE_FORMAT)

    def test_no_table_no_key(self):
        card = tomllib.loads(self.bear.card())
        vocabulary = tomllib.loads((self.bear.root / check.VOCABULARY).read_text(encoding="utf-8"))
        data = play.play_data("bear", card, bbmodel.load(self.bear.folder / "bear.bbmodel"), vocabulary)
        self.assertNotIn("hit", data)


class Generated(unittest.TestCase):
    PLAY = {"id": "bison", "size": BISON, "clips": {}}
    SPEC = {"name": "Bison", "package": "test.gen", "source": "bison.bbmodel"}

    def test_parts_become_the_hit_list(self):
        java = bb2java.emit_play({**self.PLAY, "hit": {"head": HEAD, "rump": RUMP}}, self.SPEC)
        self.assertIn('HIT = List.of(new PlayData.HitPart("head", 0.95F, 0.8F, 1.5F, 0.9F, 0.9F), '
                      'new PlayData.HitPart("rump", -0.7F, 0.7F, 1.45F, 0.9F, 0.6F));', java)

    def test_clip_carries_its_held_parts(self):
        clip = {"play": "action", "length": 4.0, "loops": False, "parts": [], "with": [], "loop": [1.0, 2.0],
                "hit": {"head": {**HEAD, "bottom": 0.05, "top": 1.0}}}
        java = bb2java.emit_play({**self.PLAY, "hit": {"head": HEAD}, "clips": {"graze": clip}}, self.SPEC)
        self.assertIn('Float.NaN,\n            List.of(new PlayData.HitPart("head", 0.95F, 0.05F, 1.0F, 0.9F, 0.9F)));',
                      java)

    def test_no_parts_is_an_empty_list(self):
        self.assertIn("HIT = List.of();", bb2java.emit_play(self.PLAY, self.SPEC))

    def test_play_file_parts_are_checked(self):
        bb2java._check_hit("x", {"head": HEAD, "rump": RUMP})
        for bad in ({"a": HEAD, "b": HEAD, "c": HEAD}, {"head": {**HEAD, "top": 0.5}}, {"head": {"along": 1}}, []):
            with self.assertRaises(bb2java.ConversionError):
                bb2java._check_hit("x", bad)


if __name__ == "__main__":
    unittest.main()
