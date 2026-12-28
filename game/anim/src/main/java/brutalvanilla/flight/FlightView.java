package brutalvanilla.flight;

/**
 * A flying bird as one of its watchers sees it: takes the {@link FlightSignal}s as they come, a few ticks apart, and
 * gives a {@link FlightPose} for any moment between two ticks. All angles and shares run on without a jump or a kink,
 * and it counts the beats itself, so their phase never has to be sent.
 */
public final class FlightView {
	private static final double TICK = 0.05;
	/** Ticks a new signal is reached over: as many as pass between two. */
	private static final int REACHED = 3;
	/** Seconds of the smoothing on top, which takes the kinks at the signals out. */
	private static final double SMOOTH = 0.06;
	/** The angle the wings meet the air at as they stall (Pennycuick 2008: about 15 degrees). */
	private static final double STALL_ANGLE = Math.toRadians(15);
	/** Depth of the shallowest beats: a wing barely moved gives no thrust (estimate). */
	private static final double SHALLOWEST = 0.35;
	/** Power from which beats are as deep as they get; more is made by beating faster (estimate). */
	private static final double DEEPEST = 0.7;
	/** Share of a beat its depth takes to rise or fall. */
	private static final double DEPTH_EASE = 0.3;
	/** Beats this shallow cannot be seen: a bout is over. */
	private static final double UNSEEN = 0.01;
	/** Seconds after the push over which it fades. */
	private static final double PUSH = 0.4;
	/** Ticks after a landing until it stands as any animal. */
	private static final int STANDS = 10;

	private final Airframe frame;
	private final Course heading = new Course();
	private final Course bank = new Course();
	private final Course climb = new Course();
	private final Course speed = new Course();
	private final Course power = new Course();
	private final Course strain = new Course();
	private final Course flare = new Course();
	private final Course tuck = new Course();
	private final Course stall = new Course();
	private final Course depth = new Course();
	private final Course[] sent = {heading, bank, climb, speed, power, strain, flare, tuck, stall};

	private long signal = FlightSignal.NONE;
	private boolean seen;
	/** Ticks since it landed, {@link #STANDS} once that is over. */
	private int landed = STANDS;
	/** Seconds since its feet left the ground. */
	private double flown = PUSH;
	private double phase;
	private double phaseBefore;

	public FlightView(Airframe frame) {
		this.frame = frame;
	}

	/**
	 * Once a tick.
	 *
	 * @param now its latest signal
	 * @param facing the way its body faces on the ground, radians as Minecraft's yaw
	 */
	public void tick(long now, double facing) {
		boolean flies = now != FlightSignal.NONE;
		if (flies && landed >= STANDS) {
			start(now, facing);
		} else if (now != signal) {
			aim(now);
		}
		landed = flies ? 0 : Math.min(landed + 1, STANDS);
		if (!flies) {
			heading.toAngle(facing);
		}
		signal = now;
		seen = true;
		if (landed >= STANDS) {
			return;
		}

		flown += TICK;
		for (Course course : sent) {
			course.tick(SMOOTH);
		}
		beat();
	}

	/** Whether it is drawn as flying, or not yet standing after a landing. */
	public boolean active() {
		return landed < STANDS;
	}

	/** How it holds itself between the tick before the last (0) and the last (1). */
	public FlightPose at(float partialTick) {
		double share = landed == 0 ? 1 : 1 - smooth(Math.min(1, (landed - 1 + partialTick) / (STANDS - 1)));
		double fast = speed.at(partialTick);
		double steep = climb.at(partialTick);
		double angle = strain.at(partialTick);
		// Slower than it stalls it hangs in its beats, and its path says little about how it holds its body.
		double pitch = steep * Math.min(1, fast) + Math.clamp(angle, 0, 1.2) * STALL_ANGLE * (1 - tuck.at(partialTick));
		double beat = phaseBefore + (phase - phaseBefore) * partialTick;
		return new FlightPose(share, beat - Math.floor(beat), beatRate(), Math.clamp(depth.at(partialTick), 0, 1),
				heading.at(partialTick), heading.rateAt(partialTick), bank.at(partialTick), steep, pitch, angle, fast,
				Math.clamp(flare.at(partialTick), 0, 1), Math.clamp(tuck.at(partialTick), 0, 1),
				Math.clamp(stall.at(partialTick), 0, 1),
				1 - smooth(Math.clamp((flown + (partialTick - 1) * TICK) / PUSH, 0, 1)));
	}

