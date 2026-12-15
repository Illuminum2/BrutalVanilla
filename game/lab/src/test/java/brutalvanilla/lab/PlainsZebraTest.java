package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.PlainsZebraPlay;
import org.junit.jupiter.api.Test;

/** The plains zebra's compiled plan, its gait selection and the lab scenes it can be replayed in. */
class PlainsZebraTest {
	private static final GroundPlan PLAN = PlainsZebraPlan.PLAN;

	/** The zebra's plan: grass feed with stepping, fast wander and day-or-night rest. */
	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("wander", PLAN.wander().name());
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(1.2F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.3, PLAN.feed().hungerAbove(), 1e-9);
		assertEquals(1.2F, PLAN.feed().stepSpeed(), 1e-6F);
		assertTrue(PlainsZebraPlay.RIG.clip("graze").with().contains("walk"), "graze allows walking");
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(0.6, PLAN.rest().tiredAbove(), 1e-9);
		assertEquals(GroundPlan.Time.ANY, PLAN.rest().time());
		assertTrue(!PLAN.rest().hurry(), "stands up calmly");
		assertEquals(0.4, PLAN.rest().wakeAbove(), 1e-9);
		assertNull(PLAN.pastime());
		assertNull(PLAN.threats());
	}

	/** The animation player selects the walk at the plan's 1.2 blocks a second. */
	@Test
	void walkingSpeedSelectsTheWalk() {
		assertEquals("walk", PlainsZebraPlay.RIG.gaitFor(PLAN.wander().speed()).name());
	}

	/** Tired, it rests by day and by night; graze needs grass. */
	@Test
	void restsAtAnyHourAndGrazesOnlyOnGrass() {
		GroundPlan.Action sleep = PLAN.rest().action();
		assertSame(sleep, PLAN.choose(0, 0.9, false, true, false), "day");
		assertSame(sleep, PLAN.choose(0, 0.9, true, true, false), "night");
		assertSame(sleep, PLAN.choose(0, 0.9, false, false, false), "stone by day");
		assertNull(PLAN.choose(0, 0.1, false, false, false), "not tired");
		assertSame(PLAN.feed().action(), PLAN.choose(0.8, 0, false, true, false), "hungry on grass");
		assertNull(PLAN.choose(0.8, 0, false, false, false), "hungry on stone");
		assertNotNull(PLAN.choose(0.8, 0.9, true, false, false), "tired on stone at night rests");
	}

	/** The lab's own scenes include the zebra, with its actions allowed and the bison's not. */
	@Test
	void labScenesKnowTheZebra() {
		Scene routine = Scene.defaults().stream().filter(s -> s.id().equals("zebra-routine")).findFirst()
				.orElseThrow();
		assertEquals(LabSpecies.PLAINS_ZEBRA, routine.mob());
		assertEquals(2, routine.setup().stream().filter(step -> step.verb().equals("expect")).count());
		assertEquals(LabSpecies.PLAINS_ZEBRA,
				Scene.defaults().stream().filter(s -> s.id().equals("zebra-wander")).findFirst().orElseThrow().mob());
	}
}
