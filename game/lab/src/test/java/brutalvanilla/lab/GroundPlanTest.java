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
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.lab.gen.CapybaraPlan;
import brutalvanilla.lab.gen.CattlePlan;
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
		var feed = SEVERAL.feedFor(hunger, Phase.DAY, f -> Set.of(here).contains(f.source().name()));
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

	/** The reindeer's crater: winter only, and never while the season is unknown (#385). */
	@Test
	void aSeasonGatesAFeed() {
		var any = SEVERAL.feeds().getFirst();
		var winter = new GroundPlan.Feed(any.action(), 0.9, 0, any.source(), any.diet(), Gate.ANY, 0, 0,
				GroundSeason.of(List.of("winter")));
		var plan = new GroundPlan(SEVERAL.wander(), List.of(any, winter), SEVERAL.rest(), null, null, null);
		assertEquals(winter, plan.feedFor(1, Phase.DAY, Season.WINTER, f -> true));
		assertEquals(any, plan.feedFor(1, Phase.DAY, Season.SUMMER, f -> true));
		assertEquals(any, plan.feedFor(1, Phase.DAY, f -> true), "unknown");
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
		assertSame(SEVERAL.rest().action(), SEVERAL.choose(0.9, 0.8, Phase.NIGHT, grass, true, false));
		assertSame(grass.action(), SEVERAL.choose(0.9, 0.5, Phase.NIGHT, grass, true, false), "not tired, so no rest is due");
		assertSame(grass.action(), SEVERAL.choose(0.9, 0.8, Phase.DAY, grass, true, false), "not at its time");
		assertSame(SEVERAL.rest().action(), SEVERAL.choose(0.9, 0.8, Phase.NIGHT, null, true, false));
	}

	/** The lion's: tired above 0.6 at any time, or above 0.3 by day. */
	@Test
	void aLowerThresholdAppliesAtItsTime() {
		var rest = PLAN.rest();
		var plan = new GroundPlan(PLAN.wander(), PLAN.feeds(), new GroundPlan.Rest(rest.action(), 0.6,
				GroundPlan.Time.DAY, true, 0.3, rest.hurry(), rest.wakeAbove(), rest.at()), null, null, null, null);
		var sleep = rest.action();
		assertSame(sleep, plan.choose(0, 0.4, Phase.DAY, null, true, false));
		assertNull(plan.choose(0, 0.3, Phase.DAY, null, true, false), "at the threshold, not above it");
		assertNull(plan.choose(0, 0.4, Phase.NIGHT, null, true, false), "not tired enough for any time");
		assertSame(sleep, plan.choose(0, 0.7, Phase.NIGHT, null, true, false));
	}

	@Test
	void aPlanNeedsAFeed() {
		var error = assertThrows(IllegalArgumentException.class,
				() -> new GroundPlan(PLAN.wander(), List.of(), PLAN.rest(), null, null, null));
		assertEquals("a ground plan needs a feed, a carrion feed, a strike feed or a hunt", error.getMessage());
	}

	/** A scavenger such as the spotted hyena may have carrion as its only feed (#450). */
	@Test
	void carrionMayBeItsOnlyFeed() {
		var plan = new GroundPlan(PLAN.wander(), List.of(), PLAN.rest(), null, null, null, null, scavenge(0.3));
		assertEquals(List.of(), plan.feeds());
		assertNull(plan.feedFor(0.9, Phase.DAY, f -> true));
		assertSame(plan.carrion().action(), plan.choose(0.4, 0, Phase.DAY, null, true, true, false), "a carcass");
		assertNull(plan.choose(0.9, 0, Phase.DAY, false, true, false), "no carcass in reach");
		assertSame(plan.rest().action(), plan.choose(0.4, 0.9, Phase.NIGHT, null, true, true, false), "its sleep time");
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

	/**
	 * The hippo's times of day (#447) on the bison's routines: it grazes and wanders ashore only at night and sleeps
	 * only by day, so at dawn and dusk it does neither. Each gate holds only for the start of its behaviour.
	 */
	private static final GroundPlan HIPPO = new GroundPlan(
			new GroundPlan.Wander("wander", "walk", 0.5F, 16, Gate.is(Phase.NIGHT)),
			gated(PLAN.feed(), Gate.is(Phase.NIGHT)),
			new GroundPlan.Rest(PLAN.rest().action(), 0.6, Gate.is(Phase.DAY), false, 1.0, GroundRestPlace.ANYWHERE),
			null, null, null);
	/** The frog's {@code not time_is = "day"}: dusk, night and dawn. */
	private static final GroundPlan FROG = new GroundPlan(
			new GroundPlan.Wander("wander", "walk", 0.8F, 16, Gate.is(Phase.DAY).not()),
			gated(PLAN.feed(), Gate.is(Phase.DAY).not()), HIPPO.rest(), null, null, null);

	private static GroundPlan.Feed gated(GroundPlan.Feed feed, Gate when) {
		return new GroundPlan.Feed(feed.action(), 0.3, feed.stepSpeed(), feed.source(), feed.diet(), when);
	}

	@Test
	void aFeedStartsOnlyAtItsTimeOfDay() {
		for (Phase now : Phase.values()) {
			boolean night = now == Phase.NIGHT;
			assertEquals(night ? HIPPO.feed() : null, HIPPO.feedFor(0.8, now, f -> true), "hippo at " + now);
			assertEquals(night ? HIPPO.feed().action() : null, HIPPO.choose(0.8, 0, now, true, true, false),
					"hippo at " + now);
			boolean day = now == Phase.DAY;
			assertEquals(day ? null : FROG.feed().action(), FROG.choose(0.8, 0, now, true, true, false), "frog at " + now);
		}
	}

	@Test
	void aWanderStartsOnlyAtItsTimeOfDay() {
		for (Phase now : Phase.values()) {
			assertEquals(now == Phase.NIGHT, HIPPO.wanders(now), "hippo at " + now);
			assertEquals(now != Phase.DAY, FROG.wanders(now), "frog at " + now);
		}
		assertTrue(PLAN.wanders(Phase.DAWN), "a wander without a time of day goes at any time");
	}

	/** By day the hippo sleeps before it would eat; at dusk and dawn, tired and hungry, it does neither. */
	@Test
	void aDaySleeperRestsOnlyByDay() {
		assertSame(HIPPO.rest().action(), HIPPO.choose(0, 0.9, Phase.DAY, true, true, false));
		assertNull(HIPPO.choose(0.8, 0.9, Phase.DUSK, true, true, false));
		assertNull(HIPPO.choose(0.8, 0.9, Phase.DAWN, true, true, false));
		assertSame(HIPPO.feed().action(), HIPPO.choose(0.8, 0.9, Phase.NIGHT, true, true, false));
	}

	/** Gates of several phases: the frog's day sleep is not its feed's time, so the two never compete. */
	@Test
	void restAndFeedTimesSplitTheDay() {
		for (Phase now : Phase.values()) {
			var choice = FROG.choose(0.8, 0.9, now, true, true, false);
			assertSame(now == Phase.DAY ? FROG.rest().action() : FROG.feed().action(), choice, "frog at " + now);
		}
	}

	/** A plan compiled before gates keeps its day or night: night is from 13000, no longer whenever it is dark. */
	@Test
	void compiledRestTimesAreGates() {
		assertEquals(Gate.is(Phase.NIGHT), GroundPlan.Time.NIGHT);
		assertEquals(Gate.is(Phase.DAY), GroundPlan.Time.DAY);
		assertEquals(Gate.ANY, GroundPlan.Time.ANY);
		assertNull(PLAN.choose(0, 0.9, Phase.DUSK, true, true, false), "the bison tired at dusk");
		assertSame(PLAN.rest().action(), PLAN.choose(0, 0.9, Phase.NIGHT, true, true, false));
		assertNull(PLAN.choose(0, 0.9, Phase.DAWN, true, true, false), "the bison tired at dawn");
		assertSame(HorsePlan.PLAN.rest().action(), HorsePlan.PLAN.choose(0, 0.9, Phase.DUSK, true, true, false));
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

	/** A hit keeps it from rest for its alert's own threat_gone, within the alert's distance (the owner on #385). */
	@Test
	void recoveryAfterAHitIsItsAlerts() {
		var alert = PLAN.threats().alert();
		assertEquals(new GroundPlan.Recovery(alert.within(), alert.goneTicks()), PLAN.recovery());
		assertFalse(PLAN.recovery().over(alert.goneTicks() - 1));
		assertTrue(PLAN.recovery().over(alert.goneTicks()));
		// Its threat responses deferred, the capybara still keeps from rest by its alert: within 20, gone 10 s (#477).
		assertNull(CapybaraPlan.PLAN.threats());
		assertEquals(new GroundPlan.Recovery(20, 200), CapybaraPlan.PLAN.recovery());
	}

	private static GroundPlan.Carrion scavenge(double hungerAbove) {
		return new GroundPlan.Carrion(new GroundPlan.Action("scavenge", "graze", new GroundPlan.Duration(20, 20)),
				new PredatorFeed.CarrionFeed("scavenge", hungerAbove, 16.0, Set.of("ground")), 2);
	}

	/** Its carrion feed counts as one more feed after its others, and only when a carcass is in its reach (#450). */
	@Test
	void carrionIsOneMoreFeedWhenACarcassIsInReach() {
		var plan = new GroundPlan(PLAN.wander(), List.of(feed("grass", 0.5)), PLAN.rest(), null, null, null, null,
				scavenge(0.3));
		var carrion = plan.carrion().action();
		var grass = plan.feed();
		assertSame(carrion, plan.choose(0.4, 0, Phase.DAY, null, true, true, false), "only the carcass");
		assertNull(plan.choose(0.4, 0, Phase.DAY, null, false, true, false), "no carcass in reach");
		assertSame(grass.action(), plan.choose(0.8, 0, Phase.DAY, grass, true, true, false), "grass's 0.5 above 0.3");
		var hungrier = new GroundPlan(PLAN.wander(), List.of(feed("grass", 0.5)), PLAN.rest(), null, null, null, null,
				scavenge(0.6));
		assertSame(hungrier.carrion().action(), hungrier.choose(0.8, 0, Phase.DAY, grass, true, true, false),
				"carrion's 0.6 above grass's 0.5");
		var tie = new GroundPlan(PLAN.wander(), List.of(feed("grass", 0.5)), PLAN.rest(), null, null, null, null,
				scavenge(0.5));
		assertSame(grass.action(), tie.choose(0.8, 0, Phase.DAY, grass, true, true, false), "a tie: plan order");
		assertSame(plan.rest().action(), plan.choose(0.4, 0.9, Phase.NIGHT, null, true, true, false),
				"its sleep time comes before carrion");
	}

	/** A plan without a carrion feed, such as one that takes only live prey, never chooses a carcass (#450). */
	@Test
	void aPlanWithoutACarrionFeedNeverChoosesCarrion() {
		assertNull(PLAN.carrion());
		assertNull(SEVERAL.choose(0.9, 0, Phase.DAY, null, true, true, false));
	}

	@Test
	void aCarrionFeedsActionIsItsBehaviour() {
		var action = new GroundPlan.Action("eat", "graze", new GroundPlan.Duration(20, 20));
		var feed = new PredatorFeed.CarrionFeed("scavenge", 0.3, null, Set.of("ground"));
		var error = assertThrows(IllegalArgumentException.class, () -> new GroundPlan.Carrion(action, feed, 2));
		assertEquals("carrion action eat is not its feed scavenge", error.getMessage());
		assertEquals(PredatorFeed.AT_FOOD, new GroundPlan.Carrion(new GroundPlan.Action("scavenge", "graze",
				new GroundPlan.Duration(20, 20)), feed, 2).reach(), "without carcass_within, only where it stands");
	}

	@Test
	void severalPastimesKeepPlanOrderAndThePlainOneIsTheFirst() {
		var first = new GroundPlan.Pastime(new GroundPlan.Action("sit", "sit", new GroundPlan.Duration(20, 20)), 0,
				new brutalvanilla.kit.GroundPastimes.Idle(), GroundRestPlace.ANYWHERE);
		var second = new GroundPlan.Pastime(new GroundPlan.Action("groom", "groom", new GroundPlan.Duration(20, 20)), 3);
		var plan = new GroundPlan(PLAN.wander(), PLAN.feeds(), PLAN.rest(), null, null, null)
				.withPastimes(List.of(first, second));
		assertEquals(List.of(first, second), plan.pastimes());
		assertSame(first, plan.pastime());
		assertSame(second.action(), plan.choose(0, 0, Phase.DAY, null, false, true, second));
		assertEquals(List.of(PLAN.pastime()), PLAN.pastimes());
		assertTrue(CattlePlan.PLAN.pastimes().isEmpty());
	}
}
