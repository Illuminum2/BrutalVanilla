#!/usr/bin/env python3
"""Check mob behaviour plans and derive what they mean together (docs/behaviour/plan-format.md).

    behaviour_check.py check [<id> ...]   every plan, or the named ones, against the vocabularies
                                          and the mob's card and play data
    behaviour_check.py web                the derived food web as a markdown table, then odd pairs
    behaviour_check.py wishes             the ledger of every wish and the plans it fits
    behaviour_check.py signals            for each signal a plan sends, who reacts and how
    behaviour_check.py speeds             each mode's top gait: real and game speed, the clip's
                                          natural speed and the playback factor between them

Standard library only. Nothing here runs behaviour; it reads files and reports.
"""
import functools
import json
import math
import pickle
import re
import sys
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

PLAN_KEYS = {"archetype", "profile", "diet", "seasons", "behaviours", "sounds", "reactions",
             "interaction", "wish", "answer", "scenario", "owner", "movement"}
PROFILE_REQUIRED = {"mass", "sex", "kinds", "moves", "top", "senses", "social", "active", "bold", "defence", "young"}
PROFILE_KEYS = PROFILE_REQUIRED | {"zones", "forms", "escape", "wings", "endurance", "dive", "cruise"}
WING_STYLES = {"flapper", "soarer", "burster"}   # brutalvanilla.flight.Airframe.Style
WING_NUMBERS = {"span": "metres", "area": "square metres", "burst": "seconds at full power",
                "stamina": "the power it can hold, in times that of level flight"}
ENDURANCE_NUMBERS = {"burst": (120, "seconds at its top speed, up to 120"),
                     "stamina": (0.99, "the share of its top speed it can hold, below 1"),
                     "drop": (12, "whole blocks it drops in its run unhurt, up to 12")}
FLIGHT_GAITS = {"fly", "glide", "brake", "dive"}  # a flight blends them by itself, whatever the plan's moves are
FLIGHT_ACTIONS = {"take_off", "land", "skid"}   # what every flight plays itself, brutalvanilla.kit.FlightClips
FORM_KEYS = {"sex", "mass", "defence", "bold"}
YOUNG_KEYS = {"mass", "care", "follows", "months", "defence", "bold", "stay_in"}
# How a parent of its own species cares for the young; a player as owner is [owner] (#252).
YOUNG_CARE = {"follow", "carried", "none"}
# Where young that swim until they are grown may live (the tadpole).
WATER_ZONES = {"water", "shallows"}
COMMON_KEYS = {"template", "state", "starts", "ends", "sends", "wake", "wake_above", "steps"}
SLOT_KEYS = {"action", "gesture", "gait", "until"}
PHASES = {"in", "hold", "out"}
WAKES = {"release", "hurry"}
TIMES_OF_DAY = {"day", "night", "dusk", "dawn"}
ALARM_KINDS = {"ground", "aerial"}
ROLES = {"self", "other", "both", "lighter", "heavier"}
OTHER_KEYS = {"same_species", "mob", "kind", "sex", "state", "mass_within", "same_group"}
LOUD = {"quiet", "normal", "loud", "far"}
RELATIONS = ["about_me", "it_can_take_me", "i_can_take_it", "eats_it", "group", "kin", "other"]
# Zones a prey can escape into when its hunter cannot follow.
REFUGE_ZONES = {"burrow", "water", "deep", "tree", "air", "cliff"}
# Zones that are not a mode's own, and the mode whose speed counts in them.
ZONE_MODE = {"shallows": "ground", "cliff": "ground", "deep": "swim", "perch": "fly"}
GROUPED = {"family", "herd", "colony"}
YOUNG_SPEED = 0.7          # a young animal's top speed against its parent's (estimate)
GRADES = ["yes", "low", "hungry only"]
OWNER_KEYS = {"tame", "refuse", "tempt", "breed", "lead", "dye", "ride", "carry", "commands", "shoulder",
              "greet", "defends_owner", "yield"}
# what only a tamed mob does
OWNER_TAMED = {"commands", "shoulder", "greet", "defends_owner"}
ITEM_ID = re.compile(r"[a-z0-9_.-]+:[a-z0-9_/.-]+")


@functools.lru_cache(maxsize=1024)
def parsed(data):
    """The pickled TOML of a file's bytes: compiling one mob reads the same few files hundreds of times."""
    return pickle.dumps(tomllib.loads(data.decode()))


def load_toml(path):
    # Each caller gets a copy of its own to change.
    return pickle.loads(parsed(Path(path).read_bytes()))


class Vocab:
    """The names a plan may use, from style/."""

    def __init__(self, root):
        style = root / "style"
        sig = load_toml(style / "signals.toml")
        self.signals, self.reactions = sig["signal"], sig["reaction"]
        self.sounds = load_toml(style / "sounds.toml")
        self.conditions = load_toml(style / "conditions.toml")
        self.sources = load_toml(style / "sources.toml")
        places = load_toml(style / "places.toml")
        self.zones, self.places = places["zone"], places["place"]
        self.profile = load_toml(style / "profile.toml")
        self.templates = load_toml(style / "templates.toml")
        self.archetypes = load_toml(style / "archetypes.toml")
        self.owner = load_toml(style / "owner.toml")
        self.mode_zone = {m: v["zone"] for m, v in self.profile["mode"].items()}
        self.speed = self.profile["speed"]
        self.dive = self.profile["dive"]

    def names(self, part):
        return set(self.profile[part])

    def game_speed(self, real, mode):
        """A real top speed in m/s as the game's in blocks a second, by the [speed] rule."""
        sprint = self.profile["player"]["moves"]["ground"]["run"]
        ratio = real / self.speed["reference"]
        game = sprint * (ratio if ratio <= 1 else ratio ** self.speed["exponent"][mode])
        return min(game, self.speed["cap"][mode])

    def game_dive(self, real):
        """A real dive's length in seconds as the game's, by the [dive] rule."""
        ratio = real / self.dive["reference"]
        return self.dive["reference"] * (ratio if ratio <= 1 else ratio ** self.dive["exponent"])


class Card:
    """What a mob's card and play data say it can play."""

    def __init__(self, folder):
        mob = folder.name
        card = load_toml(folder / "mob.toml")
        self.forms = set(card.get("forms", {}))
        self.clips = {}
        play = folder / f"{mob}.play.json"
        if play.exists():
            for name, clip in json.loads(play.read_text(encoding="utf-8"))["clips"].items():
                self.clips.setdefault(clip.get("of", name), clip)

    def of(self, kind):
        return {n for n, c in self.clips.items() if c["play"] == kind}

    def natural_speed(self, gait):
        clip = self.clips.get(gait, {})
        return clip["stride"] / clip["length"] if "stride" in clip else None

    def gait_for(self, targets, speed):
        """AnimRig's initial band, with play order breaking equal-speed ties."""
        speeds = {g: self.natural_speed(g) or targets[g] for g in self.clips if g in targets}
        ordered = sorted(speeds, key=speeds.get)
        for slow, fast in zip(ordered, ordered[1:]):
            if speed <= math.sqrt(speeds[slow] * speeds[fast]):
                return slow
        return ordered[-1]


def plan_ids(root):
    return sorted(p.parent.name for p in (root / "mobs").glob("*/behaviour.toml"))


