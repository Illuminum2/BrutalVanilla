"""The commands for measuring and reviewing: preview --camera, measure, review and notes."""
import signal
import sys
import tomllib
from pathlib import Path
from urllib.parse import urlencode

from PIL import Image

from . import animate, bbmodel, camera, check, gait, items, measure, play, preview, review
from .blockreview import BlockApp
from .build import BuildError

WAIT_MINUTES = 1.5            # under the two minutes after which agent shells (Claude Code's) stop a command
NOTHING_YET = 3               # the exit code of a wait that timed out: nothing arrived, run it again


def add_camera_arguments(p) -> None:
    """The preview options of a free camera shot."""
    p.add_argument("--camera", metavar="YAW,PITCH",
                   help="one free orthographic view into preview/work/: degrees; yaw 0 is the front, 90 the "
                        "mob's left side; pitch 90 looks down")
    p.add_argument("--zoom", type=float, default=1.0, help="with --camera: 1 fits the whole model (default 1)")
    p.add_argument("--size", default="640x480", help="with --camera: image size WxH (default 640x480)")
    p.add_argument("--time", type=float, help="with --camera and --animation: seconds into the animation")
    p.add_argument("--over", metavar="CLIP", help="with --camera and --animation: the clip the game has under it "
                   "(a gait, or an action held in its loop section), added as the review page adds it")
    p.add_argument("--standing", action="store_true", help="with --camera and --animation: the ambients on")
    p.add_argument("--clock", type=float, default=0.0, help="with --over or --standing: seconds the added clips "
                   "have run on beyond --time (a note's re-render line gives it)")
    p.add_argument("--flat", action="store_true", help="with --camera: untextured grey")
    p.add_argument("--model", help="with --camera: another .bbmodel in the mob's folder, :<coat> for a coat (default <id>.bbmodel)")


def add_parsers(sub) -> None:
    p = sub.add_parser("measure", help="print the model's sizes and ratios (with --animation: rotations and feet)")
    p.add_argument("mob")
    p.add_argument("--animation", help="an animation's short name, e.g. walk")
    p.add_argument("--frames", type=int, default=8, help="frames sampled from the animation (default 8)")
    p.add_argument("--pose", help="a pose from POSES in build.py: its offsets, legs on the ground, parts sunk in")
    p.add_argument("--model", help="another .bbmodel in the mob's folder, :<coat> for a coat (default <id>.bbmodel)")
    p.set_defaults(run=cmd_measure)
    p = sub.add_parser("review", help="start the local review page for a claimed mob or item (127.0.0.1 only)")
    p.add_argument("mob", nargs="?", help="the mob's or item's id; with --set it may be left out (the set's first item)")
    p.add_argument("--port", type=int,
                   help="port (default: the mob's own in 49152-65535, or a free one there when it is taken)")
    p.add_argument("--model", help="another .bbmodel in the mob's folder, :<coat> for a coat (default <id>.bbmodel)")
    p.add_argument("--stop", action="store_true", help="stop the mob's running review page")
    p.add_argument("--set", metavar="AXIS=VALUE",
                   help="an item's page opened on the set of one axis value across every item folder, e.g. "
                        "source=bison; notes go to the item whose page it is")
    p.set_defaults(run=cmd_review)
    p = sub.add_parser("notes", help="print the reviewer's open notes; answer one; wait for the reviewer")
    p.add_argument("mob")
    p.add_argument("--render", action="store_true", help="write each open note's view to preview/work/note_<n>.png")
    p.add_argument("--resolve", type=int, metavar="N",
                   help="answer note N's latest round (the note, further instructions or a revert request), with "
                        "--reply; records the change to the mob's sources since the last recorded state")
    p.add_argument("--reply", help="with --resolve: what was changed, with numbers")
    p.add_argument("--force", action="store_true",
                   help="with --resolve: record the answer although the note's view did not change at its point")
    p.add_argument("--english", type=int, metavar="N",
                   help="with --text: note N's English text; the reviewer's words are kept as its original")
    p.add_argument("--text", help="with --english: the note in English")
    p.add_argument("--round", type=int, metavar="K",
                   help="with --english N: round K of note N's thread (1 is the note itself; default: the latest "
                        "round with the reviewer's text, the current instruction)")
    p.add_argument("--ask", metavar="TEXT",
                   help="show a message from you at the top of the review page (in the reviewer's language; "
                        "kept in review/messages.json, not committed); with --options: the question, in English")
    p.add_argument("--options", nargs=2, metavar=("A", "B"),
                   help="with --ask: offer two .bbmodel files inside the mob's folder (e.g. "
                        "mobs/<id>/options/a.bbmodel) side by side; the reviewer takes A, B or neither")
    p.add_argument("--labels", nargs="+", metavar="LABEL", help="with --options: a short label per option")
    p.add_argument("--letters", nargs=2, metavar=("N", "M"),
                   help="with --options: the options' names instead of A and B (1 to 3 letters or digits each), "
                        "e.g. for a later round: N or M")
    p.add_argument("--withdraw", metavar="REASON",
                   help="take back the reviewer's latest approval or Ship (in English: why) when you found a "
                        "problem or must work on the stage again; only before you set the next stage, and before "
                        "`ship` ran")
    add_question_arguments(p)
    p.add_argument("--wait", action="store_true",
                   help="return at once if a note is open (also with further instructions or a revert request) or "
                        "the reviewer approved, shipped, reopened, confirmed or changed the page's language since the "
                        "last wait, else block until that happens; exit code 3: nothing yet, run it again. "
                        "Run it in the foreground once nothing is left to do: only while it blocks does the page "
                        "show you waiting and offer approval. To read the notes while working, leave out --wait")
    p.add_argument("--timeout", type=float, default=WAIT_MINUTES,
                   help=f"with --wait: minutes (default {WAIT_MINUTES:g}, short enough for any agent shell)")
    p.set_defaults(run=cmd_notes)


