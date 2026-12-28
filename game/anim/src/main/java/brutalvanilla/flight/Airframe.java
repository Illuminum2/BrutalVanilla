package brutalvanilla.flight;

/**
 * What a bird's size means for its flight. Everything is derived from its mass, its wings and the speed it cruises at
 * in the game, and from how long its strength lasts; a new bird is six numbers and a style.
 *
 * <p>The game slows animals down ({@code [speed]} in style/profile.toml), so the real cruise and stalling speeds are
 * worked out first and scaled together: the ratio of the two, which decides how tightly a bird turns and how slowly it
 * lands, stays the real one. Beats slow down with the speed, as they do for birds that fly alike at another scale, but
 * only so far: a bird that cruises well below the best speed of its wings has to beat all the same.
 *
 * @param span wing tip to wing tip in blocks, as drawn
 * @param cruise the speed of its flattest glide
 * @param stall the slowest speed at which spread, still wings carry its weight
 * @param glideRatio blocks forward for each block down in a glide at its cruise
 * @param beatRate beats per second at full power
 * @param beatLift the lift full beats add to that of the airspeed, as a share of the lift at stalling speed
 * @param climbPower the height per second its muscles could lift its weight, at full power
 * @param burst seconds it can give full power, rested
 * @param sustained the share of full power it can hold for as long as it likes
 * @param style how it shares its work between beats and glides
 */
