package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.Response;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.lab.gen.AlpineIbexPlan;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.HorsePlan;
import brutalvanilla.lab.gen.ParrotPlan;
import brutalvanilla.lab.gen.ReticulatedGiraffePlan;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GroundPlanTest {
	private static final GroundPlan PLAN = BisonPlan.PLAN;

	@Test
	void unmetNeedsAndUnavailableFood() {
		assertNull(PLAN.choose(1, 0, false, false, false));
		assertNull(PLAN.choose(0, 1, false, true, false));
		assertSame(PLAN.rest().action(), PLAN.choose(0.5, 0.9, true, true, true));
		assertSame(PLAN.feed().action(), PLAN.choose(0.9, 0.7, false, true, true));
		assertSame(PLAN.pastime().action(), PLAN.choose(0, 0, false, true, true));
	}

	@Test
	void changingTheThresholdChangesTheChoice() {
		var feed = PLAN.feed();
		var later = new GroundPlan(PLAN.wander(), new GroundPlan.Feed(feed.action(), 0.9, feed.stepSpeed(),
				feed.source(), feed.diet()),
				PLAN.rest(), PLAN.pastime(), PLAN.threats(), PLAN.follow());
		assertSame(feed.action(), PLAN.choose(0.8, 0, false, true, false));
		assertNull(later.choose(0.8, 0, false, true, false));
	}

	/** Browse above 0.3, grass above 0.5, fruit above 0.5: as in the moose's plan, with a tie added. */
	private static final GroundPlan SEVERAL = new GroundPlan(PLAN.wander(),
			List.of(feed("browse", 0.3), feed("grass", 0.5), feed("fruit", 0.5)), PLAN.rest(), null, null, null);

	private static GroundPlan.Feed feed(String source, double hungerAbove) {
		return new GroundPlan.Feed(new GroundPlan.Action("eat_" + source, "graze", new GroundPlan.Duration(20, 20)),
				hungerAbove, 0, new GroundFood.Source(source, Set.of("ground")),
				new GroundFood(List.of(new GroundFood.Diet(source, null))));
	}

	/** The source it feeds on at this hunger where these are found; null when it does not feed. */
	private static String eats(double hunger, String... here) {
		var feed = SEVERAL.feedFor(hunger, f -> Set.of(here).contains(f.source().name()));
		return feed == null ? null : feed.source().name();
	}

	/** The owner's rule on #375: the highest passed threshold among the sources found here. */
	@Test
	void theHighestPassedThresholdFeeds() {
		assertNull(eats(0.3, "browse", "grass", "fruit"), "at a threshold, not above it");
		assertEquals("browse", eats(0.31, "browse", "grass", "fruit"));
		assertEquals("browse", eats(0.5, "browse", "grass", "fruit"), "at the higher threshold, not above it");
		assertEquals("grass", eats(0.51, "browse", "grass", "fruit"));
	}

	@Test
	void aMissingSourceLeavesTheNextFeed() {
		assertEquals("browse", eats(1, "browse"));
		assertNull(eats(0.4, "grass", "fruit"), "grass is here, but its threshold is not passed");
		assertNull(eats(1), "none found");
	}

	@Test
	void equalThresholdsFollowThePlansOrder() {
		assertEquals("grass", eats(1, "fruit", "grass"));
		assertEquals("fruit", eats(1, "fruit", "browse"));
	}

	/** Rest keeps its priority over whichever feed is chosen: at its time of day it comes before any hunger. */
	@Test
	void severalFeedsKeepTheRestPriority() {
		var grass = SEVERAL.feeds().get(1);
		assertSame(SEVERAL.rest().action(), SEVERAL.choose(0.9, 0.8, true, grass, true, false));
		assertSame(grass.action(), SEVERAL.choose(0.9, 0.5, true, grass, true, false), "not tired, so no rest is due");
		assertSame(grass.action(), SEVERAL.choose(0.9, 0.8, false, grass, true, false), "not at its time");
		assertSame(SEVERAL.rest().action(), SEVERAL.choose(0.9, 0.8, true, null, true, false));
	}

	@Test
	void aPlanNeedsAFeed() {
		assertThrows(IllegalArgumentException.class,
				() -> new GroundPlan(PLAN.wander(), List.of(), PLAN.rest(), null, null, null));
	}

	/** Tired where it may not rest, it feeds if it can, and else does nothing: rest is no eligible choice there. */
	@Test
	void restNeedsItsPlace() {
		var ibex = AlpineIbexPlan.PLAN;
		assertEquals(new GroundRestPlace("ledge", "cliff"), ibex.rest().at());
		assertSame(ibex.rest().action(), ibex.choose(0.5, 0.9, true, true, true, false));
		assertSame(ibex.feed().action(), ibex.choose(0.5, 0.9, true, true, false, false));
		assertNull(ibex.choose(0.5, 0.9, true, false, false, false));
		assertEquals(GroundRestPlace.ANYWHERE, PLAN.rest().at());
	}

	/** The parrot's plan says {@code any}: tired or at night. The bison's and every other one needs both (#385). */
	@Test
	void aRestMayStartTiredOrAtItsTime() {
		var parrot = ParrotPlan.PLAN;
		assertEquals(new GroundRestPlace("roost", "perch"), parrot.rest().at());
		assertSame(parrot.rest().action(), parrot.choose(0, 0, true, false, false), "at night, not tired");
		assertSame(parrot.rest().action(), parrot.choose(0, 0.7, false, false, false), "tired by day");
		assertNull(parrot.choose(0, 0.5, false, false, false), "neither");
		assertNull(PLAN.choose(0, 0, true, false, false), "the bison at night, not tired");
		assertNull(PLAN.choose(0, 0.9, false, false, false), "the bison tired by day");
	}

	/**
	 * While the plan's sleep time lasts, rest comes before hunger with food right there (the owner on #385); outside
	 * it, and for a rest with no time of day, the stronger drive wins.
	 */
	@Test
	void restComesBeforeHungerAtItsTime() {
		var parrot = ParrotPlan.PLAN;
		assertSame(parrot.rest().action(), parrot.choose(1, 0, true, true, false), "at night, rested and starving");
		assertSame(parrot.feed().action(), parrot.choose(1, 0.7, false, true, false), "tired by day, but hungrier");
		assertSame(parrot.rest().action(), parrot.choose(0.7, 0.7, false, true, false), "by day, as tired as hungry");
		var horse = HorsePlan.PLAN;
		assertEquals(GroundPlan.Time.ANY, horse.rest().time());
		assertSame(horse.feed().action(), horse.choose(1, 0.9, true, true, false), "no sleep time: hungrier than tired");
		assertSame(horse.rest().action(), horse.choose(0.9, 0.9, true, true, false), "no sleep time: a tie goes to rest");
	}

	/** The giraffe's own source and diet reach the game: browse feeds it, grass under its feet does not. */
	@Test
	void feedsOnItsPlansSource() {
		var feed = ReticulatedGiraffePlan.PLAN.feed();
		assertEquals("browse", feed.source().name());
		assertTrue(feed.diet().decide(feed.source(), "ground", List.of(new GroundFood.Observation("browse", "ground")))
				.eligible());
		assertFalse(feed.diet().decide(feed.source(), "ground", List.of(new GroundFood.Observation("grass", "ground")))
				.eligible());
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