def _folder(root, mob_id):
    try:
        return review.asset_folder(root, mob_id)
    except ValueError as e:
        sys.exit(str(e))


def _model(root, mob_id, model_file=None):
    """A model of the mob as the game shows it: <id>.bbmodel or a form's file, with :<coat> for a coat."""
    name = model_file or f"{mob_id}.bbmodel"
    try:
        file, _ = review.split_look(name)
    except ValueError as e:
        sys.exit(str(e))
    path = _folder(root, mob_id) / file
    if not path.exists():
        sys.exit(f"{path.relative_to(root).as_posix()}: missing")
    try:
        return review.load_look(path.parent, name)
    except (ValueError, bbmodel.ModelError) as e:
        sys.exit(str(e))


def cmd_camera(args) -> int:
    try:
        yaw, pitch = (float(v) for v in args.camera.split(","))
        width, height = (int(v) for v in args.size.lower().split("x"))
        shot = camera.Shot(yaw, pitch, args.zoom, width, height, args.animation, args.time or 0.0, args.part,
                           args.grid, args.flat, args.over, args.standing, args.clock)
        model = _model(args.root, args.mob, args.model)
        layered = args.over or args.standing
        canvas = shot.render(model, args.mob, review.play_clips(_folder(args.root, args.mob), model) if layered else None)
    except ValueError as e:
        sys.exit(f"bad camera: {e}")
    except KeyError as e:
        sys.exit(str(e.args[0]))
    path = args.root / "mobs" / args.mob / "preview" / preview.WORK / shot.filename()
    written = preview.write(path, Image.fromarray(canvas.rgb))
    print(f"{'wrote' if written else 'unchanged'} {path.relative_to(args.root).as_posix()}")
    return 0


