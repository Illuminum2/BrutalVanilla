package brutalvanilla.flight;

/** How a bird gets away from what it leapt off: it falls for its first speed, or climbs with all it has. */
final class Departure {
	/**
	 * It gives all it has until it is so many blocks up and at so many times its stall speed: less than what a climb
	 * leaves it ({@link Envelope#mostClimb}), or one that wants to go on up never gets there. At its cruise it is away
	 * at any height, as its goal may be lower than that.
	 */
	private static final double GETS_UP = 6, GETS_FAST = 1.2;
	/** Blocks a bird that bursts up goes steeply, no more than this share of the way: a hop stays low. */
	private static final double BURSTS_UP = 5, OF_THE_WAY = 0.2;
	/** Seconds in which it flies straight on rather than onto a circle. */
	private static final double STRAIGHT = 2;

	private final Flyer flyer;
	private final double dt;

	private boolean dropping;
	/** Blocks it still has to go to the edge of what it leapt off. */
	private double edge;
	private boolean climbing;
	/** Blocks it goes up steeply. */
	private double steeply;
	/** Seconds since its leap, and the height won in them. */
	private double since;
	private double won;

	Departure(Flyer flyer, double dt) {
		this.flyer = flyer;
		this.dt = dt;
	}

	/**
	 * @param drops whether it falls for its first speed
	 * @param climbs whether it is to climb away from the ground
	 * @param away blocks over the ground to its goal
	 * @param edge blocks to the edge it drops from
	 */
	void leap(boolean drops, boolean climbs, double away, double edge) {
		dropping = drops;
		climbing = climbs;
		steeply = Math.min(BURSTS_UP, OF_THE_WAY * away);
		this.edge = edge;
		since = 0;
		won = 0;
	}

	/** Whether it is still low and slow after its leap. */
	boolean climbing() {
		return climbing;
	}

	/** The least climb it wants now: steep until it is over what stands on the ground, for a bird that bursts up; else 0. */
	double bursts() {
		return climbing && won < steeply ? flyer.frame().style().bursts : 0;
	}

	/** Whether it is too early to turn. */
	boolean straight() {
		return climbing && since < STRAIGHT;
	}

	/** The effort it makes in this step, as far as its strength goes. */
	double strive(double effort) {
		since += dt;
		won += flyer.dy();
		double speed = flyer.speed();
		climbing &= speed < flyer.frame().cruise() && (won < GETS_UP || speed < GETS_FAST * flyer.frame().stall());
		return Math.min(climbing ? 1 : effort, flyer.strength());
	}

	/** Whether it goes on falling: until it has the speed it wants, or the way down is no longer free. */
	boolean drops(double wanted, boolean free) {
		return dropping &= flyer.speed() < wanted && free;
	}

	/** Whether it has yet to get over the edge. */
	boolean beforeEdge() {
		return edge > 0;
	}

	/** It flies on over the edge for a step. */
	void towardsEdge() {
		edge -= flyer.forward() * dt;
	}
}
