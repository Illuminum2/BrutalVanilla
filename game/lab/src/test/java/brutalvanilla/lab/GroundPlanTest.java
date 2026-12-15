package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.BisonPlan;
import org.junit.jupiter.api.Test;

class GroundPlanTest {
	private static final GroundPlan PLAN = BisonPlan.PLAN;

	@Test
	void unmetNeedsAndUnavailableFood() {
		assertNull(PLAN.choose(1, 0, false, false, false));
		assertNull(PLAN.choose(0, 1, false, true, false));
		assertSame(PLAN.rest().action(), PLAN.choose(0.5, 0.9, true, true, true));
		assertSame(PLAN.feed().action(), PLAN.choose(0.9, 0.7, true, true, true));
		assertSame(PLAN.pastime().action(), PLAN.choose(0, 0, false, true, true));
	}

	@Test
	void changingTheThresholdChangesTheChoice() {
		var feed = PLAN.feed();
		var later = new GroundPlan(PLAN.wander(), new GroundPlan.Feed(feed.action(), 0.9, feed.stepSpeed()),
				PLAN.rest(), PLAN.pastime());
		assertSame(feed.action(), PLAN.choose(0.8, 0, false, true, false));
		assertNull(later.choose(0.8, 0, false, true, false));
	}
}
