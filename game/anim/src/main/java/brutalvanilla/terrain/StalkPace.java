package brutalvanilla.terrain;

/**
 * How fast a hunter comes on in its stalk: at a walk while its prey cannot see it, creeping in the open, and still while
 * the prey looks its way from near. It keeps to a pace for a second at least, but for holding still, which it does at once.
 */
public final class StalkPace {
	public enum Pace { STILL, CREEP, WALK }

	/** Blocks within which it holds still for prey that looks its way: farther off it is only something low in the grass. */
	private static final double NEAR = 12;
	/** Ticks it holds still on end at most, as long as a head stays up: then it creeps on until the prey looks elsewhere. */
	private static final int FREEZE = 160;
	/** Ticks it keeps to a pace. */
	private static final int KEEPS = 20;

	private Pace pace;
	private int kept;
	private int watched;

	public StalkPace() {
		reset();
	}

	/** A new stalk, which may begin at any pace. */
	public void reset() {
		pace = Pace.CREEP;
		kept = KEEPS;
		watched = 0;
	}

	/**
	 * The pace of this tick.
	 *
	 * @param off     blocks to its prey
	 * @param unseen  whether the prey could not see it where it is: something hides it, or the prey's head is down or away
	 * @param watched whether the prey stands and looks its way
	 */
	public Pace next(double off, boolean unseen, boolean watched) {
		this.watched = watched && !unseen ? this.watched + 1 : 0;
		Pace wants = unseen ? Pace.WALK : this.watched > 0 && this.watched <= FREEZE && off <= NEAR ? Pace.STILL : Pace.CREEP;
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
