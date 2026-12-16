package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.Response;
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
				PLAN.rest(), PLAN.pastime(), PLAN.threats(), PLAN.follow());
		assertSame(feed.action(), PLAN.choose(0.8, 0, false, true, false));
		assertNull(later.choose(0.8, 0, false, true, false));
	}

	/** The bison's plan: alert within 16, warn within 10, charge 1 s after a warning or 5 s after a hit, up to 16. */
	@Test
	void threatResponsesByDistanceWarningAndHit() {
		double none = Double.POSITIVE_INFINITY;
		int never = Integer.MAX_VALUE / 2;
		assertNull(PLAN.respond(none, never, never, false, false, 0, false));
		assertNull(PLAN.respond(17, 0, never, false, false, 0, false));
		assertEquals(Response.ALERT, PLAN.respond(15, 0, never, false, false, 0, false));
		assertEquals(Response.ALERT, PLAN.respond(none, never, never, true, false, 0, false), "a neighbour's alarm");
		assertEquals(Response.WARN, PLAN.respond(9, 0, never, false, false, 0, true));
		assertEquals(Response.ALERT, PLAN.respond(9, 0, never, false, true, 19, true), "warned, not yet stayed");
		assertEquals(Response.DEFEND, PLAN.respond(9, 0, never, false, true, 20, true), "stayed 1 s");
		assertEquals(Response.DEFEND, PLAN.respond(15, 0, 99, false, false, 0, true), "hit 5 s ago");
		assertEquals(Response.ALERT, PLAN.respond(17, 0, 0, false, false, 0, true), "hit, but beyond 16");
		assertEquals(Response.ALERT, PLAN.respond(none, 199, never, false, false, 0, true), "watching the last place");
		assertNull(PLAN.respond(none, 200, never, false, false, 0, true), "gone 10 s");
	}
}
