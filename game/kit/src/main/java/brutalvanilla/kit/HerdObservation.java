package brutalvanilla.kit;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What one animal sees of its group on a think (#380): the nearest eligible member ({@code group_beyond}) and whether
 * any eligible member shows a public state ({@code group_state}). It reads one snapshot the caller sensed and remembers
 * nothing. Membership is an input: the adapter keeps today's same-species approximation, with no herd IDs or kin.
 * It says nothing about where a threat is.
 */
public final class HerdObservation {
	/**
	 * One animal in the snapshot.
	 *
	 * @param distance blocks from the observer
	 * @param visible  in line of sight
	 * @param state    the public state it shows
	 */
	public record Sighting<T>(T who, boolean member, boolean alive, boolean self, double distance, boolean visible,
			String state) {
		boolean eligible(double sight) {
			return member && alive && !self && visible && distance <= sight;
		}
	}

	/** {@code nearestDistance} is infinite when no member is eligible. */
	public record Observation<T>(@Nullable T nearest, double nearestDistance, boolean stateSeen) {
	}

	private HerdObservation() {
	}

	/**
	 * @param sight  blocks; the boundary counts
	 * @param wanted the public state asked about, null for none
	 */
	public static <T> Observation<T> observe(List<Sighting<T>> snapshot, double sight, @Nullable String wanted) {
		T nearest = null;
		double best = Double.POSITIVE_INFINITY;
		boolean stateSeen = false;
		for (Sighting<T> seen : snapshot) {
			if (!seen.eligible(sight)) {
				continue;
			}
			if (seen.distance() < best) {
				nearest = seen.who();
				best = seen.distance();
			}
			stateSeen |= seen.state().equals(wanted);
		}
		return new Observation<>(nearest, best, stateSeen);
	}
}
