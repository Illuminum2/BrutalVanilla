package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.HerdEscape;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.PlainsZebraPlay;
import org.junit.jupiter.api.Test;

/** The plains zebra's solitary routine (#275): what its compiled plan says and how it chooses. */
class PlainsZebraPlanTest {
	private static final GroundPlan PLAN = PlainsZebraPlan.PLAN;

	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(1.2F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(1.2F, PLAN.feed().stepSpeed(), 1e-6F);
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(GroundPlan.Time.ANY, PLAN.rest().time());
		assertEquals("lookout", PLAN.pastime().action().name());
		assertNull(PLAN.threats().warn());
		assertNull(PLAN.threats().defend());
	}

	/** It flees its own threats, and with its group when it sees a member flee (#381, #385). */
	@Test
	void fleesWithItsGroup() {
		var run = new GroundFlee.Plan("flee", "run", 9.0F, 10, 100, 32, new GroundPlan.Duration(200, 400));
		assertEquals(new GroundPlan.Flee(run, true, HerdEscape.FLEEING, 32), PLAN.threats().flee());
	}

	/** The animation player picks the walk at the plan's wander and grazing step speeds. */
	@Test
	void plannedSpeedsSelectTheWalk() {
		assertEquals("walk", PlainsZebraPlay.RIG.gaitFor(PLAN.wander().speed()).name());
		assertEquals("walk", PlainsZebraPlay.RIG.gaitFor(PLAN.feed().stepSpeed()).name());
		assertTrue(PlainsZebraPlay.RIG.clip("graze").with().contains("walk"), "graze lets it walk on");
	}

	@Test
	void grazesOnlyOnGrassAndSleepsAtAnyHour() {
		assertSame(PLAN.feed().action(), PLAN.choose(0.8, 0, false, true, false), "hungry on grass");
		assertNull(PLAN.choose(0.8, 0, false, false, false), "hungry on stone");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, true, false, false), "tired at night");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, false, false, false), "tired by day");
		assertNull(PLAN.choose(0, 0.1, true, false, false), "rested at night");
	}
}
