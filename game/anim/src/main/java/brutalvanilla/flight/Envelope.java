package brutalvanilla.flight;

import static brutalvanilla.flight.Airframe.GRAVITY;
import static brutalvanilla.flight.Airframe.square;

/** What a bird can do from the speed, climb and bank it has now: how tightly it turns, how steeply it climbs and falls. */
public final class Envelope {
	/** The load above its weight it reckons to pull out of a fall with. */
	private static final double PULL = 0.7;
	/** Seconds after which a turn away has gone round, however slowly it turns. */
	private static final double TURNS_FOR = 8;

	private final Flyer flyer;
	private final double dt;

	Envelope(Flyer flyer, double dt) {
		this.flyer = flyer;
		this.dt = dt;
	}

	/** The steepest bank at an effort, radians. */
	static double mostBank(double effort) {
		return Math.toRadians(35 + 30 * effort);
	}

	/** Radius of the tightest turn at an effort. */
	public double turningCircle(double effort) {
		return turningCircle(effort, 1);
	}

	/** Radius of a turn at a share of the steepest bank. */
	public double turningCircle(double effort, double share) {
		return circleAt(share * mostBank(effort));
	}

	/** Radius of a turn, leaning over by so much. */
	public double circleAt(double bank) {
		return square(Math.max(flyer.forward(), flyer.frame().stall())) / (GRAVITY * Math.tan(bank));
	}

	/** Whether a place so far from the bird across the ground is one it may fly over. */
	public interface Open {
		boolean at(double x, double z);
	}

	/**
	 * Whether it gets round in the open where it flies on for so many steps, leaning by {@code meanwhile}, and then
	 * turns away as hard as it can, right for 1 and left for -1: with the roll that takes and the speed and lift it has.
	 *
	 * @return the steps it stays in the open, {@link Integer#MAX_VALUE} where it gets round
	 */
	public int turnsAway(int side, int later, double meanwhile, Open open) {
		Flyer ahead = flyer.copy();
		double x = 0, z = 0, turned = 0;
		for (int i = 0; turned < Math.PI && i * dt < TURNS_FOR; i++) {
			double bank = i < later ? meanwhile : side * mostBank(1);
			double before = ahead.heading();
			ahead.fly(bank, 1 / Math.cos(ahead.bank()), 1, 0, 0, 0, dt);
			turned += i < later ? 0 : side * (ahead.heading() - before);
			x += ahead.dx();
			z += ahead.dz();
			if (!open.at(x, z)) {
				return i;
			}
		}
		return Integer.MAX_VALUE;
	}

	/** The steepest climb it can hold at an effort, straight ahead at its slow speed. */
	public double steepestClimb(double effort) {
		Airframe frame = flyer.frame();
		double speed = 1.2 * frame.stall();
		return Math.asin(Math.clamp(frame.thrust(speed, effort) - frame.drag(speed, 1, effort), 0.02, 0.8));
	}

	/** The steepest climb an effort holds at the speed it has. */
	double mostClimb(double effort) {
		double speed = Math.max(flyer.speed(), flyer.frame().stall());
		double spare = flyer.frame().thrust(speed, effort)
				- flyer.frame().drag(speed, 1 / Math.cos(flyer.bank()), effort);
		// Keeps some of it to win speed back.
		double regain = 0.8 * Math.max(0, 1.1 - flyer.speed() / safeSpeed());
		return Math.asin(Math.clamp(spare - regain, 0.02, 0.8));
	}

	/** The steepest climb its full strength gives it for the moment, slow as it is, no more than wanted. */
	double burst(double wanted) {
		double speed = flyer.speed();
		return Math.asin(Math.clamp(flyer.frame().thrust(speed, 1) - flyer.frame().drag(speed, 1, 1), 0, Math.sin(wanted)));
	}

	/** The slowest speed it lets itself come to: a bank asks for lift, and lift for speed. */
	double safeSpeed() {
		return safeSpeed(false);
	}

	/** @param beats whether it beats as hard as it can, as among trees: that carries it at less speed, so it turns tighter */
	double safeSpeed(boolean beats) {
		return 1.12 * (beats ? flyer.beatenStall() : flyer.frame().stall()) / Math.sqrt(Math.cos(flyer.bank()));
	}

	/** The steepest way down that leaves the air to pull out above the ground, with {@code room} blocks below it. */
	double steepestFall(double room) {
		double speed = Math.max(flyer.speed(), safeSpeed());
		double bend = square(speed) / (PULL * GRAVITY);
		return -Math.acos(Math.clamp(1 - Math.max(0, room - 0.5 - 0.35 * Math.max(0, -flyer.up())) / bend, -1, 1));
	}

	/** The height a fall to a safe speed and the pull out of it take. */
	double pullOut() {
		return 2.5 * square(safeSpeed()) / (2 * GRAVITY) - flyer.speedHeight() + 1;
	}
}
