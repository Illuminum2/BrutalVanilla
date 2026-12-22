package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.Squabble.Met;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Who starts a squabble at a carcass (#385, the owner's rule). */
class SquabbleTest {
	private static final Random RANDOM = new Random(1);

	@Test
	void theHeavierStarts() {
		// The chance is for equal weights alone.
		assertEquals(9, new Met().meet(new Met(), 9, 8, 0, RANDOM));
		assertEquals(8, new Met().meet(new Met(), 8, 9, 0, RANDOM));
	}

	@Test
	void equalWeightsRollOncePerEncounter() {
		Met one = new Met(), other = new Met();
		assertTrue(Double.isNaN(one.meet(other, 8, 8, 0, RANDOM)));
		// Neither rolls again while both stay, however sure a new roll would be.
		assertTrue(Double.isNaN(one.meet(other, 8, 8, 1, RANDOM)));
		assertTrue(Double.isNaN(other.meet(one, 8, 8, 1, RANDOM)));
		other.leave();
		assertTrue(one.meet(other, 8, 8, 1, RANDOM) != 8);
	}

	@Test
	void eitherOfTwoEqualsMayStart() {
		boolean first = false, second = false;
		for (int i = 0; i < 50; i++) {
			double weight = new Met().meet(new Met(), 8, 8, 1, RANDOM);
			first |= weight > 8;
			second |= weight < 8;
		}
		assertTrue(first && second);
	}
}
