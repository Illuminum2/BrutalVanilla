"""python tools/assets.py <command> ..."""
import argparse
import string
import sys
import tomllib
from pathlib import Path

import numpy as np
from PIL import Image

from . import bbmodel, blocks, bbwrite, build, check, drops, geometry, items, joints, meat, play, preview, refs, render, review, reviewcmd, sprite, texture, workflow

ROOT = Path(__file__).resolve().parents[2]


def _load(root: Path, mob_id: str):
    """The main model as the game shows it without a coat (no coat's parts)."""
    path = root / "mobs" / mob_id / f"{mob_id}.bbmodel"
    if not path.exists():
        sys.exit(f"{path.relative_to(root).as_posix()}: missing")
    try:
        return review.load_look(path.parent, path.name)
    except bbmodel.ModelError as e:
        sys.exit(str(e))


def cmd_check(args) -> int:
    if sum((args.all, args.drops, bool(args.mob))) != 1:
        sys.exit("give one id, --all, or --drops")
    ids, item_ids, block_ids = [], [], []
    if args.all:
        ids = check.mob_ids(args.root)
        item_ids = items.item_ids(args.root)
        block_ids = blocks.block_ids(args.root)
    elif args.mob:
        (block_ids if _is_block(args.root, args.mob) else item_ids if _is_item(args.root, args.mob) else ids).append(args.mob)
    problems, warnings = [], []
    for mob_id in ids:
        if args.all:
            print(f"Checking mob {mob_id}", flush=True)
        problems += check.check_mob(args.root, mob_id, warnings)
    for item_id in item_ids:
        if args.all:
            print(f"Checking item {item_id}", flush=True)
        problems += items.check_item(args.root, item_id, warnings)
    for block_id in block_ids:
        if args.all:
            print(f"Checking block {block_id}", flush=True)
        problems += blocks.check_block(args.root, block_id, warnings)
    if args.all or args.drops:
        problems += drops.check_drops(args.root, warnings)
    for line in problems + [f"warning: {w}" for w in dict.fromkeys(warnings)]:
        print(line)
    checked = " and ".join(f"{len(n)} {what}(s)" for n, what in ((ids, "mob"), (item_ids, "item"), (block_ids, "block")) if n) or ("drop table" if args.drops else "0 mob(s)")
    print(f"{len(problems)} problem(s) in {checked}" + (f"; {len(set(warnings))} warning(s)" if warnings else ""))
    return 1 if problems else 0


def _is_item(root: Path, asset_id: str) -> bool:
    """Whether the id is an item's (a folder in items/) and not a mob's."""
    return (root / items.FOLDER / asset_id).is_dir() and not (root / "mobs" / asset_id).is_dir()


def _is_block(root: Path, asset_id: str) -> bool:
    """Whether the id is a block's (a folder in blocks/) and neither a mob's nor an item's."""
    return (root / blocks.FOLDER / asset_id).is_dir() and not (root / "mobs" / asset_id).is_dir() \
        and not (root / items.FOLDER / asset_id).is_dir()


def _build_block(args) -> int:
    if args.form or args.variant or args.out or args.compare or args.set:
        sys.exit("a block's build takes no options")
    try:
        done = blocks.build_block(args.root, args.mob)
    except (build.BuildError, sprite.SpriteError, ValueError) as e:
        sys.exit(str(e))
    for path, written in done:
        print(f"{'wrote' if written else 'unchanged'} {path.relative_to(args.root).as_posix()}")
    return 0


def _build_item(args) -> int:
    if args.form or args.variant or args.out or args.compare:
        sys.exit("an item's build takes no options but --set")
    try:
        done = items.build_item(args.root, args.mob)
        if args.set:
            done.append(items.write_set(args.root, args.mob, *items.parse_set(args.set)))
    except (build.BuildError, sprite.SpriteError, ValueError) as e:
        sys.exit(str(e))
    for path, written in done:
        print(f"{'wrote' if written else 'unchanged'} {path.relative_to(args.root).as_posix()}")
    return 0


def _save(root: Path, path: Path, image, scale=None) -> None:
    written = preview.write(path, image, scale)
    print(f"{'wrote' if written else 'unchanged'} {path.relative_to(root).as_posix()}")


