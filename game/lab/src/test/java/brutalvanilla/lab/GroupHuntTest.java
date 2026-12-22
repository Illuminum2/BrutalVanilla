package brutalvanilla.lab;

import static brutalvanilla.lab.HuntRoutineTest.DEER;
import static brutalvanilla.lab.HuntRoutineTest.HARE;
import static brutalvanilla.lab.HuntRoutineTest.prey;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import brutalvanilla.kit.GroupHunt;
import brutalvanilla.kit.GroupHunt.Mate;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.HuntRoutine.Hunt;
import brutalvanilla.kit.HuntRoutine.Now;
import brutalvanilla.kit.HuntRoutine.Phase;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Progress;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which prey a member of a hunting group goes for (a pack hunter's), and when a group's hunt ends. No world. */
class GroupHuntTest {
	private static final HuntRoutine WOLF = group(HuntRoutineTest.WOLF);
	private static final HuntRoutine GOBLIN = group(HuntRoutineTest.GOBLIN);

	private static HuntRoutine group(HuntRoutine alone) {
		Hunt h = alone.hunt();
		return new HuntRoutine(new Hunt(h.behaviour(), h.hungerAbove(), h.within(), h.packWithin(), h.mob(), h.zones(),
				h.diet(), h.stalk(), h.chase(), h.finish(), h.finishOnTheRun(), h.time(), true), alone.eatKill());
	}

	private static HuntRoutine.Decision choose(HuntRoutine hunter, double hunger, double member, List<Mate> mates,
			Prey... sensed) {
		return GroupHunt.choose(hunter, new Now(hunger, member, List.of(sensed)), mates);
	}

	/** Alone it would take the nearer deer; a mate hunts the other, and it joins that one. */
	@Test
	void twoMembersChooseTheSamePrey() {
		Prey near = prey(1, DEER, 10), far = prey(2, DEER, 20);
		assertEquals(1, choose(WOLF, 0.9, 5, List.of(), near, far).prey().id());
		assertEquals(2, choose(WOLF, 0.9, 5, List.of(new Mate(7, 2, 5)), near, far).prey().id());
	}

	@Test
	void ofSeveralMatesTheLowestIdIsFollowed() {
		var mates = List.of(new Mate(9, 1, 4), new Mate(3, 2, 6));
		assertEquals(2, choose(WOLF, 0.9, 4, mates, prey(1, DEER, 10), prey(2, DEER, 20)).prey().id());
	}

	@Test
	void aMateTooFarAwayOrOnPreyOutOfItsReachIsNotFollowed() {
		Prey near = prey(1, DEER, 10), far = prey(2, DEER, 20);
		assertEquals(1, choose(WOLF, 0.9, 40, List.of(new Mate(7, 2, 33)), near, far).prey().id());
		// Its mate hunts a prey it does not sense (out of its reach, or out of sight).
		assertEquals(1, choose(WOLF, 0.9, 5, List.of(new Mate(7, 99, 5)), near, far).prey().id());
		assertEquals(1, choose(WOLF, 0.9, 5, List.of(new Mate(7, 2, 5)), near).prey().id());
	}

	@Test
	void itNeverJoinsWhatItsDietRefuses() {
		Prey big = prey(2, HuntRoutineTest.profile("aurochs", 900, 8, "hoofed"), 12);
		assertEquals(1, choose(WOLF, 0.9, 5, List.of(new Mate(7, 2, 5)), prey(1, HARE, 8), big).prey().id());
	}

	@Test
	void aMemberThatMayNotHuntDoesNotJoin() {
		var mates = List.of(new Mate(7, 1, 5));
		Prey chick = prey(1, HuntRoutineTest.profile("chicken", 2, 3, "bird"), 10);
		assertNull(choose(WOLF, 0.5, 5, mates, prey(1, DEER, 10)).prey());
		assertNull(choose(GOBLIN, 0.9, 20, mates, chick).prey());
		assertEquals(1, choose(GOBLIN, 0.9, 5, mates, chick).prey().id());
	}

	/** A lone pack hunter falls back to the lone hunt; a species that is no group's ignores its mates. */
	@Test
	void aloneItHuntsAsALoneHunterAndOtherSpeciesIgnoreMates() {
		assertEquals(1, choose(WOLF, 0.9, Double.POSITIVE_INFINITY, List.of(), prey(1, DEER, 10)).prey().id());
		assertEquals(1, choose(HuntRoutineTest.WOLF, 0.9, 5, List.of(new Mate(7, 2, 5)), prey(1, DEER, 10),
				prey(2, DEER, 20)).prey().id());
	}

	/** The prey dies or is gone: every member's hunt ends, whoever struck. */
	@Test
	void whenThePreyIsGoneAllStop() {
		for (Phase phase : List.of(Phase.CHASE, Phase.FINISH)) {
			var next = WOLF.next(new Progress(phase, false, false, false, null, 3, false, false, 10, 50, 600));
			assertEquals(Phase.GIVEN_UP, next.phase());
		}
		assertEquals(Phase.KILLED,
				WOLF.next(new Progress(Phase.FINISH, false, true, false, null, 1, true, false, 10, 50, 600)).phase());
	}
}
