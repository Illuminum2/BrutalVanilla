package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.HorsePlan;
import brutalvanilla.lab.gen.HorsePlay;
import org.junit.jupiter.api.Test;

/** The horse's solitary routine (#273): what its compiled plan says and how it chooses. */
class HorsePlanTest {
	private static final GroundPlan PLAN = HorsePlan.PLAN;

	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(1.0F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0F, PLAN.feed().stepSpeed(), "graze allows no gait, so it never steps");
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(GroundPlan.Time.ANY, PLAN.rest().time());
		assertNull(PLAN.pastime());
		assertEquals("buck", PLAN.threats().defend().name(), "beside its flee (#385)");
	}

	/** The animation player picks the walk at the plan's wander speed; graze lets no gait run with it. */
	@Test
	void plannedSpeedSelectsTheWalk() {
		assertEquals("walk", HorsePlay.RIG.gaitFor(PLAN.wander().speed()).name());
		assertTrue(HorsePlay.RIG.clip("graze").with().isEmpty(), "graze lets nothing run with it");
	}

	@Test
	void grazesOnlyOnGrassAndSleepsDayOrNight() {
		assertSame(PLAN.feed().action(), PLAN.choose(0.8, 0, false, true, false), "hungry on grass");
		assertNull(PLAN.choose(0.8, 0, false, false, false), "hungry on stone");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, true, false, false), "tired at night");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, false, false, false), "tired by day");
		assertNull(PLAN.choose(0, 0.1, false, false, false), "rested by day");
	}
}