def cmd_preview(args) -> int:
    if args.camera:
        return reviewcmd.cmd_camera(args)
    model = _load(args.root, args.mob)
    folder = args.root / "mobs" / args.mob / "preview"
    work = folder / preview.WORK
    if args.pose:
        image = reviewcmd.pose_still(args, model)
        _save(args.root, work / (f"pose_{args.pose}_{args.view}.png" if args.view else f"pose_{args.pose}.png"),
              image)
        return 0
    if args.distance:
        _save(args.root, work / "distance.png", render.distance_sheet(model, args.mob))
        return 0
    if args.view:
        try:
            image = render.single_view(model, args.mob, args.view, args.scale, args.part, args.margin, args.grid)
        except KeyError as e:
            sys.exit(str(e.args[0]))
        _save(args.root, work / (f"{args.view}_{args.part}.png" if args.part else f"{args.view}.png"), image)
        return 0
    if args.animation:
        animation = preview.find_animation(model, args.mob, args.animation)
        if animation is None:
            sys.exit(f"no animation '{args.animation}'; the model has: "
                     + ", ".join(a.name for a in model.animations))
        short = preview.short_name(animation)
        strip = render.animation_strip(model, args.mob, animation, args.frames, args.sheet_scale)
        _save(args.root, folder / f"anim_{short}_{args.frames}.png", strip, args.sheet_scale)
        _, frames = render.animation_frames(model, args.mob, animation, args.frames, args.scale)
        for view, cells in frames.items():
            for i, cell in enumerate(cells):
                _save(args.root, work / f"anim_{short}_{i}_{view}.png", Image.fromarray(cell))
        return 0
    # The turnaround, every strip already there (so none goes stale), and the single views.
    names = {"turnaround.png"} | ({p.name for p in folder.iterdir() if p.is_file()} if folder.is_dir() else set())
    for name in sorted(names):
        image = preview.make(model, args.mob, name, args.sheet_scale)
        if image is not None:
            _save(args.root, folder / name, image, args.sheet_scale)
    for view in render.VIEWS:
        _save(args.root, work / f"{view}.png", render.single_view(model, args.mob, view, args.scale))
    return 0


def cmd_uvmap(args) -> int:
    model = _load(args.root, args.mob)
    path = args.root / "mobs" / args.mob / "preview" / preview.WORK / "uvmap.png"
    _save(args.root, path, render.uv_map(model))
    return 0


def cmd_ascii(args) -> int:
    model = _load(args.root, args.mob)
    if not model.textures:
        sys.exit(f"{args.mob}: the model has no texture")
    card = tomllib.loads((args.root / "mobs" / args.mob / "mob.toml").read_text(encoding="utf-8"))
    ramps = {letter: texture.ramp(name, args.root) for letter, name in zip(string.ascii_lowercase, card["palettes"])}
    print("  ".join(f"{letter} = {name}" for letter, name in zip(ramps, card["palettes"])) + ", 0 darkest")
    sheet = texture.Sheet(model)
    sheet.pixels = np.array(model.textures[0].image().convert("RGBA"))
    print(f"{texture.colour_count(sheet.pixels)} colours in the texture")
    stats = {(s.cube, s.face): s.line() for s in texture.face_stats(sheet)}
    for cube in [args.cube] if args.cube else [c.name for c in model.cubes]:
        for face in [args.face] if args.face else geometry.FACES:
            try:
                grid = texture.ascii_face(sheet, cube, face, ramps)
            except KeyError as e:
                sys.exit(str(e.args[0]))
            head = f"{cube} {face}: {stats.get((cube, face), 'not seen')}"
            print(head if args.stats else f"\n{head}\n{grid}")
    return 0


def cmd_joints(args) -> int:
    if args.sweep is not None and not 0 < args.sweep <= 180:
        sys.exit("--sweep must be between 0 and 180 degrees")
    model = _load(args.root, args.mob)
    animations = model.animations
    if args.animation:
        animation = preview.find_animation(model, args.mob, args.animation)
        if animation is None:
            sys.exit(f"no animation '{args.animation}'; the model has: "
                     + ", ".join(a.name for a in model.animations))
        animations = [animation]
    print("\n".join(joints.report(model, f"{args.mob}.bbmodel", animations, args.sweep)))
    return 0


