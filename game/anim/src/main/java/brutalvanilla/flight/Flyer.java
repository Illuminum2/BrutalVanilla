package brutalvanilla.flight;

import static brutalvanilla.flight.Airframe.GRAVITY;
import static brutalvanilla.flight.Airframe.square;

/**
 * A bird in the air: its velocity through the air and how it holds itself, moved on by its weight, the lift and drag of
 * its wings and the thrust of its beats. Height and speed are one store of energy: only beats and rising air add to it.
 *
 * <p>It is flown by what a bird does with its wings, {@link #fly}, each eased towards at the rate a body of its size
 * allows; so no angle jumps, whatever is asked. It keeps no position: the caller moves the animal by {@link #dx},
 * {@link #dy} and {@link #dz} and says with {@link #bumped} when something was in the way.
 */
public final class Flyer {
	/** The most of its weight its beats carry in a slow flight that it can still steer. Estimate. */
	private static final double MOST_BEATEN = 0.75;
	/** Extra lift of wings thrown open in the flare (Carruthers et al. 2007 on perching eagles; the amount estimated). */
	private static final double FLARE_LIFT = 0.6;
	/** Drag of a full flare at stalling speed, as a share of the weight. */
	private static final double FLARE_DRAG = 0.6;
	/** What a full stall takes from the lift and adds as drag at stalling speed. */
	private static final double STALL_LOSS = 0.4;
	private static final double STALL_DRAG = 0.25;
	/** What wings folded for a dive lose of their lift and of their drag. */
	private static final double TUCK_LIFT = 0.8;
	private static final double TUCK_DRAG = 0.6;
	/** Below this forward speed the heading turns no faster than at it. */
	private static final double SLOW = 1;

	/** The share of the reserve below which the strength fades. */
	private static final double FADES = 0.25;
	/** How many times as long as its burst a bird rests on its feet to win all of it back (estimate). */
	private static final double RESTS = 10;

	private final Airframe frame;
	/** How quickly it rolls, one by seconds, and how fast at most, radians per second. */
	private final double quick, mostRoll;

	/** What is left of its burst, 1 rested to 0 spent. */
	private double reserve = 1;

	private double forward;
	private double up;
	private double heading;
	private double bank;
	private double bankRate;
	private double load;
	private double power;
	private double flare;
	private double tuck;
	private boolean torn;
	private double stall;
	private double strain;
	private double push;
	private boolean stopped;

	private double dx;
	private double dy;
	private double dz;

	public Flyer(Airframe frame) {
		this.frame = frame;
		quick = 1 / frame.ease();
		mostRoll = 2.2 / Math.sqrt(frame.span());
	}

	/** Puts it into the air with a velocity: from its legs, or from another way of moving. */
	public void start(double heading, double forward, double up) {
		this.heading = heading;
		this.forward = forward;
		this.up = up;
		bank = 0;
		bankRate = 0;
		load = 0;
		power = 0;
		flare = 0;
		tuck = 0;
		torn = false;
		stall = 0;
		strain = 0;
		push = 0;
		stopped = false;
	}

	/** One that flies on from here apart from this one, to see where a way of flying would take it. */
	Flyer copy() {
		var copy = new Flyer(frame);
		copy.start(heading, forward, up);
		copy.bank = bank;
		copy.bankRate = bankRate;
		copy.load = load;
		copy.power = power;
		copy.flare = flare;
		copy.tuck = tuck;
		copy.torn = torn;
		copy.stall = stall;
		copy.strain = strain;
		copy.push = push;
		copy.reserve = reserve;
		return copy;
	}

	/** Leaps from its feet, with its first beat at a power already under way: 0 to fall into a glide. */
	public void leap(double heading, double forward, double up, double firstBeat) {
		start(heading, forward, up);
		power = firstBeat;
		push = 1;
	}

