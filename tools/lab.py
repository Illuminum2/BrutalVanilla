"""The lab's review, from the agent's side: python tools/lab.py state|notes|scenes|run|shapes ... (see --help).

The lab (game/lab, run with ./gradlew :lab:runClient) keeps its review in <game dir>/lab-review/: the tester's
answers, notes and ships in feedback.jsonl, the review's state now in state.json, and the agent's scenes, if any, in
scenes.json. This tool reads the first two and installs the third, checked with the lab's own rules. It also runs scenes
without the game's window, printing what the animal chose and whether each scene's expectations held.
"""
import argparse
import json
import math
import os
import re
import subprocess
import sys
import time
from pathlib import Path

import behaviour_check as bc
import ground_season
import ground_time
from ground_plan import compile_plan
from hunt_plan import HUNTS
from lab_species import compile_any

ROOT = Path(__file__).resolve().parents[1]
GAME_DIR = ROOT / "game" / "lab" / "run"
DEFAULT_SCENES = ROOT / "game/lab/src/main/resources/brutalvanilla/lab/scenes.json"
RUN_FOLDER = ROOT / "game/lab/build/run/gameTest/lab-review-test/given"     # ReviewGameTest.givenScenes
DEFAULT_MOB = "bison"
KINDS = ["art", "behaviour"]
FOLDER = "lab-review"
SEEN = "notes.seen"           # the agent's marker in the folder: how many feedback lines it has seen
WAIT_MINUTES = 1.5            # under the two minutes after which agent shells (Claude Code's) stop a command
NOTHING_YET = 3               # the exit code of a wait that timed out: nothing arrived, run it again
POLL_SECONDS = 0.5

# The lab's rules for a scene file (game/lab: Scene, Stage, Step); keep the two in step.
WORD = re.compile(r"[a-z0-9_.-]+")
SCENE_FIELDS = {"id", "title", "what", "stage", "setup", "questions", "camera", "mob"}
QUESTION_FIELDS = {"id", "text"}
CAMERAS = ["side", "front", "back", "above"]
PHASES = ["none", "in", "hold", "out", "hurried"]
GAITS = ["walk", "trot", "run"]
STAND_IN_RANGE = 24  # Step.STAND_IN_RANGE: the farthest a stand-in is placed or walked
PAD_HALF = 12  # Stage.HALF: the farthest the animal can walk from the pad's centre
# piece: parameter: (default, least, most, step)
PIECES = {
    "pool": {"size": (5, 1, 21, 1), "depth": (1, 1, 2, 1)},
    "roof": {"height": (2, 1, 8, 0.5), "size": (5, 1, 21, 1)},
    "wall": {"distance": (4, 2, 11, 1), "length": (7, 1, 21, 1), "height": (2, 1, 6, 1)},
    "trees": {"count": (4, 1, 4, 1)},
    "oak": {"distance": (1, 1, 8, 1)},
    "slope": {"rise": (2, 1, 6, 1), "length": (6, 2, 9, 1)},
    # Marks.BLOCKS: carpets that stand for a food or a place; a roost lies one block up, on logs
    **dict.fromkeys(["browse", "fruit", "roots", "insects", "seeds", "ledge", "cover", "burrow", "den",
                     "roost", "bank", "tree"],
                    {"size": (5, 1, 9, 1), "distance": (0, 0, 8, 1)}),
    # Marks.FLOORS: wool on the floor of a pool named before it, food in water (#448); insects lie there too
    **dict.fromkeys(["seagrass", "water_catch", "shellfish", "water_plants"],
                    {"size": (5, 1, 9, 1), "distance": (0, 0, 8, 1)}),
    # one carcass per carpet (#478), unowned and unattended (#450)
    "carrion": {"size": (1, 1, 9, 1), "distance": (0, 0, 8, 1)},
}
# Seen from afar and walked to, so shown only for a plan with no other feed (the hyena).
CARCASSES = {"carrion"}
# Caught from the shallows by a plan with no other feed (the heron, #450).
FISHED = {"water_catch"}
PREY_AT = 8  # Step.DEFAULT_BLOCKS: how far ahead `prey` puts one
KILL_TICKS = 200  # allowed from a hunter's pounce to its meal


class SceneError(ValueError):
    """A scene file the lab would refuse; the message starts with where the problem is."""


def clips(mob: str, at: str) -> dict[str, str]:
    """How each of a lab mob's clips plays, by name; SceneError for a mob the lab does not have."""
    play = ROOT / "mobs" / mob / f"{mob}.play.json"
    if not play.exists() or not (play.parent / "behaviour.toml").exists():
        raise SceneError(f"{at}: no lab mob {mob}: it needs play data and a behaviour plan")
    try:
        compile_any(mob)
    except ValueError as e:
        raise SceneError(f"{at}: no lab mob {mob}: its plan does not compile: {e}") from e
    return {name: clip.get("play") for name, clip in json.loads(play.read_text(encoding="utf-8"))["clips"].items()}


def kind(scene: dict) -> str:
    """A scene is about behaviour if its setup lets the animal's routine decide, else about the art."""
    return "behaviour" if any(step.split()[0] == "auto" for step in scene.get("setup", [])) else "art"


def basics(mob: str) -> tuple[dict, dict]:
    """A compiled plan's feed and its one rest. Of several feeds the one it chooses on that feed's own food at the
    hunger of `auto day`: the highest threshold, first in plan order among equals (GroundPlan.feedFor). With none it is
    its carrion feed (the hyena, #450) or its fishing (the heron), and with none of them its meal at its own kill, `hunt`
    naming the behaviour that makes it. One with other starts than hunger and its hours (`when`, None for any) is not
    compiled, and one whose food has no stage piece
    cannot be shown."""
    plan = bc.load_toml(ROOT / "mobs" / mob / "behaviour.toml")
    named = bc.merged_behaviours(plan, bc.Vocab(ROOT))
    behaviours = named.values()
    feeds, carrion, fishing = [], [], []
    for b in behaviours:
        if b.get("template") == "feed" and (b["source"] == "grass" or b["source"] in PIECES.keys() - CARCASSES):
            try:
                when, starts = ground_time.split(b["starts"])
            except ValueError:
                continue
            if set(starts) == {"hunger_above"}:
                feeds.append({**b, "starts": starts, "when": when})
        elif b.get("template") == "feed" and b["source"] in CARCASSES:
            carrion.append(b)
        elif b.get("template") == "wait_and_strike" and "source" in b:
            fishing.append({**b, "feed": b["wait"]})
    if not feeds and not carrion and not fishing:
        hunt = next(n for n, b in named.items() if b.get("template") in HUNTS)
        carrion = [{"source": "prey", "hunt": hunt, "feed": next(b["eat"] for b in behaviours
                                                                 if b.get("template") == "eat_kill")}]
    return (max(feeds, key=lambda b: b["starts"]["hunger_above"]) if feeds else (carrion or fishing)[0],
            next(b for b in behaviours if b.get("template") == "rest"))