public record Airframe(double span, double cruise, double stall, double glideRatio, double beatRate, double beatLift,
		double climbPower, double burst, double sustained, Style style) {

	/** Minecraft's own fall is three times as fast; a bird's arcs look right with the real one. */
	public static final double GRAVITY = 9.81;

	/** Density of air at sea level, kg/m3. */
	private static final double AIR = 1.225;
	/** Largest lift coefficient of a spread bird's wing in steady flight (Pennycuick 2008: about 1.6). */
	private static final double MAX_LIFT = 1.6;
	/** The most thrust of its beats, as a share of the weight (estimate). */
	private static final double MOST_THRUST = 0.65;
	/** Drag of the wings' own surface (Pennycuick 2008: 0.014). */
	private static final double WING_DRAG = 0.014;
	/** Drag coefficient of a streamlined body on its frontal area (Pennycuick 2008: 0.1). */
	private static final double BODY_DRAG = 0.1;
	/** How much worse than ideal the wing's lift is spread along the span (Pennycuick 2008: 1.1). */
	private static final double SPAN_LOSS = 1.1;
	/** Flight muscle's share of the body's mass (Greenewalt 1962: about 0.17). */
	private static final double MUSCLE = 0.17;
	/** Work of a kilogram of muscle in one full contraction, J/kg (Pennycuick and Rezende 1984: up to 57). */
	private static final double MUSCLE_WORK = 57;
	/** Share of the muscles' work that becomes thrust (estimate). */
	private static final double PROPULSION = 0.85;
	/** A full beat's sweep from top to bottom, radians (estimate: 90 degrees). */
	private static final double SWEEP = Math.PI / 2;
	/** The most its beats are slowed down with its speed (estimate). */
	private static final double SLOWEST_BEATS = 0.55;
	/** Where along the half wing its mean lift acts (estimate). */
	private static final double LIFT_ARM = 0.55;

	/** How a bird shares its work between beats and glides, where the physics leave it the choice. */
	public enum Style {
		/** Beats steadily, only as deep as it needs: herons, ducks, crows. */
		FLAPPER(0, 0, 1, 0, SWEEP),
		/** A few firm beats, then a glide until the speed is gone: eagles, vultures, gulls. */
		SOARER(0.1, 0.45, 1, 0, SWEEP),
		/** Bursts up steeply, then whirring beats with glides between them, faster than its flattest glide: gamebirds. */
		BURSTER(0.1, 0.5, 1.8, Math.toRadians(50), 1.4 * SWEEP);

		/** How far the speed may fall below the wanted one before it beats, as a share of it. */
		final double slack;
		/** The least power of a beat, as a share of full power. */
		final double leastBeat;
		/** Its drag at its cruise, in times that of its flattest glide (estimate). */
		final double haste;
		/** How steeply it starts from the ground, as far as its strength goes: 0 for one that wins speed first (estimate). */
		final double bursts;
		/** The angle its wings beat through at full power: nearly a half circle for a gamebird starting. */
		final double sweep;

		Style(double slack, double leastBeat, double haste, double bursts, double sweep) {
			this.slack = slack;
			this.leastBeat = leastBeat;
			this.haste = haste;
			this.bursts = bursts;
			this.sweep = sweep;
		}
	}

	/**
	 * A bird's numbers from its measurements.
	 *
	 * @param mass kg
	 * @param span wing span in m
	 * @param area area of both wings and the body between them in m2
	 * @param cruise the speed it cruises at in the game, blocks per second
	 * @param burst seconds it can give full power, rested
	 * @param stamina the power it can hold after that, as a multiple of what level flight at its cruise takes
	 */
	public static Airframe of(double mass, double span, double area, double cruise, double burst, double stamina,
			Style style) {
		double loading = mass * GRAVITY / area;
		double bodyArea = 0.00813 * Math.pow(mass, 0.666);
		double profile = WING_DRAG + BODY_DRAG * bodyArea / area;
		double induced = SPAN_LOSS * area / (Math.PI * span * span);

		// The flattest glide is where the two kinds of drag are equal.
		double glideLift = Math.sqrt(profile / induced);
		double realCruise = Math.sqrt(2 * loading / (AIR * glideLift));
		double realStall = Math.sqrt(2 * loading / (AIR * MAX_LIFT));
		// Pennycuick 1990, from the beats of 47 species.
		double realRate = Math.pow(mass, 3.0 / 8) * Math.sqrt(GRAVITY) * Math.pow(span, -23.0 / 24)
				* Math.pow(area, -1.0 / 3) * Math.pow(AIR, -3.0 / 8);

		double wingSpeed = Math.PI / Math.sqrt(2) * realRate * style.sweep * LIFT_ARM * span / 2;
		double scale = cruise / realCruise;
		double glideRatio = glideLift / (2 * profile) / style.haste;
		double climbPower = MUSCLE * MUSCLE_WORK * realRate * PROPULSION / GRAVITY;
		return new Airframe(span, cruise, realStall * scale, glideRatio, realRate * Math.max(scale, SLOWEST_BEATS),
				square(wingSpeed / realStall), climbPower, burst,
				Math.min(1, stamina * levelPower(cruise, glideRatio, climbPower)), style);
	}

	/** Drag as a share of the weight, wings spread and still, at an airspeed and a load on the wings. */
	double drag(double speed, double load, double beating) {
		double inflow = square(speed) + square(stall) * beatLift * beating;
		double profile = square(speed / cruise);
		double induced = square(load * cruise) / Math.max(inflow, square(0.3 * stall));
		return (profile + induced) / (2 * glideRatio);
	}

	/**
	 * Thrust as a share of the weight that a share of full power gives. The slower the bird, the more of the beat goes into
	 * holding it up, so there is a most that drives it on: no bird here climbs straight up on its wings.
	 */
	double thrust(double speed, double power) {
		return power * fullThrust(speed, climbPower);
	}

	private static double fullThrust(double speed, double climbPower) {
		return climbPower / Math.max(speed, climbPower / MOST_THRUST);
	}

	/** The share of full power that level flight at its cruise takes. */
	double levelPower() {
		return levelPower(cruise, glideRatio, climbPower);
	}

	private static double levelPower(double cruise, double glideRatio, double climbPower) {
		return 1 / glideRatio / fullThrust(cruise, climbPower);
	}

	/** Beats per second at a share of full power. */
	double beatRate(double power) {
		return beatRate * (0.85 + 0.15 * power);
	}

	/** Seconds a roll or a pitch takes to follow the bird's will: the bigger, the slower (estimate). */
	double ease() {
		return 0.16 * Math.sqrt(span);
	}

	static double square(double value) {
		return value * value;
	}
}
