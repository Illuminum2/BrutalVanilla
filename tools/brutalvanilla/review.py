"""The local review page and the reviewer's notes.

`python tools/assets.py review <id>` serves tools/review/ on 127.0.0.1 for any claimed mob
(mobs/<id>/mob.toml exists). Before there is a model the page shows the concept: a summary of
the card and behaviour.md, the reference images, and behaviour.md and idea.md in full on request.
Once the model exists, the page draws it in the browser with WebGL from the scene this server
computes (/api/scene: every cube's faces and world matrix, the texture, the framing of
`render.camera_view`; /api/frames: the cubes' matrices per frame of an animation, alone or with
what the game adds to it: the clip it plays over and the ambients, by the play data of play.py), so the
browser does no model maths and its camera matches `preview --camera`. The server's own renderer stays the
agent's tool: it looks up clicked points (/api/pick) and draws the views kept with notes; the page
shows its images only where WebGL is missing. Notes, stage approvals and Ship are kept in
mobs/<id>/review/notes.json; `python tools/assets.py notes <id>` reads them. The optional,
uncommitted review/de.json maps English texts the page shows to German. The agent's messages to the
reviewer (`notes --ask`) are in the uncommitted review/messages.json, in the reviewer's language,
and `notes --wait` touches the uncommitted review/waiting while it runs with nothing to hand over, so the
page can say whether the agent is waiting for the reviewer (listening) or working; approvals, Ship,
reopening and its confirm are taken only while it listens. What the last wait handed the agent is in the
uncommitted review/handling.json, so the page can say what the agent works on.

The agent may offer two options (`notes --options A B [--letters N M] --ask "..."`): two models in the mob's
folder, shown together in a dialog for the reviewer to take one or neither, each named by its letter (A and B
unless the agent names them). The open choice is the uncommitted review/choice.json; the answer becomes a note in
notes.json like any other.

The agent asks the reviewer questions on the page, never in the conversation (`notes --question ...` or
`--questions-file`): 1 to 4 at once, each single choice, multiple choice or free text. The open set is the
uncommitted review/questions.json and pops up over the page; the answers become a note in notes.json.

A note on a point of the model keeps the reviewer's view as an image (review/shots/, not
committed). A note also keeps where the reviewer was (the tab, the reference image enlarged or beside
the model, the texture sheet or a model beside), the animation's frame, whether it played, what it was
played over and whether its loop section was held, and which
build of the model it was written on, so `notes` can say when the model has been rebuilt since. Images the reviewer attaches to a note are kept in review/attachments/, never committed. Resolving it renders the same view from the current model and records how many
pixels changed, so an answer is checked against the picture it was asked on.

A note is a thread: the reviewer answers the agent's answer on the same note with further instructions, or
asks it to revert what it changed for the latest answer; each is a round of the note ('rounds'), answered by
the agent like the note itself. So the agent knows what it changed, the uncommitted review/source/ keeps a
copy of the mob's hand-written sources, and each answer records the unified diff since that copy in
review/changes/ (also uncommitted).

The page tells the server the language the reviewer has selected (EN or DE); it is kept in the uncommitted
review/language.json, and every command the agent runs states it.

The server reads and writes only inside mobs/<id>/ (the models, the card, the concept texts,
review/ and refs/) and tools/review/ (the page), reads the style/ files the card points into (the ramps,
the animation vocabulary), and runs nothing.
"""
import datetime
import difflib
import hashlib
import io
import json
import math
import os
import random
import re
import shutil
import threading
import time
import tomllib
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import urllib.error
import urllib.request
from urllib.parse import parse_qs, urlsplit

import numpy as np
from PIL import Image

from . import bbmodel, blocks, camera, check, geometry, items, play, preview, render, sketch, sprite, vanilla

MOB_ID = re.compile(r"^[a-z][a-z0-9]*(_[a-z0-9]+)*$")
MODEL_FILE = re.compile(r"^[a-z0-9_]+\.bbmodel$")
LOOK = re.compile(r"^([a-z0-9_]+\.bbmodel)(?::([a-z0-9]+(?:_[a-z0-9]+)*))?$")   # a model file, :coat for a coat
VARIANT = re.compile(r"^[a-z0-9]+(_[a-z0-9]+)*$")
REF_FILE = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_.-]*\.(png|jpg|jpeg|gif|webp)$")
SHOT_FILE = re.compile(r"^note_\d+(_r\d+)?_(before|after)\.png$")
STAGES = ("concept", "model", "texture", "animated")
IN_WORK = ("open", "revert")  # a note the agent has to answer: new, with further instructions, or a revert requested
REVISABLE = {"instruction": ("resolved", "accepted", "reverted"), "revert": ("resolved", "accepted")}
LANGUAGES = {"en": "English", "de": "German"}   # the review page's languages
SOURCE_SUFFIXES = (".py", ".toml", ".md")     # the mob's hand-written sources: files of these kinds in its folder
LETTER = re.compile(r"[A-Za-z0-9]{1,3}")      # the name of a choice's option: A, N, B2 ...
NEITHER = "none"                              # the answer to a choice that takes neither option
EVENTS = ("stage_ok", "ship", "reopen", "confirm")
WITHDRAW = "withdraw"         # the agent took back the reviewer's latest approval or Ship (withdraw_approval)
UPDATE = "update"             # `update` began a change of a merged mob: as before Ship, the approvals stand
CONCEPT_FILES = ("behaviour.md", "idea.md")
CARD_TABLES = ("animations", "forms", "coats", "variants")   # card tables the concept page shows, each takes a note
SUMMARY = "Summary"                           # the heading of behaviour.md whose bullets the page shows
REGION = 64                   # side in pixels of the square around a clicked point that must change
MAX_POINTS = 20               # points one note may be on (shift-clicks in one view)
HEARTBEAT = 3                 # seconds: review/waiting touched this recently means the agent is waiting
RERUN = 15                    # seconds: a wait that ran out still counts as listening while it is run again
MIN_LISTEN = 60               # seconds: a shorter wait is a check, not listening, and leaves no RERUN
AGAIN = "again"               # review/waiting says this after a wait that ran out
FPS = (30, 60)                # frame rates /api/frames samples an animation at
TABS = STAGES + ("variants",)                 # the page's tabs; a note on the variants tab is an animated-stage note
TAB_NAMES = {"concept": "Concept", "model": "Model", "texture": "Texture", "animated": "Animation", "icon": "Icon", "held": "Held", "placed": "Placed",
             "variants": "Variants"}
PAGE = Path(__file__).resolve().parents[1] / "review"
PAGE_TYPES = {".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8",
              ".css": "text/css; charset=utf-8"}                # the page's files the server hands out, by suffix
IMAGE_TYPES = {"png": "image/png", "jpg": "image/jpeg", "jpeg": "image/jpeg", "gif": "image/gif",
               "webp": "image/webp"}
MAX_BODY = 64 * 1024
UPLOAD = "/api/attachments"   # the one request whose body is an image, not JSON, up to MAX_ATTACHMENT bytes
MAX_ATTACHMENT = 10 * 1024 * 1024             # bytes per image attached to a note
MAX_ATTACHMENTS = 8                           # images per note
DISCARD_LIMIT = 64 * 1024 * 1024              # bytes of a refused body read and dropped before answering
ATTACHMENT_FORMATS = {"PNG": "png", "JPEG": "jpg", "GIF": "gif", "WEBP": "webp"}    # what Pillow reads -> extension
ATTACHMENT_FILE = re.compile(r"^[0-9a-f]{16}\.(png|jpg|gif|webp)$")


class Unverified(Exception):
    """A resolve refused: the reviewer's view did not change around the clicked point, or cannot be compared."""


def now() -> str:
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def is_item(folder: Path) -> bool:
    """Whether the folder is an item's (items/<id>/), not a mob's."""
    return Path(folder).parent.name == items.FOLDER


def is_block(folder: Path) -> bool:
    """Whether the folder is a block's (blocks/<id>/)."""
    return Path(folder).parent.name == blocks.FOLDER


def card_file(folder: Path) -> str:
    return blocks.CARD if is_block(folder) else items.CARD if is_item(folder) else "mob.toml"


def asset_folder(root: Path, asset_id: str) -> Path:
    """The folder of a mob or, if there is no such mob, of an item or a block; ValueError if the id is none."""
    try:
        return mob_folder(root, asset_id)
    except ValueError:
        for kind in (items.FOLDER, blocks.FOLDER):
            folder = Path(root) / kind / str(asset_id)
            if isinstance(asset_id, str) and MOB_ID.match(asset_id) and folder.is_dir():
                return folder
        raise


def stages_of(folder: Path) -> tuple:
    """The stages the asset goes through: a mob's four, an item's concept and its parts, a block's three."""
    if is_block(folder):
        return blocks.STAGES
    return tuple(items.stages(read_card(folder))) if is_item(folder) else STAGES


def concept_files(folder: Path) -> tuple:
    return ("concept.md", "idea.md") if is_item(folder) or is_block(folder) else CONCEPT_FILES


def model_folder(folder: Path) -> Path:
    """Where the asset's models lie: a mob's in its folder, an item's held models in held/ (items.HELD_FOLDER), a
    block's views in views/ (blocks.VIEWS_FOLDER)."""
    if is_block(folder):
        return folder / blocks.VIEWS_FOLDER
    return folder / items.HELD_FOLDER if is_item(folder) else folder


def mob_folder(root: Path, mob_id: str) -> Path:
    """The mob's folder; ValueError if the id is not a mob id or there is no such mob."""
    if not isinstance(mob_id, str) or not MOB_ID.match(mob_id):
        raise ValueError(f"'{mob_id}' is not a mob id (snake_case)")
    folder = Path(root) / "mobs" / mob_id
    if not folder.is_dir():
        raise ValueError(f"there is no mob '{mob_id}'")
    return folder


def read_card(folder: Path) -> dict:
    """The card, or {} if it is missing or cannot be read."""
    try:
        return tomllib.loads((folder / card_file(folder)).read_text(encoding="utf-8"))
    except (OSError, tomllib.TOMLDecodeError):
        return {}


def card_stage(folder: Path) -> str:
    stage = read_card(folder).get("stage")
    return stage if stage in stages_of(folder) else STAGES[0]


def _card_names(folder: Path, table: str) -> list:
    entries = read_card(folder).get(table)
    return [v for v in (entries if isinstance(entries, dict) else {}) if VARIANT.match(v)]


def variant_names(folder: Path) -> list:
    """The old [variants] of the card, in its order (docs/mobs/layout.md#forms-and-coats)."""
    return _card_names(folder, "variants")


def form_names(folder: Path) -> list:
    """The card's forms, in its order."""
    return _card_names(folder, "forms")


def coat_names(folder: Path) -> list:
    """The card's coats, in its order."""
    return _card_names(folder, "coats")


def model_names(folder: Path) -> list:
    """Every model file the card asks for: <id>.bbmodel, then <id>_<form>.bbmodel per form and
    <id>_<variant>.bbmodel per old variant."""
    if is_block(folder):                                 # a block's views (blocks.views)
        return [f"{view}.bbmodel" for view in blocks.views(read_card(folder))]
    if is_item(folder):                                  # an item's held models, one per member
        return [f"{member}.bbmodel" for member in items.members(read_card(folder), folder.name)]
    return [f"{folder.name}.bbmodel"] + [f"{folder.name}_{v}.bbmodel" for v in form_names(folder) + variant_names(folder)]


def model_files(folder: Path) -> list:
    """The mob's own models that exist (model_names)."""
    return [name for name in model_names(folder) if (model_folder(folder) / name).is_file()]


def split_look(name: str) -> tuple:
    """A look, 'file.bbmodel' or 'file.bbmodel:coat', as (file, coat or None); ValueError if it is not one."""
    m = LOOK.match(name) if isinstance(name, str) else None
    if not m:
        raise ValueError(f"'{name}' is not a model file name")
    return m.group(1), m.group(2)


def look_names(folder: Path, textures) -> list:
    """The looks that exist: each model file (model_files), and file:coat for each coat of the card whose texture
    <stem>_<coat> the file has. textures(file) gives a file's texture names."""
    out = []
    for name in model_files(folder):
        out.append(name)
        have = textures(name)
        out += [f"{name}:{c}" for c in coat_names(folder) if f"{name.removesuffix('.bbmodel')}_{c}" in have]
    return out


def wanted_looks(folder: Path) -> list:
    """Every look the card asks for: each model name with no coat and with each coat."""
    return [name + (f":{c}" if c else "") for name in model_names(folder) for c in [None] + coat_names(folder)]


def texture_names(path: Path) -> set:
    return {t.name.removesuffix(".png") for t in bbmodel.load(path).textures}


def model_path(folder: Path, name: str) -> Path:
    """The file of a look; ValueError unless it is one of the mob's own existing models (with a coat of the card)
    or an option of the open choice."""
    choice = load_choice(folder)
    if choice and isinstance(name, str) and name in [o["file"] for o in choice["options"]]:
        return option_path(folder, name)
    file, coat = split_look(name)
    if file not in model_files(folder):
        raise ValueError(f"{file} is not a model of mobs/{folder.name}/ (the main model or a form in the card)")
    if coat is not None and coat not in coat_names(folder):
        raise ValueError(f"'{coat}' is not a coat in the card")
    return model_folder(folder) / file


def load_look(folder: Path, name: str, model=None):
    """The model of a look as the game shows it (bbmodel.look): with its coat, or with none and no coat's parts.
    model: the file's model if already read."""
    path = model_path(folder, name)
    if model is None:
        model = bbmodel.load(path)
    if path.parent != folder:                       # an option of the open choice: as it is
        return model
    _, coat = split_look(name)
    return bbmodel.look(model, path.stem, coat, coat_names(folder))


def play_clips(folder: Path, model) -> dict:
    """The clips of the play data (play.play_data) of one of the mob's models, from the card and the vocabulary
    as they are now; {} where the vocabulary or the clips cannot be read."""
    card = read_card(folder)
    try:
        vocabulary = tomllib.loads((folder.parents[1] / check.VOCABULARY).read_text(encoding="utf-8"))
        play.check_table(lambda what, fix: None, card)
        return play.play_data(folder.name, card, model, vocabulary)["clips"]
    except (OSError, ValueError):
        return {}


def animation_info(model, clips: dict) -> list:
    """A model's animations for the page: name, length and loop mode, and from the play data the kind (play),
    an action's loop section (section), the clips the page may play it over (over) and the ambients that
    play with it (ambients)."""
    out = []
    for a in model.animations:
        name = preview.short_name(a)
        entry = {"name": name, "length": a.length, "loop": a.loop}
        data = clips.get(name, {})
        if data.get("play"):
            entry.update(play=data["play"], over=play.under(clips, name), ambients=play.ambients(clips, name))
        if play.section(data):
            entry["section"] = play.section(data)
        out.append(entry)
    return out


# --- the notes file ----------------------------------------------------------------------------

