package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.StalkPace.Pace;
import org.junit.jupiter.api.Test;

class StalkPaceTest {
	private final StalkPace stalk = new StalkPace();

	@Test
	void walksWhileUnseenAndCreepsInTheOpen() {
		assertEquals(Pace.WALK, stalk.next(10, true, 5));
		assertEquals(Pace.CREEP, after(20, 14, false));
		assertEquals(Pace.WALK, after(20, 14, true));
	}

	@Test
	void creepsTheLastBlocksThoughUnseen() {
		assertEquals(Pace.CREEP, after(40, 7, true));
	}

	@Test
	void holdsStillOnceItHasTakenInThatNearPreyCouldSeeIt() {
		after(20, 7, true);
		assertEquals(Pace.CREEP, after(5, 7, false));
		assertEquals(Pace.STILL, stalk.next(7, false, 5));
	}

	@Test
	void creepsOnInTheOpenFromFar() {
		assertEquals(Pace.CREEP, after(30, 14, false));
	}

	@Test
	void holdsStillNoLongerThanAHeadStaysUp() {
		assertEquals(Pace.STILL, after(165, 10, false));
		assertEquals(Pace.CREEP, stalk.next(10, false, 5));
		assertEquals(Pace.CREEP, after(200, 10, false));
	}

	@Test
	void holdsStillAsLongAsThePreyComesNearer() {
		for (int tick = 0; tick < 400; tick++) {
			stalk.next(12 - tick * 0.02, false, 5);
		}
		assertEquals(Pace.STILL, stalk.pace());
		assertEquals(Pace.CREEP, after(170, 4, false));
	}

	@Test
	void doesNotFlickerWithAHeadThatTurns() {
		int changes = 0;
		Pace last = stalk.pace();
		for (int tick = 0; tick < 200; tick++) {
			Pace now = stalk.next(10, tick % 6 < 3, 5);
			changes += now == last ? 0 : 1;
			last = now;
		}
		assertTrue(changes <= 10, changes + " changes in 10 s");
	}

	private Pace after(int ticks, double off, boolean unseen) {
		for (int i = 0; i < ticks; i++) {
			stalk.next(off, unseen, 5);
		}
		return stalk.pace();
	}
}
