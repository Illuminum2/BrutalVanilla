package brutalvanilla.terrain;

/**
 * Getting at prey that runs off: a leap or a strike under way for some more ticks makes for where the prey will be when it
 * lands, not for where it is. Along the ground only; the caller sees to heights and drops.
 *
 * @param x    blocks to the prey now, likewise {@code z}
 * @param runX blocks the prey gets on in a tick, likewise {@code runZ}
 */
public record Grab(double x, double z, double runX, double runZ) {
	/** One tick's way. */
	public record Step(double x, double z) {}

	/**
	 * Whether one that starts now lands within reach.
	 *
	 * @param ticks until it lands
	 * @param most  blocks the hunter gets on in a tick
	 */
	public boolean lands(int ticks, double most, double reach) {
		return Math.hypot(x + runX * ticks, z + runZ * ticks) <= reach + most * ticks;
	}

	/** This tick's way, spread evenly over those left, to just within reach and no nearer: long bodies would meet. */
	public Step step(int ticks, double most, double reach) {
		double toX = x + runX * ticks;
		double toZ = z + runZ * ticks;
		double off = Math.hypot(toX, toZ);
		double far = Math.min(Math.max(0, off - reach) / ticks, most);
		return off == 0 ? new Step(0, 0) : new Step(toX / off * far, toZ / off * far);
	}
}
