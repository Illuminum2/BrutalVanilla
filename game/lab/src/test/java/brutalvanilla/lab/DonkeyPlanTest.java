package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.DonkeyPlan;
import brutalvanilla.lab.gen.DonkeyPlay;
import org.junit.jupiter.api.Test;

/** The donkey's solitary routine (#272): what its compiled plan says and how it chooses. */
class DonkeyPlanTest {
	private static final GroundPlan PLAN = DonkeyPlan.PLAN;

	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(0.9F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.9F, PLAN.feed().stepSpeed(), 1e-6F);
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(GroundPlan.Time.NIGHT, PLAN.rest().time());
		assertNull(PLAN.pastime());
		assertNull(PLAN.threats());
	}

	/** The animation player picks the walk at the plan's wander and grazing step speeds. */
	@Test
	void plannedSpeedsSelectTheWalk() {
		assertEquals("walk", DonkeyPlay.RIG.gaitFor(PLAN.wander().speed()).name());
		assertEquals("walk", DonkeyPlay.RIG.gaitFor(PLAN.feed().stepSpeed()).name());
		assertTrue(DonkeyPlay.RIG.clip("graze").with().contains("walk"), "graze lets it walk on");
	}

	@Test
	void grazesOnlyOnGrassAndSleepsOnlyAtNight() {
		assertSame(PLAN.feed().action(), PLAN.choose(0.8, 0, false, true, false), "hungry on grass");
		assertNull(PLAN.choose(0.8, 0, false, false, false), "hungry on stone");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, true, false, false), "tired at night");
		assertNull(PLAN.choose(0, 0.9, false, false, false), "tired by day");
		assertNull(PLAN.choose(0, 0.1, true, false, false), "rested at night");
	}
}
