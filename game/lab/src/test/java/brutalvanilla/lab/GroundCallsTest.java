package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundCalls;
import brutalvanilla.kit.GroundCalls.AtAlert;
import brutalvanilla.kit.GroundCalls.Call;
import brutalvanilla.kit.GroundCalls.Me;
import brutalvanilla.kit.GroundCalls.Only;
import brutalvanilla.kit.GroundCalls.Sends;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.SignalDelivery.Channel;
import brutalvanilla.kit.SignalDelivery.Relation;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Calls now and then (#385), with the wolf's howl: at night, every ten minutes, heard 64 blocks away. */
class GroundCallsTest {
	private static final Sends CONTACT = new Sends("contact", Set.of(Channel.HEARD), 64,
			Map.of(Relation.GROUP, GroundCalls.MOVE_NEARER));
	private static final Call HOWL = new Call("howl", "howl", 10, Gate.is(Phase.NIGHT), CONTACT);
	private static final Call BRAY = new Call("bray", "roar", 15, Gate.ANY, CONTACT);

	private static final Me ME = new Me(null, "main", 0);

	@Test
	void aDueCallWaitsForItsTimeOfDayAndIsMadeOnce() {
		var calls = new GroundCalls(List.of(HOWL));
		calls.set(true);
		assertNull(calls.take(Phase.DAY, 0, ME));
		assertEquals(HOWL, calls.take(Phase.NIGHT, 0, ME));
		assertNull(calls.take(Phase.NIGHT, 0, ME));
	}

	@Test
	void theFirstDueCallInPlanOrderComesFirst() {
		var calls = new GroundCalls(List.of(BRAY, HOWL));
		calls.set(true);
		assertEquals(BRAY, calls.take(Phase.NIGHT, 0, ME));
		assertEquals(HOWL, calls.take(Phase.NIGHT, 0, ME));
	}

	/** Else every wolf would howl the moment night falls. */
	@Test
	void timeOutsideItsHoursDoesNotMakeACallDue() {
		var calls = new GroundCalls(List.of(HOWL));
		var random = new Random(1);
		for (int i = 0; i < 100_000; i++) {
			calls.roll(10, Phase.DAY, random);
		}
		assertNull(calls.take(Phase.NIGHT, 0, ME));
	}

	/** 10,000 minutes of nights at one in ten: about 1,000 calls. */
	@Test
	void itCallsAsOftenAsItsPlanSays() {
		var calls = new GroundCalls(List.of(HOWL));
		var random = new Random(1);
		int made = 0;
		for (int i = 0; i < 10_000 * 60 * 20 / 10; i++) {
			calls.roll(10, Phase.NIGHT, random);
			made += calls.take(Phase.NIGHT, 0, ME) == null ? 0 : 1;
		}
		assertEquals(1000, made, 100);
	}

	/** The donkey's bray is also for company, again after a minute while it stays alone. */
	@Test
	void aWishForCompanyAsksForACallAndAgainOnlyAfterAPause() {
		Call bray = BRAY.only(new Only(GroundSeason.ANY, Set.of(), -1, 0.6));
		var calls = new GroundCalls(List.of(bray));
		int alone = (int) (0.6 * GroundCalls.COMPANY) + 1;
		assertNull(calls.take(Phase.DAY, alone - 2, ME));
		assertEquals(bray, calls.take(Phase.DAY, alone, ME));
		assertNull(calls.take(Phase.DAY, alone + GroundCalls.AGAIN - 1, ME));
		assertEquals(bray, calls.take(Phase.DAY, alone + GroundCalls.AGAIN, ME));
		calls.together(alone + 2 * GroundCalls.AGAIN);
		assertNull(calls.take(Phase.DAY, alone + 2 * GroundCalls.AGAIN, ME), "its group is back");
	}

	/** The red deer's roar: a stag in its rut, its urge above one half; it asks by itself, a minute apart. */
	@Test
	void aCallWaitingForItsUrgeIsOnlyForItsSeasonAndSex() {
		var courting = new Sends("courting", Set.of(Channel.HEARD), 64, Map.of(Relation.GROUP, GroundCalls.ANSWER));
		Call roar = new Call("roar", "roar", 0, Gate.ANY, courting)
				.only(new Only(GroundSeason.of(List.of("autumn")), Set.of("main"), 0.5, 1));
		var calls = new GroundCalls(List.of(roar));
		var stag = new Me(Season.AUTUMN, "main", 0.6);
		calls.roll(10, Phase.DUSK, new Random(1));
		assertNull(calls.take(Phase.DUSK, 0, new Me(Season.SUMMER, "main", 0.6)), "not its season");
		assertNull(calls.take(Phase.DUSK, 0, new Me(null, "main", 0.6)), "season unknown");
		assertNull(calls.take(Phase.DUSK, 0, new Me(Season.AUTUMN, "female", 0.6)), "a hind");
		assertNull(calls.take(Phase.DUSK, 0, new Me(Season.AUTUMN, "main", 0.5)), "urge too low");
		assertEquals(roar, calls.take(Phase.DUSK, 0, stag));
		assertNull(calls.take(Phase.DUSK, GroundCalls.AGAIN - 1, stag), "back to back");
		assertEquals(roar, calls.take(Phase.DUSK, GroundCalls.AGAIN, stag));
		assertNull(calls.sending("courting", new Me(Season.AUTUMN, "female", 0.6)), "a hind does not answer");
		assertEquals(roar, calls.sending("courting", stag));
	}

	/** The donkey's bray at an intruder: once, as its freeze ends, only if the threat is still within 16. */
	@Test
	void aCallAfterTheFreezeIsMadeOnceForADanger() {
		Call bray = new Call("bray_at_threat", "roar", 0, Gate.ANY, CONTACT)
				.at(new AtAlert(16, new Duration(100, 100), false, false));
		var calls = new GroundCalls(List.of(bray));
		var random = new Random(1);
		assertNull(calls.atAlert(10, false, false, 99, 99, ME, random), "still weighing it");
		assertEquals(bray, calls.atAlert(10, false, false, 100, 100, ME, random));
		assertNull(calls.atAlert(10, false, false, 5000, 5000, ME, random), "the same danger");
		calls.calm();
		assertNull(calls.atAlert(17, false, false, 100, 6000, ME, random), "too far as the freeze ends");
		assertNull(calls.atAlert(10, false, false, 101, 6001, ME, random), "and then not at all");
		assertNull(calls.take(Phase.DAY, 9000, ME), "never while idle");
	}

	/** The beaver's slap: in the water, at a near threat or an alarm, once, whether it slaps first or its flight does. */
	@Test
	void oneSlapForADanger() {
		Call slap = new Call("slap_alarm", "tail_slap", 0, Gate.ANY, CONTACT).at(new AtAlert(20, null, true, true));
		var calls = new GroundCalls(List.of(slap));
		var random = new Random(1);
		assertNull(calls.atAlert(10, false, false, 1, 1, ME, random), "on land");
		assertNull(calls.atAlert(21, false, true, 1, 1, ME, random), "too far");
		assertEquals(slap, calls.atAlert(Double.POSITIVE_INFINITY, true, true, 1, 1, ME, random), "an alarm");
		assertTrue(calls.spend("tail_slap"), "its flight does not slap again");
		calls.calm();
		assertFalse(calls.spend("tail_slap"), "a new danger: the flight slaps");
		assertNull(calls.atAlert(10, false, true, 1, 5000, ME, random), "and then not the call");
	}

	/** The chamois's whistle: at a near threat or as its group flees, once, apart from the calls with an action. */
	@Test
	void aGestureCallIsMadeOnceForADanger() {
		Call whistle = new Call("whistle", "whistle", 0, Gate.ANY, CONTACT)
				.at(new AtAlert(24, null, false, false).orWithGroup()).asGesture();
		var calls = new GroundCalls(List.of(whistle));
		var random = new Random(1);
		assertNull(calls.atAlert(10, false, false, 1, 1, ME, random), "not an action");
		assertNull(calls.gestureAt(25, true, () -> false, false, 1, ME, random), "too far, and no alarm makes it");
		assertEquals(whistle, calls.gestureAt(Double.POSITIVE_INFINITY, false, () -> true, false, 1, ME, random));
		assertNull(calls.gestureAt(10, false, () -> true, false, 5000, ME, random), "the same danger");
		calls.calm();
		assertEquals(whistle, calls.gestureAt(10, false, () -> false, false, 5000, ME, random));
	}

	@Test
	void onlyItsGroupWithinReachMovesNearer() {
		assertEquals(GroundCalls.MOVE_NEARER, GroundCalls.reaches(CONTACT, "a", "b", 64, false, true).reaction());
		assertFalse(GroundCalls.reaches(CONTACT, "a", "b", 10, true, false).triggers(), "a stranger ignores it");
		assertNull(GroundCalls.reaches(CONTACT, "a", "b", 64.1, true, true), "out of reach");
		assertNull(GroundCalls.reaches(CONTACT, "a", "a", 0, true, true), "its own call");
	}
}
