# Meat

How a meat item is drawn and coloured: what it shows, the cuts, which
animal has which cut, raw against cooked, and where each animal's flesh
colour comes from. It adds to [the layout](layout.md) and
[icons](icons.md) and holds for items only.

## What a meat item shows

One cut of flesh, with bone, fat or skin where the cut has it. No plate,
no garnish, no dish, and nothing prepared beyond cooking: a steak is a
slab of meat, not a meal.

Each cut is one drawing, a family whose members are the animals that
have that cut ([families](../reference/item/item-toml.md)). Its roles
are `flesh`, `fat`, `bone` and, where the cut shows it, `skin`. A
member swaps the ramps of its animal, so an animal's meat has the same
colour in every cut it has.

The reworked vanilla animals keep the vanilla item ids (`beef`,
`porkchop`, `mutton`, `chicken`, `rabbit` and their cooked ids), so
vanilla recipes keep working. Their sprites are drawn from scratch,
close to vanilla's silhouette ([which cut each is](drops.md#the-vanilla-animals-meat)).

## The cuts

| Cut | Family id | Part of the animal | How it is drawn |
|---|---|---|---|
| Steak | `meat_steak` | Loin | A thick boneless slab at vanilla beef's angle: the cut face towards the viewer, a fat rim along one edge, a few texels of marbling where the animal has fat |
| Ribs | `meat_ribs` | Rib rack | Three or four rib bone ends along the upper edge, meat between and below them, slightly curved |
| Haunch | `meat_haunch` | Hind leg | One big rounded muscle tapering to a bare bone end at the lower left, at vanilla mutton's angle |
| Shank | `meat_shank` | Lower leg, cross-cut | A round disc with the marrow bone as a pale ring in the middle, meat around it, a thin rim of fat or skin |
| Chop | `meat_chop` | Rib chop | The eye of meat, a curved rib bone along one side and a rind of fat on the other, at vanilla porkchop's angle |
| Small game | `meat_saddle` | Back half with both hind legs | The skinned back half of a small animal, at vanilla rabbit's angle |
| Tail | `meat_tail` | Tail | A section tapering to one end: the cut face at the thick end, the animal's skin outside |
| Whole bird | `meat_bird` | The whole plucked bird | Legs up, at vanilla chicken's angle; the skin is a role of its own |
| Drumstick | `meat_drumstick` | One leg of a bird | The rounded thigh and the bare bone end |
| Breast | `meat_breast` | Bird breast | A boneless teardrop, cut face up; a strip of skin on one edge for birds that have it |
| Fish fillet | `meat_fillet` | One side of a fish | Flesh side up, flake lines across it, a strip of skin along one edge |
| Fish cutlet | `meat_cutlet` | Cross-section of a large fish | A horseshoe of flesh around the backbone, a rim of skin outside |
| Blubber | `meat_blubber` | A block through the skin | A thin dark skin layer on top, a thick pale layer of fat, a thin strip of dark meat below |

## Which animal has which cut

The [drops table](drops.md) holds it: each mob's `meat` in
[`style/drops.toml`](../../style/drops.toml) names its cuts. A change
is decided there first, then the cut families follow. By size: the
largest animals have four cuts (steak, ribs, haunch, shank), large ones
three, medium ones two, small ones one. Pure predators and riding or
tamed animals have none.

## Raw and cooked

The raw and the cooked member of an animal share the silhouette.
Cooked swaps the flesh and fat ramps and may add a few texels of
browning or grill lines from `meat_browning`; bone and skin keep their
ramps, except a bird's skin, which roasts to `meat_browning`.

- **Raw reads wet:** saturated flesh, clear pale fat, a highlight or
  two on the cut face.
- **Cooked reads matt:** browner, less saturated flesh, darker edges
  where the crust is, golden fat, no wet highlight.

## Where the colour comes from

The rules, and that the values are estimates. [Meat ramps](meat-ramps.md#where-the-colour-comes-from).

## The anchors

The vanilla meats every ramp is placed against. [Meat ramps](meat-ramps.md#the-anchors).

## The flesh ramps

Hue, saturation and lightness per animal. [Meat ramps](meat-ramps.md#the-flesh-ramps).

## Shared ramps

Fat, bone and skin. [Meat ramps](meat-ramps.md#shared-ramps).

## Cooked from raw

Cooking changes each shade of the raw ramp by its kind:

- **Red meat:** the hue moves towards brown (about 18°), the
  saturation drops, the shade gets darker.
- **White meat** (raw middle shade at lightness 0.55 or more: pork,
  poultry, rabbit, fish): the pink goes out (less saturated) and the
  hue warms towards tan (about 40°); the lightness stays, and the
  darker crust comes from `meat_browning`.
- **Near-black sea mammal meat:** the hue moves towards brown and the
  shade stays near-black.

The rule is calibrated on the anchors: cooking vanilla's `beef` by it
lands near `cooked_beef`. `cook` proposes the cooked ramp from the raw
one; adjust the result by hand against the cooked anchor and the
table's cooked middle shade:

```sh
python tools/assets.py cook meat_bison_raw                # print the proposal, shade by shade
python tools/assets.py cook meat_bison_raw --write        # write style/palettes/meat_bison_cooked.hex
python tools/assets.py cook meat_pork_raw --kind white    # white meat; --kind dark for seal and walrus
```

`--write` refuses to replace a ramp that exists.