def air_below(plan, vocab):
    """The share of its breath below which it comes up for air, None for one that does not."""
    starts = [b.get("starts", {}) for b in merged_behaviours(plan, vocab).values() if b.get("template") == "surface"]
    return next((s["air_below"] for s in starts if "air_below" in s), None)


def merged_behaviours(plan, vocab):
    """The plan's behaviours over its archetype's: key by key, `name = false` drops one."""
    base = vocab.archetypes.get(plan.get("archetype"), {}).get("behaviours", {})
    own = plan.get("behaviours", {})
    out = {}
    for name in list(base) + [n for n in own if n not in base]:
        mine = own.get(name)
        if mine is False:
            continue
        if mine is None:
            out[name] = dict(base[name])
        elif name in base and mine.get("template", base[name].get("template")) == base[name].get("template"):
            out[name] = {**base[name], **mine}
        else:
            out[name] = dict(mine)
    return out


class Checker:
    """Checks one plan; collects problems as (level, file, key, text)."""

    def __init__(self, root, vocab, mob, mobs):
        self.root, self.vocab, self.mob, self.mobs = root, vocab, mob, mobs
        self.folder = root / "mobs" / mob
        self.file = f"mobs/{mob}/behaviour.toml"
        self.problems = []
        self.card = Card(self.folder)
        self.played = set()

    def error(self, key, text):
        self.problems.append(("error", self.file, key, text))

    def warn(self, key, text):
        self.problems.append(("warning", self.file, key, text))

    def run(self):
        try:
            plan = load_toml(self.folder / "behaviour.toml")
        except tomllib.TOMLDecodeError as e:
            self.error("", f"not valid TOML: {e}")
            return self.problems
        self.plan = plan
        for key in plan:
            if key not in PLAN_KEYS:
                self.error(key, "not a section of a plan")
        if plan.get("archetype") not in self.vocab.archetypes:
            self.error("archetype", f"{plan.get('archetype')!r} is not in style/archetypes.toml")
        self.check_profile(plan.get("profile", {}))
        self.check_diet(plan.get("diet", []))
        self.seasons = set(plan.get("seasons", {})) | self.vocab.names("season")
        for name, value in plan.get("seasons", {}).items():
            for s in value if isinstance(value, list) else [value]:
                self.expect(s in self.vocab.names("season"), f"seasons.{name}", f"{s!r} is not a calendar season")
        own = plan.get("behaviours", {})
        for name, value in own.items():
            if value is False and name not in self.vocab.archetypes.get(plan.get("archetype"), {}).get("behaviours", {}):
                self.error(f"behaviours.{name}", "dropped, but the archetype has no behaviour of that name")
        self.behaviours = merged_behaviours(plan, self.vocab)
        if "movement" in plan:
            self.check_movement(plan["movement"])
        self.interactions = {i.get("name"): i for i in plan.get("interaction", [])}
        for name, b in self.behaviours.items():
            self.check_behaviour(f"behaviours.{name}", b)
        self.check_sounds(plan.get("sounds", {}))
        self.check_reactions(plan.get("reactions", {}))
        for i, inter in enumerate(plan.get("interaction", [])):
            self.check_interaction(f"interaction[{i}]", inter)
        self.check_owner(plan.get("owner", {}))
        self.check_wishes(plan)
        self.check_coverage()
        return self.problems

    def expect(self, ok, key, text):
        if not ok:
            self.error(key, text)
        return ok

    def check_movement(self, movement: object) -> None:
        """Bounds limit the number of blocks and sweeps a committed crossing can need."""
        if not self.expect(isinstance(movement, dict), "movement", "expected a table with ground = true"):
            return
        for key in sorted(set(movement) - {"ground", "leap", "ground_feeds"}):
            self.error(f"movement.{key}", "only ground, leap and ground_feeds are supported")
        self.expect(movement.get("ground") is True, "movement.ground", "set true or omit [movement]")
        moves = self.plan["profile"]["moves"]
        self.expect("ground" in moves, "movement.ground", "needs a ground gait")
        if "ground_feeds" in movement:
            feeds = movement["ground_feeds"]
            key = "movement.ground_feeds"
            choices = {b["feed"]["action"] for b in self.behaviours.values()
                       if b.get("template") == "feed" and isinstance(b.get("feed"), dict)
                       and isinstance(b["feed"].get("action"), str)}
            if self.expect(isinstance(feeds, list) and bool(feeds), key, "expected a nonempty list of feed clip names"):
                for clip in feeds:
                    self.expect(isinstance(clip, str) and clip in choices, key, f"{clip!r} is not a feed clip")
                    self.expect(feeds.count(clip) == 1, key, f"list {clip!r} only once")
        if "leap" not in movement:
            return
        leap = movement["leap"]
        if not self.expect(isinstance(leap, dict), "movement.leap", "expected span, rise and ticks"):
            return
        self.expect("climb" in moves and any(b.get("template") == "climb" for b in self.behaviours.values()),
                    "movement.leap", "needs a climb gait and climb behaviour")
        for key in sorted(set(leap) - {"span", "rise", "ticks"}):
            self.error(f"movement.leap.{key}", "only span, rise and ticks are supported")
        span, rise, ticks = leap.get("span"), leap.get("rise"), leap.get("ticks")
        valid_span = self.expect(type(span) in (float, int) and span == 2,
                                 "movement.leap.span", "only 2 blocks between foothold centres are supported")
        valid_rise = self.expect(type(rise) in (float, int) and 0 < rise <= 1.5,
                                 "movement.leap.rise", "expected a positive height up to 1.5 blocks")
        valid_ticks = self.expect(type(ticks) is int and 8 <= ticks <= 12,
                                  "movement.leap.ticks", "expected 8 to 12 whole server ticks")
        if valid_ticks and valid_span and valid_rise:
            # Equal-height flight on ordinary logs under normal gravity, rounded down to hundredths.
            # Allow the final footfall to settle on the block. The executor checks real drag and gravity.
            peak = (0.63, 0.79, 0.98, 1.19, 1.42)[ticks - 8]
            self.expect(round(peak - 0.07, 2) <= rise <= peak, "movement.leap.rise",
                        f"expected {peak - 0.07:.2f} to {peak:.2f} blocks to land at {ticks} ticks")

    # Profile and diet

    def check_profile(self, p):
        for key in PROFILE_REQUIRED - set(p):
            self.error(f"profile.{key}", "missing")
        for key in set(p) - PROFILE_KEYS:
            self.error(f"profile.{key}", "not a profile field")
        self.check_mass("profile.mass", p.get("mass"))
        self.check_in("profile.sex", [p["sex"]] if "sex" in p else [], "sex")
        self.check_in("profile.kinds", p.get("kinds", []), "kind")
        self.check_in("profile.defence", p.get("defence", []), "defence")
        self.check_in("profile.zones", p.get("zones", []), None, self.vocab.zones)
        if "bold" in p:
            self.check_fraction("profile.bold", p["bold"])
        if "active" in p:
            self.check_in("profile.active", [p["active"]], "active")
        social = p.get("social", {})
        if "social" in p and self.check_in("profile.social.form", [social.get("form")], "social"):
            sized = self.vocab.profile["social"][social["form"]]["sized"]
            if sized != ("size" in social):
                self.error("profile.social.size", "needed for family, herd and colony" if sized else "only for family, herd and colony")
            if "males" in social and (social["males"] != "apart" or not sized):
                self.error("profile.social.males", 'only "apart", and only for family, herd and colony')
        senses = p.get("senses", {})
        if "senses" in p:
            for sense in ("sight", "eyes", "hearing"):
                self.check_in(f"profile.senses.{sense}", [senses.get(sense)], sense)
            for key in set(senses) - {"sight", "eyes", "hearing"}:
                self.error(f"profile.senses.{key}", "not a sense (smell comes with scent, later)")
        self.check_moves(p.get("moves", {}), p.get("top", {}))
        for mode, real in p.get("cruise", {}).items():
            key = f"profile.cruise.{mode}"
            if self.expect(mode == "swim" and mode in p.get("moves", {}), key, "only for a mode swim of profile.moves"):
                self.expect(isinstance(real, (int, float)) and 0 < real < p.get("top", {}).get(mode, math.inf), key,
                            "expected m/s, below its top speed")
        self.check_wings(p.get("wings"), "fly" in p.get("moves", {}))
        self.check_endurance(p.get("endurance", {}), "run" in p.get("moves", {}).get("ground", {}))
        if "dive" in p:
            self.expect(isinstance(p["dive"], (int, float)) and p["dive"] > 0, "profile.dive", "the length of a real dive in seconds")
            self.expect(air_below(self.plan, self.vocab) is not None, "profile.dive",
                        "for an animal that comes up for air: a surface behaviour that starts on air_below")
        for mode in p.get("escape", []):
            self.expect(mode in p.get("moves", {}), f"profile.escape.{mode}", "not a mode of profile.moves")
        forms = p.get("forms", {})
        if "young" in forms:
            self.error("profile.forms.young", "the young are described in profile.young only")
        for form in self.card.forms - {"young"} - set(forms):
            self.error(f"profile.forms.{form}", "the card has this form; state what differs ({} if nothing)")
        for form, f in forms.items():
            if form == "young":
                continue
            key = f"profile.forms.{form}"
            if not self.expect(form in self.card.forms, key, "not a form of the card"):
                continue
            for k in set(f) - FORM_KEYS:
                self.error(f"{key}.{k}", "a form may set only sex, mass, defence and bold")
            self.check_in(f"{key}.sex", [f["sex"]] if "sex" in f else [], "sex")
            self.check_in(f"{key}.defence", f.get("defence", []), "defence")
            if "mass" in f:
                self.check_mass(f"{key}.mass", f["mass"])
        young = p.get("young", {})
        if "young" in p:
            for k in {"mass", "months"} - set(young):
                self.error(f"profile.young.{k}", "missing")
            care = young.get("care", "follow")
            if self.expect(care in YOUNG_CARE, "profile.young.care", "follow, carried or none"):
                if care == "none":
                    self.expect("follows" not in young, "profile.young.follows", "young on their own have no parent to follow")
                elif "follows" not in young:
                    self.error("profile.young.follows", "missing: the form that cares for it")
            for k in set(young) - YOUNG_KEYS:
                self.error(f"profile.young.{k}", "not a field of young")
            if "mass" in young:
                self.check_mass("profile.young.mass", young["mass"])
            if "follows" in young:
                self.expect(young["follows"] in {"main"} | self.card.forms - {"young"}, "profile.young.follows", "the form that cares for it: main or a form of the card")
            self.check_in("profile.young.defence", young.get("defence", []), "defence")
            if "stay_in" in young:
                zones = young["stay_in"]
                self.expect(isinstance(zones, list) and zones and set(zones) <= WATER_ZONES, "profile.young.stay_in",
                            f"expected zones of water: {', '.join(sorted(WATER_ZONES))}")
                self.expect(care == "none", "profile.young.stay_in", 'only young on their own (care = "none") live elsewhere than the grown')
                self.expect("swim" in p.get("moves", {}), "profile.young.stay_in", "needs a gait in profile.moves.swim")

    def check_moves(self, moves, top):
        """Each gait is played; each mode's fastest gait is its real top speed scaled (the [speed] rule)."""
        gaits = self.card.of("gait")
        for mode in set(top) - set(moves):
            self.error(f"profile.top.{mode}", "not a mode of profile.moves")
        for mode, speeds in moves.items():
            key = f"profile.moves.{mode}"
            if not self.expect(mode in self.vocab.mode_zone, key, f"{mode!r} is not a movement mode"):
                continue
            if not self.expect(isinstance(speeds, dict) and speeds, key, "needs at least one gait and its speed"):
                continue
            for gait, speed in speeds.items():
                if self.expect(gait in gaits, f"{key}.{gait}", "not a gait of the play data"):
                    self.played.add(gait)
                self.expect(isinstance(speed, (int, float)) and speed > 0, f"{key}.{gait}", "speed must be blocks per second")
            rising = [speeds[g] for g in self.vocab.speed["rising"] if g in speeds]
            self.expect(rising == sorted(rising), key, f"{', '.join(self.vocab.speed['rising'])} must rise in speed")
            real = top.get(mode)
            if not self.expect(isinstance(real, (int, float)) and real > 0, f"profile.top.{mode}", "the real top speed in m/s is missing"):
                continue
            gait, speed = max(speeds.items(), key=lambda gs: gs[1])
            expected = self.vocab.game_speed(real, mode)
            self.expect(abs(speed - expected) <= self.vocab.speed["tolerance"] * expected, f"{key}.{gait}",
                        f"the top gait is {speed}; {real} m/s scales to {expected:.2f}")

    def check_wings(self, wings, flies):
        """What a flier's flight is worked out from, with its mass (docs/behaviour/working/flight.md)."""
        if not self.expect(flies == (wings is not None), "profile.wings", "for an animal with profile.moves.fly, and only for it"):
            return
        if wings is None:
            return
        for key, meaning in WING_NUMBERS.items():
            value = wings.get(key)
            self.expect(isinstance(value, (int, float)) and value > 0, f"profile.wings.{key}", f"{meaning}, a positive number")
        self.expect(wings.get("style") in WING_STYLES, "profile.wings.style", " or ".join(sorted(WING_STYLES)))
        for key in set(wings) - set(WING_NUMBERS) - {"style"}:
            self.error(f"profile.wings.{key}", "not a field of wings")

    def check_endurance(self, endurance, runs):
        """Its own figures where the usual ones do not fit (style/profile.toml, [endurance.*])."""
        self.expect(runs or not endurance, "profile.endurance", "only for an animal with profile.moves.ground.run")
        for key, value in endurance.items():
            if self.expect(key in ENDURANCE_NUMBERS, f"profile.endurance.{key}", "not a field of endurance"):
                most, meaning = ENDURANCE_NUMBERS[key]
                self.expect(isinstance(value, (int, float)) and 0 < value <= most
                            and (key != "drop" or isinstance(value, int)), f"profile.endurance.{key}", meaning)

    def check_mass(self, key, mass):
        self.expect(isinstance(mass, (int, float)) and mass > 0, key, "kilograms, a positive number")

    def check_fraction(self, key, value):
        return self.expect(isinstance(value, (int, float)) and 0 <= value <= 1, key, "a number from 0 to 1")

    def check_in(self, key, names, part, table=None):
        table = self.vocab.profile.get(part, {}) if table is None else table
        ok = True
        for name in names:
            if name not in table:
                self.error(key, f"{name!r} is not in the vocabulary")
                ok = False
        return ok

    def check_diet(self, diet):
        if not diet:
            self.error("diet", "missing: a plan eats something")
        for i, d in enumerate(diet):
            key = f"diet[{i}]"
            if "source" in d:
                self.expect(d["source"] in self.vocab.sources, key, f"{d['source']!r} is not in style/sources.toml")
                for k in set(d) - {"source", "where"}:
                    self.error(f"{key}.{k}", "a source entry has only source and where")
            elif d.get("takes") == "animal":
                for k in {"mass", "where", "how"} - set(d):
                    self.error(f"{key}.{k}", "missing")
                for k in set(d) - {"takes", "mass", "where", "how", "never", "prefers", "own_species"}:
                    self.error(f"{key}.{k}", "not a field of an animal diet")
                if "ground" not in self.plan.get("profile", {}).get("moves", {}):
                    for z in {"ground", "shallows"} & set(d.get("where", [])):
                        self.error(f"{key}.where", f"{z}: it has no ground mode, so it cannot take what stands there")
                m = d.get("mass")
                self.expect(isinstance(m, list) and len(m) == 2 and 0 < m[0] < m[1], f"{key}.mass", "[least, most] kilograms")
                self.check_in(f"{key}.how", [d.get("how")], "how")
                for r, entries in (("never", d.get("never", [])), ("prefers", d.get("prefers", []))):
                    for e in entries:
                        self.check_selector(f"{key}.{r}", e)
            else:
                self.error(key, "either source = <source> or takes = \"animal\"")
            self.check_in(f"{key}.where", d.get("where", []), None, self.vocab.zones)

    def check_selector(self, key, e):
        if not self.expect(isinstance(e, dict) and len(e) == 1, key, "one of { mob }, { kind }, { defence }, { archetype }; mob may be \"player\""):
            return
        (k, v), = e.items()
        if k == "mob":
            self.expect(v == "player" or (self.root / "mobs" / v).is_dir(), key, f"no mob {v!r} (or \"player\")")
        elif k in ("kind", "defence"):
            self.check_in(key, [v], k)
        elif k == "archetype":
            self.expect(v in self.vocab.archetypes, key, f"{v!r} is not an archetype")
        else:
            self.error(key, f"{k!r}: one of mob, kind, defence, archetype")

    # Behaviours

    def check_behaviour(self, key, b):
        tname = b.get("template")
        if tname is None:
            if not self.expect("steps" in b, key, "needs a template or steps"):
                return
            template = {"slots": {}, "numbers": {}, "names": {}, "flags": {}, "state": None}
        else:
            if not self.expect(tname in self.vocab.templates, f"{key}.template", f"{tname!r} is not in style/templates.toml"):
                return
            template = self.vocab.templates[tname]
        slots, numbers, names = template.get("slots", {}), template.get("numbers", {}), template.get("names", {})
        flags = template.get("flags", {})
        for k in set(b) - COMMON_KEYS - set(slots) - set(numbers) - set(names) - set(flags):
            self.error(f"{key}.{k}", f"not a key of the template {tname}")
        for slot, spec in slots.items():
            if slot in b:
                self.check_slot(f"{key}.{slot}", b[slot], spec["takes"])
                if "mark" in spec:
                    self.check_mark(f"{key}.{slot}", b[slot], spec["mark"], b.get("harmless") is True)
                for n in spec.get("needs", []):
                    self.expect(n in b, f"{key}.{n}", f"needed with the slot {slot}")
            elif spec["required"]:
                self.error(f"{key}.{slot}", f"the template {tname} needs this slot filled")
        for n, default in numbers.items():
            if n in b:
                self.check_number(f"{key}.{n}", b[n], default)
        for n, vocab in names.items():
            if n in b:
                self.check_name(f"{key}.{n}", b[n], vocab)
        for n in flags:
            if n in b:
                self.expect(isinstance(b[n], bool), f"{key}.{n}", "true or false")
        for n in template.get("needs", []):
            if n not in b:
                self.error(f"{key}.{n}", f"the template {tname} needs this")
        if "state" in b:
            self.check_state(f"{key}.state", b["state"], set(slots))
        for c in ("starts", "ends"):
            if c in b:
                self.check_condition(f"{key}.{c}", b[c])
        if "sends" in b and b["sends"] != "":
            self.expect(b["sends"] in self.vocab.signals, f"{key}.sends", f"{b['sends']!r} is not in style/signals.toml")
        if "wake" in b:
            self.expect(b["wake"] in WAKES, f"{key}.wake", "release or hurry")
        if "wake_above" in b:
            self.check_fraction(f"{key}.wake_above", b["wake_above"])
        for i, step in enumerate(b.get("steps", [])):
            self.check_slot(f"{key}.steps[{i}]", step, ["action", "gesture", "gait"])

    def check_slot(self, key, value, takes, card=True):
        if not self.expect(isinstance(value, dict), key, "a table: { action }, { gesture } or { gait }"):
            return
        for k in set(value) - SLOT_KEYS:
            self.error(f"{key}.{k}", "a slot has action, gesture, gait and until")
        kinds = [k for k in ("action", "gesture", "gait") if k in value]
        if not self.expect(kinds, key, "names no action, gesture or gait"):
            return
        main = kinds[0]
        if not self.expect(main in takes, key, f"takes {' or '.join(takes)}, not {main}"):
            return
        if kinds[1:] not in ([], ["gait"]) or (main != "action" and len(kinds) > 1):
            self.error(key, "one action, gesture or gait; an action may add a gait")
        if card:
            for kind in kinds:
                name = value[kind]
                clip = self.card.clips.get(name)
                if self.expect(clip is not None and clip["play"] == kind, f"{key}.{kind}", f"{name!r} is not a {kind} of the play data"):
                    self.played.add(name)
            if main == "action" and "gait" in value and value["action"] in self.card.clips:
                allowed = self.card.clips[value["action"]].get("with", [])
                self.expect(value["gait"] in allowed, f"{key}.gait", f"{value['action']} allows only {allowed or 'no gait'}")
        if "until" in value:
            self.check_condition(f"{key}.until", value["until"])

    def check_mark(self, key, slot, mark, harmless):
        """A blow lands at a mark of its clip: without one it would do nothing, unseen."""
        name = slot.get("action") if isinstance(slot, dict) else None
        if name not in self.card.clips:
            return
        marked = mark in self.card.clips[name].get("marks", {})
        if harmless:
            self.expect(not marked, f"{key}.action", f"{name!r} has a mark {mark!r}, so it does damage: not harmless")
        else:
            self.expect(marked, f"{key}.action", f"{name!r} has no mark {mark!r}, so its blow would do no damage: give the "
                        f"clip marks = {{ {mark} = <seconds> }} in [play] of mob.toml, or say harmless = true")

    def check_number(self, key, value, default):
        if isinstance(value, list):
            self.expect(len(value) == 2 and all(isinstance(v, (int, float)) for v in value) and value[0] <= value[1], key, "[least, most]")
        else:
            self.expect(isinstance(value, (int, float)) and not isinstance(value, bool), key, "a number or [least, most]")

    def check_name(self, key, value, vocab):
        if vocab == "zones":
            for z in value if isinstance(value, list) else [value]:
                self.expect(z in self.vocab.zones, key, f"{z!r} is not a zone")
        elif vocab == "interaction":
            self.expect(value in self.interactions, key, f"no [[interaction]] named {value!r}")
        else:
            table = {"source": self.vocab.sources, "place": self.vocab.places, "zone": self.vocab.zones}[vocab]
            self.expect(value in table, key, f"{value!r} is not a {vocab}")

    def check_state(self, key, state, slots):
        states = self.vocab.profile["state"]
        if isinstance(state, str):
            self.expect(state in states, key, f"{state!r} is not a public state")
            return
        for k, v in state.items():
            self.expect(k in slots | PHASES | {"stay"}, f"{key}.{k}", "keyed by a slot or a phase (in, hold, out)")
            self.expect(v in states, f"{key}.{k}", f"{v!r} is not a public state")

    def check_condition(self, key, cond):
        if not self.expect(isinstance(cond, dict) and cond, key, "a table of tests"):
            return
        for test, arg in cond.items():
            k = f"{key}.{test}"
            if test in ("any", "all"):
                if self.expect(isinstance(arg, list) and arg, k, "a list of conditions"):
                    for i, c in enumerate(arg):
                        self.check_condition(f"{k}[{i}]", c)
            elif test == "not":
                self.check_condition(k, arg)
            elif test == "with_young" and self.plan.get("profile", {}).get("young", {}).get("care") == "none":
                self.error(k, "its young are on their own (profile.young.care = none)")
            elif self.expect(test in self.vocab.conditions, k, "not in style/conditions.toml"):
                self.check_argument(k, arg, self.vocab.conditions[test]["takes"])

    def check_argument(self, key, arg, takes):
        number = isinstance(arg, (int, float)) and not isinstance(arg, bool)
        names = {"signal": self.vocab.signals, "zone": self.vocab.zones, "place": self.vocab.places,
                 "state": self.vocab.profile["state"], "season": self.seasons, "sex": self.vocab.profile["sex"],
                 "behaviour": self.behaviours, "form": self.card.forms | {"main", "young"},
                 "alarm_kind": ALARM_KINDS, "time_of_day": TIMES_OF_DAY, "phase": PHASES}
        if takes == "fraction":
            self.check_fraction(key, arg)
        elif takes in ("blocks", "seconds", "minutes"):
            self.expect(number and arg >= 0, key, f"{takes}, a number")
        elif takes == "seconds_range":
            self.check_number(key, arg if isinstance(arg, list) else None, None)
        elif takes == "true":
            self.expect(arg is True, key, "true")
        elif takes == "place_distance":
            ok = isinstance(arg, dict) and set(arg) == {"place", "blocks"}
            if self.expect(ok, key, "{ place, blocks }"):
                self.expect(arg["place"] in self.vocab.places, key, f"{arg['place']!r} is not a place")
        else:
            self.expect(arg in names[takes], key, f"{arg!r} is not a {takes}")

    # The player as owner

    def check_owner(self, o):
        for k in set(o) - OWNER_KEYS:
            self.error(f"owner.{k}", f"one of {', '.join(sorted(OWNER_KEYS))}")
        tame = o.get("tame", {})
        by = tame.get("by")
        if "tame" in o and self.expect(by in self.vocab.owner["tame"], "owner.tame.by", f"{by!r} is not in style/owner.toml"):
            for k in set(tame) - {"by", "items", "chance"}:
                self.error(f"owner.tame.{k}", "tame has by, items and chance")
            if self.vocab.owner["tame"][by]["items"]:
                self.check_items("owner.tame.items", tame.get("items"))
            else:
                self.expect("items" not in tame and "chance" not in tame, "owner.tame", f"tamed by {by}: no items or chance")
            if "chance" in tame:
                self.check_fraction("owner.tame.chance", tame["chance"])
        if "refuse" in o:
            self.expect(by in ("ride", "never"), "owner.refuse", "only with tame.by ride or never")
            self.check_slot("owner.refuse", o["refuse"], ["action"])
        for k in OWNER_TAMED & set(o):
            self.expect(by not in (None, "never"), f"owner.{k}", "only for a mob that can be tamed")
        if "tempt" in o:
            self.check_items("owner.tempt", o["tempt"])
        breed = o.get("breed", {})
        if "breed" in o:
            for k in set(breed) - {"items", "tamed"}:
                self.error(f"owner.breed.{k}", "breed has items and tamed")
            self.check_items("owner.breed.items", breed.get("items"))
            if breed.get("tamed"):
                self.expect(by not in (None, "never"), "owner.breed.tamed", "only for a mob that can be tamed")
        for k in ("lead", "dye", "defends_owner"):
            if k in o:
                self.expect(isinstance(o[k], bool), f"owner.{k}", "true or false")
        ride = o.get("ride", {})
        if "ride" in o:
            for k in set(ride) - {"seats", "saddle", "jump", "sprint"}:
                self.error(f"owner.ride.{k}", "ride has seats, saddle, jump and sprint")
            seats = ride.get("seats", 1)
            self.expect(isinstance(seats, int) and not isinstance(seats, bool) and seats >= 1, "owner.ride.seats", "a whole number, 1 or more")
            if "saddle" in ride:
                self.expect(isinstance(ride["saddle"], bool), "owner.ride.saddle", "true or false")
            for slot in ("jump", "sprint"):
                if slot in ride:
                    self.check_slot(f"owner.ride.{slot}", ride[slot], ["action"])
        if "carry" in o:
            self.expect("ride" in o, "owner.carry", "only for a mob that is ridden")
            self.check_in("owner.carry", o["carry"], None, self.vocab.owner["carry"])
        for name, slot in o.get("commands", {}).items():
            if self.expect(name in self.vocab.owner["command"], f"owner.commands.{name}", "not a command of style/owner.toml"):
                self.check_slot(f"owner.commands.{name}", slot, ["action"])
        for k in ("shoulder", "greet"):
            if k in o:
                self.check_slot(f"owner.{k}", o[k], ["action"])
        for i, y in enumerate(o.get("yield", [])):
            key = f"owner.yield[{i}]"
            for k in {"item", "by"} - set(y):
                self.error(f"{key}.{k}", "missing")
            for k in set(y) - {"item", "by", "regrows"}:
                self.error(f"{key}.{k}", "a yield has item, by and regrows")
            self.check_items(key, [y[k] for k in ("item", "by") if k in y])
            if "regrows" in y:
                self.check_in(f"{key}.regrows", [y["regrows"]], None, self.vocab.owner["regrow"])

    def check_items(self, key, items):
        if not self.expect(isinstance(items, list) and items, key, "a list of item ids"):
            return
        for item in items:
            self.expect(isinstance(item, str) and ITEM_ID.fullmatch(item), key, f"{item!r} is not an item id (minecraft:wheat)")

    # Sounds, reactions, interactions, wishes

    def check_sounds(self, sounds):
        for kind, s in sounds.items():
            key = f"sounds.{kind}"
            if not self.expect(kind in self.vocab.sounds, key, "not in style/sounds.toml"):
                continue
            for k in set(s) - {"how", "clip", "signal", "loud"}:
                self.error(f"{key}.{k}", "a sound has how, clip, signal and loud (its moment is the clip's mark sound)")
            self.expect("how" in s, f"{key}.how", "missing")
            if "clip" in s:
                clip = self.card.clips.get(s["clip"])
                if self.expect(clip is not None, f"{key}.clip", f"{s['clip']!r} is not a clip of the play data"):
                    if "sound" not in clip.get("marks", {}):
                        self.warn(f"{key}.clip", f"{s['clip']} has no mark sound yet; it sounds at the clip's start")
            if "signal" in s and s["signal"] != "":
                self.expect(s["signal"] in self.vocab.signals, f"{key}.signal", f"{s['signal']!r} is not a signal")
            if "loud" in s:
                self.expect(s["loud"] in LOUD, f"{key}.loud", "quiet, normal, loud or far")

    def check_reactions(self, reactions):
        for signal, table in reactions.items():
            key = f"reactions.{signal}"
            if not self.expect(signal in self.vocab.signals, key, "not a signal"):
                continue
            for relation, reaction in table.items():
                self.expect(relation in RELATIONS, f"{key}.{relation}", "not a relation")
                self.expect(reaction in self.vocab.reactions, f"{key}.{relation}", f"{reaction!r} is not a reaction")

    def check_interaction(self, key, inter):
        for k in {"name", "other", "steps"} - set(inter):
            self.error(f"{key}.{k}", "missing")
        for k in set(inter) - {"name", "other", "steps", "state"}:
            self.error(f"{key}.{k}", "an interaction has name, other, steps and state")
        other = inter.get("other", {})
        for k in set(other) - OTHER_KEYS:
            self.error(f"{key}.other.{k}", f"one of {', '.join(sorted(OTHER_KEYS))}")
        same = other.get("same_species", False)
        if "state" in inter:
            self.check_state(f"{key}.state", inter["state"], set())
        for i, step in enumerate(inter.get("steps", [])):
            k = f"{key}.steps[{i}]"
            roles = set(step) - {"until"}
            if not self.expect(roles and roles <= ROLES, k, "names one or more roles: self, other, both, lighter, heavier"):
                continue
            for role in roles:
                self.check_slot(f"{k}.{role}", step[role], ["action", "gesture", "gait"], card=role == "self" or same)
            if "until" in step:
                self.check_condition(f"{k}.until", step["until"])

    def check_wishes(self, plan):
        names = set()
        for i, w in enumerate(plan.get("wish", [])):
            key = f"wish[{i}]"
            for k in {"name", "with", "what"} - set(w):
                self.error(f"{key}.{k}", "missing")
            if w.get("name") in names:
                self.error(f"{key}.name", "used twice")
            names.add(w.get("name"))
            if "with" in w:
                self.check_target(f"{key}.with", w["with"])
        for i, a in enumerate(plan.get("answer", [])):
            key = f"answer[{i}]"
            for k in {"wish", "taken", "how"} - set(a):
                self.error(f"{key}.{k}", "missing")
            mob, _, name = str(a.get("wish", "")).partition(".")
            wishes = self.mobs.get(mob, {}).get("wish", [])
            self.expect(any(w.get("name") == name for w in wishes), f"{key}.wish", f"no wish {a.get('wish')!r} (write <mob>.<wish name>)")

    def check_target(self, key, target):
        if not self.expect(isinstance(target, dict) and len(target) == 1, key, "one of { mob }, { kind }, { archetype }"):
            return
        (k, v), = target.items()
        if k == "mob":
            self.expect((self.root / "mobs" / v).is_dir(), key, f"no mob {v!r}")
        elif k == "kind":
            self.check_in(key, [v], "kind")
        elif k == "archetype":
            self.expect(v in self.vocab.archetypes, key, f"{v!r} is not an archetype")
        else:
            self.error(key, f"{k!r}: one of mob, kind, archetype")

    def check_coverage(self):
        winged = "wings" in self.plan.get("profile", {})
        for name, clip in sorted(self.card.clips.items()):
            if (clip["play"] in ("action", "gesture") and "every" not in clip and name not in self.played
                    and not (winged and name in FLIGHT_ACTIONS)):
                self.warn(f"clip {name}", f"the card's {clip['play']} {name} is played by no behaviour")
            if clip["play"] == "gait" and name not in self.played and not (winged and name in FLIGHT_GAITS):
                self.warn(f"clip {name}", f"the gait {name} is in no profile.moves")


