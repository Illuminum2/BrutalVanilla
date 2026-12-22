"""Print a short scene file for the first ground batch and the bison reference."""
import argparse
import json

import lab

MOBS = ("cattle", "donkey", "domestic_sheep", "horse", "musk_ox", "plains_zebra", "red_deer",
        "woolly_rhinoceros", "bison")


def scenes(kind, mobs):
    for mob in mobs:
        clips = lab.clips(mob, "round")
        plan_kind, plan = lab.compile_any(mob)[:2]
        if kind == "behaviour" and plan_kind != "Plan":    # swimmers and fliers: the lab's own routine scenes
            for wild in lab.wild_routine(mob, plan_kind):
                yield dict(wild, id=mob.replace("_", "-") + "-" + wild["id"],
                           title=f"{mob.replace('_', ' ')} / {wild['title']}")
            continue
        if kind == "behaviour":
            yield dict(scene(mob, "routine", lab.routine(mob, wake=False),
                             "Does it finish grazing and settle into sleep smoothly?"), stage=lab.marks(mob))
            for wet in lab.water_feed(mob, plan):
                yield dict(wet, id=mob.replace("_", "-") + "-" + wet["id"],
                           title=f"{mob.replace('_', ' ')} / {wet['title']}")
            continue
        yield scene(mob, "stand", ["stand"], "Do the body and end boxes fit the standing animal?")
        yield scene(mob, "run", ["stand", "run 10"], "Do the feet keep pace without sliding?")
        yield scene(mob, "graze", ["stand", "start graze", "expect graze"], "Does the hit area follow the lowered head?")
        sleep = scene(mob, "sleep", ["stand", "start sleep", "expect sleep"], "Do the boxes fit the sleeping body?")
        sleep["questions"].append(dict(id="eyes", text="Do the eyes stay shut during sleep?"))
        yield sleep
        if "wallow" in clips:
            yield scene(mob, "wallow", ["stand", "start wallow", "expect wallow"], "Do the boxes fit the wallowing body?")
        yield scene(mob, "wake", ["stand", "start sleep", "expect sleep", "wait 20", "release"],
                    "Does it rise smoothly with the standing boxes back in place?")


def scene(mob, name, setup, question):
    return dict(id=mob.replace("_", "-") + "-" + name, mob=mob, title=f"{mob.replace('_', ' ')} / {name}",
                setup=setup, what="Press N to record a problem before answering.",
                questions=[dict(id=name, text=question)])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("kind", choices=lab.KINDS)
    parser.add_argument("mobs", nargs="*", help="mob ids in review order")
    args = parser.parse_args()
    text = json.dumps(list(scenes(args.kind, args.mobs or MOBS)), indent=2)
    lab.check_scenes(text, "round")
    print(text)
