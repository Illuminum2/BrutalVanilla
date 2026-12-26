package brutalvanilla.terrain;

/**
 * How fast a hunter comes on in its stalk: at a walk while its prey cannot see it, creeping in the open and over the last
 * blocks, and still once it has taken in that near prey could see it. It keeps to a pace for a second at least, but for
 * holding still.
 */
public final class StalkPace {
	public enum Pace { STILL, CREEP, WALK }

	/** Blocks within which it holds still for prey that could see it: farther off it is only something low in the grass. */
	private static final double NEAR = 12;
	/** Blocks within which it creeps even to prey that could not see it: a head comes up any moment. */
	private static final double CLOSE = 8;
	/** Ticks it holds still on end at most, as long as a head stays up: then it creeps on until the prey looks elsewhere. */
	private static final int FREEZE = 160;
	/** Blocks nearer the prey has to come meanwhile for that time to begin anew: it waits for prey on its way to it. */
	private static final double COMES = 0.5;
	/** Ticks it keeps to a pace. */
	private static final int KEEPS = 20;

	private Pace pace;
	private int kept;
	private int seen;
	/** Ticks it has held still since the prey came nearer, and how far off that was then. */
	private int frozen;
	private double from;

	public StalkPace() {
		reset();
	}

	/** A new stalk, which may begin at any pace. */
	public void reset() {
		pace = Pace.CREEP;
		kept = KEEPS;
		seen = 0;
		frozen = 0;
	}

	/**
	 * The pace of this tick.
	 *
	 * @param off    blocks to its prey
	 * @param unseen whether the prey could not see it where it is: something hides it, or the prey's head is down or away
	 * @param reacts ticks from when the prey could see it until it holds still; till then it is caught in the open
	 */
	public Pace next(double off, boolean unseen, int reacts) {
		seen = unseen ? 0 : seen + 1;
		if (seen <= reacts || frozen < FREEZE && off <= from - COMES) {
			frozen = 0;
		}
		from = frozen == 0 ? off : from;
		boolean freezes = off <= NEAR && seen > reacts && frozen < FREEZE;
		frozen += freezes ? 1 : 0;
		Pace wants = freezes ? Pace.STILL : unseen && off > CLOSE ? Pace.WALK : Pace.CREEP;
		if (wants != pace && (kept >= KEEPS || wants == Pace.STILL)) {
			pace = wants;
			kept = 0;
		}
		kept++;
		return pace;
	}

	public Pace pace() {
		return pace;
	}
}
