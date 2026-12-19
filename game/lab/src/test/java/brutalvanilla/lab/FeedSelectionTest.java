package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundFood.Observation;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundPlan.Feed;
import brutalvanilla.lab.gen.BisonPlan;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The feed selection rule of #375 (owner, 2026-12-17): among plain feeds whose {@code hunger_above} is passed and whose
 * source is eligible here, the highest passed threshold wins, first in plan order on ties; none qualifies, no feed;
 * rest keeps its priority. Inputs are the moose's ({@code mobs/moose/behaviour.toml}), which does not compile yet.
 *
 * <p>shortcut: {@code GroundPlan} still takes one feed, so each moose feed is checked on its own here; the
 * highest-threshold and tie cases follow once A posts the selector for {@code List<Feed>} (#385 row F).
 */
class FeedSelectionTest {
	/** The moose's {@code [[diet]]}: browse and grass anywhere they grow, water plants only in the shallows. */
	private static final GroundFood DIET = new GroundFood(List.of(new GroundFood.Diet("browse", null),
			new GroundFood.Diet("grass", null), new GroundFood.Diet("water_plants", Set.of("shallows"))));
	private static final GroundFood.Source BROWSE = new GroundFood.Source("browse", Set.of("ground", "tree"));
	private static final GroundFood.Source GRASS = new GroundFood.Source("grass", Set.of("ground"));
	private static final GroundFood.Source WATER_PLANTS = new GroundFood.Source("water_plants",
			Set.of("shallows", "water"));
	private static final Duration HOLD = new Duration(80, 400);
	/** {@code graze}: browse above 0.3 (the template's default). stepSpeed is no selection input. */
	private static final Feed GRAZE = new Feed(new Action("graze", "browse", HOLD), 0.3, 0, BROWSE, DIET);
	/** {@code graze_low}: grass above 0.5, on its front knees. */
	private static final Feed GRAZE_LOW = new Feed(new Action("graze_low", "graze", HOLD), 0.5, 0, GRASS, DIET);

	/** A plan around one feed; the rest is a night rest above 0.6 (the bison's, as the moose's sleep compiles alike). */
	private static GroundPlan with(Feed feed) {
		var p = BisonPlan.PLAN;
		return new GroundPlan(p.wander(), feed, p.rest(), null, null, null);
	}

	private static boolean here(Feed feed, String zone, Observation... seen) {
		return feed.diet().decide(feed.source(), zone, List.of(seen)).eligible();
	}

	@Test
	void thresholdsAreStrict() {
		var browse = with(GRAZE);
		assertNull(browse.choose(0.3, 0, false, true, false), "hunger 0.3 is not above 0.3");
		assertSame(GRAZE.action(), browse.choose(Math.nextUp(0.3), 0, false, true, false));
		var grass = with(GRAZE_LOW);
		assertNull(grass.choose(0.5, 0, false, true, false), "hunger 0.5 is not above 0.5");
		assertSame(GRAZE_LOW.action(), grass.choose(Math.nextUp(0.5), 0, false, true, false));
		assertNull(grass.choose(0.4, 0, false, true, false), "passes browse's 0.3, not grass's 0.5");
	}

	/** A source counts only where it is seen in a zone its diet allows, and nothing stands in for a missing one. */
	@Test
	void unavailableSourcesAreNotEligible() {
		var browse = new Observation("browse", "ground");
		var grass = new Observation("grass", "ground");
		assertEquals(true, here(GRAZE, "ground", browse));
		assertEquals(true, here(GRAZE, "tree", new Observation("browse", "tree")));
		assertEquals(false, here(GRAZE, "ground", grass), "grass is not browse");
		assertEquals(false, here(GRAZE_LOW, "ground", browse), "browse is not grass");
		assertEquals(false, here(GRAZE_LOW, "tree", new Observation("grass", "tree")), "grass grows on the ground only");
		assertEquals(false, here(GRAZE, "ground", new Observation("browse", "tree")), "seen in another zone");
		var wade = new Feed(new Action("wade_feed", "browse", HOLD), 0.3, 0, WATER_PLANTS, DIET);
		assertEquals(true, here(wade, "shallows", new Observation("water_plants", "shallows")));
		assertEquals("its diet takes water_plants only in shallows",
				DIET.decide(WATER_PLANTS, "water", List.of(new Observation("water_plants", "water"))).reason());
	}

	/** Hungry past every threshold but with no eligible source, it does not feed, and its reason says why. */
	@Test
	void noEligibleFeedMeansNoFeed() {
		for (Feed feed : List.of(GRAZE, GRAZE_LOW)) {
			assertNull(with(feed).choose(1, 0, false, false, false), feed.action().name());
		}
		assertEquals("no grass here", DIET.decide(GRASS, "ground", List.of(new Observation("browse", "ground")))
				.reason());
	}

	/** Rest wins when it is allowed here and tired enough at its time of day; otherwise the eligible feed runs. */
	@Test
	void restKeepsItsPriority() {
		var moose = with(GRAZE_LOW);
		var sleep = moose.rest().action();
		assertSame(sleep, moose.choose(0.8, 0.9, true, true, true, false), "more tired than hungry");
		assertSame(sleep, moose.choose(0.8, 0.8, true, true, true, false), "a tie goes to rest");
		assertSame(sleep, moose.choose(0.9, 0.8, true, true, true, false), "hungrier than tired, but at its sleep time");
		assertSame(sleep, moose.choose(1, 0.7, true, false, true, false), "hungry with no food: rest");
		assertSame(GRAZE_LOW.action(), moose.choose(0.6, 0.9, false, true, true, false), "rests at night only");
		assertSame(GRAZE_LOW.action(), moose.choose(0.6, 0.9, true, true, false, false), "not at its rest place");
		assertNull(moose.choose(0.5, 0.6, true, true, true, false), "neither passed: both exactly at threshold");
	}
}
