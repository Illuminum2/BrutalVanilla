package brutalvanilla.lab;

import static brutalvanilla.kit.SignalDelivery.COME;
import static brutalvanilla.kit.SignalDelivery.IGNORE;
import static brutalvanilla.kit.SignalDelivery.LOOK;
import static brutalvanilla.kit.SignalDelivery.unalerted;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What a signal that starts no alert does: the arguments are looksAtGroup, kin, threat and prey (#385). */
class SignalReactionTest {
	@Test
	void onlyAPlanThatSaysSoLooksAtItsGroupsAlarm() {
		assertEquals(LOOK, unalerted("alarm", true, true, false, false));
		assertEquals(IGNORE, unalerted("alarm", false, true, false, false));
		assertEquals(IGNORE, unalerted("alarm", true, false, false, false));
	}

	@Test
	void aNoiseTurnsTheHeadOfPreyAndHunterButNotItsKin() {
		assertEquals(LOOK, unalerted("noise", false, false, true, false));
		assertEquals(LOOK, unalerted("noise", false, false, false, true));
		assertEquals(IGNORE, unalerted("noise", false, false, false, false));
		assertEquals(IGNORE, unalerted("noise", false, true, false, true));
	}

	@Test
	void aHunterComesToAHurtAnimalItCanTakeAndThatCannotTakeIt() {
		assertEquals(COME, unalerted("distress", false, false, false, true));
		assertEquals(IGNORE, unalerted("distress", false, false, true, true));
		assertEquals(IGNORE, unalerted("distress", false, true, false, true));
		assertEquals(IGNORE, unalerted("distress", false, false, false, false));
	}
}
