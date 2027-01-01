"""Generate the entities and renderers of the plans the kit's routines can run, for the lab or for a game mod.

    lab_species.py <out dir>                                      the lab's classes and textures
    lab_species.py --mod <java package> <namespace> <out dir>     the same species for a mod that registers them itself
    lab_species.py --fixtures <out dir> <mob>...                  classes and textures for the lab's tests
"""
import base64
import json
import math
import sys
from dataclasses import replace
from pathlib import Path
from typing import NamedTuple

import bb2java as java
import behaviour_check as bc
import body_heights
import endurance
import flight_plan
from climb_plan import compile_climb
from flit_plan import compile_flit
from ground_plan import compile_plan, write_plan
from hunt_plan import prey_profiles
from swim_plan import compile_swim


# The game's calendar: a year of 64 days, in ticks.
YEAR = 64 * 24000


def childhood(months):
    """The ticks a young one takes to grow up: the plan's months by the game's calendar, a year at most."""
    return round(min(months / 12, 1) * YEAR)


def write_classes(mob, server, client, textures, server_package, client_package):
    """Writes a mob's play data, model and animation classes and its texture with the blink pair, if it has one.
    Returns the classes' name prefix and whether there is a pair."""
    source = Path("mobs") / mob / f"{mob}.bbmodel"
    name = java.default_name(source)
    spec = dict(source=str(source), name=name, package=client_package)
    for folder in (client, server):
        if folder == server:
            spec.update(package=server_package, play=str(java.play_path(source)))
        for file, text in java.generate(spec, bc.ROOT, java.Log(quiet=True)).items():
            (folder / file).write_text(text)
    return name, write_textures(source, textures)


def write_textures(source, textures):
    """Writes a model's texture and its blink pair, named after its file. Returns whether there is a pair."""
    found = set()
    for texture in json.loads((bc.ROOT / source).read_text())["textures"]:
        if texture["name"] in (source.stem, source.stem + "_blink"):
            found.add(texture["name"])
            (textures / (texture["name"] + ".png")).write_bytes(base64.b64decode(texture["source"].split(",")[1]))
    return source.stem + "_blink" in found


def bulk(model):
    """The volume of a model's cubes."""
    return sum(math.prod(b - a for a, b in zip(cube.frm, cube.to)) for group in java.walk(model.roots) for cube in group.cubes)


def own_clips(main, form):
    """A form's clips that move the parts it has in another way than the main model's."""
    parts = {group.name for group in java.walk(form.roots)}
    shared = {clip.name.split(".")[-1]: replace(clip, name="", channels=[c for c in clip.channels if c.bone in parts])
              for clip in main.animations}
    return [clip for clip in form.animations if shared.get(clip.name.split(".")[-1]) != replace(clip, name="")]


def write_forms(mob, kind, name, blink, forms, follows, client, textures, client_package):
    """Writes the model, the clips and the textures of each of a plan's `forms` that has a model of its own. Returns
    {form: the arguments of its FormModel after the texture's folder}, the main one's among them."""
    folder = Path("mobs") / mob
    main = java.load(bc.ROOT / folder / f"{mob}.bbmodel", None, java.Log(quiet=True), False)

    def arguments(form, texture, pair, model, clips):
        return (f'"{form}", "{texture}", {str(pair).lower()}, {model}Model::createBodyLayer, {model}Model.DRAW_ORDER, {clips}, '
                f'{java.jfloat(drawn_scale(mob, form, follows))}, {java.jfloat(head_raise(mob, kind, form, follows))}')

    drawn = {"main": (mob, blink, name, f"{name}Animations.BY_NAME")}
    for form in forms:
        source = folder / f"{mob}_{form}.bbmodel"
        if not (bc.ROOT / source).is_file():
            continue
        model = java.load(bc.ROOT / source, None, java.Log(quiet=True), False)
        own = java.default_name(source)
        spec = dict(source=str(source), name=own, package=client_package)
        (client / f"{own}Model.java").write_text(java.emit_model(model, spec))
        clips = f"{name}Animations.BY_NAME"
        different = own_clips(main, model)
        if different:
            (client / f"{own}Animations.java").write_text(java.emit_animations(replace(model, animations=different), spec))
            clips = f"FormModel.clips({clips}, {own}Animations.BY_NAME)"
        drawn[form] = (source.stem, write_textures(source, textures), own, clips)
    if "young" not in drawn and follows != "main" and follows in drawn:
        # A calf without a model of its own is a small hind, not a small stag.
        drawn["young"] = drawn[follows]
    return {form: arguments(form, *drawing) for form, drawing in drawn.items()}


