package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GrabTest {
	@Test
	void landsOnPreyItGainsOn() {
		var runsOff = new Grab(3, 0, 0.35, 0);
		assertTrue(runsOff.lands(10, 0.45, 2));
		assertFalse(runsOff.lands(10, 0.35, 2));
		assertFalse(new Grab(3, 0, 0.5, 0).lands(10, 0.45, 2));
	}

	@Test
	void makesForWhereThePreyWillBe() {
		double x = 0;
		double z = 0;
		for (int left = 10; left > 0; left--) {
			double preyZ = 0.3 * (10 - left);
			Grab.Step step = new Grab(4 - x, preyZ - z, 0, 0.3).step(left, 0.6, 1);
			x += step.x();
			z += step.z();
		}
		assertEquals(1, Math.hypot(4 - x, 3 - z), 1e-9);
	}

	@Test
	void staysWhereItIsInReach() {
		assertEquals(0, Math.hypot(new Grab(1, 0, 0, 0).step(5, 1, 2).x(), 0));
		assertEquals(0, new Grab(0, 0, 0, 0).step(5, 1, 0).x());
	}
}
