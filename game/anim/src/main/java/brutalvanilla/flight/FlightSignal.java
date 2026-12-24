package brutalvanilla.flight;

/**
 * What the watchers of a flying bird are told of its {@link Flyer}, packed into a {@code long} so that one number is
 * sent: how it holds itself and how hard it works. Where it is they know from its position. 0 is a bird that does not
 * fly. Finer than an eye can tell, so what is drawn from it needs only to be smoothed over the time between two signals.
 */
public final class FlightSignal {
	/** Not flying. */
	public static final long NONE = 0;

	private static final double FULL_CIRCLE = 2 * Math.PI;
	private static final double RIGHT_ANGLE = Math.PI / 2;
	/** Most of a speed over the stalling speed that is told apart. */
	private static final double FASTEST = 8;
	private static final double STEEPEST_STRAIN = 2;

	/** Its parts from the lowest bit up; the one above them all says that it flies. */
	private enum Field {
		HEADING(12), BANK(9), CLIMB(8), SPEED(7), POWER(6), STRAIN(6), FLARE(5), TUCK(5), STALL(4);

		final int bits;
		int shift;

		Field(int bits) {
			this.bits = bits;
		}

		static {
			int shift = 0;
			for (Field field : values()) {
				field.shift = shift;
				shift += field.bits;
			}
		}

		long steps() {
			return (1L << bits) - 1;
		}

		/** A share from 0 to 1 in its place. */
		long of(double share) {
			return Math.round(Math.clamp(share, 0, 1) * steps()) << shift;
		}

		double in(long signal) {
			return (double) (signal >>> shift & steps()) / steps();
		}
	}

	private static final long FLYING = 1L << 63;

	private FlightSignal() {
	}

	public static long of(Flyer flyer) {
		double heading = flyer.heading() / FULL_CIRCLE;
		return FLYING | Field.HEADING.of(heading - Math.floor(heading))
				| Field.BANK.of(flyer.bank() / (2 * RIGHT_ANGLE) + 0.5)
				| Field.CLIMB.of(flyer.climb() / (2 * RIGHT_ANGLE) + 0.5)
				| Field.SPEED.of(flyer.speed() / flyer.frame().stall() / FASTEST)
				| Field.POWER.of(flyer.power())
				| Field.STRAIN.of(flyer.strain() / STEEPEST_STRAIN)
				| Field.FLARE.of(flyer.flare())
				| Field.TUCK.of(flyer.tuck())
				| Field.STALL.of(flyer.stall());
	}

	/**
	 * Of a winged animal that falls and beats its wings as hard as it can to slow down, its body tipped up. No
	 * {@link Flyer} moves it.
	 *
	 * @param heading radians as Minecraft's yaw
	 */
	public static long fluttering(double heading) {
		double turns = heading / FULL_CIRCLE;
		return FLYING | Field.HEADING.of(turns - Math.floor(turns)) | Field.BANK.of(0.5) | Field.CLIMB.of(0.5)
				| Field.POWER.of(1) | Field.STRAIN.of(1 / STEEPEST_STRAIN);
	}

	/** Radians, 0 to a full circle. */
	static double heading(long signal) {
		return Field.HEADING.in(signal) * FULL_CIRCLE;
	}

	static double bank(long signal) {
		return (Field.BANK.in(signal) - 0.5) * 2 * RIGHT_ANGLE;
	}

	static double climb(long signal) {
		return (Field.CLIMB.in(signal) - 0.5) * 2 * RIGHT_ANGLE;
	}

	/** Airspeed as a multiple of the stalling speed. */
	static double speed(long signal) {
		return Field.SPEED.in(signal) * FASTEST;
	}

	static double power(long signal) {
		return Field.POWER.in(signal);
	}

	static double strain(long signal) {
		return Field.STRAIN.in(signal) * STEEPEST_STRAIN;
	}

	static double flare(long signal) {
		return Field.FLARE.in(signal);
	}

	static double tuck(long signal) {
		return Field.TUCK.in(signal);
	}

	static double stall(long signal) {
		return Field.STALL.in(signal);
	}
}
