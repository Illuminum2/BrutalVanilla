package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.FlightRoutine;
import brutalvanilla.kit.FlightRoutine.Choice;
import brutalvanilla.kit.FlightRoutine.Feed;
import brutalvanilla.kit.FlightRoutine.FlyTo;
import brutalvanilla.kit.FlightRoutine.Now;
import brutalvanilla.kit.FlightRoutine.Rest;
import brutalvanilla.kit.FlightRoutine.Soar;
import brutalvanilla.kit.FlightRoutine.Watch;
import brutalvanilla.kit.FlightRoutine.Where;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import org.junit.jupiter.api.Test;

/**
 * The basics of a soaring bird (#449): circling on its own as its wandering (owner, #375), coming down to food, flying
 * to its ledge apart from sleeping there, and starting over after a rest. No world: where it is, its drives, the time
 * of day and the nearest carcass are inputs. Plans as merged with the raptor archetype.
 */
class FlightRoutineTest {
	static final int SECOND = 20;
	static final Action EAT = new Action("feed", "eat_ground", new Duration(4 * SECOND, 20 * SECOND));
	static final Action SLEEP = new Action("sleep", "sleep", new Duration(600 * SECOND, 1200 * SECOND));

	// mobs/golden_eagle: soar height 50, time [30, 120] (template), all [hunger_above 0.3, time_is day] (raptor);
	// feed_carrion all [hunger_above 0.6, carcass_within 64]; fly_to_perch to ledge, any [tired_above 0.5,
	// now_and_then 5]; sleep at ledge, any [tired_above 0.6, time_is night] (raptor)
	static final FlightRoutine EAGLE = new FlightRoutine(
			new Soar("soar", 50, new Duration(30 * SECOND, 120 * SECOND), 0.3),
			new Feed(EAT, 0.6, 64), new FlyTo("fly_to_perch", "ledge", 0.5, 5), new Rest(SLEEP, 0.6, true));
	// mobs/griffon_vulture: soar height 60, time [60, 300]; feed all [hunger_above 0.3, any [carcass_within 96, signal
	// food]] (the signal branch deferred); fly_to_ledge any [tired_above 0.5, time_is dusk]; sleep at ledge as above
	static final FlightRoutine VULTURE = new FlightRoutine(
			new Soar("soar", 60, new Duration(60 * SECOND, 300 * SECOND), 0.3),
			new Feed(EAT, 0.3, 96), new FlyTo("fly_to_ledge", "ledge", 0.5), new Rest(SLEEP, 0.6, true));

	static final double NONE = Double.POSITIVE_INFINITY;

	static Now day(Where where, double hunger, double tired, double carcass) {
		return new Now(where, hunger, tired, true, false, false, carcass);
	}

	static Now night(Where where, double hunger, double tired) {
		return new Now(where, hunger, tired, false, true, false, NONE);
	}

	@Test
	void hungryByDayItTakesOffAndSoars() {
		var d = EAGLE.choose(day(Where.LEDGE, 0.4, 0.1, NONE));
		assertEquals(Choice.SOAR, d.choice());
		assertTrue(d.takeOff(), "from its ledge it takes off first");
		var aloft = EAGLE.choose(day(Where.AIR, 0.4, 0.1, NONE));
		assertEquals(Choice.SOAR, aloft.choice());
		assertFalse(aloft.takeOff());
	}

	@Test
	void soaringWaitsForHungerAndDaylight() {
		assertNull(EAGLE.choose(day(Where.LEDGE, 0.3, 0.1, NONE)).choice(), "rested and fed it stays put");
		var dusk = new Now(Where.LEDGE, 0.5, 0.1, false, false, false, NONE);
		assertNull(EAGLE.choose(dusk).choice());
	}

	/** With a watch in its plan it sits on a perch by day, and hungry takes turns at it with soaring. */
	@Test
	void takesTurnsAtItsPerch() {
		var watcher = new FlightRoutine(EAGLE.soar(), EAGLE.feed(), EAGLE.flyTo(), EAGLE.rest(),
				new Watch("watch", 64, new Duration(60 * SECOND, 240 * SECOND)));
		assertEquals(Choice.WATCH, watcher.choose(day(Where.LEDGE, 0.1, 0.1, NONE)).choice(), "fed");
		assertEquals(Choice.SOAR, watcher.choose(day(Where.AIR, 0.4, 0.1, NONE)).choice(), "hungry, not its turn");
		assertEquals(Choice.WATCH, watcher.choose(turn(Where.AIR, 0.4, NONE, false)).choice());
		assertNull(watcher.choose(turn(Where.GROUND, 0.4, NONE, true)).choice(), "it is there");
		assertEquals(Choice.GO_TO_FOOD, watcher.choose(turn(Where.GROUND, 0.7, 30, true)).choice(), "food comes first");
		assertFalse(watcher.choose(night(Where.GROUND, 0.1, 0.1)).choice() == Choice.WATCH, "at night");
	}

