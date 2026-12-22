package brutalvanilla.lab;

import static brutalvanilla.kit.FlightThreats.Response.ALERT;
import static brutalvanilla.kit.FlightThreats.Response.FLEE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import brutalvanilla.kit.FlightThreats;
import brutalvanilla.kit.GroundPlan;
import org.junit.jupiter.api.Test;

class FlightThreatsTest {
	private static final double NONE = Double.POSITIVE_INFINITY;
	private static final int NEVER = 1_000_000;
	private static final FlightThreats.Flee HEAVIER = new FlightThreats.Flee("flee", 6, 10, true, 100, 30, 100,
			new GroundPlan.Duration(200, 400), true);
	private static final FlightThreats.Plan RAPTOR = new FlightThreats.Plan(8, 70, HEAVIER, null);
	private static final FlightThreats.Plan WATCHFUL = new FlightThreats.Plan(8, 70, HEAVIER,
			new GroundPlan.Alert("alert", null, 10, false, false, 200));

	@Test
	void fliesFromAHeavierThreatOrAfterAHit() {
		assertEquals(FLEE, RAPTOR.respond(9, true, 0, NEVER, false));
		assertNull(RAPTOR.respond(9, false, 0, NEVER, false));
		assertNull(RAPTOR.respond(11, true, 0, NEVER, false));
		assertEquals(FLEE, RAPTOR.respond(NONE, false, NEVER, 40, false));
		assertNull(RAPTOR.respond(NONE, false, NEVER, 100, false));
	}

	@Test
	void anAlertWatchesUntilTheThreatIsGone() {
		assertEquals(ALERT, WATCHFUL.respond(9, false, 0, NEVER, false));
		assertEquals(ALERT, WATCHFUL.respond(NONE, false, 199, NEVER, true));
		assertNull(WATCHFUL.respond(NONE, false, 200, NEVER, true));
		assertNull(WATCHFUL.respond(NONE, false, 0, NEVER, false));
	}

	@Test
	void withoutThreatHeavierAnyThreatInReachIsFled() {
		FlightThreats.Plan bat = new FlightThreats.Plan(0.005, 70,
				new FlightThreats.Flee("flee", 5, 12, false, 100, 20, 60, new GroundPlan.Duration(200, 400), false),
				null);
		assertEquals(FLEE, bat.respond(12, false, 0, NEVER, false));
	}
}
