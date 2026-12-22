package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundClimb;
import brutalvanilla.kit.GroundClimb.Now;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.RedSquirrelPlan;
import org.junit.jupiter.api.Test;

/** When a ground animal climbs, with the red squirrel's and the bear's generated plans. No world. */
class GroundClimbTest {
	private static final GroundClimb.Plan SQUIRREL = RedSquirrelPlan.PLAN.climb();
	private static final GroundClimb.Plan BEAR = BearPlan.PLAN.climb();
	private static final double NONE = Double.POSITIVE_INFINITY;

	@Test
	void theSquirrelClimbsStraightAfterItsFlight() {
		assertTrue(SQUIRREL.starts(new Now(true, NONE, 0, false, false, false)).afterFlee());
		assertNull(SQUIRREL.starts(new Now(false, NONE, 0, false, false, true)));
	}

	@Test
	void theSquirrelClimbsATrunkBesideItFromAThreat() {
		var start = SQUIRREL.starts(new Now(false, 12, 0, false, false, false));
		assertEquals(2, start.trunkWithin());
		assertTrue(start.urgent());
		assertNull(SQUIRREL.starts(new Now(false, 12.1, 0, false, false, false)));
	}

	@Test
	void tiredItClimbsOnlyWhenNothingElseIsWanted() {
		assertFalse(SQUIRREL.starts(new Now(false, NONE, 0.51, false, false, true)).urgent());
		assertNull(SQUIRREL.starts(new Now(false, NONE, 0.51, false, false, false)));
		assertNull(SQUIRREL.starts(new Now(false, NONE, 0.5, false, false, true)));
	}

	@Test
	void onlyTheYoungBearClimbsFromAThreat() {
		assertTrue(BEAR.starts(new Now(false, 16, 0, false, true, false)).urgent());
		assertNull(BEAR.starts(new Now(false, 16, 0, false, false, false)));
		assertEquals(16, BEAR.threatWithin(true));
		assertEquals(0, BEAR.threatWithin(false), "a grown one on its way down goes on");
	}

	@Test
	void theBearClimbsNowAndThenWhenIdle() {
		assertEquals(30, BEAR.minutes());
		assertEquals(30, BEAR.starts(new Now(false, NONE, 0, true, false, true)).minutes());
		assertNull(BEAR.starts(new Now(false, NONE, 0, true, false, false)));
		assertNull(BEAR.starts(new Now(false, NONE, 0, false, false, true)));
	}
}