def model_form(mob, form, follows):
    """The form whose model a form is drawn with: a young one without its own as the one it follows."""
    own = (bc.ROOT / "mobs" / mob / f"{mob}_{form}.bbmodel").is_file()
    return follows or "main" if form == "young" and not own else form


def drawn_scale(mob, form, follows):
    """How much larger than made a form's model is drawn, before the mob's own scale.

    The kit shrinks a young one by its mass, so its model is drawn at the main one's bulk first.
    """
    if form != "young":
        return 1
    return (bulk(body_heights.load(mob)) / bulk(body_heights.load(mob, model_form(mob, form, follows)))) ** (1 / 3)


def lives_ashore(mob, kind):
    """Whether it is a land animal, which swims with its head up; one of the water swims as its clip has it."""
    return kind in ("Plan", "Climb") and not body_heights.is_bird(body_heights.plan_profile(mob))


def young_waterline(mob, kind, follows):
    """Blocks from the feet of a land animal's young one up to the water, at the size of a grown one; None for others."""
    if not lives_ashore(mob, kind):
        return None
    return body_heights.afloat(mob, model_form(mob, "young", follows)) * drawn_scale(mob, "young", follows)


def head_raise(mob, kind, form, follows):
    """The degrees by which a form raises its head as it swims."""
    if not lives_ashore(mob, kind):
        return 0
    drawn = model_form(mob, form, follows)
    line = body_heights.afloat(mob, drawn if form == "young" else "main") * body_heights.PIXELS
    return body_heights.head_raise(body_heights.load(mob, drawn), line)


def write_form_models(client, package, namespace, species):
    """Writes the class that tells the renderers what each form of each species is drawn with."""
    entries = ",\n".join(
        f'            Map.entry("{s.mob}", Map.ofEntries(\n' + ",\n".join(
            f'                    Map.entry("{form}", FormModel.of(id("{s.mob}"), {arguments}))'
            for form, arguments in s.forms.items()) + "))" for s in species)
    (client / "FormModels.java").write_text(f"""// Generated by tools/lab_species.py
package {package};

import brutalvanilla.kit.client.FormModel;
import java.util.Map;
import net.minecraft.resources.Identifier;

/** What each form of a species is drawn with, by the species' id and the form's name. */
public final class FormModels {{
    public static final Map<String, Map<String, FormModel>> BY_MOB = Map.ofEntries(
{entries});

    private static Identifier id(String mob) {{
        return Identifier.fromNamespaceAndPath("{namespace}", mob);
    }}
}}
""", encoding="utf-8")


def compile_any(mob):
    """The first compiler that takes the plan: the kind of its class, what it compiled to and what it defers.
    Raises ValueError with every compiler's reason when none does."""
    reasons = []
    for kind, compiler in (("Plan", compile_plan), ("Swim", compile_swim), ("Flight", flight_plan.compile_plan),
                           ("Flit", compile_flit), ("Climb", compile_climb)):
        try:
            return kind, *compiler(bc.ROOT, mob)
        except ValueError as error:
            if mob == "bison":
                raise
            if kind == "Plan" and "movement" in bc.load_toml(bc.ROOT / "mobs" / mob / "behaviour.toml"):
                raise ValueError(f"{mob}/behaviour.toml movement: needs a ground plan. {error}") from error
            reasons.append(str(error))
    # A plan the checker rejects fails every compiler alike.
    raise ValueError("; ".join(dict.fromkeys(reasons)))


def write_fields(out, mob, package, imports, fields):
    """Writes a class of constants from (type, name, value) fields."""
    lines = "".join(f"import brutalvanilla.kit.{i};\n" for i in imports)
    constants = "".join(f"\tpublic static final {kind} {name} = {value};\n" for kind, name, value in fields)
    out.write_text(f"""// Generated by tools/lab_species.py from mobs/{mob}/behaviour.toml.
package {package};

{lines}import java.util.List;
import java.util.Map;
import java.util.Set;

public final class {out.stem} {{
{constants}}}
""", encoding="utf-8")


