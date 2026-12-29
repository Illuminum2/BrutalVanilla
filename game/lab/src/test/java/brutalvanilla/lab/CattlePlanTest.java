package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.CattlePlay;
import org.junit.jupiter.api.Test;

/** The cattle's solitary routine (#270): what its compiled plan says and how it chooses. */
class CattlePlanTest {
	private static final GroundPlan PLAN = CattlePlan.PLAN;

	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(0.6F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.6F, PLAN.feed().stepSpeed(), 1e-6F);
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(GroundPlan.Time.NIGHT, PLAN.rest().time());
		assertNull(PLAN.pastime());
		assertEquals("panic", PLAN.threats().bolt().run().name(), "it trots off, and gallops when pressed (#385)");
	}

	/** The animation player picks the walk at the plan's wander and grazing step speeds. */
	@Test
	void plannedSpeedsSelectTheWalk() {
		assertEquals("walk", CattlePlay.RIG.gaitFor(PLAN.wander().speed()).name());
		assertEquals("walk", CattlePlay.RIG.gaitFor(PLAN.feed().stepSpeed()).name());
		assertTrue(CattlePlay.RIG.clip("graze").with().contains("walk"), "graze lets it walk on");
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
