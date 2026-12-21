package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The basic choices of an animal that lives in the water (#448): wander inside its {@code stay_in} zones, feed on a
 * source found there, rest where it swims, and head back when it finds itself out of its zones. It never looks at the
 * world: the zone it is in, the food it sees, whether water is in reach and whether its rest window is open are inputs,
 * and {@link #wanderTarget} asks the caller for the zone at a point.
 *
 * <p>Feeding reuses {@link GroundFood}, so a source counts only in its own zones as the diet narrows them. Rest follows
 * the plan's {@code starts}: tiredness alone, tiredness and a time ({@code all}), or either ({@code any}, owner's
 * decision on #375). While a time window asks for rest, rest comes before ordinary hunger; otherwise the stronger drive
 * wins, as in {@link GroundPlan#choose}.
 *
 * <p>Not here: movement and gait timing (the integration moves it at {@code profile.moves.swim}), breathing
 * ({@code surface}, {@code air_below}), rest at a place on land ({@code at = bank}, {@code burrow}, {@code den}: listed
 * by {@link #deferred()}), hauling out ({@code change_mode}), threats in water and deep-water depth.
 */
public record SwimRoutine(Set<String> stayIn, double range, Feed feed, Rest rest) {
	private static final int TRIES = 16;
	private static final double CLIMB = 4;

	/** A feed behaviour on a source found in water, with its {@code hunger_above}. */
	public record Feed(Action action, GroundFood food, GroundFood.Source source, double hungerAbove) {}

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

	/** A rest with its {@code tired_above}, rule and place ({@code at}); a place is not supported yet. */
	public record Rest(Action action, double tiredAbove, RestRule rule, @Nullable String at) {}

	public enum Choice { RETURN, FEED, REST, WANDER }

	/** The choice, null when there is nothing it can do; the action for a feed or rest; {@code reason} for the review. */
	public record Decision(@Nullable Choice choice, @Nullable Action action, String reason) {}

	/** The zone at a block position, as {@code style/places.toml} names zones. */
	@FunctionalInterface
	public interface ZoneAt {
		String zone(double x, double y, double z);
	}

	public SwimRoutine {
		if (stayIn.isEmpty()) {
			throw new IllegalArgumentException("wander.stay_in: expected at least one zone");
		}
		if (!(range > 0)) {
			throw new IllegalArgumentException("wander.range: expected blocks > 0, got " + range);
		}
		stayIn = Set.copyOf(stayIn);
	}

	/** What the plan has that this routine does not play, by key. */
	public List<String> deferred() {
		return rest.at == null ? List.of() : List.of(restAt() + ": needs leaving the water");
	}

	/**
	 * The next choice when idle.
	 *
	 * @param window       its rest's time of day holds now (ignored for {@link RestRule#TIRED_ONLY})
	 * @param zone         the zone it is in
	 * @param seen         food observed where it is
	 * @param waterInReach one of its {@code stay_in} zones can be reached from here
	 */
	public Decision choose(double hunger, double tired, boolean window, String zone, List<GroundFood.Observation> seen,
			boolean waterInReach) {
		if (!stayIn.contains(zone)) {
			return waterInReach ? new Decision(Choice.RETURN, null, "out of the water (" + zone + "): back")
					: new Decision(null, null, "out of the water (" + zone + "), no water in reach");
		}
		var food = feed.food.decide(feed.source, zone, seen);
		boolean feeds = hunger > feed.hungerAbove && food.eligible();
		if (restFirst(hunger, tired, window, true, feeds)) {
			return new Decision(Choice.REST, rest.action, window && rest.rule != RestRule.TIRED_ONLY
					? "rest time" : "tired");
		}
		if (feeds) {
			return new Decision(Choice.FEED, feed.action, "hungry, " + feed.source.name() + " here");
		}
		String why = rest.at != null && tired > rest.tiredAbove ? "tired, " + restAt() + " deferred"
				: hunger > feed.hungerAbove ? "hungry, " + food.reason() : "idle";
		return new Decision(Choice.WANDER, null, why);
	}

	/**
	 * Whether a running bout goes on: never out of its zones, a feed while its food lasts until rest is due and
	 * tiredness is at least hunger. The rest window decides between bouts, not within one (owner's rule on #385, as
	 * {@link GroundRoutine} lets a meal under way finish).
	 */
	public boolean continues(Choice current, double hunger, double tired, boolean window, String zone,
			List<GroundFood.Observation> seen) {
		if (!stayIn.contains(zone)) {
			return false;
		}
		return switch (current) {
			case FEED -> feed.food.decide(feed.source, zone, seen).eligible()
					&& !restFirst(hunger, tired, window, false, true);
			case REST -> rest.at == null && rest.rule.due(tired > rest.tiredAbove, window);
			case RETURN, WANDER -> false;
		};
	}

	/**
	 * A point within {@code range} blocks across and a few up or down that lies in one of its zones, or null when none
	 * of a few tries finds one.
	 */
	public double @Nullable [] wanderTarget(Random random, double x, double y, double z, ZoneAt zoneAt) {
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * 2 * Math.PI;
			double distance = range * Math.sqrt(random.nextDouble());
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
	 * Whether rest wins over feeding. Between bouts an open rest window comes first and rest wins when it cannot feed;
	 * within a meal only {@code tired >= hunger} ends it.
	 */
	private boolean restFirst(double hunger, double tired, boolean window, boolean betweenBouts, boolean feeds) {
		if (rest.at != null || !rest.rule.due(tired > rest.tiredAbove, window)) {
			return false;
		}
		boolean windowAsks = betweenBouts && window && rest.rule != RestRule.TIRED_ONLY;
		return windowAsks || !feeds || tired >= hunger;
	}

	private String restAt() {
		return rest.action.name() + ".at = " + rest.at;
	}
}
