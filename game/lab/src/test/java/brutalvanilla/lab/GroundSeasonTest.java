package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSeason.Season;
import java.util.List;
import org.junit.jupiter.api.Test;

class GroundSeasonTest {
	/** The owner's calendar on #385: 64 days a year, and every other band of 16384 blocks half a year ahead. */
	@Test
	void theCalendarGoesByDayAndBand() {
		long day = 24000;
		assertEquals(Season.SPRING, GroundSeason.at(0, 0));
		assertEquals(Season.SPRING, GroundSeason.at(16 * day - 1, 0));
		assertEquals(Season.SUMMER, GroundSeason.at(16 * day, 0));
		assertEquals(Season.WINTER, GroundSeason.at(63 * day, 0));
		assertEquals(Season.SPRING, GroundSeason.at(64 * day, 0), "the next year");
		assertEquals(Season.SPRING, GroundSeason.at(0, 8191), "the edge of spawn's band");
		assertEquals(Season.AUTUMN, GroundSeason.at(0, 8192));
		assertEquals(Season.SPRING, GroundSeason.at(0, -8192));
		assertEquals(Season.AUTUMN, GroundSeason.at(0, -8193));
		assertEquals(Season.SPRING, GroundSeason.at(32 * day, 8192));
	}

	@Test
	void openOnlyInItsSeasons() {
		var migration = GroundSeason.of(List.of("spring", "autumn"));
		for (var season : Season.values()) {
			assertEquals(season == Season.SPRING || season == Season.AUTUMN, migration.open(season), season.name());
		}
	}

	@Test
	void anUnknownSeasonClosesEveryGatedBehaviourOnly() {
		assertFalse(GroundSeason.of(List.of("winter")).open(null));
		// what `not season = "winter"` compiles to
		assertFalse(GroundSeason.of(List.of("spring", "summer", "autumn")).open(null));
		assertTrue(GroundSeason.ANY.open(null));
	}

	@Test
	void unknownNamesAreRefused() {
		assertThrows(IllegalArgumentException.class, () -> GroundSeason.of(List.of("rut")));
	}
}