def food(mob: str) -> list[dict]:
    """The stage it needs to feed: its food around it unless that is grass."""
    source = basics(mob)[0]["source"]
    if source in FISHED:
        # The pad is smaller than its flight to other water, so it has the water at its feet from the start.
        return [{"piece": "pool", "size": 5, "depth": 1}, {"piece": source, "size": 5}]
    if source in CARCASSES:
        # It walks to it, or eats where it stands (see walks_to_food), so its carcass lies under it.
        return [{"piece": source, "distance": 4 if walks_to_food(mob) else 0}]
    return [] if source in ("grass", "prey") else [{"piece": source, "size": 9}]


def prey(mob: str, zone: str = "ground") -> str:
    """The lab mob a hunter is shown: of those its diet takes in this zone, the one the food web grades highest."""
    vocab = bc.Vocab(ROOT)
    plans = {m: bc.load_toml(ROOT / "mobs" / m / "behaviour.toml") for m in bc.plan_ids(ROOT)}
    archetypes = {m: p["archetype"] for m, p in plans.items()}
    main = {m: bc.rows_of(m, p, vocab)[0] for m, p in plans.items()}
    taken = {m: bc.take(main[mob], row, vocab, archetypes) for m, row in main.items() if m != mob}
    for m in sorted((m for m, t in taken.items() if t and zone in t[1]), key=lambda m: bc.GRADES.index(taken[m][3])):
        try:
            compile_plan(ROOT, m)
            return m
        except ValueError:
            continue
    raise SceneError(f"routine: the lab has no prey for {mob}")


