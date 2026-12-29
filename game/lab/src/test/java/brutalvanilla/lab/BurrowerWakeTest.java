package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.gen.AlpineMarmotPlan;
import brutalvanilla.lab.gen.BadgerPlan;
import brutalvanilla.lab.gen.EuropeanRabbitPlan;
import brutalvanilla.lab.gen.FennecFoxPlan;
import brutalvanilla.lab.gen.SpottedHyenaPlan;
import brutalvanilla.lab.gen.StripedSkunkPlan;
import brutalvanilla.lab.gen.ThreeBandedArmadilloPlan;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A disturbed burrower hurries up (owner's decision on #385): the {@code burrower} archetype's sleep has
 * {@code wake = "hurry"}, and none of the six plans sets its own. Without {@code wake_above} only a hit wakes it.
 * {@code HitWakesGameTest} shows a hurried sleeper up within 40 ticks of the hit.
 */
class BurrowerWakeTest {
	static final Map<String, GroundPlan> BURROWERS = Map.of(
			"alpine_marmot", AlpineMarmotPlan.PLAN,
			"badger", BadgerPlan.PLAN,
			"european_rabbit", EuropeanRabbitPlan.PLAN,
			"fennec_fox", FennecFoxPlan.PLAN,
			"striped_skunk", StripedSkunkPlan.PLAN,
			"three_banded_armadillo", ThreeBandedArmadilloPlan.PLAN);

	/** The hyena stays up while fear would wake it; a burrower, which only a hit wakes, lies down whatever it fears. */
	@Test
	void fearThatWakesKeepsItFromLyingDown() {
		GroundPlan.Rest hyena = SpottedHyenaPlan.PLAN.rest();
		assertTrue(hyena.tooAfraid(hyena.wakeAbove() + 0.1, 0.05));
		assertTrue(hyena.tooAfraid(hyena.wakeAbove() - 0.01, 0.05), "faded since it last sensed");
		assertFalse(hyena.tooAfraid(0, 0.05), "the threat is gone");
		assertFalse(BadgerPlan.PLAN.rest().tooAfraid(1, 0.05));
	}

	@Test
	void everyBurrowerHurriesUpWhenWoken() {
		BURROWERS.forEach((mob, plan) -> {
			assertTrue(plan.rest().hurry(), mob + ": gets up released");
			assertEquals(1.0, plan.rest().wakeAbove(), mob + ": only a hit wakes it");
		});
	}
}
