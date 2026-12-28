package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Crossing;
import brutalvanilla.kit.GroundPlan.Defend;
import brutalvanilla.kit.GroundPlan.Feed;
import brutalvanilla.kit.GroundPlan.Recovery;
import brutalvanilla.kit.GroundPlan.Rest;
import brutalvanilla.kit.GroundPlan.Wander;
import brutalvanilla.kit.GroundTime.Phase;
import org.jspecify.annotations.Nullable;

/**
 * The basic choices of an animal that lives in the crowns of trees, such as the brown-throated sloth: feeding, sleeping
 * and moving about up there, and on the ground crawling to a trunk and climbing back up it. It never looks at the
 * world: where the animal is, its drives and what is in reach are inputs. The stronger drive wins, and its sleep time
 * comes before any hunger, as in {@link GroundPlan#choose}.
 *
 * <p>Not here: climbing and crawling itself ({@link ClimbDriver}), swimming ({@link GroundCrossing}) and its answer to
 * a hit.
 *
 * @param climb    its {@code climb} behaviour's name
 * @param wander   its {@code wander} in the {@code tree} zone, in its climbing gait
 * @param minutes  how often it wanders on average, its {@code now_and_then}
 * @param recovery how long a hit keeps it from resting again, null where nothing does
 * @param crawl    its {@code wander} on the ground, null for one that waits there for a trunk beside it
 * @param swim     its {@code cross_water}, null for one that has none
 * @param defend   its {@code defend} against one that hit it, which comes before any choice here; null for none
 * @param hang     its pastime under a branch while idle in its tree, null for none
 * @param young    the size of its young and whether they defend; none follows, null for young like the grown
 * @param carrier  the form its young ride on ({@code young.follows} with {@code care = "carried"}), null for none
 */
public record ClimbRoutine(String climb, Wander wander, double minutes, Feed feed, Rest rest,
		@Nullable Recovery recovery, @Nullable Wander crawl, @Nullable Crossing swim,
		@Nullable Defend defend, @Nullable Action hang, GroundPlan.@Nullable Young young,
		@Nullable String carrier) {
	public static final String TREE = "tree";

	/** One whose young are like the grown and ride on nobody. */
	public ClimbRoutine(String climb, Wander wander, double minutes, Feed feed, Rest rest, @Nullable Recovery recovery,
			@Nullable Wander crawl, @Nullable Crossing swim, @Nullable Defend defend, @Nullable Action hang) {
		this(climb, wander, minutes, feed, rest, recovery, crawl, swim, defend, hang, null, null);
	}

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
	 * @param mayHang   it has not just looked for a branch to hang under in vain
	 */
	public record Now(boolean inTree, boolean trunk, double hunger, double tired, Phase time, boolean food,
			boolean mayRest, boolean wanderDue, boolean mayHang) {}

	public enum Choice { CLIMB, CRAWL, FEED, REST, WANDER, HANG }

	/** The choice, null to stay as it is; what it does, a plan behaviour by name, and {@code reason} for the review. */
	public record Decision(@Nullable Choice choice, @Nullable String behaviour, String reason) {}

	public Decision choose(Now now) {
		if (!now.inTree) {
			return now.trunk ? new Decision(Choice.CLIMB, climb, "on the ground beside a trunk")
					: crawl != null ? new Decision(Choice.CRAWL, crawl.name(), "on the ground")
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
		return hang != null && now.mayHang ? new Decision(Choice.HANG, hang.name(), "idle in its tree")
				: new Decision(null, null, "idle in its tree");
	}
}
