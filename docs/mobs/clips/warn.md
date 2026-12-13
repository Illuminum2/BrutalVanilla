# warn

An action: the threat display before an attack
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-06.

## What the animal does

From memory, not yet checked against references: a large animal that
means to charge lowers its head and shows its weapon, lays the ears
back, raises the tail, snorts, and stamps or paws with one forefoot. It
may keep that up for a while, and then charges or gives way.

## Shape

1. **Way in**, about 0.5 s: into the threat pose, tail and ears a little
   late. A snort (a `twitch` of the head, 9 degrees) may follow at once.
2. **The stamp or the pawing**, the loop section: the whole display as
   it goes on, every stamp and snort of a round, 1 s or more. The rhinoceros
   lifts the right forefoot in 0.3 s and brings it down in 0.15 s with
   ease `in`, so it hits fast; its loop is two rounds of stamp, stamp,
   snort (1.35 s each), starting and ending in the still threat pose.
   The bison paws five strokes of 0.4 s.
3. **Way out**, under 1 s: back to rest.

```toml
[play]
warn = { loop = [0.95, 3.65], claims = ["tail", "ear_right", "ear_left"] }    # stamp, stamp, snort, twice
```

- Claim the tail and the ears: held up and laid back, they are the
  point of the pose. Leave the head free, so the game keeps it turned at
  the threat.
- A stamp moves a leg, so no gait plays under it and the mob stands.
- The rush is `run` and the hit is `attack`: neither is in this clip.

## What went wrong before

- **A loop seam that would not close** (sabre-toothed tiger, a cat's snarl with the jaw 60 degrees open): the Timeline's default key tolerance left a 0.03 texel jump in the head; `tolerance={"rotation": 0.05, "position": 0.005}` closed it. Put the jaw's wave periods inside the fades (two of 1.1 s in a 2.2 s loop).
- **Threat, rush and hit in one clip** (`charge`; rhinoceros, 2026-12):
  the game could not hold the threat or time the hit. The clip's first
  1.6 s became this action unchanged.
- **A sliver between the stamps** (rhinoceros 0.45 s, bison 0.4 s;
  2026-12): the loop was one stamp, with the first stamp in the way in
  and the last stamp or snort in the way out. Every stamp and snort is
  in the hold
  ([actions and loop sections](../animating.md#actions-and-loop-sections)).
- **A loop that ends on the hit kinks** (rhinoceros, 2026-12): `measure`
  printed a kink of 242 degrees per second on the stamping leg. Its loop
  now starts and ends in the still pose after a snort (20 degrees per
  second). The moose's still ends on the fourth landing (313): the same
  bounce as at every stamp inside the loop, with a jump of 0.
- **A stamp into a low neck** (woolly rhinoceros, 2026-12): the white
  rhinoceros's stamp (`rot(22) + pos(0, 2, 0)`) on a mob whose head
  hangs low pushed the upper arm 2.6 texels into the neck and the chest.
  `rot(18) + pos(0, 0.8, 0)` keeps what sinks inside the chest; the foot
  still lifts at the front.
- **Neither stamps nor paws** (walrus, 2026-12): the walrus's threat is
  the head raised with the tusks shown; its loop is a toss of the head
  up and to the side, 1 s. The body rises in front about the back of the
  belly (`rot(8, about=...)`), the legs planted.

## Examples

None the owner has called good yet. The bison's paws (`mobs/bison/build.py`,
`warn`), the rhinoceros's stamps.

The common ostrich's (2026-12): wings spread to 75 degrees and lifted,
the body scaled 1.04 x 1.03 (puffed plumage), the neck low; the hold is
two neck sways of 1.2 s with a hiss (`twitch(-8)` on the head) each and
a 0.2 s shiver of the wings. It claims the wings and the tail.
The hippopotamus's (2026-12): the threat yawn. The head comes up 28
degrees and the lower jaw (a part of its own, hinged under the ear)
drops 85 degrees by 0.8 s, ease `out`; the loop section (0.9 to 3.3 s)
holds it wide open while the head swings slowly, `wave(10, 2.4)` of yaw;
the jaw shuts fast first (to -20 in 0.2 s, ease `in`), then the head.
It claims the jaw and the ears, not the head.
A fish's threat display (white shark, 2026-12), 2.7 s: the hunch in 0.6 s (head down 8, tail down 8, pectorals dropped 25, the tail and fins 0.08 to 0.1 s late), held to 0.8 s so the lagged parts arrive, then a slow gape to 16 degrees and back as the loop section (0.8 to 2.2 s). A loop section that starts right at the pose's time while some parts lag does not close (`check` caught 1.3 degrees on a fin); start it after the last lag.
The griffon vulture's (2026-12) is a bird's squabble at food: neck low
and long, wings half raised, tail up, two hops at the rival (a position
on the body and both legs), the loop from the still threat to the still
threat. Its first loop started 0.1 s after the threat, while the tail's
lag was still arriving: `check` refused the seam (0.28 degrees). A
`hold` with `lag={}` before the loop starts fixed it. Wings going from
folded to half raised passed 2.5 texels through the body until the way
in went through a raised pose.
