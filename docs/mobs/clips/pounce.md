# pounce

An action: crouch, a leap with the front paws reaching, landing
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

- **Cats** (lynx): a crouch with the hind-end wiggle, then a long, low
  leap at the prey, the forelegs reaching forward.
- **Foxes mousing** (fennec, red fox; from the fennec's references and
  general knowledge, not measured): the fox stops over a sound under
  the snow or sand, head down and ears forward, tips the head to place
  it, then jumps steeply up and comes down nose and front paws first.
  No wiggle: the hold is the listening.

## Shape

A hop on the spot: the game moves the mob, the clip only lifts the body
in a thrown arc (`arc(s)`, g about 210 texels/s², `8 h / T²`).

1. **Way in**, 0.3 s: the crouch, legs drawn up into the body
   (`legs(rot(5) + pos(0, 1, 0), ...)`), head down, ears forward.
2. **Hold**, the loop section, about 1 s: what precedes the leap (the
   cat's wiggle, the fox's head tipping `z=wave(7, 1.0)`).
3. **Way out**: the push (ease `in`, body nose up about the hind hips),
   the air (nose down), the landing front first (body about the front
   hips), a short hold with the nose in the ground, `settle` to rest.

```toml
[play]
pounce = { loop = [0.45, 1.45], claims = ["ear_right", "ear_left", "tail", "tail_tip"] }
```

- `Timeline(anim, ground=True)`: the crouch and the landing pass below
  the ground otherwise.
- A tail that droops at rest goes into the ground in the crouch: lift
  it (`tail=rot(-10)`), do not drop it (fennec).

## What went wrong before

Nothing yet from a reviewer.

## Examples

None the owner has called good yet. The lynx's (3.1 s, a leap height of
6 texels) and the fennec's (3.1 s, 8 texels, take-off 1.6 s, touchdown
2.15 s).
