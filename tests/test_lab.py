"""tools/lab.py: notes and their seen marker, waiting for feedback, and the scene check and install."""
import contextlib
import io
import json
import re
import tempfile
import threading
import time
import unittest
from pathlib import Path
from unittest import mock

import helpers  # noqa: F401  (puts tools/ on sys.path)
import lab

DEFAULT_SCENES = helpers.ROOT / "game" / "lab" / "src" / "main" / "resources" / "brutalvanilla" / "lab" / "scenes.json"
MOB = {"action": None, "phase": "none", "gait": "stand", "boxHeight": 1.8, "hitParts": True, "playFormat": 1,
       "labVersion": "1"}
ANSWER = {"kind": "answer", "scene": "standing", "question": "box-side", "text": "Does the box fit?",
          "answer": "yes", "note": None, "time": "2026-12-14T10:00:00Z", "player": "Tester", "mob": MOB}
SHIP = dict(ANSWER, kind="ship", question=None, text=None, answer=None)
SCENE = {"id": "a", "title": "A", "what": "x", "questions": [{"id": "q", "text": "Fine?"}]}


def run(*argv) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = lab.main(list(argv))
    return code, out.getvalue()


class LabTest(unittest.TestCase):
    def setUp(self):
        self._dir = tempfile.TemporaryDirectory()
        self.game = Path(self._dir.name)
        self.folder = self.game / lab.FOLDER
        self.folder.mkdir()

    def tearDown(self):
        self._dir.cleanup()

    def append(self, entry: dict) -> None:
        with (self.folder / "feedback.jsonl").open("a", encoding="utf-8") as f:
            f.write(json.dumps(entry) + "\n")

    def test_notes_are_shown_once(self):
        self.append(ANSWER)
        code, out = run("--game", str(self.game), "notes")
        self.assertEqual(code, 0)
        self.assertIn("standing/box-side: YES", out)
        self.assertEqual(run("--game", str(self.game), "notes")[1].strip(), "No new feedback.")
        self.append(SHIP)
        out = run("--game", str(self.game), "notes")[1]
        self.assertIn("SHIPPED", out)
        self.assertNotIn("box-side", out)

    def test_wait_returns_when_a_line_arrives(self):
        writer = threading.Timer(0.3, self.append, [ANSWER])
        writer.start()
        started = time.monotonic()
        code, out = run("--game", str(self.game), "notes", "--wait", "--timeout", "0.5")
        writer.join()
        self.assertEqual(code, 0)
        self.assertTrue(out.startswith("ARRIVED:"), out)
        self.assertLess(time.monotonic() - started, 5)

    def test_wait_says_nothing_yet_after_the_timeout(self):
        self.append(ANSWER)
        run("--game", str(self.game), "notes")
        code, out = run("--game", str(self.game), "notes", "--wait", "--timeout", "0.01")
        self.assertEqual(code, lab.NOTHING_YET)
        self.assertIn("NOTHING YET", out)

    def test_the_labs_own_scenes_pass(self):
        scenes = lab.check_scenes(DEFAULT_SCENES.read_text(encoding="utf-8"), "scenes.json")
        self.assertGreaterEqual(len(scenes), 10)

    def test_broken_scenes_are_refused(self):
        broken = [
            [],
            [dict(SCENE, title="")],
            [dict(SCENE, id="A b")],
            [dict(SCENE, questions=[])],
            [SCENE, SCENE],
            [dict(SCENE, setup=["start fly"])],
            [dict(SCENE, setup=["wait 0"])],
            [dict(SCENE, setup=["wait 2147483648"])],
            [dict(SCENE, setup=["walk Infinity"])],
            [dict(SCENE, setup=["hurry 1e40"])],
            [dict(SCENE, setup=["auto sleep"])],
            [dict(SCENE, setup=["expect sleepy"])],
            [dict(SCENE, setup=["threat 0.5"])],
            [dict(SCENE, setup=["approach 25"])],
            [dict(SCENE, setup=["hit wolf"])],
            [dict(SCENE, setup=["prey 8"])],
            [dict(SCENE, setup=["prey unicorn"])],
            [dict(SCENE, camera="below")],
            [dict(SCENE, colour="red")],
            [dict(SCENE, stage=[{"piece": "pool", "depth": 3}])],
            [dict(SCENE, stage=[{"piece": "roof", "height": 1.25}])],
            [dict(SCENE, stage=[{"piece": "lava"}])],
            [dict(SCENE, stage=[{"piece": "nest"}])],       # a place of style/places.toml without a mark
            [dict(SCENE, stage=[{"piece": "den", "size": 10}])],
        ]
        for scenes in broken:
            with self.subTest(scenes=scenes), self.assertRaises(lab.SceneError):
                lab.check_scenes(json.dumps(scenes), "test")

    def test_scenes_for_another_mob_are_checked_against_its_clips(self):
        lab.check_scenes(json.dumps([dict(SCENE, mob="musk_ox", setup=["start warn", "behaves alert"])]), "test")
        for mob, step in (("musk_ox", "start wallow"), ("unicorn", "stand"), ("musk_ox", "behaves Alert")):
            with self.subTest(mob=mob, step=step), self.assertRaises(lab.SceneError):
                lab.check_scenes(json.dumps([dict(SCENE, mob=mob, setup=[step])]), "test")

    def test_the_labs_own_scenes_install_by_kind_and_mob(self):
        code, out = run("--game", str(self.game), "scenes", "--kind", "behaviour", "--mob", "musk_ox")
        self.assertEqual(code, 0, out)
        installed = json.loads((self.folder / "scenes.json").read_text(encoding="utf-8"))
        self.assertEqual({scene["mob"] for scene in installed}, {"musk_ox"})
        self.assertIn("threat-approaches", [scene["id"] for scene in installed])
        self.assertNotIn("standing", [scene["id"] for scene in installed])

    def test_scenes_awaiting_a_response_the_mob_lacks_are_left_out(self):
        chosen, left_out = lab.own_scenes("behaviour", "cattle")
        self.assertEqual([scene["id"] for scene in chosen], ["routine", "neighbour", "threat-wakes", "flee-near",
                                                             "flee-hit", "flee-asleep", "herd-regroup"])
        # Every plan runs its threat responses now, so the case is made up.
        real = lab.compile_any

        def calm(mob):
            kind, routines, deferred = real(mob)
            return kind, {k: v for k, v in routines.items() if k != "threats"}, deferred

        with mock.patch.object(lab, "compile_any", calm):
            _, left_out = lab.own_scenes("behaviour", "ocelot")
        self.assertIn("threat-wakes: the lab runs no threat response of ocelot", left_out)
        # the donkey watches and runs, the musk ox warns and charges
        chosen, _ = lab.own_scenes("behaviour", "donkey")
        self.assertEqual([scene["id"] for scene in chosen], ["routine", "neighbour", "threat-wakes", "flee-near",
                                                             "flee-hit", "flee-asleep", "herd-regroup"])
        _, left_out = lab.own_scenes("behaviour", "musk_ox")
        self.assertIn("flee-near: the lab runs no flight of musk_ox", left_out)
        # it warns, charges and gives way (#385), and lives alone, so it does not regroup
        chosen, left_out = lab.own_scenes("behaviour", "woolly_rhinoceros")
        self.assertEqual([scene["id"] for scene in chosen], [
            "routine", "neighbour", "threat-approaches", "threat-hits", "threat-retreats", "threat-vanishes",
            "threat-wakes"])      # a wolf is too light for it to flee, and a hit it answers with its horn
        self.assertIn("flee-hit: the lab runs no flight of woolly_rhinoceros from a wolf", left_out)
        self.assertIn("flee-asleep: the lab runs no flight of woolly_rhinoceros from a wolf", left_out)
        self.assertIn("herd-regroup: the lab runs no regrouping of woolly_rhinoceros", left_out)

    def test_the_herdmate_stands_where_the_plan_follows_it(self):
        """Beyond its group_beyond and within its sight, or it counts as alone (white rhinoceros: 15 and 16 blocks)."""
        def herdmate(mob):
            scene = next(s for s in lab.own_scenes("behaviour", mob)[0] if s["id"] == "herd-regroup")
            step = next(s for s in scene["setup"] if s.startswith("herdmate "))
            return float(step.split()[1]), scene["what"]
        self.assertEqual((20, True), (herdmate("cattle")[0], "twenty blocks" in herdmate("cattle")[1]))
        for beyond, sight, blocks in ((15, 16, 15.5), (21, 32, 23), (8, 16, 12)):   # 23: from the pad's edge, 1 inside 12
            follow = f'new Follow("follow_herd", "walk", 0.5F, "trot", {beyond}, 12, {sight})'
            plan = ("Plan", lab.compile_plan(lab.ROOT, "cattle")[0] | {"follow_group": follow}, [])
            with self.subTest(beyond=beyond, sight=sight), mock.patch.object(lab, "compile_any", return_value=plan):
                at, what = herdmate("cattle")
                self.assertEqual(blocks, at)
                self.assertIn(f"{blocks:g} blocks", what)

    def test_the_scene_waits_for_the_plans_own_follow(self):
        """The chicken's follow_group is named follow_flock, so waiting for follow_herd would never end (#469)."""
        def waits(mob):
            scene = next(s for s in lab.own_scenes("behaviour", mob)[0] if s["id"] == "herd-regroup")
            return [s for s in scene["setup"] if s.startswith("behaves ")]
        self.assertEqual(["behaves follow_flock"], waits("chicken"))
        scene = next(s for s in lab.own_scenes("behaviour", "chicken")[0] if s["id"] == "herd-regroup")
        self.assertIn("herdmate 16", scene["setup"])   # at 20 the pad's edge stops it 8.5 away, outside its 8
        self.assertEqual(["behaves follow_herd"], waits("cattle"))

    def test_a_hungry_animal_has_its_food_on_every_stage(self):
        """Without its rest place, which would lie under its feet and may be in a zone without the food."""
        grazer = {"source": "grass", "feed": {"action": "graze"}}
        rest = {"at": "cover", "starts": {"tired_above": 0.5}, "lie": {"action": "sleep"}}
        for source, stage in (("roots", [{"piece": "roots", "size": 9}]), ("grass", None)):
            with self.subTest(source=source), \
                    mock.patch.object(lab, "basics", return_value=(dict(grazer, source=source), rest)):
                chosen, _ = lab.own_scenes("behaviour", "musk_ox")
                stages = {scene["id"]: scene.get("stage") for scene in chosen}
                self.assertEqual(stage, stages["neighbour"])
                self.assertEqual([{"piece": "cover", "size": 3}], stages["threat-wakes"])    # asleep, it never feeds
                self.assertIn({"piece": "cover", "size": 3, "distance": 7}, stages["routine"])

    def test_a_sleeper_a_wolf_wakes_lies_at_its_place_and_hour(self):
        for mob, tired, stage in (("donkey", "auto night", None), ("red_deer", "auto tired", None),
                                  ("alpine_ibex", "auto night", [{"piece": "ledge", "size": 3}]),
                                  ("sand_cat", "auto tired", [{"piece": "burrow", "size": 3}])):
            with self.subTest(mob=mob):
                scenes = {s["id"]: s for s in lab.own_scenes("behaviour", mob)[0]}
                for scene in ("threat-wakes", "flee-asleep"):
                    self.assertEqual([tired, "expect sleep"], scenes[scene]["setup"][:2])
                    self.assertEqual(stage, scenes[scene].get("stage"))

    def test_the_wolf_scenes_go_by_the_compiled_plan(self):
        """Its own name for the flight, a wait out of a refuge's stay, and nothing for one only a hit wakes."""
        def flee(mob):
            return next(s["setup"] for s in lab.own_scenes("behaviour", mob)[0] if s["id"] == "flee-asleep")
        self.assertIn("behaves back_to_water", flee("common_hippopotamus"))
        self.assertIn("behaves panic", flee("cattle"))      # of its two, the one a wolf 2 blocks off starts
        ibex = flee("alpine_ibex")
        self.assertEqual(["remove", *["wait 500"] * 4, "expect calm"], ibex[ibex.index("remove"):])
        _, left_out = lab.own_scenes("behaviour", "alpine_marmot")
        # The ostrich warns a wolf that near instead of running: the more specific reason wins.
        _, left_out_ostrich = lab.own_scenes("behaviour", "common_ostrich")
        self.assertIn("flee-asleep: the lab runs no flight of common_ostrich from a wolf", left_out_ostrich)
        self.assertIn("threat-wakes: only a hit wakes alpine_marmot", left_out)
        self.assertIn("flee-asleep: only a hit wakes alpine_marmot", left_out)

    def test_a_flight_from_a_wolf_goes_by_the_plans_distances_and_hits(self):
        def scene(mob, name):
            return next(s for s in lab.own_scenes("behaviour", mob)[0] if s["id"] == name)
        # The donkey runs from 3 blocks and 12 far: it watches a wolf 12 off, before and after.
        donkey = scene("donkey", "flee-near")["setup"]
        self.assertEqual(["threat 12", "behaves alert", "wait 40", "threat 2", "behaves flee", "behaves alert"], donkey[2:8])
        # These run from 12 or 20 blocks on, so the wolf they only watch is farther off; and as they may run past what
        # they watch, the scene waits out their longest flight instead.
        for mob, far in (("horse", "18"), ("red_deer", "18"), ("saiga_antelope", "24")):
            with self.subTest(mob=mob):
                near = scene(mob, "flee-near")
                self.assertEqual([f"threat {far}", "behaves alert", "wait 40", "threat 2", "behaves"],
                                 [*near["setup"][2:6], near["setup"][6].split()[0]])
                self.assertEqual("wait 400", near["setup"][7])
                self.assertIn(f"watches a wolf {far} blocks ahead", near["what"])
        self.assertEqual(["behaves panic", "behaves alert"], scene("cattle", "flee-hit")["setup"][4:6])
        self.assertEqual(["behaves bolt", "wait 240"], scene("addax", "flee-hit")["setup"][4:6])
        self.assertEqual(["behaves flee", "wait 400"], scene("capybara", "flee-hit")["setup"][4:6])
        self.assertEqual("behaves flee", scene("wild_boar", "flee-hit")["setup"][4])    # once it has struck back
        # It stays only in a refuge the stage has: the capybara would graze its fill while the scene waits for none.
        self.assertEqual(["remove", "expect calm", "expect graze"], scene("capybara", "flee-near")["setup"][-3:])

    def test_one_that_does_not_graze_flees_rested_and_fed(self):
        def scenes(mob):
            return {s["id"]: s for s in lab.own_scenes("behaviour", mob)[0]}
        badger = scenes("badger")
        self.assertEqual("auto morning", badger["flee-near"]["setup"][0])
        self.assertEqual(["auto morning", "threat 5", "hit"], badger["flee-hit"]["setup"][:3])
        hippo = scenes("common_hippopotamus")
        for mob, own in (("badger", badger), ("common_hippopotamus", hippo), ("red_squirrel", scenes("red_squirrel"))):
            with self.subTest(mob=mob):
                for name in ("flee-near", "flee-hit"):
                    scene = own[name]
                    self.assertEqual([{"piece": "den", "size": 3, "distance": 7}] if mob == "badger" else None, scene.get("stage"))
                    self.assertFalse({"auto day", "expect graze"} & set(scene["setup"]))
                    self.assertNotIn("graz", scene["what"] + str(scene["questions"]))
        self.assertEqual(["auto day", "expect graze"], scenes("donkey")["flee-near"]["setup"][:2])
        # The hippo sees 16 blocks far and is afraid enough to run from 4, so it first only watches one 12 off.
        self.assertEqual("threat 12", hippo["flee-near"]["setup"][1])
        # It warns one 12 off, so it first only watches one 14 off; on land its charge ends in fear.
        self.assertEqual("threat 14", hippo["threat-retreats"]["setup"][1])
        self.assertNotIn("threat-approaches", hippo)
        # Fed, a hunter leaves the sheep beside it alone.
        wolf = scenes("grey_wolf")["neighbour"]
        self.assertEqual(["auto morning", "neighbour 5", "wait 100", "expect calm"], wolf["setup"])
        self.assertNotIn("graz", wolf["what"] + str(wolf["questions"]))
        # The armadillo rolls up where it is.
        self.assertFalse({"flee-near", "flee-hit"} & set(scenes("three_banded_armadillo")))

    def test_a_wolf_scene_that_awaits_a_warning_is_left_out_for_one_that_runs_first(self):
        chosen, left_out = lab.own_scenes("behaviour", "common_ostrich")
        scenes = {s["id"]: s["setup"] for s in chosen}
        for name, blocks in (("threat-approaches", 7), ("threat-retreats", 12)):
            self.assertIn(f"{name}: common_ostrich runs from a wolf {blocks} blocks off", left_out)
        self.assertIn("expect warn", scenes["threat-vanishes"])
        # It kicks one within 3 blocks, and the hit throws it back by more than one.
        self.assertEqual(["threat 1", "hit", "expect attack"], scenes["threat-hits"][2:])
        bison = {s["id"]: s["setup"] for s in lab.own_scenes("behaviour", "bison")[0]}
        self.assertEqual(["threat 3", "hit", "expect attack"], bison["threat-hits"][2:])
        self.assertLessEqual({"threat-approaches", "threat-retreats", "threat-vanishes"}, set(bison))

    def test_a_defender_shows_its_own_warning_and_strike(self):
        def scenes(mob):
            chosen, left_out = lab.own_scenes("behaviour", mob)
            return {s["id"]: s for s in chosen}, left_out
        bear, _ = scenes("bear")
        self.assertEqual(["auto morning", "threat 20", "approach 14", "behaves alert", "approach 7", "expect rear",
                          "expect attack"], bear["threat-approaches"]["setup"])
        self.assertNotIn("stage", bear["threat-approaches"])
        skunk, _ = scenes("striped_skunk")
        # It gives up a threat 6 blocks off, and its spray, played once, never holds.
        self.assertEqual(["approach 5", "expect warn", "behaves spray"], skunk["threat-approaches"]["setup"][-3:])
        # The tiger's plan has no alert: it lets the wolf come as far as its warning.
        tiger, _ = scenes("tiger")
        self.assertEqual(["auto morning", "threat 20", "approach 14", "approach 7", "expect roar", "expect attack"],
                         tiger["threat-approaches"]["setup"])
        horse, _ = scenes("horse")      # it grazes, and only rears at one that hurt it
        self.assertEqual(["auto day", "expect graze", "threat 1", "hit", "behaves buck"], horse["threat-hits"]["setup"])
        self.assertNotIn("threat-vanishes", horse)
        polar_bear, left_out = scenes("polar_bear")
        self.assertIn("threat-hits", polar_bear)
        self.assertIn("threat-vanishes: polar_bear: it does not warn a lone wolf 6 blocks off", left_out)  # with young only
        _, left_out = scenes("spotted_hyena")
        self.assertIn("threat-approaches: spotted_hyena: its plan has no warning", left_out)
        musk_ox, _ = scenes("musk_ox")
        self.assertEqual(["auto day", "expect graze", "threat 3", "hit", "expect attack"], musk_ox["threat-hits"]["setup"])

    def test_a_day_sleeper_that_eats_off_the_day_feeds_after_waking_at_night(self):
        """#447: `auto day` makes it hungry in daylight, when hippo and frog may not eat, so their routine wakes them
        at night and waits for hunger; the other scenes that feed by day are left out by name."""
        for mob, place, there, eats in (("common_hippopotamus", "bank", ["wait 400"], ["expect graze"]),
                                        ("common_frog", "insects", [], ["wait 200", "expect eat_ground"])):
            with self.subTest(mob=mob):
                self.assertEqual(["auto tired", *there, "expect sleep", "wait 40", "auto night", "expect awake", *eats],
                                 lab.routine(mob, wake=True))
                self.assertEqual([place], [m["piece"] for m in lab.marks(mob)])
                chosen = {scene["id"]: scene["setup"] for scene in lab.own_scenes("behaviour", mob)[0]}
                self.assertIn("routine", chosen)
                self.assertEqual("auto morning", chosen["neighbour"][0])    # rested and fed, as it does not eat by day
        with mock.patch.object(lab, "basics", return_value=(
                {"source": "grass", "feed": {"action": "graze"}, "when": ["night"]},
                {"starts": {"all": [{"tired_above": 0.6}, {"time_is": "night"}]}, "lie": {"action": "sleep"}})), \
                self.assertRaisesRegex(lab.SceneError, "routine: the lab makes cattle hungry by day only"):
            lab.routine("cattle", wake=True)                           # asleep at night and eating then: no setting

    def test_plan_hours_apply_to_full_routine(self):
        deer = lab.routine("red_deer", wake=True)
        self.assertIn("auto tired", deer)
        self.assertEqual(deer[-2:], ["auto night", "expect awake"])
        self.assertEqual(lab.routine("donkey", wake=True)[-2:], ["auto morning", "expect awake"])
        horse = lab.routine("horse", wake=True)
        self.assertNotIn("auto morning", horse)
        self.assertEqual(horse[-1], "expect awake")
        self.assertGreaterEqual(sum(int(s.split()[1]) for s in horse if s.startswith("wait ")) + 600, 120 * 20)

    def test_routine_lays_out_the_food_and_place_of_every_lab_mob(self):
        """Each compiled plan's source and place has a mark, or its animal could never eat or rest in the lab."""
        ran = 0
        for mob in lab.bc.plan_ids(lab.ROOT):
            try:
                lab.compile_plan(lab.ROOT, mob)
            except ValueError:
                continue
            ran += 1
            with self.subTest(mob=mob):
                lab.check_scenes(json.dumps([dict(SCENE, mob=mob, stage=lab.marks(mob),
                                                  setup=lab.routine(mob, wake=True))]), mob)
        self.assertGreater(ran, 9)
        self.assertEqual([], lab.marks("cattle"))
        self.assertEqual(["browse"], [m["piece"] for m in lab.marks("reticulated_giraffe")])
        self.assertIn("expect browse", lab.routine("reticulated_giraffe", wake=True))
        self.assertEqual(["ledge"], [m["piece"] for m in lab.marks("alpine_ibex")])
        ibex = lab.routine("alpine_ibex", wake=True)
        self.assertEqual(["auto night", "wait 400", "expect sleep"], ibex[:3])    # it walks to its ledge first
        self.assertEqual([("fruit", 0), ("roost", 7)], [(m["piece"], m.get("distance", 0)) for m in lab.marks("parrot")])
        self.assertEqual([("browse", 7)], [(m["piece"], m["distance"]) for m in lab.marks("reticulated_giraffe")])
        self.assertEqual(["expect awake", "auto day", "expect graze"], ibex[-3:])

    def test_several_feeds_show_the_one_the_routine_chooses(self):
        """The highest hunger threshold wins; a feed that also waits for a season is not one to choose."""
        feed, _ = lab.basics("moose")       # browse above 0.3, grass above 0.5, water plants in summer
        self.assertEqual(("grass", 0.5), (feed["source"], feed["starts"]["hunger_above"]))
        self.assertEqual([], lab.marks("moose"))
        self.assertEqual("insects", lab.basics("common_ostrich")[0]["source"])   # grass 0.3, seeds 0.4, insects 0.5
        self.assertEqual([{"piece": "insects", "size": 5, "distance": 7}], lab.marks("common_ostrich"))
        for missing, source in ((("insects",), "seeds"), (("insects", "seeds"), "grass")):
            pieces = {name: params for name, params in lab.PIECES.items() if name not in missing}
            with self.subTest(missing=missing), mock.patch.object(lab, "PIECES", pieces):
                self.assertEqual(source, lab.basics("common_ostrich")[0]["source"])    # a food with no piece is left out

    def test_a_feed_in_water_has_its_own_scene(self):
        """Besides its routine on land; the beaver only eats water plants by its diet, in no feed of its plan."""
        for mob, setup in (("capybara", ["auto day", "behaves feed_in_water", "expect graze"]),
                           ("moose", ["season summer", "auto day", "behaves wade_feed", "expect browse"])):
            with self.subTest(mob=mob):
                scene, = [s for s in lab.own_scenes("behaviour", mob)[0] if s["id"] == "water-feed"]
                self.assertEqual(setup, scene["setup"])
                self.assertEqual(["pool", "water_plants"], [p["piece"] for p in scene["stage"]])
        self.assertNotIn("water-feed", [s["id"] for s in lab.own_scenes("behaviour", "eurasian_beaver")[0]])

    def test_marks_agree_with_the_lab_and_the_vocabulary(self):
        """tools/lab.py, Stage and Marks know the same marks, each a carpet of its own, in the zone of its place."""
        java = helpers.ROOT / "game/lab/src/main/java/brutalvanilla/lab"
        source = (java / "Marks.java").read_text(encoding="utf-8")
        blocks = dict(re.findall(r'"(\w+)", Blocks\.CARPET\.(\w+)\(\)', source))
        self.assertEqual({"browse": "green", "fruit": "red", "roots": "yellow", "insects": "black",
                          "seeds": "orange", "ledge": "gray", "cover": "blue", "burrow": "brown", "den": "white",
                          "roost": "purple", "bank": "cyan", "tree": "lightGray", "carrion": "pink"}, blocks)
        floors = dict(re.findall(r'"(\w+)",\s+Blocks\.WOOL\.(\w+)\(\)', source))    # under water (#448)
        self.assertEqual({"seagrass": "lime", "water_catch": "lightBlue", "shellfish": "magenta", "insects": "black",
                          "water_plants": "green"}, floors)
        stage = re.search(r"MARKS = List\.of\((.*?)\);", (java / "Stage.java").read_text(encoding="utf-8"), re.S)
        self.assertEqual(set(blocks) | set(floors), set(re.findall(r'"(\w+)"', stage[1])))
        pieces = {name for name, params in lab.PIECES.items() if set(params) == {"size", "distance"}}
        self.assertEqual(set(blocks) | set(floors), pieces)
        zones = re.search(r"PLACES = Map\.of\((.*?)\);", source, re.S)
        zones = dict(re.findall(r'"(\w+)", "(\w+)"', zones[1]))
        self.assertEqual({"ledge", "cover", "burrow", "den", "roost", "bank", "tree"}, set(zones))
        places = lab.bc.load_toml(helpers.ROOT / "style/places.toml")["place"]
        self.assertEqual({name: places[name]["zone"] for name in zones}, zones)
        sources = lab.bc.load_toml(helpers.ROOT / "style/sources.toml")
        for food in set(blocks) - set(zones):
            self.assertIn("ground", sources[food]["where"])
        for food in floors:
            self.assertIn("water", sources[food]["where"])
        for mark in set(blocks) | set(floors):
            lab.check_scenes(json.dumps([dict(SCENE, stage=[{"piece": mark, "size": 9, "distance": 8}])]), mark)

    def test_carrion_is_one_carcass_and_never_a_basic_feed(self):
        """A carrion piece is one carpet by default; a plan's carrion feed is not shown as its basic feed (#478)."""
        self.assertEqual({"size": (1, 1, 9, 1), "distance": (0, 0, 8, 1)}, lab.PIECES["carrion"])
        lab.check_scenes(json.dumps([dict(SCENE, stage=[{"piece": "carrion", "distance": 4}])]), "carrion")
        with self.assertRaises(lab.SceneError):
            lab.check_scenes(json.dumps([dict(SCENE, stage=[{"piece": "carcass"}])]), "carcass")
        for mob in ("bear", "wild_boar"):           # both eat carrion; their routine eats elsewhere
            with self.subTest(mob=mob):
                self.assertNotEqual("carrion", lab.basics(mob)[0]["source"])
        self.assertEqual([{"piece": "carrion", "distance": 4}], lab.marks("spotted_hyena"))    # its only feed

    def test_carrion_without_a_gait_lies_under_it(self):
        """A carrion feed with no move gait eats only where the animal stands (#534): the carcass lies under it, and one
        with a rest place eats there first and then walks to its place."""
        self.assertTrue(lab.walks_to_food("spotted_hyena"))
        for mob in ("polar_bear", "european_herring_gull"):
            with self.subTest(mob=mob):
                self.assertFalse(lab.walks_to_food(mob))
                self.assertEqual({"piece": "carrion", "distance": 0}, lab.marks(mob)[0])
        gull = lab.routine("european_herring_gull", wake=True)
        self.assertLess(gull.index("expect eat_ground"), gull.index("expect sleep"))
        # Eaten at once: no wait for a walk, in which a short meal would end.
        self.assertEqual(["auto day", "expect eat_ground"], lab.routine("polar_bear", wake=True)[:2])
        self.assertEqual({"piece": "ledge", "size": 3, "distance": 7}, lab.marks("european_herring_gull")[1])

    def test_swimmers_and_fliers_get_routine_scenes_from_their_plans(self):
        def scenes(mob):
            return {s["id"]: s for s in lab.own_scenes("behaviour", mob)[0]}
        for mob, eats, place in (("green_sea_turtle", "graze", None), ("grey_seal", "eat_ground", "bank"),
                                 ("eurasian_otter", "eat_ground", "den"), ("platypus", "graze", "burrow"),
                                 ("walrus", "eat_ground", None)):
            with self.subTest(mob=mob):
                got = scenes(mob)
                self.assertEqual(["feed", "rest"], list(got))
                self.assertEqual(["auto day", f"expect {eats}"], got["feed"]["setup"])
                self.assertEqual(["pool", *([place] if place else [])], [p["piece"] for p in got["rest"]["stage"]])
                self.assertIn("expect sleep", got["rest"]["setup"])
        self.assertNotIn("wait 400", scenes("green_sea_turtle")["rest"]["setup"])    # sleeps in the water
        self.assertIn("wait 400", scenes("walrus")["rest"]["setup"])                 # hauls out first
        for mob in ("orca", "great_white_shark", "northern_pike"):    # their plans have no rest
            with self.subTest(mob=mob):
                got = scenes(mob)
                self.assertEqual(["feed"], list(got))
                strikes = "lurk" if mob == "northern_pike" else "attack"    # it lies in wait longer than a step may take
                self.assertEqual(["auto day", f"expect {strikes}"], got["feed"]["setup"])
        for mob in ("golden_eagle", "griffon_vulture"):
            with self.subTest(mob=mob):
                got = scenes(mob)
                self.assertEqual(["carrion"], [p["piece"] for p in got["feed"]["stage"]])
                self.assertEqual(["ledge"], [p["piece"] for p in got["rest"]["stage"]])
        self.assertEqual(["auto day", "expect roost", "auto evening", "behaves hawk_insects"],
                         scenes("common_pipistrelle")["routine"]["setup"])
        sloth = scenes("brown_throated_sloth")
        self.assertEqual(["routine"], list(sloth))
        self.assertEqual(["oak"], [p["piece"] for p in sloth["routine"]["stage"]])
        self.assertEqual(["behaves climb", "wait 400", "expect browse"], sloth["routine"]["setup"][1:4])
        self.assertEqual("expect sleep", sloth["routine"]["setup"][-1])
        self.assertEqual(["auto day", "prey chicken"], lab.routine("sand_cat", wake=True)[:2])    # hunts, then rests
        crocodile = scenes("crocodile")    # no feed but its hunt from the water
        self.assertEqual(["feed", "rest"], list(crocodile))
        self.assertEqual(["behaves hunt", "expect attack"], crocodile["feed"]["setup"][-2:])
        self.assertEqual("auto night", crocodile["rest"]["setup"][0])    # it sleeps only then
        self.assertEqual(["pool", "bank"], [p["piece"] for p in crocodile["rest"]["stage"]])
        chosen, left_out = lab.own_scenes("behaviour", "platypus")    # it can graze, but no ground routine runs it
        self.assertIn("neighbour: a scene of the ground routine, which does not run platypus", left_out)

    def test_a_hunters_rest_place_does_not_shelter_its_prey(self):
        """#385: prey on a burrow is out of a hunter's reach, so the sand cat's burrow ends short of its prey."""
        burrow = lab.marks("sand_cat")[0]
        self.assertEqual("burrow", burrow["piece"])
        self.assertLess(burrow["distance"] + burrow["size"] / 2, lab.PREY_AT)

    def test_a_hunter_is_shown_prey_its_diet_takes(self):
        """#450: its routine puts a lab mob of the food web ahead of it, and waits out a stalk at the plan's own speed."""
        rows = {m: lab.bc.rows_of(m, lab.bc.load_toml(lab.ROOT / "mobs" / m / "behaviour.toml"), lab.bc.Vocab(lab.ROOT))[0]
                for m in lab.bc.plan_ids(lab.ROOT)}
        for mob in ("domestic_cat", "eurasian_lynx", "goblin", "grey_wolf", "lion", "ocelot",
                    "sabre_toothed_tiger", "sand_cat", "tiger"):
            with self.subTest(mob=mob):
                self.assertEqual([], lab.food(mob))
                setup = lab.routine(mob, wake=True)
                prey = next(step for step in setup if step.startswith("prey ")).split()[1]
                entry = next(d for d in rows[mob].diet if d.get("takes") == "animal")
                self.assertTrue(entry["mass"][0] <= rows[prey].mass <= entry["mass"][1], prey)
                lab.compile_plan(lab.ROOT, prey)
                self.assertLess(setup.index(f"prey {prey}"), setup.index("behaves hunt"))
                self.assertIn(lab.basics(mob)[0]["feed"]["action"], ("eat_ground", "eat_held"))
                chosen, _ = lab.own_scenes("behaviour", mob)
                self.assertIn("routine", [scene["id"] for scene in chosen])
        self.assertIn("herdmate 9", lab.routine("goblin", wake=True))           # it hunts only near its pack
        self.assertFalse(any(s.startswith("herdmate") for s in lab.routine("grey_wolf", wake=True)))
        cat, wolf = lab.routine("domestic_cat", wake=True), lab.routine("grey_wolf", wake=True)
        self.assertEqual("wait 500", cat[cat.index("behaves hunt") + 1])        # four blocks at 0.12 a second
        self.assertEqual("expect eat_ground", wolf[wolf.index("behaves hunt") + 1])

    def test_shapes_report_shows_effective_heights(self):
        code, out = run("shapes")
        self.assertEqual(code, 0)
        bison = next(line for line in out.splitlines() if line.startswith("bison "))
        self.assertIn("parts=custom", bison)
        self.assertIn("sleep=1.4", bison)
        self.assertIn("wallow=1.2", bison)

    def test_scenes_install_and_default_removes(self):
        file = self.game / "mine.json"
        file.write_text(json.dumps([dict(SCENE, stage=[{"piece": "roof", "height": 1.5}],
                                         setup=["stand", "start sleep", "wait hold"])]), encoding="utf-8")
        code, out = run("--game", str(self.game), "scenes", str(file))
        self.assertEqual(code, 0, out)
        self.assertEqual((self.folder / "scenes.json").read_text(encoding="utf-8"), file.read_text(encoding="utf-8"))
        file.write_text("[]", encoding="utf-8")
        self.assertEqual(run("--game", str(self.game), "scenes", str(file))[0], 1)
        self.assertTrue((self.folder / "scenes.json").exists(), "a refused file must not replace the installed one")
        run("--game", str(self.game), "scenes", "--default")
        self.assertFalse((self.folder / "scenes.json").exists())


if __name__ == "__main__":
    unittest.main()