def cmd_measure(args) -> int:
    model = _model(args.root, args.mob, args.model)
    try:
        card = tomllib.loads((_folder(args.root, args.mob) / "mob.toml").read_text(encoding="utf-8"))
    except (OSError, tomllib.TOMLDecodeError):
        card = {}
    size = card.get("size") if isinstance(card.get("size"), dict) else None
    lines = measure.model_report(model, args.model or f"{args.mob}.bbmodel", size)
    if args.pose:
        lines = animate.pose_report(model, args.pose, _pose(args))
    elif args.animation:
        animation = preview.find_animation(model, args.mob, args.animation)
        if animation is None:
            sys.exit(f"no animation '{args.animation}'; the model has: "
                     + ", ".join(a.name for a in model.animations))
        if args.frames < 1:
            sys.exit("--frames must be at least 1")
        name = preview.short_name(animation)
        table = card.get(name) if isinstance(card.get(name), dict) else {}
        stride = None
        if name in check.DISTANCE_TABLES and play.legs(model):
            stride = table.get("stride") or gait.read_stride(model, animation.name, play.legs(model))
        lines = measure.animation_report(model, animation, args.frames, stride)
        section = card.get("play", {}).get(args.animation, {}).get("loop") if isinstance(card.get("play"), dict) else None
        if section:
            play.check_table(lambda what, fix: None, card)
            section = card.get("play", {}).get(args.animation, {}).get("loop")
        if section and section[1] < animation.length:
            lines += [""] + play.seam_lines(animation, *section)
    print("\n".join(lines))
    return 0


def _pose(args):
    """The pose named args.pose from POSES in the mob's build.py."""
    script = _folder(args.root, args.mob) / "build.py"
    try:
        poses = animate.load_poses(script) if script.exists() else {}
    except BuildError as e:
        sys.exit(str(e))
    if args.pose not in poses:
        sys.exit(f"no pose '{args.pose}' in POSES of build.py; it has: {', '.join(poses) or 'none'}")
    return poses[args.pose]


def pose_still(args, model):
    """preview --pose: the pose's still, all six views or the one in --view."""
    return animate.render_pose(model, args.mob, args.pose, _pose(args), args.view)