def check(root, ids):
    vocab = Vocab(root)
    all_ids = plan_ids(root)
    mobs = {m: load_toml(root / "mobs" / m / "behaviour.toml") for m in all_ids if _parses(root, m)}
    problems = []
    for mob in ids or all_ids:
        if not (root / "mobs" / mob / "behaviour.toml").exists():
            problems.append(("error", f"mobs/{mob}", "", "has no behaviour.toml"))
            continue
        problems += Checker(root, vocab, mob, mobs).run()
    return problems


def _parses(root, mob):
    try:
        load_toml(root / "mobs" / mob / "behaviour.toml")
        return True
    except tomllib.TOMLDecodeError:
        return False


# The derived food web (design.md#4)

class Row:
    """One row of the food web: a mob's form, its young, or the player."""

    def __init__(self, species, form, mass, defence, zones, speeds, kinds, social, diet, bold, escape=frozenset()):
        self.species, self.form, self.mass, self.defence = species, form, mass, defence
        self.zones, self.speeds, self.kinds, self.social, self.diet, self.bold = zones, speeds, kinds, social, diet, bold
        self.escape = escape          # zones it reaches only for a short escape (profile.escape)

    @property
    def name(self):
        return self.species if self.form == "main" else f"{self.species}.{self.form}"


def forms_of_sex(profile, sex):
    """The forms `sex_is` holds for, as names a mob knows itself by ("main" or a card form). A form without a sex
    of its own has the main one's; "any", where the card does not tell sexes apart, matches both. Never the young."""
    sexes = {"main": profile["sex"]} | {f: t.get("sex", profile["sex"]) for f, t in profile.get("forms", {}).items()}
    return {form for form, own in sexes.items() if own in (sex, "any")}


