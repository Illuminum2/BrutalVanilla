package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.StrikeFeed;
import brutalvanilla.kit.StrikeFeed.Cue;
import brutalvanilla.kit.StrikeFeed.Phase;
import brutalvanilla.kit.StrikeFeed.Spot;
import brutalvanilla.kit.StrikeFeed.Step;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Waiting at a fishing spot and striking (#450), with the plans {@code tools/strike_plan.py} compiles. */
class StrikeFeedTest {
	static final StrikeFeed.Plan HERON = new StrikeFeed.Plan("feed", 0.3, "shallows",
			new GroundFood.Source("water_catch", Set.of("shallows")), "walk", 0.52F, 2,
			new GroundPlan.Duration(3, 3), "strike", null, "eat_ground");
	static final StrikeFeed.Plan PIKE = new StrikeFeed.Plan("fish", 0.3, null,
			new GroundFood.Source("water_catch", Set.of("water")), "swim", 3.4F, 2,
			new GroundPlan.Duration(3, 3), "lurk", "attack", null);

	@Test
	void aSeasonIsKeptWithEveryOtherNumber() {
		var autumn = GroundSeason.of(List.of("autumn"));
		var gated = HERON.during(autumn);
		assertSame(autumn, gated.season());
		assertSame(GroundSeason.ANY, HERON.season());
		assertEquals(HERON, gated.during(GroundSeason.ANY));
	}

	@Test
	void itWaitsOnlyStandingInItsWaitZone() {
		var walking = new StrikeFeed(PIKE.in("water"), new Random(1));
		assertSame(Phase.GOING, walking.tick(0, 64, 0, "ground", 1, 0, List.of(spot(2, 1, "water"))).phase());
		assertSame(Phase.WAITING, walking.tick(1, 64, 0, "water", 1, 0, List.of(spot(2, 1, "water"))).phase());
	}

	static Spot spot(int id, double x, String zone) {
		return new Spot(id, "water_catch", x, 64, 0, zone);
	}

	static Step tick(StrikeFeed feed, double x, double hunger, int actionTicks, Spot... spots) {
		return feed.tick(x, 64, 0, "shallows", hunger, actionTicks, List.of(spots));
	}

	/** Ticks from the arrival until the strike is cued. */
	static Step waitOut(StrikeFeed feed, Spot spot) {
		for (int i = 0; i < 2; i++) {
			Step step = tick(feed, 0, 0.8, 20, spot);
			assertEquals(Phase.WAITING, step.phase());
			assertEquals(Cue.NONE, step.cue());
		}
		return tick(feed, 0, 0.8, 20, spot);
	}

	@Test
	void theHeronWalksWaitsReleasesEatsAndIsFed() {
		var feed = new StrikeFeed(HERON, new Random(1));
		var near = spot(1, 6, "shallows");
		Step step = tick(feed, 0, 0.8, 0, spot(2, 9, "shallows"), near);
		assertEquals(Phase.GOING, step.phase());
		assertSame(near, step.target());
		assertEquals(Phase.GOING, tick(feed, 3.9, 0.8, 0, near).phase());
		step = tick(feed, 4, 0.8, 0, near);
		assertEquals(Phase.WAITING, step.phase());
		assertEquals(Cue.START, step.cue());
		assertEquals("strike", step.clip());

		near = spot(1, 1, "shallows");
		step = waitOut(feed, near);
		assertEquals(Phase.STRIKING, step.phase());
		assertEquals(Cue.RELEASE, step.cue());
		assertEquals("strike", step.clip());
		// The fish is caught: the spot no longer matters.
		assertEquals(Phase.STRIKING, tick(feed, 0, 0.8, 5).phase());

		step = tick(feed, 0, 0.8, 0);
		assertEquals(Phase.FINISHING, step.phase());
		assertEquals(Cue.PLAY, step.cue());
		assertEquals("eat_ground", step.clip());
		assertEquals(0.8, step.hunger());
		assertEquals(0.8, tick(feed, 0, 0.8, 100).hunger());
		assertEquals(0.4, tick(feed, 0, 0.8, 50).hunger(), 1e-9);
		step = tick(feed, 0, 0.4, 0);
		assertEquals(Phase.IDLE, step.phase());
		assertEquals("feed", step.behaviour());
		assertEquals(0, step.hunger());
	}

	@Test
	void thePikePlaysItsAttackFromTheLurkAndSwallowsTheCatch() {
		var feed = new StrikeFeed(PIKE, new Random(1));
		var near = spot(1, 1, "water");
		Step step = tick(feed, 0, 0.8, 0, near);
		assertEquals(Cue.START, step.cue());
		assertEquals("lurk", step.clip());
		step = waitOut(feed, near);
		assertEquals(Cue.PLAY, step.cue());
		assertEquals("attack", step.clip());
		assertEquals(0.8, tick(feed, 0, 0.8, 10, near).hunger());
		step = tick(feed, 0, 0.8, 0, near);
		assertEquals(Phase.IDLE, step.phase());
		assertEquals(0, step.hunger());
		assertEquals("swallowed the catch", step.reason());
	}

	@Test
	void itStartsOnlyHungryFromItsZoneAtASpotOfItsSource() {
		var near = spot(1, 1, "shallows");
		var feed = new StrikeFeed(HERON, new Random(1));
		assertEquals("not hungry enough to fish", tick(feed, 0, 0.3, 0, near).reason());
		assertEquals("fishes only from shallows, not from ground",
				feed.tick(0, 64, 0, "ground", 0.8, 0, List.of(near)).reason());
		Step step = tick(feed, 0, 0.8, 0, spot(2, 1, "water"), new Spot(3, "insects", 1, 64, 0, "shallows"));
		assertEquals(Phase.IDLE, step.phase());
		assertEquals("no water_catch spot sensed", step.reason());
		assertNull(step.target());
	}

	@Test
	void aSpotLostOnTheWayOrAtTheWaitEndsTheFeed() {
		var feed = new StrikeFeed(HERON, new Random(1));
		tick(feed, 0, 0.8, 0, spot(1, 6, "shallows"));
		Step step = tick(feed, 1, 0.8, 0, spot(2, 8, "shallows"));
		assertEquals("spot gone", step.reason());
		assertEquals(Cue.NONE, step.cue());
		assertEquals(0.8, step.hunger());

		tick(feed, 0, 0.8, 0, spot(1, 1, "shallows"));
		step = tick(feed, 0, 0.8, 20);
		assertEquals(Phase.IDLE, step.phase());
		assertEquals(Cue.HURRY, step.cue());
		assertEquals("strike", step.clip());
	}

	@Test
	void pushedOffItsSpotItGoesBackAndWaitsAfresh() {
		var feed = new StrikeFeed(PIKE, new Random(1));
		var near = spot(1, 1, "water");
		tick(feed, 0, 0.8, 0, near);
		tick(feed, 0, 0.8, 20, near);
		Step step = tick(feed, -5, 0.8, 20, near);
		assertEquals(Phase.GOING, step.phase());
		assertEquals(Cue.HURRY, step.cue());
		assertEquals(Cue.START, tick(feed, 0, 0.8, 0, near).cue());
		assertEquals(Phase.STRIKING, waitOut(feed, near).phase());
	}

	@Test
	void withoutAnApproachOnlyASpotInReachCounts() {
		var still = new StrikeFeed.Plan("feed", 0.3, null, HERON.source(), null, 0, 2, HERON.hold(), "strike", null,
				null);
		var feed = new StrikeFeed(still, new Random(1));
		assertEquals("no spot in reach and no approach", tick(feed, 0, 0.8, 0, spot(1, 3, "shallows")).reason());
		assertEquals(Phase.WAITING, tick(feed, 0, 0.8, 0, spot(1, 2, "shallows")).phase());
	}
}
