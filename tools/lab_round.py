"""Print a short scene file for the first ground batch and the bison reference."""
import argparse
import json

import lab

MOBS = ("cattle", "donkey", "domestic_sheep", "horse", "musk_ox", "plains_zebra", "red_deer",
        "woolly_rhinoceros", "bison")


def scenes(kind, mobs):
    for mob in mobs:
        clips = lab.clips(mob, "round")
        if kind == "behaviour":
            # The deer rests by day. An unrestricted sleeper need not wake at dawn.
            tired = "auto tired" if mob == "red_deer" else "auto night"
            yield scene(mob, "routine", ["auto day", "expect graze", "wait 30", tired, "expect sleep"],
                        "Does it finish grazing and settle into sleep smoothly?")
            continue
        yield scene(mob, "stand", ["stand"], "Do the body and end boxes fit the standing animal?")
        yield scene(mob, "run", ["stand", "run 10"], "Do the feet keep pace without sliding?")
        yield scene(mob, "graze", ["stand", "start graze", "wait hold"], "Does the hit area follow the lowered head?")
        sleep = scene(mob, "sleep", ["stand", "start sleep", "wait hold"], "Do the boxes fit the sleeping body?")
        sleep["questions"].append(dict(id="eyes", text="Do the eyes stay shut during sleep?"))
        yield sleep
        if "wallow" in clips:
            yield scene(mob, "wallow", ["stand", "start wallow", "wait hold"], "Do the boxes fit the wallowing body?")
        yield scene(mob, "wake", ["stand", "start sleep", "wait hold", "wait 20", "release"],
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