	/**
	 * One step of flight.
	 *
	 * @param wantedBank radians, right wing down positive
	 * @param wantedLoad lift as a multiple of the weight
	 * @param wantedPower share of full power, 0 for still wings
	 * @param wantedFlare 0 to 1: wings and tail thrown open against the air
	 * @param wantedTuck 0 to 1: wings folded for a dive
	 * @param risingAir blocks per second the air itself rises
	 * @param dt seconds
	 */
	public void fly(double wantedBank, double wantedLoad, double wantedPower, double wantedFlare, double wantedTuck,
			double risingAir, double dt) {
		double ease = frame.ease();
		roll(wantedBank, dt);
		beat(wantedPower, dt);
		flare += (wantedFlare - flare) * share(dt, ease);
		tuck += (wantedTuck - tuck) * share(dt, 1.5 * ease);
		push = Math.max(0, push - dt / 0.4);

		double most = mostLoad();
		strain = most > 0 ? Math.min(2, wantedLoad / most) : 0;
		// The air tears off wings held still at too steep an angle, and flows along them again only at a flatter one.
		torn = strain > (torn ? 0.85 : 1.05) && flare < 0.3 && power < 0.3;
		stall += ((torn ? 1 : 0) - stall) * share(dt, 1.5 * ease);
		load += (Math.min(wantedLoad, most) - load) * share(dt, 0.7 * ease);
		load = Math.min(load, most);

		double speed = speed();
		double climbSine = speed > 0 ? up / speed : 0;
		double climbCosine = speed > 0 ? forward / speed : 1;
		double along = frame.thrust(speed, power) - drag(load);
		double lift = load * Math.cos(bank);

		double newForward = Math.max(0, forward + GRAVITY * (along * climbCosine - lift * climbSine) * dt);
		double newUp = up + GRAVITY * (along * climbSine + lift * climbCosine - 1) * dt;
		double turn = GRAVITY * load * Math.sin(bank) / Math.max(SLOW, forward) * dt;
		double rise = (up + newUp) / 2 * dt;

		// The step above errs by a little energy; the speed is set by the energy itself.
		double energy = square(speed) - 2 * GRAVITY * rise + 2 * GRAVITY * along * speed * dt;
		double length = Math.sqrt(square(newForward) + square(newUp));
		double right = length > 1.0E-6 ? Math.sqrt(Math.max(energy, 0.01)) / length : 1;
		// From a standstill thrust and weight have no path to work along yet.
		right = speed < SLOW ? 1 : right;

		advance(newForward * right, newUp * right, heading + turn, risingAir, dt);
	}

	/**
	 * One step of the last moments before the feet touch: wings, tail and at the end the legs give the wanted change of
	 * velocity, while the body comes level across.
	 */
	void settle(double alongPath, double aside, double upward, double dt) {
		double ease = frame.ease();
		roll(0, dt);
		double lift = Math.max(0, 1 + upward / GRAVITY);
		flare += (Math.clamp(-alongPath / GRAVITY * 2.2, 0, 1) - flare) * share(dt, ease);
		tuck += -tuck * share(dt, ease);
		load += (lift - load) * share(dt, ease);
		strain = Math.min(2, lift / Math.max(0.1, mostLoad()));
		// What the airspeed no longer carries, braking beats do.
		double carried = square(speed() / frame.stall()) * (1 + FLARE_LIFT * flare);
		beat(Math.clamp((lift - carried) / frame.beatLift(), 0, 0.7), dt);
		stall += -stall * share(dt, ease);

		advance(Math.max(0, forward + alongPath * dt), up + upward * dt,
				heading + aside / Math.max(SLOW, forward) * dt, 0, dt);
	}

	/** Eases its beats to a power, no more than it has strength for, and takes them out of its reserve. */
	private void beat(double wanted, double dt) {
		power += (Math.min(wanted, strength()) - power) * share(dt, 1.2 * frame.ease());
		double sustained = frame.sustained();
		if (sustained < 1) {
			reserve = Math.clamp(reserve + (sustained - power) / (1 - sustained) * dt / frame.burst(), 0, 1);
		}
	}

	/** Wins strength back on its feet. */
	public void rest(double seconds) {
		reserve = Math.min(1, reserve + seconds / (RESTS * frame.burst()));
	}

	/** The most power it has the strength for now, as a share of full power. */
	public double strength() {
		return frame.sustained() + (1 - frame.sustained()) * Math.min(1, reserve / FADES);
	}

	/** Something was in the way: goes on with the velocity it was left with. */
	public void bumped(double movedX, double movedY, double movedZ, double dt) {
		double before = forward;
		forward = Math.max(0, (-Math.sin(heading) * movedX + Math.cos(heading) * movedZ) / dt);
		stopped |= forward < 0.5 * before;
		up = movedY / dt;
	}