def zones_of(profile, vocab):
    return {vocab.mode_zone[m] for m in profile.get("moves", {}) if m in vocab.mode_zone} | set(profile.get("zones", []))


def top_speeds(profile):
    return {mode: max(gaits.values()) for mode, gaits in profile.get("moves", {}).items() if gaits}


def rows_of(species, plan, vocab):
    p = plan.get("profile", {})
    zones, speeds = zones_of(p, vocab), top_speeds(p)
    social, kinds, diet = p.get("social", {}).get("form", "alone"), p.get("kinds", []), plan.get("diet", [])
    escape = {vocab.mode_zone[m] for m in p.get("escape", []) if m in vocab.mode_zone}
    rows = [Row(species, "main", p.get("mass", 0), p.get("defence", []), zones, speeds, kinds, social, diet,
                p.get("bold", 0.5), escape)]
    for form, f in p.get("forms", {}).items():
        rows.append(Row(species, form, f.get("mass", p.get("mass", 0)), f.get("defence", p.get("defence", [])),
                        zones, speeds, kinds, social, diet, f.get("bold", p.get("bold", 0.5)), escape))
    young = p.get("young")
    if young:
        rows.append(Row(species, "young", young.get("mass", 0), young.get("defence", []), zones,
                        {m: s * YOUNG_SPEED for m, s in speeds.items()}, kinds, social, [], young.get("bold", 0.1), escape))
    return rows


