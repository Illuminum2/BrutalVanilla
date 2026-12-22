package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundSeason.Season;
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
 * The calls one idle ground animal makes ({@code call}, #385), now and then, such as a howl at night, or while a drive
 * is high, such as a bray for company, and who gets the signal of one. {@link GroundRoutine} plays the call; this only decides.
 */
public final class GroundCalls {
	/** The clip's mark a call sounds at; a clip without it sounds at its start (style/sounds.toml). */
	public static final String SOUND = "sound";
	/** The signal that keeps a group together, and its reaction: towards the caller until within the group's distance. */
	public static final String CONTACT = "contact";
	public static final String MOVE_NEARER = "move_nearer";
	/** The reaction of a rival or mate to a call ({@code courting}): it calls back with its own call of that signal. */
	public static final String ANSWER = "answer";
	/** Ticks before a call that a drive asks for comes again. Provisional: the format says nothing of repeating. */
	public static final int AGAIN = 60 * 20;
	/** Ticks away from its group in which its wish for company fills. Provisional: the plans give no rate. */
	public static final int COMPANY = 600 * 20;
	/** A call plays through once, so it is never held. */
	private static final Duration ONCE = new Duration(1, 1);

	/** What a call sends: a signal of style/signals.toml, as far as the sound that carries it. */
	public record Sends(String signal, Set<Channel> channels, double range, Map<Relation, String> reactions) {}

	/**
	 * Who may make a call and what else makes it due than chance.
	 *
	 * @param forms        the forms that may ({@code sex_is}), any with none
	 * @param urgeAbove    the urge it must be above ({@code urge_above}), -1 without one
	 * @param companyAbove the wish for company above which it is due ({@code company_above}), 1 without one
	 */
	public record Only(GroundSeason season, Set<String> forms, double urgeAbove, double companyAbove) {
		public static final Only ANY = new Only(GroundSeason.ANY, Set.of(), -1, 1);
	}

	/** What a call asks about the animal that makes it; {@code season} is null while unknown. */
	public record Me(@Nullable Season season, String form, double urge) {}

	/** {@code minutes}: how often on average ({@code now_and_then}), counted only while {@code when} is open; 0 never. */
	public record Call(String name, String clip, double minutes, Gate when, Sends sends, Only only) {
		public Call(String name, String clip, double minutes, Gate when, Sends sends) {
			this(name, clip, minutes, when, sends, Only.ANY);
		}

		public Call only(Only only) {
			return new Call(name, clip, minutes, when, sends, only);
		}

		Action action() {
			return new Action(name, clip, ONCE);
		}

		private boolean may(Me me) {
			return only.season().open(me.season()) && (only.forms().isEmpty() || only.forms().contains(me.form()))
					&& me.urge() > only.urgeAbove();
		}
	}

	private final List<Call> calls;
	private final boolean[] due;
	/** The tick from which a drive may ask for each call again. */
	private final int[] again;
	/** The tick a member of its group was last near it. */
	private int together;

	public GroundCalls(List<Call> calls) {
		this.calls = calls;
		due = new boolean[calls.size()];
		again = new int[calls.size()];
	}

	/** Makes every call due, or none: a scene's controlled input. */
	public void set(boolean due) {
		Arrays.fill(this.due, due);
		if (due) {
			Arrays.fill(again, 0);
		}
	}

	/** Once per think of {@code ticks}: a call whose time of day it is may become due. */
	public void roll(int ticks, Phase now, Random random) {
		for (int i = 0; i < due.length; i++) {
			Call call = calls.get(i);
			if (call.minutes() > 0 && call.when().open(now) && random.nextDouble() < ticks / (call.minutes() * 60 * 20)) {
				due[i] = true;
			}
		}
	}

	/** A member of its group is near it now, so it does not want for company. */
	public void together(int tick) {
		together = tick;
	}

	/** Its wish for company, 0 to 1. */
	public double company(int tick) {
		return Math.min(1, (tick - together) / (double) COMPANY);
	}

	/**
	 * The first call in plan order that is due, or that a drive asks for, whose time of day it is and that it may make;
	 * null with none.
	 */
	public @Nullable Call take(Phase now, int tick, Me me) {
		for (int i = 0; i < due.length; i++) {
			Call call = calls.get(i);
			if (!call.when().open(now) || !call.may(me)) {
				continue;
			}
			// With no now_and_then, its urge alone asks for it.
			boolean asked = call.minutes() == 0 && call.only().companyAbove() == 1
					|| company(tick) > call.only().companyAbove();
			if (due[i] || asked && tick >= again[i]) {
				made(call, tick);
				return call;
			}
		}
		return null;
	}

	/** It makes this call now, also in answer to one. */
	public void made(Call call, int tick) {
		int i = calls.indexOf(call);
		due[i] = false;
		again[i] = tick + AGAIN;
	}

	/** Whether one of its calls waits for an urge that rises in this season. */
	public boolean urges(@Nullable Season season) {
		return calls.stream().anyMatch(c -> c.only().urgeAbove() >= 0 && c.only().season().open(season));
	}

	/** Its first call in plan order that sends this signal and that it may make; null with none. */
	public @Nullable Call sending(String signal, Me me) {
		return calls.stream().filter(c -> c.sends().signal().equals(signal) && c.may(me)).findFirst().orElse(null);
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
