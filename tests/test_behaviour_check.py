"""The behaviour plan checker: the exemplar plans pass, broken plans are caught."""
import shutil
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from collections import Counter

from helpers import ROOT

import behaviour_check as bc
import ci_behaviour


def copy_with_plan(mob, plan_text):
    """A throwaway root with style/ and one mob whose behaviour.toml is plan_text."""
    root = Path(tempfile.mkdtemp())
    shutil.copytree(ROOT / "style", root / "style")
    folder = root / "mobs" / mob
    folder.mkdir(parents=True)
    for name in ("mob.toml", f"{mob}.play.json"):
        shutil.copy(ROOT / "mobs" / mob / name, folder / name)
    (folder / "behaviour.toml").write_text(plan_text, encoding="utf-8")
    return root


def errors(problems):
    return [(key, text) for level, _, key, text in problems if level == "error"]


class ExemplarPlans(unittest.TestCase):
    def test_gait_selection(self):
        card = bc.Card(ROOT / "mobs/bison")
        targets = bc.load_toml(ROOT / "mobs/bison/behaviour.toml")["profile"]["moves"]["ground"]
        for gait, speed in targets.items():
            self.assertEqual(card.gait_for(targets, speed), gait)
        self.assertEqual(card.gait_for(targets, 100), "run")
        self.assertEqual(card.gait_for({"walk": 1}, 100), "walk")

    def test_exemplars_have_no_errors(self):
        self.assertEqual(errors(bc.check(ROOT, [])), [])

    def test_web_signals_and_wishes_run(self):
        self.assertIn("| Prey row (kg) |", bc.web(ROOT))
        self.assertIn("| Sender, signal (from) |", bc.signals(ROOT))
        self.assertIn("## ", bc.wishes(ROOT))


class OtherPlans(unittest.TestCase):
    def check(self, mob, old, new):
        plan = (ROOT / "mobs" / mob / "behaviour.toml").read_text(encoding="utf-8").split("[[answer]]")[0]
        self.assertIn(old, plan)
        root = copy_with_plan(mob, plan.replace(old, new))
        self.addCleanup(shutil.rmtree, root)
        return [k for k, _ in errors(bc.check(root, [mob]))]

    def test_dive(self):
        self.assertIn("profile.dive", self.check("platypus", "dive = 35", "dive = -1"))
        self.assertIn("profile.dive", self.check("bison", "[profile.moves", "dive = 35\n\n[profile.moves"))

    def test_young_that_only_swim(self):
        zones, field = 'stay_in = ["shallows", "water"]', "profile.young.stay_in"
        self.assertEqual(self.check("common_frog", zones, 'stay_in = ["water"]'), [])
        for old, new in ((zones, 'stay_in = ["ground"]'), (zones, "stay_in = []"),
                         ('care = "none"', 'care = "follow"\nfollows = "main"')):
            with self.subTest(new=new):
                self.assertIn(field, self.check("common_frog", old, new))

    def test_wings(self):
        self.assertIn("profile.wings.span", self.check("heron", "span = ", "span = -"))
        self.assertIn("profile.wings.style", self.check("heron", 'style = "flapper"', 'style = "hoverer"'))
        self.assertIn("profile.wings.burst", self.check("heron", "burst = ", "burst = -"))
        self.assertIn("profile.wings", self.check("bison", "[profile.moves", "[profile.wings]\nspan = 1.0\n\n[profile.moves"))

    def test_endurance(self):
        def own(figures, mob="bison"):
            return self.check(mob, "[profile.moves", f"[profile.endurance]\n{figures}\n\n[profile.moves")
        self.assertEqual(own("burst = 20\nstamina = 0.8"), [])
        self.assertIn("profile.endurance.stamina", own("stamina = 1.0"))
        self.assertIn("profile.endurance.wind", own("wind = 1.0"))
        self.assertIn("profile.endurance", own("burst = 20", "heron"))

    def test_strike_slot(self):
        found = self.check("northern_pike", 'strike = { action = "attack", gait = "swim" }\nstrike_within',
                           'strike = { gait = "swim" }\nstrike_within')
        self.assertIn("behaviours.hunt.strike", found)

    def test_a_blow_lands_at_its_mark(self):
        rears = 'strike = { action = "rear" }\nbehind = true'
        self.assertEqual(self.check("horse", rears, rears), [])
        self.assertIn("behaviours.buck.strike.action", self.check("horse", rears, 'strike = { action = "graze" }'))
        self.assertIn("behaviours.buck.strike.action", self.check("horse", rears, rears + "\nharmless = true"))
        self.assertIn("behaviours.spray.strike.action", self.check("striped_skunk", "harmless = true", "harmless = false"))

    def test_males_apart_only_in_a_group(self):
        self.assertEqual(self.check("red_deer", 'males = "apart"', 'males = "apart"'), [])
        self.assertIn("profile.social.males", self.check("red_deer", 'males = "apart"', 'males = "away"'))
        self.assertIn("profile.social.males", self.check("tiger", 'form = "alone"', 'form = "alone", males = "apart"'))

    def test_flee_then_needs_into(self):
        self.assertEqual(self.check("capybara", 'then = { gait = "swim" }', 'then = { gait = "swim" }'), [])
        found = self.check("cattle", "[behaviours.flee]", '[behaviours.flee]\nthen = { gait = "walk" }')
        self.assertIn("behaviours.flee.into", found)

    def test_player_in_never(self):
        self.assertEqual(self.check("great_white_shark", '{ mob = "player" }', '{ mob = "player" }'), [])
        self.assertIn("diet[0].never", self.check("great_white_shark", '{ mob = "player" }', '{ mob = "nobody" }'))

    def test_owner(self):
        self.assertIn("owner.tame.by", self.check("horse", 'tame = { by = "ride" }', 'tame = { by = "whistle" }'))
        self.assertIn("owner.refuse", self.check("horse", 'tame = { by = "ride" }', 'tame = { by = "feed", items = ["minecraft:apple"] }'))
        self.assertIn("owner.ride.jump.action", self.check("horse", '{ action = "leap" }', '{ action = "fly" }'))
        self.assertIn("owner.breed.items", self.check("cattle", 'items = ["minecraft:wheat"]', 'items = ["wheat"]'))
        self.assertIn("owner.commands", self.check("grey_wolf", 'tame = { by = "feed", items = ["minecraft:bone"], chance = 0.33 }\n', ""))
        self.assertIn("owner.carry", self.check("donkey", "ride = { saddle = true }\n", ""))

    def test_water_only_hunter_in_the_shallows(self):
        found = self.check("orca", 'where = ["water", "deep"]', 'where = ["water", "deep", "shallows"]')
        self.assertIn("diet[0].where", found)


