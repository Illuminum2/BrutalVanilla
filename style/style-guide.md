# Style guide

How our models, textures, animations and sounds look and sound. The
[checklist](#checklist) at the end is what you apply to one asset before
asking for review. The project owner approves the look of every mob
([review](../docs/review.md)).

**Vanilla is the reference.** A new asset should be impossible to pick out
as modded next to vanilla's. For inspiration, look at these, for the look
only; never copy from them ([CONTRIBUTING](../CONTRIBUTING.md#where-assets-may-come-from)):

| What | Inspiration |
|---|---|
| Textures and mob reworks | Barely Default (for example its wolves) |
| Creatures | Naturalist |
| Blocky creatures | WildlifeCraft (its Iberian Peninsula mobs): few boxes, detail in the texture |
| Animation | Fresh Animations (an aspiration, not a bar) |

## Textures

**Resolution.** 16×: one texel is 1/16 block. Entity textures are laid out
at the same pixel size as the model (one texel per model unit), as vanilla's
are. A small detail (eyes on a tiny mob, say) may use half texels only with
the owner's approval, listed under [Exceptions](#exceptions).

**Palette.** Every colour comes from a ramp in [palettes/](palettes/README.md):

- a **vanilla ramp**, the shades one vanilla material uses, ordered dark to
  light; or
- a **new ramp built the vanilla way:** about 4 to 8 shades; darker shades
  shift hue towards cool and highlights towards warm, rather than only
  getting darker or lighter. This is our reading of vanilla's textures, not
  a Mojang rule.

**Shading and detail.** Match current vanilla (the style since the 1.14
texture update): low noise, readable shapes, soft contrast, light from the
top left. No pure black, no outlines.

**No flat areas.** Every larger area is broken up by default: the
neighbouring steps of its ramp mixed in by clumped noise and dithering,
a few single texels or tiny clusters a step lighter or darker, darker
towards the belly and at joints. A gradient is never a smooth blend:
it is ramp steps whose borders are dithered. No large patterns unless
the animal has them. A uniform area only where the thing is uniform (a
claw, a beak), said in a comment in `texture.py`. Keep the palette
small: 3 to 5 steps of one ramp on a surface, about 8 to 16 colours in
the whole texture (`check` warns at a one-colour block of 6×6 texels,
more than 7 colours on a face or 16 in all).

**Making textures.** Paint by hand, or write a script (`texture.py` in the
mob's folder) that places texels by fixed rules and a seeded pattern, then
touch up details by hand. Vanilla's texture files may not be copied,
changed or committed; a ramp sampled from them may.

## Models

**Geometry.** Cube sizes are whole texels. Parts rotate freely when
animated; their rest pose is normally on the grid, but a part may rest at
an angle where the animal's anatomy does: a tail that hangs or points up,
drooping ears, a perching bird's body, a sloping neck. An angled box is
better than a staircase of small boxes for the same shape. Silhouettes stay
boxy and readable.

**Blocky, not 3D pixel art.** A mob is a few clean boxes with the detail
painted on them, not a sculpture of many small boxes and 1-texel steps.
That "3D pixel art" look is the most common reason a model is sent back.

- One box per body part where the part is one shape: neck, head, muzzle,
  ears, tail, and each leg a plain column (an upper and a lower box only
  where the leg visibly bends). The body may be two or three boxes shaped
  to the animal: the ibex (#31) has a deep chest (8×10×8) and a lower rump
  (8×8×6), which gives it its shoulder line. That is a little more than
  vanilla does; vanilla's animals will be reworked to match later. No stair-stepped layers to round a back, belly, cheek or haunch.
- Detail goes in the texture: spots and stripes, toes and claws, ruffs and
  beards lying on the body, pale stockings, eye rings.
- A small box only for what sticks out and reads from a few blocks away:
  ear tufts, a beard hanging free, tusks, horns, antlers.
- Shape a curve or a slope with a few boxes set at an angle, not with
  stair-stepped small ones. The golden eagle (`mobs/golden_eagle/`, 20
  boxes) is the example: its body rests tilted at the perch angle, wings and
  tail are folded by turning whole parts, and the wing-tip fingers are thin
  plates. An angled box adds detail without tiny voxels.
  The badger (#17) does the same for a complex head: skull, muzzle and
  snout are three boxes, the muzzle and snout one group tipped 12° nose
  down so the nose bridge slopes instead of stepping, and the nose pad is
  painted, not built.
- Antlers and horns are real 3D boxes, thin branching tines, not flat
  planes; the bodies are what stays simple.
- Before the first box, look at the most similar mobs already in `mobs/`
  and at the vanilla neighbour: their box count, leg thickness and head to
  body ratio. A new mob has no more boxes than its closest neighbour of a
  similar size unless the animal needs them, and the owner agrees.
- A large animal may carry a little more detail than a small one, under
  the same rule.

**Flat parts.** A thin part may be a plane (a cube of zero thickness)
instead of a box, as vanilla does for the warden's head tendrils: ears,
fins, whiskers, mostly on smaller mobs. Antlers and horns are 3D boxes,
not planes. A box stays the default
where the part is thick enough to read as one. How far a larger mob goes
fully 3D is decided per mob with the owner.

**Proportions** are decided per mob with the owner. The common ground: the
mob reads from far away (a clear silhouette and head), uses as few boxes as
it needs, and stands next to vanilla's cow, fox, frog or camel without
looking much more detailed (a body of a few shaped boxes is fine; see
[blocky, not 3D pixel art](#models)). Small critters stay simpler; large standout
creatures may have more parts. The parts and their names come from the
mob's [rig](../rigs/README.md); the technical rules are in
[the layout](../docs/mobs/layout.md#model-rules-the-checker-enforces).

**Size.** One block is one metre, and the real animal's size is where a
mob's size starts: its head and body length and its shoulder height, from
the literature, not from a picture.

- Compare body with body: measure the animal and the model without the
  tail, ears, horns and antlers, which shift the numbers a lot (a
  squirrel's tail, a stag's antlers). `measure` prints each part's box.
- Before settling the size, look at the most similar mobs already in
  `mobs/`, in build and in real size: what the real animals measure, what
  our models of them measure (`measure <id>`), and so how much larger or
  smaller than life we made them. The new mob keeps that relation: an
  animal that is larger in life than its neighbour is larger here too.
- A small animal may be up to twice its real size, so that it has enough
  texels to be modelled at all (the red squirrel, the skunk, the marmot).
  Larger than that needs the owner.
- Rounding for the style is fine, also where it makes one dimension larger
  than in life: the marmot's round body, a Minecraft-shaped lynx with
  wider shoulders. The animal must still read as itself and stand right
  next to its neighbours.
- A medium or large animal stays near its real size, within what the
  rounding above adds. It is not shrunk or enlarged to fit a vanilla mob.

### Mob reworks

Some vanilla animals may get a reworked model, like Barely Default's wolf. A
rework keeps the vanilla silhouette and character recognisable, comes with
a matching texture drawn from scratch in the vanilla style, and needs the
owner's approval per animal, listed under [Exceptions](#exceptions).

## Animation

Lively, tiered by the mob's role. The card names the tier.

| Tier | Which mobs | What they get |
|---|---|---|
| Ambient | Small critters, fish, insects | Vanilla-level walk or swim, and breathing |
| Common | Farm animals, hostiles and most creatures | Ambient, plus secondary motion: the sway and the gestures its rig and size call for (animating: [ambients](../docs/mobs/animating.md#ambients), [gestures](../docs/mobs/animating.md#gestures)), blinking, weight in the walk |
| Signature | A few standout mobs, bosses | Fresh Animations level: more gestures and actions of its own, reactions, anticipation and follow-through |

The tier is the least a mob gets, not a limit. Every mob also gets what
its rig wants (`rigs/<rig>.toml`: for a walking mob a run, a way to eat
and sleeping; for a bird taking off and landing too), and one or two
motions of its own that make it this animal (the bear rearing, the
marmot's whistle). The pack aims for an expressive style, so a mob also
gets the animations its idea lists (a warning, an attack), in the idea's
order of importance. A first version may ship the first few and add the
rest later. The names come from the
[animation vocabulary](animations.toml).

**Blinking** swaps the texture: a second texture `<id>_blink` that differs
only in the eye texels, shown by the game for a few ticks. Use an eyelid
part only where the eye is a part of its own (a frog's, say); on a flat
face a whole-texel lid stands proud or flickers against the face. A
texture-swap blink counts as blinking for the common tier.

**Believable motion:**

- **Think of the body as linked parts.** Before keying, name the joints,
  what drives each part (a muscle, gravity, another part pulling on it) and
  which parts move together. Passive parts follow the body late and
  smaller: ears, tail, belly. Decide for each pair whether it moves in
  sync, independently or barely at all.
- **Ask "does the real animal do this?"** for every motion, standing above
  all (does a bear flick one ear while it stands?). Look at footage of the
  animal, not at other mods.
- **Motion matches the ground.** In a walk the planted feet must stand
  still on the ground while the body moves over them. The game plays a
  walk by distance walked, so this holds for any stride: choose the swing
  for the look (calm for heavy mobs, wide for light ones) and let the gait
  tool work out the stride and the planted feet; never key the legs by
  eye.
- **Nothing pops out of the surface.** A part that only shows during an
  animation (an eyelid sliding out of the face, a jaw through the snout)
  looks wrong even for a few ticks. Use a texture swap, or keep the part
  visible at rest.

## Sound

Sounds are not collected yet; ask the maintainers before making any. When
they are:

1. **Reuse vanilla first.** A vanilla sound with a different pitch, volume
   or set of variants needs no new audio.
2. **New sounds sound like vanilla's:** short, natural, dry (no reverb baked
   in), 3 to 6 variants per sound.
3. **Ambient layers** (birds, drips, wind) stay sparse and quiet, never an
   audible loop.
4. **Every sound has a subtitle**, as vanilla's do.
5. **Format:** Ogg Vorbis, 48 kHz, mono for everything that comes from a
   place in the world; loudness close to the vanilla sounds of the same
   kind (mob sounds are much louder than block and step sounds).

Audio comes from your own recordings, CC0 libraries, or licensed sounds
whose licence passes the [gate](#borrowed-assets). No AI-generated audio.

## Borrowed assets

A model, texture or sound that is not your own work goes in only after
four steps:

1. **Licence gate.** The licence must allow use in a freely downloadable
   modpack and in this public repository, and allow changes if the asset is
   adapted (no "no derivatives" licences). All-rights-reserved, custom and
   non-commercial licences need the author's written permission.
2. **Style check.** It passes the [checklist](#checklist), adapted where
   needed (repainted to our ramps, brought to 16×), as far as its licence
   allows changes.
3. **Owner approval.**
4. **Origin recorded** in the mob's `ORIGIN.md`
   ([how](../CONTRIBUTING.md#recording-origin)).

## Exceptions

Approved exceptions to the rules above (half texels, mob reworks), one line
each with the date and the owner's approval.

| Date | Asset | Exception |
|---|---|---|

## Checklist

For one asset. Every box must be ticked, or the asset is listed under
[Exceptions](#exceptions).

**Model**
- [ ] Cube sizes on whole texels; rotations sparse; a part rests at an angle
      only where the anatomy does.
- [ ] Faces of two cubes in one plane looking the same way are painted alike
      where they overlap (they flicker otherwise); `check` finds them.
- [ ] Flat planes only for thin parts (ears, fins); antlers and horns are
      3D boxes.
- [ ] Blocky, not 3D pixel art: one box per body part, legs plain columns,
      detail painted in the texture; no more boxes than its most similar
      mob in `mobs/` without a reason.
- [ ] Reads from far away; no more detailed than its vanilla neighbours.
- [ ] Sized from the real animal and from our most similar mobs; a small
      animal at most twice its real size ([size](#models)).
- [ ] Has every part its rig requires, under the rig's names.

**Texture**
- [ ] 16×: one texel = 1/16 block, the same pixel size as the model.
- [ ] Every colour is in a ramp the card lists.
- [ ] Shading like current vanilla: low noise, soft contrast, light from the
      top left; no outlines, no pure black.
- [ ] No flat areas: neighbouring steps mixed in, borders dithered, a few
      single texels; 3 to 5 steps per surface; `check` gives no warning.
- [ ] Not a vanilla texture, and not a change to one.

**Animation**
- [ ] `behaviour.md` written; the animations follow from it and match the
      tier.
- [ ] Every motion is one the real animal makes; passive parts follow the
      body; the walk's leg swing fits the mob's speed.
- [ ] No part appears out of a surface during an animation.

**Every stage**
- [ ] Your own work, or its origin recorded and through the
      [gate](#borrowed-assets).
- [ ] `python tools/assets.py check <id>` is clean and the preview images
      are fresh.