def player_row(vocab):
    p = vocab.profile["player"]
    return Row("player", "main", p["mass"], p["defence"], zones_of(p, vocab), top_speeds(p), p["kinds"],
               p["social"]["form"], p["diet"], p["bold"])


def zone_mode(zone, vocab):
    return {z: m for m, z in vocab.mode_zone.items()}.get(zone) or ZONE_MODE.get(zone)


def catches(a, b, d, zone, vocab):
    """Whether hunter row a takes prey row b in this zone by its diet entry d's `how`."""
    how = d["how"]
    if zone == "burrow":
        return how == "dig"
    if how in ("strike", "shoot", "dig"):
        return how != "dig"
    if how == "stoop":
        return "fly" in a.speeds and zone in ("ground", "shallows", "water")
    mode = zone_mode(zone, vocab)
    mine, theirs = a.speeds.get(mode, 0), b.speeds.get(mode, 0)
    if zone == "shallows" and how == "ambush":
        mine = max(mine, a.speeds.get("swim", 0))     # it lunges from the water at what stands at the edge
    if mine == 0:
        return False
    if how == "ambush":
        return mine >= 0.5 * theirs
    if "air" in b.zones - b.escape and "air" not in a.zones - a.escape:
        return False                      # a flier takes off from a hunter that runs it down
    # Steep rock is walked: there the ground itself decides who gets away.
    refuge = (b.zones & REFUGE_ZONES) - {"cliff"} - b.escape - (a.zones - a.escape)
    need = {"rush": 0.8, "pursuit": 1.0}[how]
    return mine >= (1.5 if refuge else need) * theirs