class Web(unittest.TestCase):
    def setUp(self):
        self.vocab = bc.Vocab(ROOT)
        _, rows, self.archetypes = bc.web_rows(ROOT, self.vocab)
        self.rows = {r.name: r for r in rows}

    def take(self, hunter, prey):
        return bc.take(self.rows[hunter], self.rows[prey], self.vocab, self.archetypes)

    def test_crocodile_lunges_at_the_edge(self):
        self.assertEqual(self.take("crocodile", "red_deer.female")[1], ["shallows"])

    def test_shark_leaves_the_player_alone(self):
        self.assertIsNone(self.take("great_white_shark", "player"))

    def test_bold_armed_receiver_answers(self):
        skunk, bear, rabbit = self.rows["striped_skunk"], self.rows["bear"], self.rows["european_rabbit"]
        self.assertTrue(bc.weighed("give_way_or_answer", skunk, bear).startswith("answers"))
        self.assertTrue(bc.weighed("give_way_or_answer", rabbit, bear).startswith("gives way"))

    def test_noise_relations_are_against_the_sender(self):
        # owner on #383: for noise, predator/prey relations are evaluated against the sender
        plans, rows, archetypes = bc.web_rows(ROOT, self.vocab)
        by = {}
        for row in rows:
            by.setdefault(row.species, []).append(row)
        wolf_noise = bc.relations("noise", "grey_wolf", by["grey_wolf"], "red_deer", None, by, plans, self.vocab, archetypes)
        self.assertIn("it_can_take_me", wolf_noise)
        self.assertEqual(bc.reaction_to("noise", wolf_noise, plans["red_deer"], self.vocab), ("alert", "it_can_take_me"))
        marmot_noise = bc.relations("noise", "alpine_marmot", by["alpine_marmot"], "grey_wolf", None, by, plans, self.vocab, archetypes)
        self.assertEqual(marmot_noise, ["i_can_take_it", "other"])

    def test_an_ignored_alarm_triggers_nothing(self):
        # owner on #383: an ignored alarm does not satisfy a behaviour's signal trigger, so the report leaves it out
        plans = bc.web_rows(ROOT, self.vocab)[0]
        self.assertEqual(bc.reaction_to("alarm", ["other"], plans["red_deer"], self.vocab), ("ignore", "other"))
        self.assertNotIn("ignore", bc.signals(ROOT))

    def test_distress_per_row_and_sender_skipped(self):
        report = bc.signals(ROOT)
        self.assertIn("| bison.young distress", report)
        self.assertIn("| bison (others) |", report)


