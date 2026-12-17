package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundFood.Diet;
import brutalvanilla.kit.GroundFood.Source;
import brutalvanilla.kit.GroundRestPlace;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.Test;

/**
 * #387 (food) and #388 (rest place) checked against the catalogue's real plans (#385 row D), beyond the single
 * examples of GroundFoodTest and GroundRestPlaceTest. Each input is copied from the file named beside it; nothing
 * here reads the world, and nothing here is wired into GroundRoutine yet.
 *
 * <p>Two tests pin gaps in plan data rather than in the code: the bear's {@code fish} feeds on a source its diet
 * lacks, and eight plans rest at a place whose zone their profile never reaches. Both are reported on #385.
 */
class CoreEligibilityTest {
	// style/sources.toml
	static final Source GRASS = new Source("grass", Set.of("ground"));
	static final Source BROWSE = new Source("browse", Set.of("ground", "tree"));
	static final Source FRUIT = new Source("fruit", Set.of("ground", "tree"));
	static final Source ROOTS = new Source("roots", Set.of("ground"));
	static final Source LICHEN = new Source("lichen", Set.of("ground", "cliff"));
	static final Source INSECTS = new Source("insects", Set.of("ground", "air", "shallows", "water"));
	static final Source CARRION = new Source("carrion", Set.of("ground", "shallows"));
	static final Source WATER_CATCH = new Source("water_catch", Set.of("shallows", "water", "deep"));

	/** The [[diet]] source entries of the nine species the ground lab compiles (lab gen plans). */
	static final Map<String, List<Diet>> LAB_DIETS = Map.of(
			"bison", List.of(new Diet("grass", null), new Diet("browse", null)),
			"cattle", List.of(new Diet("grass", null)),
			"domestic_sheep", List.of(new Diet("grass", null)),
			"donkey", List.of(new Diet("grass", null), new Diet("browse", null)),
			"horse", List.of(new Diet("grass", null)),
			"musk_ox", List.of(new Diet("grass", null), new Diet("lichen", null), new Diet("browse", null)),
			"plains_zebra", List.of(new Diet("grass", null)),
			"red_deer", List.of(new Diet("grass", null), new Diet("browse", null)),
			"woolly_rhinoceros", List.of(new Diet("grass", null), new Diet("lichen", null)));

	// mobs/bear/behaviour.toml: fruit, roots, insects only on the ground, carrion (the takes entry is not a source)
	static final GroundFood BEAR = new GroundFood(List.of(new Diet("fruit", null), new Diet("roots", null),
			new Diet("insects", Set.of("ground")), new Diet("carrion", null)));

	/**
	 * Unchanged grass behaviour: every lab species grazes as GroundRoutine.grassAt did, grass block or not, even
	 * when browse or lichen of its own diet lies at its feet instead.
	 */
	@Test
	void everyLabGrazerKeepsTheGrassBlockAnswer() {
		var grass = List.of(new GroundFood.Observation("grass", "ground"));
		var other = List.of(new GroundFood.Observation("browse", "ground"), new GroundFood.Observation("lichen", "ground"));
		assertAll(LAB_DIETS.entrySet().stream().map(e -> (Executable) () -> {
			var food = new GroundFood(e.getValue());
			assertTrue(food.decide(GRASS, "ground", grass).eligible(), e.getKey() + " on grass");
			var none = food.decide(GRASS, "ground", other);
			assertFalse(none.eligible(), e.getKey() + " without grass");
			assertEquals("no grass here", none.reason(), e.getKey());
			assertEquals("grass not in tree", food.decide(GRASS, "tree", grass).reason(), e.getKey() + " off the ground");
		}));
	}

	/** The musk ox's lichen grows on cliffs too; its unnarrowed diet takes it there, but only where it is seen. */
	@Test
	void anUnnarrowedSourceFollowsItsOwnZones() {
		var muskOx = new GroundFood(LAB_DIETS.get("musk_ox"));
		assertTrue(muskOx.decide(LICHEN, "cliff", List.of(new GroundFood.Observation("lichen", "cliff"))).eligible());
		assertEquals("no lichen here",
				muskOx.decide(LICHEN, "cliff", List.of(new GroundFood.Observation("lichen", "ground"))).reason());
		assertEquals("lichen not in its diet",
				new GroundFood(LAB_DIETS.get("horse")).decide(LICHEN, "ground",
						List.of(new GroundFood.Observation("lichen", "ground"))).reason());
	}

	/** Absent food: the bear's forage asks for fruit; roots, insects and carrion of its own diet do not stand in. */
	@Test
	void absentFoodIsNotSubstitutedFromTheSameDiet() {
		var rest = List.of(new GroundFood.Observation("roots", "ground"), new GroundFood.Observation("insects", "ground"),
				new GroundFood.Observation("carrion", "ground"), new GroundFood.Observation("fruit", "tree"));
		var forage = BEAR.decide(FRUIT, "ground", rest);
		assertFalse(forage.eligible());
		assertEquals("no fruit here", forage.reason());
		assertTrue(BEAR.decide(ROOTS, "ground", rest).eligible());
		assertTrue(BEAR.decide(FRUIT, "tree", rest).eligible(), "fruit is found in trees, and the bear climbs");
	}

