package brutalvanilla.kit;

import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Who may start a flight on a think, with a group (#381), and away from what. A direct trigger (a threat within
 * {@code threat_within} or an unanswered hit) goes to {@link GroundFlee}, which owns the one flight's movement and end.
 * By the owner's decision on #381, a visible member in the plan's {@code group_state} that flees a threat it sensed
 * itself starts a group flight away from that member's last known danger position. A second-hand flight is never
 * relayed, an unknown position defers the movement, and an observation the animal has already fled from is stale and
 * starts nothing. A direct flight is neither started again nor cancelled by what the group shows.
 */
public final class HerdEscape {
	/** The public state of a fleeing animal (style/profile.toml): the only {@code group_state} an animal shows yet. */
	public static final String FLEEING = "fleeing";

	/** What the caller does on this think. */
	public enum Start {
		/** Nothing to answer. */
		NONE,
		/** A direct trigger: call {@link GroundFlee#consider} with the real threat, stopping a group flight first. */
		FLEE,
		/** Already fleeing: keep calling {@link GroundFlee#tick}. */
		RUNNING,
		/** Flee second-hand away from {@code source.danger()}; store {@code source.sensedAt()} as answered. */
		GROUP,
		/** A member fled a sensed threat whose position is unknown; no movement. */
		DEFERRED
	}

	/** The animal's own flight, and what a member shows of its flight. */
	public enum Flight {
		NONE,
		/** Started by a threat or hit the animal sensed itself. */
		DIRECT,
		/** Started by the group; never relayed. */
		GROUP
	}

	/**
	 * A visible member in {@code group_state}, as #380 counts it eligible. A group flight shows its source's
	 * {@code danger} and {@code sensedAt} unchanged, so passing it on never makes an observation newer.
	 *
	 * @param danger   the last known position of what a direct flight fled, null if unknown
	 * @param sensedAt the game tick the member last sensed it itself
	 * @param offLand  whether the danger is a hunter that takes nothing on land
	 */
	public record Seen(Flight flight, @Nullable Vec3 danger, long sensedAt, boolean offLand) {
		/** A flight from this animal, sensed now. */
		static Seen from(Entity danger) {
			return new Seen(Flight.DIRECT, danger.position(), danger.level().getGameTime(),
					danger instanceof AnimatedMob hunter && hunter.staysOffLand());
		}
	}

	/** {@code reason} is for the decision log; {@code source} is the member a group start runs from. */
	public record Decision(Start start, String reason, @Nullable Seen source) {
	}

	/**
	 * The plan's flee row with its group start.
	 *
	 * @param groupState {@code starts.group_state}, such as {@code fleeing}; null without one
	 */
	public record Rule(GroundFlee.Plan run, @Nullable String groupState) {
	}

	/** Why a group start cannot move the animal. */
	public static final String MISSING = "danger position unknown (#381)";

	private HerdEscape() {
	}

	/**
	 * @param flight    the animal's own flight
	 * @param threat    blocks to the nearest threat the animal itself sensed, infinite with none
	 * @param sinceHurt ticks since a hit no flight has answered yet
	 * @param group     the eligible members (#380) that show {@code rule.groupState()} in this think's observation
	 * @param answered  the newest {@code sensedAt} the animal already fled from: its own last direct sense or a group
	 *                  flight's source; {@link Long#MIN_VALUE} with none
	 */
	public static Decision decide(Rule rule, Flight flight, double threat, int sinceHurt, List<Seen> group,
			long answered) {
		if (flight == Flight.DIRECT) {
			return new Decision(Start.RUNNING, "already fleeing", null);
		}
		if (rule.run().starts(threat, sinceHurt)) {
			return new Decision(Start.FLEE, threat <= rule.run().threatWithin()
					? String.format(Locale.ROOT, "threat at %.1f, within %s", threat, rule.run().threatWithin())
					: "hit", null);
		}
		if (flight == Flight.GROUP) {
			return new Decision(Start.RUNNING, "already fleeing with the group", null);
		}
		if (rule.groupState() == null) {
			return new Decision(Start.NONE, "calm", null);
		}
		Seen known = null;
		boolean unknown = false;
		for (Seen seen : group) {
			if (seen.flight() != Flight.DIRECT || seen.sensedAt() <= answered) {
				continue;
			}
			if (seen.danger() == null) {
				unknown = true;
			} else if (known == null || seen.sensedAt() > known.sensedAt()) {
				known = seen;
			}
		}
		if (known != null) {
			Vec3 at = known.danger();
			return new Decision(Start.GROUP, String.format(Locale.ROOT, "member %s from danger at %.1f %.1f %.1f",
					rule.groupState(), at.x, at.y, at.z), known);
		}
		if (unknown) {
			return new Decision(Start.DEFERRED, "member " + rule.groupState() + " in sight; " + MISSING, null);
		}
		return new Decision(Start.NONE, group.isEmpty() ? "calm" : "no fresh first-hand flight in sight", null);
	}
}
