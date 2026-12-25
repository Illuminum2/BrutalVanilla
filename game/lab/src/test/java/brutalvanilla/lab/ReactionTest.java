package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.Reaction;
import org.junit.jupiter.api.Test;

/** How soon prey answers a hunter that bursts out at it. */
class ReactionTest {
	private static final double RABBIT = 1.5, ZEBRA = 300;

	@Test
	void takesAQuarterToHalfASecond() {
		assertEquals(5, Reaction.ticks(0.02, true, 0));
		assertEquals(10, Reaction.ticks(4000, false, 1));
	}

	@Test
	void theSmallAndTheWatchfulAreQuicker() {
		for (double chance = 0; chance <= 1; chance += 0.25) {
			assertTrue(Reaction.ticks(RABBIT, true, chance) < Reaction.ticks(ZEBRA, true, chance));
			assertTrue(Reaction.ticks(ZEBRA, true, chance) < Reaction.ticks(ZEBRA, false, chance));
		}
	}
}
