package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import brutalvanilla.kit.ClimbRoutine;
import brutalvanilla.kit.ClimbRoutine.Choice;
import brutalvanilla.kit.ClimbRoutine.Now;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.lab.gen.BrownThroatedSlothClimb;
import org.junit.jupiter.api.Test;

/** The choices of an animal that lives in the crowns, with the brown-throated sloth's generated plan. No world. */
class ClimbRoutineTest {
	private static final ClimbRoutine SLOTH = BrownThroatedSlothClimb.ROUTINE;

	private static ClimbRoutine.Decision inTree(double hunger, double tired, boolean food, boolean mayRest,
			boolean wanderDue) {
		return SLOTH.choose(new Now(true, false, hunger, tired, Phase.DAY, food, mayRest, wanderDue, false));
	}

	@Test
	void onTheGroundItClimbsATrunkBesideItOrCrawls() {
		var beside = SLOTH.choose(new Now(false, true, 0.9, 0.9, Phase.DAY, true, true, true, true));
		assertEquals(Choice.CLIMB, beside.choice());
		assertEquals("climb", beside.behaviour());
		var away = SLOTH.choose(new Now(false, false, 0.9, 0.9, Phase.DAY, true, true, true, true));
		assertEquals(Choice.CRAWL, away.choice());
		assertEquals("crawl", away.behaviour());
	}

	@Test
	void theStrongerDriveWins() {
		assertEquals(Choice.FEED, inTree(0.8, 0.7, true, true, false).choice());
		assertEquals(Choice.REST, inTree(0.7, 0.8, true, true, false).choice());
		assertEquals(Choice.REST, inTree(0.3, 0.61, true, true, true).choice());
		assertNull(inTree(0.3, 0.6, true, true, false).choice());
	}

	@Test
	void itSleepsOnlyWhereItMayRest() {
		assertNull(inTree(0.1, 0.9, true, false, false).choice());
		assertEquals(Choice.FEED, inTree(0.5, 0.9, true, false, false).choice());
	}

	@Test
	void itWandersNowAndThenAndToFindFood() {
		assertEquals(Choice.WANDER, inTree(0.1, 0.1, true, true, true).choice());
		var hungry = inTree(0.8, 0.1, false, true, false);
		assertEquals(Choice.WANDER, hungry.choice());
		assertEquals("hungry, no browse in reach", hungry.reason());
	}

	@Test
	void itHangsOnlyWhenNothingElseIsToDo() {
		var idle = SLOTH.choose(new Now(true, false, 0.1, 0.1, Phase.DAY, true, true, false, true));
		assertEquals(Choice.HANG, idle.choice());
		assertEquals("hang", idle.behaviour());
		assertEquals(Choice.WANDER, SLOTH.choose(new Now(true, false, 0.1, 0.1, Phase.DAY, true, true, true, true)).choice());
		assertEquals(Choice.FEED, SLOTH.choose(new Now(true, false, 0.8, 0.1, Phase.DAY, true, true, false, true)).choice());
		assertEquals(Choice.REST, SLOTH.choose(new Now(true, false, 0.1, 0.8, Phase.DAY, true, true, false, true)).choice());
		// It has just found no branch.
		assertNull(inTree(0.1, 0.1, true, true, false).choice());
	}

	@Test
	void aWanderNeedsItsMinutes() {
		assertThrows(IllegalArgumentException.class, () -> new ClimbRoutine("climb", SLOTH.wander(), 0, SLOTH.feed(),
				SLOTH.rest(), null, null, null, null, null));
	}
}
