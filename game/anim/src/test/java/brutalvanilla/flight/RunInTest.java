package brutalvanilla.flight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RunInTest {
	private final RunIn runIn = new RunIn(18, 1.5, 2.5);

	@Test
	void inTheOpenItComesFromWhereItIs() {
		assertTrue(runIn.anew((_, _, _) -> true));
		assertEquals(1.1, runIn.side(Math.cos(1.1), Math.sin(1.1)), 1.0E-9);
	}

	@Test
	void onASteepSlopeItComesFromTheValley() {
		assertTrue(runIn.anew((x, y, _) -> y > x));
		assertTrue(Math.cos(runIn.side(30, 5)) < 0.1, "comes out of the mountain");
		assertEquals(Math.PI, Math.abs(runIn.side(-30, 0)), 1.0E-9);
	}

	@Test
	void betweenTreesItGivesUpUntilALineIsFree() {
		assertFalse(runIn.anew((x, y, z) -> y > 8 || Math.hypot(x, z) < 4));
		for (int i = 0; i < 2 * RunIn.SIDES; i++) {
			assertFalse(runIn.hopeless());
			runIn.look((_, _, _) -> false);
		}
		assertTrue(runIn.hopeless());
		runIn.look((_, _, _) -> true);
		assertFalse(runIn.hopeless());
	}
}
