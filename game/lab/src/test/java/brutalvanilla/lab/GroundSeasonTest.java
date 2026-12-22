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
