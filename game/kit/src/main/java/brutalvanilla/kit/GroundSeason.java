package brutalvanilla.kit;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * The calendar seasons ({@code style/profile.toml}) in which a behaviour's {@code season} conditions let it start.
 * {@code tools/ground_season.py} has already turned the plan's own {@code [seasons]} names into calendar seasons.
 *
 * <p>Nothing in the game has a calendar yet, so the caller passes the season and null stands for an unknown one: then
 * no season-gated behaviour starts, also not one gated by {@code not}.
 */
public record GroundSeason(Set<GroundSeason.Season> open) {
	public enum Season { SPRING, SUMMER, AUTUMN, WINTER }

	/** No season condition: open also while the season is unknown. */
	public static final GroundSeason ANY = new GroundSeason(Set.of(Season.values()));

	public GroundSeason {
		open = Set.copyOf(open);
	}

	/** A gate from calendar season names as the compiler writes them, such as {@code ["spring", "autumn"]}. */
	public static GroundSeason of(Collection<String> names) {
		return new GroundSeason(names.stream().map(name -> Season.valueOf(name.toUpperCase(Locale.ROOT)))
				.collect(Collectors.toSet()));
	}

	public boolean open(@Nullable Season now) {
		return equals(ANY) || now != null && open.contains(now);
	}
}