def matches(selector, b, archetypes):
    (k, v), = selector.items()
    return {"mob": b.species == v, "kind": v in b.kinds, "defence": v in b.defence,
            "archetype": archetypes.get(b.species) == v}[k]


def take(a, b, vocab, archetypes):
    """How hunter row a can take prey row b: None, or (how, zones caught in, zones in range, grade)."""
    best = None
    for d in a.diet:
        if d.get("takes") != "animal":
            continue
        if b.species == a.species and not d.get("own_species"):
            continue
        lo, hi = d["mass"]
        if not lo <= b.mass <= hi or any(matches(s, b, archetypes) for s in d.get("never", [])):
            continue
        reach = (set(d["where"]) | ({"burrow"} if d["how"] == "dig" else set())) & b.zones
        if not reach:
            continue
        caught = sorted(z for z in reach if catches(a, b, d, z, vocab))
        appeal = own_appeal(b, vocab)
        if b.mass > a.mass:
            appeal *= 0.5
        if any(matches(s, b, archetypes) for s in d.get("prefers", [])):
            appeal = min(1.0, appeal * 1.5)
        # a short escape flight costs a chasing hunter one grade; an ambush is over before it
        worse = d["how"] in ("rush", "pursuit") and bool(b.escape - (a.zones - a.escape))
        found = (caught, appeal, (d["how"], caught, sorted(reach), grade(appeal, worse)))
        if best is None or found[:2] > best[:2]:
            best = found
    return best and best[2]


