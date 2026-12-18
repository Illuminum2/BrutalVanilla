package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.SignalDelivery;
import brutalvanilla.kit.SignalDelivery.Channel;
import brutalvanilla.kit.SignalDelivery.Delivery;
import brutalvanilla.kit.SignalDelivery.Receiver;
import brutalvanilla.kit.SignalDelivery.Relation;
import brutalvanilla.kit.SignalDelivery.Signal;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Who gets a signal and how they react (#383), without a world. Channels and default reactions are those of
 * style/signals.toml, ranges the loud classes of style/sounds.toml, own reactions those of the plans named on each.
 */
class SignalDeliveryTest {
	static final Set<Channel> HEARD = Set.of(Channel.HEARD);
	static final Set<Channel> SEEN = Set.of(Channel.SEEN);
	static final Set<Channel> BOTH = Set.of(Channel.HEARD, Channel.SEEN);

	/** A sheep's alarm about a wolf: heard or seen, loud, 32 blocks. */
	static final Signal<String> ALARM = new Signal<>("sheep", "wolf", BOTH, 32, Map.of(
			Relation.ABOUT_ME, "give_up", Relation.IT_CAN_TAKE_ME, "alert", Relation.GROUP, "alert",
			Relation.KIN, "alert"));
	/** A cow's contact call: heard only, quiet, 8 blocks, about nobody. */
	static final Signal<String> CONTACT = new Signal<>("cow", null, HEARD, 8, Map.of(Relation.GROUP, "move_nearer"));

	private static Receiver<String> receiver(String who, double distance, boolean visible, Relation... relations) {
		return new Receiver<>(who, distance, visible, Set.of(relations), Map.of());
	}

	private static Receiver<String> planned(Map<Relation, String> own, Relation... relations) {
		return new Receiver<>("planned", 5, true, Set.of(relations), own);
	}

	private static void delivered(Set<Channel> via, Relation relation, String reaction, Delivery got) {
		assertEquals(new Delivery(via, relation, reaction), got);
	}

	/** The sender stands at distance 0, sees itself and is in its own group: still nothing. */
	@Test
	void theSenderNeverGetsItsOwnSignal() {
		assertNull(SignalDelivery.deliver(ALARM, receiver("sheep", 0, true, Relation.GROUP, Relation.IT_CAN_TAKE_ME)));
		assertNull(SignalDelivery.deliver(CONTACT, receiver("cow", 0, true, Relation.GROUP)));
		assertNotNull(SignalDelivery.deliver(CONTACT, receiver("other cow", 0, true, Relation.GROUP)));
	}

	@Test
	void aWallDoesNotStopWhatIsHeard() {
		delivered(HEARD, Relation.GROUP, "alert",
				SignalDelivery.deliver(ALARM, receiver("ewe", 10, false, Relation.GROUP)));
		delivered(HEARD, Relation.GROUP, "move_nearer",
				SignalDelivery.deliver(CONTACT, receiver("calf", 5, false, Relation.GROUP)));
	}

	/** The same alarm given without a sound: only who sees the sender gets it. */
	@Test
	void aSeenSignalNeedsALineOfSight() {
		Signal<String> silent = new Signal<>("sheep", "wolf", SEEN, 16, ALARM.reactions());
		delivered(SEEN, Relation.GROUP, "alert",
				SignalDelivery.deliver(silent, receiver("ewe", 10, true, Relation.GROUP)));
		assertNull(SignalDelivery.deliver(silent, receiver("ewe", 10, false, Relation.GROUP)));
	}

	/** Heard and seen at once is one alarm, not two. */
	@Test
	void twoChannelsMakeOneDelivery() {
		delivered(BOTH, Relation.GROUP, "alert",
				SignalDelivery.deliver(ALARM, receiver("ewe", 10, true, Relation.GROUP)));
	}

	@Test
	void theRangeBoundaryCounts() {
		assertNotNull(SignalDelivery.deliver(CONTACT, receiver("calf", 8, false, Relation.GROUP)));
		assertNull(SignalDelivery.deliver(CONTACT, receiver("calf", 8.01, true, Relation.GROUP)));
		assertNotNull(SignalDelivery.deliver(ALARM, receiver("ewe", 32, true, Relation.GROUP)));
		assertNull(SignalDelivery.deliver(ALARM, receiver("ewe", 32.01, true, Relation.GROUP)));
	}

	/** An animal nothing ties to sender or subject hears the signal and ignores it, which is not the same as not hearing. */
	@Test
	void anUnrelatedReceiverIgnoresIt() {
		delivered(BOTH, Relation.OTHER, "ignore", SignalDelivery.deliver(ALARM, receiver("elephant", 10, true)));
		delivered(HEARD, Relation.OTHER, "ignore", SignalDelivery.deliver(CONTACT, receiver("sheep", 5, true)));
		delivered(HEARD, Relation.KIN, "ignore",
				SignalDelivery.deliver(CONTACT, receiver("strange cow", 5, true, Relation.KIN)));
	}

	/** The wolf the alarm is about, another animal the wolf can take, and one that could take the sheep itself. */
	@Test
	void theSubjectIsNotTheSender() {
		delivered(BOTH, Relation.ABOUT_ME, "give_up",
				SignalDelivery.deliver(ALARM, receiver("wolf", 12, true, Relation.I_CAN_TAKE_IT)));
		delivered(BOTH, Relation.IT_CAN_TAKE_ME, "alert",
				SignalDelivery.deliver(ALARM, receiver("deer", 12, true, Relation.IT_CAN_TAKE_ME)));
		delivered(BOTH, Relation.I_CAN_TAKE_IT, "ignore",
				SignalDelivery.deliver(ALARM, receiver("bear", 12, true, Relation.I_CAN_TAKE_IT)));
	}

	/** mobs/domestic_sheep: [reactions.alarm] group = "flee". It holds for the flock, not for other prey. */
	@Test
	void aPlansOwnReactionReplacesTheDefault() {
		Map<Relation, String> sheep = Map.of(Relation.GROUP, "flee");
		delivered(BOTH, Relation.GROUP, "flee", SignalDelivery.deliver(ALARM, planned(sheep, Relation.GROUP)));
		delivered(BOTH, Relation.IT_CAN_TAKE_ME, "alert",
				SignalDelivery.deliver(ALARM, planned(sheep, Relation.IT_CAN_TAKE_ME)));
	}

	/**
	 * A plan's own reaction wins over the default of an earlier relation (plan-format.md): a badger only looks at its
	 * clan's alarm, also when the threat can take it. Without its own reaction the earlier relation decides.
	 */
	@Test
	void anOwnReactionBeatsTheDefaultOfAnEarlierRelation() {
		Map<Relation, String> badger = Map.of(Relation.GROUP, "look");
		delivered(BOTH, Relation.GROUP, "look",
				SignalDelivery.deliver(ALARM, planned(badger, Relation.IT_CAN_TAKE_ME, Relation.GROUP)));
		delivered(BOTH, Relation.IT_CAN_TAKE_ME, "alert",
				SignalDelivery.deliver(ALARM, planned(Map.of(), Relation.IT_CAN_TAKE_ME, Relation.GROUP)));
	}

	/** Two own reactions that both hold: the earlier relation's. An own "ignore" is a reaction, not a gap. */
	@Test
	void ownReactionsFollowTheOrderOfRelations() {
		Map<Relation, String> own = Map.of(Relation.IT_CAN_TAKE_ME, "ignore", Relation.GROUP, "flee", Relation.OTHER,
				"look");
		delivered(BOTH, Relation.IT_CAN_TAKE_ME, "ignore",
				SignalDelivery.deliver(ALARM, planned(own, Relation.GROUP, Relation.IT_CAN_TAKE_ME)));
		delivered(BOTH, Relation.OTHER, "look", SignalDelivery.deliver(ALARM, planned(own, Relation.KIN)));
	}

	/**
	 * Owner on #383: an ignored alarm does not satisfy a behaviour's {@code signal} trigger, whether the plan or the
	 * default ignores it. Any other reaction does.
	 */
	@Test
	void anIgnoredSignalTriggersNothing() {
		assertFalse(SignalDelivery.deliver(ALARM, receiver("elephant", 10, true)).triggers());
		assertFalse(SignalDelivery.deliver(ALARM, planned(Map.of(Relation.GROUP, "ignore"), Relation.GROUP)).triggers());
		assertTrue(SignalDelivery.deliver(ALARM, receiver("ewe", 10, false, Relation.GROUP)).triggers());
	}

	/**
	 * Owner on #383: noise is about nobody, so its predator/prey relations are against the sender. mobs/red_deer:
	 * [reactions.noise] it_can_take_me = "alert" for a wolf's noise; a wolf looks at a marmot digging.
	 */
	@Test
	void noiseRelationsAreAgainstTheSender() {
		Map<Relation, String> look = Map.of(Relation.IT_CAN_TAKE_ME, "look", Relation.I_CAN_TAKE_IT, "look");
		Signal<String> wolfNoise = new Signal<>("wolf", null, HEARD, 8, look);
		Signal<String> marmotNoise = new Signal<>("marmot", null, HEARD, 8, look);
		delivered(HEARD, Relation.IT_CAN_TAKE_ME, "alert", SignalDelivery.deliver(wolfNoise,
				new Receiver<>("red deer", 6, false, Set.of(Relation.IT_CAN_TAKE_ME), Map.of(Relation.IT_CAN_TAKE_ME, "alert"))));
		delivered(HEARD, Relation.I_CAN_TAKE_IT, "look",
				SignalDelivery.deliver(marmotNoise, receiver("wolf", 6, false, Relation.I_CAN_TAKE_IT)));
		assertNull(SignalDelivery.deliver(wolfNoise, receiver("red deer", 9, true, Relation.IT_CAN_TAKE_ME)));
	}

	/** Whether a signal is about the receiver follows from its subject, so a caller cannot claim otherwise. */
	@Test
	void derivedRelationsAreRefused() {
		assertThrows(IllegalArgumentException.class, () -> receiver("wolf", 5, true, Relation.ABOUT_ME));
		assertThrows(IllegalArgumentException.class, () -> receiver("sheep", 5, true, Relation.OTHER));
	}
}
