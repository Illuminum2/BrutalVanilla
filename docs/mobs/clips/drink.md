# drink

An action: lowering the head to water, sipping (the loop section) and
raising it ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

- **Giraffes** (Wikipedia, Commons photos of drinking giraffes): the neck
  is too short to reach the water with the legs straight, so the forelegs
  step out wide (or the knees bend), the neck lowers in one long arc and
  the head dips; between sips and at the end the head swings up fast.
- Short-necked animals simply lower the head; the legs stay put.

## Shape

The reticulated giraffe's 7.2 s:

1. **Way in**, 0 to 2.8 s: the forelegs splay (0 to 1.2 s), then the neck
   lowers with the ears late (to 2.8 s).
2. **Sips**, the loop section, 3.0 to 5.4 s: two sips of 1.2 s, the head
   10 degrees up and back down.
3. **Way out**, 5.4 to 7.0 s: the head up fast (ease out) to the splayed
   pose, then the legs come in.

- The splay: each foreleg rolled out 34 degrees about the shoulder, the
  shin rolled back by as much so the hoof stands flat, and the body
  pitched down about the hind hips by about what the splay shortens the
  leg (here 9 degrees); `measure --pose drink` shows the feet on the ground.
- The head: the neck's added pitch turns the head with it; give the head
  the opposite so the nose ends pointing down, not backwards (here neck
  -106, head +56). Tune the neck by `measure --pose`'s lowest point until
  the muzzle is at y 0.

## What went wrong before

- reticulated_giraffe: a neck pitch of -120 put the muzzle 4.4 texels
  under the ground; -106 brought it to -0.3. With the head's pitch left
  near 0 the nose pointed back between the forelegs.

## Examples

None yet called good by the owner.
