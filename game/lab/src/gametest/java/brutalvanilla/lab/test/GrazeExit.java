package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import net.minecraft.gametest.framework.GameTestHelper;

/** Measures how fast an animal's head leaves the grass: ticks from a response's start to the end of {@code graze}. */
final class GrazeExit {
	/** An alert's hurry, 0.6 s, and the kit's own for anything more urgent, 0.25 s. */
	static final int ALERT = 12;
	static final int URGENT = 5;
	private static final int TOLERANCE = 1;
	private final GameTestHelper helper;
	private final Grazer mob;
	private long began = -1;
	private long ended = -1;

	GrazeExit(GameTestHelper helper, Grazer mob) {
		this.helper = helper;
		this.mob = mob;
		helper.onEachTick(this::watch);
	}

	private void watch() {
		long now = helper.getLevel().getGameTime();
		if (began < 0 && grazing() && mob.phase() == Phase.HURRIED) {
			began = now;
		}
		if (began >= 0 && ended < 0 && !grazing()) {
			ended = now;
		}
	}

	private boolean grazing() {
		return mob.action() != null && mob.action().name().equals("graze");
	}

	/** Its head is down in the loop section, so the whole way out is still ahead. */
	void assertHeadDown() {
		helper.assertTrue(grazing() && mob.phase() == Phase.HOLD, "graze not held");
	}

	void assertLeaving(String behaviour) {
		helper.assertTrue(began >= 0 && mob.behaviour().equals(behaviour),
				"not leaving graze for " + behaviour + ": " + mob.behaviour() + ", " + mob.reason());
	}

	void assertTook(int ticks) {
		helper.assertTrue(ended >= 0, "still grazing");
		long took = ended - began;
		helper.assertTrue(Math.abs(took - ticks) <= TOLERANCE,
				"graze ended " + took + " ticks after the hurry, not " + ticks);
	}

	/** Ticks since the hurry began. */
	long since() {
		return helper.getLevel().getGameTime() - began;
	}
}
