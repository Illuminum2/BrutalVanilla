# dig

An action: scraping the ground with the front paws in turn, nose down
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From general knowledge: a cat or a fox digging stands on its hind legs'
spot, the front low over the hole, and scrapes fast with the forepaws in
turn, each reaching forward and pulling back under the chest; the head
looks into the hole. The sand cat digs prey out of the sand and its day
burrow this way.

## Shape

1. **Way in**, about 0.4 s: the front goes down (the body turned about
   10 degrees nose down about the hind hips), the head down about 30
   degrees and turned a little, the ears back against the sand.
2. **The hold**, the loop section: the strokes. Per forepaw a sine on its
   pitch, half a period apart:
   `x = between(wave(30, 0.4, phase), start, end, fade=0.1)`, phases 0
   and 0.5; the head bobs at twice the rate (`wave(3, 0.2)`), the body
   rolls a little with the strokes (`z = wave(2, 0.4)`). At least three
   strokes of each paw.
3. **Way out**, about 0.5 s: up again.

```toml
[play]
dig = { loop = [0.6, 2.2], claims = ["head", "front_leg_right", "front_leg_left"] }
```

- Plant the hind legs (`planted=HIND`) and give `ground=True`, so the
  lowered front's legs are drawn up instead of sinking.

## What went wrong before

- **Ground lift with `ground=True`** (platypus, 2026-12-11): tipping the body 10 degrees nose-down took the long bill below the ground, so the whole mob was lifted and the planted hind legs left their sockets (`joints`: gap 1.1 texel). Naming the head in `loose` (the bill is pushed into the earth) and 8 degrees fixed it.

## Examples

None called good by the owner yet.
