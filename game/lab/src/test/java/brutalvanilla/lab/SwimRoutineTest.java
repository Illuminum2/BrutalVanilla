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
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.SwimRoutine;
import brutalvanilla.kit.SwimRoutine.Ashore;
import brutalvanilla.kit.SwimRoutine.Choice;
import brutalvanilla.kit.SwimRoutine.Feed;
import brutalvanilla.kit.SwimRoutine.HaulOut;
import brutalvanilla.kit.SwimRoutine.Place;
import brutalvanilla.kit.SwimRoutine.Rest;
import brutalvanilla.kit.SwimRoutine.RestRule;
import brutalvanilla.kit.SwimThreats;
import brutalvanilla.kit.ThreatStart;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The basics of an animal that lives in the water (#448): wander inside its {@code stay_in} zones, feed on a source
 * found in water, rest where it swims or at its place on land, and get back to water when it finds itself out of it. No world: the zone it is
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
	// mobs/grey_seal's rest shape: sleep at = "bank", tired_above 0.6, ground walk 0.5
	static final SwimRoutine BANK_SLEEPER = new SwimRoutine(Set.of("water"), 32,
			new Feed(GRAZE, new GroundFood(List.of(new GroundFood.Diet("seagrass", null))), SEAGRASS, 0.3),
			new Rest(SLEEP, 0.6, RestRule.TIRED_ONLY, new Ashore(new GroundRestPlace("bank", "ground"), 0.5F)));
	// mobs/platypus's: sleep at = "burrow", all [tired_above 0.6, time_is day], ground walk 0.3
	static final SwimRoutine BURROW_SLEEPER = new SwimRoutine(Set.of("water"), 32, BANK_SLEEPER.feed(),
			new Rest(SLEEP, 0.6, RestRule.TIRED_AND_WINDOW, new Ashore(new GroundRestPlace("burrow", "burrow"), 0.3F)));
	// mobs/walrus's: sleep all [tired_above 0.6, not in_zone water], haul_out into ground from tired_above 0.5
	static final SwimRoutine WALRUS = new SwimRoutine(Set.of("water"), 32, BANK_SLEEPER.feed(),
			new Rest(SLEEP, 0.6, RestRule.TIRED_ONLY,
					new Ashore(GroundRestPlace.ANYWHERE, 0.5F, new HaulOut("haul_out", "haul_out", 0.5))));

	static final List<Observation> SEAGRASS_HERE = List.of(new Observation("seagrass", "water"));

	@Test
	void restedAndFedItWandersInTheWater() {
		var d = TURTLE.choose(0.1, 0.1, false, "water", List.of(), true, Place.NONE);
		assertEquals(Choice.WANDER, d.choice());
		assertNull(d.action());
	}

	@Test
	void hungryOnSeagrassItFeeds() {
		var d = TURTLE.choose(0.5, 0.1, false, "water", SEAGRASS_HERE, true, Place.NONE);
		assertEquals(Choice.FEED, d.choice());
		assertEquals(GRAZE, d.action());
	}

	@Test
	void feedingWaitsForHungerAboveTheThresholdAndForFood() {
		assertEquals(Choice.WANDER, TURTLE.choose(0.3, 0.1, false, "water", SEAGRASS_HERE, true, Place.NONE).choice());
		var none = TURTLE.choose(0.9, 0.1, false, "water", List.of(), true, Place.NONE);
		assertEquals(Choice.WANDER, none.choice());
		assertTrue(none.reason().contains("no seagrass"), none.reason());
	}

	/** The stronger drive wins over food it still has to swim to, as over food under it. */
	@Test
	void hungryItSwimsToFoodInReach() {
		var d = TURTLE.choose(0.9, 0.7, false, "water", List.of(), true, Place.NONE, true);
		assertEquals(Choice.TO_FOOD, d.choice());
		assertTrue(d.reason().contains("seagrass"), d.reason());
		assertEquals(Choice.FEED, TURTLE.choose(0.9, 0.7, false, "water", SEAGRASS_HERE, true, Place.NONE, true).choice());
		assertEquals(Choice.WANDER, TURTLE.choose(0.3, 0.1, false, "water", List.of(), true, Place.NONE, true).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.7, 0.9, false, "water", List.of(), true, Place.NONE, true).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.9, 0.0, true, "water", List.of(), true, Place.NONE, true).choice());
		assertEquals(Choice.RETURN, TURTLE.choose(0.9, 0.0, false, "ground", List.of(), true, Place.NONE, true).choice());
	}

	/** Seagrass grows in water and deep water; the diet does not narrow it, so it never counts in the shallows. */
	@Test
	void seagrassInTheShallowsIsNoFood() {
		var d = TURTLE.choose(0.9, 0.1, false, "shallows", List.of(new Observation("seagrass", "shallows")), true, Place.NONE);
		assertEquals(Choice.RETURN, d.choice(), "the shallows are not in stay_in water");
	}

	/** {@code any}: tired OR night (owner, #375). In the sleep window rest comes before ordinary hunger. */
	@Test
	void itSleepsWhenTiredOrAtNight() {
		assertEquals(Choice.REST, TURTLE.choose(0.1, 0.7, false, "water", List.of(), true, Place.NONE).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.1, 0.0, true, "water", List.of(), true, Place.NONE).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.9, 0.0, true, "water", SEAGRASS_HERE, true, Place.NONE).choice());
		assertEquals(Choice.WANDER, TURTLE.choose(0.1, 0.6, false, "water", List.of(), true, Place.NONE).choice());
	}

	/** By day only tiredness asks for rest, and then the stronger drive wins, as GroundPlan.choose does. */
	@Test
	void byDayTheStrongerDriveWins() {
		assertEquals(Choice.FEED, TURTLE.choose(0.9, 0.7, false, "water", SEAGRASS_HERE, true, Place.NONE).choice());
		assertEquals(Choice.REST, TURTLE.choose(0.7, 0.9, false, "water", SEAGRASS_HERE, true, Place.NONE).choice());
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

	/** Out of its zones (a wave, a flee onto the beach, a drained pool) it heads back, or on to look for water with none in reach. */
	@Test
	void outOfTheWaterItReturnsOrLooksForWater() {
		var d = TURTLE.choose(0.9, 0.9, true, "ground", SEAGRASS_HERE, true, Place.NONE);
		assertEquals(Choice.RETURN, d.choice());
		var stranded = TURTLE.choose(0.1, 0.1, false, "ground", List.of(), false, Place.NONE);
		assertEquals(Choice.SEEK, stranded.choice());
		assertTrue(stranded.reason().contains("no water"), stranded.reason());
	}

	/** Losing the water ends a bout; back in the water the routine picks again, so it recovers by itself. */
	@Test
	void aBoutEndsOutOfTheWaterAndTheRoutineRecovers() {
		assertTrue(TURTLE.continues(Choice.FEED, 0.5, 0.1, false, "water", SEAGRASS_HERE, Place.NONE));
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.1, false, "ground", SEAGRASS_HERE, Place.NONE));
		assertFalse(TURTLE.continues(Choice.REST, 0.1, 0.9, true, "ground", List.of(), Place.NONE));
		assertEquals(Choice.RETURN, TURTLE.choose(0.5, 0.1, false, "ground", List.of(), true, Place.NONE).choice());
		assertEquals(Choice.FEED, TURTLE.choose(0.5, 0.1, false, "water", SEAGRASS_HERE, true, Place.NONE).choice());
	}

	/** A bout runs until its food is gone or rest is due; a sleep ends when neither tiredness nor night asks for it. */
	@Test
	void boutsEndByTheirOwnReasons() {
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.1, false, "water", List.of(), Place.NONE), "food gone");
		assertTrue(TURTLE.continues(Choice.REST, 0.9, 0.0, true, "water", List.of(), Place.NONE), "night holds the sleep");
		assertFalse(TURTLE.continues(Choice.REST, 0.1, 0.0, false, "water", List.of(), Place.NONE), "rested by day: wakes");
		assertFalse(TURTLE.continues(Choice.WANDER, 0.1, 0.1, false, "water", List.of(), Place.NONE));
	}

	/**
	 * The sleep time decides between bouts, not within one (owner's rule on #385, as GroundRoutine in #408): a meal
	 * under way goes on when night falls and ends only once tiredness is at least hunger.
	 */
	@Test
	void aMealUnderWayEndsOnlyForTheStrongerDrive() {
		assertEquals(Choice.REST, TURTLE.choose(0.5, 0.0, true, "water", SEAGRASS_HERE, true, Place.NONE).choice(),
				"between bouts night comes first");
		assertTrue(TURTLE.continues(Choice.FEED, 0.5, 0.0, true, "water", SEAGRASS_HERE, Place.NONE), "night: the meal goes on");
		assertTrue(TURTLE.continues(Choice.FEED, 0.8, 0.7, false, "water", SEAGRASS_HERE, Place.NONE),
				"tired, hungrier: goes on");
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.5, true, "water", SEAGRASS_HERE, Place.NONE),
				"night, as tired as hungry");
		assertFalse(TURTLE.continues(Choice.FEED, 0.5, 0.7, false, "water", SEAGRASS_HERE, Place.NONE), "tired over hungry");
		assertTrue(BANK_SLEEPER.continues(Choice.FEED, 0.5, 0.9, false, "water", SEAGRASS_HERE, Place.NONE),
				"no bank in reach never ends a meal");
		assertFalse(BANK_SLEEPER.continues(Choice.FEED, 0.5, 0.9, false, "water", SEAGRASS_HERE, Place.IN_REACH),
				"tired over hungry with a bank in reach");
	}

	/** Rest at a bank is never played in the water: it goes ashore, sleeps there and heads back when rested. */
	@Test
	void aRestOnLandGoesThereAndComesBack() {
		var tired = BANK_SLEEPER.choose(0.1, 0.9, false, "water", List.of(), true, Place.IN_REACH);
		assertEquals(Choice.ASHORE, tired.choice());
		assertEquals("tired, going to its bank", tired.reason());
		assertEquals(Choice.ASHORE, BANK_SLEEPER.choose(0.1, 0.9, false, "ground", List.of(), true, Place.IN_REACH)
				.choice(), "out of the water, on its way");
		var there = BANK_SLEEPER.choose(0.1, 0.9, false, "ground", List.of(), true, Place.HERE);
		assertEquals(Choice.REST, there.choice());
		assertEquals(SLEEP, there.action());
		assertTrue(BANK_SLEEPER.continues(Choice.REST, 0.9, 0.9, false, "ground", List.of(), Place.NONE), "sleeps on");
		assertFalse(BANK_SLEEPER.continues(Choice.REST, 0.1, 0.9, false, "water", List.of(), Place.NONE), "flooded");
		assertEquals(Choice.RETURN, BANK_SLEEPER.choose(0.1, 0.0, false, "ground", List.of(), true, Place.NONE)
				.choice(), "rested: back");
	}

	@Test
	void withNoRestPlaceInReachItSwimsOn() {
		var d = BANK_SLEEPER.choose(0.1, 0.9, false, "water", List.of(), true, Place.NONE);
		assertEquals(Choice.WANDER, d.choice());
		assertEquals("tired, no bank in reach", d.reason());
		assertEquals(Choice.RETURN, BANK_SLEEPER.choose(0.1, 0.9, false, "ground", List.of(), true, Place.NONE)
				.choice(), "stranded off its place: back to the water");
	}

	/** The stronger drive wins between feeding here and resting ashore, as it does for a rest in the water. */
	@Test
	void hungrierThanTiredItFeedsBeforeGoingAshore() {
		assertEquals(Choice.FEED, BANK_SLEEPER.choose(0.9, 0.7, false, "water", SEAGRASS_HERE, true, Place.IN_REACH)
				.choice());
		assertEquals(Choice.ASHORE, BANK_SLEEPER.choose(0.7, 0.9, false, "water", SEAGRASS_HERE, true, Place.IN_REACH)
				.choice());
		assertEquals(Choice.ASHORE, BANK_SLEEPER.choose(0.9, 0.7, false, "water", List.of(), true, Place.IN_REACH)
				.choice(), "hungry with nothing here");
	}

	/** {@code all [tired, day]}: the platypus leaves for its burrow only when tired by day, and wakes at dusk. */
	@Test
	void aDaySleeperGoesAshoreOnlyByDay() {
		assertFalse(BURROW_SLEEPER.seeksPlace(0.9, false));
		assertFalse(BURROW_SLEEPER.seeksPlace(0.5, true));
		assertTrue(BURROW_SLEEPER.seeksPlace(0.9, true));
		assertFalse(TURTLE.seeksPlace(0.9, true), "it rests in the water");
		assertEquals(Choice.WANDER, BURROW_SLEEPER.choose(0.1, 0.9, false, "water", List.of(), true, Place.IN_REACH)
				.choice());
		assertEquals(Choice.ASHORE, BURROW_SLEEPER.choose(0.1, 0.9, true, "water", List.of(), true, Place.IN_REACH)
				.choice());
		assertTrue(BURROW_SLEEPER.continues(Choice.REST, 0.1, 0.9, true, "burrow", List.of(), Place.HERE));
		assertFalse(BURROW_SLEEPER.continues(Choice.REST, 0.1, 0.9, false, "burrow", List.of(), Place.HERE), "dusk");
	}

	/** It hauls out before it is tired enough to sleep, waits on land rather than slide back, sleeps and returns. */
	@Test
	void aHaulOutLeavesTheWaterBeforeSleepIsDue() {
		assertFalse(WALRUS.seeksPlace(0.5, false));
		assertEquals(Choice.WANDER, WALRUS.choose(0.1, 0.5, false, "water", List.of(), true, Place.NONE).choice());
		var out = WALRUS.choose(0.1, 0.55, false, "water", List.of(), true, Place.IN_REACH);
		assertEquals(Choice.ASHORE, out.choice());
		assertEquals("tired, going to land", out.reason());
		var waits = WALRUS.choose(0.1, 0.55, false, "ground", List.of(), true, Place.HERE);
		assertNull(waits.choice(), "neither asleep nor back in the water");
		assertTrue(waits.reason().contains("not tired enough"), waits.reason());
		assertEquals(Choice.REST, WALRUS.choose(0.1, 0.61, false, "ground", List.of(), true, Place.HERE).choice());
		assertEquals(Choice.RETURN, WALRUS.choose(0.1, 0.0, false, "ground", List.of(), true, Place.NONE).choice());
		assertEquals("tired, no land in reach",
				WALRUS.choose(0.1, 0.55, false, "water", List.of(), true, Place.NONE).reason());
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
	void fleeTargetsLeadAwayFromTheThreat() {
		var random = new Random(7);
		// Water where x < 10, the threat on the shore side.
		SwimRoutine.ZoneAt pool = (x, y, z) -> x < 10 ? "water" : "ground";
		for (int i = 0; i < 200; i++) {
			double[] target = TURTLE.fleeTarget(random, 0, 60, 0, 5, 0, pool);
			assertNotNull(target);
			assertTrue(target[0] <= 0, "not past the threat");
			assertTrue(Math.hypot(target[0] - 5, target[2]) > 5, "farther than now");
		}
		assertNull(TURTLE.fleeTarget(random, 0, 60, 0, -5, 0, (x, y, z) -> x < 0 ? "water" : "ground"), "cornered");
	}

	@Test
	void answersThreatsByItsPlan() {
		int never = Integer.MAX_VALUE / 2;
		double none = Double.POSITIVE_INFINITY;
		var alone = new SwimThreats.Plan(null, new SwimThreats.Flee("flee", 0, 3.4F, 6, 100, 12,
				new GroundPlan.Duration(200, 400), false), 1);
		assertEquals(SwimThreats.Response.FLEE, alone.respond(5, 0, 1000, false, false));
		assertNull(alone.respond(7, 0, 1000, true, true));
		var plan = new SwimThreats.Plan(new GroundPlan.Alert("alert", null, 12, true, false, 200),
				new SwimThreats.Flee("flee", 1, 2, 10, 100, 32, new GroundPlan.Duration(200, 400), false), 1);
		assertNull(plan.respond(13, never, never, false, false), "beyond its alert's distance");
		assertEquals(SwimThreats.Response.ALERT, plan.respond(12, 0, never, false, false));
		assertEquals(SwimThreats.Response.FLEE, plan.respond(10, 0, never, false, false));
		assertEquals(SwimThreats.Response.FLEE, plan.respond(30, 0, 99, false, true), "after a hit from afar");
		assertEquals(SwimThreats.Response.ALERT, plan.respond(30, 0, 100, false, true));
		assertEquals(SwimThreats.Response.ALERT, plan.respond(none, never, never, true, false), "a neighbour's alarm");
		assertEquals(SwimThreats.Response.ALERT, plan.respond(none, 199, never, false, true));
		assertNull(plan.respond(none, 200, never, false, true), "gone for its threat_gone");
		assertTrue(plan.flee().ends(32, 0, 200));
		assertTrue(plan.flee().ends(5, 200, 200));
		assertFalse(plan.flee().ends(5, 199, 200));
	}

	/** The great white shark's: it warns what comes near, charges what stays or hits it, and flees what is heavier. */
	@Test
	void standsItsGroundByItsPlan() {
		int never = Integer.MAX_VALUE / 2;
		var plan = new SwimThreats.Plan(null, new SwimThreats.Flee("flee", 0, 6.9F, 32, 0, 64,
				new GroundPlan.Duration(200, 400), false, null, 0, ThreatStart.any(ThreatStart.all(
						ThreatStart.heavier(1100), ThreatStart.within(32)))), 1, null,
				new GroundPlan.Warn(new GroundPlan.Action("warn", "warn", new GroundPlan.Duration(40, 120)), 8),
				new GroundPlan.Defend("defend", "attack", 0, 80, 100, 16), 6.9F);
		assertEquals(32, plan.senses());
		assertNull(plan.respond(facts(20, never, false, 0, 100), 0, false, false), "a light one far off");
		assertEquals(SwimThreats.Response.WARN, plan.respond(facts(8, never, false, 0, 100), 0, false, false));
		assertEquals(SwimThreats.Response.WARN, plan.respond(facts(8, never, true, 79, 100), 0, false, true), "waits");
		assertEquals(SwimThreats.Response.DEFEND, plan.respond(facts(8, never, true, 80, 100), 0, false, true));
		assertEquals(SwimThreats.Response.DEFEND, plan.respond(facts(12, 0, false, 0, 100), 0, false, false), "hit");
		assertNull(plan.respond(facts(17, 0, false, 0, 100), 0, false, true), "hit from too far off");
		assertEquals(SwimThreats.Response.FLEE, plan.respond(facts(8, 0, true, 80, 2000), 0, false, true), "a tie");
	}

	private static ThreatStart.Facts facts(double distance, int sinceHurt, boolean warned, int stayed, double mass) {
		return new ThreatStart.Facts(distance, sinceHurt, warned, stayed, 0, mass, false, false, Double.POSITIVE_INFINITY);
	}

	@Test
	void invalidPlanDataNamesItsKey() {
		var zones = assertThrows(IllegalArgumentException.class, () -> new SwimRoutine(Set.of(), 32, TURTLE.feed(),
				TURTLE.rest()));
		assertTrue(zones.getMessage().contains("stay_in"), zones.getMessage());
		var range = assertThrows(IllegalArgumentException.class, () -> new SwimRoutine(Set.of("water"), 0,
				TURTLE.feed(), TURTLE.rest()));
		assertTrue(range.getMessage().contains("range"), range.getMessage());
		assertThrows(IllegalArgumentException.class, () -> new Ashore(GroundRestPlace.ANYWHERE, 0.5F));
		var walk = assertThrows(IllegalArgumentException.class, () -> new Ashore(BANK_SLEEPER.rest().ashore().at(), 0));
		assertTrue(walk.getMessage().contains("ground.walk"), walk.getMessage());
	}
}
