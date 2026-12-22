package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A plan's {@code sentry}: one of the group holds a lookout while the others feed. The caller draws {@code minutes}
 * ({@code now_and_then}) as for a pastime and passes the members of its group in sight; this says whether the post is
 * free. With no member in sight an animal keeps watch for itself, unless its plan asks for a {@code group_state}.
 *
 * @param action     the watch, whose name is the behaviour's
 * @param groupState the public state a member must show ({@code group_state}), null for none
 */
public record Sentry(Action action, double minutes, @Nullable String groupState) {
	/** A member of the group in sight: the behaviour it runs and the public state it shows. */
	public record Member(String behaviour, String state) {}

	/** Nobody in sight keeps watch already ({@code none_running}), and one is in the state the plan asks for. */
	public boolean free(List<Member> inSight) {
		return inSight.stream().noneMatch(member -> member.behaviour.equals(action.name()))
				&& (groupState == null || inSight.stream().anyMatch(member -> member.state.equals(groupState)));
	}
}