	private static Now turn(Where where, double hunger, double carcass, boolean perched) {
		return new Now(where, hunger, 0.1, true, false, false, carcass, true, perched);
	}

	/** Its circles lie at the plan's height over its centre. */
	@Test
	void soarsAtThePlansHeight() {
		assertEquals(50, EAGLE.soarHeight(), 1e-9);
		assertEquals(60, VULTURE.soarHeight(), 1e-9);
	}

	/** The raptors' plans have no alert: a hit only wakes them, and nothing keeps them from resting again (#449). */
	@Test
	void aRestWithNoAlertHasNoRecovery() {
		var rest = new Rest(SLEEP, 0.6, true);
		assertFalse(rest.hurry());
		assertNull(rest.recovery());
	}

	@Test
	void aSoarLastsItsPlannedTime() {
		assertEquals(new Duration(600, 2400), EAGLE.soar().time());
		assertEquals(new Duration(1200, 6000), VULTURE.soar().time());
	}

	/** From the air it comes down to a carcass in reach; on the ground at the carcass it eats. */
	@Test
	void itComesDownToFoodAndEats() {
		var spotted = EAGLE.choose(day(Where.AIR, 0.7, 0.1, 50));
		assertEquals(Choice.GO_TO_FOOD, spotted.choice());
		var at = EAGLE.choose(day(Where.GROUND, 0.7, 0.1, 1));
		assertEquals(Choice.FEED, at.choice());
		assertEquals(EAT, at.action());
		assertEquals(Choice.SOAR, EAGLE.choose(day(Where.AIR, 0.7, 0.1, 64.5)).choice(), "too far: soars on");
		assertEquals(Choice.SOAR, EAGLE.choose(day(Where.AIR, 0.6, 0.1, 10)).choice(), "not hungry enough to feed");
		assertEquals(Choice.GO_TO_FOOD, VULTURE.choose(day(Where.AIR, 0.4, 0.1, 90)).choice());
	}

	/** Travel to its ledge is not sleep: it flies there first, and sleeps only once it stands on it. */
	@Test
	void flyingToItsLedgeIsApartFromSleepingThere() {
		var tired = EAGLE.choose(day(Where.AIR, 0.1, 0.7, NONE));
		assertEquals(Choice.FLY_TO_LEDGE, tired.choice());
		assertEquals("fly_to_perch", tired.behaviour());
		var onGround = EAGLE.choose(day(Where.GROUND, 0.1, 0.7, NONE));
		assertEquals(Choice.FLY_TO_LEDGE, onGround.choice());
		assertTrue(onGround.takeOff());
		var there = EAGLE.choose(day(Where.LEDGE, 0.1, 0.7, NONE));
		assertEquals(Choice.REST, there.choice());
		assertEquals(SLEEP, there.action());
	}

	/** The fly_to starts before sleep does: tired above 0.5, or its own window (the vulture's dusk). */
	@Test
	void itHeadsForTheLedgeBeforeItIsTiredEnoughToSleep() {
		assertEquals(Choice.FLY_TO_LEDGE, EAGLE.choose(day(Where.AIR, 0.4, 0.55, NONE)).choice());
		assertNull(EAGLE.choose(day(Where.LEDGE, 0.2, 0.55, NONE)).choice(), "on the ledge, not yet sleepy");
		var dusk = new Now(Where.AIR, 0.4, 0.1, false, false, true, NONE);
		assertEquals(Choice.FLY_TO_LEDGE, VULTURE.choose(dusk).choice());
	}

	/** Tired enough to be sent home, it stays there however hungry, until it has rested; food in reach still draws it. */
	@Test
	void whatSendsItHomeKeepsItThere() {
		for (double tired : new double[] {0.51, 0.55, 0.6}) {
			assertEquals(Choice.FLY_TO_LEDGE, VULTURE.choose(day(Where.AIR, 1, tired, NONE)).choice());
			assertNull(VULTURE.choose(day(Where.LEDGE, 1, tired, NONE)).choice(), "tired " + tired);
		}
		assertEquals(Choice.SOAR, VULTURE.choose(day(Where.LEDGE, 1, 0.5, NONE)).choice());
		assertEquals(Choice.GO_TO_FOOD, VULTURE.choose(day(Where.LEDGE, 1, 0.55, 50)).choice());
	}

