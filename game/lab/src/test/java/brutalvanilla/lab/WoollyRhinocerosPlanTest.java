package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.WoollyRhinocerosPlan;
import brutalvanilla.lab.gen.WoollyRhinocerosPlay;
import org.junit.jupiter.api.Test;

/** The woolly rhinoceros's solitary routine (#277): what its compiled plan says and how it chooses. */
class WoollyRhinocerosPlanTest {
	private static final GroundPlan PLAN = WoollyRhinocerosPlan.PLAN;

	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(0.4F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.4F, PLAN.feed().stepSpeed(), 1e-6F);
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(GroundPlan.Time.ANY, PLAN.rest().time());
		assertNull(PLAN.pastime());
		assertEquals("warn", PLAN.threats().warn().action().name(), "beside its defend and flee (#385)");
	}

	/** The animation player picks the walk at the plan's wander and grazing step speeds. */
	@Test
	void plannedSpeedsSelectTheWalk() {
		assertEquals("walk", WoollyRhinocerosPlay.RIG.gaitFor(PLAN.wander().speed()).name());
		assertEquals("walk", WoollyRhinocerosPlay.RIG.gaitFor(PLAN.feed().stepSpeed()).name());
		assertTrue(WoollyRhinocerosPlay.RIG.clip("graze").with().contains("walk"), "graze lets it walk on");
	}

	@Test
	void grazesOnlyOnGrassAndSleepsByDayOrNight() {
		assertSame(PLAN.feed().action(), PLAN.choose(0.8, 0, false, true, false), "hungry on grass");
		assertNull(PLAN.choose(0.8, 0, false, false, false), "hungry on stone");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, true, false, false), "tired at night");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, false, false, false), "tired by day");
		assertNull(PLAN.choose(0, 0.1, false, false, false), "rested");
	}
}
