package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.HuntRoutine.Chase;
import brutalvanilla.kit.HuntRoutine.Diet;
import brutalvanilla.kit.HuntRoutine.How;
import brutalvanilla.kit.HuntRoutine.Hunt;
import brutalvanilla.kit.HuntRoutine.Now;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.HuntRoutine.Selector;
import brutalvanilla.kit.StoopDriver;
import brutalvanilla.kit.StoopDriver.Dive;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The golden eagle's hunt from the air (#385), as tools/stoop_plan.py writes it, and what its dive decides. */
class StoopPlanTest {
	// What tools/stoop_plan.py writes for mobs/golden_eagle, unchanged.
	private static final StoopDriver.Plan EAGLE = new StoopDriver.Plan(new HuntRoutine(new Hunt("hunt", 0.5, 48, null, "golden_eagle", Set.of("air", "cliff", "ground", "perch"), List.of(new Diet(0.3, 10, Map.of("ground", 14F), How.STOOP, List.of(), List.of(new Selector("kind", "rodent")), false)), null, new Chase(new Gait("glide", 8.2F), 48), "stoop", false, new Duration(600, 1200)), new Action("eat_kill", "eat_ground", new Duration(400, 1200))), 14F, "mantle");
	/** Its clip's hit mark, 2.05 s, in ticks. */
	private static final int HIT = 41;
	private static final Profile RABBIT = new Profile("european_rabbit", "burrower", 1.5, Set.of("mammal"), Set.of(), 20F, Set.of("burrow"));
	private static final Profile MARMOT = new Profile("alpine_marmot", "burrower", 5, Set.of("mammal", "rodent"), Set.of(), 5F, Set.of("burrow"));

	@Test
	void itTakesFastPreyInTheOpenOnly() {
		HuntRoutine hunt = EAGLE.routine();
		assertNull(hunt.refuses(new Prey(1, RABBIT, "ground", 30)), "a dive asks for no speed on the ground");
		assertNotNull(hunt.refuses(new Prey(1, RABBIT, "burrow", 30)));
		assertNotNull(hunt.refuses(new Prey(1, RABBIT, "water", 30)));
		var choice = hunt.choose(new Now(0.6, Double.POSITIVE_INFINITY, List.of(new Prey(1, RABBIT, "ground", 20),
				new Prey(2, MARMOT, "ground", 40), new Prey(3, MARMOT, "ground", 49))));
		assertEquals(2, choice.prey().id(), "a rodent before a nearer rabbit");
	}

	@Test
	void itDivesFromAboveWithRoomForPreyThatRuns() {
		double height = EAGLE.height(HIT);
		assertTrue(height < EAGLE.way(HIT), "no room to follow");
		assertTrue(EAGLE.mayDive(height, 0, HIT));
		assertTrue(EAGLE.mayDive(height, 0.2 * height, HIT), "from its circle");
		assertFalse(EAGLE.mayDive(height, height, HIT), "too flat");
		assertFalse(EAGLE.mayDive(3, 0, HIT), "too low");
		assertFalse(EAGLE.mayDive(EAGLE.way(HIT), 0, HIT), "too high to be there in time");
	}

	@Test
	void aDiveIsBrokenOffWhenItCannotGetThere() {
		assertNull(EAGLE.breaksOff(new Dive(true, null, true, false, 14, 20)));
		assertEquals("its prey got away", EAGLE.breaksOff(new Dive(true, null, true, false, 16, 20)));
		assertEquals("lost sight of its prey", EAGLE.breaksOff(new Dive(true, null, false, false, 10, 20)));
		assertEquals("something in its way", EAGLE.breaksOff(new Dive(true, null, true, true, 10, 20)));
		assertEquals("in water", EAGLE.breaksOff(new Dive(true, "in water", true, false, 10, 20)));
		assertEquals("prey gone", EAGLE.breaksOff(new Dive(false, null, false, false, 10, 20)));
		assertNull(EAGLE.breaksOff(new Dive(true, null, false, true, 1, 1)), "at its prey the ground under it is no obstacle");
	}
}
