package brutalvanilla.kit;

import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Opt-in movement capabilities of a ground plan. The selector still uses its ordinary speeds,
 * conditions and clips. Only a host running the trial uses these capabilities.
 */
public record GroundMovement(@Nullable Leap leap, Set<String> groundFeeds) {
	public GroundMovement {
		groundFeeds = Set.copyOf(groundFeeds);
	}

	public GroundMovement(@Nullable Leap leap) {
		this(leap, Set.of());
	}

	static final boolean TRIAL = switch (System.getenv().getOrDefault("BV_MOVEMENT", "legacy")) {
		case "legacy" -> false;
		case "trial" -> true;
		default -> throw new IllegalArgumentException("BV_MOVEMENT must be legacy or trial");
	};

	static @Nullable GroundMovement active(GroundPlan plan) {
		return TRIAL ? plan.wander().movement() : null;
	}

	/**
	 * A leap between level footholds. Span is the maximum distance between centres in blocks,
	 * rise the apex above the line between them in blocks, ticks the server flight time.
	 */
	public record Leap(double span, double rise, int ticks) {
		public Leap {
			if (span != 2 || ticks < 8 || ticks > 12) {
				throw new IllegalArgumentException("Expected 2 blocks between foothold centres in 8 to 12 ticks");
			}
			// As in the checker, permit a small downward step onto the landing on the final tick.
			int peak = new int[] {63, 79, 98, 119, 142}[ticks - 8];
			if (!((peak - 7) / 100.0 <= rise && rise <= peak / 100.0)) {
				throw new IllegalArgumentException("Expected a rise of " + (peak - 7) / 100.0 + " to "
						+ peak / 100.0 + " for " + ticks + " ticks");
			}
		}
	}
}
