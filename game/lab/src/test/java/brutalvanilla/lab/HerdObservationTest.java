package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.HerdObservation;
import brutalvanilla.kit.HerdObservation.Observation;
import brutalvanilla.kit.HerdObservation.Sighting;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Herd observation (#380), without a world: one sensing snapshot in, nearest member and a seen state out. */
class HerdObservationTest {
	private static final double SIGHT = 16;
	private static final String FLEEING = "fleeing";
	private static final String GRAZING = "grazing";

	private static Sighting<String> member(String who, double distance, String state) {
		return new Sighting<>(who, true, true, false, distance, true, state);
	}

	@Test
	void excludesSelfTheDeadTheHiddenStrangersAndThoseOutOfRange() {
		List<Sighting<String>> snapshot = List.of(
				new Sighting<>("self", true, true, true, 0, true, FLEEING),
				new Sighting<>("dead", true, false, false, 1, true, FLEEING),
				new Sighting<>("hidden", true, true, false, 2, false, FLEEING),
				new Sighting<>("stranger", false, true, false, 3, true, FLEEING),
				member("far", 20, FLEEING));
		Observation<String> seen = HerdObservation.observe(snapshot, SIGHT, FLEEING);
		assertNull(seen.nearest());
		assertEquals(Double.POSITIVE_INFINITY, seen.nearestDistance());
		assertFalse(seen.stateSeen());
	}

	/** The sight boundary itself counts, as in GroundRoutine.nearestMember. */
	@Test
	void theSightBoundaryCounts() {
		assertEquals("edge", HerdObservation.observe(List.of(member("edge", 16, GRAZING)), SIGHT, null).nearest());
		assertNull(HerdObservation.observe(List.of(member("out", 16.01, GRAZING)), SIGHT, null).nearest());
	}

	/** The example published for #381: the nearest is calm, a farther one flees. */
	@Test
	void seesAFartherFleeingMemberWhenTheNearestIsCalm() {
		List<Sighting<String>> snapshot = List.of(
				new Sighting<>("self", true, true, true, 0, true, GRAZING),
				member("A", 4, GRAZING),
				member("B", 10, FLEEING),
				new Sighting<>("C", true, false, false, 2, true, FLEEING),
				new Sighting<>("D", true, true, false, 3, false, FLEEING));
		Observation<String> seen = HerdObservation.observe(snapshot, SIGHT, FLEEING);
		assertEquals("A", seen.nearest());
		assertEquals(4, seen.nearestDistance());
		assertTrue(seen.stateSeen());
	}

	@Test
	void noVisibleMemberAndNoWantedState() {
		Observation<String> none = HerdObservation.observe(List.of(), SIGHT, FLEEING);
		assertNull(none.nearest());
		assertFalse(none.stateSeen());
		assertFalse(HerdObservation.observe(List.of(member("A", 4, FLEEING)), SIGHT, null).stateSeen(), "nothing wanted");
	}

	/** Nothing is remembered: a member missing from the next snapshot no longer counts. */
	@Test
	void aMemberThatDisappearsStopsCountingNextObservation() {
		Sighting<String> calm = member("A", 4, GRAZING);
		assertTrue(HerdObservation.observe(List.of(calm, member("B", 10, FLEEING)), SIGHT, FLEEING).stateSeen());
		Observation<String> next = HerdObservation.observe(List.of(calm), SIGHT, FLEEING);
		assertEquals("A", next.nearest());
		assertFalse(next.stateSeen());
	}
}
