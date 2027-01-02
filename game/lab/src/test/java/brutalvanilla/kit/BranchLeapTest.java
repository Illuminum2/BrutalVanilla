package brutalvanilla.kit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundMovement.Leap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The executor must be able to land at both ends of every interval accepted by the plan checker. */
class BranchLeapTest {
	private static final Vec3 GAP = new Vec3(2, 0, 0);

	@Test
	void boundsAllowOneLandingOnTheLastStep() {
		int[] peaks = {63, 79, 98, 119, 142};
		for (int i = 0; i < peaks.length; i++) {
			int ticks = i + 8;
			double high = peaks[i] / 100.0;
			double low = (peaks[i] - 7) / 100.0;
			assertThrows(IllegalArgumentException.class, () -> new Leap(2, low - 0.01, ticks));
			assertThrows(IllegalArgumentException.class, () -> new Leap(2, high + 0.01, ticks));
			for (double rise : new double[] {low, high}) {
				Vec3 first = BranchLeap.push(new Leap(2, rise, ticks), GAP, 0.6F, 0.08);
				assertTrue(first.x > 0 && first.x <= 0.5);
				assertEquals(0, first.z);
				assertEquals(rise, height(first.y, ticks / 2), 1E-5);
				assertTrue(height(first.y, ticks - 1) > 0);
				assertTrue(height(first.y, ticks) <= 0 && height(first.y, ticks) >= -0.25);
			}
		}
	}

	private static double height(double first, int ticks) {
		double drag = 0.98;
		double loss = 0.08 * drag / (1 - drag);
		return (first + loss) * (1 - Math.pow(drag, ticks)) / (1 - drag) - loss * ticks;
	}

	@Test
	void aLostLandingNeedsRoomToCoastPastTheLastTwoLogs() {
		var leap = new Leap(2, 0.6, 8);
		Vec3 first = BranchLeap.push(leap, GAP, 0.6F, 0.08);
		Vec3 drift = BranchLeap.unsupported(first, 0.6F);
		assertEquals(3.53333, drift.x, 1E-5);
		assertTrue(60.5 + drift.x > 64);
		assertTrue(59.5 + drift.x + 0.5 < 64);
		assertEquals(-drift.x, BranchLeap.unsupported(first.scale(-1), 0.6F).x);
	}
}
