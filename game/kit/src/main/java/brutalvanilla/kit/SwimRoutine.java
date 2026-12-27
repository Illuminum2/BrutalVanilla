package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The basic choices of an animal that lives in the water (#448): wander inside its {@code stay_in} zones, swim to a
 * source found there and feed on it, rest where it swims or at its place on land ({@link Ashore}), and head back when
 * it finds itself out of its zones with no rest due. It never looks at the world: the zone it is in, the food it sees,
 * whether water and its rest place are in reach and whether its rest window is open are inputs, and {@link
 * #wanderTarget} asks the caller for the zone at a point.
 *
 * <p>Feeding reuses {@link GroundFood}, so a source counts only in its own zones as the diet narrows them. Rest follows
 * the plan's {@code starts}: tiredness alone, tiredness and a time ({@code all}), or either ({@code any}, owner's
 * decision on #375). While a time window asks for rest, rest comes before ordinary hunger; otherwise the stronger drive
 * wins, as in {@link GroundPlan#choose}.
 *
 * <p>Not here: movement and gait timing (the integration moves it at {@code profile.moves.swim}), any other {@code change_mode} than {@link HaulOut}, threats ({@link
 * SwimThreats}) and deep-water depth.
 *
 * @param airBelow the share of its breath below which it comes up ({@code surface}'s {@code air_below}); 0 for a plan
 *                 without one, which stays at the surface; {@link #GILLS} for a fish
 * @param breathe  the clip of its breath up there, {@code surface}'s {@code breathe}; null without one
 * @param follow   its {@code follow_group}, swum at its wander's speed, and walked on land by one that goes ashore; null without one
 * @param feed     null for a swimmer whose only food is what it kills (the crocodile's): its {@link WaterHuntDriver}
 *                 feeds it, and this routine never chooses to feed
 * @param pastimes in plan order ({@link GroundPastimes}): at the surface, or at its rest's place on land
 * @param calls    its {@code call}s ({@link SwimCalls})
 * @param stroll   its wander on land, for one that is idle there (the otter's {@code walk_bank}); null without one, which
 *                 heads back to the water
 * @param urged    what a seasonal urge takes it ashore for (the green sea turtle's nest); null without one
 * @param young    its young's size and whom they swim after; null for young that do as the grown
 * @param tempt    the item ids that draw it after a player who holds one, none for most
 */
public record SwimRoutine(Set<String> stayIn, double range, @Nullable Feed feed, Rest rest, double airBelow,
		@Nullable String breathe, GroundPlan.@Nullable Follow follow, List<GroundPlan.Pastime> pastimes,
		List<SwimCalls.Own> calls, GroundPlan.@Nullable Wander stroll, @Nullable Urged urged,
		GroundPlan.@Nullable Young young, List<String> tempt, GroundPlan.@Nullable Duration pause) {
	/** The {@code airBelow} of a plan with {@code surface = false}: it stays under with its whole body and needs no air. */
	public static final double GILLS = -1;

	private static final int TRIES = 16;
	private static final double CLIMB = 4;

	/**
	 * A feed behaviour on a source found in water, with its {@code hunger_above}.
	 *
	 * @param strike the clip that ends its hold for a {@code wait_and_strike} (the pike's), whose action is the wait;
	 *               null for a feed
	 * @param preyWithin its {@code not prey_within}: with prey this near it does not start to feed, as it hunts; 0 for none
	 */
	public record Feed(Action action, GroundFood food, GroundFood.Source source, double hungerAbove,
			@Nullable String strike, double preyWithin) {
		public Feed(Action action, GroundFood food, GroundFood.Source source, double hungerAbove, @Nullable String strike) {
			this(action, food, source, hungerAbove, strike, 0);
		}

		public Feed(Action action, GroundFood food, GroundFood.Source source, double hungerAbove) {
			this(action, food, source, hungerAbove, null);
		}
	}

	/** How a rest's {@code starts} combines {@code tired_above} with a time of day. */
	public enum RestRule {
		/** Only {@code tired_above}. */
		TIRED_ONLY,
		/** {@code all}: tired and in its window. */
		TIRED_AND_WINDOW,
		/** {@code any}: tired or in its window. */
		TIRED_OR_WINDOW;

		public boolean due(boolean tired, boolean window) {
			return switch (this) {
				case TIRED_ONLY -> tired;
				case TIRED_AND_WINDOW -> tired && window;
				case TIRED_OR_WINDOW -> tired || window;
			};
		}
	}

	/**
	 * A rest with its {@code tired_above} and rule.
	 *
	 * @param ashore   null when it rests in the water
	 * @param hurry    how a hit gets it up, its {@code wake}: hurried out of its clip, or let go of it
	 * @param recovery how long a hit then keeps it from resting again, null where nothing does
	 */
	public record Rest(Action action, double tiredAbove, RestRule rule, @Nullable Ashore ashore, boolean hurry,
			GroundPlan.@Nullable Recovery recovery) {
		/** For a plan without a rest, such as the orca's: never due, as tiredness goes no higher than 1. */
		public static final Rest NONE = new Rest(new Action("rest", "rest", new GroundPlan.Duration(1, 1)), 1,
				RestRule.TIRED_ONLY, null);

		public Rest(Action action, double tiredAbove, RestRule rule, @Nullable Ashore ashore) {
			this(action, tiredAbove, rule, ashore, false, null);
		}
	}

	/**
	 * A plan's {@code change_mode} from the water {@code into} the ground: the clip it plays at the shore, and how tired
	 * it leaves the water for it, no more than its rest needs.
	 */
	public record HaulOut(String name, String clip, double tiredAbove) {}

	/**
	 * A rest's place on land ({@code at = bank}, {@code den}, {@code burrow}), or any ground for a rest that only asks
	 * to be out of the water and has a {@link HaulOut} to get there.
	 *
	 * @param walk blocks per second on the way there and back over land, its {@code profile.moves.ground} walk
	 */
	public record Ashore(GroundRestPlace at, float walk, @Nullable HaulOut haulOut) {
		public Ashore(GroundRestPlace at, float walk) {
			this(at, walk, null);
		}

		public Ashore {
			if (at.place() == null && haulOut == null) {
				throw new IllegalArgumentException("rest.at: expected a place on land or a way to haul out");
			}
			if (!(walk > 0)) {
				throw new IllegalArgumentException("profile.moves.ground.walk: expected blocks per second > 0, got " + walk);
			}
		}

		/** The place for the review: {@code bank}, or {@code land} for any ground. */
		String name() {
			return at.place() == null ? "land" : at.place();
		}

		/** The way there for the review: {@code to its bank}, or {@code to land}. */
		String way() {
			return at.place() == null ? "to land" : "to its " + at.place();
		}
	}

	/**
	 * A pastime at a place on land that waits for an urge ({@code urge_above}), which rises in its seasons only. The urge
	 * is a need: unlike other pastimes it comes before rest and food.
	 *
	 * @param pastime its place and its other {@code starts}
	 * @param walk    blocks per second over land, its {@code profile.moves.ground} walk
	 */
	public record Urged(GroundPlan.Pastime pastime, GroundSeason season, double above, float walk) {
		public Urged {
			if (pastime.at().place() == null) {
				throw new IllegalArgumentException("pastime.at: expected a place on land");
			}
			if (!(above >= 0 && above < 1)) {
				throw new IllegalArgumentException("starts.urge_above: expected 0 to below 1, got " + above);
			}
			if (!(walk > 0)) {
				throw new IllegalArgumentException("profile.moves.ground.walk: expected blocks per second > 0, got " + walk);
			}
		}
	}

	/** Where its rest place on land is, as the caller sees it. */
	public enum Place { HERE, IN_REACH, NONE }

	/**
	 * {@code FOLLOW} is the driver's own, before any other: only it sees the group. So are {@code PASTIME}, in place of an
	 * idle wander ({@link GroundPastimes}), {@code CALL} ({@link SwimCalls}), {@code STROLL}, on land in place of an idle
	 * way back to the water, and {@code TO_BED}, down to the floor it sleeps on.
	 */
	public enum Choice { RETURN, ASHORE, TO_FOOD, FEED, REST, WANDER, FOLLOW, COME, PASTIME, CALL, STROLL, TEMPT, TO_BED, SEEK }

	/** The choice, null when there is nothing it can do; the action for a feed or rest; {@code reason} for the review. */
	public record Decision(@Nullable Choice choice, @Nullable Action action, String reason) {}

	/** The zone at a block position, as {@code style/places.toml} names zones. */
	@FunctionalInterface
	public interface ZoneAt {
		String zone(double x, double y, double z);
	}

	/** One without calls. */
	public SwimRoutine(Set<String> stayIn, double range, @Nullable Feed feed, Rest rest, double airBelow, @Nullable String breathe,
			GroundPlan.@Nullable Follow follow, List<GroundPlan.Pastime> pastimes) {
		this(stayIn, range, feed, rest, airBelow, breathe, follow, pastimes, List.of());
	}

	/** One that never dives. */
	public SwimRoutine(Set<String> stayIn, double range, @Nullable Feed feed, Rest rest) {
		this(stayIn, range, feed, rest, 0);
	}

	/** One with no clip for its breath that follows no group. */
	public SwimRoutine(Set<String> stayIn, double range, @Nullable Feed feed, Rest rest, double airBelow) {
		this(stayIn, range, feed, rest, airBelow, null, null);
	}

	/** One without pastimes. */
	public SwimRoutine(Set<String> stayIn, double range, @Nullable Feed feed, Rest rest, double airBelow, @Nullable String breathe,
			GroundPlan.@Nullable Follow follow) {
		this(stayIn, range, feed, rest, airBelow, breathe, follow, List.of());
	}

	/** One that does not wander on land and has no seasonal urge. */
	public SwimRoutine(Set<String> stayIn, double range, @Nullable Feed feed, Rest rest, double airBelow, @Nullable String breathe,
			GroundPlan.@Nullable Follow follow, List<GroundPlan.Pastime> pastimes, List<SwimCalls.Own> calls) {
		this(stayIn, range, feed, rest, airBelow, breathe, follow, pastimes, calls, null, null, null, List.of(), null);
	}

	/** The same with a wander on land. */
	public SwimRoutine strolling(GroundPlan.Wander stroll) {
		return new SwimRoutine(stayIn, range, feed, rest, airBelow, breathe, follow, pastimes, calls, stroll, urged, young, tempt, pause);
	}

	/** This routine, whose animal also goes ashore when its urge asks for it. */
	public SwimRoutine with(Urged urged) {
		return new SwimRoutine(stayIn, range, feed, rest, airBelow, breathe, follow, pastimes, calls, stroll, urged, young, tempt, pause);
	}

	/** This routine with its young's part. */
	public SwimRoutine with(GroundPlan.Young young) {
		return new SwimRoutine(stayIn, range, feed, rest, airBelow, breathe, follow, pastimes, calls, stroll, urged, young, tempt, pause);
	}

	/** This routine, whose animal follows a player holding one of these items ({@link Tempt}). */
	public SwimRoutine tempting(List<String> tempt) {
		return new SwimRoutine(stayIn, range, feed, rest, airBelow, breathe, follow, pastimes, calls, stroll, urged, young, tempt, pause);
	}

	/** This routine, whose animal floats still this long between two wanders. */
	public SwimRoutine pausing(GroundPlan.Duration pause) {
		return new SwimRoutine(stayIn, range, feed, rest, airBelow, breathe, follow, pastimes, calls, stroll, urged, young, tempt, pause);
	}

	public SwimRoutine {
		if (stayIn.isEmpty()) {
			throw new IllegalArgumentException("wander.stay_in: expected at least one zone");
		}
		if (!(range > 0)) {
			throw new IllegalArgumentException("wander.range: expected blocks > 0, got " + range);
		}
		if (!(airBelow >= 0 && airBelow < 1 || airBelow == GILLS)) {
			throw new IllegalArgumentException("surface.starts.air_below: expected a share of its breath, got " + airBelow);
		}
		stayIn = Set.copyOf(stayIn);
		pastimes = List.copyOf(pastimes);
		calls = List.copyOf(calls);
		tempt = List.copyOf(tempt);
	}

	/** Whether it goes below the surface, as its plan says when it comes up to breathe or that it never does. */
	public boolean dives() {
		return airBelow != 0;
	}

	/** Whether it is a fish, which never comes up for air. */
	public boolean gills() {
		return airBelow == GILLS;
	}

	/**
	 * Whether it wants to be at its rest place on land, as rest is due or it is tired enough to haul out: only then does
	 * {@code place} matter to the choices below.
	 */
	public boolean seeksPlace(double tired, boolean window) {
		return rest.ashore != null && (rest.rule.due(tired > rest.tiredAbove, window)
				|| rest.ashore.haulOut != null && tired > rest.ashore.haulOut.tiredAbove);
	}

	/**
	 * Whether it would swim to food elsewhere: hungry in one of its zones with none under it. Only then does
	 * {@code foodInReach} matter to the choices below.
	 */
	public boolean seeksFood(double hunger, String zone, List<GroundFood.Observation> seen) {
		return feed != null && stayIn.contains(zone) && hunger > feed.hungerAbove && !eats(zone, seen);
	}

	/** Whether it may eat what is seen in that zone. */
	public boolean eats(String zone, List<GroundFood.Observation> seen) {
		return feed != null && stayIn.contains(zone) && feed.food.decide(feed.source, zone, seen).eligible();
	}

	/** The next choice with no food elsewhere in reach. */
	public Decision choose(double hunger, double tired, boolean window, String zone, List<GroundFood.Observation> seen,
			boolean waterInReach, Place place) {
		return choose(hunger, tired, window, zone, seen, waterInReach, place, false);
	}

	/**
	 * The next choice when idle.
	 *
	 * @param window       its rest's time of day holds now (ignored for {@link RestRule#TIRED_ONLY})
	 * @param zone         the zone it is in
	 * @param seen         food observed where it is
	 * @param waterInReach one of its {@code stay_in} zones can be reached from here
	 * @param place        its rest place on land; ignored for a rest in the water
	 * @param foodInReach  food it may eat lies elsewhere, where it can swim to
	 */
	public Decision choose(double hunger, double tired, boolean window, String zone, List<GroundFood.Observation> seen,
			boolean waterInReach, Place place, boolean foodInReach) {
		boolean swims = stayIn.contains(zone);
		var food = feed == null ? null : feed.food.decide(feed.source, zone, seen);
		boolean feeds = food != null && swims && hunger > feed.hungerAbove && food.eligible();
		boolean toFood = foodInReach && seeksFood(hunger, zone, seen);
		if ((swims || rest.ashore != null) && restFirst(hunger, tired, window, true, feeds || toFood, place)) {
			String why = window && rest.rule != RestRule.TIRED_ONLY ? "rest time" : "tired";
			if (rest.ashore != null && place == Place.IN_REACH) {
				return new Decision(Choice.ASHORE, null, why + ", going " + rest.ashore.way());
			}
			return rest.rule.due(tired > rest.tiredAbove, window) ? new Decision(Choice.REST, rest.action, why)
					: new Decision(null, null, "hauled out, not tired enough to sleep");
		}
		if (!swims) {
			return waterInReach ? new Decision(Choice.RETURN, null, "out of the water (" + zone + "): back")
					: new Decision(Choice.SEEK, null, "out of the water (" + zone + "), no water in reach");
		}
		if (feeds) {
			return new Decision(Choice.FEED, feed.action, "hungry, " + feed.source.name() + " here");
		}
		if (toFood) {
			return new Decision(Choice.TO_FOOD, null, "hungry, going to " + feed.source.name());
		}
		String why = seeksPlace(tired, window) ? "tired, no " + rest.ashore.name() + " in reach"
				: food != null && hunger > feed.hungerAbove ? "hungry, " + food.reason() : "idle";
		return new Decision(Choice.WANDER, null, why);
	}

	/**
	 * Whether a running bout goes on: a feed or a rest in the water never out of its zones, a rest on land never in them,
	 * a feed while its food lasts until rest is due, its place is in reach and tiredness is at least hunger. As on the
	 * ground, a rest place that is gone does not wake it. The rest window decides between bouts, not within one (owner's
	 * rule on #385, as {@link GroundRoutine} lets a meal under way finish).
	 */
	public boolean continues(Choice current, double hunger, double tired, boolean window, String zone,
			List<GroundFood.Observation> seen, Place place) {
		boolean swims = stayIn.contains(zone);
		return switch (current) {
			case FEED -> feed != null && swims && feed.food.decide(feed.source, zone, seen).eligible()
					&& !restFirst(hunger, tired, window, false, true, place);
			case REST -> swims == (rest.ashore == null) && rest.rule.due(tired > rest.tiredAbove, window);
			case RETURN, ASHORE, TO_FOOD, WANDER, FOLLOW, COME, PASTIME, CALL, STROLL, TEMPT, TO_BED, SEEK -> false;
		};
	}

	/**
	 * A point within {@code range} blocks across and a few up or down that lies in one of its zones, or null when none
	 * of a few tries finds one. Each try looks nearer, so it also finds the way about a pool much smaller than its range.
	 */
	public double @Nullable [] wanderTarget(Random random, double x, double y, double z, ZoneAt zoneAt) {
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * 2 * Math.PI;
			double distance = range * (TRIES - i) / TRIES * Math.sqrt(random.nextDouble());
			double tx = x + Math.cos(angle) * distance;
			double tz = z + Math.sin(angle) * distance;
			double ty = y + (random.nextDouble() * 2 - 1) * CLIMB;
			if (stayIn.contains(zoneAt.zone(tx, ty, tz))) {
				return new double[] {tx, ty, tz};
			}
		}
		return null;
	}

	/**
	 * The point farthest from a threat of a few {@link #wanderTarget}s, none of them on the threat's side; null when
	 * there is none, as in a corner.
	 */
	public double @Nullable [] fleeTarget(Random random, double x, double y, double z, double threatX, double threatZ,
			ZoneAt zoneAt) {
		double[] best = null;
		double farthest = 0;
		for (int i = 0; i < TRIES / 2; i++) {
			double[] to = wanderTarget(random, x, y, z, zoneAt);
			if (to == null || (to[0] - x) * (x - threatX) + (to[2] - z) * (z - threatZ) < 0) {
				continue;
			}
			double distance = Math.hypot(to[0] - threatX, to[2] - threatZ);
			if (distance > farthest) {
				best = to;
				farthest = distance;
			}
		}
		return best;
	}

	/**
	 * Whether rest wins over feeding; never with its place on land out of reach. Between bouts an open rest window comes
	 * first and rest wins when it cannot feed; within a meal only {@code tired >= hunger} ends it.
	 */
	private boolean restFirst(double hunger, double tired, boolean window, boolean betweenBouts, boolean feeds,
			Place place) {
		if (rest.ashore == null ? !rest.rule.due(tired > rest.tiredAbove, window)
				: place == Place.NONE || !seeksPlace(tired, window)) {
			return false;
		}
		boolean windowAsks = betweenBouts && window && rest.rule != RestRule.TIRED_ONLY;
		return windowAsks || !feeds || tired >= hunger;
	}
}
