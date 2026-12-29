package brutalvanilla.kit;

import brutalvanilla.kit.HuntRoutine.Decision;
import brutalvanilla.kit.HuntRoutine.Now;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Which prey one member of a hunting group goes for, so that the group converges on one prey instead of each picking
 * its own. It reads one snapshot the caller sensed and keeps nothing: a member shows what it hunts and the others read it
 * (as {@link HerdObservation} reads a public state), so the same inputs give the same answer.
 *
 * <p>The plans name no role, side or minimum group for a hunt, so there are none: a member joins the prey a mate near it
 * already hunts, else chooses as a lone hunter does ({@link HuntRoutine#choose}), which is also what a member alone does.
 * Not here: roles (the lion's pride fanning out), giving way at the kill by rank.
 */
public final class GroupHunt {
	/**
	 * A member of its group in sight.
	 *
	 * @param id       a stable id, the lowest of those hunting settles which prey is followed
	 * @param hunting  the id of the prey it hunts now, null when it hunts none
	 * @param distance blocks from the observer
	 */
	public record Mate(int id, @Nullable Integer hunting, double distance) {}

	private GroupHunt() {}

	/**
	 * Joins what a mate within {@code hunt.within} blocks hunts when this member may take that prey itself: sensed,
	 * within its reach and allowed by its diet, and it is hungry. Of several, the prey of the mate with the lowest id.
	 * Otherwise (nobody hunts, or what they hunt is out of its reach) it chooses as a lone hunter. A member that may not
	 * hunt (not hungry, its pack too far) does not join.
	 */
	public static Decision choose(HuntRoutine routine, Now now, List<Mate> mates) {
		Decision alone = routine.choose(now);
		var hunt = routine.hunt();
		boolean gated = !(now.hunger() > hunt.hungerAbove()) || hunt.packWithin() != null && now.member() > hunt.packWithin();
		if (!hunt.group() || gated) {
			return alone;
		}
		return mates.stream().filter(m -> m.hunting() != null && m.distance() <= hunt.within())
				.sorted(Comparator.comparingInt(Mate::id))
				.flatMap(m -> now.sensed().stream().filter(p -> p.id() == m.hunting() && p.distance() <= hunt.within()
						&& routine.refuses(p) == null))
				.findFirst().map(p -> new Decision(p, "joins a mate's hunt of the " + p.profile().mob())).orElse(alone);
	}
}
