package brutalvanilla.lab.test;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import net.minecraft.gametest.framework.GameTestHelper;

/** Woken halfway through its sleep, an animal is about half as tired as it was, whichever driver runs it (#385). */
final class BrokenSleep {
	/** What it tires by while it sleeps and gets up, and a few ticks' leeway. */
	private static final double LEEWAY = 0.06;

	private BrokenSleep() {
	}

	/**
	 * @param asleep in its sleep's hold
	 * @param hold   how long its plan's sleep holds
	 * @param wake   wakes it at once
	 */
	static void takesOffItsShare(GameTestHelper helper, BooleanSupplier asleep, int hold, Runnable wake, DoubleSupplier tired) {
		double[] before = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(asleep.getAsBoolean(), "not asleep"))
				.thenExecuteAfter(hold / 2, () -> {
					helper.assertTrue(asleep.getAsBoolean(), "woke by itself");
					before[0] = tired.getAsDouble();
					wake.run();
				})
				.thenWaitUntil(() -> helper.assertFalse(asleep.getAsBoolean(), "sleeps on"))
				.thenExecuteAfter(2, () -> helper.assertTrue(Math.abs(tired.getAsDouble() - before[0] / 2) < LEEWAY,
						"tired " + before[0] + " before it woke, then " + tired.getAsDouble()))
				.thenSucceed();
	}
}
