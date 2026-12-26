package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundClimb;
import brutalvanilla.kit.GroundClimb.Now;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.EurasianLynxPlan;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.OcelotPlan;
import brutalvanilla.lab.gen.RedSquirrelPlan;
import brutalvanilla.lab.gen.TigerPlan;
import java.util.List;
import org.junit.jupiter.api.Test;

/** When a ground animal climbs, with the red squirrel's and the bear's generated plans. No world. */
class GroundClimbTest {
	private static final GroundClimb.Plan SQUIRREL = RedSquirrelPlan.PLAN.climb();
	private static final GroundClimb.Plan BEAR = BearPlan.PLAN.climb();
	private static final double NONE = Double.POSITIVE_INFINITY;

	@Test
	void theSquirrelClimbsStraightAfterItsFlight() {
		assertTrue(SQUIRREL.starts(new Now(true, NONE, 0, false, false, false, Phase.DAY)).afterFlee());
		assertNull(SQUIRREL.starts(new Now(false, NONE, 0, false, false, true, Phase.DAY)));
	}

	@Test
	void theSquirrelClimbsATrunkBesideItFromAThreat() {
		var start = SQUIRREL.starts(new Now(false, 12, 0, false, false, false, Phase.DAY));
		assertEquals(2, start.trunkWithin());
		assertTrue(start.urgent());
		assertNull(SQUIRREL.starts(new Now(false, 12.1, 0, false, false, false, Phase.DAY)));
	}

	@Test
	void tiredItClimbsOnlyWhenNothingElseIsWanted() {
		assertFalse(SQUIRREL.starts(new Now(false, NONE, 0.51, false, false, true, Phase.DAY)).urgent());
		assertNull(SQUIRREL.starts(new Now(false, NONE, 0.51, false, false, false, Phase.DAY)));
		assertNull(SQUIRREL.starts(new Now(false, NONE, 0.5, false, false, true, Phase.DAY)));
	}

	@Test
	void onlyTheYoungBearClimbsFromAThreat() {
		assertTrue(BEAR.starts(new Now(false, 16, 0, false, true, false, Phase.DAY)).urgent());
		assertNull(BEAR.starts(new Now(false, 16, 0, false, false, false, Phase.DAY)));
		assertEquals(16, BEAR.threatWithin(true));
		assertEquals(0, BEAR.threatWithin(false), "a grown one on its way down goes on");
	}

	@Test
	void theBearClimbsNowAndThenWhenIdle() {
		assertEquals(30, BEAR.minutes());
		assertEquals(30, BEAR.starts(new Now(false, NONE, 0, true, false, true, Phase.DAY)).minutes());
		assertNull(BEAR.starts(new Now(false, NONE, 0, true, false, false, Phase.DAY)));
		assertNull(BEAR.starts(new Now(false, NONE, 0, false, false, true, Phase.DAY)));
	}

	@Test
	void theOcelotGoesUpATreeToRestOnlyByDay() {
		var ocelot = OcelotPlan.PLAN.climb();
		assertFalse(ocelot.starts(new Now(false, NONE, 0.6, false, false, true, Phase.DAY)).urgent());
		assertNull(ocelot.starts(new Now(false, NONE, 0.6, false, false, true, Phase.NIGHT)));
		assertTrue(ocelot.starts(new Now(false, 10, 0, false, false, false, Phase.NIGHT)).urgent());
	}

	@Test
	void theLynxAndTheLionRestInATreeOnlyNowAndThen() {
		for (var plan : List.of(EurasianLynxPlan.PLAN.climb(), LionPlan.PLAN.climb())) {
			assertFalse(plan.starts(new Now(false, NONE, 0.7, true, false, true, Phase.DAY)).urgent());
			assertNull(plan.starts(new Now(false, NONE, 0.7, false, false, true, Phase.DAY)));
			assertNull(plan.starts(new Now(false, NONE, 0.7, true, false, true, Phase.NIGHT)));
		}
	}

	@Test
	void aGrownTigerClimbsOnlyAfterItsFlight() {
		var tiger = TigerPlan.PLAN.climb();
		assertTrue(tiger.starts(new Now(true, 8, 0, true, false, false, Phase.DAY)).afterFlee());
		assertNull(tiger.starts(new Now(false, 8, 0, false, false, false, Phase.DAY)));
		assertNull(tiger.starts(new Now(false, NONE, 0.7, true, false, true, Phase.DAY)));
		assertFalse(tiger.starts(new Now(false, NONE, 0, true, true, true, Phase.DAY)).urgent());
	}

	@Test
	void onlyTheHeavyCatsHaveALimit() {
		assertEquals(4, LionPlan.PLAN.climb().height());
		assertEquals(4, TigerPlan.PLAN.climb().height());
		assertEquals(BEAR.height(), EurasianLynxPlan.PLAN.climb().height());
	}
}
