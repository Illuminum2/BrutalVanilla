package brutalvanilla.kit;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * Who may start a flight on a think, with a group (#381): eligibility only, never steering. A direct trigger (a
 * threat within {@code threat_within} or an unanswered hit) goes to {@link GroundFlee}, which owns the one flight's
 * movement and end. A companion seen in the plan's {@code group_state} makes the animal eligible but moves nothing:
 * the state says neither where the danger is nor how long a seen flight may pass on, so that movement stays deferred
 * until those rules exist. A flight already underway is neither started again nor cancelled by what the group shows.
 */
public final class HerdEscape {
	/** What the caller does on this think. */
	public enum Start {
		/** Nothing to answer. */
		NONE,
		/** A direct trigger: call {@link GroundFlee#consider} with the real threat. */
		FLEE,
		/** Already fleeing: keep calling {@link GroundFlee#tick}. */
		RUNNING,
		/** Eligible by {@code group_state} alone; no movement until the missing rules are given. */
		DEFERRED
	}

	/** {@code reason} is for the decision log. */
	public record Decision(Start start, String reason) {
	}

	/**
	 * The plan's flee row with its group start.
	 *
	 * @param groupState {@code starts.group_state}, such as {@code fleeing}; null without one
	 */
	public record Rule(GroundFlee.Plan run, @Nullable String groupState) {
	}

	/** Why a group start cannot move the animal yet; the questions are on #381. */
	public static final String MISSING = "no danger location and no propagation lifetime (#381)";

	private HerdEscape() {
	}

	/**
	 * @param fleeing   a flight is underway ({@link GroundFlee#fleeing})
	 * @param threat    blocks to the nearest threat the animal itself sensed, infinite with none
	 * @param sinceHurt ticks since a hit no flight has answered yet
	 * @param groupSeen a visible member shows {@code rule.groupState()} in this think's observation (#380)
	 */
	public static Decision decide(Rule rule, boolean fleeing, double threat, int sinceHurt, boolean groupSeen) {
		if (fleeing) {
			return new Decision(Start.RUNNING, "already fleeing");
		}
		if (rule.run().starts(threat, sinceHurt)) {
			return new Decision(Start.FLEE, threat <= rule.run().threatWithin()
					? String.format(Locale.ROOT, "threat at %.1f, within %s", threat, rule.run().threatWithin())
					: "hit");
		}
		if (rule.groupState() != null && groupSeen) {
			return new Decision(Start.DEFERRED, "member " + rule.groupState() + " in sight; " + MISSING);
		}
		return new Decision(Start.NONE, "calm");
	}
}