def notes_path(folder: Path) -> Path:
    return folder / "review" / "notes.json"


def shot_path(folder: Path, number: int, which: str, round_number: int = 1) -> Path:
    """A note's before or after view; a further round's (2, 3, ...) are kept beside the note's own."""
    tag = "" if round_number == 1 else f"_r{round_number}"
    return folder / "review" / "shots" / f"note_{number}{tag}_{which}.png"


def load_notes(folder: Path) -> dict:
    path = notes_path(folder)
    if not path.exists():
        return {"events": [], "mob": folder.name, "next": 1, "notes": []}
    return json.loads(path.read_text(encoding="utf-8"))


def save_notes(folder: Path, data: dict) -> None:
    """Readable, stable JSON: sorted keys, two-space indent, UTF-8, '\\n'; replaced in one step."""
    path = notes_path(folder)
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".json.tmp")
    tmp.write_text(json.dumps(data, indent=2, sort_keys=True, ensure_ascii=False) + "\n",
                   encoding="utf-8", newline="\n")
    os.replace(tmp, path)


def save_image(path: Path, image: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".png.tmp")
    image.save(tmp, format="PNG")
    os.replace(tmp, path)


def find_note(data: dict, number: int) -> dict:
    for note in data["notes"]:
        if note["number"] == number:
            return note
    raise KeyError(f"no note #{number}")


def open_notes(data: dict) -> list:
    """The notes in work: new or with further instructions ('open'), or with a revert requested ('revert')."""
    return [n for n in data["notes"] if n["status"] in IN_WORK]


# --- a note as a thread --------------------------------------------------------------------------
#
# The note's own text and reply are its first round; each further instruction or revert request is a round in
# 'rounds' ({kind: instruction | revert, text, created, reply, and attachments, original, page_lang, reverts}). The
# agent answers the latest round. Notes written before rounds existed have none, and may have 'earlier': the
# answers of a note reopened without words, which the page no longer offers.

def note_rounds(note: dict) -> list:
    """The note's rounds in order, the note itself first (kind 'note')."""
    first = {"kind": "note", "text": note["text"], "created": note["created"], "reply": note.get("reply")}
    first.update({key: note[key] for key in ("original", "attachments", "page_lang") if note.get(key)})
    return [first] + list(note.get("rounds") or [])


def add_round(folder: Path, note: dict, kind: str, text: str, attachments: list = (), lang=None) -> dict:
    """The reviewer answers the agent's answer on the same note: further instructions (text required) or a
    request to revert what the agent changed for the latest answered round (text optional: why). The note goes
    back into work ('open' or 'revert'); the answered round's after view is the new round's before view."""
    if kind not in REVISABLE:
        raise ValueError("a further round is an instruction or a revert")
    if note["status"] not in REVISABLE[kind]:
        raise ValueError(f"note #{note['number']} is {note['status']}; only an answered note takes "
                         + ("further instructions" if kind == "instruction" else "a revert"))
    text = text.strip()
    if kind == "instruction" and not text:
        raise ValueError("further instructions need text")
    answered = len(note_rounds(note))
    added = {"kind": kind, "text": text, "created": now(), "reply": None}
    if kind == "revert":
        added["reverts"] = answered
    if attachments:
        added["attachments"] = list(attachments)
    if lang:
        added["page_lang"] = lang
    note.setdefault("rounds", []).append(added)
    after = shot_path(folder, note["number"], "after", answered)
    if after.is_file():
        shutil.copyfile(after, shot_path(folder, note["number"], "before", answered + 1))
    note["status"] = "open" if kind == "instruction" else "revert"
    return added


def progress(events: list, stages: tuple = STAGES) -> dict:
    """What the events say in order: the stages approved, whether the mob was shipped, and the open detour.

    A reopen is a detour, not a reset: the stage goes back into work while the approvals and Ship stand. The
    detour remembers where the mob was (the card's stage, shipped or not) and ends with the reviewer's one
    confirm, which returns there. While it is open, Ship is suspended (`ship` refuses). An update (of a merged
    mob, by `update`) takes the mob back to just before Ship: the approvals stand, Ship is to be pressed again."""
    approved, shipped, detour = [], False, None
    for event in events:
        if event["kind"] == "stage_ok" and event["stage"] not in approved:
            approved.append(event["stage"])
        elif event["kind"] == "ship":
            shipped = True
        elif event["kind"] == "reopen":
            if detour is None:
                detour = {"stage": event["stage"], "at": event["at"], "back": event.get("back") or {},
                          "notes": []}
            elif stages.index(event["stage"]) < stages.index(detour["stage"]):
                detour["stage"] = event["stage"]              # a second reopen, further back, in the same detour
            if event.get("note"):
                detour["notes"].append(event["note"])
        elif event["kind"] == "confirm":
            detour = None
        elif event["kind"] == UPDATE:
            shipped, detour = False, None
        elif event["kind"] == WITHDRAW:
            if event.get("of") == "ship":
                shipped = False
            elif event["stage"] in approved:
                approved.remove(event["stage"])
    return {"approved": [s for s in stages if s in approved], "shipped": shipped, "detour": detour}