def own_appeal(b, vocab):
    """What prey row b's defences and group leave of its appeal to any hunter (HuntRoutine.Profile's appeal)."""
    appeal = 1.0
    for defence in b.defence:
        appeal *= vocab.profile["defence"][defence]["appeal"]
    if b.social in GROUPED:
        appeal *= 0.8
    return appeal


def grade(appeal, worse=False):
    """The appeal as a word; `worse` gives the next lower one."""
    i = 0 if appeal >= 0.4 else 1 if appeal >= 0.15 else 2
    return GRADES[min(i + worse, len(GRADES) - 1)]


def web_rows(root, vocab):
    plans = {m: load_toml(root / "mobs" / m / "behaviour.toml") for m in plan_ids(root)}
    rows = [r for m, plan in plans.items() for r in rows_of(m, plan, vocab)] + [player_row(vocab)]
    archetypes = {m: plan.get("archetype") for m, plan in plans.items()}
    return plans, rows, archetypes


def web(root):
    vocab = Vocab(root)
    plans, rows, archetypes = web_rows(root, vocab)
    hunters = [r for r in rows if r.form == "main" and any(d.get("takes") == "animal" for d in r.diet)]
    out = ["| Prey row (kg) | " + " | ".join(h.name for h in hunters) + " |",
           "|---|" + "---|" * len(hunters)]
    odd = []
    for b in rows:
        cells = []
        for a in hunters:
            t = take(a, b, vocab, archetypes)
            if t is None:
                cells.append("-")
                continue
            how, caught, reach, word = t
            cells.append(f"{how}, {word} ({', '.join(caught)})" if caught else f"never caught ({', '.join(reach)})")
            odd += odd_pair(a, b, t, rows, vocab, archetypes)
        out.append(f"| {b.name} ({b.mass:g}) | " + " | ".join(cells) + " |")
    for a in hunters:
        if not any(take(a, b, vocab, archetypes) for b in rows):
            odd.append(f"{a.name} can take no row of any plan")
    out += ["", "Odd pairs (rules: a pair in range that is never caught; prey heavier than the hunter with "
            "appeal yes; a carnivore as prey; two that can take each other; a hunter that takes the player; "
            "a hunter that takes nothing):", ""]
    out += [f"- {line}" for line in odd] or ["- none"]
    return "\n".join(out)


def odd_pair(a, b, t, rows, vocab, archetypes):
    how, caught, reach, word = t
    lines = []
    if not caught:
        lines.append(f"{a.name} takes {b.name} by mass and zone ({', '.join(reach)}) but never catches it by {how}")
        return lines
    if b.mass > a.mass and word == "yes":
        lines.append(f"{a.name} takes {b.name}, heavier than itself, with appeal yes")
    if "carnivore" in b.kinds and a.species != "player":
        lines.append(f"{a.name} takes {b.name}, a carnivore")
    if b.form == "main" and a.species < b.species and any(
            r.species == b.species and take(r, a, vocab, archetypes) for r in rows if r.form == "main"):
        lines.append(f"{a.name} and {b.name} can take each other")
    if b.species == "player":
        lines.append(f"{a.name} takes the player ({how}, {word})")
    return lines


# The wish ledger (design.md#10)

def wishes(root):
    vocab = Vocab(root)
    plans = {m: load_toml(root / "mobs" / m / "behaviour.toml") for m in plan_ids(root)}
    answers = {a["wish"]: (m, a) for m, p in plans.items() for a in p.get("answer", [])}
    by_target = {}
    for mob, plan in plans.items():
        for w in plan.get("wish", []):
            (k, v), = w["with"].items()
            by_target.setdefault((k, v), []).append((mob, w))
    out = []
    for (k, v), items in sorted(by_target.items()):
        fits = sorted(m for m, p in plans.items() if
                      (k == "mob" and m == v) or (k == "archetype" and p.get("archetype") == v)
                      or (k == "kind" and v in p.get("profile", {}).get("kinds", [])))
        out.append(f"## {k} {v}: fits {', '.join(fits) or 'no plan yet'}")
        out.append("")
        for mob, w in items:
            ref = f"{mob}.{w['name']}"
            answer = answers.get(ref)
            state = f"answered by {answer[0]}: {'taken up' if answer[1]['taken'] else 'not taken up'}, {answer[1]['how']}" if answer else "open"
            out.append(f"- **{ref}**: {w['what']} ({state})")
        out.append("")
    return "\n".join(out).rstrip()


