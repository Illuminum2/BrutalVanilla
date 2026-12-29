package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import brutalvanilla.kit.HuntRoutine.Phase;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.HuntRoutine.Selector;
import brutalvanilla.kit.WaterHuntDriver;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The crocodile's hunt from the water (#450, #448), as tools/water_hunt_plan.py writes it, compiles and decides. */
class WaterHuntPlanTest {
	// What tools/water_hunt_plan.py writes for mobs/crocodile, unchanged.
	static final WaterHuntDriver.Plan CROCODILE = new WaterHuntDriver.Plan(new HuntRoutine(new Hunt("hunt", 0.6, 8, null, "crocodile", Set.of("ground", "shallows", "water"), List.of(new Diet(1, 500, Map.of("shallows", 6.2F, "water", 6.2F), How.AMBUSH, List.of(), List.of(new Selector("kind", "hoofed")), false)), null, new Chase(new Gait("swim", 6.2F), 12), "attack", false, new Duration(60, 160)), new Action("eat_kill", "eat_ground", new Duration(600, 2400)), null, 2), new WaterHuntDriver.Roll("death_roll", "death_roll", Set.of("water")), 0.4F);

	// What hunt_plan.prey_profiles writes for mobs/plains_zebra and mobs/african_bush_elephant.
	private static final Profile ZEBRA = new Profile("plains_zebra", "herd_grazer", 300, Set.of("hoofed", "mammal"), Set.of("group", "size"), 9.0F, Set.of());
	private static final Profile ELEPHANT = new Profile("african_bush_elephant", "bold_grazer", 6000, Set.of("mammal"), Set.of("group", "size", "tusks"), 5.2F, Set.of());

	@Test
	void itRunsAtItsPreyFromTheStartAndRollsInWater() {
		assertEquals(Phase.CHASE, CROCODILE.routine().first());
		assertEquals(Set.of("water"), CROCODILE.roll().zones());
		assertEquals("death_roll", CROCODILE.roll().clip());
	}

	/** By ambush it needs half a zebra's 9 blocks/s, which its swim of 6.2 has; on dry ground it never takes it. */
	@Test
	void itTakesAZebraAtTheEdgeButNotOnDryGround() {
		var routine = CROCODILE.routine();
		assertNull(routine.refuses(new Prey(1, ZEBRA, "shallows", 6)));
		assertNull(routine.refuses(new Prey(1, ZEBRA, "water", 6)));
		assertTrue(routine.refuses(new Prey(1, ZEBRA, "ground", 6)).endsWith("in ground"));
		var decision = routine.choose(new Now(0.8, Double.POSITIVE_INFINITY, List.of(new Prey(1, ZEBRA, "ground", 4),
				new Prey(2, ZEBRA, "shallows", 7))));
		assertNotNull(decision.prey());
		assertEquals(2, decision.prey().id());
	}

	@Test
	void tooHeavyOrTooFarIsLeft() {
		var routine = CROCODILE.routine();
		assertTrue(routine.refuses(new Prey(1, ELEPHANT, "shallows", 3)).contains("outside 1.0 to 500.0"));
		assertNull(routine.choose(new Now(0.8, Double.POSITIVE_INFINITY, List.of(new Prey(1, ZEBRA, "shallows", 9))))
				.prey());
	}
}