def _seconds(at: str) -> float:
    return datetime.datetime.strptime(at, "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=datetime.timezone.utc).timestamp()


def withdraw_approval(folder: Path, reason: str) -> dict:
    """The agent takes back the reviewer's latest decision to finish a stage (its approval, or Ship), because it
    found a problem or must work on the stage again. Only that decision, while it is the latest event, and only
    before the agent moved on: a stage's approval until the card is set to the next stage (with variants: until
    a variant is built after it), Ship until `ship` committed it. The reason is shown on the page."""
    reason = reason.strip()
    if not reason:
        raise ValueError("say why (in English): the review page shows it to the reviewer")
    data = load_notes(folder)
    last = data["events"][-1] if data["events"] else None
    if last is None or last["kind"] not in ("stage_ok", "ship"):
        raise ValueError("there is no approval to take back: the reviewer's latest decision is not an approval or "
                         "Ship (an approval is taken back only while nothing happened after it)")
    stage, current = last["stage"], card_stage(folder)
    if last["kind"] == "ship" and last.get("committed"):
        raise ValueError("`ship` has already committed the Ship; to change the mob now, ask the reviewer on the "
                         "page (--question) whether to reopen a stage")
    if last["kind"] == "stage_ok" and current != stage:
        raise ValueError(f"the card is already in stage '{current}', so the approval of '{stage}' stands; to "
                         f"change '{stage}', ask the reviewer on the page (--question) to reopen it")
    if last["kind"] == "stage_ok" and stage == STAGES[-1] and not is_item(folder):
        variants = [folder / name for name in model_names(folder)[1:]]
        built = [p.name for p in variants if p.is_file() and p.stat().st_mtime > _seconds(last["at"])]
        main = folder / f"{folder.name}.bbmodel"
        if coat_names(folder) and main.is_file() and any(f"{folder.name}_{c}" in texture_names(main)
                                                         for c in coat_names(folder)):
            built.append(f"the coats in {main.name}")
        if built:
            raise ValueError(f"the variants step has begun ({', '.join(built)} built after the approval), so the "
                             f"approval of '{stage}' stands; ask the reviewer on the page (--question) to reopen it")
    event = {"kind": WITHDRAW, "of": last["kind"], "stage": stage, "at": now(), "text": reason,
             "open_notes": [n["number"] for n in open_notes(data)]}
    data["events"].append(event)
    save_notes(folder, data)
    return event


def start_update(folder: Path, reason: str) -> dict:
    """Take a merged mob back to just before Ship (`update`): the approvals stand and the reviewer presses Ship
    again when the update is done."""
    reason = reason.strip()
    if not reason:
        raise ValueError("say what the update is for (in English): the review page and the pull request show it")
    data = load_notes(folder)
    event = {"kind": UPDATE, "stage": card_stage(folder), "at": now(), "text": reason}
    data["events"].append(event)
    save_notes(folder, data)
    return event


def mark_events_seen(folder: Path) -> None:
    """The events so far are history (an update starts): the next `notes --wait` does not hand them over."""
    handled = load_handling(folder) or {}
    _write_json(handling_path(folder), {**handled, "events_seen": len(load_notes(folder)["events"])})


def mark_shipped(folder: Path) -> None:
    """`ship` commits the latest Ship: from then on the agent cannot take it back (withdraw_approval)."""
    data = load_notes(folder)
    ships = [e for e in data["events"] if e["kind"] == "ship"]
    if ships and not ships[-1].get("committed"):
        ships[-1]["committed"] = now()
        save_notes(folder, data)


def set_english(folder: Path, number: int, english: str, round_number: int | None = None):
    """The English text of a note, or of one of its further rounds, written in another language; the reviewer's
    words stay in 'original'. Without a round: the latest round with text. Returns (note, round number)."""
    english = english.strip()
    if not english:
        raise ValueError("the English text is empty")
    data = load_notes(folder)
    note = find_note(data, number)
    rounds = note_rounds(note)
    if round_number is None:
        round_number = max([i for i, r in enumerate(rounds, 1) if r["text"]] or [1])
    if not 1 <= round_number <= len(rounds):
        raise ValueError(f"note #{number} has rounds 1 to {len(rounds)}")
    if round_number == 1 and note.get("questions"):
        raise ValueError(f"note #{number} holds answers to questions: give the answer's number with --answer K")
    target = note if round_number == 1 else note["rounds"][round_number - 2]
    if round_number > 1 and not target["text"]:
        raise ValueError(f"round {round_number} of note #{number} has no text of the reviewer's own")
    target.setdefault("original", target["text"])
    target["text"] = english
    save_notes(folder, data)
    return note, round_number


# --- the agent's messages and whether it waits -------------------------------------------------

def messages_path(folder: Path) -> Path:
    return folder / "review" / "messages.json"


def heartbeat_path(folder: Path) -> Path:
    return folder / "review" / "waiting"


def load_messages(folder: Path) -> list:
    """The agent's messages to the reviewer, oldest first; [] if there are none or the file is unreadable."""
    try:
        data = json.loads(messages_path(folder).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return []
    return data if isinstance(data, list) else []


def add_message(folder: Path, text: str) -> dict:
    """A message from the agent for the page, kept with the card's stage at the time."""
    text = text.strip()
    if not text:
        raise ValueError("the message is empty")
    message = {"at": now(), "stage": card_stage(folder), "text": text}
    _write_json(messages_path(folder), load_messages(folder) + [message])
    return message


# --- a choice between two options ----------------------------------------------------------------

def choice_path(folder: Path) -> Path:
    return folder / "review" / "choice.json"


def load_choice(folder: Path):
    """The open choice: {at, stage, question, options: [{file, label, letter}, {file, label, letter}]}, or None.
    A choice offered before options had letters has none (option_letters)."""
    try:
        data = json.loads(choice_path(folder).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    if not isinstance(data, dict) or not isinstance(data.get("options"), list) or len(data["options"]) != 2:
        return None
    return data


def option_letters(choice: dict) -> list:
    """The names of a choice's two options: as offered, or A and B for a choice offered before letters."""
    return [option.get("letter") or "AB"[i] for i, option in enumerate(choice["options"])]


def option_path(folder: Path, name: str) -> Path:
    """An option's model: a .bbmodel inside the mob's folder (name relative to it); ValueError otherwise."""
    path = (folder / name).resolve()
    if path.suffix != ".bbmodel" or not path.is_relative_to(folder.resolve()) or not path.is_file():
        raise ValueError(f"{name}: not a .bbmodel file inside mobs/{folder.name}/")
    return path


def offer_choice(folder: Path, files: list, question: str, labels=None, letters=None) -> dict:
    """Two options for the reviewer to choose from; files are paths inside the mob's folder. One choice at a time.
    letters: the options' names (default A and B), so that a later round can be "N or M"."""
    question = question.strip()
    if not question:
        raise ValueError("a choice needs a question (--ask)")
    if len(files) != 2:
        raise ValueError("a choice has exactly two options")
    labels = list(labels or [])
    if len(labels) > 2:
        raise ValueError("at most two labels, one per option")
    letters = list(letters or ("A", "B"))
    # at most three characters, so never the answer "none"; "a" and "A" would read as the same option
    if (len(letters) != 2 or not all(isinstance(x, str) and LETTER.fullmatch(x) for x in letters)
            or letters[0].lower() == letters[1].lower()):
        raise ValueError("letters: two different names of 1 to 3 letters or digits (e.g. N M)")
    if load_choice(folder):
        raise ValueError("a choice is already open; wait for the reviewer's answer (notes --wait)")
    options, inside = [], folder.resolve()
    for i, file in enumerate(files):
        # relative to the repository root (mobs/<id>/options/a.bbmodel) or to the mob's folder (options/a.bbmodel)
        found = [p.resolve() for p in (folder.parents[1] / file, folder / file) if p.resolve().is_relative_to(inside)]
        if not found:
            raise ValueError(f"{file}: not inside mobs/{folder.name}/")
        name = found[0].relative_to(inside).as_posix()
        bbmodel.load(option_path(folder, name))       # ModelError if it cannot be read
        options.append({"file": name, "label": labels[i].strip() if i < len(labels) else "", "letter": letters[i]})
    if options[0]["file"] == options[1]["file"]:
        raise ValueError("the two options are the same file")
    choice = {"at": now(), "stage": card_stage(folder), "question": question, "options": options}
    _write_json(choice_path(folder), choice)
    return choice


def answer_choice(folder: Path, answer: str, text: str = "", lang=None) -> dict:
    """The reviewer's answer (an option's letter or none, with an optional note): a note in notes.json; the choice
    closes. lang: the page's language when it was sent."""
    choice = load_choice(folder)
    if choice is None:
        raise ValueError("there is no open choice")
    letters = option_letters(choice)
    if answer not in letters + [NEITHER]:
        raise ValueError(f"answer must be {letters[0]}, {letters[1]} or {NEITHER}")
    text = text.strip()
    data = load_notes(folder)
    note = {"number": data["next"], "text": text, "stage": choice["stage"], "created": now(), "model": None,
            "camera": None, "point": None, "status": "open", "reply": None,
            "choice": {"asked": choice["at"], "question": choice["question"], "options": choice["options"],
                       "answer": answer}}
    if lang:
        note["page_lang"] = lang
    data["next"] += 1
    data["notes"].append(note)
    save_notes(folder, data)
    choice_path(folder).unlink(missing_ok=True)
    return note


# --- the agent's questions -----------------------------------------------------------------------
#
# The agent asks the reviewer 1 to 4 questions at once (`notes --question ...` or `--questions-file`), the way
# Claude Code's AskUserQuestion does: each has a short header, the question and a kind, single (one option),
# multiple (any of the options) or text (free text). A choice question has 2 to 4 options, each a label and
# an optional one-line description, maybe marked recommended, and always also takes an "Other" text. The open
# set is the uncommitted review/questions.json and pops up over the page; the reviewer's answers become a note
# in notes.json with the questions, like a choice's answer.

QUESTION_KINDS = ("single", "multiple", "text")
MAX_QUESTIONS = 4
OPTION_COUNT = (2, 4)
MAX_HEADER = 24               # characters: the header is a small chip over the question


def questions_path(folder: Path) -> Path:
    return folder / "review" / "questions.json"


def load_questions(folder: Path):
    """The open questions: {at, stage, items: [{header, question, kind, options: [{label, description,
    recommended}]}]}, or None."""
    try:
        data = json.loads(questions_path(folder).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    if not isinstance(data, dict) or not isinstance(data.get("items"), list) or not data["items"]:
        return None
    return data


def _text_field(value, what: str, limit: int | None = None) -> str:
    """A non-empty one-line text; ValueError naming the field otherwise."""
    if not isinstance(value, str) or not value.strip():
        raise ValueError(f"{what} is missing")
    value = value.strip()
    if "\n" in value:
        raise ValueError(f"{what} must be one line")
    if limit and len(value) > limit:
        raise ValueError(f"{what} is longer than {limit} characters: {value!r}")
    return value


def question_item(raw, n: int) -> dict:
    """One question as stored, from the CLI's flags or the agent's JSON file; ValueError says what is wrong.

    raw: {header, question, kind (optional: single with options, text without), options: [label or
    {label, description, recommended}]}."""
    if not isinstance(raw, dict):
        raise ValueError(f"question {n} must be an object with header, question and options")
    unknown = set(raw) - {"header", "question", "kind", "options"}
    if unknown:
        raise ValueError(f"question {n}: unknown key(s) {', '.join(sorted(unknown))}")
    header = _text_field(raw.get("header"), f"question {n}: the header", MAX_HEADER)
    question = _text_field(raw.get("question"), f"question {n}: the question")
    options = raw.get("options") or []
    kind = raw.get("kind") or ("single" if options else "text")
    if kind not in QUESTION_KINDS:
        raise ValueError(f"question {n}: kind must be one of {', '.join(QUESTION_KINDS)}")
    if not isinstance(options, list):
        raise ValueError(f"question {n}: options must be a list")
    if kind == "text":
        if options:
            raise ValueError(f"question {n}: a text question has no options")
        return {"header": header, "question": question, "kind": kind, "options": []}
    if not OPTION_COUNT[0] <= len(options) <= OPTION_COUNT[1]:
        raise ValueError(f"question {n}: a {kind} choice has {OPTION_COUNT[0]} to {OPTION_COUNT[1]} options "
                         f"(an 'Other' text is always offered besides), not {len(options)}")
    stored = []
    for i, option in enumerate(options, 1):
        option = {"label": option} if isinstance(option, str) else option
        if not isinstance(option, dict) or set(option) - {"label", "description", "recommended"}:
            raise ValueError(f"question {n}, option {i}: give a label, and optionally description and recommended")
        description = option.get("description") or ""
        stored.append({"label": _text_field(option.get("label"), f"question {n}, option {i}: the label"),
                       "description": _text_field(description, f"question {n}, option {i}: the description")
                       if description else "",
                       "recommended": option.get("recommended") is True})
    labels = [o["label"] for o in stored]
    if len(set(labels)) != len(labels):
        raise ValueError(f"question {n}: two options have the same label")
    if kind == "single" and sum(o["recommended"] for o in stored) > 1:
        raise ValueError(f"question {n}: recommend at most one option of a single choice")
    return {"header": header, "question": question, "kind": kind, "options": stored}


def ask_questions(folder: Path, items: list) -> dict:
    """Open a set of 1 to 4 questions for the page; one set at a time, until the reviewer answers."""
    if not isinstance(items, list) or not 1 <= len(items) <= MAX_QUESTIONS:
        raise ValueError(f"ask 1 to {MAX_QUESTIONS} questions at once")
    if load_questions(folder):
        raise ValueError("questions are already open; wait for the reviewer's answers (notes --wait)")
    questions = {"at": now(), "stage": card_stage(folder),
                 "items": [question_item(raw, n) for n, raw in enumerate(items, 1)]}
    _write_json(questions_path(folder), questions)
    return questions


def read_questions_file(path: Path) -> list:
    """The questions of the agent's JSON file {"questions": [...]}: UTF-8, with or without a byte order mark,
    or UTF-16 as Windows PowerShell 5 writes it by default."""
    raw = Path(path).read_bytes()
    text = raw.decode("utf-16") if raw[:2] in (b"\xff\xfe", b"\xfe\xff") else raw.decode("utf-8-sig")
    try:
        data = json.loads(text)
    except ValueError as e:
        raise ValueError(f"{path}: not JSON: {e}") from e
    if not isinstance(data, dict) or not isinstance(data.get("questions"), list):
        raise ValueError(f'{path}: write {{"questions": [{{"header": ..., "question": ..., "options": [...]}}]}}')
    return data["questions"]


def _answer(item: dict, raw, n: int) -> dict:
    """The reviewer's answer to one question: {picked: [labels], text}; text is the "Other" text of a choice."""
    if not isinstance(raw, dict):
        raise ValueError(f"answer {n} is missing")
    text = str(raw.get("text") or "").strip()
    picked = raw.get("picked") or []
    labels = [o["label"] for o in item["options"]]
    if not isinstance(picked, list) or any(p not in labels for p in picked) or len(set(picked)) != len(picked):
        raise ValueError(f"answer {n}: pick among the question's options")
    if item["kind"] == "text" and (picked or not text):
        raise ValueError(f"answer {n}: write an answer")
    if item["kind"] == "single" and len(picked) + bool(text) != 1:
        raise ValueError(f"answer {n}: take one option, or write another answer")
    if item["kind"] == "multiple" and not picked and not text:
        raise ValueError(f"answer {n}: take at least one option, or write another answer")
    return {"picked": [label for label in labels if label in picked], "text": text}


def answer_questions(folder: Path, answers: list, asked: str | None = None, attachments: list = (),
                     lang=None) -> dict:
    """The reviewer's answers, one per question, as a note in notes.json; the questions close. asked is the
    time of the set the page answered, so answers to an older set are refused. attachments: names of images
    already uploaded to review/attachments/ that go with the answers."""
    questions = load_questions(folder)
    if questions is None:
        raise ValueError("there are no open questions")
    if asked is not None and asked != questions["at"]:
        raise ValueError("the agent asked new questions; read them first")
    if not isinstance(answers, list) or len(answers) != len(questions["items"]):
        raise ValueError(f"give one answer per question ({len(questions['items'])})")
    items = [{**item, "answer": _answer(item, raw, n)}
             for n, (item, raw) in enumerate(zip(questions["items"], answers), 1)]
    data = load_notes(folder)
    note = {"number": data["next"], "text": "", "stage": questions["stage"], "created": now(), "model": None,
            "camera": None, "point": None, "status": "open", "reply": None,
            "questions": {"asked": questions["at"], "items": items}}
    if attachments:
        note["attachments"] = list(attachments)
    if lang:
        note["page_lang"] = lang
    data["next"] += 1
    data["notes"].append(note)
    save_notes(folder, data)
    questions_path(folder).unlink(missing_ok=True)
    return note


def set_answer_english(folder: Path, number: int, answer: int, english: str) -> dict:
    """The English text of a free-text answer (answer 1 to 4 of the note's questions) written in another
    language; the reviewer's words stay in the answer's 'original'."""
    english = english.strip()
    if not english:
        raise ValueError("the English text is empty")
    data = load_notes(folder)
    note = find_note(data, number)
    if not note.get("questions"):
        raise ValueError(f"note #{number} holds no answers to questions; leave out --answer")
    items = note["questions"]["items"]
    if not 1 <= answer <= len(items):
        raise ValueError(f"note #{number} has answers 1 to {len(items)}")
    reply = items[answer - 1]["answer"]
    if not reply["text"]:
        raise ValueError(f"answer {answer} of note #{number} has no text of the reviewer's own")
    reply.setdefault("original", reply["text"])
    reply["text"] = english
    save_notes(folder, data)
    return note


def questions_text(questions: dict, answered: bool = True) -> list:
    """The questions for the agent, numbered, with the options and, once answered, the answers."""
    kinds = {"single": "one option", "multiple": "any of the options", "text": "free text"}
    lines = [f"    questions (asked {questions.get('asked') or questions.get('at')})"
             + (", answered:" if answered else ", not answered yet:")]
    for n, item in enumerate(questions["items"], 1):
        lines.append(f"    {n}. [{item['header']}] {item['question']}  ({kinds[item['kind']]})")
        if item["options"]:
            lines.append("       options: " + " | ".join(
                o["label"] + (" (recommended)" if o["recommended"] else "")
                + (f" - {o['description']}" if o["description"] else "") for o in item["options"]))
        reply = item.get("answer")
        if reply is None:
            continue
        said = [", ".join(reply["picked"])] if reply["picked"] else []
        if reply["text"]:
            said.append(("other: " if item["kind"] != "text" else "") + json.dumps(reply["text"], ensure_ascii=False))
        lines.append(f"       ANSWER: {'; '.join(said)}")
        if reply.get("original"):
            lines.append(f"       original: {json.dumps(reply['original'], ensure_ascii=False)}")
    return lines


def handling_path(folder: Path) -> Path:
    return folder / "review" / "handling.json"


def load_handling(folder: Path):
    """What the last `notes --wait` handed the agent: {at, notes: [numbers], events: [{kind, stage}]}, or None."""
    try:
        data = json.loads(handling_path(folder).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    return data if isinstance(data, dict) else None


def _write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".json.tmp")
    tmp.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    os.replace(tmp, path)


def agent_waiting(folder: Path) -> bool:
    """Whether the agent listens for the reviewer: `notes --wait` runs and has nothing to hand over (it touches
    review/waiting every poll and removes it when it hands something over), or a wait ran out moments ago and
    is being run again (review/waiting says AGAIN, for RERUN seconds). A wait killed before it could remove
    the file stops counting after HEARTBEAT seconds."""
    path = heartbeat_path(folder)
    try:
        age = time.time() - path.stat().st_mtime
        again = path.read_text(encoding="utf-8").strip() == AGAIN
    except (OSError, ValueError):
        return False
    return age < (RERUN if again else HEARTBEAT)


# --- the reviewer's language ---------------------------------------------------------------------
#
# The page sends the language the reviewer has selected (EN or DE) when it loads, when it gets the focus and
# when the switch changes; the last one wins. It is kept in the uncommitted review/language.json, and
# `notes --wait` keeps the one it last handed over in review/handling.json, so a change ends a wait and every
# command can say it changed.

def language_path(folder: Path) -> Path:
    return folder / "review" / "language.json"


def load_language(folder: Path):
    """The language selected on the page, 'en' or 'de'; None before the page was first opened."""
    try:
        data = json.loads(language_path(folder).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    lang = data.get("lang") if isinstance(data, dict) else None
    return lang if lang in LANGUAGES else None


def set_language(folder: Path, lang) -> str:
    """The page's selected language; written only when it changes."""
    if lang not in LANGUAGES:
        raise ValueError(f"lang must be one of {', '.join(LANGUAGES)}")
    if load_language(folder) != lang:
        _write_json(language_path(folder), {"lang": lang, "at": now()})
    return lang


def language_name(lang) -> str:
    return f"{LANGUAGES[lang]} ({lang})" if lang in LANGUAGES else "none selected"


def language_line(folder: Path) -> str:
    """The first line of everything the agent reads from the review system: the reviewer's selected language."""
    lang = load_language(folder)
    if lang is None:
        return ("REVIEWER'S LANGUAGE: none selected yet: the review page has not been opened. It starts in the "
                "language last chosen in that browser, else in German if the browser prefers German, else in "
                "English; until it says, write in the language the contributor uses with you.")
    line = (f"REVIEWER'S LANGUAGE: {language_name(lang)}, selected on the review page. Write everything the "
            f"reviewer reads in {LANGUAGES[lang]}")
    if lang == "en":
        return line + "."
    return (line + f": your --ask messages in {LANGUAGES[lang]}; answers, questions and option labels in English "
            f"with their {LANGUAGES[lang]} in mobs/{folder.name}/review/de.json.")


def language_change(folder: Path, seen="unknown"):
    """A line if the selected language differs from the one the last `notes --wait` handed over, else None.
    seen: that language, if the caller read it before the wait; by default from review/handling.json."""
    if seen == "unknown":
        seen = (load_handling(folder) or {}).get("language")
    lang = load_language(folder)
    if lang is None or lang == seen:
        return None
    before = LANGUAGES.get(seen, "no language (the page was not open)")
    return f"LANGUAGE CHANGED since your last wait: from {before} to {LANGUAGES[lang]}; write from now on in {LANGUAGES[lang]}."


def missing_german(folder: Path) -> list:
    """While German is selected: the mob's texts the page shows now that review/de.json has no German for (the
    answers of the notes not closed, an open choice and open questions, the card's values and the summary)."""
    if load_language(folder) != "de":
        return []
    try:
        german = json.loads((folder / "review" / "de.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        german = {}
    shown = []
    for note in load_notes(folder)["notes"]:
        if note["status"] not in ("accepted", "reverted"):
            shown += [r["reply"]["text"] for r in note_rounds(note) if r.get("reply")]
    choice = load_choice(folder)
    if choice:
        shown += [choice["question"]] + [o["label"] for o in choice["options"]]
    questions = load_questions(folder)
    for item in questions["items"] if questions else []:
        shown += [item["header"], item["question"]] + [o[k] for o in item["options"] for k in ("label", "description")]
    card = read_card(folder)
    shown += [card.get(key) for key in ("name", "real_animal", "habitat")]
    for table in CARD_TABLES:
        shown += list(card[table].values()) if isinstance(card.get(table), dict) else []
    behaviour = folder / "behaviour.md"
    shown += summary(behaviour.read_text(encoding="utf-8", errors="replace")) if behaviour.is_file() else []
    german = german if isinstance(german, dict) else {}
    return list(dict.fromkeys(t for t in shown if isinstance(t, str) and t.strip() and t not in german))


# --- what the agent changed for a note -----------------------------------------------------------
#
# review/source/ holds a copy of the mob's hand-written sources (the .py, .toml and .md files in its folder:
# build.py, texture.py, mob.toml, behaviour.md, idea.md, ORIGIN.md and any helper script; not the generated
# model, previews or review files). `notes --wait` renews it when it hands over a fresh batch (no note it
# handed over before is still unanswered), so work between batches is not counted. Each answer then records the
# unified diff from that copy to the sources now in review/changes/<hash>.diff and renews the copy. Notes
# answered after one build without a change in between share the diff (review/changes/last.json names it until
# the next fresh batch). Both folders are not committed; notes.json keeps the diff's name with the answer.

def source_path(folder: Path) -> Path:
    return folder / "review" / "source"


def changes_path(folder: Path) -> Path:
    return folder / "review" / "changes"


def source_files(folder: Path) -> dict:
    """The mob's hand-written sources now: file name -> text."""
    return {p.name: p.read_text(encoding="utf-8", errors="replace") for p in sorted(folder.iterdir())
            if p.is_file() and p.suffix in SOURCE_SUFFIXES}


def load_snapshot(folder: Path):
    """The copy of the sources (file name -> text), or None if none was taken on this computer."""
    path = source_path(folder)
    if not path.is_dir():
        return None
    return {p.name: p.read_text(encoding="utf-8", errors="replace") for p in sorted(path.iterdir()) if p.is_file()}


def take_snapshot(folder: Path, files: dict | None = None) -> None:
    """Copy the sources to review/source/ (as they are now, or `files`); a new batch shares no earlier diff."""
    files = source_files(folder) if files is None else files
    path = source_path(folder)
    path.mkdir(parents=True, exist_ok=True)
    for old in path.iterdir():
        if old.name not in files:
            old.unlink()
    for name, text in files.items():
        (path / name).write_text(text, encoding="utf-8", newline="")
    (changes_path(folder) / "last.json").unlink(missing_ok=True)


def record_change(folder: Path):
    """The change to the sources since the copy, kept as review/changes/<hash>.diff: (True, its name), (True,
    None) when nothing changed and no diff of this batch is there to share, or (False, None) when there was no
    copy to compare with (it is taken now)."""
    files, old = source_files(folder), load_snapshot(folder)
    if old is None:
        take_snapshot(folder, files)
        return False, None
    last = changes_path(folder) / "last.json"
    if old == files:
        try:
            return True, json.loads(last.read_text(encoding="utf-8")).get("change")
        except (OSError, ValueError, AttributeError):
            return True, None
    where = f"mobs/{folder.name}/"
    diff = "".join("".join(difflib.unified_diff(
        old.get(name, "").splitlines(keepends=True), files.get(name, "").splitlines(keepends=True),
        f"a/{where}{name}" if name in old else "/dev/null", f"b/{where}{name}" if name in files else "/dev/null"))
        for name in sorted(set(old) | set(files)))
    name = hashlib.sha256(diff.encode("utf-8")).hexdigest()[:12]
    changes_path(folder).mkdir(parents=True, exist_ok=True)
    (changes_path(folder) / f"{name}.diff").write_text(diff, encoding="utf-8", newline="")
    take_snapshot(folder, files)
    _write_json(last, {"change": name, "at": now()})
    return True, name


def change_text(folder: Path, data: dict, reply: dict, number: int) -> str:
    """Where the change of an answer is, and the notes answered with the same change, in one line."""
    if "change" not in reply:
        return ("no diff was recorded for that answer (it was answered before diffs were recorded, before this "
                "computer had a copy of the sources, or on another computer): its reply says what was changed")
    if reply["change"] is None:
        return "no change to the mob's source files was recorded with that answer"
    path = changes_path(folder) / f"{reply['change']}.diff"
    shown = f"mobs/{folder.name}/review/changes/{path.name}"
    if not path.is_file():
        return f"the diff {shown} is not on this computer (recorded on another one): its reply says what was changed"
    others = sorted({n["number"] for n in data["notes"] for r in note_rounds(n)
                     if r.get("reply") and r["reply"].get("change") == reply["change"]} - {number})
    if not others:
        return f"diff: {shown}"
    return (f"diff: {shown}, changed together with {', '.join(f'#{n}' for n in others)} (one build answered them "
            "all, so the diff holds their changes too; undo only this note's part)")


# --- evidence ----------------------------------------------------------------------------------

def note_points(note: dict) -> list:
    """The points of the model a note is on: several when the reviewer shift-clicked, else its one point."""
    return note.get("points") or ([note["point"]] if note.get("point") else [])


def render_note(note: dict, mob_id: str, model, folder: Path | None = None) -> Image.Image:
    """The reviewer's view of a note, every clicked point marked. folder: the mob's, for a view of an animation
    with what the game adds to it (the play data says what)."""
    shot = camera.Shot.from_dict(note["camera"])
    clips = play_clips(folder, model) if folder is not None and (shot.over or shot.standing) else None
    image = Image.fromarray(shot.render(model, mob_id, clips).rgb)
    for point in note_points(note):
        image = render.mark_point(image, *point["pixel"])
    return image


def compare(before: Image.Image, after: Image.Image, pixels) -> dict:
    """Pixels that differ in the whole view and in the REGION square centred on each clicked pixel. The
    region fields are those of the first pixel; with several, 'regions' has one entry per pixel.

    Both images carry the same marks, so their pixels never count as changed.
    """
    a, b = np.asarray(before.convert("RGB")), np.asarray(after.convert("RGB"))
    h, w = b.shape[:2]
    changed = np.ones((h, w), bool) if a.shape != b.shape else (a != b).any(axis=2)
    regions = []
    for x, y in pixels:
        x0, y0 = max(0, x - REGION // 2), max(0, y - REGION // 2)
        x1, y1 = min(w, x + REGION // 2), min(h, y + REGION // 2)
        regions.append({"region": [x0, y0, x1, y1], "region_changed": int(changed[y0:y1, x0:x1].sum()),
                        "region_pixels": (x1 - x0) * (y1 - y0)})
    evidence = {"view_changed": int(changed.sum()), "view_pixels": w * h, **regions[0]}
    if len(regions) > 1:
        evidence["regions"] = regions
    return evidence


def evidence_text(evidence: dict) -> str:
    def region(r):
        x0, y0, x1, y1 = r["region"]
        return f"{r['region_changed']}/{r['region_pixels']} px changed in the {x1 - x0}x{y1 - y0} region ({x0}, {y0})-({x1}, {y1})"
    regions = evidence.get("regions")
    around = (f"{region(evidence)} around the clicked point" if not regions else
              "around the clicked points: " + "; ".join(f"{i}. {region(r)}" for i, r in enumerate(regions, 1)))
    return f"{around}, {evidence['view_changed']}/{evidence['view_pixels']} px in the whole view"


def verify(folder: Path, note: dict, round_number: int = 1):
    """Render a point note's view from the current model and compare it with the before image of the round:
    the view the note was written on, or for a further round the after view of the round before it.

    Returns (evidence or None, after image or None, why it is not verified or None)."""
    before = shot_path(folder, note["number"], "before", round_number)
    if not before.is_file():
        return None, None, (f"there is no before image {before.relative_to(folder).as_posix()} (the images "
                            "are not committed: was the note written on another computer?)")
    try:
        image = render_note(note, folder.name, load_look(folder, note["model"]), folder)
    except (ValueError, KeyError, bbmodel.ModelError) as e:
        return None, None, f"the view cannot be rendered: {e.args[0] if e.args else e}"
    with Image.open(before) as old:
        evidence = compare(old, image, [p["pixel"] for p in note_points(note)])
    if not any(r["region_changed"] for r in evidence.get("regions") or [evidence]):
        what = "any of the clicked points" if evidence.get("regions") else "the clicked point"
        return evidence, image, f"the view did not change around {what}: " + evidence_text(evidence)
    return evidence, image, None


def resolve(folder: Path, number: int, reply: str, force: bool = False) -> dict:
    """The agent's answer to the note's latest round. A note on a point renders its view again ("after") and
    compares it with the round's before view; Unverified if nothing changed around the point, unless forced,
    which records the answer marked as unverified. Other notes resolve with the text alone. The answer keeps the
    change to the mob's sources since the last recorded state (record_change). A revert request answered ends
    the note as 'reverted', any other round as 'resolved'."""
    data = load_notes(folder)
    note = find_note(data, number)
    rounds = note_rounds(note)
    answer = {"at": now(), "text": reply}
    if note.get("point"):
        evidence, image, problem = verify(folder, note, len(rounds))
        if problem and not force:
            raise Unverified(problem)
        if image is not None:
            save_image(shot_path(folder, number, "after", len(rounds)), image)
        if evidence:
            answer["evidence"] = evidence
        if problem:
            answer["unverified"] = problem
    recorded, change = record_change(folder)
    if recorded:
        answer["change"] = change
    note["status"] = "reverted" if rounds[-1]["kind"] == "revert" else "resolved"
    (note["rounds"][-1] if note.get("rounds") else note)["reply"] = answer
    save_notes(folder, data)
    return note


# --- text for agents ---------------------------------------------------------------------------

def ref_points(note: dict) -> list:
    """The points of reference images a note is on: its target's, then the further ones (shift-clicks)."""
    target = note.get("target")
    return ([target] if target and target["kind"] == "ref" else []) + (note.get("refs") or [])


def _texel_text(target: dict) -> str:
    """A note on texels of an item's sprite: the texels (their bounds past MAX_POINTS) and what the reviewer
    painted on them, a ramp's step or a colour off the ramps, or cleared to transparent."""
    texels = target["texels"]
    if len(texels) <= MAX_POINTS:
        where = ", ".join(f"({x}, {y})" for x, y in texels)
    else:
        xs, ys = [x for x, _ in texels], [y for _, y in texels]
        where = f"{len(texels)} within ({min(xs)}, {min(ys)}) to ({max(xs)}, {max(ys)})"
    of = (f"the texture {target['item']} ({', '.join(target['faces'])})" if target.get("faces")   # a block's
          else f"the sprite of {target['item']}")
    text = (of + ", texel" + ("s " if len(texels) > 1 else " ") + where
            + " (x from the left, y from the top)")
    paint = target.get("paint") or []
    if paint:
        def one(p):
            if p["colour"] is None:
                return f"({p['x']}, {p['y']}) transparent"
            return (f"({p['x']}, {p['y']}) " + (f"{p['ramp']} step {p['step']} " if p["ramp"] else "off the ramps ")
                    + f"#{p['colour']}")
        text += "; painted by the reviewer as a sketch: " + ", ".join(map(one, paint))
    return text


def _paint(paint) -> list:
    """The texels a reviewer painted on a sprite with a texel note: [{x, y, colour, ramp, step}], colour RRGGBB
    or null for cleared to transparent, ramp and step null for a colour off the ramps."""
    if paint is None:
        return []
    if not isinstance(paint, list) or len(paint) > sprite.SIZE * sprite.SIZE:
        raise ValueError("paint must be a list of painted texels")
    seen = {}
    for p in paint:
        if not (isinstance(p, dict) and all(isinstance(p.get(k), int) and 0 <= p[k] < sprite.SIZE for k in "xy")):
            raise ValueError("a painted texel needs x and y on the sprite")
        colour, ramp, step = p.get("colour"), p.get("ramp"), p.get("step")
        if colour is not None and not (isinstance(colour, str) and re.fullmatch(r"[0-9a-f]{6}", colour)):
            raise ValueError("a painted texel's colour is RRGGBB in lower case, or null for transparent")
        if ramp is not None and not (isinstance(ramp, str) and VARIANT.match(ramp) and isinstance(step, int) and step >= 0):
            raise ValueError("a painted texel's ramp is a ramp's name with its step")
        seen[(p["x"], p["y"])] = {"x": p["x"], "y": p["y"], "colour": colour,
                                  "ramp": ramp if colour is not None else None,
                                  "step": step if colour is not None and ramp is not None else None}
    return list(seen.values())


def _point_text(note: dict) -> str:
    """Where a note is: a heading or card table, or every point it is on (the model's, the texture sheet's and
    the reference images'), all meant together."""
    target = note.get("target")
    if target and target["kind"] == "heading":
        return f"{target['file']}, heading \"{target['heading']}\""
    if target and target["kind"] == "card":
        return f"mob.toml, [{target['table']}]"
    if target and target["kind"] == "texel":
        return _texel_text(target)
    places = [_one_point(p) for p in note_points(note)] + [sketch.sheet_place(p) for p in note.get("sheet") or []]
    places += [f"reference image refs/{r['file']}, pixel ({r['pixel'][0]}, {r['pixel'][1]})" for r in ref_points(note)]
    if not places:
        return "general note (no point)"
    if len(places) == 1:
        return places[0]
    if len(places) == len(note.get("sheet") or []):
        return sketch.sheet_text(note["sheet"])
    return f"{len(places)} points, all meant together: " + "; ".join(f"{i}. {p}" for i, p in enumerate(places, 1))


def _one_point(point: dict) -> str:
    u, v = point["texel"]
    pivot = f", pivot ({', '.join(f'{c:g}' for c in point['pivot'])})" if point.get("pivot") else ""
    return (f"part {point['part'] or '(no group)'}, cube {point['cube']}, face {point['face']} ({point['side']}), "
            f"texel ({u}, {v}), point ({', '.join(f'{c:g}' for c in point['position'])}){pivot}")


def choice_text(choice: dict) -> list:
    letters = option_letters(choice)
    lines = [f"    choice: {choice['question']}"]
    for letter, option in zip(letters, choice["options"]):
        lines.append(f"      {letter}: {option['file']}" + (f"  ({option['label']})" if option["label"] else ""))
    if choice["answer"] == NEITHER:
        lines.append("    answer: neither option")
    else:
        index = letters.index(choice["answer"])
        lines.append(f"    answer: took {letters[index]} ({choice['options'][index]['file']})")
    return lines


# --- where a note was written ------------------------------------------------------------------

def model_version(path: Path) -> dict:
    """Which build of a model file this is: a short hash of its content and its modified time."""
    built = datetime.datetime.fromtimestamp(path.stat().st_mtime, datetime.timezone.utc)
    return {"hash": hashlib.sha256(path.read_bytes()).hexdigest()[:12], "built": built.strftime("%Y-%m-%dT%H:%M:%SZ")}


def model_kind(name: str, mob_id: str) -> str:
    """The main model, a form (or old variant), a coat of one, or an option file, in words."""
    try:
        file, coat = split_look(name)
    except ValueError:
        return f"the option file {name}"
    if file == f"{mob_id}.bbmodel":
        what = f"the main model ({file})"
    elif file.startswith(f"{mob_id}_"):
        what = f"the form '{file.removeprefix(f'{mob_id}_').removesuffix('.bbmodel')}' ({file})"
    else:
        return f"the option file {name}"
    return f"the coat '{coat}' of {what}" if coat else what


def look_label(name: str, mob_id: str) -> str:
    """A look in a few words for the page: 'female', 'dark', 'female, dark', 'main'."""
    file, coat = split_look(name)
    form = file.removesuffix(".bbmodel").removeprefix(mob_id).removeprefix("_")
    return ", ".join(x for x in (form, coat) if x) or "main"


def frame_count(animation, fps: int) -> int:
    """The frames /api/frames samples: one per 1/fps second, and for an animation that does not loop its last
    pose, also where its length is no whole number of frames."""
    if animation.loop == "loop":
        return max(1, int(round(animation.length * fps)))
    return math.ceil(round(animation.length * fps, 6)) + 1


def frame_times(animation, fps: int) -> list:
    """The time of each of those frames."""
    return [min(animation.length, i / fps) for i in range(frame_count(animation, fps))]


def where_text(note: dict) -> str | None:
    """The tab or view a note was written on, in plain words; None for notes written before it was kept."""
    view, target = note.get("view"), note.get("target")
    if not view:
        return None
    tab = f"the {TAB_NAMES[view['tab']]} tab"
    files = list(dict.fromkeys(f"refs/{r['file']}" for r in ref_points(note)))
    images = f"reference image{'s' if len(files) > 1 else ''} {', '.join(files)}"
    if target and target["kind"] == "ref":
        return f"{images}, " + ("enlarged" if view.get("ref") == "enlarged" else "beside the model") + f", on {tab}"
    if not note.get("camera"):
        return tab
    on = (["the model"] if note.get("point") or not (note.get("sheet") or files) else []) + (
        ["the texture sheet"] if note.get("sheet") else []) + ([images] if files else [])
    shot, parts = note["camera"], [f"{tab}, on " + " and ".join(filter(None, [", ".join(on[:-1]), on[-1]]))]
    if shot.get("flat") and view["tab"] != "model":
        parts.append("in flat grey")
    if shot.get("grid"):
        parts.append("texel grid on")
    if view.get("sheet") and not note.get("sheet"):
        parts.append("texture sheet open beside it")
    if view.get("compare"):
        parts.append(f"{view['compare']} beside it")
    return ", ".join(parts)


def animation_text(note: dict) -> str:
    """The animation a note on the model was written at, with what it was played over: its time, length and
    frame, playing or paused, and whether its loop section was held."""
    shot, playback = note["camera"], note.get("playback")
    if not shot.get("animation"):
        return "rest pose"
    text = f"{camera.playing_text(shot['animation'], shot.get('over'), shot.get('standing'))} at {shot.get('time') or 0:.2f} s"
    if playback:
        text += (f" of {playback['length']:.2f} s (frame {playback['frame']} of {playback['frames']} at "
                 f"{playback['fps']} fps, {'playing' if playback['playing'] else 'paused'}"
                 + (", its loop section held" if playback.get("held") else "") + ")")
    return text


def context_text(note: dict, mob_id: str, folder: Path | None) -> list:
    """The lines on where a note was written: the view, the model and its build, the animation."""
    lines = []
    where = where_text(note)
    if where:
        lines.append(f"    where: {where}")
    if note.get("model"):
        line = f"    model: {model_kind(note['model'], mob_id)}"
        version = note.get("version")
        if version:
            line += f", build {version['hash']} of {version['built']}"
            if folder is not None:
                path = folder / note["model"]
                if not path.is_file():
                    line += "; the file is gone"
                elif model_version(path)["hash"] != version["hash"]:
                    line += "; the model has been rebuilt since this note: it may describe an older state"
        lines.append(line)
    if note.get("camera"):
        lines.append(f"    animation: {animation_text(note)}")
    return lines


def note_text(note: dict, mob_id: str, card_stage: str | None = None, folder: Path | None = None,
              data: dict | None = None) -> list:
    """A note for the agent: the note, its answer and, for a thread, every further round in order with the
    current one marked. With the mob's folder it also says whether the model was rebuilt since, and with the
    notes (data) where the change a revert request asks to undo is."""
    rounds = note_rounds(note)
    lines = [f"#{note['number']}  [{note['stage']}] {note['created']}  {note.get('model') or ''}".rstrip()]
    if len(rounds) > 1:
        state = {"open": "open: answer it", "revert": "a REVERT REQUEST: answer it"}.get(note["status"], "answered")
        lines.append(f"    a thread of {len(rounds)} rounds, oldest first; round {len(rounds)} is the latest, {state}")
    model = note.get("model") or ""
    if model.startswith(f"{mob_id}_") or ":" in model:
        lines.append(f"    on {model_kind(model, mob_id)}: change that, not the main model")
    if card_stage is not None and note["stage"] != card_stage:
        lines.append(f"    written on the {note['stage']} tab: redo that stage's work (the card is in {card_stage})")
    lines += [f"    {line}" for line in note["text"].splitlines()
              or ([] if note.get("choice") or note.get("questions") else [""])]
    if note.get("original"):
        lines.append(f"    original: {' / '.join(note['original'].splitlines())}")
    lines += [f"    attached image: mobs/{mob_id}/review/attachments/{name}" for name in note.get("attachments") or []]
    if note.get("page_lang"):
        lines.append(f"    written with the page in {LANGUAGES.get(note['page_lang'], note['page_lang'])}")
    if note.get("choice"):
        lines += choice_text(note["choice"])
    elif note.get("questions"):
        lines += questions_text(note["questions"])
    else:
        lines.append(f"    at: {_point_text(note)}")
    lines += sketch.text(note.get("sketch"))
    lines += sketch.selection_text(note.get("selection"))
    lines += context_text(note, mob_id, folder)
    if note.get("camera"):
        shot = camera.Shot.from_dict(note["camera"])
        where = f"yaw {shot.yaw:g} pitch {shot.pitch:g} zoom {shot.zoom:g}, {shot.width}x{shot.height}"
        clicked = [f"({p['pixel'][0]}, {p['pixel'][1]})" for p in note_points(note)]
        if clicked:
            where += f", clicked pixel{'s' if len(clicked) > 1 else ''} {', '.join(clicked)}"
        lines.append(f"    camera: {where}")
        lines.append(f"    re-render: {shot.command(mob_id, note['model'])}")
    for earlier in note.get("earlier") or []:
        lines.append(f"    earlier reply ({earlier['at']}), reopened: {earlier['text']}")
    if note.get("reply"):
        lines += reply_text(note["reply"])
    for n, current in enumerate(rounds[1:], 2):
        lines += round_text(note, n, current, rounds, mob_id, folder, data)
    return lines


def round_text(note: dict, n: int, current: dict, rounds: list, mob_id: str, folder, data) -> list:
    """A further round of a note: the reviewer's instruction or revert request, and the answer once given."""
    when = current["created"] + (f", page in {LANGUAGES.get(current['page_lang'], current['page_lang'])}"
                                 if current.get("page_lang") else "")
    latest = n == len(rounds) and current["reply"] is None
    if current["kind"] == "revert":
        lines = [f"    round {n}, REVERT REQUESTED ({when}): undo what you changed for round {current['reverts']}"]
        if current["text"]:
            lines.append(f"      reason: {' / '.join(current['text'].splitlines())}")
    else:
        lines = [f"    round {n}, further instructions ({when}):"]
        lines += [f"      {line}" for line in current["text"].splitlines()]
    if current.get("original"):
        lines.append(f"      original: {' / '.join(current['original'].splitlines())}")
    lines += [f"      attached image: mobs/{mob_id}/review/attachments/{name}" for name in current.get("attachments") or []]
    if current["kind"] == "revert" and latest:
        reverted = rounds[current["reverts"] - 1].get("reply") or {}
        if folder is not None and data is not None:
            lines.append(f"      your change then: {change_text(folder, data, reverted, note['number'])}")
        lines.append("      keep what later notes changed on top of it; undo only this note's change, build, then "
                     f"answer: python tools/assets.py notes {mob_id} --resolve {note['number']} --reply \"...\"")
    elif latest:
        lines.append(f"      >>> the current instruction, not answered yet: python tools/assets.py notes {mob_id} "
                     f"--resolve {note['number']} --reply \"...\"")
    if current["reply"]:
        lines += ["  " + line for line in reply_text(current["reply"])]
    return lines


def reply_text(reply: dict) -> list:
    lines = [f"    reply ({reply['at']}): {reply['text']}"]
    if reply.get("evidence"):
        lines.append(f"    evidence: {evidence_text(reply['evidence'])}")
    if reply.get("unverified"):
        lines.append(f"    NOT VERIFIED (--force): {reply['unverified']}")
    return lines


def event_text(event: dict) -> str:
    page = f"; page in {LANGUAGES.get(event['page_lang'], event['page_lang'])}" if event.get("page_lang") else ""
    if event["kind"] in ("reopen", "confirm"):
        back = event.get("back") or {}
        where = f"stage '{back.get('stage')}'" + (", shipped" if back.get("shipped") else "")
        if event["kind"] == "confirm":
            return f"{event['at']}  confirmed: stage '{event['stage']}' is right again; back to {where}{page}"
        note = f" with note #{event['note']}" if event.get("note") else ""
        return (f"{event['at']}  reopened: stage '{event['stage']}'{note}, a detour from {where}: change that "
                "stage, rebuild the later ones, answer the notes and wait for the reviewer's confirm; the card's "
                f"stage and the approvals stay{page}")
    if event["kind"] == UPDATE:
        return (f"{event['at']}  update started: {event.get('text', '')}; the mob is as just before Ship, its "
                "approvals stand; the reviewer writes notes on any tab or reopens a stage, then presses Ship")
    if event["kind"] == WITHDRAW:
        what = "Ship" if event.get("of") == "ship" else f"the approval of stage '{event['stage']}'"
        return f"{event['at']}  you took back {what}: {event.get('text', '')}"
    what = "Ship" if event["kind"] == "ship" else f"approved: stage '{event['stage']}'"
    opened = event.get("open_notes") or []
    tail = "no open notes" if not opened else "WARNING: open notes " + ", ".join(f"#{n}" for n in opened)
    return f"{event['at']}  {what} ({tail}{page})"


def unanswered_since(data: dict, handled: dict) -> list:
    """The notes the last wait handed over that are in work and have had no answer since: the agent is still
    working on them, so the sources' copy is not renewed under its changes."""
    since = handled.get("at") or ""
    return [n["number"] for n in open_notes(data) if n["number"] in (handled.get("notes") or [])
            and not any(r["reply"] and r["reply"]["at"] >= since for r in note_rounds(n))]


def wait(folder: Path, timeout_minutes: float, poll: float = 0.25):
    """Block until there is something for the agent; returns (open notes, new events, numbers of notes the
    reviewer accepted since the last wait), or None on timeout.

    Something is there when a note is in work (new, with further instructions, a revert requested, or one the
    agent has not answered yet), the reviewer approved, shipped, reopened or confirmed since the last wait
    returned (review/handling.json counts the events handed over), or the page's language changed since then;
    a note the last wait handed over and still unanswered does not count while questions are open, so the
    agent that asked about it waits for the answers. Then it returns at once, with all notes in work, and review/waiting is removed: the agent works. Handing
    over a fresh batch (no note handed over before still unanswered) renews the copy of the mob's sources
    that the answers' diffs start from (take_snapshot). Only while there is nothing to hand over does it touch review/waiting, so the
    page shows the agent listening. A wait of at least MIN_LISTEN that runs out leaves review/waiting saying
    AGAIN: the agent runs it again at once, and the page keeps showing it listening for RERUN seconds."""
    def snapshot():
        try:
            return load_notes(folder)
        except (OSError, ValueError):
            return None
    handled = load_handling(folder) or {}
    seen_events = handled.get("events_seen", 0) if isinstance(handled.get("events_seen"), int) else 0
    seen_accepted = handled.get("accepted_seen") if isinstance(handled.get("accepted_seen"), list) else []
    seen_language = handled.get("language")
    deadline = time.monotonic() + timeout_minutes * 60
    beat = heartbeat_path(folder)
    beat.parent.mkdir(parents=True, exist_ok=True)
    listening = again = False
    try:
        while True:
            data = snapshot()
            if data is not None:
                notes = open_notes(data)
                events = [e for e in data["events"][seen_events:] if e["kind"] != WITHDRAW]     # the agent's own
                accepted = [n["number"] for n in data["notes"] if n["status"] == "accepted"]
                newly = [n for n in accepted if n not in seen_accepted]
                language = load_language(folder)
                # a note handed over and still unanswered while questions are open waits for their answers
                asking = set(unanswered_since(data, handled)) if load_questions(folder) else set()
                fresh = [n for n in notes if n["number"] not in asking]
                if fresh or events or newly or (language and language != seen_language):
                    numbers = [n["number"] for n in notes]
                    if not unanswered_since(data, handled) or load_snapshot(folder) is None:
                        take_snapshot(folder)
                    _write_json(handling_path(folder), {
                        "at": now(), "notes": numbers, "events_seen": len(data["events"]),
                        "accepted_seen": accepted, "language": language,
                        "events": [{k: e[k] for k in ("kind", "stage", "back") if k in e} for e in events]})
                    return notes, events, newly
            if listening:
                beat.touch()
            else:
                beat.write_text("", encoding="utf-8")         # listening now; not AGAIN from an earlier wait
                listening = True
            if time.monotonic() >= deadline:
                again = timeout_minutes * 60 >= MIN_LISTEN
                return None
            time.sleep(poll)
    finally:
        if again:
            beat.write_text(AGAIN, encoding="utf-8")
        else:
            beat.unlink(missing_ok=True)


# --- images attached to notes ------------------------------------------------------------------

def attachments_path(folder: Path) -> Path:
    return folder / "review" / "attachments"


def save_attachment(folder: Path, data: bytes) -> str:
    """Keep an image the reviewer attached (PNG, JPEG, GIF or WebP, at most MAX_ATTACHMENT bytes) in
    review/attachments/, named after its content, so the same image is kept once; its file name."""
    if len(data) > MAX_ATTACHMENT:
        raise ValueError(f"the image is larger than {MAX_ATTACHMENT // 2**20} MB")
    try:
        with Image.open(io.BytesIO(data)) as image:
            kind = image.format
            image.verify()
    except (OSError, SyntaxError, ValueError, Image.DecompressionBombError) as e:
        raise ValueError(f"the file is not an image that can be read: {e}") from e
    if kind not in ATTACHMENT_FORMATS:
        raise ValueError(f"only PNG, JPEG, GIF and WebP images can be attached, not {kind}")
    name = f"{hashlib.sha256(data).hexdigest()[:16]}.{ATTACHMENT_FORMATS[kind]}"
    path = attachments_path(folder) / name
    if not path.is_file():
        path.parent.mkdir(parents=True, exist_ok=True)
        tmp = path.with_suffix(".tmp")
        tmp.write_bytes(data)
        os.replace(tmp, path)
    return name


def forget_attachments(folder: Path, data: dict, names: list) -> None:
    """Remove the images of a deleted note that no other note names."""
    kept = {name for note in data["notes"] for r in note_rounds(note) for name in r.get("attachments") or []}
    for name in names:
        if name not in kept and ATTACHMENT_FILE.match(name):
            (attachments_path(folder) / name).unlink(missing_ok=True)


# --- the server --------------------------------------------------------------------------------

NOT_LISTENING = ("the agent is working: approve, Ship, reopen and confirm once the page says it waits for you; "
                 "notes can be written any time")

class Reply:
    def __init__(self, status: int, content_type: str, body: bytes):
        self.status, self.content_type, self.body = status, content_type, body


def _json(data, status=HTTPStatus.OK, sort=True) -> Reply:
    return Reply(status, "application/json; charset=utf-8",
                 json.dumps(data, sort_keys=sort, ensure_ascii=False, default=str).encode("utf-8"))


def _error(status, message) -> Reply:
    return _json({"error": message}, status)


def _page_file(path: str) -> Reply | None:
    """A file of the page in tools/review/ by its path there, / for index.html; only .html, .js and .css.
    None for a path that names no such file type (an API route, an image), so the other routes get it; a path
    that leaves the folder (.., an absolute path, a link out of it) or names no file is refused."""
    name = "index.html" if path == "/" else path[1:]
    ctype = PAGE_TYPES.get(os.path.splitext(name)[1])
    if ctype is None:
        return None
    file = (PAGE / name).resolve()
    if (name.startswith("/") or "\\" in name or ".." in name.split("/") or not file.is_relative_to(PAGE)
            or not file.is_file()):
        return _error(HTTPStatus.NOT_FOUND, "no such page")
    return Reply(HTTPStatus.OK, ctype, file.read_bytes())


def _heading_lines(text: str):
    """(line, heading or None) for each line of a Markdown text; headings inside code fences do not count."""
    fenced = False
    for line in text.splitlines():
        if line.lstrip().startswith("```"):
            fenced = not fenced
        m = None if fenced else re.match(r"^#{1,6}\s+(.*?)\s*#*\s*$", line)
        yield line, m.group(1) if m else None


def headings(text: str) -> list:
    """The Markdown headings of a text, outside code fences."""
    return [heading for _, heading in _heading_lines(text) if heading is not None]


def summary(text: str) -> list:
    """The bullet lines under the heading 'Summary' (without the bullet), up to the next heading."""
    found, inside = [], False
    for line, heading in _heading_lines(text):
        if heading is not None:
            if inside:
                break
            inside = heading == SUMMARY
        elif inside and re.match(r"^\s*[-*+]\s+", line):
            found.append(re.sub(r"^\s*[-*+]\s+", "", line).strip())
        elif inside and found and line.startswith((" ", "\t")) and line.strip():
            found[-1] += " " + line.strip()                 # a bullet continued on the next line
    return found


class App:
    """The page's endpoints, callable without a socket: handle(method, path, query, body) -> Reply."""

    def __init__(self, root: Path, mob_id: str, model_file: str | None = None):
        self.root = Path(root)
        self.mob_id = mob_id
        self.folder = asset_folder(self.root, mob_id)
        self.item = is_item(self.folder)
        card = card_file(self.folder)
        if not (self.folder / card).is_file():
            raise ValueError(f"{self.folder.parent.name}/{mob_id}/ has no {card}; claim it first")
        if self.item:
            items.write_held(self.root, mob_id)
        if model_file:
            model_path(self.folder, model_file)
        self.default_model = model_file or model_names(self.folder)[0]
        self.lock = threading.RLock()                 # model() is called while the lock is held (add_event)
        self._models = {}                 # look -> (file time, the look's model)
        self._files = {}                  # path -> (file time, the file's model as read)
        self._frames = {}
        self._clips = {}                  # look -> (the files' times, the look's play data)
        self.stopper = None               # set by serve(): stops the server

    def model(self, name: str):
        """The model of a look as the game shows it (load_look), read again when the file changed (the agent may be
        editing it)."""
        path = model_path(self.folder, name)
        stamp = path.stat().st_mtime_ns
        with self.lock:
            cached = self._models.get(name)
            if cached is None or cached[0] != stamp:
                file = self._files.get(path)
                if file is None or file[0] != stamp:
                    file = (stamp, bbmodel.load(path))
                    self._files[path] = file
                cached = (stamp, load_look(self.folder, name, file[1]))
                self._models[name] = cached
            return cached[1]

    def play_stamp(self) -> list:
        """The times of the card and the vocabulary, which the play data follows besides the model."""
        paths = (self.folder / "mob.toml", self.root / check.VOCABULARY)
        return [path.stat().st_mtime_ns if path.is_file() else 0 for path in paths]

    def clips(self, name: str) -> dict:
        """The play data of a look's model (play_clips), read again when the model, the card or the vocabulary
        changed."""
        stamp = (model_path(self.folder, name).stat().st_mtime_ns, *self.play_stamp())
        with self.lock:
            cached = self._clips.get(name)
        if cached is None or cached[0] != stamp:
            cached = (stamp, play_clips(self.folder, self.model(name)))
            with self.lock:
                self._clips[name] = cached
        return cached[1]

    def textures_of(self, file: str) -> set:
        """The texture names of one of the mob's model files."""
        self.model(file)
        return {t.name.removesuffix(".png") for t in self._files[model_folder(self.folder) / file][1].textures}

    def looks(self) -> list:
        return look_names(self.folder, self.textures_of)

    def handle(self, method: str, path: str, query: dict, body: bytes = b"") -> Reply:
        try:
            if path == "/api/questions" and method in ("GET", "POST"):
                return self.questions(method, body)
            page = _page_file("/item/index.html" if self.item and path == "/" else path) if method == "GET" else None
            if page is not None:
                return page
            if method == "GET" and path.startswith("/refs/"):
                return self.ref_image(path[len("/refs/"):])
            if method == "GET" and path.startswith("/shots/"):
                return self.shot_image(path[len("/shots/"):])
            if method == "GET" and path.startswith("/sprites/") and self.item:
                return self.sprite_image(path[len("/sprites/"):])
            if method == "GET" and path == "/api/item" and self.item:
                return self.item_info(query)
            if method == "GET" and path == "/api/set" and self.item:
                return self.item_set(query)
            if method == "GET" and path.startswith("/attachments/"):
                return self.attachment_image(path[len("/attachments/"):])
            route = {("GET", "/api/info"): self.info, ("GET", "/api/render"): self.render,
                     ("GET", "/api/scene"): self.scene, ("GET", "/api/texture"): self.texture,
                     ("GET", "/api/frames"): self.frames, ("GET", "/api/agent"): self.agent,
                     ("GET", "/api/pick"): self.pick, ("GET", "/api/notes"): self.notes,
                     ("POST", "/api/notes"): self.add_note, ("POST", "/api/events"): self.add_event,
                     ("POST", "/api/choice"): self.answer, ("POST", "/api/stop"): self.stop,
                     ("GET", "/api/refs"): self.refs, ("GET", "/api/concept"): self.concept,
                     ("GET", "/api/de"): self.german, ("POST", UPLOAD): self.add_attachment,
                     ("GET", "/api/palettes"): self.palettes,
                     ("POST", "/api/notes/accept"): self.accept_all,
                     ("POST", "/api/language"): self.language}.get((method, path))
            if route is not None:
                return route(query, body)
            m = re.match(r"^/api/notes/(\d+)$", path)
            if m and method in ("POST", "DELETE"):
                return self.change_note(method, int(m.group(1)), body)
            return _error(HTTPStatus.NOT_FOUND, "no such page")
        except (ValueError, KeyError) as e:
            return _error(HTTPStatus.BAD_REQUEST, str(e.args[0]) if e.args else "bad request")
        except bbmodel.ModelError as e:
            return _error(HTTPStatus.CONFLICT, f"the model cannot be read: {e}")

    def _model_name(self, query) -> str:
        return query.get("model") or self.default_model

    def info(self, query, body) -> Reply:
        """The stage, the models with their file times, and the requested model's animations (null: no model yet)
        with what the play data says of each (animation_info); plays changes when that may have changed."""
        if self.item:
            items.write_held(self.root, self.mob_id)         # the sprites may have been built again
        models = self.looks()
        name = self._model_name(query)
        if "model" in query or name in models:
            animations = animation_info(self.model(name), self.clips(name))
        else:
            name, animations = None, []
        return _json({
            "mob": self.mob_id, "model": name, "stage": card_stage(self.folder),
            "stages": list(stages_of(self.folder)), "pipeline": "item" if self.item else "mob",
            "models": models, "stamps": {m: (model_folder(self.folder) / split_look(m)[0]).stat().st_mtime_ns for m in models},
            "animations": animations, "plays": self.play_stamp(), "choice": self.choice_info(),
            "variants": [{"name": look_label(v, self.mob_id), "file": v, "built": v in models}
                         for v in wanted_looks(self.folder)[1:]],
            "forms": [{"name": f, "file": f"{self.mob_id}_{f}.bbmodel"} for f in form_names(self.folder) + variant_names(self.folder)],
            "coats": coat_names(self.folder),
            "views": {view: list(angles) for view, angles in render.VIEWS.items()},
            "size": list(render.CAMERA_SIZE),
        })

    def item_info(self, query) -> Reply:
        """An item's card; its members, each with its sprite's file time (null: not built yet) and its caption
        (items.captions); their grid by the axes down and across of the query (items.grid); the vanilla
        neighbours (items.neighbours); every axis value a set can be chosen by (items.all_values); and the game
        jar vanilla's sprites are read from (vanilla.source), null if there is none on this computer. An axis
        the card does not have is left to the default."""
        card = read_card(self.folder)
        named = items.axes(card)
        down, across = (query.get(key) if query.get(key) in named else None for key in ("down", "across"))
        return _json({"card": card, "members": self._captioned(self.mob_id, card), "axes": named,
                      "grid": items.grid(card, self.mob_id, down, across if across != down else None),
                      "neighbours": items.neighbours(self.root, card), "sets": items.all_values(self.root),
                      "vanilla": str(vanilla.source(self.root) or "") or None}, sort=False)

    def _captioned(self, item_id: str, card: dict, only=None) -> list:
        """The folder's members (those in `only` if given) with their sprites' file times, their captions and
        whether vanilla has an item of the same id (the member retextures it: its sprite is shown beside)."""
        folder = self.root / items.FOLDER / item_id
        found = []
        for member, caption in items.captions(self.root, card, item_id).items():
            path = folder / "game" / items.game_paths(member)["texture"]
            if only is None or member in only:
                found.append({"id": member, "stamp": path.stat().st_mtime_ns if path.is_file() else None,
                              "vanilla": vanilla.item_texture(self.root, member) is not None, **caption})
        return found

    def item_set(self, query) -> Reply:
        """The set of the query's axis and value across every item folder (items.set_groups), folder by folder:
        each its grid of the members with that value, captioned. Only this item's own members take notes."""
        axis, value = query.get("axis", ""), query.get("value", "")
        groups = []
        for item_id, card, laid in items.set_groups(self.root, axis, value):
            shown = {member for row in laid["cells"] for cell in row for member in cell}
            groups.append({"item": item_id, "own": item_id == self.mob_id, "grid": laid,
                           "members": self._captioned(item_id, card, shown)})
        return _json({"axis": axis, "value": value, "groups": groups}, sort=False)

    def sprite_image(self, name: str) -> Reply:
        """/sprites/<member>.png, a member of this item; /sprites/<item>/<member>.png, of another item folder's (a
        set across folders); /sprites/minecraft/<id>.png, vanilla's sprite of an item (vanilla.item_sprite)."""
        item_id, _, member = name.removesuffix(".png").rpartition("/")
        if item_id == vanilla.NAMESPACE.rstrip(":"):
            data = vanilla.item_sprite(self.root, member)
            return Reply(HTTPStatus.OK, "image/png", data) if data else _error(HTTPStatus.NOT_FOUND, "no vanilla sprite")
        item_id = item_id or self.mob_id
        try:
            known = item_id in items.item_ids(self.root) and member in items.members(items.read_card(self.root, item_id), item_id)
        except items.CARD_ERRORS:
            known = False
        if not known:
            return _error(HTTPStatus.NOT_FOUND, "no such sprite")
        path = self.root / items.FOLDER / item_id / "game" / items.game_paths(member)["texture"]
        if not path.is_file():
            return _error(HTTPStatus.NOT_FOUND, "the sprite is not built yet")
        return Reply(HTTPStatus.OK, "image/png", path.read_bytes())

    def stop(self, query, body) -> Reply:
        """Stop the server (`review <id> --stop`); the body names the mob, so a page of another mob is not stopped."""
        if _body(body).get("mob") != self.mob_id or self.stopper is None:
            raise ValueError(f"this is the review page of {self.mob_id}")
        self.stopper()
        return _json({"stopped": self.mob_id})

    def choice_info(self):
        """The open choice with each option's letter, file time and animations, or None."""
        choice = load_choice(self.folder)
        if choice is None:
            return None
        options = []
        for option, letter in zip(choice["options"], option_letters(choice)):
            try:
                stamp = option_path(self.folder, option["file"]).stat().st_mtime_ns
                animations = animation_info(self.model(option["file"]), self.clips(option["file"]))
            except (ValueError, OSError, bbmodel.ModelError):
                stamp, animations = None, []                 # rebuilt just now, or removed: shown as missing
            options.append({**option, "letter": letter, "stamp": stamp, "animations": animations})
        return {**choice, "options": options}

    def answer(self, query, body) -> Reply:
        """The reviewer's answer to the open choice: answer an option's letter or none, and an optional text."""
        req = _body(body)
        with self.lock:
            note = answer_choice(self.folder, req.get("answer"), str(req.get("text") or ""), self._lang(req))
        return _json(note, HTTPStatus.CREATED)

    def questions(self, method, body) -> Reply:
        """GET: the open questions, or null. POST: the reviewer's answers {asked, answers: [{picked, text}],
        attachments: [uploaded image names]}, one answer per question; they become a note."""
        if method == "GET":
            return _json({"questions": load_questions(self.folder)}, sort=False)
        req = _body(body)
        attachments = self._attachments(req.get("attachments"))
        with self.lock:
            note = answer_questions(self.folder, req.get("answers"), req.get("asked"), attachments, self._lang(req))
        return _json(note, HTTPStatus.CREATED)

    def concept(self, query, body) -> Reply:
        """The card, the concept texts (null where a file does not exist yet) and behaviour.md's summary lines."""
        docs = {}
        for name in concept_files(self.folder):
            path = self.folder / name
            docs[name] = path.read_text(encoding="utf-8", errors="replace") if path.is_file() else None
        return _json({"card": read_card(self.folder), "docs": docs,             # the card in its own order
                      "summary": summary(docs.get("behaviour.md") or "")}, sort=False)

    def german(self, query, body) -> Reply:
        """review/de.json: English text -> German, for the page's German mode; {} if missing or unreadable."""
        try:
            data = json.loads((self.folder / "review" / "de.json").read_text(encoding="utf-8"))
        except (OSError, ValueError):
            data = {}
        if not isinstance(data, dict):
            data = {}
        return _json({k: v for k, v in data.items() if isinstance(k, str) and isinstance(v, str)})

    def palettes(self, query, body) -> Reply:
        """The card's ramps and their colours (RRGGBB, darkest first), for the sketch's colour picker."""
        return _json(sketch.palettes(self.root, read_card(self.folder)), sort=False)

    def scene(self, query, body) -> Reply:
        """What the page's WebGL viewer draws, at rest: every cube's faces in its own rest coordinates
        (corners, texel coordinates, the face's texture rectangle, outward normal) and its world matrix
        (column-major, as WebGL takes it); the framing of render.camera_view and the face brightnesses
        of render.shade. Animations come from /api/frames in the same cube order."""
        name = self._model_name(query)
        model = self.model(name)
        rest = geometry.posed_quads(model)
        centre, radius = render.framing(rest)
        cubes = []
        for cube, matrix in geometry.cube_matrices(model):
            faces = [{"face": q.face, "corners": _rounded(q.points), "uvs": _rounded(q.uvs),
                      "rect": [float(v) for v in q.rect], "normal": _rounded(q.normal)}
                     for q in geometry.cube_quads(cube)
                     if q.rect[2] > q.rect[0] and q.rect[3] > q.rect[1]]      # as render.draw_quads skips them
            cubes.append({"name": cube.name, "part": render.part_path(cube), "faces": faces,
                          "matrix": _rounded(matrix.T.ravel()), "pivot": _pivot(cube)})
        texture = render.texture_array(model, self.mob_id)
        lo, hi = (np.concatenate([q.points for q in rest]).min(axis=0), np.concatenate([q.points for q in rest])
                  .max(axis=0)) if rest else (np.zeros(3), np.zeros(3))
        return _json({
            "model": name, "stamp": model_path(self.folder, name).stat().st_mtime_ns,
            "texture": None if texture is None else {"width": texture.shape[1], "height": texture.shape[0]},
            "frame": {"centre": _rounded(centre), "radius": radius, "margin": render.MARGIN,
                      "header": render.HEADER_HEIGHT, "label": render.LABEL_HEIGHT},
            "bounds": {"min": _rounded(lo), "max": _rounded(hi)},
            "shade": {"top": render.TOP, "front_back": render.FRONT_BACK, "left_right": render.LEFT_RIGHT,
                      "bottom": render.BOTTOM, "untextured": list(render.UNTEXTURED), "cutout": 26,
                      "edge": render.EDGE_DARKEN},
            "cubes": cubes,
        })

    def texture(self, query, body) -> Reply:
        """The texture the renderer uses (the one named after the mob, else the first) as a PNG."""
        texture = render.texture_array(self.model(self._model_name(query)), self.mob_id)
        if texture is None:
            return _error(HTTPStatus.NOT_FOUND, "the model has no texture")
        buffer = io.BytesIO()
        Image.fromarray(texture).save(buffer, format="PNG")
        return Reply(HTTPStatus.OK, "image/png", buffer.getvalue())

    def frames(self, query, body) -> Reply:
        """An animation's cube matrices (the scene's cube order, column-major), sampled at fps frames per
        second from 0 to its length with geometry.pose_offsets, the sampler of the renderer. With over (a clip
        it plays over) or standing (the ambients on), what the game adds to it is added (play.layered), the
        added clips clock seconds further on; the reply then names them: heard, and quiet for those a claim
        silences, and the period after which they show the same again (null: nothing is heard with it)."""
        name = self._model_name(query)
        fps = int(query.get("fps", FPS[0]))
        if fps not in FPS:
            raise ValueError(f"fps must be one of {', '.join(map(str, FPS))}")
        model = self.model(name)
        animation = preview.find_animation(model, self.mob_id, query.get("animation") or "")
        if animation is None:
            raise KeyError(f"no animation {query.get('animation')!r}")
        over, standing = query.get("over") or None, query.get("standing") in ("1", "true")
        clock = float(query.get("clock") or 0.0)
        if not (0 <= clock < float("inf")):
            raise ValueError("clock must be a number of seconds, not negative")
        key = (name, model_path(self.folder, name).stat().st_mtime_ns, animation.name, fps)
        if over or standing:
            key += (over, standing, clock, *self.play_stamp())
        with self.lock:
            cached = self._frames.get(key)
        if cached is None:
            times = frame_times(animation, fps)
            added = {}
            if over or standing:
                clips, clip = self.clips(name), preview.short_name(animation)
                poses = play.layered(model, clips, clip, times, over, standing, clock)
                heard = {other: parts for other, parts in play.heard(clips, clip, over, standing).items() if other != clip}
                added = {"over": over, "standing": standing, "clock": clock,
                         "heard": [other for other, parts in heard.items() if parts],
                         "quiet": [other for other, parts in heard.items() if not parts],
                         "period": play.period(clips, model, clip, over, standing)}
            else:
                poses = [geometry.pose_offsets(animation, t) for t in times]
            matrices = [[v for _, m in geometry.cube_matrices(model, pose) for v in _rounded(m.T.ravel())]
                        for pose in poses]
            cached = {"animation": preview.short_name(animation), "fps": fps, "length": animation.length,
                      "loop": animation.loop, "times": times, "matrices": matrices, **added}
            with self.lock:
                if len(self._frames) >= 8:           # a few animations of the shown models are enough
                    self._frames.clear()
                self._frames[key] = cached
        return _json(cached)

    def agent(self, query, body) -> Reply:
        """Whether the agent waits for the reviewer (`notes --wait` runs), its messages, newest first, and what the
        last wait handed it."""
        return _json({"waiting": agent_waiting(self.folder), "messages": load_messages(self.folder)[::-1],
                      "handling": load_handling(self.folder)})

    def _canvas(self, query):
        shot = camera.Shot.from_dict(query)
        name = self._model_name(query)
        return shot.render(self.model(name), self.mob_id, self.clips(name))

    def render(self, query, body) -> Reply:
        buffer = io.BytesIO()
        Image.fromarray(self._canvas(query).rgb).save(buffer, format="PNG", compress_level=1)
        return Reply(HTTPStatus.OK, "image/png", buffer.getvalue())

    def pick(self, query, body) -> Reply:
        x, y = int(query["x"]), int(query["y"])
        return _json(self._canvas(query).pick(x, y))

    def notes(self, query, body) -> Reply:
        """notes.json, with what its events still say (progress)."""
        with self.lock:
            data = load_notes(self.folder)
            return _json({**data, "progress": progress(data["events"], stages_of(self.folder))})

    def _target(self, target) -> dict:
        """A note on a reference image (file, pixel), a heading of a concept text (file, heading) or a table of
        the card (table)."""
        if self.item and isinstance(target, dict) and target.get("kind") == "texel":
            member = target.get("item")
            if member not in items.members(read_card(self.folder), self.mob_id):
                raise ValueError(f"the item has no member {member!r}")
            texels = target.get("texels")
            if not (isinstance(texels, list) and 0 < len(texels) <= sprite.SIZE * sprite.SIZE and all(
                    isinstance(c, list) and len(c) == 2 and all(isinstance(v, int) and 0 <= v < sprite.SIZE for v in c)
                    for c in texels)):
                raise ValueError(f"texels must be 1 to {sprite.SIZE * sprite.SIZE} [x, y] of the sprite")
            found = {"kind": "texel", "item": member, "texels": [list(c) for c in dict.fromkeys(map(tuple, texels))]}
            paint = _paint(target.get("paint"))
            return {**found, "paint": paint} if paint else found
        if not isinstance(target, dict) or target.get("kind") not in ("ref", "heading", "card"):
            raise ValueError("target must have kind ref, heading or card")
        if target["kind"] == "card":
            table = target.get("table")
            if table not in CARD_TABLES or not isinstance(read_card(self.folder).get(table), dict):
                raise ValueError(f"the card has no table {table!r}")
            return {"kind": "card", "table": table}
        name = target.get("file")
        if target["kind"] == "ref":
            if not isinstance(name, str) or not REF_FILE.match(name) or not (self.folder / "refs" / name).is_file():
                raise ValueError(f"there is no reference image {name!r}")
            x, y = (int(v) for v in target.get("pixel") or ())
            with Image.open(self.folder / "refs" / name) as image:
                w, h = image.size
            if not (0 <= x < w and 0 <= y < h):
                raise ValueError(f"pixel ({x}, {y}) is outside the {w}x{h} image")
            return {"kind": "ref", "file": name, "pixel": [x, y]}
        if name not in concept_files(self.folder) or not (self.folder / name).is_file():
            raise ValueError(f"there is no concept text {name!r}")
        heading = target.get("heading")
        if heading not in headings((self.folder / name).read_text(encoding="utf-8", errors="replace")):
            raise ValueError(f"{name} has no heading {heading!r}")
        return {"kind": "heading", "file": name, "heading": heading}

    def add_note(self, query, body) -> Reply:
        """Body: text, stage (the tab it was written on), and either target (a reference image, a heading or a
        card table) or model, camera (a shot) and pixel [x, y] or null, or pixels [[x, y], ...] for several
        points in that view (shift-clicks), and texels [[u, v], ...] clicked on the model's texture sheet
        (sketch.clean_sheet, kept as the note's sheet). Either may carry refs [{file, pixel}, ...]: further points
        on reference images (shift-clicks), kept as the note's refs. The server looks up the points and keeps the view, each point
        marked, as an image; a pixel with nothing drawn there is left out. Notes may be in any language; the agent stores an English text (set_english).
        A note on the model may carry the reviewer's sketch (sketch.clean), kept as the note's sketch, and what
        they selected (sketch.clean_selection), kept as the note's selection."""
        req = _body(body)
        text = str(req.get("text", "")).strip()
        if not text:
            raise ValueError("a note needs text")
        stage = req.get("stage") or card_stage(self.folder)
        if stage not in stages_of(self.folder):
            raise ValueError(f"stage must be one of {', '.join(stages_of(self.folder))}")
        attachments = self._attachments(req.get("attachments"))
        target, name, shot, points, image = None, None, None, [], None
        if req.get("target") is not None:
            target = self._target(req["target"])
        elif req.get("model") or self.default_model in self.looks():
            name = req.get("model") or self.default_model
            shot = camera.Shot.from_dict(req.get("camera") or {})
            pixels = req.get("pixels") if req.get("pixels") is not None else (
                [req["pixel"]] if req.get("pixel") is not None else [])
            if not isinstance(pixels, list) or len(pixels) > MAX_POINTS:
                raise ValueError(f"pixels must be a list of at most {MAX_POINTS} [x, y]")
            if pixels:
                canvas = shot.render(self.model(name), self.mob_id, self.clips(name))
                image = Image.fromarray(canvas.rgb)
                for pixel in pixels:
                    x, y = (int(v) for v in pixel)
                    point = canvas.pick(x, y)
                    if point and point["pixel"] not in [p["pixel"] for p in points]:
                        points.append(point)
                        image = render.mark_point(image, x, y)
                if not points:
                    image = None
        point = points[0] if points else None
        sheet = None
        if req.get("texels") is not None:
            if not name:
                raise ValueError("texels of the texture sheet go with a note on the model")
            texture_image = render.texture_array(self.model(name), self.mob_id)
            if texture_image is None:
                raise ValueError("the model has no texture")
            sheet = sketch.clean_sheet(req["texels"], self.model(name), texture_image.shape[1::-1])
        refs = []
        if req.get("refs") is not None:
            if not (name or target and target["kind"] == "ref"):
                raise ValueError("further reference points go with a note on the model or on a reference image")
            if not isinstance(req["refs"], list) or len(req["refs"]) > MAX_POINTS:
                raise ValueError(f"refs must be a list of at most {MAX_POINTS} {{file, pixel}}")
            for raw in req["refs"]:
                ref = self._target({**raw, "kind": "ref"} if isinstance(raw, dict) else raw)
                spot = {"file": ref["file"], "pixel": ref["pixel"]}
                same_as_target = target and target["kind"] == "ref" and [target["file"], target["pixel"]] == [*spot.values()]
                if spot not in refs and not same_as_target:
                    refs.append(spot)
        picked = None
        if req.get("selection") is not None:
            if not name:
                raise ValueError("a selection goes with a note on the model")
            picked = sketch.clean_selection(req["selection"], self.model(name))
        drawn = None
        if req.get("sketch") is not None:
            if not name:
                raise ValueError("a sketch goes with a note on the model")
            ramps = sketch.palettes(self.root, read_card(self.folder))
            drawn = sketch.clean(req["sketch"], self.model(name), ramps)
        view = self._view(req.get("view"), target)
        context = self._model_context(name, shot, view) if name else {}
        with self.lock:
            data = load_notes(self.folder)
            note = {"number": data["next"], "text": text, "stage": stage, "created": now(), "model": name,
                    "camera": shot.to_dict() if shot else None, "point": point, "status": "open", "reply": None}
            if len(points) > 1:
                note["points"] = points
            if target:
                note["target"] = target
            if sheet:
                note["sheet"] = sheet
            if refs:
                note["refs"] = refs
            if attachments:
                note["attachments"] = attachments
            if view:
                note["view"] = view
            if drawn:
                note["sketch"] = drawn
            if picked:
                note["selection"] = picked
            if self._lang(req):
                note["page_lang"] = self._lang(req)
            note.update(context)
            data["next"] += 1
            data["notes"].append(note)
            if image is not None:
                save_image(shot_path(self.folder, note["number"], "before"), image)
            save_notes(self.folder, data)
        return _json(note, HTTPStatus.CREATED)

    def _view(self, view, target):
        """Where the reviewer was, as the page sends it: the tab, the animation playing or paused and the frame
        it showed, an action's loop section held, the texture sheet or a model beside, a reference enlarged or
        beside. What does not fit is left out rather than refusing the note."""
        if not isinstance(view, dict) or view.get("tab") not in TABS + items.STAGES:
            return None
        kept = {"tab": view["tab"], "playing": view.get("playing") is True, "sheet": view.get("sheet") is True}
        if view.get("held") is True:
            kept["held"] = True
        if view.get("compare") in self.looks():
            kept["compare"] = view["compare"]
        if target and target["kind"] == "ref" and view.get("ref") in ("enlarged", "beside"):
            kept["ref"] = view["ref"]
        if view.get("fps") in FPS and isinstance(view.get("frame"), int) and view["frame"] >= 0:
            kept.update(fps=view["fps"], frame=view["frame"])
        return kept

    def _model_context(self, name, shot, view) -> dict:
        """A note's model build (version) and, at an animation, its length and the frame shown (playback),
        with the length from the model, not from the page, and whether its loop section was held. A shot
        with over or standing must be one the play data allows (play.heard)."""
        context = {"version": model_version(model_path(self.folder, name))}
        if shot.animation:
            animation = preview.find_animation(self.model(name), self.mob_id, shot.animation)
            if animation is None:
                raise KeyError(f"no animation {shot.animation!r}")
            view = view or {}
            fps = view.get("fps", FPS[0])
            frames = frame_count(animation, fps)
            frame = view.get("frame")
            if frame is None or frame >= frames:
                frame = min(frames - 1, int(round(shot.time * fps)))
            context["playback"] = {"length": animation.length, "fps": fps, "frame": frame, "frames": frames,
                                   "playing": view.get("playing", False)}
            clip = self.clips(name).get(preview.short_name(animation), {})
            if view.get("held") and play.section(clip):
                context["playback"]["held"] = True
            if shot.over or shot.standing:
                play.heard(self.clips(name), preview.short_name(animation), shot.over, shot.standing)
        return context

    def change_note(self, method, number, body) -> Reply:
        """The reviewer's actions on a note: delete it; accept an answered one (status accepted); give an
        answered, accepted or reverted one further instructions (status open, with text and optional
        attachments); or ask the agent to revert what it changed for the latest answer of an answered or
        accepted one (status revert, with an optional text: why). Only the agent answers a note (resolve)."""
        req = {} if method == "DELETE" else _body(body)
        attachments = self._attachments(req.get("attachments"))
        with self.lock:
            data = load_notes(self.folder)
            note = find_note(data, number)
            status = req.get("status")
            if method == "DELETE":
                data["notes"].remove(note)
                for n, current in enumerate(note_rounds(note), 1):
                    for which in ("before", "after"):
                        shot_path(self.folder, number, which, n).unlink(missing_ok=True)
                forget_attachments(self.folder, data, [name for r in note_rounds(note)
                                                       for name in r.get("attachments") or []])
            elif status == "accepted":
                if note["status"] != "resolved":
                    raise ValueError(f"note #{number} is {note['status']}; only an answered note can be accepted")
                note["status"] = "accepted"
            elif status in ("open", "revert"):
                kind = "instruction" if status == "open" else "revert"
                add_round(self.folder, note, kind, str(req.get("text") or ""), attachments, self._lang(req))
            else:
                raise ValueError("status must be accepted, open (further instructions) or revert (only the agent "
                                 "answers a note)")
            save_notes(self.folder, data)
        return _json(None if method == "DELETE" else note)

    def accept_all(self, query, body) -> Reply:
        """Accept the answered notes the page names, all or none: refused if one of them is no longer answered
        (the agent or another window changed it), so only what the reviewer saw answered is accepted."""
        numbers = _body(body).get("numbers")
        if not isinstance(numbers, list) or not numbers or not all(isinstance(n, int) for n in numbers):
            raise ValueError("numbers must be a list of note numbers")
        with self.lock:
            data = load_notes(self.folder)
            notes = [find_note(data, n) for n in dict.fromkeys(numbers)]
            changed = [f"#{n['number']} is {n['status']}" for n in notes if n["status"] != "resolved"]
            if changed:
                return _error(HTTPStatus.CONFLICT, "nothing accepted: " + ", ".join(changed) + "; look again")
            for note in notes:
                note["status"] = "accepted"
            save_notes(self.folder, data)
        return _json([n["number"] for n in notes])

    def language(self, query, body) -> Reply:
        """The language the reviewer selected on the page (lang en or de), for the agent (review/language.json)."""
        return _json({"lang": set_language(self.folder, _body(body).get("lang"))})

    def _lang(self, req) -> str | None:
        """The page's language when a request was sent: its own, else the one selected last."""
        lang = req.get("lang")
        return lang if lang in LANGUAGES else load_language(self.folder)

    def add_event(self, query, body) -> Reply:
        """A stage approved (kind stage_ok, the card's stage by default) or Ship; or a detour: a finished stage
        reopened (kind reopen, with an optional text that becomes a note on that stage; it keeps where the mob
        was) and the reviewer's confirm that ends it (kind confirm). Each with the time and the notes still open."""
        req = _body(body)
        kind = req.get("kind")
        if kind not in EVENTS:
            raise ValueError(f"kind must be one of {', '.join(EVENTS)}")
        stages = stages_of(self.folder)
        stage = req.get("stage") or card_stage(self.folder)
        if stage not in stages:
            raise ValueError(f"stage must be one of {', '.join(stages)}")
        if not agent_waiting(self.folder):
            return _error(HTTPStatus.CONFLICT, NOT_LISTENING)
        text = str(req.get("text") or "").strip()
        with self.lock:
            data = load_notes(self.folder)
            done = progress(data["events"], stages)
            current = card_stage(self.folder)
            if kind == "reopen" and stage not in done["approved"] and not done["shipped"] \
                    and stages.index(stage) >= stages.index(current):
                raise ValueError(f"stage {stage!r} is not finished; only an approved or earlier stage can be reopened")
            if kind == "confirm":
                if done["detour"] is None:
                    raise ValueError("no stage is reopened")
                stage = done["detour"]["stage"]
            if kind in ("stage_ok", "ship") and done["detour"] is not None:
                raise ValueError(f"stage {done['detour']['stage']!r} is reopened; confirm it first")
            variants = [] if self.item or is_block(self.folder) else wanted_looks(self.folder)[1:]
            if kind == "ship" and variants and not done["shipped"]:
                # with forms or coats, the animated stage is approved first; Ship then approves them with it
                if STAGES[-1] not in done["approved"]:
                    raise ValueError(f"approve the {STAGES[-1]} stage first; the forms and coats come after it")
                missing = [look_label(v, self.mob_id) for v in variants if v not in self.looks()]
                if missing:
                    raise ValueError(f"{', '.join(missing)} not built yet")
            event = {"kind": kind, "stage": stage, "at": now(),
                     "open_notes": [n["number"] for n in open_notes(data)]}
            if self._lang(req):
                event["page_lang"] = self._lang(req)
            if kind == "reopen":
                event["back"] = (done["detour"]["back"] if done["detour"]
                                 else {"stage": current, "shipped": done["shipped"]})
            if kind == "confirm":
                event["back"] = done["detour"]["back"]
            if kind == "reopen" and text:
                note = {"number": data["next"], "text": text, "stage": stage, "created": event["at"], "model": None,
                        "camera": None, "point": None, "status": "open", "reply": None}
                if self._lang(req):
                    note["page_lang"] = self._lang(req)
                data["next"] += 1
                data["notes"].append(note)
                event["note"] = note["number"]
            data["events"].append(event)
            save_notes(self.folder, data)
        return _json(event, HTTPStatus.CREATED)

    def refs(self, query, body) -> Reply:
        """The images in mobs/<id>/refs/ with their captions from refs/sources.json."""
        folder = self.folder / "refs"
        sources = {}
        try:
            sources = json.loads((folder / "sources.json").read_text(encoding="utf-8"))
        except (OSError, ValueError):
            pass
        found = []
        for path in sorted(folder.iterdir()) if folder.is_dir() else []:
            if path.is_file() and REF_FILE.match(path.name):
                info = sources.get(path.name) if isinstance(sources, dict) else None
                info = info if isinstance(info, dict) else {}
                found.append({"file": path.name, **{k: str(info[k]) for k in ("source", "licence", "note")
                                                    if k in info}})
        return _json(found)

    def ref_image(self, name: str) -> Reply:
        if not REF_FILE.match(name):
            return _error(HTTPStatus.NOT_FOUND, "no such image")
        path = self.folder / "refs" / name
        if not path.is_file():
            return _error(HTTPStatus.NOT_FOUND, "no such image")
        return Reply(HTTPStatus.OK, IMAGE_TYPES[name.rsplit(".", 1)[1].lower()], path.read_bytes())

    def shot_image(self, name: str) -> Reply:
        path = self.folder / "review" / "shots" / name
        if not SHOT_FILE.match(name) or not path.is_file():
            return _error(HTTPStatus.NOT_FOUND, "no such image")
        return Reply(HTTPStatus.OK, "image/png", path.read_bytes())

    # --- images attached to notes ------------------------------------------------------------------

    def add_attachment(self, query, body) -> Reply:
        """An image the reviewer attaches to a note, the file itself as the body; a note then names it
        (add_note's attachments). Uploaded when the note is sent, so a cancelled note leaves nothing behind."""
        return _json({"file": save_attachment(self.folder, body)}, HTTPStatus.CREATED)

    def _attachments(self, names) -> list:
        """A note's attachments: names of images uploaded to review/attachments/, at most MAX_ATTACHMENTS."""
        if names is None:
            return []
        if not isinstance(names, list) or len(names) > MAX_ATTACHMENTS:
            raise ValueError(f"attachments must be a list of at most {MAX_ATTACHMENTS} images")
        for name in names:
            if not isinstance(name, str) or not ATTACHMENT_FILE.match(name) \
                    or not (attachments_path(self.folder) / name).is_file():
                raise ValueError(f"there is no attached image {name!r}; upload it first")
        return list(dict.fromkeys(names))

    def attachment_image(self, name: str) -> Reply:
        path = attachments_path(self.folder) / name
        if not ATTACHMENT_FILE.match(name) or not path.is_file():
            return _error(HTTPStatus.NOT_FOUND, "no such image")
        return Reply(HTTPStatus.OK, IMAGE_TYPES[name.rsplit(".", 1)[1]], path.read_bytes())


def _pivot(cube):
    """The pivot of the cube's part in the cube's own rest coordinates, so that the cube's matrix (at rest or
    in any frame) takes it to where the part turns about; None for a cube outside every group."""
    if cube.parent is None:
        return None
    pivot = np.r_[cube.parent.origin, 1.0]
    if any(cube.rotation):          # undo the cube's own rotation, which its matrix applies after the part's
        o = np.array(cube.origin)
        own = geometry.translation(o) @ geometry.rotation(*cube.rotation) @ geometry.translation(-o)
        pivot = np.linalg.solve(own, pivot)
    return _rounded(pivot[:3])


def _rounded(values) -> list:
    """Numbers for JSON, without float noise (-0.0 becomes 0.0)."""
    return [round(float(v), 6) + 0.0 for v in np.asarray(values, dtype=np.float64).ravel()]


def _body(body: bytes) -> dict:
    try:
        data = json.loads(body.decode("utf-8") or "{}")
    except (UnicodeDecodeError, ValueError) as e:
        raise ValueError(f"the request is not JSON: {e}") from e
    if not isinstance(data, dict):
        raise ValueError("the request must be a JSON object")
    return data


class Handler(BaseHTTPRequestHandler):
    app: App = None

    def log_message(self, format, *args):
        pass

    def _allowed(self) -> bool:
        """Only this machine's own names (no DNS rebinding); a POST only as JSON, or an image to UPLOAD (no
        cross-site forms: a form sends neither type, cannot send DELETE, and another site's script cannot
        without a CORS answer this server never gives)."""
        host = (self.headers.get("Host") or "").rsplit(":", 1)[0]
        if host not in ("127.0.0.1", "localhost"):
            return False
        if self.command == "POST":
            ctype = self.headers.get("Content-Type") or ""
            if urlsplit(self.path).path == UPLOAD:
                return ctype.split(";")[0].strip() in IMAGE_TYPES.values()
            return ctype.startswith("application/json")
        return True

    def _discard(self, length: int) -> None:
        """Read and drop a refused request's body before answering, then close the connection: closed with
        unread data, a connection is reset (macOS), and the client gets the reset instead of the answer. A body
        beyond DISCARD_LIMIT is left unread."""
        self.close_connection = True
        left = length if length <= DISCARD_LIMIT else 0
        while left > 0:
            chunk = self.rfile.read(min(left, 1 << 16))
            if not chunk:
                break
            left -= len(chunk)

    def _serve(self):
        length = int(self.headers.get("Content-Length") or 0)
        if not self._allowed():
            self._discard(length)
            reply = _error(HTTPStatus.FORBIDDEN, "forbidden")
        else:
            url = urlsplit(self.path)
            query = {k: v[-1] for k, v in parse_qs(url.query).items()}
            if url.path == UPLOAD and length > MAX_ATTACHMENT:
                self._discard(length)
                reply = _error(HTTPStatus.REQUEST_ENTITY_TOO_LARGE,
                               f"the image is larger than {MAX_ATTACHMENT // 2**20} MB")
            elif url.path != UPLOAD and length > MAX_BODY:
                self._discard(length)
                reply = _error(HTTPStatus.REQUEST_ENTITY_TOO_LARGE, "too large")
            else:
                reply = self.app.handle(self.command, url.path, query, self.rfile.read(length) if length else b"")
        self.send_response(reply.status)
        self.send_header("Content-Type", reply.content_type)
        self.send_header("Content-Length", str(len(reply.body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(reply.body)

    do_GET = do_POST = do_DELETE = _serve


def server_path(folder: Path) -> Path:
    return folder / "review" / "server.json"


DYNAMIC_PORTS = range(49152, 65536)   # IANA's dynamic range: no service of the machine is registered there
PORT_TRIES = 20


def mob_port(mob_id: str) -> int:
    """The review page's own port of a mob in the dynamic range: the same at every start, so the reviewer's
    address keeps working, and most likely another than a page of another mob running beside it."""
    digest = int.from_bytes(hashlib.sha256(mob_id.encode()).digest()[:4], "big")
    return DYNAMIC_PORTS[digest % len(DYNAMIC_PORTS)]


class PageServer(ThreadingHTTPServer):
    """On Windows, address reuse lets a second server bind a port another one listens on, so a taken port would
    not be noticed there; elsewhere it only lets a restart take the port back at once."""
    allow_reuse_address = os.name != "nt"


def serve_free(app: App) -> ThreadingHTTPServer:
    """A server on the mob's own port, or, where that is taken (another worktree's page), on a free one of
    the dynamic range."""
    ports = [mob_port(app.mob_id)] + random.sample(DYNAMIC_PORTS, PORT_TRIES)
    for port in ports[:-1]:
        try:
            return serve(app, port)
        except OSError:
            pass
    return serve(app, ports[-1])


def serve(app: App, port: int) -> ThreadingHTTPServer:
    """A server on 127.0.0.1 (port 0: any free one); call serve_forever on it. Its port is kept in the
    uncommitted review/server.json, so `review <id> --stop` can ask it to stop (POST /api/stop)."""
    handler = type("BoundHandler", (Handler,), {"app": app})
    server = PageServer(("127.0.0.1", port), handler)
    app.stopper = lambda: threading.Thread(target=server.shutdown, daemon=True).start()
    _write_json(server_path(app.folder), {"port": server.server_address[1], "mob": app.mob_id})
    return server


def forget_server(folder: Path, port: int) -> None:
    """Remove review/server.json if it still names this server's port."""
    try:
        if json.loads(server_path(folder).read_text(encoding="utf-8")).get("port") == port:
            server_path(folder).unlink()
    except (OSError, ValueError, AttributeError):
        pass


def stop_server(folder: Path, timeout: float = 5) -> str:
    """Ask the mob's running review page to stop; what happened, as a sentence. Works the same on every system:
    an HTTP request to 127.0.0.1, no signals."""
    try:
        port = int(json.loads(server_path(folder).read_text(encoding="utf-8"))["port"])
    except (OSError, ValueError, KeyError, TypeError):
        return f"no review page of {folder.name} is running (no review/server.json)"
    request = urllib.request.Request(f"http://127.0.0.1:{port}/api/stop", method="POST",
                                     data=json.dumps({"mob": folder.name}).encode(),
                                     headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(request, timeout=timeout) as reply:
            reply.read()
    except (OSError, urllib.error.URLError):
        server_path(folder).unlink(missing_ok=True)       # nothing answers there: a stale file
        return f"no review page of {folder.name} answered on port {port}; it is not running"
    return f"stopped the review page of {folder.name} on port {port}"