def write_routine(out, mob, kind, compiled, package):
    """Writes the compiled plan's class. Returns the factory that makes its routine, as `kind(arguments)`, and the clip
    it rests in."""
    holder = out.stem
    if kind == "Plan":
        write_plan(out, mob, compiled, package)
        return f"ground({holder}.PLAN)", f"{holder}.PLAN.rest().action().clip()"
    if kind == "Flight":
        flight_plan.write_plan(out, mob, compiled, package)
        return f"flight({holder}.PLAN)", f"{holder}.PLAN.routine().rest().action().clip()"
    if kind == "Swim":
        # A swimmer whose only food is its kill (the crocodile) has its hunt from the water as a fifth field.
        hunts = "WATER_HUNT" in compiled
        write_fields(out, mob, package, ["GroundFood", "GroundPastimes", "GroundPlan", "GroundPlan.Action", "GroundPlan.Duration",
                                "GroundPlan.Pastime", "GroundRestPlace", "GroundSeason", "GroundTime", "GroundTime.Gate", "SwimRoutine",
                                "SwimThreats", "ThreatStart"]
                     + (["SwimCalls"] if "SwimCalls" in compiled["SWIM"] else [])
                     + (["FoodSignal"] if hunts and "FoodSignal" in compiled["WATER_HUNT"] else [])
                     + (["GroundCalls", "SignalDelivery"] if "SwimCalls" in compiled["SWIM"]
                        or hunts and "FoodSignal" in compiled["WATER_HUNT"] else [])
                     + (["FlightDriver.Gait", "HuntRoutine", "HuntRoutine.*", "WaterHuntDriver"] if hunts else []),
                     [(t, n, compiled[n]) for t, n in (("SwimRoutine", "SWIM"), ("GroundTime.Gate", "SWIM_WINDOW"),
                                                       ("float", "SWIM_SPEED"),
                                                       ("SwimThreats.Plan", "SWIM_THREATS"),
                                                       ("WaterHuntDriver.Plan", "WATER_HUNT")) if n in compiled])
        hunt = f", {holder}.WATER_HUNT" if hunts else ""
        return (f"swim({holder}.SWIM, {holder}.SWIM_WINDOW, {holder}.SWIM_SPEED, "
                f"{holder}.SWIM_THREATS{hunt})",
                f"{holder}.SWIM.rest().action().clip()")
    if kind == "Climb":
        write_fields(out, mob, package, ["ClimbRoutine", "GroundFood", "GroundPlan", "GroundPlan.*", "GroundRestPlace", "GroundTime.Gate",
                                "GroundTime.Phase", "ThreatStart"], [("ClimbRoutine", "ROUTINE", compiled["routine"])])
        return f"climb({holder}.ROUTINE)", f"{holder}.ROUTINE.rest().action().clip()"
    write_fields(out, mob, package, ["FlitGround", "FlightThreats", "FlightDriver.Gait", "FlitDriver", "FlitRoutine", "FlitRoutine.*", "GroundPlan",
                            "GroundPlan.Action", "GroundPlan.Duration", "GroundTime.Gate", "GroundTime.Phase"],
                 [("FlitDriver.Plan", "PLAN",
                   f"new FlitDriver.Plan({compiled['routine']}, {compiled['rest']}, {compiled['fly']}, {compiled['threats']}, {compiled['ground']}, "
                   f"{compiled['young']})")])
    return f"flit({holder}.PLAN)", f"{holder}.PLAN.routine().rest().action().clip()"


def fixtures(out, mobs):
    """Classes and textures of mobs the lab does not register, for its tests only."""
    server = out / "java/brutalvanilla/lab/test/gen/play"
    client = out / "java/brutalvanilla/lab/test/gen"
    textures = out / "resources/assets/brutalvanilla-lab-test/textures/entity"
    for folder in (server, client, textures):
        folder.mkdir(parents=True, exist_ok=True)
    for mob in mobs:
        write_classes(mob, server, client, textures, "brutalvanilla.lab.test.gen.play", "brutalvanilla.lab.test.gen")


