package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundTime;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The four times of day of {@code time_is} (style/conditions.toml: day, dusk, night, dawn) and the gates a plan's
 * {@code starts} builds from them with {@code all}, {@code any} and {@code not} (#447). No world: the day time is an
 * input in ticks, as {@code Level.getDefaultClockTime()} gives it.
 */
class GroundTimeTest {
	// mobs/common_hippopotamus/behaviour.toml
	static final Gate HIPPO_GRAZE = Gate.is(Phase.NIGHT);                 // all [hunger_above 0.3, time_is night]
	static final Gate HIPPO_WANDER = Gate.is(Phase.NIGHT);                // all [idle, time_is night]
	static final Gate HIPPO_DAY_IN_WATER = Gate.is(Phase.NIGHT).not();    // all [idle, not time_is night]
	static final Gate HIPPO_SLEEP = Gate.is(Phase.DAY);                   // all [tired_above 0.6, time_is day]
	// mobs/common_frog/behaviour.toml
	static final Gate FROG_FEED = Gate.is(Phase.DAY).not();               // all [hunger_above 0.3, not time_is day]
	static final Gate FROG_WANDER = Gate.is(Phase.DAY).not();             // all [idle, not time_is day]
	static final Gate FROG_SLEEP = Gate.is(Phase.DAY);                    // all [tired_above 0.6, time_is day]

	// One tick inside each phase, the vanilla /time set names where there is one.
	static final long DAWN = 23500, DAY = 6000, DUSK = 12500, NIGHT = 18000;

	@Test
	void eachPhaseCoversItsTicks() {
		assertEquals(Phase.DAWN, GroundTime.phase(23000));
		assertEquals(Phase.DAWN, GroundTime.phase(0));      // sunrise
		assertEquals(Phase.DAWN, GroundTime.phase(999));
		assertEquals(Phase.DAY, GroundTime.phase(1000));    // /time set day
		assertEquals(Phase.DAY, GroundTime.phase(11999));
		assertEquals(Phase.DUSK, GroundTime.phase(12000));  // sunset
		assertEquals(Phase.DUSK, GroundTime.phase(12999));
		assertEquals(Phase.NIGHT, GroundTime.phase(13000)); // /time set night
		assertEquals(Phase.NIGHT, GroundTime.phase(22999));
	}

	/** The clock keeps counting past one day; the phase repeats every 24000 ticks. */
	@Test
	void laterDaysRepeatThePhases() {
		assertEquals(Phase.NIGHT, GroundTime.phase(24000 * 5 + NIGHT));
		assertEquals(Phase.DAWN, GroundTime.phase(24000 * 3));
		assertEquals(Phase.DUSK, GroundTime.phase(-24000 + DUSK));
	}

	@Test
	void everyTickHasExactlyOnePhaseAndEachPhaseOccurs() {
		var seen = EnumSet.noneOf(Phase.class);
		for (long tick = 0; tick < 24000; tick++) {
			seen.add(GroundTime.phase(tick));
		}
		assertEquals(EnumSet.allOf(Phase.class), seen);
	}

	@Test
	void hippoGrazesAndWandersAshoreOnlyAtNight() {
		assertTrue(HIPPO_GRAZE.openAt(NIGHT));
		assertTrue(HIPPO_WANDER.openAt(NIGHT));
		for (long tick : List.of(DAWN, DAY, DUSK)) {
			assertFalse(HIPPO_GRAZE.openAt(tick), "graze at " + tick);
			assertFalse(HIPPO_WANDER.openAt(tick), "wander at " + tick);
		}
	}

	/** day_in_water is "not night": day, dusk and dawn, so the hippo is never without a wander. */
	@Test
	void hippoKeepsToTheWaterFromDawnToDusk() {
		assertEquals(Set.of(Phase.DAWN, Phase.DAY, Phase.DUSK), HIPPO_DAY_IN_WATER.open());
		for (Phase phase : Phase.values()) {
			assertTrue(HIPPO_WANDER.open(phase) ^ HIPPO_DAY_IN_WATER.open(phase), phase.name());
		}
	}

	/** The hippo sleeps by day only: at dawn and dusk it is awake but neither grazing nor asleep. */
	@Test
	void hippoSleepsOnlyByDay() {
		assertTrue(HIPPO_SLEEP.openAt(DAY));
		for (long tick : List.of(DAWN, DUSK, NIGHT)) {
			assertFalse(HIPPO_SLEEP.openAt(tick), "sleep at " + tick);
		}
		assertTrue(HIPPO_SLEEP.and(HIPPO_GRAZE).open().isEmpty());
	}

	/** "not day" is dusk, night and dawn, not night alone: the frog may feed and wander in the twilight. */
	@Test
	void frogsNegatedDayIncludesTheTwilight() {
		assertEquals(Set.of(Phase.DAWN, Phase.DUSK, Phase.NIGHT), FROG_FEED.open());
		assertEquals(FROG_FEED, FROG_WANDER);
		for (long tick : List.of(DAWN, DUSK, NIGHT)) {
			assertTrue(FROG_FEED.openAt(tick), "feed at " + tick);
		}
		assertFalse(FROG_FEED.openAt(DAY));
	}

	@Test
	void frogsSleepAndFeedNeverOverlapAndCoverTheDay() {
		assertTrue(FROG_SLEEP.and(FROG_FEED).open().isEmpty());
		assertEquals(Gate.ANY, FROG_SLEEP.or(FROG_FEED));
	}

	@Test
	void combinationsFollowAllAnyAndNot() {
		Gate twilight = Gate.is(Phase.DAWN).or(Gate.is(Phase.DUSK));
		assertEquals(Set.of(Phase.DAWN, Phase.DUSK), twilight.open());
		assertEquals(Set.of(Phase.DUSK), twilight.and(Gate.is(Phase.DAY).not()).and(Gate.is(Phase.DAWN).not()).open());
		assertEquals(Gate.ANY, Gate.ANY.not().not());
		assertTrue(Gate.ANY.not().open().isEmpty());
		for (Phase phase : Phase.values()) {
			assertTrue(Gate.ANY.open(phase));
		}
	}

	@Test
	void namesAreThoseOfTheVocabulary() {
		assertEquals(Phase.DUSK, Phase.named("dusk"));
		assertEquals(Gate.is(Phase.DAY).not(), Gate.of(List.of("dawn", "dusk", "night")));
		var unknown = assertThrows(IllegalArgumentException.class, () -> Phase.named("noon"));
		assertTrue(unknown.getMessage().contains("time_is"), unknown.getMessage());
		assertTrue(unknown.getMessage().contains("noon"), unknown.getMessage());
	}
}
