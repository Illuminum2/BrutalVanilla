package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundFood.Diet;
import brutalvanilla.kit.GroundFood.Observation;
import brutalvanilla.kit.GroundFood.Source;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Whether a feed behaviour's declared source may be eaten here (#377), from explicit observations and without a
 * world. The sources' zones are those of style/sources.toml; the diets those of the merged plans named on each.
 */
class GroundFoodTest {
	// style/sources.toml
	static final Source GRASS = new Source("grass", Set.of("ground"));
	static final Source BROWSE = new Source("browse", Set.of("ground", "tree"));
	static final Source SEEDS = new Source("seeds", Set.of("ground", "tree"));
	static final Source WATER_PLANTS = new Source("water_plants", Set.of("shallows", "water"));

	// mobs/cattle/behaviour.toml: grass only
	static final GroundFood CATTLE = new GroundFood(List.of(new Diet("grass", null)));
	// mobs/moose/behaviour.toml: browse, grass, water plants only in the shallows
	static final GroundFood MOOSE = new GroundFood(List.of(new Diet("browse", null), new Diet("grass", null),
			new Diet("water_plants", Set.of("shallows"))));
	// mobs/chicken/behaviour.toml: seeds and insects, both only on the ground
	static final GroundFood CHICKEN = new GroundFood(List.of(new Diet("seeds", Set.of("ground")),
			new Diet("insects", Set.of("ground"))));

	/** The same answer as GroundRoutine's grass block test: grass under its feet, or none. */
	@Test
	void grassDecidesAsTheGrassBlockDid() {
		assertTrue(CATTLE.decide(GRASS, "ground", List.of(new Observation("grass", "ground"))).eligible());
		var none = CATTLE.decide(GRASS, "ground", List.of());
		assertFalse(none.eligible());
		assertEquals("no grass here", none.reason());
	}

	/** The moose's graze goes to browse: present, it eats; only grass seen, it does not substitute it. */
	@Test
	void browseOnlyWhereBrowseIsSeen() {
		var present = MOOSE.decide(BROWSE, "ground", List.of(new Observation("browse", "ground")));
		assertTrue(present.eligible());
		assertEquals("browse here", present.reason());
		var absent = MOOSE.decide(BROWSE, "ground", List.of(new Observation("grass", "ground")));
		assertFalse(absent.eligible(), "grass is not browse");
		assertEquals("no browse here", absent.reason());
	}

	/** Food seen in another zone than the animal's is not food it stands at. */
	@Test
	void foodInAnotherZoneDoesNotCount() {
		var other = MOOSE.decide(BROWSE, "ground", List.of(new Observation("browse", "tree")));
		assertFalse(other.eligible());
		assertEquals("no browse here", other.reason());
	}

	/** Water plants grow on the ground nowhere: a moose on land cannot feed on them, seen or not. */
	@Test
	void wrongZone() {
		var land = MOOSE.decide(WATER_PLANTS, "ground", List.of(new Observation("water_plants", "ground")));
		assertFalse(land.eligible());
		assertEquals("water_plants not in ground", land.reason());
		assertTrue(MOOSE.decide(WATER_PLANTS, "shallows", List.of(new Observation("water_plants", "shallows")))
				.eligible());
	}

	/** The diet's own where narrows the source's zones: seeds grow in trees, but the chicken takes them on the ground. */
	@Test
	void aNarrowedDietIsRespected() {
		var tree = CHICKEN.decide(SEEDS, "tree", List.of(new Observation("seeds", "tree")));
		assertFalse(tree.eligible());
		assertEquals("its diet takes seeds only in ground", tree.reason());
		var deep = MOOSE.decide(WATER_PLANTS, "water", List.of(new Observation("water_plants", "water")));
		assertFalse(deep.eligible(), "the moose's water plants only in the shallows");
		assertTrue(CHICKEN.decide(SEEDS, "ground", List.of(new Observation("seeds", "ground"))).eligible());
	}

	/** Food it eats but cannot see here: insects pecked about do not make seeds. */
	@Test
	void unavailableFood() {
		var seen = List.of(new Observation("insects", "ground"));
		var seeds = CHICKEN.decide(SEEDS, "ground", seen);
		assertFalse(seeds.eligible());
		assertEquals("no seeds here", seeds.reason());
	}

	/** A source outside the diet is a broken plan, not a hungry animal: it is never eligible. */
	@Test
	void aSourceOutsideTheDietIsRefused() {
		var browse = CATTLE.decide(BROWSE, "ground", List.of(new Observation("browse", "ground")));
		assertFalse(browse.eligible());
		assertEquals("browse not in its diet", browse.reason());
	}

	/** A diet narrowing to a zone the source is never found in is invalid data and is rejected on construction. */
	@Test
	void aDietZoneOutsideTheSourceIsInvalid() {
		var diet = new GroundFood(List.of(new Diet("seeds", Set.of("air"))));
		var wrong = assertThrows(IllegalArgumentException.class,
				() -> diet.decide(SEEDS, "air", List.of(new Observation("seeds", "air"))));
		assertEquals("diet seeds where [air] outside the source's zones [ground, tree]", wrong.getMessage());
	}
}
