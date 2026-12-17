package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundFood.Diet;
import brutalvanilla.kit.GroundFood.Source;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.lab.gen.AlpineChamoisPlan;
import brutalvanilla.lab.gen.AlpineIbexPlan;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.DomesticSheepPlan;
import brutalvanilla.lab.gen.DonkeyPlan;
import brutalvanilla.lab.gen.HorsePlan;
import brutalvanilla.lab.gen.MuskOxPlan;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.RedDeerPlan;
import brutalvanilla.lab.gen.ReticulatedGiraffePlan;
import brutalvanilla.lab.gen.WoollyRhinocerosPlan;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.Test;

/**
 * #387 (food) and #388 (rest place) checked against the catalogue's real plans (#385 row D), beyond the single
 * examples of GroundFoodTest and GroundRestPlaceTest. Each input is copied from the file named beside it, or taken
 * from the plans the compiler generates; nothing here reads the world (FoodAndPlaceGameTest does).
 *
 * <p>One test pins a gap in plan data rather than in the code: eight plans rest at a place whose zone their profile
 * never reaches (reported on #385). The bear's fishing, once outside its diet, is fixed by the owner's decision there.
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

	// mobs/bear/behaviour.toml: fruit, roots, insects only on the ground, carrion, water_catch only in the shallows
	// (the takes entry is not a source)
	static final GroundFood BEAR = new GroundFood(List.of(new Diet("fruit", null), new Diet("roots", null),
			new Diet("insects", Set.of("ground")), new Diet("carrion", null),
			new Diet("water_catch", Set.of("shallows"))));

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
	 * The bear's behaviours.fish feeds on water_catch, which its [[diet]] once lacked, so the fishing could never
	 * start (#385; the owner added it). It fishes standing in the shallows, where it sees a catch; not on the bank,
	 * and not swimming in open water, which water_catch would otherwise allow.
	 */
	@Test
	void bearFishesOnlyInTheShallows() {
		var shallows = BEAR.decide(WATER_CATCH, "shallows",
				List.of(new GroundFood.Observation("water_catch", "shallows")));
		assertTrue(shallows.eligible(), shallows.reason());
		assertEquals("no water_catch here", BEAR.decide(WATER_CATCH, "shallows", List.of()).reason());
		assertEquals("water_catch not in ground", BEAR.decide(WATER_CATCH, "ground",
				List.of(new GroundFood.Observation("water_catch", "ground"))).reason());
		assertEquals("its diet takes water_catch only in shallows", BEAR.decide(WATER_CATCH, "water",
				List.of(new GroundFood.Observation("water_catch", "water"))).reason());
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

	// The thirteen plans tools/ground_plan.py compiles at #385 row A's checkpoint 5400db82, by species.
	static final Map<String, GroundPlan> COMPILED = Map.ofEntries(Map.entry("alpine_chamois", AlpineChamoisPlan.PLAN),
			Map.entry("alpine_ibex", AlpineIbexPlan.PLAN), Map.entry("bear", BearPlan.PLAN),
			Map.entry("bison", BisonPlan.PLAN), Map.entry("cattle", CattlePlan.PLAN),
			Map.entry("domestic_sheep", DomesticSheepPlan.PLAN), Map.entry("donkey", DonkeyPlan.PLAN),
			Map.entry("horse", HorsePlan.PLAN), Map.entry("musk_ox", MuskOxPlan.PLAN),
			Map.entry("plains_zebra", PlainsZebraPlan.PLAN), Map.entry("red_deer", RedDeerPlan.PLAN),
			Map.entry("reticulated_giraffe", ReticulatedGiraffePlan.PLAN),
			Map.entry("woolly_rhinoceros", WoollyRhinocerosPlan.PLAN));

	/**
	 * The compiler gives each feed the source its plan names (bear forage: fruit; giraffe graze: browse; every other
	 * compiled plan grass, the default) with that source's zones from style/sources.toml, and a diet holding that
	 * source's own [[diet]] entry. None of these entries narrows its source.
	 */
	@Test
	void compiledFeedsMatchTheirPlans() {
		var expected = Map.of("bear", FRUIT, "reticulated_giraffe", BROWSE);
		assertAll(COMPILED.entrySet().stream().<Executable>map(e -> () -> {
			GroundPlan.Feed feed = e.getValue().feed();
			Source source = expected.getOrDefault(e.getKey(), GRASS);
			assertEquals(source, feed.source(), e.getKey());
			String name = source.name();
			assertTrue(feed.diet().decide(source, "ground", List.of(new GroundFood.Observation(name, "ground")))
					.eligible(), e.getKey() + " on " + name);
			assertEquals("no " + name + " here", feed.diet().decide(source, "ground", List.of()).reason(), e.getKey());
		}));
	}

	/**
	 * What the lab's carpets offer the compiled feeds: the giraffe does not graze the grass under a browse carpet's
	 * edge as browse, nor the bear browse as fruit. Grass grazers are untouched by a carpet laid on their grass.
	 */
	@Test
	void compiledFeedsDoNotSubstitute() {
		var grassOnly = List.of(new GroundFood.Observation("grass", "ground"));
		var giraffe = ReticulatedGiraffePlan.PLAN.feed();
		assertEquals("no browse here", giraffe.diet().decide(giraffe.source(), "ground", grassOnly).reason());
		var bear = BearPlan.PLAN.feed();
		var browse = List.of(new GroundFood.Observation("grass", "ground"), new GroundFood.Observation("browse", "ground"));
		assertEquals("no fruit here", bear.diet().decide(bear.source(), "ground", browse).reason());
		var cow = CattlePlan.PLAN.feed();
		assertTrue(cow.diet().decide(cow.source(), "ground", browse).eligible(), "grass under a browse carpet");
	}

	/**
	 * Only the ibex and the chamois rest at a place (a ledge, in the cliff zone); every other compiled plan rests
	 * anywhere, as before. Standing on its ledge it rests but does not graze: grass grows on the ground only
	 * (style/sources.toml), and the routine reads the zone from the place the animal stands at.
	 */
	@Test
	void compiledRestPlaces() {
		var ledge = new GroundRestPlace.Observation("ledge", "cliff");
		assertAll(COMPILED.entrySet().stream().<Executable>map(e -> () -> {
			GroundPlan plan = e.getValue();
			boolean climber = e.getKey().startsWith("alpine_");
			assertEquals(climber ? LEDGE : GroundRestPlace.ANYWHERE, plan.rest().at(), e.getKey());
			assertNull(plan.rest().at().refuses(ledge), e.getKey() + " on a ledge");
			if (climber) {
				assertEquals("no ledge seen", plan.rest().at().refuses(null), e.getKey());
				assertEquals("grass not in cliff", plan.feed().diet().decide(plan.feed().source(), "cliff",
						List.of(new GroundFood.Observation("grass", "cliff"))).reason(), e.getKey());
			}
		}));
	}
}
