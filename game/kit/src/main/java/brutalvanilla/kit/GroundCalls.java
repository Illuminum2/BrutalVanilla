package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.SignalDelivery.Channel;
import brutalvanilla.kit.SignalDelivery.Delivery;
import brutalvanilla.kit.SignalDelivery.Receiver;
import brutalvanilla.kit.SignalDelivery.Relation;
import brutalvanilla.kit.SignalDelivery.Signal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The calls one idle ground animal makes now and then ({@code call}, #385), such as a howl at night, and who gets the
 * signal of one. {@link GroundRoutine} plays the call; this only decides.
 */
public final class GroundCalls {
	/** The clip's mark a call sounds at; a clip without it sounds at its start (style/sounds.toml). */
	public static final String SOUND = "sound";
	/** The signal that keeps a group together, and its reaction: towards the caller until within the group's distance. */
	public static final String CONTACT = "contact";
	public static final String MOVE_NEARER = "move_nearer";
	/** The reaction of a rival or mate to a call ({@code courting}): it calls back with its own call of that signal. */
	public static final String ANSWER = "answer";
	/** A call plays through once, so it is never held. */
	private static final Duration ONCE = new Duration(1, 1);

	/** What a call sends: a signal of style/signals.toml, as far as the sound that carries it. */
	public record Sends(String signal, Set<Channel> channels, double range, Map<Relation, String> reactions) {}

	/** {@code minutes}: how often on average ({@code now_and_then}), counted only while {@code when} is open. */
	public record Call(String name, String clip, double minutes, Gate when, Sends sends) {
		Action action() {
			return new Action(name, clip, ONCE);
		}
	}

	private final List<Call> calls;
	private final boolean[] due;

	public GroundCalls(List<Call> calls) {
		this.calls = calls;
		due = new boolean[calls.size()];
	}

	/** Makes every call due, or none: a scene's controlled input. */
	public void set(boolean due) {
		Arrays.fill(this.due, due);
	}

	/** Once per think of {@code ticks}: a call whose time of day it is may become due. */
	public void roll(int ticks, Phase now, Random random) {
		for (int i = 0; i < due.length; i++) {
			Call call = calls.get(i);
			if (call.when().open(now) && random.nextDouble() < ticks / (call.minutes() * 60 * 20)) {
				due[i] = true;
			}
		}
	}

	/** The first due call in plan order whose time of day it is, which then is no longer due; null with none. */
	public @Nullable Call take(Phase now) {
		for (int i = 0; i < due.length; i++) {
			if (due[i] && calls.get(i).when().open(now)) {
				due[i] = false;
				return calls.get(i);
			}
		}
		return null;
	}

	/** Its first call in plan order that sends this signal, which answers one heard; null with none. */
	public @Nullable Call sending(String signal) {
		return calls.stream().filter(c -> c.sends().signal().equals(signal)).findFirst().orElse(null);
	}

	/**
	 * What one animal does with this call; null when it does not reach it.
	 * shortcut: a plan's own {@code [reactions]} are not read, until a plan has one for a signal that calls send.
	 *
	 * @param member whether the receiver is of the caller's group
	 */
	public static <T> @Nullable Delivery reaches(Sends sends, T sender, T receiver, double distance, boolean visible,
			boolean member) {
		return SignalDelivery.deliver(
				new Signal<>(sender, null, sends.channels(), sends.range(), sends.reactions()),
				new Receiver<>(receiver, distance, visible, member ? Set.of(Relation.GROUP) : Set.of(), Map.of()));
	}
}