def cmd_review(args) -> int:
    link = ""
    if args.set:
        try:
            axis, value = items.parse_set(args.set)
        except ValueError as e:
            sys.exit(str(e))
        found = items.members_with(args.root, axis, value)
        if not found:
            sys.exit(f"no item folder has a member with {axis} = {value}")
        args.mob = args.mob or found[0][0]
        link = "?" + urlencode({"set": f"{axis}={value}"})
    if not args.mob:
        sys.exit("give the mob's or item's id")
    if args.set and not review.is_item(_folder(args.root, args.mob)):
        sys.exit("--set opens an item's page; give an item's id")
    if args.stop:
        try:
            print(review.stop_server(_folder(args.root, args.mob)))
        except ValueError as e:
            sys.exit(str(e))
        return 0
    try:
        app = (BlockApp if review.is_block(_folder(args.root, args.mob)) else review.App)(args.root, args.mob, args.model)
    except ValueError as e:
        sys.exit(str(e))
    server = review.serve(app, args.port) if args.port is not None else review.serve_free(app)
    print(review.language_line(app.folder))
    print(f"review page for {args.mob}: http://127.0.0.1:{server.server_address[1]}/{link}  (stop it with: python "
          f"tools/assets.py review {args.mob} --stop, or Ctrl+C)", flush=True)
    print(f"next: give the contributor this address and keep working in the same turn; when nothing is left to do, "
          f"run python tools/assets.py notes {args.mob} --wait (your turn ends only there)", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()
        review.forget_server(app.folder, server.server_address[1])
    return 0


def cmd_notes(args) -> int:
    folder = _folder(args.root, args.mob)
    _print_language(folder, changes=not args.wait)          # a wait says a change with what it hands over
    if args.round is not None and (args.english is None or args.answer is not None):
        sys.exit("--round goes with --english <note> and --text, without --answer")
    if args.answer is not None or args.question or args.questions_file or _question_flags(args):
        return questions_command(args, folder)
    if args.english is not None:
        if not args.text:
            sys.exit("--english needs --text \"<the note in English>\"")
        try:
            note, n = review.set_english(folder, args.english, args.text, args.round)
        except (KeyError, ValueError) as e:
            sys.exit(str(e.args[0]))
        text = review.note_rounds(note)[n - 1]["text"]
        print(f"#{note['number']}{f' round {n}' if n > 1 else ''} in English: {text}")
        return 0
    if args.options:
        if not args.ask:
            sys.exit("--options needs --ask \"<the question, in English>\"")
        try:
            choice = review.offer_choice(folder, args.options, args.ask, args.labels, args.letters)
        except (ValueError, bbmodel.ModelError) as e:
            sys.exit(str(e))
        names = ", ".join(f"{o['letter']}: {o['file']}" for o in choice["options"])
        print(f"the review page shows the choice ({names}); now wait: python tools/assets.py notes {args.mob} --wait")
        return 0
    if args.ask is not None:
        try:
            message = review.add_message(folder, args.ask)
        except ValueError as e:
            sys.exit(str(e))
        print(f"the review page shows your message ({message['stage']} stage, {message['at']}); "
              f"now wait: python tools/assets.py notes {args.mob} --wait")
        _warn_german(folder)
        return 0
    if args.withdraw is not None:
        try:
            event = review.withdraw_approval(folder, args.withdraw)
        except ValueError as e:
            sys.exit(f"not taken back: {e}")
        print(review.event_text(event))
        print("the review page shows it and offers the approval again; work on the stage, then hand it over and "
              f"wait: python tools/assets.py notes {args.mob} --wait")
        return 0
    if args.resolve is not None:
        if not args.reply:
            sys.exit("--resolve needs --reply \"<what was changed, with numbers>\"")
        try:
            note = review.resolve(folder, args.resolve, args.reply, args.force)
        except KeyError as e:
            sys.exit(str(e.args[0]))
        except review.Unverified as e:
            sys.exit(f"not resolved #{args.resolve}: {e}\nChange the model and build it first; if the note needs "
                     "no visible change at that point, answer again with --force.")
        rounds = review.note_rounds(note)
        reply = rounds[-1]["reply"]
        what = "reverted" if note["status"] == "reverted" else "resolved"
        print("\n".join([f"{what} #{note['number']}" + (f" round {len(rounds)}" if len(rounds) > 1 else "")
                         + f": {reply['text']}"] + review.reply_text(reply)[1:]))
        print(f"    change recorded: {review.change_text(folder, review.load_notes(folder), reply, note['number'])}")
        print(f"when every open note is answered: python tools/assets.py notes {args.mob} --wait")
        return 0
    if args.wait:
        seen = (review.load_handling(folder) or {}).get("language")
        print(f"waiting for the reviewer (up to {args.timeout:g} minutes)...", flush=True)
        found = _wait(folder, args.timeout)
        if found is None:
            print(f"NOTHING YET in {args.timeout:g} minutes: run the same command again "
                  f"(python tools/assets.py notes {args.mob} --wait)")
            return NOTHING_YET
        notes, events, accepted = found
        changed = review.language_change(folder, seen)
        if changed:
            print(changed)
            print(review.language_line(folder))
        stage = review.card_stage(folder)
        data = review.load_notes(folder)
        print(f"ARRIVED: {len(notes)} open note(s){_reverts(notes)}, {len(events)} new approval/Ship/reopen/confirm "
              "event(s)" + (f", accepted by the reviewer: {', '.join(f'#{n}' for n in accepted)}" if accepted else "")
              + (", the reviewer's language changed" if changed else ""))
        for note in notes:
            print()
            print("\n".join(review.note_text(note, args.mob, stage, folder, data)))
        if events:
            print()
        for event in events:
            print(review.event_text(event))
        _print_state(folder)
        return 0
    data = review.load_notes(folder)
    notes = review.open_notes(data)
    stage = review.card_stage(folder)
    print(f"{args.mob}: {len(notes)} open note(s){_reverts(notes)} in "
          f"{review.notes_path(folder).relative_to(args.root).as_posix()}")
    for note in notes:
        print()
        print("\n".join(review.note_text(note, args.mob, stage, folder, data)))
        if args.render and note.get("camera"):
            model = _model(args.root, args.mob, note["model"])
            path = folder / "preview" / preview.WORK / f"note_{note['number']}.png"
            written = preview.write(path, review.render_note(note, args.mob, model, folder))
            print(f"    {'wrote' if written else 'unchanged'} {path.relative_to(args.root).as_posix()}")
    answered = [n for n in data["notes"] if n["status"] not in review.IN_WORK]
    if answered:
        print()
        print("answered:")
        for note in answered:
            rounds = review.note_rounds(note)
            thread = f" (a thread of {len(rounds)} rounds; the latest answer:)" if len(rounds) > 1 else ""
            print(f"  #{note['number']} {note['status']}: {note['text'].splitlines()[0] if note['text'] else ''}{thread}")
            if rounds[-1]["reply"]:
                print("\n".join("  " + line for line in review.reply_text(rounds[-1]["reply"])))
    if data["events"]:
        print()
        print("approvals, Ship and reopened stages:")
        for event in data["events"]:
            print("  " + review.event_text(event))
    _print_state(folder)
    return 0


def _print_language(folder, changes: bool = True) -> None:
    """The first lines of everything `notes` prints: the reviewer's language, and whether it changed since the
    last wait."""
    print(review.language_line(folder))
    changed = review.language_change(folder) if changes else None
    if changed:
        print(changed)


def _warn_german(folder) -> None:
    """While German is selected: the texts the page shows that review/de.json has no German for."""
    missing = review.missing_german(folder)
    if missing:
        shown = "; ".join(f'"{text}"' for text in missing[:5]) + ("; ..." if len(missing) > 5 else "")
        print(f"WARNING: German is selected, but mobs/{folder.name}/review/de.json has no German for "
              f"{len(missing)} text(s) the page shows now: {shown}")


def _reverts(notes) -> str:
    count = sum(n["status"] == "revert" for n in notes)
    return f" ({count} revert request(s))" if count else ""


def _wait(folder, timeout):
    """review.wait, stopped cleanly when the agent's shell ends the command (SIGTERM): it then removes
    review/waiting at once, so the page does not show the agent waiting after it has gone."""
    def stop(signum, frame):
        raise SystemExit(128 + signum)
    previous = signal.signal(signal.SIGTERM, stop)
    try:
        return review.wait(folder, timeout)
    finally:
        signal.signal(signal.SIGTERM, previous)


def _print_state(folder) -> None:
    """Where the mob stands: the approvals, Ship, an open detour, and a choice the reviewer has not answered."""
    data = review.load_notes(folder)
    done = review.progress(data["events"], review.stages_of(folder))
    print()
    print(f"now: approved {', '.join(done['approved']) or 'nothing'}; {'shipped' if done['shipped'] else 'not shipped'}"
          + (f"; stage '{done['detour']['stage']}' reopened (a detour), waiting for the reviewer's confirm"
             if done["detour"] else ""))
    pending = [n["number"] for n in data["notes"] if n["status"] in review.IN_WORK + ("resolved",)]
    if done["shipped"] and not done["detour"] and not pending:
        print("shipped, and every note is accepted: if you changed anything since Ship, commit and push the update "
              "now (workflow step 4); no second Ship is needed")
    choice = review.load_choice(folder)
    if choice:
        print(f"open choice ({choice['at']}), not answered yet: {choice['question']}  " + "  ".join(
            f"{letter}: {option['file']}" for letter, option in zip(review.option_letters(choice), choice["options"])))
    questions = review.load_questions(folder)
    if questions:
        print("\n".join(line[4:] for line in review.questions_text(questions, answered=False)))


# --- the agent's questions on the page -----------------------------------------------------------

def add_question_arguments(p) -> None:
    """notes: ask the reviewer questions that pop up over the review page (never in the conversation)."""
    p.add_argument("--question", metavar="TEXT",
                   help="ask the reviewer one question on the page, in English (German in review/de.json), with "
                        "--header and, for a choice, 2 to 4 --option; without --option it takes free text")
    p.add_argument("--header", metavar="TEXT",
                   help=f"with --question: a short header, up to {review.MAX_HEADER} characters (e.g. \"Tail\")")
    p.add_argument("--option", nargs="+", action="append", metavar=("LABEL", "DESCRIPTION"),
                   help="with --question, repeated 2 to 4 times: an option's label and an optional one-line "
                        "description; the page always offers an 'Other' text besides")
    p.add_argument("--recommend", type=int, action="append", metavar="N",
                   help="with --question: mark option N (1 for the first) as the one you recommend")
    p.add_argument("--multiple", action="store_true",
                   help="with --question: the reviewer may take several options (checkboxes, not radio buttons)")
    p.add_argument("--questions-file", metavar="PATH",
                   help='ask 1 to 4 questions at once from a JSON file {"questions": [{"header": ..., '
                        '"question": ..., "kind": "single"|"multiple"|"text", "options": [{"label": ..., '
                        '"description": ..., "recommended": true}]}]} (docs/review.md#questions)')
    p.add_argument("--answer", type=int, metavar="K",
                   help="with --english N and --text: the English text of answer K of note N's answered questions")


def _question_flags(args) -> bool:
    """Whether a flag that belongs to --question was given."""
    return bool(args.header or args.option or args.recommend or args.multiple)


def _one_question(args) -> dict:
    """The question of --question, --header, --option, --recommend and --multiple, as question_item takes it."""
    if not args.header:
        sys.exit(f"--question needs --header \"<a short header, up to {review.MAX_HEADER} characters>\"")
    options = []
    for values in args.option or []:
        if len(values) > 2:
            sys.exit('--option takes a label and at most one description: --option "Short" "a stub, as a bear\'s"')
        options.append({"label": values[0], "description": values[1] if len(values) > 1 else ""})
    for n in args.recommend or []:
        if not 1 <= n <= len(options):
            sys.exit(f"--recommend {n}: there are options 1 to {len(options)}")
        options[n - 1]["recommended"] = True
    if args.multiple and not options:
        sys.exit("--multiple needs 2 to 4 --option")
    return {"header": args.header, "question": args.question, "kind": "multiple" if args.multiple else None,
            "options": options}


def questions_command(args, folder) -> int:
    """notes --question / --questions-file: open questions on the page; notes --english N --answer K: an
    answer's English text."""
    if args.answer is not None:
        if args.english is None or not args.text:
            sys.exit("--answer goes with --english <note> and --text \"<the answer in English>\"")
        try:
            note = review.set_answer_english(folder, args.english, args.answer, args.text)
        except (KeyError, ValueError) as e:
            sys.exit(str(e.args[0]))
        print(f"#{note['number']}, answer {args.answer} in English: "
              f"{note['questions']['items'][args.answer - 1]['answer']['text']}")
        return 0
    if args.options:
        sys.exit("--options offers two models; ask questions without it")
    if args.questions_file and (args.question or _question_flags(args)):
        sys.exit("give one question with --question, or several in --questions-file, not both")
    if not args.questions_file and not args.question:
        sys.exit("--header, --option, --recommend and --multiple go with --question \"<the question, in English>\"")
    try:
        items = review.read_questions_file(Path(args.questions_file)) if args.questions_file else [_one_question(args)]
        questions = review.ask_questions(folder, items)
        if args.ask:
            review.add_message(folder, args.ask)
    except OSError as e:
        sys.exit(f"{args.questions_file}: {e.strerror}")
    except ValueError as e:
        sys.exit(str(e))
    print(f"the review page shows {len(questions['items'])} question(s) over the model"
          + (" and your message" if args.ask else "") + f"; now wait: python tools/assets.py notes {args.mob} --wait")
    print("\n".join(review.questions_text(questions, answered=False)))
    if args.ask:
        _warn_german(folder)
    return 0
