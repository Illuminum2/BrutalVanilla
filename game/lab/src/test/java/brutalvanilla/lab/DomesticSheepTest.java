package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.DomesticSheepPlan;
import brutalvanilla.lab.gen.DomesticSheepPlay;
import org.junit.jupiter.api.Test;

/** The domestic sheep's compiled plan, its gait selection and the lab scenes it can be replayed in. */
class DomesticSheepTest {
	private static final GroundPlan PLAN = DomesticSheepPlan.PLAN;

	/** The sheep's plan: grass feed, wander at 0.7 and night rest, from the shared templates and its overrides. */
	@Test
	void planComesFromTheBehaviourFile() {
		assertEquals("wander", PLAN.wander().name());
		assertEquals("walk", PLAN.wander().gait());
		assertEquals(0.7F, PLAN.wander().speed(), 1e-6F);
		assertEquals("graze", PLAN.feed().action().clip());
		assertEquals(0.3, PLAN.feed().hungerAbove(), 1e-9);
		assertEquals(0.7F, PLAN.feed().stepSpeed(), 1e-6F);
		assertTrue(DomesticSheepPlay.RIG.clip("graze").with().contains("walk"), "graze allows walking");
		assertEquals("sleep", PLAN.rest().action().clip());
		assertEquals(0.6, PLAN.rest().tiredAbove(), 1e-9);
		assertTrue(PLAN.rest().hurry(), "wakes in a hurry");
		assertEquals(0.4, PLAN.rest().wakeAbove(), 1e-9);
		assertNull(PLAN.pastime());
		assertNull(PLAN.threats());
	}

	/** The animation player selects the walk at the plan's 0.7 blocks a second. */
	@Test
	void walkingSpeedSelectsTheWalk() {
		assertEquals("walk", DomesticSheepPlay.RIG.gaitFor(PLAN.wander().speed()).name());
	}

	/** Fed on grass the sheep grazes; rested but by day it does not sleep (the plan's night restriction). */
	@Test
	void restOnlyStartsAtNight() {
		assertNull(PLAN.choose(0, 0.9, false, true, false), "day");
		GroundPlan.Action asleep = PLAN.choose(0, 0.9, true, true, false);
		assertNotNull(asleep, "night");
		assertSame(PLAN.rest().action(), asleep);
		assertNull(PLAN.choose(0, 0.9, false, false, false), "stone by day");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, true, false, false), "stone by night");
	}

	/** The lab's own scenes include the sheep, with its actions allowed and the bison's not. */
	@Test
	void labScenesKnowTheSheep() {
		Scene routine = Scene.defaults().stream().filter(s -> s.id().equals("sheep-routine")).findFirst().orElseThrow();
		assertEquals(LabSpecies.DOMESTIC_SHEEP, routine.mob());
		assertEquals(3, routine.setup().stream().filter(step -> step.verb().equals("expect")).count());
		assertEquals(LabSpecies.BISON, Scene.defaults().getFirst().mob(), "scenes without a mob stay bison");
	}
}