class Species(NamedTuple):
    """One mob the kit can run: its written classes and the Java expressions that name them."""
    mob: str
    name: str
    kind: str
    forms: dict[str, str]
    factory: str
    rest_clip: str
    rig: str
    water_rig: str
    air_rig: str
    prey: str
    form_prey: dict[str, str]
    childhood: int
    parent: str
    group: str
    ride: str
    dye: str

    @property
    def shape(self):
        plan = bc.load_toml(bc.ROOT / "mobs" / self.mob / "behaviour.toml")
        belly = body_heights.belly(self.mob)
        strike, kick = body_heights.strike(self.mob), body_heights.kick(self.mob)
        grub = body_heights.grub(self.mob) if self.kind == "Swim" else None
        young = young_waterline(self.mob, self.kind, plan["profile"].get("young", {}).get("follows"))
        return (f"BodyShape.of({self.name}Play.SIZE, {self.name}Play.HIT, {self.name}Play.CLIPS)"
                f".floating({body_heights.afloat(self.mob):.3f}F{f', {young:.3f}F' if young else ''})"
                + (f".wading({belly:.3f}F)" if belly else "")
                + (f".striking({strike:.3f}F)" if strike else "")
                + (f".kicking({kick:.3f}F)" if kick else "")
                + mouths(self.mob)
                + (f".grubbing({grub:.3f}F)" if grub is not None else "")
                + breath(plan)
                + grip(self.mob)
                + endurance.java(plan, bc.Vocab(bc.ROOT))
                + airframe(plan["profile"]))


def breath(plan):
    """The breath of a diver whose plan says how long a dive lasts, empty for any other animal.

    The dive ends when it turns up for air, so what it holds below that share comes on top.
    """
    vocab = bc.Vocab(bc.ROOT)
    dive = plan["profile"].get("dive")
    if dive is None:
        return ""
    return f".breathing({round(vocab.game_dive(dive) * 20 / (1 - bc.air_below(plan, vocab)))})"


def grip(mob):
    """How a climber lies on the bark, empty for any other animal."""
    held = body_heights.grip(mob)
    if held is None:
        return ""
    front, hind = (f"new Grip.Leg({leg.ahead:.3f}F, {leg.height:.3f}F, {leg.length:.3f}F)" for leg in (held.front, held.hind))
    return f".climbing(new Grip({held.underside:.3f}F, {held.chest:.3f}F, {held.hips:.3f}F, {front}, {hind}))"


def mouths(mob):
    """Where the mouth of an animal is in each clip its plan feeds with, as the kit takes it."""
    plan = bc.load_toml(bc.ROOT / "mobs" / mob / "behaviour.toml")
    behaviours = bc.merged_behaviours(plan, bc.Vocab(bc.ROOT)).values()
    clips = sorted({b[slot]["action"] for b in behaviours for slot in ("feed", "eat") if "action" in b.get(slot, {})})
    return "".join(f'.eating("{clip}", {low.height:.3f}F, {low.ahead:.3f}F, {high.height:.3f}F, {high.ahead:.3f}F)'
                   for clip, (low, high) in body_heights.eating(mob, clips).items())


def airframe(profile):
    """The wings of a flier's plan as the kit takes them, empty for any other animal.

    It cruises at its glide, or at its only gait in the air.
    """
    wings = profile.get("wings")
    if wings is None:
        return ""
    gaits = profile["moves"]["fly"]
    cruise = gaits.get("glide", gaits["fly"])
    return (f".flying(Airframe.of({profile['mass']}, {wings['span']}, {wings['area']}, {cruise}, "
            f"{wings['burst']}, {wings['stamina']}, Airframe.Style.{wings['style'].upper()}))")


def parent_form(young):
    """The Java string of the form of the parent young ones keep to, null for those that go their own way."""
    return "null" if young.get("care", "follow") == "none" else f'"{young.get("follows", "main")}"'


def group_makeup(profile):
    """The Java GroupMakeup of the species' groups in the wild. Young that take a year or longer to grow are with their
    mother all year, others for that part of it."""
    social, young = profile["social"], profile["young"]
    months = 0 if young.get("care", "follow") == "none" else min(12, young["months"])
    return (f'new GroupMakeup(GroupMakeup.Form.{social["form"].upper()}, {str(social.get("males") == "apart").lower()}, '
            f'{months / 12:.3f}, {str("old" in profile.get("forms", {})).lower()})')


def ride_plan(owner, kind):
    """A plan's `[owner] ride` as the kit takes it, and what of it is left out."""
    ride = owner.get("ride")
    if ride is None:
        return "null", []
    if kind != "Plan":
        return "null", ["owner.ride (only a ground animal is ridden yet)"]
    slots = [ride[key]["action"] for key in ("jump", "sprint") if key in ride]
    action = f'"{slots[0]}"' if slots else "null"
    saddle = str(ride.get("saddle", False)).lower()
    deferred = ["ride.sprint (the jump key plays one clip)"] if len(slots) > 1 else []
    tamed = str(owner.get("tame", {}).get("by") == "ride").lower()
    refuse = f'"{owner["refuse"]["action"]}"' if "refuse" in owner else "null"
    chest = str("chest" in owner.get("carry", [])).lower()
    return f"new Ride.Plan({ride.get('seats', 1)}, {saddle}, {action}, {tamed}, {refuse}, {chest})", deferred