def cmd_build(args) -> int:
    if _is_block(args.root, args.mob):
        return _build_block(args)
    if _is_item(args.root, args.mob):
        return _build_item(args)
    if args.set:
        sys.exit("--set is for an item's build")
    folder = args.root / "mobs" / args.mob
    script = folder / "build.py"
    if not script.exists():
        sys.exit(f"{script.relative_to(args.root).as_posix()}: missing")
    params = {}
    if args.form and args.variant:
        sys.exit("give --form or --variant, not both")
    for kind in ("form", "variant"):
        name = getattr(args, kind)
        if name:
            if not check.SNAKE.match(name):
                sys.exit(f"'{name}' is not a {kind} name (snake_case, as in the card's [{kind}s])")
            params[kind] = name
    suffix = args.form or args.variant
    out = args.out or folder / (f"{args.mob}_{suffix}.bbmodel" if suffix else f"{args.mob}.bbmodel")
    try:
        data = bbwrite.dumps(build.run_script(script, **params).data())
    except build.BuildError as e:
        sys.exit(str(e))
    unchanged = out.exists() and out.read_bytes() == data
    before = bbmodel.load(out) if args.compare and out.exists() else None
    if not unchanged:
        out.write_bytes(data)
    print(f"{'unchanged' if unchanged else 'wrote'} {out.as_posix()}")
    if before is not None:
        print("\n".join(texture.compare(before, bbmodel.load(out))))
    if not suffix and not args.out:
        _write_play(args.root, args.mob)
    return 0


def _write_play(root: Path, mob_id: str) -> None:
    """Write mobs/<id>/<id>.play.json from the card, the vocabulary and the main model."""
    folder = root / "mobs" / mob_id
    try:
        card = tomllib.loads((folder / "mob.toml").read_text(encoding="utf-8"))
        vocabulary = tomllib.loads((root / check.VOCABULARY).read_text(encoding="utf-8"))
        model = bbmodel.load(folder / f"{mob_id}.bbmodel")
    except (OSError, tomllib.TOMLDecodeError, bbmodel.ModelError) as e:
        sys.exit(f"cannot write the play data: {e}")
    if not model.animations:
        return
    def report(what, fix):
        print(f"mobs/{mob_id}/mob.toml: {what}. {fix}")
    play.check_table(report, card)
    play.check_hit(report, card)
    path = play.file_path(folder)
    text = play.dumps(play.play_data(mob_id, card, model, vocabulary))
    unchanged = path.exists() and path.read_text(encoding="utf-8") == text
    if not unchanged:
        path.write_text(text, encoding="utf-8", newline="\n")
    print(f"{'unchanged' if unchanged else 'wrote'} {path.as_posix()}")


