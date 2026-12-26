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
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The golden eagle's hunt from the air (#385), as tools/stoop_plan.py writes it, and what its dive decides. */
class StoopPlanTest {
	// What tools/stoop_plan.py writes for mobs/golden_eagle, unchanged.
	private static final StoopDriver.Plan EAGLE = new StoopDriver.Plan(new HuntRoutine(new Hunt("hunt", 0.5, 48, null, "golden_eagle", Set.of("air", "cliff", "ground", "perch"), List.of(new Diet(0.3, 10, Map.of("ground", 14F), How.STOOP, List.of(), List.of(new Selector("kind", "rodent")), false)), null, new Chase(new Gait("glide", 10.0F), 48), "stoop", false, new Duration(600, 1200)), new Action("eat_kill", "eat_ground", new Duration(400, 1200))), 14F, "mantle");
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
	void itDivesFromAboveAtPreyAheadOfIt() {
		double height = EAGLE.height();
		assertTrue(EAGLE.mayDive(height, 1.4 * height, 0, 0));
		assertFalse(EAGLE.mayDive(height, 0.2 * height, 0, 0), "too steep to pitch over to");
		assertFalse(EAGLE.mayDive(height, 3 * height, 0, 0), "too flat");
		assertFalse(EAGLE.mayDive(3, 4, 0, 0), "too low");
		assertFalse(EAGLE.mayDive(height, 1.4 * height, Math.PI / 2, 0), "its prey lies to the side");
		assertFalse(EAGLE.mayDive(height, 1.4 * height, 0, Math.toRadians(35)), "still in its turn");
	}

	@Test
	void itMeetsPreyWhereThatRunsTo() {
		var ahead = new Vec3(0, -3, 4);
		assertEquals(0.5, StoopDriver.Plan.meetsIn(ahead, Vec3.ZERO, 10), 1e-9);
		double away = StoopDriver.Plan.meetsIn(ahead, new Vec3(0, 0, 7), 12);
		assertEquals(12 * away, ahead.add(0, 0, 7 * away).length(), 1e-9, "it is there as the prey is");
		assertTrue(away > StoopDriver.Plan.meetsIn(ahead, new Vec3(0, 0, -7), 12), "prey that comes on is met sooner");
		assertEquals(2.5, StoopDriver.Plan.meetsIn(ahead, new Vec3(0, 0, 13), 12), "faster prey is never met");
	}

	@Test
	void aDiveIsBrokenOffWhenItCannotGetThere() {
		assertNull(EAGLE.breaksOff(new Dive(true, null, true, false, 0, 14, 14)));
		assertEquals("missed", EAGLE.breaksOff(new Dive(true, null, true, false, 0, 4, 2)));
		assertEquals("lost sight of its prey", EAGLE.breaksOff(new Dive(true, null, false, false, 0, 10, 10)));
		assertEquals("something in its way", EAGLE.breaksOff(new Dive(true, null, true, true, 0, 10, 10)));
		assertEquals("in water", EAGLE.breaksOff(new Dive(true, "in water", true, false, 0, 10, 10)));
		assertEquals("prey gone", EAGLE.breaksOff(new Dive(false, null, false, false, 0, 10, 10)));
		assertNull(EAGLE.breaksOff(new Dive(true, null, false, true, 0, 1, 1)),
				"at its prey the ground under it is no obstacle");
		assertEquals("held up at its prey", EAGLE.breaksOff(new Dive(true, null, false, true, 11, 1, 1)));
	}
}
