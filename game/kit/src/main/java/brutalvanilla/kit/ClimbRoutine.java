package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Feed;
import brutalvanilla.kit.GroundPlan.Recovery;
import brutalvanilla.kit.GroundPlan.Rest;
import brutalvanilla.kit.GroundPlan.Wander;
import brutalvanilla.kit.GroundTime.Phase;
import org.jspecify.annotations.Nullable;

/**
 * The basic choices of an animal that lives in the crowns of trees, such as the brown-throated sloth: feeding, sleeping
 * and moving about up there, and climbing back up a trunk beside it when it is on the ground. It never looks at the
 * world: where the animal is, its drives and what is in reach are inputs. The stronger drive wins, and its sleep time
 * comes before any hunger, as in {@link GroundPlan#choose}.
 *
 * <p>Not here: climbing itself ({@link ClimbDriver}), crawling to a trunk, hanging under a branch, swimming and defence.
 *
 * @param climb    its {@code climb} behaviour's name
 * @param wander   its {@code wander} in the {@code tree} zone, in its climbing gait
 * @param minutes  how often it wanders on average, its {@code now_and_then}
 * @param recovery how long a hit keeps it from resting again, null where nothing does
 */
public record ClimbRoutine(String climb, Wander wander, double minutes, Feed feed, Rest rest,
		@Nullable Recovery recovery) {
	public static final String TREE = "tree";

	public ClimbRoutine {
		if (!(minutes > 0 && minutes < Double.POSITIVE_INFINITY)) {
			throw new IllegalArgumentException(wander.name() + ".starts.now_and_then: expected minutes > 0, got " + minutes);
		}
	}

	/**
	 * What it knows this think.
	 *
	 * @param inTree    it is on a trunk or in a crown, the {@code tree} zone
	 * @param trunk     a trunk it can climb is beside it
	 * @param food      its feed's source is in reach
	 * @param mayRest   something carries it, and it has recovered from the last hit
	 * @param wanderDue its {@code now_and_then} came up
	 */
	public record Now(boolean inTree, boolean trunk, double hunger, double tired, Phase time, boolean food,
			boolean mayRest, boolean wanderDue) {}

	public enum Choice { CLIMB, FEED, REST, WANDER }

	/** The choice, null to stay as it is; what it does, a plan behaviour by name, and {@code reason} for the review. */
	public record Decision(@Nullable Choice choice, @Nullable String behaviour, String reason) {}

	public Decision choose(Now now) {
		if (!now.inTree) {
			return now.trunk ? new Decision(Choice.CLIMB, climb, "on the ground beside a trunk")
					: new Decision(null, null, "on the ground, no trunk beside it");
		}
		boolean hungry = now.hunger > feed.hungerAbove() && feed.when().open(now.time);
		if (now.mayRest && rest.wanted(now.tired, now.time)
				&& (!hungry || rest.scheduled(now.time) || now.tired >= now.hunger)) {
			return new Decision(Choice.REST, rest.action().name(), "tired in its tree");
		}
		if (hungry && now.food) {
			return new Decision(Choice.FEED, feed.action().name(), "hungry, " + feed.source().name() + " in reach");
		}
		if (hungry || now.wanderDue) {
			return new Decision(Choice.WANDER, wander.name(),
					hungry ? "hungry, no " + feed.source().name() + " in reach" : "moving on now and then");
		}
		return new Decision(null, null, "idle in its tree");
	}
}
