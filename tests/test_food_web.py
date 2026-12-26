"""The predator eligibility lookup (#382) agrees with the food web it is derived from."""
import io
import json
import unittest
from contextlib import redirect_stdout

from helpers import ROOT

import behaviour_check as bc
import food_web


class Lookup(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.found = food_web.lookup(ROOT)
        cls.eligible = {(e["hunter"], e["prey"]): e for e in cls.found["eligible"]}
        cls.never = {(e["hunter"], e["prey"]): e for e in cls.found["never_caught"]}
        cls.vocab = bc.Vocab(ROOT)
        _, rows, cls.archetypes = bc.web_rows(ROOT, cls.vocab)
        cls.rows = {r.name: r for r in rows}

    def take(self, hunter, prey):
        return bc.take(self.rows[hunter], self.rows[prey], self.vocab, self.archetypes)

    def test_every_real_pair_matches_take(self):
        hunters = [r for r in self.rows.values() if any(d.get("takes") == "animal" for d in r.diet)]
        self.assertEqual(self.found["hunters"], len(hunters))
        self.assertEqual(self.found["rows"], len(self.rows))
        for a in hunters:
            for b in self.rows.values():
                t = self.take(a.name, b.name)
                pair = (a.name, b.name)
                if t and t[1]:
                    self.assertEqual(self.eligible[pair], {"hunter": a.name, "prey": b.name, "how": t[0],
                                                           "caught": t[1], "grade": t[3]})
                else:
                    self.assertNotIn(pair, self.eligible)
                self.assertEqual(pair in self.never, bool(t) and not t[1])

    def test_hunters_leave_other_predators_alone(self):
        """The owner's decision (#385): cats, wolf and hyena take no carnivore, the eagle no bird of prey, but foxes."""
        taken = {}
        for pair in self.found["eligible"]:
            taken.setdefault(pair["hunter"], set()).add(pair["prey"])
        predators = {r.name for r in bc.web_rows(ROOT, bc.Vocab(ROOT))[1] if "carnivore" in r.kinds}
        for hunter in ("lion", "grey_wolf", "sabre_toothed_tiger", "spotted_hyena", "tiger"):
            with self.subTest(hunter):
                self.assertTrue(taken[hunter])
                self.assertFalse(taken[hunter] & predators)
        self.assertFalse({p for p in taken["golden_eagle"] if p.startswith("griffon_vulture")})
        self.assertIn("fennec_fox", taken["golden_eagle"])

    def test_matches_the_web_report(self):
        lines = bc.web(ROOT).split("\n\n")[0].splitlines()
        hunters = [h.strip() for h in lines[0].strip("|").split("|")[1:]]
        for line in lines[2:]:
            prey, *cells = [c.strip() for c in line.strip("|").split("|")]
            prey = prey.rsplit(" (", 1)[0]
            for hunter, cell in zip(hunters, cells):
                e, n = self.eligible.get((hunter, prey)), self.never.get((hunter, prey))
                want = (f"{e['how']}, {e['grade']} ({', '.join(e['caught'])})" if e
                        else f"never caught ({', '.join(n['reach'])})" if n else "-")
                self.assertEqual(cell, want, (hunter, prey))

    def test_caught_zones_and_form_are_kept(self):
        self.assertEqual(self.eligible[("crocodile", "red_deer.female")]["caught"], ["shallows"])

    def test_mass_out_of_range(self):
        lo = next(d for d in self.rows["lion"].diet if d.get("takes") == "animal")["mass"][0]
        self.assertLess(self.rows["european_rabbit"].mass, lo)
        self.assertNotIn(("lion", "european_rabbit"), self.eligible)
        self.assertNotIn(("lion", "european_rabbit"), self.never)

    def test_never_exclusion(self):
        pair = ("grey_wolf", "eurasian_lynx")
        self.assertNotIn(pair, self.eligible)
        self.assertNotIn(pair, self.never)
        wolf = self.rows["grey_wolf"]
        unfenced = bc.Row(wolf.species, wolf.form, wolf.mass, wolf.defence, wolf.zones, wolf.speeds, wolf.kinds,
                          wolf.social, [{k: v for k, v in d.items() if k != "never"} for d in wolf.diet],
                          wolf.bold, wolf.escape)
        self.assertIsNotNone(bc.take(unfenced, self.rows["eurasian_lynx"], self.vocab, self.archetypes))

    def test_refuge_is_in_range_but_not_eligible(self):
        rabbit = self.rows["european_rabbit"]
        self.assertTrue((rabbit.zones & bc.REFUGE_ZONES) - self.rows["grey_wolf"].zones)
        self.assertNotIn(("grey_wolf", "european_rabbit"), self.eligible)
        self.assertIn(("grey_wolf", "european_rabbit"), self.never)

    def test_steep_rock_is_no_refuge_of_the_food_web(self):
        for prey in ("alpine_chamois", "alpine_ibex"):
            self.assertIn(("grey_wolf", prey), self.eligible)

    def test_too_fast_is_in_range_but_not_eligible(self):
        saiga = self.rows["saiga_antelope"]
        self.assertFalse((saiga.zones & bc.REFUGE_ZONES) - self.rows["grey_wolf"].zones)
        self.assertGreater(saiga.speeds["ground"], self.rows["grey_wolf"].speeds["ground"])
        self.assertIn(("grey_wolf", "saiga_antelope"), self.never)

    def test_own_species_only_where_the_diet_allows(self):
        self.assertIn(("northern_pike", "northern_pike.young"), self.eligible)
        self.assertNotIn(("grey_wolf", "grey_wolf.young"), self.eligible)
        self.assertNotIn(("grey_wolf", "grey_wolf.young"), self.never)

    def test_form_dependent_pairs_are_reported(self):
        saiga = next(f for f in self.found["form_dependent"]
                     if (f["hunter"], f["prey"]) == ("grey_wolf", "saiga_antelope"))
        self.assertIn(["grey_wolf", "saiga_antelope"], saiga["not"])
        self.assertTrue(saiga["eligible"])
        for f in self.found["form_dependent"]:
            pairs = {tuple(p) for p in f["eligible"]}
            self.assertTrue(pairs and f["not"])
            self.assertEqual(pairs, {p for p in self.eligible if p[0].split(".")[0] == f["hunter"]
                                     and p[1].split(".")[0] == f["prey"]})

    def test_cli_prints_the_same_json(self):
        out = io.StringIO()
        with redirect_stdout(out):
            self.assertEqual(food_web.main([]), 0)
        self.assertEqual(json.loads(out.getvalue()), self.found)


if __name__ == "__main__":
    unittest.main()
