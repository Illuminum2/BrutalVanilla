"""The lab's review, from the agent's side: python tools/lab.py state|notes|scenes ... (see --help).

The lab (game/lab, run with ./gradlew :lab:runClient) keeps its review in <game dir>/lab-review/: the tester's
answers, notes and ships in feedback.jsonl, the review's state now in state.json, and the agent's scenes, if any, in
scenes.json. This tool reads the first two and installs the third, checked with the lab's own rules.
"""
import argparse
import json
import re
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GAME_DIR = ROOT / "game" / "lab" / "run"
PLAYS = {
    "bison": ROOT / "mobs" / "bison" / "bison.play.json",
    "domestic_sheep": ROOT / "mobs" / "domestic_sheep" / "domestic_sheep.play.json",
    "plains_zebra": ROOT / "mobs" / "plains_zebra" / "plains_zebra.play.json",
    "red_deer": ROOT / "mobs" / "red_deer" / "red_deer.play.json",
}
FOLDER = "lab-review"
SEEN = "notes.seen"           # the agent's marker in the folder: how many feedback lines it has seen
WAIT_MINUTES = 1.5            # under the two minutes after which agent shells (Claude Code's) stop a command
NOTHING_YET = 3               # the exit code of a wait that timed out: nothing arrived, run it again
POLL_SECONDS = 0.5

# The lab's rules for a scene file (game/lab: Scene, Stage, Step); keep the two in step.
WORD = re.compile(r"[a-z0-9_.-]+")
SCENE_FIELDS = {"id", "title", "what", "mob", "stage", "setup", "questions", "camera"}
QUESTION_FIELDS = {"id", "text"}
CAMERAS = ["side", "front", "back", "above"]
PHASES = ["none", "in", "hold", "out", "hurried"]
STAND_IN_RANGE = 24  # Step.STAND_IN_RANGE: the farthest a stand-in is placed or walked
# piece: parameter: (default, least, most, step)
PIECES = {
    "pool": {"size": (5, 1, 21, 1), "depth": (1, 1, 2, 1)},
    "roof": {"height": (2, 1, 8, 0.5), "size": (5, 1, 21, 1)},
    "wall": {"distance": (4, 2, 11, 1), "length": (7, 1, 21, 1), "height": (2, 1, 6, 1)},
    "trees": {"count": (4, 1, 4, 1)},
    "slope": {"rise": (2, 1, 6, 1), "length": (6, 2, 9, 1)},
}


class SceneError(ValueError):
    """A scene file the lab would refuse; the message starts with where the problem is."""


def actions(mob: str = "bison") -> list[str]:
    """The species' actions, from its play data."""
    clips = json.loads(PLAYS[mob].read_text(encoding="utf-8"))["clips"]
    return [name for name, clip in clips.items() if clip.get("play") == "action"]


def gaits(mob: str = "bison") -> list[str]:
    """The species' gaits, from its play data."""
    clips = json.loads(PLAYS[mob].read_text(encoding="utf-8"))["clips"]
    return [name for name, clip in clips.items() if clip.get("play") == "gait"]


def check_scenes(text: str, where: str) -> list[dict]:
    """The scenes of a scene file, or SceneError for the first thing the lab would refuse."""
    try:
        scenes = json.loads(text)
    except json.JSONDecodeError as e:
        raise SceneError(f"{where}: not JSON: {e}") from e
    if not isinstance(scenes, list) or not scenes:
        raise SceneError(f"{where}: must be a list of at least one scene")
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
        mob = _word(scene, "mob", at) if "mob" in scene else "bison"
        if mob not in PLAYS:
            raise SceneError(f"{at}: unknown mob {mob}; mobs are {sorted(PLAYS)}")
        known = actions(mob)
        known_gaits = gaits(mob)
        for item, item_at in _list(scene, "stage", at, False):
            _piece(item, item_at)
        for item, item_at in _list(scene, "setup", at, False):
            if not isinstance(item, str) or not item.strip():
                raise SceneError(f"{item_at} must be a text")
            _step(item, item_at, known, known_gaits)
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


def _step(text: str, at: str, known: list[str], known_gaits: list[str]) -> None:
    words = text.split()
    verb, argument = words[0], words[1] if len(words) == 2 else ""
    if len(words) > 2:
        valid = False
    elif verb == "auto":
        valid = argument in ("day", "tired", "night", "morning", "idle", "live")
    elif verb == "expect":
        valid = argument in ("awake", "calm") or argument in known
    elif verb in ("threat", "neighbour", "approach", "retreat"):
        valid = _non_negative(argument) and 1 <= float(argument) <= STAND_IN_RANGE
    elif verb in ("hit", "remove"):
        valid = not argument
    elif verb in ("walk", "trot", "run"):
        valid = verb in known_gaits and (not argument or _non_negative(argument))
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
    print(f"Mob: action {mob['action']}, phase {mob['phase']}, gait {mob['gait']}, box {mob['boxHeight']}"
          + ("" if s["setUp"] else " (setting up)"))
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
    state = f"(mob: {mob['action']}, {mob['phase']}, {mob['gait']}, box {mob['boxHeight']})"
    where = entry["scene"] + (f"/{entry['question']}" if entry["question"] else "")
    if entry["kind"] == "ship":
        return f"{entry['time']} SHIPPED by {entry['player']}: the tester is done with this round."
    if entry["kind"] == "answer":
        return f"{entry['time']} {where}: {entry['answer'].upper()} to \"{entry['text']}\" {state}"
    about = f" on \"{entry['text']}\"" if entry["text"] else ""
    return f"{entry['time']} {where}: NOTE{about}: {entry['note']} {state}"


def scenes(folder: Path, file: str | None, default: bool) -> int:
    target = folder / "scenes.json"
    if default:
        if target.exists():
            target.unlink()
            print("Removed the agent's scenes: the lab goes back to its own within a second (a new round).")
        else:
            print("The lab already shows its own scenes.")
        return 0
    source = Path(file)
    text = source.read_text(encoding="utf-8")
    try:
        checked = check_scenes(text, source.name)
    except SceneError as e:
        print(f"Not installed: {e}")
        return 1
    folder.mkdir(parents=True, exist_ok=True)
    next_file = folder / "scenes.json.next"
    next_file.write_text(text, encoding="utf-8")
    next_file.replace(target)
    print(f"Installed {len(checked)} scenes as {target}: the lab picks them up within a second (a new round).")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="lab.py", description=__doc__.splitlines()[0])
    parser.add_argument("--game", type=Path, default=GAME_DIR, help=f"the lab's game directory (default {GAME_DIR})")
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("state", help="what the review shows now: scene, question, bison, counts, scene file")
    p = sub.add_parser("notes", help="the tester's answers, notes and ships not seen yet")
    p.add_argument("--wait", action="store_true", help="wait until one arrives (prints ARRIVED:)")
    p.add_argument("--timeout", type=float, default=WAIT_MINUTES,
                   help=f"with --wait: minutes (default {WAIT_MINUTES:g}); then NOTHING YET, exit {NOTHING_YET}")
    p = sub.add_parser("scenes", help="check a scene file and install it for the lab, or go back to the lab's own")
    group = p.add_mutually_exclusive_group(required=True)
    group.add_argument("file", nargs="?", help="the scene file to check and install")
    group.add_argument("--default", action="store_true", help="remove the installed file")
    args = parser.parse_args(argv)
    folder = args.game / FOLDER
    if args.command == "state":
        return state(folder)
    if args.command == "notes":
        return notes(folder, args.wait, args.timeout)
    return scenes(folder, args.file, args.default)


if __name__ == "__main__":
    sys.exit(main())
