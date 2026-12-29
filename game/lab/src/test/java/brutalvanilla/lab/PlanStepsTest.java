package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.PlanSteps;
import java.util.List;
import org.junit.jupiter.api.Test;

/** When a plan's steps may start (#385): the squirrel's cache and the goblin's skulk. */
class PlanStepsTest {
	private static final double NONE = Double.POSITIVE_INFINITY;
	private static final PlanSteps.Plan CACHE = new PlanSteps.Plan("cache", "feeding", 0.3, 2,
			GroundSeason.of(List.of("autumn")), NONE, 0, PlanSteps.Step.action("bury"));
	private static final PlanSteps.Plan SKULK = new PlanSteps.Plan("skulk", "stalking", NONE, 0, GroundSeason.ANY, 24,
			16, PlanSteps.Step.approach("stalk", 0.26F, null, 10));

	@Test
	void cachesInAutumnWhenFedAndDue() {
		var autumn = GroundSeason.Season.AUTUMN;
		assertTrue(CACHE.ready(autumn, 0.2, true, NONE, NONE));
		assertFalse(CACHE.ready(GroundSeason.Season.SPRING, 0.2, true, NONE, NONE));
		assertFalse(CACHE.ready(null, 0.2, true, NONE, NONE));
		assertFalse(CACHE.ready(autumn, 0.3, true, NONE, NONE));
		assertFalse(CACHE.ready(autumn, 0.2, false, NONE, NONE));
	}

	@Test
	void skulksAloneNearAThreatItKeepsItsDistanceFrom() {
		assertTrue(SKULK.ready(null, 1, false, 24, NONE));
		assertTrue(SKULK.ready(null, 1, false, 11, 17));
		assertFalse(SKULK.ready(null, 1, false, 25, NONE));
		assertFalse(SKULK.ready(null, 1, false, NONE, NONE));
		assertFalse(SKULK.ready(null, 1, false, 20, 16));
		assertFalse(SKULK.ready(null, 1, false, 10, NONE));
	}
}