	/** Up from the ground it starts from how it stood; one first seen in the air is in the middle of its flight. */
	private void start(long now, double facing) {
		aim(now);
		depth.jump(seen ? 0 : depthFor(FlightSignal.power(now)));
		flown = seen ? 0 : PUSH;
		phase = 0;
		phaseBefore = 0;
		for (Course course : sent) {
			course.jump(seen ? 0 : course.goal);
		}
		if (seen) {
			heading.jump(facing);
			aim(now);
		}
	}

	private void aim(long now) {
		heading.toAngle(FlightSignal.heading(now));
		bank.to(now == FlightSignal.NONE ? 0 : FlightSignal.bank(now));
		climb.to(now == FlightSignal.NONE ? 0 : FlightSignal.climb(now));
		speed.to(FlightSignal.speed(now));
		power.to(FlightSignal.power(now));
		strain.to(FlightSignal.strain(now));
		flare.to(FlightSignal.flare(now));
		tuck.to(FlightSignal.tuck(now));
		stall.to(FlightSignal.stall(now));
	}

	/** Moves the beat on. A bout ends by its beats growing shallow, and the next starts from a glide's pose. */
	private void beat() {
		depth.goal = depthFor(power.value);
		depth.tick(DEPTH_EASE / beatRate());
		phaseBefore = phase;
		boolean beats = depth.value > UNSEEN || depth.goal > 0 || flare.value > UNSEEN;
		phase = beats ? phase + beatRate() * TICK : 0;
		if (!beats) {
			phaseBefore = 0;
		}
	}

	private static double depthFor(double power) {
		return power < 0.02 ? 0 : SHALLOWEST + (1 - SHALLOWEST) * Math.min(1, power / DEEPEST);
	}

	private double beatRate() {
		return frame.beatRate(power.value);
	}

	private static double smooth(double share) {
		return share * share * (3 - 2 * share);
	}

	/** A value on its way to where the last signal put it, with no jump in it or in its rate. */
	private static final class Course {
		double goal;
		/** On a straight line to the goal, and the ticks left on it. */
		double line;
		int left;
		double value;
		double rate;
		double valueBefore;
		double rateBefore;

		void to(double goal) {
			this.goal = goal;
			left = REACHED;
		}

		/** The short way round. */
		void toAngle(double angle) {
			to(line + Math.IEEEremainder(angle - line, 2 * Math.PI));
		}

		void jump(double to) {
			line = to;
			left = 0;
			goal = to;
			value = to;
			valueBefore = to;
			rate = 0;
			rateBefore = 0;
		}

		void tick(double time) {
			line = left > 0 ? line + (goal - line) / left-- : goal;
			valueBefore = value;
			rateBefore = rate;
			// Critically damped, with the damping implicit so that it cannot swing.
			double quick = 1 / time;
			rate = (rate + quick * quick * (line - value) * TICK) / (1 + 2 * quick * TICK + quick * quick * TICK * TICK);
			value += rate * TICK;
		}

		/** Between the tick before and now, along the curve that has both their rates. */
		double at(double part) {
			double late = part * part * (3 - 2 * part);
			return valueBefore + (value - valueBefore) * late
					+ TICK * part * (1 - part) * ((1 - part) * rateBefore - part * rate);
		}

		double rateAt(double part) {
			return rateBefore + (rate - rateBefore) * part;
		}
	}
}
