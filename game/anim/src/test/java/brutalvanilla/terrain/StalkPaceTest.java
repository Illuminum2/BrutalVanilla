package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.StalkPace.Pace;
import org.junit.jupiter.api.Test;

class StalkPaceTest {
	private final StalkPace stalk = new StalkPace();

	@Test
	void walksWhileUnseenAndCreepsInTheOpen() {
		assertEquals(Pace.WALK, stalk.next(10, true, false));
		assertEquals(Pace.CREEP, after(20, 10, false, false));
		assertEquals(Pace.WALK, after(20, 10, true, true), "what hides it hides it from prey that looks its way too");
	}

	@Test
	void holdsStillAtOnceForPreyThatLooksItsWayFromNear() {
		stalk.next(10, true, false);
		assertEquals(Pace.STILL, stalk.next(10, false, true));
	}

	@Test
	void creepsOnWhileWatchedFromFar() {
		assertEquals(Pace.CREEP, after(30, 14, false, true));
	}

	@Test
	void holdsStillNoLongerThanAHeadStaysUp() {
		assertEquals(Pace.STILL, after(160, 10, false, true));
		assertEquals(Pace.CREEP, stalk.next(10, false, true));
		assertEquals(Pace.CREEP, after(200, 10, false, true));
	}

	@Test
	void doesNotFlickerWithAHeadThatTurns() {
		int changes = 0;
		Pace last = stalk.pace();
		for (int tick = 0; tick < 200; tick++) {
			Pace now = stalk.next(10, tick % 6 < 3, false);
			changes += now == last ? 0 : 1;
			last = now;
		}
		assertTrue(changes <= 10, changes + " changes in 10 s");
	}

	private Pace after(int ticks, double off, boolean unseen, boolean watched) {
		for (int i = 0; i < ticks; i++) {
			stalk.next(off, unseen, watched);
		}
		return stalk.pace();
	}
}
