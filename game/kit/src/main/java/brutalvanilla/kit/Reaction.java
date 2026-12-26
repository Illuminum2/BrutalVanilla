package brutalvanilla.kit;

/**
 * How long an animal takes to see what is happening once something bursts out at it: a quarter to half a second before it
 * does anything about it. The quickest are the small ones that stand with their heads up. Estimates.
 */
public final class Reaction {
	/** Ticks: the least it takes, then what chance, its size and a lowered head each add at most. */
	private static final double LEAST = 5, CHANCE = 2, SIZE = 1.5, HEAD_DOWN = 1.5;
	/** Kilograms from which an animal is as slow as any, by the logarithm; one kilogram is as quick as any. */
	private static final double LARGE = 200;

	/** Ticks it takes longer to make out what bursts out of the water. Provisional. */
	static final int FROM_WATER = 1;

	private Reaction() {}

	/**
	 * @param mass   its kilograms
	 * @param headUp whether it stands with its head up, not eating or at rest
	 * @param chance from 0 for the quickest answer to 1 for the slowest
	 */
	public static int ticks(double mass, boolean headUp, double chance) {
		double size = Math.clamp(Math.log(Math.max(1, mass)) / Math.log(LARGE), 0, 1);
		return (int) Math.round(LEAST + CHANCE * chance + SIZE * size + (headUp ? 0 : HEAD_DOWN));
	}
}
