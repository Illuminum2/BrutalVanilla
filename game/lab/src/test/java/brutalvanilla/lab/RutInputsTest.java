package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.RutEncounter;
import brutalvanilla.kit.RutEncounter.Animal;
import brutalvanilla.kit.RutEncounter.End;
import brutalvanilla.kit.RutEncounter.Other;
import brutalvanilla.kit.RutEncounter.Plan;
import brutalvanilla.kit.RutEncounter.Role;
import brutalvanilla.kit.RutEncounter.Seen;
import brutalvanilla.kit.RutEncounter.Slot;
import brutalvanilla.kit.RutEncounter.Starts;
import brutalvanilla.kit.RutEncounter.Step;
import brutalvanilla.kit.RutEncounter.Until;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * #384: drives the existing {@link RutEncounter} (#358) from the inputs a lab adapter will have to supply, each set
 * explicitly: a calendar season, the animal's form (sex and mass), its urge and a distinct identity. Nothing here is
 * read from a live world. RutEncounterTest covers the state machine's own rules; this covers the inputs feeding it.
 */
class RutInputsTest {
	/** mobs/bison/behaviour.toml [seasons]: the plan's own season names, by calendar season. */
	private static final Map<String, List<String>> SEASONS = Map.of("rut", List.of("summer", "autumn"));

	/** mobs/bison/behaviour.toml fight_rival and clash, as in RutEncounterTest: no generated interaction yet. */
	private static final Plan CLASH = new Plan(new Starts("rut", "male", 0.7), new Other(true, "male", 0.3), List.of(
			new Step(Role.BOTH, new Slot(true, "warn"), new Until.ActionDone()),
			new Step(Role.BOTH, new Slot(false, "walk"), new Until.Within(2)),
			new Step(Role.BOTH, new Slot(true, "attack"), new Until.Time(new Duration(60, 160))),
			new Step(Role.LIGHTER, new Slot(false, "run"), new Until.Moved(16))), 600);

	/** mobs/bison/behaviour.toml [profile] and its forms: the sex and mass a form gives an animal. */
	private record Form(String sex, double mass) {}
	private static final Form BULL = new Form("male", 600), COW = new Form("female", 400), OLD = new Form("male", 700);

	private final Map<Object, RutEncounter> engaged = new HashMap<>();

	/**
	 * The season the plan's {@code season} test sees for a calendar season: the plan's name when the calendar season
	 * is listed under it, else the calendar season itself. A lab adapter must do this; RutEncounter compares names.
	 */
	private static String season(String calendar) {
		return SEASONS.entrySet().stream().filter(e -> e.getValue().contains(calendar)).map(Map.Entry::getKey)
				.findFirst().orElse(calendar);
	}

	private static Animal animal(String species, Form form, double urge) {
		return new Animal(UUID.randomUUID(), species, form.sex, form.mass, urge);
	}

	private static Animal bison(Form form, double urge) {
		return animal("bison", form, urge);
	}

	private RutEncounter start(String calendar, Animal self, Animal other) {
		return RutEncounter.start(CLASH, season(calendar), self, other, engaged, new Random(7));
	}

	/** What happened: each animal's order whenever it changes, then the end. */
	private record Run(List<String> log, End end) {}

	/**
	 * Plays a started encounter in a toy world until it ends: they stand 10 blocks apart, an action is done on the
	 * tick it is ordered, walking closes 0.5 blocks a tick for each walker and running away moves 0.5 a tick.
	 * {@code cut} acts from outside each tick; it returns the second animal's {@code Seen}, or null for the toy one.
	 */
	private Run play(RutEncounter encounter, Animal a, Animal b, String nameA, String nameB, Cut cut) {
		List<String> log = new ArrayList<>();
		Map<Object, String> last = new HashMap<>();
		double distance = 10, movedA = 0, movedB = 0;
		int step = -1;
		for (int tick = 0; tick < 2000; tick++) {
			if (encounter.step() != step) {
				step = encounter.step();
				movedA = movedB = 0;
			}
			var orderA = encounter.order(a.id());
			var orderB = encounter.order(b.id());
			for (var who : List.of(new Object[] {a.id(), nameA, orderA}, new Object[] {b.id(), nameB, orderB})) {
				var order = (RutEncounter.Order) who[2];
				String now = order == null ? "-" : order.slot().clip() + (order.toward() ? "" : " away");
				if (!now.equals(last.put(who[0], now)) && order != null) {
					log.add(who[1] + " " + now);
				}
			}
			if (orderA != null && !orderA.slot().action()) {
				if (orderA.toward()) distance -= 0.5; else movedA += 0.5;
			}
			if (orderB != null && !orderB.slot().action()) {
				if (orderB.toward()) distance -= 0.5; else movedB += 0.5;
			}
			distance = Math.max(distance, 1);
			Seen seenB = cut.at(tick, encounter, log);
			End end = encounter.end() != null ? encounter.end() : encounter.tick(distance,
					new Seen(true, orderA != null, movedA),
					seenB != null ? seenB : new Seen(true, orderB != null, movedB));
			if (end != null) {
				return new Run(log, end);
			}
		}
		throw new AssertionError("no end in 2000 ticks: " + log);
	}

