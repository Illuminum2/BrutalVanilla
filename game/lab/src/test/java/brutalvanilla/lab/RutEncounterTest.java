package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.RutEncounter;
import brutalvanilla.kit.RutEncounter.Animal;
import brutalvanilla.kit.RutEncounter.End;
import brutalvanilla.kit.RutEncounter.Order;
import brutalvanilla.kit.RutEncounter.Other;
import brutalvanilla.kit.RutEncounter.Plan;
import brutalvanilla.kit.RutEncounter.Role;
import brutalvanilla.kit.RutEncounter.Seen;
import brutalvanilla.kit.RutEncounter.Slot;
import brutalvanilla.kit.RutEncounter.Starts;
import brutalvanilla.kit.RutEncounter.Step;
import brutalvanilla.kit.RutEncounter.Until;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RutEncounterTest {
	/** mobs/bison/behaviour.toml fight_rival and clash, by hand: the compiler does not generate interactions yet. */
	private static final Plan CLASH = new Plan(new Starts("rut", "male", 0.7), new Other(true, "male", 0.3), List.of(
			new Step(Role.BOTH, new Slot(true, "warn"), new Until.ActionDone()),
			new Step(Role.BOTH, new Slot(false, "walk"), new Until.Within(2)),
			new Step(Role.BOTH, new Slot(true, "attack"), new Until.Time(new Duration(60, 160))),
			new Step(Role.LIGHTER, new Slot(false, "run"), new Until.Moved(16))), 600);
	private static final Seen IDLE = new Seen(true, false, 0);
	private static final Seen DONE = new Seen(true, true, 0);

	private final Map<Object, RutEncounter> engaged = new HashMap<>();

	private static Animal bull(String id, double mass, double urge) {
		return new Animal(id, "bison", "male", mass, urge);
	}

	private RutEncounter start(Animal self, Animal other) {
		return RutEncounter.start(CLASH, "rut", self, other, engaged, new Random(7));
	}

	/** Runs a started encounter to the attack, checking both animals' orders on the way. */
	private RutEncounter toAttack(Animal a, Animal b) {
		var encounter = start(a, b);
		assertNotNull(encounter);
		for (var id : List.of("a", "b")) {
			assertEquals(new Order(new Slot(true, "warn"), true), encounter.order(id));
		}
		assertNull(encounter.tick(30, DONE, IDLE), "the other is still warning");
		assertEquals(0, encounter.step());
		assertNull(encounter.tick(30, DONE, DONE));
		assertEquals(1, encounter.step());
		for (var id : List.of("a", "b")) {
			assertEquals(new Order(new Slot(false, "walk"), true), encounter.order(id));
		}
		assertNull(encounter.tick(2.1, IDLE, IDLE));
		assertNull(encounter.tick(2, IDLE, IDLE));
		assertEquals(2, encounter.step());
		for (var id : List.of("a", "b")) {
			assertEquals(new Order(new Slot(true, "attack"), true), encounter.order(id));
		}
		return encounter;
	}

	@Test
	void invalidPairsNeverStart() {
		var a = bull("a", 900, 0.8);
		assertNull(RutEncounter.start(CLASH, "summer", a, bull("b", 900, 0.8), engaged, new Random(7)), "not the rut");
		assertNull(start(new Animal("a", "bison", "female", 900, 0.8), bull("b", 900, 0.8)), "a cow starts");
		assertNull(start(a, new Animal("b", "bison", "female", 900, 0.8)), "a cow as the other");
		assertNull(start(bull("a", 900, 0.7), bull("b", 900, 0.8)), "urge at 0.7 is not above it");
		assertNull(start(a, bull("b", 900, 0.7)), "the other's own urge must pass");
		assertNull(start(a, new Animal("b", "musk_ox", "male", 900, 0.8)), "another species");
		assertNull(start(bull("a", 1000, 0.8), bull("b", 690, 0.8)), "31 % lighter");
		assertNull(start(a, a), "itself");
		assertTrue(engaged.isEmpty());

		assertNotNull(start(bull("a", 1000, 0.71), bull("b", 710, 0.71)), "urge above 0.7, 29 % lighter");
	}

	@Test
	void oneSharedEncounterPerPair() {
		var encounter = start(bull("a", 900, 0.8), bull("b", 800, 0.8));
		assertSame(encounter, engaged.get("a"));
		assertSame(encounter, engaged.get("b"));
		assertNull(start(bull("b", 800, 0.8), bull("a", 900, 0.8)), "the same pair again");
		assertNull(start(bull("c", 850, 0.8), bull("a", 900, 0.8)), "a third bull while a is held");
		assertNull(engaged.get("c"));
	}

	@Test
	void bothWarnApproachAttackAndTheLighterRetreats() {
		var encounter = toAttack(bull("a", 900, 0.8), bull("b", 800, 0.8));
		int attack = 0;
		while (encounter.step() == 2) {
			assertNull(encounter.tick(1.5, IDLE, IDLE));
			attack++;
		}
		assertEquals(3, encounter.step());
		assertTrue(attack >= 60 && attack <= 160, attack + " ticks of attack");

		assertNull(encounter.order("a"), "the heavier stays");
		assertEquals(new Order(new Slot(false, "run"), false), encounter.order("b"));
		assertNull(encounter.tick(10, IDLE, new Seen(true, false, 15.9)));
		assertEquals(End.DONE, encounter.tick(17, IDLE, new Seen(true, false, 16)));
		assertNull(encounter.order("b"));
		assertTrue(engaged.isEmpty());
	}

	@Test
	void attackLastsTheSampledThreeToEightSeconds() {
		int least = Integer.MAX_VALUE, most = 0;
		for (int seed = 0; seed < 200; seed++) {
			engaged.clear();
			var encounter = RutEncounter.start(CLASH, "rut", bull("a", 900, 0.8), bull("b", 800, 0.8), engaged,
					new Random(seed));
			encounter.tick(30, DONE, DONE);
			encounter.tick(2, IDLE, IDLE);
			int attack = 0;
			while (encounter.step() == 2) {
				encounter.tick(1.5, IDLE, IDLE);
				attack++;
			}
			least = Math.min(least, attack);
			most = Math.max(most, attack);
		}
		assertTrue(least >= 60 && most <= 160 && most > least, least + " to " + most);
	}

	@Test
	void equalMassIsATieAndNobodyRetreats() {
		var encounter = toAttack(bull("a", 900, 0.8), bull("b", 900, 0.8));
		End end = null;
		for (int i = 0; i < 160 && end == null; i++) {
			end = encounter.tick(1.5, IDLE, IDLE);
		}
		assertEquals(End.TIE, end);
		assertNull(encounter.order("a"));
		assertNull(encounter.order("b"));
		assertTrue(engaged.isEmpty());
	}

	@Test
	void interruptionReleasesBoth() {
		var encounter = toAttack(bull("a", 900, 0.8), bull("b", 800, 0.8));
		assertEquals(End.INTERRUPTED, encounter.interrupt());
		assertEquals(End.INTERRUPTED, encounter.tick(1.5, IDLE, IDLE), "ended stays ended");
		assertNull(encounter.order("a"));
		assertTrue(engaged.isEmpty());
		assertNotNull(start(bull("a", 900, 0.8), bull("b", 800, 0.8)), "free to start again");
	}

	@Test
	void losingThePartnerEndsIt() {
		var encounter = start(bull("a", 900, 0.8), bull("b", 800, 0.8));
		encounter.tick(30, DONE, DONE);
		assertEquals(End.PARTNER_LOST, encounter.tick(20, IDLE, new Seen(false, false, 0)));
		assertNull(encounter.order("a"));
		assertTrue(engaged.isEmpty());
	}

	@Test
	void aStepThatNeverEndsTimesOut() {
		var encounter = start(bull("a", 900, 0.8), bull("b", 800, 0.8));
		encounter.tick(30, DONE, DONE);
		End end = null;
		int ticks = 0;
		while (end == null) {
			end = encounter.tick(30, IDLE, IDLE);
			ticks++;
		}
		assertEquals(End.TIMED_OUT, end);
		assertEquals(600, ticks);
		assertTrue(engaged.isEmpty());
	}

	/** A plan may name several calendar seasons for its rut, and several forms of the card have its sex. */
	@Test
	void anyOfItsSeasonsAndForms() {
		var plan = new Plan(new Starts(Set.of("summer", "autumn"), Set.of("main", "old"), 0.7),
				new Other(true, Set.of("main", "old"), 0.3), CLASH.steps(), 600);
		var old = new Animal("a", "bison", "old", 700, 0.8);
		var bull = new Animal("b", "bison", "main", 600, 0.8);
		assertNull(RutEncounter.start(plan, "winter", old, bull, engaged, new Random(7)));
		assertNull(RutEncounter.start(plan, "summer", old, new Animal("b", "bison", "young", 600, 0.8), engaged,
				new Random(7)));
		for (var season : List.of("summer", "autumn")) {
			engaged.clear();
			assertNotNull(RutEncounter.start(plan, season, old, bull, engaged, new Random(7)), season);
		}
	}

	/** The musk ox's rivals back off before they run at each other. */
	@Test
	void beyondGoesAwayUntilFurtherThanTheDistance() {
		var plan = new Plan(CLASH.starts(), CLASH.other(), List.of(
				new Step(Role.BOTH, new Slot(false, "walk"), new Until.Beyond(16)),
				new Step(Role.BOTH, new Slot(false, "run"), new Until.Within(2))), 600);
		var encounter = RutEncounter.start(plan, "rut", bull("a", 900, 0.8), bull("b", 800, 0.8), engaged, new Random(7));
		assertEquals(new Order(new Slot(false, "walk"), false), encounter.order("a"));
		assertNull(encounter.tick(16, IDLE, IDLE));
		assertEquals(0, encounter.step(), "16 is not further than 16");
		assertNull(encounter.tick(16.1, IDLE, IDLE));
		assertEquals(new Order(new Slot(false, "run"), true), encounter.order("b"));
	}

	/** A bout in play passes in every season whatever its urge, but only for its forms. */
	@Test
	void aBoutInPlayStartsInAnySeasonWithoutUrge() {
		var play = new Plan(Starts.anyTime(Set.of("male")), CLASH.other(), CLASH.steps(), CLASH.limitTicks());
		for (var season : List.of("spring", "summer", "autumn", "winter")) {
			engaged.clear();
			assertNotNull(RutEncounter.start(play, season, bull("a", 900, 0), bull("b", 800, 0), engaged, new Random(7)),
					season);
		}
		engaged.clear();
		assertNull(RutEncounter.start(play, "summer", bull("a", 900, 0), new Animal("b", "bison", "female", 800, 0),
				engaged, new Random(7)));
	}
}