def cmd_play(args) -> int:
    _write_play(args.root, args.mob)
    return 0


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(prog="python tools/assets.py", description="Check, build and preview the assets: mobs and items.")
    parser.add_argument("--root", type=Path, default=ROOT, help=argparse.SUPPRESS)
    sub = parser.add_subparsers(dest="command", required=True)
    p = sub.add_parser("check", help="check a mob or an item (or all) against its layout guide")
    p.add_argument("mob", nargs="?")
    p.add_argument("--all", action="store_true")
    p.add_argument("--drops", action="store_true", help="check the drop table without rebuilding assets")
    p.set_defaults(run=cmd_check)
    p = sub.add_parser(
        "preview", help="render images into mobs/<id>/preview/",
        description="Without options: the turnaround sheet (committed) and the six single views in "
                    "preview/work/ (not committed). --animation: a sheet of poses plus single frames. "
                    "--view: one view, or with --part a close-up of a group or cube.")
    p.add_argument("mob")
    p.add_argument("--animation", help="an animation's short name, e.g. walk")
    p.add_argument("--frames", type=int, default=8, help="poses of the animation (default 8)")
    p.add_argument("--view", choices=list(render.VIEWS), help="write only this view, into preview/work/")
    p.add_argument("--part", help="with --view: close-up of this group (with its children) or cube")
    p.add_argument("--margin", type=float, default=4, help="with --part: texels around the part (default 4)")
    p.add_argument("--scale", type=int, default=render.VIEW_SCALE,
                   help=f"pixels per texel of single views and close-ups (default {render.VIEW_SCALE})")
    p.add_argument("--sheet-scale", type=int, default=render.SHEET_SCALE,
                   help=f"pixels per texel of the committed sheets (default {render.SHEET_SCALE})")
    p.add_argument("--grid", action="store_true", help="with --view or --camera: draw the texel grid")
    p.add_argument("--pose", help="a pose from POSES in build.py: a still of all six views into preview/work/, "
                                   "or one with --view")
    p.add_argument("--distance", action="store_true",
                   help="preview/work/distance.png: the mob at its on-screen size 4, 8, 16 and 32 blocks away")
    reviewcmd.add_camera_arguments(p)
    p.set_defaults(run=cmd_preview)
    p = sub.add_parser("build", help="run mobs/<id>/build.py and write the .bbmodel it builds; for an item, run items/<id>/icon.py and write its sprites and game files")
    p.add_argument("mob")
    p.add_argument("--out", type=Path, help="write here instead of mobs/<id>/<id>.bbmodel")
    p.add_argument("--form", help="call build(form=FORM) and write mobs/<id>/<id>_<form>.bbmodel")
    p.add_argument("--variant", help="for the old [variants]: call build(variant=VARIANT) and write "
                                     "mobs/<id>/<id>_<variant>.bbmodel")
    p.add_argument("--compare", action="store_true",
                   help="print how the texture changed against the previous build, per cube")
    p.add_argument("--set", metavar="AXIS=VALUE", help="for an item, also write preview/work/set_<axis>_<value>.png: "
                   "every member with that value from every item folder, as built (not committed)")
    p.set_defaults(run=cmd_build)
    p = sub.add_parser("play", help="write mobs/<id>/<id>.play.json, what the game needs to play the clips "
                                    "(build writes it too)")
    p.add_argument("mob")
    p.set_defaults(run=cmd_play)
    p = sub.add_parser("uvmap", help="write mobs/<id>/preview/work/uvmap.png, the labelled UV layout")
    p.add_argument("mob")
    p.set_defaults(run=cmd_uvmap)
    p = sub.add_parser("ascii", help="print texture faces as ramp indices, one cell per texel (row 0 at the top)")
    p.add_argument("mob")
    p.add_argument("--cube", help="only this cube")
    p.add_argument("--face", choices=list(geometry.FACES), help="only this face")
    p.add_argument("--stats", action="store_true",
                   help="only each face's line: texels seen, largest one-colour patch and square, colours")
    p.set_defaults(run=cmd_ascii)
    p = sub.add_parser("joints", help="print where parts meet: gaps, penetration and exposed faces at rest, "
                                      "through the animations and over a range of motion")
    p.add_argument("mob")
    p.add_argument("--animation", help="only this animation (default: all)")
    p.add_argument("--sweep", type=float, nargs="?", const=20.0, metavar="DEGREES",
                   help="turn each part alone up to this many degrees about each axis (default 20)")
    p.set_defaults(run=cmd_joints)
    reviewcmd.add_parsers(sub)
    workflow.add_parsers(sub)
    refs.add_parsers(sub)
    meat.add_parsers(sub)
    args = parser.parse_args(argv)
    if args.command == "preview":
        if args.frames < 1 or args.scale < 1 or args.sheet_scale < 1:
            parser.error("--frames, --scale and --sheet-scale must be at least 1")
        if args.part and not (args.view or args.camera):
            parser.error("--part needs --view or --camera")
        if args.distance and (args.view or args.animation or args.camera):
            parser.error("--distance takes no other view option")
        if args.pose and (args.animation or args.camera or args.distance or args.part):
            parser.error("--pose takes only --view")
        if args.view and (args.animation or args.camera):
            parser.error("use --view, --camera or --animation, one at a time")
        if args.time is not None and not (args.camera and args.animation):
            parser.error("--time needs --camera and --animation")
        if (args.over or args.standing) and not (args.camera and args.animation):
            parser.error("--over and --standing need --camera and --animation")
    return args.run(args)
