package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan.Follow;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.CattlePlay;
import brutalvanilla.lab.gen.WoollyRhinocerosPlan;
import org.junit.jupiter.api.Test;

/** Herd regrouping (#327): the cattle's compiled follow_herd and its boundaries, without a world. */
class CattleHerdPlanTest {
	private static final Follow FOLLOW = CattlePlan.PLAN.follow();

	/** From the plan and its archetype: walk, trot to hurry, start beyond 12, stop within 12, sight fair (24). */
	@Test
	void followComesFromThePlan() {
		assertNotNull(FOLLOW);
		assertEquals("follow_herd", FOLLOW.name());
		assertEquals("walk", FOLLOW.gait());
		assertEquals("trot", FOLLOW.hurry());
		assertEquals(12, FOLLOW.beyond());
		assertEquals(12, FOLLOW.keepWithin());
		assertEquals(24, FOLLOW.sight());
		assertEquals("walk", CattlePlay.RIG.gaitFor(FOLLOW.speed()).name(), "follows at its walk");
	}

	@Test
	void leftBehindOnlyBeyondTheBoundaryAndWithinSight() {
		assertFalse(FOLLOW.leftBehind(12), "at the boundary");
		assertTrue(FOLLOW.leftBehind(12.1), "just beyond");
		assertTrue(FOLLOW.leftBehind(24), "at the edge of sight");
		assertFalse(FOLLOW.leftBehind(24.1), "out of sight: alone");
		assertFalse(FOLLOW.leftBehind(Double.POSITIVE_INFINITY), "no member at all");
	}

	@Test
	void regroupedWithinKeepWithinOrWhenOutOfSight() {
		assertFalse(FOLLOW.regrouped(12.1), "still too far");
		assertTrue(FOLLOW.regrouped(12), "back within");
		assertTrue(FOLLOW.regrouped(Double.POSITIVE_INFINITY), "lost sight: it stops");
	}

	/** A plan that lives alone does not compile its archetype's follow_herd. */
	@Test
	void aSolitaryPlanHasNoFollow() {
		assertNull(WoollyRhinocerosPlan.PLAN.follow());
	}
}
