# hide

An action: pressing flat to the ground to escape notice, before getting up
or bolting ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

From general knowledge: small cats of open country (the sand cat), hares
and many young animals drop flat when a threat comes near and stay
motionless, chin and ears down, the tail flat; when it comes too close
they bolt. The bolt is the game cutting into `run`, not part of this clip.

## Shape

1. **Way in**, fast, about 0.35 s, ease `out`: the body drops by the
   belly's height, the legs fold under it out of sight (front -90, hind
   +90 degrees), the head down to the ground, the ears flat out to the
   sides, the tail flat along the ground, a little after the body.
2. **The hold**, the loop section: dead still but for a shallow quick
   breath (`own` body scale `wave(0.015, 0.5)`).
3. **Way out**, about 0.65 s: up again. Mark it as the hurry stretch.

```toml
[play]
hide = { loop = [0.5, 2.35], hurry = { from = 2.35, to = 3.0, least = 0.3 }, claims = [every part] }
```

- The folded legs lie inside the body: `joints` reports the hind legs
  2 texels into the chest and the front legs 1 into the rump. They are
  hidden there; it is the loaf of [sleep](sleep.md).

## What went wrong before

Nothing yet.

## Examples

None called good by the owner yet.
