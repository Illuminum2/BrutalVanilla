package brutalvanilla.kit;

import brutalvanilla.kit.GroundPastimes.NearPlace;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * When a threat response's plan lets it start ({@code starts}, #385): any of these alternatives, each with every test in
 * it. {@link #strength} says how specific the one that holds is, which decides between a flee and a warn or defend that
 * could both run (the owner on #385): each test counts one, {@code hurt} and {@code threat_stays} two, as they already
 * imply a near threat. Compiled by {@code tools/threat_start.py}; only a place is looked for in the world, and only once
 * every test before it holds.
 */
public record ThreatStart(List<List<Test>> any) {
	/** What {@code group_state} alone counts: the flight a member of its group shows it ({@link HerdEscape}). */
	public static final int GROUP_STATE = 1;

	public ThreatStart {
		any = any.stream().map(List::copyOf).toList();
	}

	/**
	 * What an animal knows of its threat.
	 *
	 * @param distance   blocks to the threat, infinite with none
	 * @param sinceHurt  ticks since a hit no response has answered yet
	 * @param warned     a warning ran its full hold at this threat, which has not left the warning distance since
	 * @param stayed     ticks the threat has stayed since that warning
	 * @param fear       0 to 1
	 * @param threatMass kilograms, 0 with no threat
	 * @param aerial     the threat is in the air
	 * @param withYoung  young follow the animal or ride on it
	 * @param member     blocks to the nearest member of its group, infinite with none
	 * @param alerted    its alert ran until now
	 * @param inWater    it is in water deeper than it stands ({@code in_zone = "water"})
	 * @param distress   the threat hurt a member of its group a moment ago
	 * @param near       whether a place of a kind is within some blocks
	 * @param ownMass    its own kilograms in the form it has, 0 where only its plan's grown main form is known
	 * @param mayStand   it may warn and defend at all, which some young may not ({@link GroundPlan.Young.Stand})
	 */
	public record Facts(double distance, int sinceHurt, boolean warned, int stayed, double fear, double threatMass,
			boolean aerial, boolean withYoung, double member, boolean alerted, boolean inWater, boolean distress,
			NearPlace near, double ownMass, boolean mayStand) {
		/** For an animal that may stand its ground. */
		public Facts(double distance, int sinceHurt, boolean warned, int stayed, double fear, double threatMass,
				boolean aerial, boolean withYoung, double member, boolean alerted, boolean inWater, boolean distress,
				NearPlace near, double ownMass) {
			this(distance, sinceHurt, warned, stayed, fear, threatMass, aerial, withYoung, member, alerted, inWater,
					distress, near, ownMass, true);
		}

		/** For an animal that weighs what its plan's main form does. */
		public Facts(double distance, int sinceHurt, boolean warned, int stayed, double fear, double threatMass,
				boolean aerial, boolean withYoung, double member, boolean alerted, boolean inWater, boolean distress,
				NearPlace near) {
			this(distance, sinceHurt, warned, stayed, fear, threatMass, aerial, withYoung, member, alerted, inWater,
					distress, near, 0);
		}

		/** For an animal whose group is not hurt, with no place near. */
		public Facts(double distance, int sinceHurt, boolean warned, int stayed, double fear, double threatMass,
				boolean aerial, boolean withYoung, double member, boolean alerted, boolean inWater) {
			this(distance, sinceHurt, warned, stayed, fear, threatMass, aerial, withYoung, member, alerted, inWater,
					false, (place, blocks) -> false);
		}

		/** For an animal on land. */
		public Facts(double distance, int sinceHurt, boolean warned, int stayed, double fear, double threatMass,
				boolean aerial, boolean withYoung, double member, boolean alerted) {
			this(distance, sinceHurt, warned, stayed, fear, threatMass, aerial, withYoung, member, alerted, false);
		}

		/** For an animal that was not watching. */
		public Facts(double distance, int sinceHurt, boolean warned, int stayed, double fear, double threatMass,
				boolean aerial, boolean withYoung, double member) {
			this(distance, sinceHurt, warned, stayed, fear, threatMass, aerial, withYoung, member, false);
		}

		/** What the plans that test only distance, hits and staying need. */
		public Facts(double distance, int sinceHurt, boolean warned, int stayed) {
			this(distance, sinceHurt, warned, stayed, 0, 0, false, false, Double.POSITIVE_INFINITY);
		}

		/** The same with the threat this near. */
		Facts at(double blocks) {
			return new Facts(blocks, sinceHurt, warned, stayed, fear, threatMass, aerial, withYoung, member, alerted,
					inWater, distress, near, ownMass, mayStand);
		}

		public Facts withMayStand(boolean may) {
			return new Facts(distance, sinceHurt, warned, stayed, fear, threatMass, aerial, withYoung, member, alerted,
					inWater, distress, near, ownMass, may);
		}
	}

	public enum Kind { WITHIN, HURT, STAYS, HEAVIER, AERIAL, WITH_YOUNG, FEAR_ABOVE, GROUP_BEYOND, ALERTED, IN_WATER, DISTRESS, NEAR }

	/**
	 * One test of a plan's vocabulary (style/conditions.toml); {@code value} in blocks, ticks, kilograms or fear, and
	 * {@code place} only for {@link Kind#NEAR}.
	 */
	public record Test(Kind kind, double value, boolean negated, @Nullable String place) {
		public Test(Kind kind, double value, boolean negated) {
			this(kind, value, negated, null);
		}

		int weight() {
			return kind == Kind.HURT || kind == Kind.STAYS || kind == Kind.DISTRESS ? 2 : 1;
		}

		boolean holds(Facts f) {
			return negated != switch (kind) {
				case WITHIN -> f.distance <= value;
				case HURT -> f.sinceHurt < value;
				case STAYS -> f.warned && f.stayed >= value;
				case HEAVIER -> f.threatMass > (f.ownMass > 0 ? f.ownMass : value);
				case AERIAL -> f.aerial;
				case WITH_YOUNG -> f.withYoung;
				case FEAR_ABOVE -> f.fear > value;
				case GROUP_BEYOND -> f.member > value;
				case ALERTED -> f.alerted;
				case IN_WATER -> f.inWater;
				case DISTRESS -> f.distress;
				case NEAR -> f.near.within(place, value);
			};
		}
	}

	@SafeVarargs
	public static ThreatStart any(List<Test>... alternatives) {
		return new ThreatStart(List.of(alternatives));
	}

	public static List<Test> all(Test... tests) {
		return List.of(tests);
	}

	public static Test within(double blocks) {
		return new Test(Kind.WITHIN, blocks, false);
	}

	public static Test hurt(int ticks) {
		return new Test(Kind.HURT, ticks, false);
	}

	public static Test stays(int ticks) {
		return new Test(Kind.STAYS, ticks, false);
	}

	/** {@code mass}: its plan's main form's, in kilograms, for an animal that does not say its own ({@link Facts#ownMass}). */
	public static Test heavier(double mass) {
		return new Test(Kind.HEAVIER, mass, false);
	}

	public static Test aerial() {
		return new Test(Kind.AERIAL, 0, false);
	}

	public static Test withYoung() {
		return new Test(Kind.WITH_YOUNG, 0, false);
	}

	public static Test fearAbove(double fear) {
		return new Test(Kind.FEAR_ABOVE, fear, false);
	}

	public static Test groupBeyond(double blocks) {
		return new Test(Kind.GROUP_BEYOND, blocks, false);
	}

	/** {@code after} its alert. */
	public static Test alerted() {
		return new Test(Kind.ALERTED, 0, false);
	}

	/** {@code in_zone = "water"}: the one zone a plan tests that the game itself shows. */
	public static Test inWater() {
		return new Test(Kind.IN_WATER, 0, false);
	}

	/** {@code signal = "distress"}: a member of its group is hurt. */
	public static Test distress() {
		return new Test(Kind.DISTRESS, 0, false);
	}

	/** {@code place_within}; {@code place_beyond} is its negation. */
	public static Test near(String place, double blocks) {
		return new Test(Kind.NEAR, blocks, false, place);
	}

	public static Test not(Test test) {
		return new Test(test.kind, test.value, !test.negated, test.place);
	}

	/** The furthest any alternative reaches, in blocks; 0 without a distance. */
	public double within() {
		return any.stream().flatMap(List::stream).filter(t -> t.kind == Kind.WITHIN && !t.negated)
				.mapToDouble(Test::value).max().orElse(0);
	}

	/** The furthest any alternative that needs young by the animal reaches, in blocks; 0 without one. */
	public double withinForYoung() {
		return any.stream().filter(tests -> tests.stream().anyMatch(t -> t.kind == Kind.WITH_YOUNG && !t.negated))
				.flatMap(List::stream).filter(t -> t.kind == Kind.WITHIN && !t.negated)
				.mapToDouble(Test::value).max().orElse(0);
	}

	/** Whether any alternative tests its group's distress. */
	public boolean hearsDistress() {
		return any.stream().flatMap(List::stream).anyMatch(t -> t.kind == Kind.DISTRESS);
	}

	/** How specific the most specific alternative that holds is, 0 when none does or there is no threat. */
	public int strength(Facts facts) {
		if (facts.distance == Double.POSITIVE_INFINITY) {
			return 0;
		}
		return any.stream().filter(tests -> tests.stream().allMatch(t -> t.holds(facts)))
				.mapToInt(tests -> tests.stream().mapToInt(Test::weight).sum()).max().orElse(0);
	}
}
