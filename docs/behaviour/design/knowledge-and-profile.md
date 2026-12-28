# What a mob is and what others know of it

No plan names another mob: it reads the other's profile, public state and signals.

## 2. What one mob can know about another

A mob never reads another mob's plan or code. It sees three things, and
they are the whole interface between mobs:

1. **The profile:** what kind of animal it is ([section 3](#3-the-profile)).
2. **The public state:** what it is doing now and where:
   - a state from a short fixed list: `resting`, `asleep`, `moving`,
     `feeding`, `alert`, `fleeing`, `threatening`, `courting`, `stalking`,
     `attacking`, `hiding`, `carrying`, `dead`. A behaviour declares which
     it shows;
   - the zone it is in now (`ground`, `air`, `water` and so on).
3. **Signals:** things it sends out ([section 5](signals-and-sounds.md#5-signals-and-sounds)).

The player is seen the same way: the library gives the player a profile
(mass, zones, what it can take), so "is this a threat to me" is one rule
for a lynx and for a person.

Interactions come from two sources:

- **General rules** over profiles, states and signals. An alarm from any
  animal alerts those the same hunter could take. A marmot's whistle moves
  a deer, and neither plan names the other.
- **Named interactions** ([section 9](interactions-and-plan.md#9-named-interactions)) for what
  general rules cannot give: two stags clashing, a cub following its
  mother.

Order when both apply: a named interaction, then a plan's own reaction,
then the general rule.

## 3. The profile

Every mob states all of it; `check` refuses a plan with a gap. The tier
is read from the card, not repeated.

| Field | Meaning |
|---|---|
| `mass` | Kilograms, of the adult main form |
| `kinds` | What it is: `mammal`, `bird`, `fish`, `reptile`, `amphibian`, `hoofed`, `rodent`, `carnivore` |
| `moves` | By movement mode (`ground`, `swim`, `fly`, `climb`): the gaits it has in that mode and their speeds. A mode it lacks is left out |
| `zones` | Only what the modes do not already give: `shallows` for a wader, `burrow`, `perch`, `deep` |
| `senses` | Sight (range and angle) and hearing (range). Smell comes with scent, later |
| `social` | `alone`, `pair`, `family`, `herd`, `colony`; a usual size for the last three |
| `active` | `day`, `night`, `dusk` (dawn and dusk) or `any` |
| `bold` | 0 to 1: how near a threat may come before it gives way |
| `defence` | What makes it a bad meal: `size`, `antlers`, `horns`, `tusks`, `claws`, `beak`, `spray`, `armour`, `group`, or none |
| `forms` | Per form of the card, what differs: `sex`, `mass`, `defence`, `bold` |
| `young` | Mass, whom it follows and for how long. Stated even before a model for the young exists |

Each form and the young are **rows of their own** in the food web: a lynx
can take a calf and a hind and not a stag.
