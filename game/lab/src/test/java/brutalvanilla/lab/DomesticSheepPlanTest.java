package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.DomesticSheepPlan;
import brutalvanilla.lab.gen.DomesticSheepPlay;
import org.junit.jupiter.api.Test;

/** The domestic sheep's solitary routine (#271): what its compiled plan says and how it chooses. */
class DomesticSheepPlanTest {
	private static final GroundPlan PLAN = DomesticSheepPlan.PLAN;

	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(0.7F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.7F, PLAN.feed().stepSpeed(), 1e-6F);
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(GroundPlan.Time.NIGHT, PLAN.rest().time());
		assertNull(PLAN.pastime());
		assertEquals("flee", PLAN.threats().flee().run().name());
	}

	/** The animation player picks the walk at the plan's wander and grazing step speeds. */
	@Test
	void plannedSpeedsSelectTheWalk() {
		assertEquals("walk", DomesticSheepPlay.RIG.gaitFor(PLAN.wander().speed()).name());
		assertEquals("walk", DomesticSheepPlay.RIG.gaitFor(PLAN.feed().stepSpeed()).name());
		assertTrue(DomesticSheepPlay.RIG.clip("graze").with().contains("walk"), "graze lets it walk on");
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