def hunting(mob: str, name: str) -> list[str]:
    """Its routine's steps from hungry to its hunt, up to where `expect` can wait for its meal: prey ahead of it, its
    pack near if it hunts only then, and time to stalk at its plan's own speed."""
    vocab = bc.Vocab(ROOT)
    plan = bc.load_toml(ROOT / "mobs" / mob / "behaviour.toml")
    hunt = bc.merged_behaviours(plan, vocab)[name]
    pack = [t["not"]["group_beyond"] for t in hunt["starts"].get("all", []) if "group_beyond" in t.get("not", {})]
    ticks = 0
    if "approach" in hunt:
        near = hunt.get("strike_within", vocab.templates[hunt["template"]]["numbers"]["strike_within"])
        ticks = round(20 * (PREY_AT - near) / plan["profile"]["moves"]["ground"][hunt["approach"]["gait"]])
    return [*(f"herdmate {blocks - 1:g}" for blocks in pack), f"prey {prey(mob)}", f"behaves {name}",
            *["wait 500"] * ((ticks + KILL_TICKS) // 500)]


def walks_to_food(mob: str) -> bool:
    """Whether it walks to its basic feed's food. A carrion feed without a move gait eats only a carcass where it
    stands, as the compiler makes up no walk speed for it (polar bear, herring gull)."""
    feed = basics(mob)[0]
    if feed["source"] in FISHED:
        return False    # the pool is already under it
    return feed["source"] not in CARCASSES or "gait" in feed.get("move", {})


def marks(mob: str) -> list[dict]:
    """The stage its routine needs, so that it has to walk (#503, #509): it starts 7 blocks from the place it rests at,
    in its food, or without such a place 7 blocks from its food. A hunter's place is 4 blocks ahead, short of the prey
    at PREY_AT: prey on a burrow or a ledge is out of its reach."""
    feed, rest = basics(mob)
    if "at" in rest:
        return food(mob) + [{"piece": rest["at"], "size": 3, "distance": 4 if feed["source"] == "prey" else 7}]
    return [piece | {"size": 5, "distance": 7} if "size" in piece else piece for piece in food(mob)]


def unfed(mob: str) -> str | None:
    """Why `auto day` cannot show it feed: its basic feed is gated off the day (#447); None if it can."""
    hours = basics(mob)[0].get("when")
    # shortcut: `auto` makes it hungry by day only; a hungry-at-night setting needs Step and LabAnimal (#447).
    return f"the lab makes {mob} hungry by day only, and it eats at {', '.join(hours)}" if hours and "day" not in hours else None


def rest_hours(rest: dict) -> str | None:
    """The time of day its rest asks for, None for any."""
    starts = rest["starts"]
    return next((t["time_is"] for t in starts.get("all", starts.get("any", [starts])) if "time_is" in t), None)


def tires(rest: dict) -> str:
    """The setting that sends it to its rest: only an animal that rests by day alone gets tired by day."""
    return "auto tired" if rest_hours(rest) == "day" else "auto night"


# The lab's wolf as the kit weighs it (GroundRoutine.mass: 115 kg a cubic block of its 0.6 x 0.85 box).
WOLF_KG = 115 * 0.6 ** 2 * 0.85


# What a compiled flight says: its name, the hits it answers, how far it runs and its longest time in ticks.
FLEE_PLAN = (r'GroundFlee\.Plan\("(?P<name>\w+)", "\w+", [\d.]+F, [\w.]+, (?P<hurt>\d+), (?P<distance>\d+), '
             r"new Duration\(\d+, (?P<longest>\d+)\)")
STANDS = ("expect warn", "expect attack")
# The stage's pieces that offer a refuge's zone.
REFUGES = {"cliff": {"ledge"}, "burrow": {"burrow"}, "water": {"pool", "bank"}}


def lone_wolf_strength(starts: str, blocks: float, hit: bool = False, sight: float = math.inf,
                       about: bool = False) -> int:
    """How specific the reason a compiled ThreatStart gives against a lone wolf `blocks` off is, 0 if none holds: the
    tests of its weightiest alternative that does, a hit counting two (ThreatStart.Test.weight). Nothing has warned or
    alerted the animal, and only a `hit` has hurt it. Its fear grows from 0 at its `sight` to 1 (GroundRoutine.sense).
    `about`: the place a test asks for is near it."""
    best = 0
    for way in starts.split("ThreatStart.all(")[1:]:
        tests = re.findall(r'ThreatStart\.(not\(ThreatStart\.)?(\w+)\("?([\w.]*)', way)
        holds = {"within": lambda v: float(v) >= blocks, "heavier": lambda v: WOLF_KG > float(v),
                 "hurt": lambda v: hit, "groupBeyond": lambda v: True, "near": lambda v: about,
                 "fearAbove": lambda v: hit or 1 - blocks / sight > float(v)}
        if all(holds.get(test, lambda v: False)(value) != bool(negated) for negated, test, value in tests):
            best = max(best, sum(2 if test == "hurt" else 1 for _, test, _ in tests))
    return best


def wolf_strength(kind: str, response: str, blocks: float, hit: bool, sight: float = math.inf,
                  about: bool = False) -> int:
    """How specific the reason of one compiled Warn, Defend or Flee against such a wolf is, 0 with none."""
    if "ThreatStart" in response:
        return lone_wolf_strength(response, blocks, hit, sight, about)
    # Plain starts: a warn's or flee's distance; a plain defend answers only a hit, and a flee may too.
    if hit and (kind == "Defend" or kind == "Flee" and int(re.search(FLEE_PLAN, response)["hurt"])):
        return 2
    within = {"Flee": r'Plan\("\w+", "\w+", [\d.]+F, (\d+)', "Warn": r"Duration\(\d+, \d+\)\), (\d+)"}.get(kind)
    return int(bool(within) and float(re.search(within, response)[1]) >= blocks)


def responses(threats: str) -> list[tuple[str, str]]:
    """The compiled Warn, Defend and Flees, each with its arguments."""
    return re.findall(r"new (Warn|Defend|Flee)\((.*?)(?=new (?:Warn|Defend|Flee|Hide)\(|$)", threats)


def alert_within(threats: str) -> float:
    """How far off the compiled alert sees a threat, 0 without one."""
    alert = re.search(r'new Alert\("\w+", (?:null|"\w+"), (\d+)', threats)
    return float(alert[1]) if alert else 0


def wolf_flight(threats: str, blocks: float, hit: bool = False, about: bool = False) -> str | None:
    """The compiled flee a lone wolf `blocks` off starts, or its `hit`, None if it has none or stands its ground instead: of a flee
    and a warn or defend the more specific runs, on a tie the flee (GroundPlan.respond). Of two flees that reach that
    far it is the second, the faster one or the leap. One that hides where it is (the armadillo) does that first."""
    hide = re.search(r"new Hide\(.*", threats)
    if hide and lone_wolf_strength(hide[0], blocks, hit, about=about):
        return None
    sight = alert_within(threats) or math.inf
    name, flees, stands = None, 0, 0
    for kind, response in responses(threats):
        strength = wolf_strength(kind, response, blocks, hit, sight, about)
        if kind != "Flee":
            stands = max(stands, strength)
        elif strength:
            name, flees = re.search(r'Plan\("(\w+)"', response)[1], max(flees, strength)
    return name if flees >= stands else None


def fit_flight(scene: dict, threats: str) -> bool:
    """Makes a scene of a flight from a wolf fit the compiled plan; False if the wolf does not make it run."""
    setup = scene["setup"]
    at = setup.index("behaves flee")
    placed = [i for i, step in enumerate(setup[:at]) if step.startswith("threat ")]
    blocks = float(setup[placed[-1]].split()[1])
    # The boar strikes back first and then runs from the wolf still near.
    pieces = {item["piece"] for item in scene.get("stage", [])}
    about = bool(pieces & set(re.findall(r'near\("(\w+)"', threats)))
    name = wolf_flight(threats, blocks, "hit" in setup[:at], about) or (
        "new Defend(" in threats and wolf_flight(threats, blocks, about=about)) or None
    if name is None:
        return False
    sight = alert_within(threats)
    # A wolf it is first only to watch: past the distance it runs from, yet in sight.
    first = setup[placed[0]].split()[1]
    runs = max((blocks for blocks in range(1, STAND_IN_RANGE + 1) if wolf_flight(threats, blocks, about=about)),
               default=0)
    if len(placed) > 1 and float(first) <= runs:
        far = f"{min((runs + sight) / 2, STAND_IN_RANGE):g}"
        setup[placed[0]] = f"threat {far}"
        scene["what"] = scene["what"].replace("a wolf twelve blocks", f"a wolf {far} blocks")
    # One that may run farther than it watches need not stop within sight of the wolf, and one that runs from farther
    # off than the pad is wide may never stop before it: its longest run is waited out.
    flight = next(m for m in re.finditer(FLEE_PLAN, threats) if m["name"] == name)
    if setup[at + 1:at + 2] == ["behaves alert"] and (
            float(flight["distance"]) > sight or runs > PAD_HALF):
        setup[at + 1] = f"wait {flight['longest']}"
    # A flight to a refuge on the stage ends in its stay there, up to 2 minutes; one step waits only 600 ticks.
    stay = max((int(longest) for zone, longest in re.findall(
        r'GroundRefuge\.Plan\((?:null|"\w+"), "(\w+)", new Duration\(\d+, (\d+)', threats)
        if REFUGES.get(zone, set()) & pieces), default=0)
    gone = setup.index("remove")
    setup[gone + 1:gone + 1] = ["wait 500"] * (stay // 500)
    setup[at] = f"behaves {name}"
    return True


def grazes(mob: str) -> bool:
    """Whether `auto day` shows it grazing, as the lab's scenes with `expect graze` do."""
    return not unfed(mob) and basics(mob)[0]["feed"]["action"] == "graze"


def fit_rested(scene: dict, threats: str) -> None:
    """Makes a scene that starts and ends with grazing one of a rested, fed animal, which stands or strolls."""
    alert = re.search(r'new Alert\("(\w+)"', threats)
    scene["setup"] = ["auto morning", *(f"behaves {alert[1]}" if step == "behaves alert" else step
                                        for step in scene["setup"] if step not in ("auto day", "expect graze")
                                        and (alert or step != "behaves alert"))]
    scene["what"] = scene["what"].replace("The animal grazes", "The animal is rested and fed", 1).replace(
        "fed and watches", "fed, and watches")
    for question in scene["questions"]:
        question["text"] = question["text"].replace("and graze again once it was gone", "and calm down once it was gone")
        question["text"] = question["text"].replace("lift its head out of the grass quickly and run", "start to run quickly")
        question["text"] = question["text"].replace("graze on without looking up at the sheep", "leave the sheep alone")


def fit_defender(scene: dict, threats: str, eats: bool) -> str | None:
    """Makes a scene that awaits a warning or a strike await the compiled plan's own; else why it cannot."""
    setup = scene["setup"]
    said = dict(responses(threats))
    # What the plan calls each and its clip; a strike's numbers are its speed, times and distances.
    own = {"expect warn": re.match(r'new Action\("(\w+)", "(\w+)"', said.get("Warn", "")),
           "expect attack": re.match(r'"(\w+)", "(\w+)", [\d.]+F, ([\d., ]+)', said.get("Defend", ""))}
    if own["expect attack"] and "expect attack" in setup:
        # It gives up a threat this far off, so the wolf comes nearer than that (the skunk's 6 blocks).
        numbers = own["expect attack"][3].split(", ")
        beyond = float(numbers[1 if "ThreatStart" in said["Defend"] else 2])
        setup = [f"approach {beyond - 1:g}" if step.startswith("approach ") and float(step.split()[1]) >= beyond
                 and step != "approach 14" else step for step in setup]
    warns = max((blocks for blocks in range(1, STAND_IN_RANGE + 1)
                 if "Warn" in said and wolf_strength("Warn", said["Warn"], blocks, False)), default=0)
    for i, step in enumerate(setup[:-1]):
        # A wolf it is first only to watch stands farther off than its warning reaches (the hippo's 12 blocks).
        if step.startswith("threat ") and setup[i + 1] == "behaves alert" and float(step.split()[1]) <= warns:
            setup[i] = f"threat {(warns + max(alert_within(threats), warns)) / 2:g}"
    blocks, hit, warned = 0.0, False, False
    for i, step in enumerate(setup):
        verb, _, argument = step.partition(" ")
        if verb in ("threat", "approach"):
            blocks = float(argument)
        hit |= step == "hit"
        if step not in STANDS:
            continue
        if own[step] is None:
            return f"its plan has no {'warning' if step == 'expect warn' else 'strike'}"
        if step == "expect warn" and not wolf_strength("Warn", said["Warn"], blocks, hit):
            return f"it does not warn a lone wolf {blocks:g} blocks off"
        # After a warning it strikes a wolf that stays; a plain defend always does.
        stays = "ThreatStart" not in said.get("Defend", "") or any(
            "stays(" in way and "withYoung" not in way for way in said["Defend"].split("ThreatStart.all(")[1:])
        if step == "expect attack" and not (stays if warned else wolf_strength("Defend", said["Defend"], blocks, hit)):
            return "it does not strike a lone wolf there"
        warned |= step == "expect warn"
    alert = re.search(r'new Alert\("(\w+)"', threats)
    played = json.loads((ROOT / "mobs" / scene["mob"] / f"{scene['mob']}.play.json").read_text(encoding="utf-8"))["clips"]

    def awaits(step: str) -> str:
        if step == "behaves alert":
            return f"behaves {alert[1]}"
        if step not in STANDS:
            return step
        # A strike is played once, so one with a loop (the skunk's spray) never holds as `expect` asks.
        loops = step == "expect attack" and "loop" in played[own[step][2]]
        return f"behaves {own[step][1]}" if loops else f"expect {own[step][2]}"

    # Without an alert (the tiger's plan) it lets a wolf come as far as its warning.
    scene["setup"] = [awaits(step) for step in setup if alert or step != "behaves alert"]
    if not eats:
        # Rested and fed it stands or strolls; what it eats, and how, its own scenes show.
        scene.pop("stage", None)
        scene["setup"] = ["auto morning", *(step for step in scene["setup"] if step not in ("auto day", "expect graze"))]
    return None


def fit_stand(scene: dict, threats: str) -> float | None:
    """How far off the wolf of a scene that awaits a warning or a strike makes the animal run first; None if it does
    not. A bite throws the animal back, so one that strikes only what is close gets its wolf right beside it."""
    setup = scene["setup"]
    awaited = next(i for i, step in enumerate(setup) if step in STANDS)
    for i, step in enumerate(setup[:awaited]):
        verb, _, blocks = step.partition(" ")
        if verb not in ("threat", "approach"):
            continue
        hit = "hit" in setup[i:awaited]
        reach = [float(way[1]) for way in re.finditer(r"hurt\(\d+\), ThreatStart\.within\((\d+)\)", threats)]
        if hit and reach and max(reach) <= float(blocks):
            blocks = "1"
            setup[i] = f"{verb} {blocks}"
        if wolf_flight(threats, float(blocks), hit):
            return float(blocks)
    # A charge at one that did not hurt it ends in flight if it runs from what is that near (the hippo, on land).
    if "expect attack" in setup and "hit" not in setup and wolf_flight(threats, 2):
        return 2
    return None


def routine(mob: str, wake: bool) -> list[str]:
    """Use the plan's rest hours. Unrestricted sleepers wake when their sampled hold ends. An animal that rests at a
    place walks there first and feeds last, so that it walks back to its food too."""
    vocab = bc.Vocab(ROOT)
    feed, rest = basics(mob)
    hours = rest_hours(rest)
    # A slow animal needs longer for the 7 blocks than one step's 600 ticks. A meal is short: a fast one ends it by 400.
    setup = [tires(rest), *(["wait 400"] if "at" in rest else []), f"expect {rest['lie']['action']}"]
    # Food on the stage is a walk away; a carcass under it is eaten at once, and a short meal would end in the wait.
    eats = [*(["wait 200"] if food(mob) and walks_to_food(mob) else []), f"expect {feed['feed']['action']}"]
    if unfed(mob):
        if hours != "day":
            raise SceneError(f"routine: {unfed(mob)}")
        # A day sleeper that eats off the day (hippo, frog, #447): woken at night, it feeds once its hunger rises.
        return setup + ["wait 40", "auto night", "expect awake", *eats] if wake else setup
    eat = ["auto day", *(hunting(mob, feed["hunt"]) if "hunt" in feed else []), *eats]
    # One that cannot walk back to its food eats first, where it starts, and then walks to its rest place. So does a
    # hunter (the sand cat): from its rest place the prey ahead of it would stand beyond the pad.
    last = eat if "at" in rest and walks_to_food(mob) and "hunt" not in feed else []
    if not last:
        setup = [*eat, "wait 30", *setup]
    if not wake:
        return setup
    if hours:
        return setup + ["wait 40", "auto night" if hours == "day" else "auto morning", "expect awake", *last]
    hold = rest.get("hold", vocab.templates["rest"]["numbers"]["hold"])
    ticks = round(20 * (hold[-1] if isinstance(hold, list) else hold))
    # Each lab step times out after 600 ticks. Allow a further 600 ticks for the exit.
    return setup + ["wait 500"] * (ticks // 500) + ["expect awake", *last]


def herdmate_in_sight(scene: dict, follow: str) -> None:
    """Move the scene's herdmate to where this compiled Follow starts: beyond its group_beyond, within its sight, and
    near enough that the animal gets within keep_within before the pad's edge (chicken: 8 blocks)."""
    beyond, keep, sight = (float(n) for n in re.search(r"([\d.]+), ([\d.]+), ([\d.]+)\)$", follow).groups())
    for n, step in enumerate(scene["setup"]):
        words = step.split()
        if words[0] == "herdmate" and not beyond < float(words[1]) <= min(sight, PAD_HALF + keep - 1):
            blocks = f"{min((beyond + sight) / 2, STAND_IN_RANGE, PAD_HALF + keep - 1):g}"
            scene["setup"][n] = f"herdmate {blocks}"
            scene["what"] = scene["what"].replace("twenty blocks", f"{blocks} blocks")


def wild_routine(mob: str, plan_kind: str) -> list[dict]:
    """The routine scenes of a swimmer (Swim), a soaring bird (Flight), a bat (Flit) or a climber (Climb)."""
    behaviours = bc.merged_behaviours(bc.load_toml(ROOT / "mobs" / mob / "behaviour.toml"), bc.Vocab(ROOT))
    rest = next((b for b in behaviours.values() if b.get("template") == "rest"), None)    # none: always on the swim
    lie, at = (rest["lie"]["action"], rest.get("at")) if rest else (None, None)

    def scene(scene_id, title, what, stage, setup, question):
        return {"id": scene_id, "title": title, "what": what + " Replay to start again.", "stage": stage, "setup": setup,
                "questions": [{"id": "natural", "text": question}], "mob": mob}

    def sleeps(stage, ashore):
        tired = "auto night" if {"time_is": "night"} in rest["starts"].get("all", []) else "auto tired"
        return scene("rest", "Sleep and waking", "A tired animal goes to rest, then wakes.", stage,
                     [tired, *(["wait 400"] if ashore else []), f"expect {lie}", "wait 40", "auto morning",
                      "expect awake"], "Does it get to rest and up again without a jump?")

    if plan_kind == "Flit":    # its feed is a steps behaviour on the wing
        hawk = next(n for n, b in behaviours.items() if "steps" in b and b.get("state") == "feeding")
        return [scene("routine", "Hanging and hunting", "It hangs by day, then lets go at night to feed on the wing.",
                      [{"piece": at, "size": 1}], ["auto day", f"expect {lie}", "auto evening", f"behaves {hawk}"],
                      "Does it let go of its roost and fly without a jump?")]
    feed = next((b for b in behaviours.values() if b.get("template") in ("feed", "wait_and_strike") and "source" in b), None)
    if feed is None:    # it lives by its hunt from the water alone (the crocodile, #450)
        name, hunt = next((n, b) for n, b in behaviours.items() if b.get("template") in HUNTS)
        # shortcut: the prey has the lab's 40 health, more than the bites of one hunt take, so the meal stays unseen.
        return [scene("feed", "Hunting from the water", "A hungry animal swims at prey in its reach and bites.",
                      [{"piece": "pool", "size": 21, "depth": 2}],
                      # prey stands at its own height, so it settles into the water first
                      ["auto day", "wait 20", f"prey {prey(mob, 'water')}", f"behaves {name}", f"expect {hunt['finish']['action']}"],
                      "Does it reach its prey and bite without a jump?"),
                sleeps([{"piece": "pool", "size": 9, "depth": 2}, {"piece": at, "size": 3, "distance": 7}], True)]
    # Lying in wait outlasts a step's 30 s (the pike's 10 to 60 s), so the scene checks the wait and shows the strike.
    waits = feed["template"] == "wait_and_strike"
    eats = feed["wait" if waits else "feed"]["action"]
    if plan_kind == "Climb":    # it eats the crown's own leaves; up the trunk alone takes the sloth about 460 ticks
        return [scene("routine", "Life in the crown", "It climbs the trunk, feeds on the leaves and sleeps up there.",
                      [{"piece": "oak"}], ["auto day", "behaves climb", "wait 400", f"expect {eats}", "auto tired",
                                            *["wait 500"] * 2,    # a meal lasts up to 60 s
                                            f"expect {lie}"],    # for 10 to 30 minutes at any hour
                      "Does it climb, feed and sleep without a jump?")]
    mark = {"piece": feed["source"], "distance": 3, "size": 3}
    if plan_kind == "Swim":
        # Deeper than the walrus is tall, or it is in the shallows; without a rest ashore room for the orca's 6.5 blocks.
        pool = {"piece": "pool", "size": 9 if rest else 21, "depth": 2}
        food_stage = [pool, mark]
        rest_stage = [pool] + ([{"piece": at, "size": 3, "distance": 7}] if at else [])
        ashore = rest and (at or {"not": {"in_zone": "water"}} in rest["starts"].get("all", []))
    else:
        food_stage = [mark | {"distance": 7, "size": 1}]
        rest_stage = [{"piece": at, "size": 1, "distance": 7}]
        ashore = False
    feeds = scene("feed", "Feeding", "A hungry animal goes to its food and " + ("lies in wait, then strikes." if waits else "eats."), food_stage,
                  ["auto day", f"expect {eats}"], "Does it reach its food and eat without a jump?")
    if not rest:
        return [feeds]
    return [feeds, sleeps(rest_stage, ashore)]


def water_feed(mob: str, plan: dict) -> list[dict]:
    """The scene of a ground animal that also feeds in water, one block deep, where it stands from the start: the
    capybara and the gull eat floating, the moose wading in its season. None for a feed its routine does not run."""
    raw = bc.load_toml(ROOT / "mobs" / mob / "behaviour.toml")
    scenes = []
    for name, b in bc.merged_behaviours(raw, bc.Vocab(ROOT)).items():
        if b.get("source") not in ("water_plants", "shellfish") or f'new Feed(new Action("{name}"' not in plan["feed"]:
            continue
        seasons, _ = ground_season.split(b["starts"], raw.get("seasons", {}))
        scenes.append({
            "id": "water-feed", "title": "Feeding in water",
            "what": "A hungry animal in a pool with its food on the floor eats there. Replay to start again.",
            "stage": [{"piece": "pool", "size": 9, "depth": 1}, {"piece": b["source"], "size": 9}],
            "setup": [*(f"season {season}" for season in sorted(seasons or [])[:1]), "auto day", f"behaves {name}",
                      f"expect {b['feed']['action']}"],
            "questions": [{"id": "natural", "text": "Does it eat in the water without a jump, sinking or drifting off?"}],
            "mob": mob})
    return scenes


def own_scenes(of_kind: str | None, mob: str) -> tuple[list[dict], list[str]]:
    """The lab's own scenes of a kind for a mob, and why each of the others cannot run on it."""
    chosen, left_out = [], []
    clips(mob, "--mob")
    plan_kind, plan = compile_any(mob)[:2]
    for scene in json.loads(DEFAULT_SCENES.read_text(encoding="utf-8")):
        if of_kind not in (None, kind(scene)):
            continue
        scene["mob"] = mob
        if plan_kind != "Plan" and kind(scene) == "behaviour":
            if scene["id"] == "routine":
                chosen += check_scenes(json.dumps(wild_routine(mob, plan_kind)), mob)
            else:
                left_out.append(f"{scene['id']}: a scene of the ground routine, which does not run {mob}")
            continue
        stands = scene["id"] != "routine" and any(step in STANDS for step in scene.get("setup", []))
        flees = "behaves flee" in scene.get("setup", [])
        rested = (flees or scene["id"] == "neighbour") and "expect graze" in scene["setup"] and not grazes(mob)
        if scene["id"] != "routine" and not stands and not rested and "auto day" in scene.get("setup", []) and unfed(mob):
            left_out.append(f"{scene['id']}: {unfed(mob)}")
            continue
        if scene["id"] == "routine":
            try:
                scene["setup"] = routine(mob, wake=True)
            except SceneError as e:
                left_out.append(str(e))
                continue
            scene["stage"] = marks(mob)
            if scene["setup"][0] != "auto day":       # it does not feed before it lies down
                scene["questions"] = [q for q in scene["questions"] if q["id"] != "settle"]
            scene["what"] = "Watch it feed, sleep at its rest time and wake. Replay to start again."
        elif scene.get("setup", [])[:2] == ["auto night", "expect sleep"]:
            # The compiled Rest's wake_above, the argument before its place; 1 is what only a hit reaches.
            if float(re.search(r"(?:true|false), ([\d.]+), (?:new )?GroundRestPlace", plan["rest"])[1]) >= 1:
                left_out.append(f"{scene['id']}: only a hit wakes {mob}")
                continue
            rest = basics(mob)[1]
            scene["setup"][:2] = [tires(rest), f"expect {rest['lie']['action']}"]
            if "at" in rest:
                # It has to lie down at once, so its place is under it and not a walk away as in the routine.
                scene["stage"] = scene.get("stage", []) + [{"piece": rest["at"], "size": 3}]
        elif "auto day" in scene.get("setup", []) and not rested and food(mob):
            scene["stage"] = scene.get("stage", []) + food(mob)
        place = basics(mob)[1].get("at") if rested and flees else None
        if place and f'near("{place}"' in plan.get("threats", ""):
            # It runs from a near wolf only with its refuge about (the badger's den); else it stands its ground.
            scene["stage"] = [{"piece": place, "size": 3, "distance": 7}]
        if "threats" not in plan and any(step.split()[0] == "threat" for step in scene.get("setup", [])):
            left_out.append(f"{scene['id']}: the lab runs no threat response of {mob}")
            continue
        setup = scene.get("setup", [])
        if "behaves flee" in setup and "new Flee(" not in plan["threats"]:
            left_out.append(f"{scene['id']}: the lab runs no flight of {mob}")
            continue
        if "behaves flee" in setup and not fit_flight(scene, plan["threats"]):
            left_out.append(f"{scene['id']}: the lab runs no flight of {mob} from a wolf")
            continue
        if rested:
            fit_rested(scene, plan.get("threats", ""))
        if stands:
            blocks = fit_stand(scene, plan["threats"])
            if blocks is not None:
                left_out.append(f"{scene['id']}: {mob} runs from a wolf {blocks:g} blocks off")
                continue
            if why := fit_defender(scene, plan["threats"], grazes(mob)):
                left_out.append(f"{scene['id']}: {mob}: {why}")
                continue
        if "follow_group" not in plan and any(step.split()[0] == "herdmate" for step in scene.get("setup", [])):
            left_out.append(f"{scene['id']}: the lab runs no regrouping of {mob}")
            continue
        if "follow_group" in plan and scene["id"] != "routine":
            herdmate_in_sight(scene, plan["follow_group"])
            name = re.match(r'new Follow\("(\w+)"', plan["follow_group"])[1]   # the chicken's is follow_flock
            scene["setup"] = [f"behaves {name}" if step == "behaves follow_herd" else step for step in scene["setup"]]
        try:
            chosen += check_scenes(json.dumps([scene]), scene["id"])
        except SceneError as e:
            left_out.append(str(e))
    if plan_kind == "Plan" and of_kind in (None, "behaviour") and (in_water := water_feed(mob, plan)):
        chosen += check_scenes(json.dumps(in_water), mob)
    return chosen, left_out


def check_scenes(text: str, where: str) -> list[dict]:
    """The scenes of a scene file, or SceneError for the first thing the lab would refuse."""
    try:
        scenes = json.loads(text)
    except json.JSONDecodeError as e:
        raise SceneError(f"{where}: not JSON: {e}") from e
    if not isinstance(scenes, list) or not scenes:
        raise SceneError(f"{where}: must be a list of at least one scene")
    known = {}
    ids = set()
    for n, scene in enumerate(scenes, 1):
        at = f"{where}, scene {n}"
        _object(scene, at, SCENE_FIELDS)
        scene_id = _word(scene, "id", at)
        if scene_id in ids:
            raise SceneError(f"{at}: id {scene_id} is used twice")
        ids.add(scene_id)
        at += f" ({scene_id})"
        _text(scene, "title", at)
        _text(scene, "what", at)
        mob = _word(scene, "mob", at) if "mob" in scene else DEFAULT_MOB
        if mob not in known:
            known[mob] = clips(mob, at)
        for item, item_at in _list(scene, "stage", at, False):
            _piece(item, item_at)
        for item, item_at in _list(scene, "setup", at, False):
            if not isinstance(item, str) or not item.strip():
                raise SceneError(f"{item_at} must be a text")
            _step(item, item_at, known[mob])
        question_ids = set()
        for item, item_at in _list(scene, "questions", at, True):
            _object(item, item_at, QUESTION_FIELDS)
            question_id = _word(item, "id", item_at)
            _text(item, "text", item_at)
            if question_id in question_ids:
                raise SceneError(f"{at}: question id {question_id} is used twice")
            question_ids.add(question_id)
        if "camera" in scene and _text(scene, "camera", at) not in CAMERAS:
            raise SceneError(f"{at}: camera must be one of {CAMERAS}, was {scene['camera']}")
    return scenes


def _object(value, at: str, fields: set) -> None:
    if not isinstance(value, dict):
        raise SceneError(f"{at}: must be an object")
    for field in value:
        if field not in fields:
            raise SceneError(f"{at}: unknown field {field}; fields are {sorted(fields)}")


def _text(value: dict, field: str, at: str) -> str:
    text = value.get(field)
    if not isinstance(text, str) or not text.strip():
        raise SceneError(f"{at}: {field} must be a text")
    return text


def _word(value: dict, field: str, at: str) -> str:
    text = _text(value, field, at)
    if not WORD.fullmatch(text):
        raise SceneError(f"{at}: {field} '{text}' must be one word of {WORD.pattern}")
    return text


def _list(value: dict, field: str, at: str, required: bool) -> list:
    items = value.get(field)
    if items is None and not required:
        return []
    if not isinstance(items, list) or required and not items:
        raise SceneError(f"{at}: {field} must be a list" + (" of at least one" if required else ""))
    return [(item, f"{at}, {field} {n}") for n, item in enumerate(items, 1)]


def _piece(value, at: str) -> None:
    if not isinstance(value, dict) or "piece" not in value:
        raise SceneError(f"{at}: must be an object with a piece, one of {list(PIECES)}")
    name = _text(value, "piece", at)
    if name not in PIECES:
        raise SceneError(f"{at}: no piece {name}; pieces are {list(PIECES)}")
    at += f" ({name})"
    params = PIECES[name]
    _object(value, at, set(params) | {"piece"})
    for param, (_, least, most, step) in params.items():
        if param not in value:
            continue
        number = value[param]
        if not isinstance(number, (int, float)) or isinstance(number, bool):
            raise SceneError(f"{at}: {param} must be a number")
        if not least <= number <= most or abs(number / step - round(number / step)) > 1e-9:
            raise SceneError(f"{at}: {param} must be from {least} to {most} in steps of {step}, was {number}")


def _step(text: str, at: str, mob_clips: dict[str, str]) -> None:
    known = [name for name, play in mob_clips.items() if play == "action"]
    words = text.split()
    verb, argument = words[0], words[1] if len(words) == 2 else ""
    if len(words) > 2:
        valid = False
    elif verb == "auto":
        valid = argument in ("day", "evening", "night", "tired", "morning", "idle", "dusk", "dawn", "live")
    elif verb == "season":
        valid = argument in ground_season.SEASONS
    elif verb == "expect":
        valid = argument in ("awake", "calm") or argument in known
    elif verb in ("threat", "neighbour", "herdmate", "approach", "retreat"):
        valid = _non_negative(argument) and 1 <= float(argument) <= STAND_IN_RANGE
    elif verb == "prey":
        valid = argument in bc.plan_ids(ROOT) and bool(clips(argument, at))
    elif verb in ("hit", "remove"):
        valid = not argument
    elif verb == "behaves":
        valid = bool(re.fullmatch(r"[a-z][a-z0-9_]*", argument))
    elif verb in GAITS:
        valid = mob_clips.get(verb) == "gait" and (not argument or _non_negative(argument))
    elif verb == "hurry":
        valid = not argument or _non_negative(argument)
    elif verb in ("start", "play"):
        valid = argument in known
    elif verb in ("release", "cut", "stand"):
        valid = not argument
    elif verb == "wait":
        valid = argument in PHASES or (re.fullmatch(r"[1-9][0-9]{0,9}", argument) and int(argument) <= 2147483647)
    else:
        valid = False
    if not valid:
        raise SceneError(f"{at}: step '{text}' is not a lab step (actions: {known}, phases: {PHASES})")


def _non_negative(text: str) -> bool:
    try:
        number = float(text)
    except ValueError:
        return False
    return 0 <= number <= 3.4028234663852886e38  # Java Float.MAX_VALUE


# --- Commands ---------------------------------------------------------------------------------------------------


def state(folder: Path) -> int:
    file = folder / "state.json"
    if not file.exists():
        print(f"No state yet: the lab's world has not been opened ({file} is missing).")
        return 1
    s = json.loads(file.read_text(encoding="utf-8"))
    scene, question, mob, tester = s["scene"], s["question"], s["mob"], s["tester"]
    print(f"Updated {s['updated']}; tester {tester['name'] if tester['present'] else 'not in the world'}")
    print(f"Scene {scene['number']} / {scene['count']}: {scene['id']} ({scene['title']})")
    if question:
        print(f"Question {question['number']} / {question['count']}: {question['id']}: {question['text']}")
    else:
        print("All questions of this scene are answered.")
    print(f"{mob.get('mob', DEFAULT_MOB)}: action {mob['action']}, phase {mob['phase']}, gait {mob['gait']}, box {mob['boxHeight']}"
          + ("" if s["setUp"] else " (setting up)"))
    print(f"Chose {mob['behaviour']}: {mob['reason']}")
    print(f"Answered {s['answered']}, open {s['open']}" + (", SHIPPED" if s["shipped"] else ""))
    print(f"Scenes: {s['scenes']['source']}" + (f"; BROKEN FILE: {s['scenes']['error']}"
                                                 if s["scenes"]["error"] else ""))
    return 0


def notes(folder: Path, wait: bool, timeout: float) -> int:
    """Prints the feedback lines not seen yet and marks them seen; with wait, waits for one first."""
    deadline = time.monotonic() + timeout * 60
    while True:
        lines = _feedback(folder)
        seen = _seen(folder)
        if seen > len(lines):           # the feedback file was emptied or replaced
            seen = 0
        if len(lines) > seen or not wait:
            break
        if time.monotonic() >= deadline:
            print(f"NOTHING YET after {timeout:g} minutes: run it again.")
            return NOTHING_YET
        time.sleep(POLL_SECONDS)
    new = lines[seen:]
    if not new:
        print("No new feedback.")
        return 0
    if wait:
        print("ARRIVED:")
    for line in new:
        print(_describe(json.loads(line)))
    (folder / SEEN).write_text(f"{len(lines)}\n", encoding="utf-8")
    return 0


def _feedback(folder: Path) -> list[str]:
    file = folder / "feedback.jsonl"
    if not file.exists():
        return []
    text = file.read_text(encoding="utf-8")
    return [line for line in text.splitlines(keepends=True) if line.endswith("\n")]   # only whole lines


def _seen(folder: Path) -> int:
    marker = folder / SEEN
    return int(marker.read_text(encoding="utf-8")) if marker.exists() else 0


def _describe(entry: dict) -> str:
    mob = entry["mob"]
    animal = f"({mob.get('mob', DEFAULT_MOB)}: {mob['action']}, {mob['phase']}, {mob['gait']}, box {mob['boxHeight']})"
    where = entry["scene"] + (f"/{entry['question']}" if entry["question"] else "")
    if entry["kind"] == "ship":
        return f"{entry['time']} SHIPPED by {entry['player']}: the tester is done with this round."
    if entry["kind"] == "answer":
        return f"{entry['time']} {where}: {entry['answer'].upper()} to \"{entry['text']}\" {animal}"
    about = f" on \"{entry['text']}\"" if entry["text"] else ""
    return f"{entry['time']} {where}: NOTE{about}: {entry['note']} {animal}"


def run(file: str | None, of_kind: str | None, mob: str, verbose: bool) -> int:
    """Runs scenes in the lab's test server and prints each one's decisions and whether its expectations held."""
    if file:
        text = Path(file).read_text(encoding="utf-8")
        try:
            chosen = check_scenes(text, Path(file).name)
        except SceneError as e:
            print(f"Not run: {e}")
            return 1
    else:
        try:
            chosen, left_out = own_scenes(of_kind, mob)
        except SceneError as e:
            print(f"Not run: {e}")
            return 1
        for reason in left_out:
            print(f"LEFT OUT {reason}")
        if not chosen:
            return 1
    outcomes = RUN_FOLDER / "outcomes.jsonl"
    outcomes.unlink(missing_ok=True)
    given = ROOT / "game/lab/build/given-scenes.json"
    given.parent.mkdir(parents=True, exist_ok=True)
    given.write_text(json.dumps(chosen), encoding="utf-8")
    gradle = subprocess.run([str(ROOT / "game" / ("gradlew.bat" if os.name == "nt" else "gradlew")), ":lab:runGameTest"],
                            cwd=ROOT / "game", env=dict(os.environ, LAB_SCENES=str(given)),
                            capture_output=True, text=True)
    if not outcomes.exists():
        print("The scenes did not run. The end of the build's output:")
        print("\n".join((gradle.stdout + gradle.stderr).splitlines()[-40:]))
        return 1
    decisions = [json.loads(line) for line in (RUN_FOLDER / "decisions.jsonl").read_text("utf-8").splitlines()]
    results = [json.loads(line) for line in outcomes.read_text(encoding="utf-8").splitlines()]
    if [r["scene"] for r in results] != [s["id"] for s in chosen]:
        print("Incomplete or unexpected scene outcomes.")
        return 1
    failed = 0
    for outcome in results:
        failed += outcome["failure"] is not None
        print(f"{'FAILED' if outcome['failure'] else 'ok'} {outcome['mob']} {outcome['scene']}")
        for d in decisions if verbose or outcome["failure"] else []:
            if d["scene"] == outcome["scene"]:
                print(f"  {d['tick'] / 20:6.1f} s  {d['behaviour']}: {d['reason']}")
        if outcome["failure"]:
            print(f"  {outcome['failure']}")
    print(f"{len(chosen) - failed} of {len(chosen)} scenes ok. Decisions: {RUN_FOLDER / 'decisions.jsonl'}")
    if gradle.returncode and not failed:
        print("The game build failed despite passing scenes.")
        print("\n".join((gradle.stdout + gradle.stderr).splitlines()[-40:]))
    return 1 if failed or gradle.returncode else 0


def scenes(folder: Path, file: str | None, default: bool, of_kind: str | None, mob: str | None) -> int:
    target = folder / "scenes.json"
    if default:
        if target.exists():
            target.unlink()
            print("Removed the agent's scenes: the lab goes back to its own within a second (a new round).")
        else:
            print("The lab already shows its own scenes.")
        return 0
    try:
        if file:
            text = Path(file).read_text(encoding="utf-8")
            checked = check_scenes(text, Path(file).name)
        else:
            checked, left_out = own_scenes(of_kind, mob or DEFAULT_MOB)
            text = json.dumps(checked, indent=2)
            for reason in left_out:
                print(f"LEFT OUT {reason}")
            if not checked:
                return 1
    except SceneError as e:
        print(f"Not installed: {e}")
        return 1
    folder.mkdir(parents=True, exist_ok=True)
    next_file = folder / "scenes.json.next"
    next_file.write_text(text, encoding="utf-8")
    next_file.replace(target)
    print(f"Installed {len(checked)} scenes as {target}: the lab picks them up within a second (a new round).")
    return 0


def shapes() -> None:
    """List held poses needing a look, including mobs whose AI cannot run yet."""
    for path in sorted((ROOT / "mobs").glob("*/*.play.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        size = data["size"]
        # BodyShape floors both dimensions and derives parts on long bodies.
        height = max(0.5, size["height"])
        long_body = size["length"] - max(0.5, size["width"]) >= 1
        parts = "custom" if data.get("hit") else "automatic" if long_body else "none"
        poses = []
        for name, clip in data["clips"].items():
            if "loop" not in clip:
                continue
            if name in ("sleep", "wallow", "sit", "kneel", "roll_up") or "height" in clip:
                held = max(0.5, clip.get("height", height))
                poses.append(f"{name}={held:g}" if held < height else f"{name}=standing")
            if name in ("graze", "eat_ground", "drink") and not clip.get("hit"):
                poses.append(f"{name}=no part override")
        print(f"{data['id']}  standing={height:g}  parts={parts}  {'  '.join(poses)}".rstrip())


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="lab.py", description=__doc__.splitlines()[0])
    parser.add_argument("--game", type=Path, default=GAME_DIR, help=f"the lab's game directory (default {GAME_DIR})")
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("shapes", help="show standing and held heights and hit part coverage for all play files")
    sub.add_parser("state", help="what the review shows now: scene, question, bison, counts, scene file")
    p = sub.add_parser("notes", help="the tester's answers, notes and ships not seen yet")
    p.add_argument("--wait", action="store_true", help="wait until one arrives (prints ARRIVED:)")
    p.add_argument("--timeout", type=float, default=WAIT_MINUTES,
                   help=f"with --wait: minutes (default {WAIT_MINUTES:g}); then NOTHING YET, exit {NOTHING_YET}")
    p = sub.add_parser("scenes", help="check a scene file and install it for the lab, or go back to the lab's own")
    _own_scenes_arguments(p)
    group = p.add_mutually_exclusive_group()
    group.add_argument("file", nargs="?", help="the scene file to check and install")
    group.add_argument("--default", action="store_true", help="remove the installed file")
    p = sub.add_parser("run", help="run scenes without the game's window (Java 25) and print what the animal chose")
    p.add_argument("file", nargs="?", help="the scene file to run; without one, the lab's own scenes")
    p.add_argument("--verbose", action="store_true", help="print the decisions of passing scenes too")
    _own_scenes_arguments(p)
    args = parser.parse_args(argv)
    if args.command in ("scenes", "run") and args.file and (args.kind or args.mob):
        parser.error("--kind and --mob choose from the lab's own scenes, not from a file")
    if args.command == "scenes" and not (args.file or args.default or args.kind or args.mob):
        parser.error("name a scene file, or use --kind, --mob or --default")
    folder = args.game / FOLDER
    if args.command == "shapes":
        shapes()
        return 0
    if args.command == "state":
        return state(folder)
    if args.command == "notes":
        return notes(folder, args.wait, args.timeout)
    if args.command == "run":
        return run(args.file, args.kind, args.mob or DEFAULT_MOB, args.verbose)
    return scenes(folder, args.file, args.default, args.kind, args.mob)


def _own_scenes_arguments(parser: argparse.ArgumentParser) -> None:
    parser.add_argument("--kind", choices=KINDS, help="only the lab's own scenes about this")
    parser.add_argument("--mob", help=f"run the lab's own scenes on this mob (default {DEFAULT_MOB})")


if __name__ == "__main__":
    sys.exit(main())
