package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundFood.Observation;
import brutalvanilla.kit.GroundFood.Source;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.SwimRoutine;
import brutalvanilla.kit.SwimRoutine.Choice;
import brutalvanilla.kit.SwimRoutine.Feed;
import brutalvanilla.kit.SwimRoutine.Rest;
import brutalvanilla.kit.SwimRoutine.RestRule;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The basics of an animal that lives in the water (#448): wander inside its {@code stay_in} zones, feed on a source
 * found in water, rest where it swims, and get back to water when it finds itself out of it. No world: the zone it is
 * in, the food it sees and whether water is in reach are inputs. Plans as merged; seagrass's zones from
 * style/sources.toml (water, deep).
 */
class SwimRoutineTest {
	static final Source SEAGRASS = new Source("seagrass", Set.of("water", "deep"));
	static final Action GRAZE = new Action("feed", "graze", new Duration(80, 400));
	static final Action SLEEP = new Action("sleep", "sleep", new Duration(600, 1200));

	// mobs/green_sea_turtle: wander swim, stay_in water, range 32 (template); feed graze on seagrass, hunger_above 0.3
	// (bank_dweller); sleep any [tired_above 0.6, time_is night], no place
	static final SwimRoutine TURTLE = new SwimRoutine(Set.of("water"), 32,
			new Feed(GRAZE, new GroundFood(List.of(new GroundFood.Diet("seagrass", null))), SEAGRASS, 0.3),
			new Rest(SLEEP, 0.6, RestRule.TIRED_OR_WINDOW, null));
	// mobs/grey_seal's rest shape: sleep at = "bank", which needs leaving the water
	static final SwimRoutine BANK_SLEEPER = new SwimRoutine(Set.of("water"), 32,
			new Feed(GRAZE, new GroundFood(List.of(new GroundFood.Diet("seagrass", null))), SEAGRASS, 0.3),
			new Rest(SLEEP, 0.6, RestRule.TIRED_ONLY, "bank"));

	static final List<Observation> SEAGRASS_HERE = List.of(new Observation("seagrass", "water"));

	@Test
	void restedAndFedItWandersInTheWater() {
		var d = TURTLE.choose(0.1, 0.1, false, "water", List.of(), true);
		assertEquals(Choice.WANDER, d.choice());
		assertNull(d.action());
	}

	@Test
	void hungryOnSeagrassItFeeds() {
		var d = TURTLE.choose(0.5, 0.1, false, "water", SEAGRASS_HERE, true);
		assertEquals(Choice.FEED, d.choice());
		assertEquals(GRAZE, d.action());
	}

	@Test
	void feedingWaitsForHungerAboveTheThresholdAndForFood() {
		assertEquals(Choice.WANDER, TURTLE.choose(0.3, 0.1, false, "water", SEAGRASS_HERE, true).choice());
		var none = TURTLE.choose(0.9, 0.1, false, "water", List.of(), true);
		assertEquals(Choice.WANDER, none.choice());
		assertTrue(none.reason().contains("no seagrass"), none.reason());
	}

	/** Seagrass grows in water and deep water; the diet does not narrow it, so it never counts in the shallows. */
	@Test
	void seagrassInTheShallowsIsNoFood() {
		var d = TURTLE.choose(0.9, 0.1, false, "shallows", List.of(new Observation("seagrass", "shallows")), true);
		assertEquals(Choice.RETURN, d.choice(), "the shallows are not in stay_in water");
	}

	/** {@code any}: tired OR night (owner, #375). In the sleep window rest comes before ordinary hunger. */
	@Test
	void itSleepsWhenTiredOrAtNight() {
		assertEquals(Choice.REST, TURTLE.choose(0.1, 0.7, false, "water", List.of(), true).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.1, 0.0, true, "water", List.of(), true).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.9, 0.0, true, "water", SEAGRASS_HERE, true).choice());
		assertEquals(Choice.WANDER, TURTLE.choose(0.1, 0.6, false, "water", List.of(), true).choice());
	}

	/** By day only tiredness asks for rest, and then the stronger drive wins, as GroundPlan.choose does. */
	@Test
	void byDayTheStrongerDriveWins() {
		assertEquals(Choice.FEED, TURTLE.choose(0.9, 0.7, false, "water", SEAGRASS_HERE, true).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.7, 0.9, false, "water", SEAGRASS_HERE, true).choice());
	}

	@Test
	void restRulesCombineTirednessAndWindowAsWritten() {
		assertTrue(RestRule.TIRED_ONLY.due(true, false));
		assertFalse(RestRule.TIRED_ONLY.due(false, true));
		assertTrue(RestRule.TIRED_AND_WINDOW.due(true, true));
		assertFalse(RestRule.TIRED_AND_WINDOW.due(true, false));
		assertFalse(RestRule.TIRED_AND_WINDOW.due(false, true));
		assertTrue(RestRule.TIRED_OR_WINDOW.due(false, true));
		assertTrue(RestRule.TIRED_OR_WINDOW.due(true, false));
		assertFalse(RestRule.TIRED_OR_WINDOW.due(false, false));
	}

	/** Out of its zones (a wave, a flee onto the beach, a drained pool) it heads back while water is in reach. */
	@Test
	void outOfTheWaterItReturnsWhileWaterIsInReach() {
		var d = TURTLE.choose(0.9, 0.9, true, "ground", SEAGRASS_HERE, true);
		assertEquals(Choice.RETURN, d.choice());
		var stranded = TURTLE.choose(0.1, 0.1, false, "ground", List.of(), false);
		assertNull(stranded.choice());
		assertTrue(stranded.reason().contains("no water"), stranded.reason());
	}

	/** Losing the water ends a bout; back in the water the routine picks again, so it recovers by itself. */
	@Test
	void aBoutEndsOutOfTheWaterAndTheRoutineRecovers() {
		assertTrue(TURTLE.continues(Choice.FEED, 0.5, 0.1, false, "water", SEAGRASS_HERE));
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.1, false, "ground", SEAGRASS_HERE));
		assertFalse(TURTLE.continues(Choice.REST, 0.1, 0.9, true, "ground", List.of()));
		assertEquals(Choice.RETURN, TURTLE.choose(0.5, 0.1, false, "ground", List.of(), true).choice());
		assertEquals(Choice.FEED, TURTLE.choose(0.5, 0.1, false, "water", SEAGRASS_HERE, true).choice());
	}

	/** A bout runs until its food is gone or rest is due; a sleep ends when neither tiredness nor night asks for it. */
	@Test
	void boutsEndByTheirOwnReasons() {
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.1, false, "water", List.of()), "food gone");
		assertTrue(TURTLE.continues(Choice.REST, 0.9, 0.0, true, "water", List.of()), "night holds the sleep");
		assertFalse(TURTLE.continues(Choice.REST, 0.1, 0.0, false, "water", List.of()), "rested by day: wakes");
		assertFalse(TURTLE.continues(Choice.WANDER, 0.1, 0.1, false, "water", List.of()));
	}

	/**
	 * The sleep time decides between bouts, not within one (owner's rule on #385, as GroundRoutine in #408): a meal
	 * under way goes on when night falls and ends only once tiredness is at least hunger.
	 */
	@Test
	void aMealUnderWayEndsOnlyForTheStrongerDrive() {
		assertEquals(Choice.REST, TURTLE.choose(0.5, 0.0, true, "water", SEAGRASS_HERE, true).choice(),
				"between bouts night comes first");
		assertTrue(TURTLE.continues(Choice.FEED, 0.5, 0.0, true, "water", SEAGRASS_HERE), "night: the meal goes on");
		assertTrue(TURTLE.continues(Choice.FEED, 0.8, 0.7, false, "water", SEAGRASS_HERE), "tired, hungrier: goes on");
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.5, true, "water", SEAGRASS_HERE), "night, as tired as hungry");
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.7, false, "water", SEAGRASS_HERE), "tired over hungry");
		assertTrue(BANK_SLEEPER.continues(Choice.FEED, 0.5, 0.9, false, "water", SEAGRASS_HERE),
				"a rest on land is deferred and never ends a meal");
	}

	/** Rest at a bank or burrow needs leaving the water: deferred by name, never played in the water. */
	@Test
	void restAtAPlaceOnLandIsDeferred() {
		var d = BANK_SLEEPER.choose(0.1, 0.9, false, "water", List.of(), true);
		assertEquals(Choice.WANDER, d.choice());
		assertTrue(d.reason().contains("sleep.at = bank"), d.reason());
		assertEquals(List.of("sleep.at = bank: needs leaving the water"), BANK_SLEEPER.deferred());
		assertTrue(TURTLE.deferred().isEmpty());
	}

	@Test
	void wanderTargetsStayInItsZonesAndRange() {
		var random = new Random(7);
		// Water where x < 10; land beyond.
		SwimRoutine.ZoneAt pool = (x, y, z) -> x < 10 ? "water" : "ground";
		for (int i = 0; i < 200; i++) {
			double[] target = TURTLE.wanderTarget(random, 0, 60, 0, pool);
			assertNotNull(target);
			assertTrue(target[0] < 10, "in the water");
			assertTrue(Math.hypot(target[0], target[2]) <= 32, "within range");
		}
		assertNull(TURTLE.wanderTarget(random, 0, 60, 0, (x, y, z) -> "ground"), "no water within range");
	}

	@Test
	void invalidPlanDataNamesItsKey() {
		var zones = assertThrows(IllegalArgumentException.class, () -> new SwimRoutine(Set.of(), 32, TURTLE.feed(),
				TURTLE.rest()));
		assertTrue(zones.getMessage().contains("stay_in"), zones.getMessage());
		var range = assertThrows(IllegalArgumentException.class, () -> new SwimRoutine(Set.of("water"), 0,
				TURTLE.feed(), TURTLE.rest()));
		assertTrue(range.getMessage().contains("range"), range.getMessage());
	}
}
