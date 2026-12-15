package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.RedDeerPlan;
import brutalvanilla.lab.gen.RedDeerPlay;
import org.junit.jupiter.api.Test;

/** The red deer's compiled plan, its gait selection and the lab scenes it can be replayed in. */
class RedDeerTest {
	private static final GroundPlan PLAN = RedDeerPlan.PLAN;

	/** The deer's plan: grass feed with stepping, 1.1 wander and daytime rest. */
	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("wander", PLAN.wander().name());
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(1.1F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.3, PLAN.feed().hungerAbove(), 1e-9);
		assertEquals(1.1F, PLAN.feed().stepSpeed(), 1e-6F);
		assertTrue(RedDeerPlay.RIG.clip("graze").with().contains("walk"), "graze allows walking");
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(0.6, PLAN.rest().tiredAbove(), 1e-9);
		assertEquals(GroundPlan.Time.DAY, PLAN.rest().time());
		assertTrue(PLAN.rest().hurry(), "wakes in a hurry");
		assertEquals(0.4, PLAN.rest().wakeAbove(), 1e-9);
		assertNull(PLAN.pastime());
		assertNull(PLAN.threats());
	}

	/** The animation player selects the walk at the plan's 1.1 blocks a second. */
	@Test
	void walkingSpeedSelectsTheWalk() {
		assertEquals("walk", RedDeerPlay.RIG.gaitFor(PLAN.wander().speed()).name());
	}

	/** Tired, it rests by day only; graze needs grass. */
	@Test
	void restsOnlyByDayAndGrazesOnlyOnGrass() {
		GroundPlan.Action sleep = PLAN.rest().action();
		assertSame(sleep, PLAN.choose(0, 0.9, false, true, false), "day");
		assertNull(PLAN.choose(0, 0.9, true, true, false), "night");
		assertSame(sleep, PLAN.choose(0, 0.9, false, false, false), "stone by day");
		assertNull(PLAN.choose(0, 0.9, true, false, false), "stone by night");
		assertNull(PLAN.choose(0, 0.1, false, true, false), "not tired");
		assertSame(PLAN.feed().action(), PLAN.choose(0.8, 0, false, true, false), "hungry on grass");
		assertNull(PLAN.choose(0.8, 0, false, false, false), "hungry on stone");
	}

	/** The lab's own scenes include the deer, and a tired-by-day setting lets a day sleeper be shown. */
	@Test
	void labScenesKnowTheDeer() {
		Scene routine = Scene.defaults().stream().filter(s -> s.id().equals("deer-routine")).findFirst()
				.orElseThrow();
		assertEquals(LabSpecies.RED_DEER, routine.mob());
		assertTrue(routine.setup().contains(new Step("auto", "tired")), "tired day input");
		assertEquals(2, routine.setup().stream().filter(step -> step.verb().equals("expect")).count());
		assertEquals(LabSpecies.RED_DEER,
				Scene.defaults().stream().filter(s -> s.id().equals("deer-wander")).findFirst().orElseThrow().mob());
	}
}
