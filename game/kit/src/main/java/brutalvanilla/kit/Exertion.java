package brutalvanilla.kit;

import net.minecraft.util.Mth;

/**
 * The strength an animal has left for running, as {@link brutalvanilla.flight.Flyer} keeps it for a bird. Above the pace
 * it can hold it spends its reserve, and below it gets some back; with the reserve its speed goes, down to that pace and
 * no lower. Not saved: a loaded animal is rested.
 */
final class Exertion {
	/** The share of the reserve below which its speed fades, as a flier's. */
	private static final float FADES = 0.25F;
	/** The share of the reserve below which it is spent: it is down to the pace it can hold. */
	private static final float SPENT = 0.05F;
	/** Bursts of rest that fill an empty reserve. Provisional. */
	private static final float RESTS = 5;
	/** How far one of a kind is from the next: the best holds its run this many times as long as the middle one. */
	private static final double SPREAD = 1.8;
	/** The share of its burst that the young, and one near death, have. */
	private static final float YOUNG = 0.5F, WOUNDED = 0.5F;

	private final Endurance endurance;
	private float reserve = 1;

	Exertion(Endurance endurance) {
		this.endurance = endurance;
	}

	/** The fastest it can run now, in blocks a second. */
	float top() {
		float stamina = endurance.stamina();
		return endurance.run() * (stamina + (1 - stamina) * Math.min(1, reserve / FADES));
	}

	boolean spent() {
		return reserve < SPENT;
	}

	/** One tick at {@code pace} blocks a second. */
	void tick(AnimatedMob mob, double pace) {
		float stamina = endurance.stamina();
		float share = Math.min(1, (float) pace / endurance.run());
		float burst = burst(mob) * (float) AnimatedMob.TICKS_PER_SECOND;
		reserve = Mth.clamp(reserve + (share > stamina ? (stamina - share) / (1 - stamina) / burst
				: (stamina - share) / stamina / (RESTS * burst)), 0, 1);
	}

	private float burst(AnimatedMob mob) {
		float health = WOUNDED + (1 - WOUNDED) * mob.getHealth() / mob.getMaxHealth();
		return endurance.burst() * health * (mob.isYoung() ? YOUNG : 1) * build(mob.getUUID().getLeastSignificantBits());
	}

	/** What this one has of its kind's burst, by its id, so it stays the same: from 1 / {@link #SPREAD} to that. */
	private static float build(long id) {
		return (float) Math.pow(SPREAD, 2 * (id & 0xFFFF) / (double) 0xFFFF - 1);
	}
}
