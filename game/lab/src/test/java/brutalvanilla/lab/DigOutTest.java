package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import brutalvanilla.kit.DigOut;
import brutalvanilla.kit.DigOut.Phase;
import brutalvanilla.kit.DigOut.Progress;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Digging prey out of its burrow: which prey, and how the dig goes on (#450). No world. */
class DigOutTest {
	// As tools/dig_plan.py writes the badger's.
	static final DigOut BADGER = new DigOut(new DigOut.Dig("dig_out", 0.5, 16, "badger", new Gait("walk", 0.5F),
			List.of(new DigOut.Diet(0.05, 2, List.of(), List.of(new HuntRoutine.Selector("kind", "rodent")), false)),
			new Action("dig_out", "dig", new Duration(200, 800)), "attack"),
			new Action("eat_kill", "eat_ground", new Duration(400, 1200)));
	// As tools/hunt_plan.py writes their prey profiles.
	static final Profile RABBIT = new Profile("european_rabbit", "burrower", 1.6, Set.of("mammal", "rodent"),
			Set.of("group"), 7.3F, Set.of("burrow"));
	static final Profile SKUNK_YOUNG = new Profile("striped_skunk", "burrower", 0.4, Set.of("mammal"), Set.of(), 2.73F,
			Set.of("burrow"));
	static final Profile FOX = new Profile("fennec_fox", "burrower", 6.3, Set.of("carnivore", "mammal"), Set.of(), 6.3F,
			Set.of("burrow"));
	static final Profile BADGER_YOUNG = new Profile("badger", "burrower", 1, Set.of("mammal"), Set.of(), 2, Set.of());

	@Test
	void itDigsOnlyWhenHungry() {
		var prey = List.of(new Prey(1, RABBIT, "burrow", 5));
		assertEquals(new DigOut.Decision(null, "not hungry enough to dig"), BADGER.choose(0.5, prey));
		assertEquals(prey.getFirst(), BADGER.choose(0.51, prey).prey());
		assertEquals("hungry, european_rabbit in its burrow", BADGER.choose(0.51, prey).reason());
	}

	@Test
	void preyInTheOpenIsNotDugFor() {
		var decision = BADGER.choose(0.8, List.of(new Prey(1, RABBIT, "ground", 5)));
		assertEquals(new DigOut.Decision(null, "leaves the european_rabbit not in a burrow"), decision);
	}

	@Test
	void itsDietDecidesWhatItTakes() {
		assertEquals("fennec_fox of 6.3 kg, outside 0.05 to 2.0", BADGER.refuses(new Prey(1, FOX, "burrow", 5)));
		assertEquals("badger of its own species", BADGER.refuses(new Prey(1, BADGER_YOUNG, "burrow", 5)));
		assertNull(BADGER.refuses(new Prey(1, SKUNK_YOUNG, "burrow", 5)));
		assertEquals(new DigOut.Decision(null, "no prey within 16.0 blocks"),
				BADGER.choose(0.8, List.of(new Prey(1, RABBIT, "burrow", 17))));
	}

	@Test
	void itPrefersARodentThenTheNearest() {
		var skunk = new Prey(1, SKUNK_YOUNG, "burrow", 3);
		var rabbit = new Prey(2, RABBIT, "burrow", 9);
		assertEquals(rabbit, BADGER.choose(0.8, List.of(skunk, rabbit)).prey());
		var near = new Prey(3, RABBIT, "burrow", 4);
		assertEquals(near, BADGER.choose(0.8, List.of(skunk, rabbit, near)).prey());
	}

	@Test
	void theDigGoesToTheBurrowDigsForItsHoldAndFinishes() {
		assertEquals(Phase.GO, BADGER.first());
		assertEquals(new DigOut.Next(Phase.GO, null), BADGER.next(progress(Phase.GO, false, 0, false)));
		assertEquals(new DigOut.Next(Phase.DIG, "at the burrow, digging"), BADGER.next(progress(Phase.GO, true, 0, false)));
		assertEquals(new DigOut.Next(Phase.DIG, null), BADGER.next(progress(Phase.DIG, true, 299, false)));
		assertEquals(new DigOut.Next(Phase.FINISH, "dug it out"), BADGER.next(progress(Phase.DIG, true, 300, false)));
		// A finish under way plays out; one that missed plays again while it is at it.
		assertEquals(new DigOut.Next(Phase.FINISH, null), BADGER.next(progress(Phase.FINISH, false, 300, true)));
		assertEquals(new DigOut.Next(Phase.FINISH, null), BADGER.next(progress(Phase.FINISH, true, 300, false)));
		// Dug out and knocked off its burrow by a finish that did not kill: after it, not back to digging.
		assertEquals(new DigOut.Next(Phase.FINISH, null), BADGER.next(progress(Phase.FINISH, false, 300, false)));
		assertEquals(new DigOut.Next(Phase.GO, "going to the burrow"), BADGER.next(progress(Phase.DIG, false, 30, false)));
		assertNull(BADGER.refusesDugOut(new Prey(1, RABBIT, "ground", 2)));
	}

	@Test
	void theDigEndsInAKillOrIsGivenUp() {
		assertEquals(new DigOut.Next(Phase.KILLED, "killed its prey"),
				BADGER.next(new Progress(Phase.FINISH, false, true, null, false, true, true, 300, 300, 400, 1400)));
		assertEquals(new DigOut.Next(Phase.GIVEN_UP, "prey gone"),
				BADGER.next(new Progress(Phase.DIG, false, false, null, false, true, false, 30, 300, 40, 1400)));
		assertEquals(new DigOut.Next(Phase.GIVEN_UP, "european_rabbit not in a burrow"),
				BADGER.next(new Progress(Phase.DIG, true, false, "european_rabbit not in a burrow", false, true, false, 30,
						300, 40, 1400)));
		assertEquals(new DigOut.Next(Phase.GIVEN_UP, "dug for 70 s"),
				BADGER.next(new Progress(Phase.DIG, true, false, null, false, true, false, 30, 300, 1400, 1400)));
		assertEquals(new DigOut.Next(Phase.GIVEN_UP, "no path to the burrow"),
				BADGER.next(new Progress(Phase.GO, true, false, null, true, false, false, 0, 300, 40, 1400)));
	}

	private static Progress progress(Phase phase, boolean atIt, int dug, boolean playing) {
		return new Progress(phase, true, false, null, false, atIt, playing, dug, 300, 100, 1400);
	}
}
