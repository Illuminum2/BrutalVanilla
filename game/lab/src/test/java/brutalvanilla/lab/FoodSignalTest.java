package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import brutalvanilla.kit.FoodSignal;
import brutalvanilla.kit.FoodSignal.Answer;
import brutalvanilla.kit.FoodSignal.Comes;
import brutalvanilla.kit.PredatorFeed.Carcass;
import brutalvanilla.kit.PredatorFeed.Kind;
import brutalvanilla.lab.gen.PolarBearPlan;
import brutalvanilla.lab.gen.SpottedHyenaPlan;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Who comes to another's kill (#385), by the generated plans of a carrion eater with and one without its own reaction. */
class FoodSignalTest {
	static final Comes HYENA = SpottedHyenaPlan.PLAN.carrion().comes();
	static final Comes POLAR_BEAR = PolarBearPlan.PLAN.carrion().comes();

	@Test
	void theHeavierComesAndTheLighterStaysAway() {
		assertEquals(Answer.COMES, FoodSignal.answer(POLAR_BEAR, 10, true, true));
		assertEquals(Answer.STAYS_AWAY, FoodSignal.answer(POLAR_BEAR, 10, true, false));
	}

	@Test
	void thePlansOwnReactionComesFirst() {
		assertEquals(Answer.COMES, FoodSignal.answer(HYENA, 10, true, false));
	}

	/** {@code food} is only seen, within 16 blocks. */
	@Test
	void outOfSightOrRangeItKnowsOfNoKill() {
		assertEquals(Answer.UNAWARE, FoodSignal.answer(HYENA, 10, false, true));
		assertEquals(Answer.COMES, FoodSignal.answer(HYENA, 16, true, true));
		assertEquals(Answer.UNAWARE, FoodSignal.answer(HYENA, 16.1, true, true));
	}

	/** Neither the hunter at the kill nor the feed's own distance keeps away one that the signal brings. */
	@Test
	void aCallingKillIsEatenPastTheFeedsOwnReach() {
		var bear = PredatorFeedTest.POLAR_BEAR;
		assertNull(bear.decide(0.5, List.of(new Carcass(12, "ground", false, true))).kind());
		var called = new Carcass(12, "ground", false, true, true);
		assertEquals(Kind.CARRION, bear.decide(0.5, List.of(called)).kind());
		assertNull(bear.decide(0.3, List.of(called)).kind(), "it still has to be hungry");
		assertNull(bear.decide(0.5, List.of(new Carcass(12, "deep", false, true, true))).kind(), "and to eat there");
	}
}
