package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.kit.PredatorFeed.Carcass;
import brutalvanilla.kit.PredatorFeed.CarrionFeed;
import brutalvanilla.kit.PredatorFeed.Decision;
import brutalvanilla.kit.PredatorFeed.Kind;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Feeding on carrion apart from eating an own kill (#450), from explicit observations and without a world. The plans
 * are the merged ones named on each; carrion's zones are those of style/sources.toml (ground, shallows). Getting a
 * kill (hunt, pursuit, the strike) is not here: an own kill is an input.
 */
class PredatorFeedTest {
	static final Set<String> CARRION_ZONES = Set.of("ground", "shallows");

	// mobs/spotted_hyena: scavenge = feed carrion, all [hunger_above 0.3, carcass_within 32]; eat_kill from pack_hunter;
	// diet carrion with no where, so both of carrion's zones
	static final PredatorFeed HYENA = new PredatorFeed(
			new CarrionFeed("scavenge", 0.3, 32.0, CARRION_ZONES), "eat_kill");
	// mobs/griffon_vulture: feed carrion, all [hunger_above 0.3, any [carcass_within 96, signal food]]; diet carrion only
	// on the ground; eat_kill = false (it never kills)
	static final PredatorFeed VULTURE = new PredatorFeed(
			new CarrionFeed("feed", 0.3, 96.0, Set.of("ground")), null);
	// mobs/polar_bear: forage = feed carrion, hunger_above 0.3 from omnivore, no carcass_within: only where it stands
	static final PredatorFeed POLAR_BEAR = new PredatorFeed(
			new CarrionFeed("forage", 0.3, null, CARRION_ZONES), "eat_kill");
	// mobs/grey_wolf: takes animals, eat_kill, no carrion in its diet
	static final PredatorFeed WOLF = new PredatorFeed(null, "eat_kill");
	// mobs/bear: carrion in its diet, but no feed behaviour names it (forage is fruit); eat_kill from omnivore
	static final PredatorFeed BEAR = new PredatorFeed(null, "eat_kill");

	static Carcass carrion(double distance, String zone) {
		return new Carcass(distance, zone, false, false);
	}

	static Carcass ownKill(double distance) {
		return new Carcass(distance, "ground", true, true);
	}

	@Test
	void hungryHyenaScavengesACarcassWithinItsDistance() {
		Decision d = HYENA.decide(0.5, List.of(carrion(20, "ground")));
		assertEquals(Kind.CARRION, d.kind());
		assertEquals("scavenge", d.behaviour());
		assertEquals(20, d.target().distance());
	}

	@Test
	void carrionWaitsForHungerAndDistance() {
		assertNull(HYENA.decide(0.3, List.of(carrion(5, "ground"))).kind(), "hunger must be above 0.3, not at it");
		assertNull(HYENA.decide(0.9, List.of(carrion(32.5, "ground"))).kind());
		assertEquals(Kind.CARRION, HYENA.decide(0.9, List.of(carrion(32, "ground"))).kind());
		var none = HYENA.decide(0.9, List.of());
		assertNull(none.kind());
		assertEquals("no carcass sensed", none.reason());
	}

	/** A kill counts as carrion only once its hunter has left it (style/sources.toml). */
	@Test
	void aKillWithItsHunterStillAtItIsNotCarrion() {
		var guarded = new Carcass(4, "ground", false, true);
		var d = HYENA.decide(0.9, List.of(guarded));
		assertNull(d.kind());
		assertTrue(d.reason().contains("hunter"), d.reason());
	}

	@Test
	void theDietsZonesNarrowWhereCarrionIsEaten() {
		assertEquals(Kind.CARRION, HYENA.decide(0.9, List.of(carrion(10, "shallows"))).kind());
		var wet = VULTURE.decide(0.9, List.of(carrion(10, "shallows")));
		assertNull(wet.kind());
		assertTrue(wet.reason().contains("shallows"), wet.reason());
		assertNull(HYENA.decide(0.9, List.of(carrion(10, "water"))).kind());
		assertEquals(Kind.CARRION, VULTURE.decide(0.9, List.of(carrion(90, "ground"))).kind());
	}

	/** With no carcass_within the feed template's range of 0 holds: only a carcass where it stands. */
	@Test
	void withoutCarcassWithinOnlyACarcassUnderfootCounts() {
		assertEquals(Kind.CARRION, POLAR_BEAR.decide(0.5, List.of(carrion(1, "ground"))).kind());
		assertNull(POLAR_BEAR.decide(0.5, List.of(carrion(6, "ground"))).kind());
	}

	@Test
	void nearestEligibleCarcassIsChosen() {
		var far = carrion(25, "ground");
		var near = carrion(8, "shallows");
		var guarded = new Carcass(2, "ground", false, true);
		assertEquals(near, HYENA.decide(0.9, List.of(far, guarded, near)).target());
	}

	/** Never substitute carrion for live prey: the wolf eats only its own kills. */
	@Test
	void aPlanWithoutACarrionFeedNeverScavenges() {
		var d = WOLF.decide(1.0, List.of(carrion(2, "ground")));
		assertNull(d.kind());
		assertTrue(d.reason().contains("carrion"), d.reason());
		var bear = BEAR.decide(1.0, List.of(carrion(1, "ground")));
		assertNull(bear.kind(), "carrion in the diet is not a feed behaviour");
	}

	/** eat_kill starts on has_food: at its own kill, whatever its hunger and with or without a carrion feed. */
	@Test
	void anOwnKillIsEatenByEatKillNotAsCarrion() {
		var d = WOLF.decide(0.1, List.of(carrion(3, "ground"), ownKill(1)));
		assertEquals(Kind.OWN_KILL, d.kind());
		assertEquals("eat_kill", d.behaviour());
		assertEquals(Kind.OWN_KILL, HYENA.decide(0.9, List.of(carrion(0.5, "ground"), ownKill(1))).kind());
	}

	@Test
	void anOwnKillOutOfReachOrWithoutEatKillIsNotEaten() {
		assertNull(WOLF.decide(0.9, List.of(ownKill(PredatorFeed.AT_FOOD + 0.5))).kind());
		assertNull(VULTURE.decide(0.9, List.of(ownKill(1))).kind(), "the vulture has no eat_kill");
	}

	/** Hunger falls over the hold, reaching 0 at its end as the routine's feed does; an interrupted bout keeps the rest. */
	@Test
	void hungerFallsWhileItEats() {
		int hold = 400;
		double start = 0.8;
		double previous = start;
		for (int held = 1; held <= hold; held++) {
			double now = PredatorFeed.hungerWhileEating(start, held, hold);
			assertTrue(now < previous, "held " + held);
			previous = now;
		}
		assertEquals(0, PredatorFeed.hungerWhileEating(start, hold, hold));
		assertEquals(0.4, PredatorFeed.hungerWhileEating(start, hold / 2, hold), 1e-9);
		assertEquals(0, PredatorFeed.hungerWhileEating(start, hold + 50, hold));
		assertEquals(start, PredatorFeed.hungerWhileEating(start, 0, hold));
	}

	@Test
	void invalidPlanDataNamesItsKey() {
		var zone = assertThrows(IllegalArgumentException.class,
				() -> new CarrionFeed("feed", 0.3, 10.0, Set.of()));
		assertTrue(zone.getMessage().contains("where"), zone.getMessage());
		var within = assertThrows(IllegalArgumentException.class,
				() -> new CarrionFeed("feed", 0.3, -1.0, CARRION_ZONES));
		assertTrue(within.getMessage().contains("carcass_within"), within.getMessage());
		assertThrows(IllegalArgumentException.class, () -> PredatorFeed.hungerWhileEating(0.5, 1, 0));
		assertFalse(HYENA.decide(0.9, List.of(carrion(1, "ground"))).reason().isEmpty());
	}
}
