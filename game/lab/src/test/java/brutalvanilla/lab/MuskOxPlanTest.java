package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.MuskOxPlan;
import brutalvanilla.lab.gen.MuskOxPlay;
import org.junit.jupiter.api.Test;

/** The musk ox's solitary routine (#274): what its compiled plan says and how it chooses. */
class MuskOxPlanTest {
	private static final GroundPlan PLAN = MuskOxPlan.PLAN;

	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(0.5F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.5F, PLAN.feed().stepSpeed(), 1e-6F);
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(GroundPlan.Time.ANY, PLAN.rest().time());
		assertNull(PLAN.pastime());
	}

	/** The animation player picks the walk at the plan's wander and grazing step speeds. */
	@Test
	void plannedSpeedsSelectTheWalk() {
		assertEquals("walk", MuskOxPlay.RIG.gaitFor(PLAN.wander().speed()).name());
		assertEquals("walk", MuskOxPlay.RIG.gaitFor(PLAN.feed().stepSpeed()).name());
		assertTrue(MuskOxPlay.RIG.clip("graze").with().contains("walk"), "graze lets it walk on");
	}

	@Test
	void grazesOnlyOnGrassAndSleepsDayOrNight() {
		assertSame(PLAN.feed().action(), PLAN.choose(0.8, 0, false, true, false), "hungry on grass");
		assertNull(PLAN.choose(0.8, 0, false, false, false), "hungry on stone");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, true, false, false), "tired at night");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, false, false, false), "tired by day");
		assertNull(PLAN.choose(0, 0.1, true, false, false), "rested at night");
	}
}
