"""Propose a cooked meat ramp from a raw one (docs/items/meat.md, cooked from raw).

    python tools/assets.py cook meat_bison_raw            # print the proposal
    python tools/assets.py cook meat_bison_raw --write    # write style/palettes/meat_bison_cooked.hex

The proposal is a starting point: adjust it by hand against the vanilla anchors.
"""
import colorsys
import sys
from dataclasses import dataclass

from .texture import ramp

COOKED_SUFFIX = "_cooked"
RAW_SUFFIX = "_raw"


@dataclass(frozen=True)
class Cook:
    """How one kind of meat changes on cooking: each shade's hue moves `pull` of the way to `hue`, its
    saturation is multiplied by `saturation`, and its lightness becomes `lift + darken * lightness`."""
    hue: float
    pull: float
    saturation: float
    lift: float
    darken: float


# Calibrated so that cooking vanilla's beef, porkchop and chicken shades lands near their cooked textures.
KINDS = {
    "red": Cook(hue=18, pull=0.8, saturation=0.6, lift=0.02, darken=0.56),      # towards brown, duller, darker
    "white": Cook(hue=40, pull=0.8, saturation=0.7, lift=0.0, darken=1.0),     # the pink goes, warmer, as light
    "dark": Cook(hue=12, pull=0.8, saturation=0.6, lift=0.0, darken=0.9),      # sea mammals: stays near-black
}


def cook(raw: list, kind: str) -> list:
    """The cooked shades of a raw ramp, (r, g, b) tuples dark to light, by the rule of `kind`."""
    rule = KINDS[kind]
    cooked = []
    for colour in raw:
        h, l, s = colorsys.rgb_to_hls(*(c / 255 for c in colour))
        turn = (rule.hue - h * 360 + 180) % 360 - 180          # the shorter way round the hue circle
        h = (h * 360 + rule.pull * turn) % 360 / 360
        l = min(1.0, rule.lift + rule.darken * l)
        cooked.append(tuple(round(c * 255) for c in colorsys.hls_to_rgb(h, l, s * rule.saturation)))
    return cooked


def hex_lines(colours: list) -> str:
    return "".join(f"{r:02x}{g:02x}{b:02x}\n" for r, g, b in colours)


def describe(colour) -> str:
    h, l, s = colorsys.rgb_to_hls(*(c / 255 for c in colour))
    return f"{round(h * 360) % 360:3d}°, {s:.2f}, {l:.2f}"


def add_parsers(sub) -> None:
    p = sub.add_parser("cook", help="propose a cooked meat ramp from a raw one in style/palettes/, to adjust "
                                    "by hand (docs/items/meat.md)")
    p.add_argument("ramp", help="the raw ramp's name, e.g. meat_bison_raw")
    p.add_argument("--kind", choices=list(KINDS), default="red",
                   help="red meat, white meat or the near-black meat of sea mammals (default red)")
    p.add_argument("--write", action="store_true",
                   help="write style/palettes/<meat>_cooked.hex; refuses to replace an existing file")
    p.set_defaults(run=cmd_cook)


def cmd_cook(args) -> int:
    if not args.ramp.endswith(RAW_SUFFIX):
        sys.exit(f"'{args.ramp}' is not a raw ramp: its name ends in {RAW_SUFFIX}")
    path = args.root / "style" / "palettes" / f"{args.ramp}.hex"
    if not path.exists():
        sys.exit(f"there is no ramp style/palettes/{args.ramp}.hex")
    raw = ramp(args.ramp, args.root)
    cooked = cook(raw, args.kind)
    for before, after in zip(raw, cooked):
        print(f"{hex_lines([before]).strip()}  {describe(before)}  ->  {hex_lines([after]).strip()}  {describe(after)}")
    if args.write:
        name = args.ramp[:-len(RAW_SUFFIX)] + COOKED_SUFFIX
        out = path.with_name(f"{name}.hex")
        if out.exists():
            sys.exit(f"style/palettes/{name}.hex exists; edit it by hand or remove it first")
        out.write_text(hex_lines(cooked), encoding="utf-8", newline="\n")
        print(f"wrote style/palettes/{name}.hex; adjust it by hand and add its row to style/palettes/README.md")
    return 0
