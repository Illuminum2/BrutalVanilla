package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRestPlace.Observation;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.CattlePlan;
import org.junit.jupiter.api.Test;

/**
 * The rest place on its own, then combined with the existing tiredness (bison) and night (cattle) choices.
 * The alpine ibex ({@code sleep.at = "ledge"}) and the chicken ({@code at = "roost"}) do not compile for the
 * ground lab yet, so their requirements are built here from their plans and {@code style/places.toml}.
 */
class GroundRestPlaceTest {
	private static final GroundRestPlace LEDGE = new GroundRestPlace("ledge", "cliff");
	private static final GroundRestPlace ROOST = new GroundRestPlace("roost", "perch");
	private static final Observation ON_LEDGE = new Observation("ledge", "cliff");

	@Test
	void unrestrictedSleepNeedsNoPlace() {
		assertTrue(GroundRestPlace.ANYWHERE.passes(null));
		assertTrue(GroundRestPlace.ANYWHERE.passes(new Observation("roost", "perch")));
	}

	@Test
	void matchingMarkedLedge() {
		assertNull(LEDGE.refuses(ON_LEDGE));
		assertNull(ROOST.refuses(new Observation("roost", "perch")));
	}

	@Test
	void wrongPlace() {
		assertEquals("at roost, needs ledge", LEDGE.refuses(new Observation("roost", "perch")));
		assertFalse(ROOST.passes(ON_LEDGE));
	}

	@Test
	void wrongZone() {
		assertEquals("in ground, ledge needs cliff", LEDGE.refuses(new Observation("ledge", "ground")));
	}

	@Test
	void losingTheObservationBeforeSleep() {
		assertTrue(LEDGE.passes(ON_LEDGE), "when rest is chosen");
		assertEquals("no ledge seen", LEDGE.refuses(null), "when the sleep would start");
	}

	@Test
	void aPlaceNeedsItsZone() {
		assertThrows(IllegalArgumentException.class, () -> new GroundRestPlace("ledge", null));
		assertThrows(IllegalArgumentException.class, () -> new GroundRestPlace(null, "cliff"));
	}

	/** The same inputs as GroundPlanTest: the place neither makes a rested animal sleep nor a tired one stay up. */
	@Test
	void independentOfTiredness() {
		GroundPlan plan = BisonPlan.PLAN;
		assertSame(plan.rest().action(), plan.choose(0.5, 0.9, true, true, true));
		assertNull(plan.choose(0, 0, false, true, false));
		assertTrue(rests(plan, LEDGE, ON_LEDGE, 0.5, 0.9, true));
		assertFalse(rests(plan, LEDGE, null, 0.5, 0.9, true), "tired, no ledge");
		assertFalse(rests(plan, LEDGE, ON_LEDGE, 0, 0, false), "on the ledge, rested");
	}

	/** The cattle rest only at night; a ledge does not let them rest by day. */
	@Test
	void independentOfTime() {
		GroundPlan plan = CattlePlan.PLAN;
		assertEquals(GroundPlan.Time.NIGHT, plan.rest().time());
		assertTrue(rests(plan, LEDGE, ON_LEDGE, 0, 1, true));
		assertFalse(rests(plan, LEDGE, ON_LEDGE, 0, 1, false), "by day");
		assertFalse(rests(plan, LEDGE, new Observation("ledge", "ground"), 0, 1, true), "at night, wrong zone");
	}

	private static boolean rests(GroundPlan plan, GroundRestPlace at, Observation seen, double hunger, double tired,
			boolean night) {
		return plan.choose(hunger, tired, night, true, false) == plan.rest().action() && at.passes(seen);
	}
}
