# Determinism

Why the same seed, definition and revision give the same object everywhere,
and why a tree keeps its branches as it grows.
Code: `game/objects/src/main/java/brutalvanilla/objects/Rng.java`.

Every random choice draws from its own keyed SplitMix64 stream,
`Rng.of(seed, name, keys...)` (for example the bough `"bough", tier, slot`), never
from a shared sequence. Growing a tree therefore keeps every earlier draw: the
same seed at a higher age keeps the trunk and every surviving bough with its ID
and height. Trigonometry is `StrictMath`. The same seed, definition and revision
give the same object on every machine.

Seeds are signed 64-bit integers. In JSON they travel as decimal strings
(`"9007199254740993"`), because JavaScript numbers lose integers above 2^53. A
whole JSON number is accepted too; anything else is `invalid_seed`.
