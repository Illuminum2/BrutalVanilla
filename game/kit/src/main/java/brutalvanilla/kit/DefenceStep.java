package brutalvanilla.kit;

/**
 * One command from the last actual stride, in blocks per tick and degrees. The move control accelerates and coasts
 * on its own. This is a conservative approach to the stop, never a request to move a body twice.
 */
record DefenceStep(float yaw, double pace, double toMark, boolean ready) {
	/** Trial limits for a heavy animal. The last two ticks before contact allow no fresh aim. */
	static final double ACCELERATION = 0.045;
	static final double STILL = 0.012;
	private static final float TURN = 6, COMMITTED_TURN = 1.5F;
	static final double PLANT = 0.08;
	/** Residual motion on ordinary ground. */
	private static final double FRICTION = 0.6 * 0.91;
	/** What a change of command can shed in one tick, allowing a tenth for variation in actual motion. */
	private static final double BRAKING = ACCELERATION * (1 - FRICTION) * 0.9;

	/** Minecraft retains more motion and gives the feet less purchase on ice. Forecast from the floor underfoot. */
	record Grip(double drag, double thrust) {
		static final Grip NORMAL = new Grip(FRICTION, 1 - FRICTION);

		static Grip on(double friction) {
			return friction <= 0.6F ? NORMAL
					: new Grip(friction * 0.91, (1 - FRICTION) * Math.pow(0.6 / friction, 3));
		}

		Grip onSlope(double factor) {
			return factor == 1 ? this : new Grip(drag, thrust * factor);
		}

		/** A command is followed by the body's own momentum, even if it is told to stop at once. */
		double coast(double carried, double command) {
			return (carried + thrust * command) / (1 - drag);
		}
	}

	static DefenceStep approach(float yaw, double actual, double dx, double dz, double stop, double top,
			int ticksToHit, boolean running, Grip grip, double carried) {
		double distance = Math.hypot(dx, dz);
		double angle = offset(yaw, dx, dz);
		float facing = turn(yaw, angle, TURN);
		boolean onLine = Math.abs(angle) <= TURN;
		double left = Math.max(0, distance - stop);
		double goal = !onLine ? 0 : running ? top : plant(left, carried, grip);
		double minimum = grip.drag <= FRICTION ? Math.max(0, actual - ACCELERATION) : 0;
		double pace = Math.min(top, Math.clamp(goal, minimum, actual + ACCELERATION));
		double toMark = 0;
		if (running) {
			double speed = actual;
			for (int i = 0; i < ticksToHit; i++) {
				speed = (i == 0 ? carried : speed * grip.drag) + grip.thrust * Math.min(top, speed + ACCELERATION);
				toMark += speed;
			}
		}
		boolean ready = onLine && (running ? left <= toMark : left <= PLANT && actual <= STILL
				&& grip.coast(carried, 0) <= STILL * 2);
		return new DefenceStep(facing, pace, toMark, ready);
	}

	/** Leave enough room after the next stride to brake. Account for the previous stride still carrying the body. */
	private static double plant(double left, double carried, Grip grip) {
		if (left <= PLANT) {
			return 0;
		}
		double next = Math.sqrt(BRAKING * BRAKING + 2 * BRAKING * left) - BRAKING;
		return (Math.min(next, left * (1 - grip.drag)) - carried) / grip.thrust;
	}

	/** Hold the committed distance. A target running towards or past the horn can still evade it. */
	static double strike(double actual, double carried, double left, int remaining, double top, Grip grip) {
		double drift = (1 - Math.pow(grip.drag, remaining)) / (1 - grip.drag);
		double needed = (left - carried * drift) * (1 - grip.drag) / (grip.thrust * (remaining - grip.drag * drift));
		return Math.clamp(needed, 0, Math.min(top, actual + ACCELERATION));
	}

	static float follow(float yaw, double dx, double dz, int remaining) {
		return remaining <= 2 ? yaw : turn(yaw, offset(yaw, dx, dz), COMMITTED_TURN);
	}

	static double offset(float yaw, double dx, double dz) {
		return Math.IEEEremainder(Math.toDegrees(Math.atan2(-dx, dz)) - yaw, 360);
	}

	private static float turn(float yaw, double angle, float limit) {
		return yaw + (float) Math.clamp(angle, -limit, limit);
	}

	/** Review before the remaining lane falls below a stop plus two ticks to choose a new way. */
	static int review(double ahead, double pace) {
		if (pace < STILL) {
			return 10;
		}
		double braking = pace * pace / (2 * BRAKING);
		return Math.clamp((int) Math.floor((ahead - braking) / pace) - 2, 1, 10);
	}
}
