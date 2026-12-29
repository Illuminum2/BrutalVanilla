package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundPastimes;
import brutalvanilla.kit.GroundPastimes.After;
import brutalvanilla.kit.GroundPastimes.All;
import brutalvanilla.kit.GroundPastimes.Any;
import brutalvanilla.kit.GroundPastimes.Cond;
import brutalvanilla.kit.GroundPastimes.FormIs;
import brutalvanilla.kit.GroundPastimes.HungerAbove;
import brutalvanilla.kit.GroundPastimes.HungerBelow;
import brutalvanilla.kit.GroundPastimes.Idle;
import brutalvanilla.kit.GroundPastimes.Inputs;
import brutalvanilla.kit.GroundPastimes.Near;
import brutalvanilla.kit.GroundPastimes.NoPrey;
import brutalvanilla.kit.GroundPastimes.Paced;
import brutalvanilla.kit.GroundPastimes.TiredAbove;
import brutalvanilla.kit.GroundPastimes.Time;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundPlan.Pastime;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GroundPastimesTest {
	private static Pastime pastime(String name, double minutes, Cond starts) {
		return new Pastime(new Action(name, name, new Duration(20, 20)), minutes, starts, GroundRestPlace.ANYWHERE);
	}

	private static Inputs in(Phase now, double hunger, double tired, String ended) {
		return new Inputs(now, hunger, tired, ended, (place, blocks) -> place.equals("bank") && blocks >= 10);
	}

	private static final Inputs NOON = in(Phase.DAY, 0.5, 0.5, null);

	@Test
	void conditionsAreJudgedByTheirTests() {
		assertTrue(GroundPastimes.holds(new Time(Gate.is(Phase.DAY)), NOON, false));
		assertFalse(GroundPastimes.holds(new Time(Gate.is(Phase.NIGHT)), NOON, false));
		assertTrue(GroundPastimes.holds(new HungerBelow(0.6), NOON, false));
		assertFalse(GroundPastimes.holds(new HungerBelow(0.5), NOON, false));
		assertTrue(GroundPastimes.holds(new TiredAbove(0.4), NOON, false));
		assertFalse(GroundPastimes.holds(new TiredAbove(0.5), NOON, false));
		assertTrue(GroundPastimes.holds(new Near("bank", 48), NOON, false));
		assertFalse(GroundPastimes.holds(new Near("tree", 48), NOON, false));
		assertFalse(GroundPastimes.holds(new Near("bank", 5), NOON, false));
	}

	@Test
	void hungerAboveHoldsOnlyAboveIt() {
		assertTrue(GroundPastimes.holds(new HungerAbove(0.4), NOON, false));
		assertFalse(GroundPastimes.holds(new HungerAbove(0.5), NOON, false));
	}

	@Test
	void noPreyHoldsWhileNoneIsThatNear() {
		var in = new Inputs(Phase.NIGHT, 0.5, 0, null, (place, blocks) -> false, sight -> List.of(), false, "main",
				blocks -> blocks >= 10);
		assertTrue(GroundPastimes.holds(new NoPrey(8), in, false));
		assertFalse(GroundPastimes.holds(new NoPrey(16), in, false));
		assertTrue(GroundPastimes.holds(new NoPrey(16), NOON, false), "a driver that senses none");
	}

	@Test
	void onLandIsWhatTheSwimmersDriverSays() {
		var ashore = new Inputs(Phase.DAY, 0, 0, null, (place, blocks) -> false, sight -> List.of(), true);
		assertTrue(GroundPastimes.holds(new GroundPastimes.OnLand(), ashore, false));
		assertFalse(GroundPastimes.holds(new GroundPastimes.OnLand(), NOON, false));
	}

	@Test
	void anyAndAllCombineThem() {
		Cond gates = new All(List.of(new HungerBelow(0.3), new TiredAbove(0.3)));
		assertFalse(GroundPastimes.holds(gates, NOON, false));
		assertTrue(GroundPastimes.holds(gates, in(Phase.DAY, 0.2, 0.5, null), false));
		Cond either = new Any(List.of(new After("eat"), new After("sleep"), new Paced()));
		assertTrue(GroundPastimes.holds(either, in(Phase.DAY, 0, 0, "sleep"), false));
		assertFalse(GroundPastimes.holds(either, in(Phase.DAY, 0, 0, "graze"), false));
		assertTrue(GroundPastimes.holds(either, NOON, true));
	}

	@Test
	void aLookoutLooksAtItsGroup() {
		GroundPastimes.Group group = sight -> sight < 8 ? List.of()
				: List.of(new GroundPastimes.Doing("graze", true), new GroundPastimes.Doing("lookout", false));
		var herd = new Inputs(Phase.DAY, 0, 0, null, (place, blocks) -> false, group);
		assertFalse(GroundPastimes.holds(new GroundPastimes.NoneRunning("lookout", 32), herd, false));
		assertTrue(GroundPastimes.holds(new GroundPastimes.NoneRunning("lookout", 4), herd, false), "out of its sight");
		assertTrue(GroundPastimes.holds(new GroundPastimes.NoneRunning("sleep", 32), herd, false));
		assertTrue(GroundPastimes.holds(new GroundPastimes.GroupFeeds(32), herd, false));
		assertTrue(GroundPastimes.holds(new GroundPastimes.NoneRunning("lookout", 32), NOON, false), "alone it watches");
		assertFalse(GroundPastimes.holds(new GroundPastimes.GroupFeeds(32), NOON, false));
	}

	@Test
	void onlyPacingOrAnEventMakesAPastimeEventful() {
		assertTrue(GroundPastimes.eventful(new All(List.of(new Idle(), new Paced()))));
		assertTrue(GroundPastimes.eventful(new Any(List.of(new After("sleep"), new Idle()))));
		assertFalse(GroundPastimes.eventful(new Idle()));
		assertFalse(GroundPastimes.eventful(new All(List.of(new HungerBelow(0.3), new Time(Gate.ANY)))));
	}

	@Test
	void eachPastimeHasItsOwnDueFlagRolledByItsRate() {
		var rare = pastime("rare", 1e9, new All(List.of(new Idle(), new Paced())));
		var often = pastime("often", 1e-9, new All(List.of(new Idle(), new Paced())));
		var none = pastime("none", 0, new Idle());
		boolean[] due = new boolean[3];
		GroundPastimes.roll(List.of(rare, often, none), due, 10, 20, new Random(1));
		assertFalse(due[0]);
		assertTrue(due[1]);
		assertFalse(due[2]);
	}

	@Test
	void aDuePastimeIsTakenWithoutTheWalkAndAnUnpacedOneNever() {
		var timed = pastime("wallow", 10, new All(List.of(new Idle(), new Paced())));
		var plain = pastime("sit", 0, new Idle());
		var all = List.of(plain, timed);
		assertNull(GroundPastimes.pickDue(all, new boolean[2], NOON, new Random(1)));
		assertSame(timed, GroundPastimes.pickDue(all, new boolean[] {false, true}, NOON, new Random(1)));
		var after = pastime("shake", 0, new After("sleep"));
		assertSame(after, GroundPastimes.pickDue(List.of(after), new boolean[1], in(Phase.DAY, 0, 0, "sleep"), new Random(1)));
		assertNull(GroundPastimes.pickDue(List.of(after), new boolean[1], NOON, new Random(1)));
	}

	@Test
	void anUnpacedPastimeSharesTheIdleWalkEvenly() {
		var sit = pastime("sit", 0, new Idle());
		var kneel = pastime("kneel", 0, new TiredAbove(0.3));
		var shut = pastime("never", 0, new TiredAbove(0.9));
		var timed = pastime("wallow", 10, new All(List.of(new Idle(), new Paced())));
		var random = new Random(7);
		int walk = 0, sat = 0, knelt = 0;
		for (int i = 0; i < 3000; i++) {
			Pastime pick = GroundPastimes.pickIdle(List.of(sit, kneel, shut, timed), NOON, false, random);
			if (pick == null) {
				walk++;
			} else if (pick == sit) {
				sat++;
			} else if (pick == kneel) {
				knelt++;
			} else {
				throw new AssertionError("a closed or a paced pastime was taken: " + pick.action().name());
			}
		}
		for (int count : new int[] {walk, sat, knelt}) {
			assertTrue(Math.abs(count - 1000) < 150, "one in three each, not " + count);
		}
	}

	@Test
	void nothingOpenMeansTheWalkAndForcedMeansNeverTheWalk() {
		var shut = pastime("never", 0, new TiredAbove(0.9));
		assertNull(GroundPastimes.pickIdle(List.of(shut), NOON, false, new Random(1)));
		assertNull(GroundPastimes.pickIdle(List.of(shut), NOON, true, new Random(1)));
		var sit = pastime("sit", 0, new Idle());
		for (int i = 0; i < 50; i++) {
			assertSame(sit, GroundPastimes.pickIdle(List.of(sit), NOON, true, new Random(i)));
		}
	}

	@Test
	void anOldStylePastimeIsIdleAndNowAndThen() {
		var old = new Pastime(new Action("wallow", "wallow", new Duration(20, 20)), 10);
		assertTrue(GroundPastimes.eventful(old.starts()));
		assertFalse(GroundPastimes.holds(old.starts(), NOON, false));
		assertTrue(GroundPastimes.holds(old.starts(), NOON, true));
		assertEquals(GroundRestPlace.ANYWHERE, old.at());
	}

	/** The chicken's lay_egg: only a hen of the main form, never a rooster or a chick. */
	@Test
	void sexAndFormAreTheAnimalsForm() {
		Cond hen = new All(List.of(new FormIs(Set.of("main")), new Paced()));
		for (String form : List.of("main", "male", "young")) {
			Inputs in = new Inputs(Phase.DAY, 0.5, 0.5, null, (place, blocks) -> false, sight -> List.of(), form);
			assertEquals(form.equals("main"), GroundPastimes.holds(hen, in, true), form);
		}
		assertTrue(GroundPastimes.holds(new FormIs(Set.of("main")), NOON, false), "main without a form given");
	}
}