def write_species(server, client, textures, server_package, client_package):
    """Writes the classes and textures of every mob a compiler takes; the bison's must compile."""
    for folder in (server, client, textures):
        folder.mkdir(parents=True, exist_ok=True)
    species = []
    for mob in bc.plan_ids(bc.ROOT):
        try:
            kind, compiled, deferred = compile_any(mob)
        except ValueError as error:
            if mob == "bison":
                raise
            print(f"Skipping {mob}: {error}")
            continue
        name, blink = write_classes(mob, server, client, textures, server_package, client_package)
        factory, rest_clip = write_routine(server / f"{name}{kind}.java", mob, kind, compiled, server_package)
        play = name + "Play"
        # In the water and off the ground it moves in the gaits it has for there.
        plan = bc.load_toml(bc.ROOT / "mobs" / mob / "behaviour.toml")
        profile = plan["profile"]
        ride, ride_deferred = ride_plan(plan.get("owner", {}), kind)
        print(f"{mob}: deferred {', '.join(deferred + ride_deferred)}")
        moves = profile["moves"]
        profiles = prey_profiles(bc.ROOT, mob)
        forms = write_forms(mob, kind, name, blink, profiles, profile["young"].get("follows"), client, textures,
                            client_package)
        species.append(Species(mob, name, kind, forms, factory, rest_clip,
                               rig=f"{play}.RIG",
                               water_rig=f"{play}.SWIM_RIG" if "swim" in moves else "null",
                               air_rig=next((f"{play}.{m.upper()}_RIG" for m in ("fly", "climb") if m in moves), "null"),
                               prey=profiles.pop("main"), form_prey=profiles,
                               childhood=childhood(profile["young"]["months"]),
                               parent=parent_form(profile["young"]), group=group_makeup(profile), ride=ride,
                               dye=str(plan.get("owner", {}).get("dye", False)).lower()))
    return species


def generate(out):
    main = out / "main/brutalvanilla/lab"
    client = out / "client/brutalvanilla/lab/client"
    types, renderers, rigs, prey, forms, childhoods = [], [], [], [], [], []
    species = write_species(main / "gen", client / "gen", out / "resources/assets/brutalvanilla-lab/textures/entity",
                            "brutalvanilla.lab.gen", "brutalvanilla.lab.client.gen")
    write_form_models(client / "gen", "brutalvanilla.lab.client.gen", "brutalvanilla-lab", species)
    for s in species:
        mob = s.mob
        rigs.append(f'            Map.entry("{mob}", {s.name}Play.RIG)')
        prey.append(f'            Map.entry("{mob}", {s.prey})')
        forms += [f'            Map.entry("{mob}/{form}", {java})' for form, java in s.form_prey.items()]
        childhoods.append(f'            Map.entry("{mob}", {s.childhood})')
        if mob == "bison":
            continue
        types.append(f'''    public static final EntityType<Grazer> {mob.upper()} = Grazer.register("{mob}", {s.rig}, {s.water_rig}, {s.air_rig},
            {s.shape}, {s.ride}, {s.dye}, LabRoutines.{s.factory});''')
        renderers.append(f'''        EntityRendererRegistry.register(Species.{mob.upper()}, ctx -> new AnimatedMobRenderer<>(ctx,
                {s.rig}, FormModels.BY_MOB.get("{mob}"), Set.of({s.rest_clip}), {s.name}Play.SIZE.width() / 2));''')

    (main / "gen/Rigs.java").write_text("""// Generated by tools/lab_species.py
package brutalvanilla.lab.gen;

import brutalvanilla.anim.AnimRig;
import java.util.Map;

/** The rigs of the lab's mobs, by id. */
public final class Rigs {
    public static final Map<String, AnimRig> BY_MOB = Map.ofEntries(
""" + ",\n".join(rigs) + """);
}
""")
    (main / "gen/PreyProfiles.java").write_text("""// Generated by tools/lab_species.py
package brutalvanilla.lab.gen;

import brutalvanilla.kit.HuntRoutine.Profile;
import java.util.Map;
import java.util.Set;

/** What a hunter's diet asks of the lab's mobs (#450): of the main form by id, of the others by id and form. */
public final class PreyProfiles {
    public static final Map<String, Profile> BY_MOB = Map.ofEntries(
""" + ",\n".join(prey) + """);
    private static final Map<String, Profile> BY_FORM = Map.ofEntries(
""" + ",\n".join(forms) + """);

    /** An animal's own ({@code AnimatedMob.form()}); a form its plan does not describe has the main one's. */
    public static Profile of(String mob, String form) {
        return BY_FORM.getOrDefault(mob + "/" + form, BY_MOB.get(mob));
    }
}
""")
    (main / "gen/Childhoods.java").write_text("""// Generated by tools/lab_species.py
package brutalvanilla.lab.gen;

import java.util.Map;

/** How long the young of the lab's mobs take to grow up, by id. */
public final class Childhoods {
    public static final Map<String, Integer> TICKS = Map.ofEntries(
""" + ",\n".join(childhoods) + """);
}
""")
    (main / "Species.java").write_text("""// Generated by tools/lab_species.py
package brutalvanilla.lab;

import brutalvanilla.flight.Airframe;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.Endurance;
import brutalvanilla.kit.Grip;
import brutalvanilla.kit.Ride;
import brutalvanilla.lab.gen.*;
import net.minecraft.world.entity.EntityType;

public final class Species {
""" + "\n".join(types) + """
    public static void register() {}
}
""")
    (client / "SpeciesRenderers.java").write_text("""// Generated by tools/lab_species.py
package brutalvanilla.lab.client;

import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.client.gen.*;
import brutalvanilla.lab.gen.*;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

final class SpeciesRenderers {
    static void register() {
""" + "\n".join(renderers) + """
    }
}
""")