	/** Whether something took most of its speed since this was last asked. */
	boolean stopped() {
		boolean was = stopped;
		stopped = false;
		return was;
	}

	private void roll(double wanted, double dt) {
		bankRate = rolls(bankRate, wanted - bank, dt);
		bank += bankRate * dt;
	}

	/** The roll it comes to in a step from a roll of {@code rate} radians per second, with so far to go. */
	double rolls(double rate, double left, double dt) {
		// Implicit in the damping, so a long step cannot swing.
		double wanted = Math.clamp((rate + square(quick) * left * dt) / (1 + 2 * quick * dt), -mostRoll, mostRoll);
		// A roll takes a moment to get going, however far it is to go.
		double change = mostRoll * quick * 1.1 * dt;
		return rate + Math.clamp(wanted - rate, -change, change);
	}

	private void advance(double newForward, double newUp, double newHeading, double risingAir, double dt) {
		double middle = (heading + newHeading) / 2;
		double across = (forward + newForward) / 2 * dt;
		dx = -Math.sin(middle) * across;
		dz = Math.cos(middle) * across;
		dy = (up + newUp) / 2 * dt + risingAir * dt;
		forward = newForward;
		up = newUp;
		heading = newHeading;
	}

	/** The most load its wings carry now, with the beats, flare and folding they have. */
	double mostLoad() {
		double air = square(speed() / frame.stall()) * (1 + FLARE_LIFT * flare) + frame.beatLift() * power;
		return air * (1 - STALL_LOSS * stall) * (1 - TUCK_LIFT * tuck);
	}

	/** The most load its wings carry at this speed on full beats. */
	double fullLoad() {
		return square(speed() / frame.stall()) + frame.beatLift() * strength();
	}

	/** The speed its wings stall at on full beats, which carry a share of its weight themselves. */
	double beatenStall() {
		return frame.stall() * Math.sqrt(1 - Math.min(MOST_BEATEN, frame.beatLift() * strength()));
	}

	/** Drag as a share of the weight under a load. */
	double drag(double load) {
		return frame.drag(speed(), load, power) * (1 - TUCK_DRAG * tuck)
				+ square(speed() / frame.stall()) * (FLARE_DRAG * flare + STALL_DRAG * stall);
	}

	/** The share of the way an eased value goes in a step. */
	private static double share(double dt, double time) {
		return dt / (time + dt);
	}

	public Airframe frame() {
		return frame;
	}

	/** Airspeed. */
	public double speed() {
		return Math.sqrt(square(forward) + square(up));
	}

	public double forward() {
		return forward;
	}

	/** Its own climb through the air, without the air's rising. */
	public double up() {
		return up;
	}

	public double climb() {
		return Math.atan2(up, Math.max(forward, 1.0E-6));
	}

	public double heading() {
		return heading;
	}

	public double bank() {
		return bank;
	}

	/** Radians per second it rolls to the right. */
	double bankRate() {
		return bankRate;
	}

	public double load() {
		return load;
	}

	/** Radians its way bends by in a block, right positive, at the bank it has. */
	public double bend() {
		return GRAVITY * Math.tan(bank) / square(Math.max(forward(), frame.stall()));
	}

	/** Share of full power its beats give, 0 in a glide. */
	public double power() {
		return power;
	}

	public double flare() {
		return flare;
	}

	public double tuck() {
		return tuck;
	}

	/** 0 with the air flowing along its wings, 1 with it torn off. */
	public double stall() {
		return stall;
	}

	/** Share of the lift its wings could give that it asks of them: the angle of attack, 1 at the stall. */
	public double strain() {
		return strain;
	}

	/** 1 as its feet leave the ground, falling to 0. */
	public double push() {
		return push;
	}

	/** Beats per second. */
	public double beatRate() {
		return frame.beatRate(power);
	}

	/** Energy as a height: how high it would rise if it spent its speed. */
	public double speedHeight() {
		return square(speed()) / (2 * GRAVITY);
	}

	public double dx() {
		return dx;
	}

	public double dy() {
		return dy;
	}

	public double dz() {
		return dz;
	}
}