class PlanChanges(unittest.TestCase):
    def test_removed_plan_and_new_warning(self):
        base = copy_with_plan("red_deer", "")
        self.addCleanup(shutil.rmtree, base)
        root = copy_with_plan("red_deer", "")
        self.addCleanup(shutil.rmtree, root)
        (root / "mobs/red_deer/behaviour.toml").unlink()
        (root / "mobs/new_mob").mkdir()
        (root / "mobs/new_mob/mob.toml").touch()
        before = Counter(["known", "resolved"])
        after = Counter(["known", "new"])
        with patch.object(ci_behaviour, "warnings", side_effect=[after, before]):
            self.assertEqual(list(ci_behaviour.regressions(base, root)),
                             ["error: mobs/red_deer lost its behaviour.toml", "new"])


class BrokenPlans(unittest.TestCase):
    def setUp(self):
        self.plan = (ROOT / "mobs" / "red_deer" / "behaviour.toml").read_text(encoding="utf-8")
        self.plan = self.plan.split("[[answer]]")[0]    # its wish lives in another plan

    def check(self, text):
        root = copy_with_plan("red_deer", text)
        self.addCleanup(shutil.rmtree, root)
        return errors(bc.check(root, ["red_deer"]))

    def test_copy_passes(self):
        self.assertEqual(self.check(self.plan), [])

    def test_unknown_action_is_caught(self):
        found = self.check(self.plan.replace('watch = { action = "alert" }', 'watch = { action = "stare" }'))
        self.assertIn("behaviours.alert.watch.action", [k for k, _ in found])

    def test_gait_not_allowed_with_action(self):
        found = self.check(self.plan.replace('call = { action = "roar", gait = "walk" }', 'call = { action = "alert", gait = "walk" }'))
        self.assertIn("behaviours.roar.call.gait", [k for k, _ in found])

    def test_unknown_condition_is_caught(self):
        found = self.check(self.plan.replace("{ urge_above = 0.5 }", "{ randy = 0.5 }"))
        self.assertIn("behaviours.roar.starts.all[2].randy", [k for k, _ in found])

    def test_missing_form_is_caught(self):
        start = self.plan.index("[profile.forms.old]")
        found = self.check(self.plan[:start] + self.plan[self.plan.index("[profile.young]"):])
        self.assertIn("profile.forms.old", [k for k, _ in found])

    def test_young_care(self):
        follow = 'follows = "female"'
        self.assertIn(follow, self.plan)
        cases = {
            "": [],
            'care = "follow"\n': [],
            'care = "carried"\n': [],
            'care = "fostered"\n': ["profile.young.care"],
        }
        for care, keys in cases.items():
            with self.subTest(care=care):
                self.assertEqual([k for k, _ in self.check(self.plan.replace(follow, care + follow))], keys)
        alone = self.plan.replace(follow, 'care = "none"')
        self.assertEqual(self.check(alone), [])
        self.assertIn("profile.young.follows", [k for k, _ in self.check(self.plan.replace(follow, 'care = "none"\n' + follow))])
        self.assertIn("profile.young.follows", [k for k, _ in self.check(self.plan.replace(follow, 'care = "carried"'))])
        self.assertIn("profile.young.follows", [k for k, _ in self.check(self.plan.replace(follow, 'follows = "player"'))])

    def test_with_young_needs_cared_young(self):
        plan = self.plan.replace('follows = "female"', 'care = "none"').replace(
            "{ urge_above = 0.5 }", "{ with_young = true }")
        self.assertTrue(any(k.endswith(".with_young") for k, _ in self.check(plan)))

    def test_rest_says_hold(self):
        self.assertEqual(self.check(self.plan.replace('[behaviours.sleep]', '[behaviours.sleep]\nhold = [30, 120]')), [])
        found = self.check(self.plan.replace('[behaviours.sleep]', '[behaviours.sleep]\ntime = [30, 120]'))
        self.assertIn("behaviours.sleep.time", [k for k, _ in found])

    def test_young_as_a_form_is_caught(self):
        found = self.check(self.plan.replace("[profile.young]", "[profile.forms.young]\n\n[profile.young]"))
        self.assertIn("profile.forms.young", [k for k, _ in found])

    def test_dropping_a_behaviour_removes_its_required_slot(self):
        start = self.plan.index("[behaviours.sleep]")
        end = self.plan.index("[behaviours.roar]")
        text = self.plan[:start] + self.plan[end:]
        self.assertIn("behaviours.sleep.lie", [k for k, _ in self.check(text)])
        text = text.replace('archetype = "herd_grazer"', 'archetype = "herd_grazer"\nbehaviours.sleep = false')
        self.assertEqual(self.check(text), [])

    def test_archetype_slot_left_empty_is_caught(self):
        start = self.plan.index("[behaviours.graze]")
        end = self.plan.index("[behaviours.follow_herd]")
        found = self.check(self.plan[:start] + self.plan[end:])
        self.assertIn("behaviours.graze.feed", [k for k, _ in found])


    def test_top_gait_off_the_scale_is_caught(self):
        found = self.check(self.plan.replace("run = 8.2", "run = 5.6"))
        self.assertIn("profile.moves.ground.run", [k for k, _ in found])
        self.assertIn("scales to 8.22", dict(found)["profile.moves.ground.run"])

    def test_missing_top_is_caught(self):
        start = self.plan.index("[profile.top]")
        found = self.check(self.plan[:start] + self.plan[self.plan.index("[profile.forms.female]"):])
        self.assertIn("profile.top", [k for k, _ in found])