	private interface Cut {
		Seen at(int tick, RutEncounter encounter, List<String> log);
	}

	private static final Cut NONE = (tick, encounter, log) -> null;

	private void assertReleased(RutEncounter encounter, Animal a, Animal b) {
		assertNull(encounter.order(a.id()));
		assertNull(encounter.order(b.id()));
		assertTrue(engaged.isEmpty(), "both released");
	}

	@Test
	void summerAndAutumnAreTheRutAndOtherSeasonsAreNot() {
		for (var calendar : List.of("summer", "autumn")) {
			engaged.clear();
			assertNotNull(start(calendar, bison(OLD, 0.8), bison(BULL, 0.8)), calendar);
		}
		engaged.clear();
		for (var calendar : List.of("spring", "winter")) {
			assertNull(start(calendar, bison(OLD, 0.8), bison(BULL, 0.8)), calendar);
		}
		assertTrue(engaged.isEmpty());
		// current choice: the state machine compares names; handed a calendar season unmapped, nothing ever starts
		assertNull(RutEncounter.start(CLASH, "summer", bison(OLD, 0.8), bison(BULL, 0.8), engaged, new Random(7)));
	}

	@Test
	void urgeMustBeAboveSevenTenthsForBoth() {
		assertNull(start("summer", bison(OLD, 0.7), bison(BULL, 0.7)), "both exactly at 0.7");
		assertNull(start("summer", bison(OLD, Math.nextUp(0.7)), bison(BULL, 0.7)), "the other at 0.7");
		assertTrue(engaged.isEmpty());
		assertNotNull(start("summer", bison(OLD, Math.nextUp(0.7)), bison(BULL, Math.nextUp(0.7))), "just above");
	}

	@Test
	void incompatiblePartnersNeverStart() {
		var old = bison(OLD, 0.8);
		assertNull(start("autumn", old, bison(COW, 0.8)), "the female form");
		assertNull(start("autumn", bison(COW, 0.8), old), "the female form starting");
		assertNull(start("autumn", old, animal("musk_ox", BULL, 0.8)), "another species of the same form");
		assertNull(start("autumn", old, new Animal(old.id(), "bison", "male", 600, 0.8)), "the same identity");
		assertTrue(engaged.isEmpty());
	}

	@Test
	void theLighterFormRetreatsAndBothAreReleased() {
		var old = bison(OLD, 0.8);
		var bull = bison(BULL, 0.8);
		var encounter = start("summer", old, bull);
		var run = play(encounter, old, bull, "old", "bull", NONE);
		assertEquals(List.of("old warn", "bull warn", "old walk", "bull walk", "old attack", "bull attack",
				"bull run away"), run.log);
		assertEquals(End.DONE, run.end);
		assertReleased(encounter, old, bull);
	}

	@Test
	void equalFormMassEndsAfterTheAttackWithNobodyRetreating() {
		var a = bison(BULL, 0.8);
		var b = bison(BULL, 0.9);
		var encounter = start("autumn", a, b);
		var run = play(encounter, a, b, "a", "b", NONE);
		assertEquals(List.of("a warn", "b warn", "a walk", "b walk", "a attack", "b attack"), run.log);
		assertEquals(End.TIE, run.end);
		assertReleased(encounter, a, b);
	}

	@Test
	void losingThePartnerWhileApproachingReleasesBoth() {
		var old = bison(OLD, 0.8);
		var bull = bison(BULL, 0.8);
		var encounter = start("summer", old, bull);
		var run = play(encounter, old, bull, "old", "bull",
				(tick, e, log) -> log.contains("bull walk") ? new Seen(false, false, 0) : null);
		assertEquals(List.of("old warn", "bull warn", "old walk", "bull walk"), run.log);
		assertEquals(End.PARTNER_LOST, run.end);
		assertReleased(encounter, old, bull);
		assertNotNull(start("summer", old, bison(BULL, 0.8)), "the one left may meet another");
	}

	@Test
	void interruptingTheRetreatReleasesBoth() {
		var old = bison(OLD, 0.8);
		var bull = bison(BULL, 0.8);
		var encounter = start("autumn", old, bull);
		var run = play(encounter, old, bull, "old", "bull", (tick, e, log) -> {
			if (log.contains("bull run away")) {
				e.interrupt();
			}
			return null;
		});
		assertEquals(List.of("old warn", "bull warn", "old walk", "bull walk", "old attack", "bull attack",
				"bull run away"), run.log);
		assertEquals(End.INTERRUPTED, run.end);
		assertReleased(encounter, old, bull);
	}
}
