package brutalvanilla.kit;

import brutalvanilla.kit.GroundCalls.Sends;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import brutalvanilla.kit.SignalDelivery.Receiver;
import brutalvanilla.kit.SignalDelivery.Relation;
import brutalvanilla.kit.SignalDelivery.Signal;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The {@code food} signal (#385, #450): an animal at its kill shows it to those that eat carrion, and what each does.
 * Pure decisions; {@link GroundRoutine} looks round, walks there and makes the lighter one give way.
 *
 * <p>It is sent for as long as the animal is at the kill, so a receiver asks when it is hungry instead of having to
 * catch one moment. A kill in the water is shown to swimmers alone ({@link WaterHuntDriver}). The id a kill
 * goes by is its {@link Carcass}'s, which lies and is eaten up as long as one {@link Holder#goesFor goes for} it.
 */
public final class FoodSignal {
	/** The reactions of style/signals.toml that bring a receiver: whoever is at the kill, or only a lighter one. */
	public static final String COME = "come", COME_IF_HEAVIER = "come_if_heavier";
	/**
	 * Blocks from a kill within which a heavier comer drives off the one at it. shortcut: provisional, no plan gives one;
	 * the vultures' squabble starts as near.
	 */
	public static final double GIVES_WAY = 4;

	/** The signal, and the plan's own {@code [reactions.food]}, which come before the signal's. */
	public record Comes(Sends signal, Map<Relation, String> own) {
		public Comes {
			own = Map.copyOf(own);
		}
	}

	/** An animal's kill as the others round it find it. */
	interface Holder {
		/** The carcass, with whether it is at it now; null without one, or while it carries it. */
		@Nullable Seen kill();

		/** As {@link #kill}, for one that lies in the water, which only swimmers come to. */
		default @Nullable Seen sunkKill() {
			return null;
		}

		/** It leaves the carcass for good to this one. */
		void giveWay(AnimatedMob to);

		/** Whether the signal brings it to the kill this one is at, or it goes there or eats there already. */
		default boolean comesTo(AnimatedMob holder) {
			return false;
		}

		/** Whether it goes to this carcass or eats there. */
		default boolean goesFor(int carcass) {
			return false;
		}
	}

	/**
	 * Whether one of the two is at its kill and the other comes to it, or left it that kill. Who gives way there is the
	 * signal's to say, so neither is a threat to the other by being near.
	 */
	static boolean between(AnimatedMob one, AnimatedMob other) {
		return one.comesTo(other) || other.comesTo(one) || one.gaveWayTo(other) || other.gaveWayTo(one);
	}

	/** {@code UNAWARE}: the signal does not reach it; {@code STAYS_AWAY}: it does, but it does not come. */
	public enum Answer { UNAWARE, STAYS_AWAY, COMES }

	private FoodSignal() {
	}

	/**
	 * What a hungry animal that eats carrion does about a kill another is at.
	 *
	 * @param distance blocks to the one at the kill
	 * @param visible  whether it has a line of sight to that one
	 * @param heavier  whether it is the heavier of the two
	 */
	public static Answer answer(Comes comes, double distance, boolean visible, boolean heavier) {
		Sends food = comes.signal();
		var delivery = SignalDelivery.deliver(
				new Signal<>("holder", null, food.channels(), food.range(), food.reactions()),
				new Receiver<>("comer", distance, visible, Set.of(Relation.EATS_IT), comes.own()));
		if (delivery == null) {
			return Answer.UNAWARE;
		}
		return delivery.reaction().equals(COME) || heavier && delivery.reaction().equals(COME_IF_HEAVIER)
				? Answer.COMES : Answer.STAYS_AWAY;
	}
}
