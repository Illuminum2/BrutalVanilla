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
 * <p>The caller passes the season, {@link #at} its animal's place in the game. Null stands for an unknown one: then no
 * season-gated behaviour starts, also not one gated by {@code not}.
 */
public record GroundSeason(Set<GroundSeason.Season> open) {
	public enum Season { SPRING, SUMMER, AUTUMN, WINTER }

	/** The owner's calendar (#385): a year of four seasons of 16 days. */
	private static final int SEASON_DAYS = 16, DAY_TICKS = 24000;
	/** Blocks north to south of one band; every other band is half a year ahead. From a draft, so it may change. */
	private static final int BAND = 16384;

	/** The season at this time of the world and this far south; spawn is in the middle of band 0. */
	public static Season at(long dayTime, int z) {
		long day = Math.floorDiv(dayTime, (long) DAY_TICKS);
		long band = Math.floorDiv((long) z + BAND / 2, (long) BAND);
		long season = Math.floorDiv(day, (long) SEASON_DAYS) + 2 * Math.floorMod(band, 2L);
		return Season.values()[(int) Math.floorMod(season, 4L)];
	}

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
