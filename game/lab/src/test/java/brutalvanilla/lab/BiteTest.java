package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.Bite;
import org.junit.jupiter.api.Test;

/** What a hunter's bite takes of its prey's health, by their masses. */
class BiteTest {
	private static final double WOLF = 40;

	@Test
	void preyOfItsKindDiesOfTwo() {
		assertEquals(0.5, Bite.share(WOLF, 2));
		assertEquals(0.5, Bite.share(WOLF, 190), "a stag");
		assertEquals(0.5, Bite.share(190, 300), "a lion on a zebra");
	}

	@Test
	void theHeavierThePreyTheLessItTakes() {
		double before = 0.5;
		for (double prey = 210; prey <= 390; prey += 20) {
			double share = Bite.share(WOLF, prey);
			assertTrue(share < before && share > before - 0.1, prey + " kg: " + share + " after " + before);
			before = share;
		}
	}

	@Test
	void aMooseTakesTen() {
		assertEquals(0.1, Bite.share(WOLF, 450));
		assertEquals(0.1, Bite.share(WOLF, 4000));
	}
}