	/** One loaded at its kill has its rest place there. */
	@Test
	void itEatsACarcassAtItsLedge() {
		assertEquals(Choice.FEED, EAGLE.choose(day(Where.LEDGE, 0.9, 0.1, 1)).choice());
		var off = EAGLE.choose(day(Where.LEDGE, 0.9, 0.1, 10));
		assertEquals(Choice.GO_TO_FOOD, off.choice());
		assertTrue(off.takeOff());
	}

	/** Sleep is tired OR night (owner); at night rest comes before hunger, by day the stronger drive wins. */
	@Test
	void nightSendsItToSleepBeforeFood() {
		assertEquals(Choice.REST, EAGLE.choose(night(Where.LEDGE, 0.9, 0.0)).choice());
		assertEquals(Choice.FLY_TO_LEDGE, EAGLE.choose(night(Where.AIR, 0.9, 0.0)).choice());
		assertEquals(Choice.FEED, EAGLE.choose(day(Where.GROUND, 0.9, 0.7, 1)).choice());
		assertEquals(Choice.FLY_TO_LEDGE, EAGLE.choose(day(Where.GROUND, 0.7, 0.9, 1)).choice());
	}

	/** Recovery: asleep on the ledge by night, then by day it takes off, soars, comes down, eats and goes back. */
	@Test
	void aWholeDayFromLedgeToLedge() {
		assertEquals(Choice.REST, VULTURE.choose(night(Where.LEDGE, 0.5, 0.2)).choice());
		var morning = VULTURE.choose(day(Where.LEDGE, 0.5, 0.0, NONE));
		assertEquals(Choice.SOAR, morning.choice());
		assertTrue(morning.takeOff());
		assertEquals(Choice.GO_TO_FOOD, VULTURE.choose(day(Where.AIR, 0.5, 0.1, 80)).choice());
		assertEquals(Choice.FEED, VULTURE.choose(day(Where.GROUND, 0.5, 0.1, 0.5)).choice());
		assertNull(VULTURE.choose(day(Where.GROUND, 0.0, 0.1, 0.5)).choice(), "fed, on the ground: idle");
		var dusk = new Now(Where.GROUND, 0.0, 0.2, false, false, true, NONE);
		var home = VULTURE.choose(dusk);
		assertEquals(Choice.FLY_TO_LEDGE, home.choice());
		assertTrue(home.takeOff());
	}

	/** With nothing to keep it up, a bird in the air goes back to its ledge rather than hanging there. */
	@Test
	void nothingToDoAloftSendsItHome() {
		var d = EAGLE.choose(day(Where.AIR, 0.1, 0.1, NONE));
		assertEquals(Choice.FLY_TO_LEDGE, d.choice());
		assertTrue(d.reason().contains("nothing"), d.reason());
	}

	@Test
	void invalidPlanDataNamesItsKey() {
		var height = assertThrows(IllegalArgumentException.class,
				() -> new Soar("soar", 0, new Duration(600, 2400), 0.3));
		assertTrue(height.getMessage().contains("soar.height"), height.getMessage());
		var within = assertThrows(IllegalArgumentException.class, () -> new Feed(EAT, 0.6, -1));
		assertTrue(within.getMessage().contains("carcass_within"), within.getMessage());
		var minutes = assertThrows(IllegalArgumentException.class, () -> new FlyTo("fly_to_perch", "ledge", 0.5, -1));
		assertTrue(minutes.getMessage().contains("fly_to_perch.starts.now_and_then"), minutes.getMessage());
		assertEquals(0, new FlyTo("fly_to_ledge", "ledge", 0.5).minutes(), "no now_and_then");
	}

	@Test
	void aHuntComesAfterADueRestAndCarrionInReach() {
		assertTrue(EAGLE.mayHunt(day(Where.AIR, 0.7, 0.1, NONE)));
		assertTrue(EAGLE.mayHunt(day(Where.AIR, 0.7, 0.65, NONE)), "hungrier than tired");
		assertFalse(EAGLE.mayHunt(day(Where.AIR, 0.6, 0.7, NONE)), "tired");
		assertFalse(EAGLE.mayHunt(night(Where.LEDGE, 0.9, 0)), "night");
		assertFalse(EAGLE.mayHunt(day(Where.AIR, 0.7, 0.1, 50)), "carrion in reach");
	}

	@Test
	void atItsOwnKillItEatsWhateverItsHunger() {
		var kill = EAGLE.atKill(new Action("eat_kill", "eat_ground", new Duration(400, 1200)), 48);
		assertEquals("eat_kill", kill.choose(day(Where.GROUND, 0, 0.1, 1)).behaviour());
		assertEquals(Choice.GO_TO_FOOD, kill.choose(day(Where.AIR, 0, 0.1, 5)).choice());
		assertEquals(Choice.FLY_TO_LEDGE, kill.choose(night(Where.GROUND, 0.9, 0)).choice(), "leaves it at night");
	}
}
