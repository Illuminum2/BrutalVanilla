package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import brutalvanilla.kit.CarryKill;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRestPlace.Observation;
import org.junit.jupiter.api.Test;

/** When a hunter carries its kill (#450), as {@code tools/carry_plan.py} compiles the cat's and the lion's plans. */
class CarryKillTest {
	private static final double NONE = Double.POSITIVE_INFINITY;
	private static final GroundRestPlace COVER = new GroundRestPlace("cover", "ground");
	private static final CarryKill CAT = new CarryKill("carry", COVER, new Gait("walk", 0.4F), null);
	private static final CarryKill LION = new CarryKill("carry", COVER, new Gait("walk", 0.6F), 16.0);
	private static final Observation IN_COVER = new Observation("cover", "ground");

	@Test
	void aCatCarriesFromAnywhereButItsCover() {
		assertNull(CAT.refuses(null, NONE));
		assertNull(CAT.refuses(new Observation("ledge", "cliff"), NONE));
		assertEquals("at its cover already", CAT.refuses(IN_COVER, NONE));
	}

	@Test
	void aLionCarriesOnlyWithAThreatNear() {
		assertEquals("no threat within 16.0, eats where it killed", LION.refuses(null, NONE));
		assertEquals("no threat within 16.0, eats where it killed", LION.refuses(null, 16.5));
		assertNull(LION.refuses(null, 16));
		assertEquals("at its cover already", LION.refuses(IN_COVER, 4));
	}

	@Test
	void aCarryNeedsAPlaceAndASpeed() {
		assertThrows(IllegalArgumentException.class,
				() -> new CarryKill("carry", GroundRestPlace.ANYWHERE, new Gait("walk", 0.4F), null));
		assertThrows(IllegalArgumentException.class, () -> new CarryKill("carry", COVER, new Gait("walk", 0), null));
		assertThrows(IllegalArgumentException.class, () -> new CarryKill("carry", COVER, new Gait("walk", 1), 0.0));
	}
}
