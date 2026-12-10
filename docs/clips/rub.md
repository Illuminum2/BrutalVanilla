# rub

An action: rubbing the cheek and neck against a trunk or rock to mark it
([vocabulary](../../style/animations.toml)). **Draft**: written from one
mob (tiger, 2026-12).

## What the animal does

- **Cats** (tigers, lynx, house cats) lean in and press the cheek, then
  the neck and flank, against the object and slide along it, the head
  rolling against it, eyes half shut; the feet stay where they are
  (general knowledge).

## Shape

The tiger's, 5.2 s, `Timeline(planted=LEGS)`, the trunk on its left:

1. **Leaning in**, 0 to 0.8 s: `LEAN`, body rolled 4 degrees, head turned
   22 and rolled 14 towards the trunk.
2. **Rubbing**, the loop section 1.4 to 3.0 s, one stroke:
   ```python
   body position z = between(wave(1.6, 1.6), 1.0, 4.2, fade=0.2)   # slides along
   head rotation z = between(wave(6, 1.6, 0.25), 1.0, 4.2, fade=0.2)
   head rotation y = between(wave(-5, 1.6), 1.0, 4.2, fade=0.2)
   ```
3. **Straightening**, 4.2 to 5.0 s.

- `planted=LEGS` keeps the soles in place while the body slides; the game
  places the mob beside the trunk.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
