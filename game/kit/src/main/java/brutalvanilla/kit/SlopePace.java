package brutalvanilla.kit;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a slope does to an animal's speed: uphill it is slower and tires sooner, downhill a little faster. The slope is
 * that of the last few blocks it went, so it changes smoothly, over steps too, and costs no look at the ground.
 */
final class SlopePace {
	/** Blocks of its way that count, and the fewest it is reckoned over, as one step says nothing yet. */
	private static final double OVER = 4, LEAST = 2;
	/** The share of its speed that a slope of one in one takes from an animal of one kilogram, and for ten times that. */
	private static final double SLOWS = 0.12, HEAVIER = 0.08;
	/** What is left of that for an animal of the cliffs. */
	private static final double SURE_FOOTED = 0.3;
	/** The share it gains down the same slope. */
	private static final double HELPS = 0.06;
	/** An animal's weight where its plan gives none. */
	private static final double KILOGRAMS = 50;

	private double run;
	private double rise;
	private double factor = 1;

	/** One tick, in which it went so many blocks along and up. */
	void tick(AnimatedMob mob, double along, double up) {
		if (along < Mth.EPSILON) {
			return;
		}
		double keeps = Math.exp(-along / OVER);
		run = run * keeps + along;
		rise = rise * keeps + up;
		double slope = Math.clamp(rise / Math.max(run, LEAST), -1, 1);
		factor = slope > 0 ? 1 - slope * slows(mob) : 1 - slope * HELPS;
	}

	/** The share of its speed that a slope of one in one takes from it. */
	static double slows(LivingEntity of) {
		Double kilograms = of instanceof AnimatedMob mob ? mob.kilograms() : null;
		double slows = SLOWS + HEAVIER * Math.log10(Math.max(1, kilograms == null ? KILOGRAMS : kilograms));
		return of instanceof AnimatedMob mob && mob.sureFooted() ? slows * SURE_FOOTED : slows;
	}

	/** The share of its speed on level ground that the same effort gives it here. */
	double factor() {
		return factor;
	}
}