KINDS = {"Plan": "GROUND", "Swim": "SWIM", "Flight": "FLIGHT", "Flit": "FLIT", "Climb": "CLIMB"}


def generate_mod(package, namespace, out):
    """Every species for a mod that registers them itself: its classes, textures and the two lists that name them."""
    main = out / "main" / package.replace(".", "/")
    client = out / "client" / package.replace(".", "/") / "client"
    animals, models = [], []
    species = write_species(main, client, out / "resources/assets" / namespace / "textures/entity", package,
                            package + ".client")
    write_form_models(client, package + ".client", namespace, species)
    for s in species:
        kind, arguments = s.factory.split("(", 1)
        forms = ", ".join(f'Map.entry("{form}", {java})' for form, java in s.form_prey.items())
        animals.append(f'''            new AnimalSpecies("{s.mob}", Kind.{KINDS[s.kind]}, {s.rig}, {s.water_rig}, {s.air_rig},
                {s.shape},
                {s.ride},
                {s.dye},
                AnimalRoutines.{kind}(world, {arguments},
                {s.prey},
                Map.ofEntries({forms}), {s.childhood}, {s.parent}, {s.group})''')
        models.append(f'''            new AnimalModel("{s.mob}", {s.rig}, FormModels.BY_MOB.get("{s.mob}"),
                Set.of({s.rest_clip}), {s.name}Play.SIZE.width() / 2)''')
    (main / "Animals.java").write_text(f"""// Generated by tools/lab_species.py
package {package};

import brutalvanilla.flight.Airframe;
import brutalvanilla.kit.AnimalRoutines;
import brutalvanilla.kit.AnimalSpecies;
import brutalvanilla.kit.AnimalSpecies.Kind;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.Endurance;
import brutalvanilla.kit.Grip;
import brutalvanilla.kit.GroupMakeup;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.Ride;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Every species whose plan the kit can run. */
public final class Animals {{
    public static List<AnimalSpecies> all(AnimalRoutines.World world) {{
        return List.of(
""" + ",\n".join(animals) + """);
    }
}
""", encoding="utf-8")
    (client / "AnimalModels.java").write_text(f"""// Generated by tools/lab_species.py
package {package}.client;

import brutalvanilla.kit.client.AnimalModel;
import {package}.*;
import java.util.List;
import java.util.Set;

/** The models of {{@link Animals}}. */
public final class AnimalModels {{
    public static List<AnimalModel> all() {{
        return List.of(
""" + ",\n".join(models) + """);
    }
}
""", encoding="utf-8")


if __name__ == "__main__":
    if sys.argv[1] == "--fixtures":
        fixtures(Path(sys.argv[2]), sys.argv[3:])
    elif sys.argv[1] == "--mod":
        generate_mod(sys.argv[2], sys.argv[3], Path(sys.argv[4]))
    elif sys.argv[1].startswith("-"):
        sys.exit(__doc__)    # --help once became a folder of that name
    else:
        generate(Path(sys.argv[1]))
