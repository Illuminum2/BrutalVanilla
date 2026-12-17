#!/usr/bin/env python3
"""Which hunter row may take which prey row, as JSON for the lab (#382).

    food_web.py     every hunter row against every row of the food web, printed as one JSON object

The rule is behaviour_check.take and catches, unchanged: a pair is eligible only when the hunter
catches the prey in at least one zone. Pairs in range that are never caught are listed apart, and
so are species pairs whose answer depends on a form, which no entity in game carries yet.
Standard library only; nothing is written to disk.
"""
import json
import sys

from behaviour_check import ROOT, Vocab, take, web_rows


def lookup(root=ROOT):
    vocab = Vocab(root)
    _, rows, archetypes = web_rows(root, vocab)
    hunters = [r for r in rows if any(d.get("takes") == "animal" for d in r.diet)]
    eligible, never_caught, by_species = [], [], {}
    for a in hunters:
        for b in rows:
            t = take(a, b, vocab, archetypes)
            if t and t[1]:
                how, caught, _, grade = t
                eligible.append({"hunter": a.name, "prey": b.name, "how": how, "caught": caught, "grade": grade})
            elif t:
                never_caught.append({"hunter": a.name, "prey": b.name, "how": t[0], "reach": t[2]})
            side = by_species.setdefault((a.species, b.species), {"eligible": [], "not": []})
            side["eligible" if t and t[1] else "not"].append([a.name, b.name])
    form_dependent = [{"hunter": h, "prey": p, **s} for (h, p), s in by_species.items() if s["eligible"] and s["not"]]
    return {"format": 1, "rows": len(rows), "hunters": len(hunters), "eligible": eligible,
            "never_caught": never_caught, "form_dependent": form_dependent}


def main(argv):
    if argv:
        print(__doc__.strip())
        return 2
    print(json.dumps(lookup(), indent=1))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
