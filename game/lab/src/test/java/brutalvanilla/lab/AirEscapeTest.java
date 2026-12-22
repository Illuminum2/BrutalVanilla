package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import brutalvanilla.kit.AirEscape;
import brutalvanilla.kit.GroundTime.Gate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** When a short flight is due, without a world. */
class AirEscapeTest {
	private static final int NEVER = Integer.MAX_VALUE / 2;
	/** The chicken's flutter_up and the parrot's flee and fly_about, as the compiler writes them. */
	private static final AirEscape.Flight FLUTTER = new AirEscape.Flight("flutter_up", null, "fly", 4.3F, null, 2, 5,
			false, 3, 0, 0, true, true);
	private static final AirEscape.Flight FLEE = new AirEscape.Flight("flee", "take_off", "fly", 8.7F, "land", 30,
			100, true, 6, 100, 0, true, false);
	private static final AirEscape.Flight ABOUT = new AirEscape.Flight("fly_about", "take_off", "fly", 8.7F, "land",
			15, 50, false, 0, 0, 2, false, false);

	@Test
	void onlyANearThreatOnTheGroundStartsTheFlutter() {
		assertEquals(FLUTTER, AirEscape.due(List.of(FLUTTER), 3, false, NEVER));
		assertNull(AirEscape.due(List.of(FLUTTER), 3.1, false, NEVER), "farther: it runs");
		assertNull(AirEscape.due(List.of(FLUTTER), 2, true, NEVER), "from the air: not upwards");
	}

	@Test
	void noThreatOrHitStartsAPatrol() {
		assertNull(AirEscape.due(List.of(ABOUT.patrolling(12, 600, 2400, 0.3, Gate.ANY)), 0, false, 0));
	}

	@Test
	void aHitStartsTheFleeAndNeverTheNowAndThenFlight() {
		assertEquals(FLEE, AirEscape.due(List.of(ABOUT, FLEE), 50, false, 99));
		assertNull(AirEscape.due(List.of(ABOUT, FLEE), 50, false, 100), "the hit is forgotten");
		assertNull(AirEscape.due(List.of(ABOUT), 0, false, 0));
	}
}