	/**
	 * Wrong zone, by the diet's narrowing: insects live in the shallows too, but the bear takes them only on the
	 * ground. Carrion, unnarrowed, it takes in both.
	 */
	@Test
	void wrongZoneByTheDietsNarrowing() {
		var wading = BEAR.decide(INSECTS, "shallows", List.of(new GroundFood.Observation("insects", "shallows")));
		assertFalse(wading.eligible());
		assertEquals("its diet takes insects only in ground", wading.reason());
		assertTrue(BEAR.decide(CARRION, "shallows", List.of(new GroundFood.Observation("carrion", "shallows")))
				.eligible());
		assertEquals("carrion not in water",
				BEAR.decide(CARRION, "water", List.of(new GroundFood.Observation("carrion", "water"))).reason());
	}

	/**
	 * Plan gap: mobs/bear/behaviour.toml behaviours.fish has source = "water_catch", which its [[diet]] lacks
	 * (behaviour_check passes it). GroundFood correctly refuses it even in the shallows with fish seen, so the
	 * bear's autumn fishing can never start until the plan adds the source or the checker refuses the plan.
	 */
	@Test
	void bearFishIsOutsideItsDiet() {
		var fish = BEAR.decide(WATER_CATCH, "shallows", List.of(new GroundFood.Observation("water_catch", "shallows")));
		assertFalse(fish.eligible());
		assertEquals("water_catch not in its diet", fish.reason());
	}

	// style/places.toml: each place the catalogue rests at, with its zone
	static final GroundRestPlace COVER = new GroundRestPlace("cover", "ground");
	static final GroundRestPlace BANK = new GroundRestPlace("bank", "ground");
	static final GroundRestPlace BURROW = new GroundRestPlace("burrow", "burrow");
	static final GroundRestPlace DEN = new GroundRestPlace("den", "burrow");
	static final GroundRestPlace LEDGE = new GroundRestPlace("ledge", "cliff");
	static final GroundRestPlace ROOST = new GroundRestPlace("roost", "perch");

	/**
	 * Restricted rest across the catalogue: wild boar and armadillo (cover), hippopotamus, crocodile and grey seal
	 * (bank), platypus (burrow), badger (den), chamois and ibex (ledge), pipistrelle (roost). Each passes only at its
	 * own place in its own zone; the place names alone do not swap (cover and bank share the ground, burrow and den
	 * the burrow zone).
	 */
	@Test
	void eachCataloguePlacePassesOnlyAtItself() {
		var all = List.of(COVER, BANK, BURROW, DEN, LEDGE, ROOST);
		assertAll(all.stream().<Executable>map(at -> () -> {
			assertNull(at.refuses(new GroundRestPlace.Observation(at.place(), at.zone())), at.place());
			assertEquals("no " + at.place() + " seen", at.refuses(null));
			for (var other : all) {
				if (other != at) {
					assertEquals("at " + other.place() + ", needs " + at.place(),
							at.refuses(new GroundRestPlace.Observation(other.place(), other.zone())));
				}
			}
		}));
		assertEquals("in shallows, bank needs ground", BANK.refuses(new GroundRestPlace.Observation("bank", "shallows")),
				"a hippo still in the shallows is not yet on its bank");
	}

	/** Every species the lab compiles sleeps anywhere: no place may refuse what it did before (lab gen plans). */
	@Test
	void labSpeciesRestAnywhere() {
		assertTrue(GroundRestPlace.ANYWHERE.passes(null));
		assertTrue(GroundRestPlace.ANYWHERE.passes(new GroundRestPlace.Observation("bank", "shallows")));
	}

	/**
	 * Plan gap: these plans rest at a place whose zone neither their moves (style/profile.toml [mode.*]) nor their
	 * profile.zones give, although plan-format.md says zones lists "zones it uses beyond those its moves give".
	 * An honest observation is always in a zone the mob can be in, so the rest place can never pass for them.
	 */
	@Test
	void restPlacesOutsideTheMobsZonesNeverPass() {
		record Case(String plan, GroundRestPlace at, Set<String> reach) {}
		var cases = List.of(
				new Case("bear.den", DEN, Set.of("ground", "shallows", "tree", "water")),
				new Case("chicken.sleep", ROOST, Set.of("air", "ground")),
				new Case("eurasian_otter.sleep", DEN, Set.of("ground", "shallows", "water")),
				new Case("european_herring_gull.sleep", LEDGE, Set.of("air", "ground", "perch", "shallows", "water")),
				new Case("heron.sleep", ROOST, Set.of("air", "ground", "shallows")),
				new Case("parrot.sleep", ROOST, Set.of("air", "ground", "tree")),
				new Case("sand_cat.sleep", BURROW, Set.of("ground")),
				new Case("western_capercaillie.sleep", ROOST, Set.of("air", "ground", "tree")));
		assertAll(cases.stream().<Executable>map(c -> () -> {
			assertFalse(c.reach().contains(c.at().zone()), c.plan());
			for (String zone : c.reach()) {
				assertFalse(c.at().passes(new GroundRestPlace.Observation(c.at().place(), zone)), c.plan() + " in " + zone);
			}
		}));
	}
}