class SpeedRule(unittest.TestCase):
    def setUp(self):
        self.vocab = bc.Vocab(ROOT)

    def test_reference_is_the_players_sprint(self):
        self.assertAlmostEqual(self.vocab.game_speed(6.5, "ground"), 5.6)

    def test_linear_below_the_reference(self):
        self.assertAlmostEqual(self.vocab.game_speed(3.25, "ground"), 2.8)

    def test_compressed_above_the_reference(self):
        self.assertAlmostEqual(self.vocab.game_speed(26, "ground"), 11.2)

    def test_capped_per_mode(self):
        self.assertEqual(self.vocab.game_speed(70, "fly"), 16)
        self.assertEqual(self.vocab.game_speed(70, "ground"), 12)


class DiveRule(unittest.TestCase):
    def setUp(self):
        self.vocab = bc.Vocab(ROOT)

    def test_a_short_dive_lasts_as_long_as_the_real_one(self):
        self.assertAlmostEqual(self.vocab.game_dive(35), 35)

    def test_a_long_dive_is_compressed(self):
        self.assertAlmostEqual(self.vocab.game_dive(300), 89.55, places=1)
        self.assertLess(self.vocab.game_dive(3600), 300)


class EscapeFlier(unittest.TestCase):
    def setUp(self):
        self.vocab = bc.Vocab(ROOT)
        self.fox = bc.Row("fox", "main", 6, [], {"ground"}, {"ground": 6.0}, ["mammal"], "alone",
                          [{"takes": "animal", "mass": [0.1, 5], "where": ["ground"], "how": "rush"}], 0.5)

    def hen(self, escape):
        return bc.Row("hen", "main", 2, [], {"ground", "air"}, {"ground": 3.4, "fly": 4.3}, ["bird"], "alone",
                      [], 0.2, escape)

    def test_a_flier_escapes_a_runner(self):
        self.assertEqual(bc.take(self.fox, self.hen(set()), self.vocab, {})[1], [])

    def test_an_escape_only_flier_is_caught_one_grade_lower(self):
        how, caught, _, word = bc.take(self.fox, self.hen({"air"}), self.vocab, {})
        self.assertEqual((how, caught, word), ("rush", ["ground"], "low"))


class Merge(unittest.TestCase):
    def test_false_drops_and_other_template_replaces(self):
        vocab = bc.Vocab(ROOT)
        plan = {"archetype": "herd_grazer", "behaviours": {"wander": False, "flee": {"template": "pastime"}}}
        merged = bc.merged_behaviours(plan, vocab)
        self.assertNotIn("wander", merged)
        self.assertEqual(merged["flee"], {"template": "pastime"})
        self.assertEqual(merged["graze"]["template"], "feed")


class CoverageTests(unittest.TestCase):
    def test_what_a_flight_plays_itself_needs_no_behaviour(self):
        warned = {key for _, _, key, _ in bc.check(ROOT, ["chicken", "golden_eagle"])}
        self.assertFalse(warned & {"clip take_off", "clip land", "clip skid"})


class SpeedsTests(unittest.TestCase):
    def test_flying_clips_are_exempt_and_ground_clips_keep_their_factor(self):
        """#253: a wingbeat or glide keeps its own pace; a ground gait still shows its natural speed and factor."""
        rows = {tuple(c.strip() for c in line.split("|")[1:4]): line for line in bc.speeds(ROOT).splitlines()[2:]}
        self.assertTrue(rows[("golden_eagle", "fly", "glide")].endswith("| exempt | - |"))
        self.assertTrue(rows[("chicken", "fly", "fly")].endswith("| exempt | - |"))
        self.assertNotIn("exempt", rows[("bison", "ground", "run")])


if __name__ == "__main__":
    unittest.main()
