package brutalvanilla.kit;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Whether one receiver gets a signal and what it does with it (#383): the rule of {@code style/signals.toml} and design
 * section 5, from explicit observations. It never looks at the world, remembers nothing and raises no fear. The caller
 * says who is in reach, what it sees and how it is related; this decides once per sender and receiver.
 *
 * <p>A receiver sends nothing on, whatever the signal's {@code relays} says: limits for relaying are not settled.
 */
public final class SignalDelivery {
	/** How a signal reaches others: everything in range, or only who sees the sender. */
	public enum Channel {
		HEARD, SEEN
	}

	/**
	 * What the receiver is to the sender and to the subject, in the order of {@code style/signals.toml}. It can be
	 * several at once, such as of the sender's group and prey to the threat.
	 */
	public enum Relation {
		ABOUT_ME, IT_CAN_TAKE_ME, I_CAN_TAKE_IT, EATS_IT, GROUP, KIN, OTHER
	}

	/** The reaction to a signal no rule names. */
	public static final String IGNORE = "ignore";

	/** The reactions to a signal that starts no alert: a glance at the sender, or a walk to it. */
	public static final String LOOK = "look";
	public static final String COME = "come";

	/**
	 * What a signal that started no alert does to a ground animal: {@link #LOOK}, {@link #COME} or {@link #IGNORE}.
	 * shortcut: threat and prey stand for {@code it_can_take_me} and {@code i_can_take_it} and carrion eaters do not come,
	 * until the food web says who can take whom.
	 *
	 * @param looksAtGroup its plan only looks at its group's alarm ({@code [reactions.alarm] group = "look"})
	 * @param kin          the sender is of its species
	 * @param threat       the sender can take it
	 * @param prey         it can take the sender
	 */
	public static String unalerted(String signal, boolean looksAtGroup, boolean kin, boolean threat, boolean prey) {
		return switch (signal) {
			case "alarm" -> kin && looksAtGroup ? LOOK : IGNORE;
			// Nobody minds the noise of its own kind.
			case "noise" -> !kin && (threat || prey) ? LOOK : IGNORE;
			case "distress" -> !kin && !threat && prey ? COME : IGNORE;
			default -> IGNORE;
		};
	}

	/**
	 * A signal as it was sent.
	 *
	 * @param sender    who sent it
	 * @param subject   who it is about, such as an alarm's threat; null when it concerns nobody
	 * @param range     blocks: the {@code loud} class of the sound that carries it, else the signal's own range
	 * @param reactions the signal's default reactions
	 */
	public record Signal<T>(T sender, @Nullable T subject, Set<Channel> channels, double range,
			Map<Relation, String> reactions) {
		public Signal {
			channels = Set.copyOf(channels);
			reactions = Map.copyOf(reactions);
		}
	}

	/**
	 * One animal the signal may reach.
	 *
	 * @param distance  blocks from the sender
	 * @param visible   it has a line of sight to the sender, not to the subject
	 * @param relations what the food web and the group say. {@code ABOUT_ME} and {@code OTHER} are worked out here and
	 *                  may not be given. For {@code noise}, which is about nobody, {@code IT_CAN_TAKE_ME} and
	 *                  {@code I_CAN_TAKE_IT} are against the sender (owner, #383)
	 * @param own       the plan's {@code [reactions.<signal>]} for this signal
	 */
	public record Receiver<T>(T who, double distance, boolean visible, Set<Relation> relations,
			Map<Relation, String> own) {
		public Receiver {
			relations = Set.copyOf(relations);
			own = Map.copyOf(own);
			if (relations.contains(Relation.ABOUT_ME) || relations.contains(Relation.OTHER)) {
				throw new IllegalArgumentException("about_me and other are worked out from the signal, got " + relations);
			}
		}
	}

	/**
	 * A signal that arrived, once however many channels carried it.
	 *
	 * @param via      every channel it arrived by
	 * @param relation the relation the reaction was chosen by
	 * @param reaction a name of {@code style/signals.toml}; {@link #IGNORE} when it arrived but nothing follows
	 */
	public record Delivery(Set<Channel> via, Relation relation, String reaction) {
		/** Whether it satisfies a behaviour's {@code signal} trigger: an ignored signal does not (owner, #383). */
		public boolean triggers() {
			return !reaction.equals(IGNORE);
		}
	}

	private SignalDelivery() {
	}

	/** The delivery, or null when the signal does not reach the receiver. The range's boundary counts. */
	public static <T> @Nullable Delivery deliver(Signal<T> signal, Receiver<T> receiver) {
		if (receiver.who().equals(signal.sender()) || !(receiver.distance() <= signal.range())) {
			return null;
		}
		Set<Channel> via = EnumSet.noneOf(Channel.class);
		for (Channel channel : signal.channels()) {
			if (channel == Channel.HEARD || receiver.visible()) {
				via.add(channel);
			}
		}
		if (via.isEmpty()) {
			return null;
		}
		// An enum set goes through the relations in their order of precedence.
		Set<Relation> holds = EnumSet.of(Relation.OTHER);
		holds.addAll(receiver.relations());
		if (receiver.who().equals(signal.subject())) {
			holds.add(Relation.ABOUT_ME);
		}
		// The plan's own reactions first, over every relation; only then the defaults (plan-format.md).
		for (Map<Relation, String> reactions : List.of(receiver.own(), signal.reactions())) {
			for (Relation relation : holds) {
				String reaction = reactions.get(relation);
				if (reaction != null) {
					return new Delivery(via, relation, reaction);
				}
			}
		}
		return new Delivery(via, holds.iterator().next(), IGNORE);
	}
}