# Signals: who reacts by the default rules (design.md#5)

def signals_sent(plan, vocab):
    sent = {"distress": "hurt (the library)"}
    for name, b in merged_behaviours(plan, vocab).items():
        signal = b.get("sends", vocab.templates.get(b.get("template"), {}).get("sends", ""))
        if signal:
            sent.setdefault(signal, f"behaviour {name}")
    for kind, s in plan.get("sounds", {}).items():
        signal = s.get("signal", vocab.sounds.get(kind, {}).get("signal", ""))
        if signal:
            sent.setdefault(signal, f"sound {kind}")
    return sent


def can_take(hunter_rows, prey_rows, vocab, archetypes):
    return any((t := take(a, b, vocab, archetypes)) and t[1] for a in hunter_rows for b in prey_rows)


def eats_carrion(plan):
    return any(d.get("source") == "carrion" for d in plan.get("diet", []))


def relations(signal, s, sender, r, about, by_species, plans, vocab, archetypes):
    """Every relation the receiver r has to a signal of species s, sent by its rows `sender`, about
    species `about` (or None), in precedence order."""
    rows, found = by_species, []
    if about == r:
        found.append("about_me")
    elif about and can_take(rows[about], rows[r], vocab, archetypes):
        found.append("it_can_take_me")
    # noise is about nobody: its predator/prey relations are against the sender (owner, #383)
    elif signal == "noise" and r != s and can_take(sender, rows[r], vocab, archetypes):
        found.append("it_can_take_me")
    if signal == "food":
        if eats_carrion(plans.get(r, {})) or can_take(rows[r], sender, vocab, archetypes):
            found.append("eats_it")
    elif r != s and can_take(rows[r], sender, vocab, archetypes):
        found.append("i_can_take_it")
    if r == s:
        grouped = plans[r].get("profile", {}).get("social", {}).get("form") in GROUPED | {"pair"}
        found.append("group" if grouped else "kin")
    return found + ["other"]


def reaction_to(signal, relations_found, plan, vocab):
    """The plan's own reaction for the first relation it names, else the default's, else ignore."""
    own = plan.get("reactions", {}).get(signal, {})
    default = vocab.signals[signal]["reactions"]
    for table in (own, default):
        for rel in relations_found:
            if rel in table:
                return table[rel], rel
    return "ignore", relations_found[0]


def weighed(reaction, receiver, sender):
    heavier = receiver.mass > sender.mass
    if reaction == "come_if_heavier":
        return "comes (heavier)" if heavier else "stays away (not heavier)"
    if reaction == "give_way_or_answer":
        if heavier:
            return "answers (heavier)"
        # a bolder animal with a weapon of its own stands its ground (the skunk, the badger)
        armed = set(receiver.defence) - {"group"}
        if armed and receiver.bold >= sender.bold:
            return "answers (bolder, " + ", ".join(sorted(armed)) + ")"
        return "gives way (not heavier)"
    return reaction


def signals(root):
    vocab = Vocab(root)
    plans, rows, archetypes = web_rows(root, vocab)
    by_species = {}
    for row in rows:
        by_species.setdefault(row.species, []).append(row)
    out = ["| Sender, signal (from) | Receiver | Reaction (relation; about) |", "|---|---|---|"]
    for s, plan in plans.items():
        for signal, source in signals_sent(plan, vocab).items():
            # distress tells which row is caught: a calf's reads unlike a bull's
            senders = [[row] for row in by_species[s]] if signal == "distress" else [by_species[s]]
            for sender in senders:
                out += signal_rows(signal, source, s, sender, plans, by_species, vocab, archetypes)
    return "\n".join(out)


def signal_rows(signal, source, s, sender, plans, by_species, vocab, archetypes):
    about_kind = vocab.signals[signal]["about"]
    if about_kind in ("threat", "attacker"):
        abouts = [h for h in by_species if h != s and can_take(by_species[h], sender, vocab, archetypes)]
    elif about_kind == "target":
        abouts = [r for r in plans if r != s]
    else:
        abouts = [None]
    name = sender[0].name if len(sender) == 1 else s
    out = []
    for r, rplan in plans.items():
        found = {}
        for about in abouts:
            found_relations = relations(signal, s, sender, r, about, by_species, plans, vocab, archetypes)
            reaction, rel = reaction_to(signal, found_relations, rplan, vocab)
            reaction = weighed(reaction, by_species[r][0], sender[0])
            found.setdefault((reaction, rel), []).append(about or "-")
        text = "; ".join(f"{reaction} ({rel}; {', '.join(a)})" if a != ["-"] else f"{reaction} ({rel})"
                         for (reaction, rel), a in found.items() if reaction != "ignore")
        # the sender itself never receives its own signal: the same species means its other members
        receiver = f"{r} (others)" if r == s else r
        if text:
            out.append(f"| {name} {signal} ({source}) | {receiver} | {text} |")
    return out


# Speeds against the clips (plan-format.md#choosing-numbers)

def speeds(root):
    """Each mode's top gait with its real and game speed and the clip's natural speed, by playback factor."""
    vocab = Vocab(root)
    found = []
    for mob in plan_ids(root):
        p = load_toml(root / "mobs" / mob / "behaviour.toml").get("profile", {})
        card = Card(root / "mobs" / mob)
        for mode, gaits in p.get("moves", {}).items():
            gait, game = max(gaits.items(), key=lambda gs: gs[1])
            natural = card.natural_speed(gait)
            found.append((mob, mode, gait, p.get("top", {}).get(mode), game, natural, natural and game / natural))
    found.sort(key=lambda f: -(f[6] or 0))
    out = ["| Mob | Mode | Top gait | Real m/s | Game blocks/s | Natural | Factor |", "|---|---|---|---|---|---|---|"]
    for mob, mode, gait, real, game, natural, factor in found:
        # A wingbeat or glide makes no stride, so its clip keeps its own pace (owner, #253).
        rest = "exempt | - |" if mode == "fly" else f"{natural:.2f} | {factor:.1f} |" if natural else "- | - |"
        out.append(f"| {mob} | {mode} | {gait} | {real} | {game:g} | {rest}")
    return "\n".join(out)


def main(argv):
    if not argv or argv[0] not in ("check", "web", "wishes", "signals", "speeds"):
        print(__doc__.strip())
        return 2
    command, args = argv[0], argv[1:]
    if command == "check":
        problems = check(ROOT, args)
        for level, file, key, text in problems:
            print(f"{level}: {file} {key}: {text}")
        errors = sum(1 for p in problems if p[0] == "error")
        print(f"{len(args) or len(plan_ids(ROOT))} plans: {errors} errors, {len(problems) - errors} warnings")
        return 1 if errors else 0
    print({"web": web, "wishes": wishes, "signals": signals, "speeds": speeds}[command](ROOT))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
