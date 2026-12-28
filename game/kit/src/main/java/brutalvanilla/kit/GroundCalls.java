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
import java.util.function.BooleanSupplier;
import org.jspecify.annotations.Nullable;

/**
 * The calls one ground animal makes ({@code call}, #385): idle now and then, such as a howl at night, or while a drive
 * is high, such as a bray for company, and at a threat during its alert; and who gets the signal of one.
 * {@link GroundRoutine} plays the call; this only decides.
 */
public final class GroundCalls {
	/** The clip's mark a call sounds at; a clip without it sounds at its start (style/sounds.toml). */
	public static final String SOUND = "sound";
	/** The signal that keeps a group together, and its reaction: towards the caller until within the group's distance. */
	public static final String CONTACT = "contact";
	public static final String MOVE_NEARER = "move_nearer";
	/** The reaction of one warned by an alarm. */
	public static final String ALERT = "alert";
	/** The reaction of a rival or mate to a call ({@code courting}): it calls back with its own call of that signal. */
	public static final String ANSWER = "answer";
	/** Ticks before a call that a drive asks for comes again. Provisional: the format says nothing of repeating. */
	public static final int AGAIN = 60 * 20;
	/** Ticks away from its group in which its wish for company fills. Provisional: the plans give no rate. */
	public static final int COMPANY = 600 * 20;
	/** A call plays through once, so it is never held. */
	private static final Duration ONCE = new Duration(1, 1);

	/** What a call sends: a signal of style/signals.toml, as far as the sound that carries it. */
	public record Sends(String signal, Set<Channel> channels, double range, Map<Relation, String> reactions) {
		/** A call without {@code sends}: a sound that tells no animal anything, such as the gull's long call. */
		public static final Sends NOTHING = new Sends("", Set.of(), 0, Map.of());
	}

	/**
	 * Who may make a call and what else makes it due than chance.
	 *
	 * @param forms        the forms that may ({@code sex_is}), any with none
	 * @param urgeAbove    the urge it must be above ({@code urge_above}), -1 without one
	 * @param companyAbove the wish for company above which it is due ({@code company_above}), 1 without one
	 */
	public record Only(GroundSeason season, Set<String> forms, double urgeAbove, double companyAbove) {
		public static final Only ANY = new Only(GroundSeason.ANY, Set.of(), -1, 1);

		boolean madeBy(String form) {
			return forms.isEmpty() || forms.contains(form);
		}
	}

	/** What a call asks about the animal that makes it; {@code season} is null while unknown. */
	public record Me(@Nullable Season season, String form, double urge) {}

	/**
	 * A call during its alert, once for each danger.
	 *
	 * @param within  blocks within which the threat makes it
	 * @param after   the alert's freeze it waits out, then makes it or not at all ({@code after}); null at once
	 * @param onAlarm whether a neighbour's alarm makes it too ({@code signal})
	 * @param inWater whether only in water ({@code in_zone})
	 * @param onGroup whether its group fleeing makes it too ({@code group_state})
	 */
	public record AtAlert(double within, @Nullable Duration after, boolean onAlarm, boolean inWater, boolean onGroup) {
		public AtAlert(double within, @Nullable Duration after, boolean onAlarm, boolean inWater) {
			this(within, after, onAlarm, inWater, false);
		}

		public AtAlert orWithGroup() {
			return new AtAlert(within, after, onAlarm, inWater, true);
		}
	}

	/** {@code minutes}: how often on average ({@code now_and_then}), counted only while {@code when} is open; 0 never. */
	public record Call(String name, String clip, double minutes, Gate when, Sends sends, Only only,
			@Nullable AtAlert alert, boolean gesture) {
		public Call(String name, String clip, double minutes, Gate when, Sends sends) {
			this(name, clip, minutes, when, sends, Only.ANY, null, false);
		}

		public Call only(Only only) {
			return new Call(name, clip, minutes, when, sends, only, alert, gesture);
		}

		public Call at(AtAlert alert) {
			return new Call(name, clip, minutes, when, sends, only, alert, gesture);
		}

		/** Its clip is a gesture, played over whatever it does while it answers a threat. */
		public Call asGesture() {
			return new Call(name, clip, minutes, when, sends, only, alert, true);
		}

		Action action() {
			return new Action(name, clip, ONCE);
		}

		private boolean may(Me me) {
			return only.season().open(me.season()) && only.madeBy(me.form())
					&& me.urge() > only.urgeAbove();
		}
	}

	private final List<Call> calls;
	private final boolean[] due;
	/** The tick from which a drive may ask for each call again. */
	private final int[] again;
	/** Its calls during an alert that the present danger has had, and the freeze each waits out, -1 before it is drawn. */
	private final boolean[] had;
	private final int[] freeze;
	/** The tick a member of its group was last near it. */
	private int together;

	public GroundCalls(List<Call> calls) {
		this.calls = calls;
		due = new boolean[calls.size()];
		again = new int[calls.size()];
		had = new boolean[calls.size()];
		freeze = new int[calls.size()];
		calm();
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
			if (call.alert() != null || !call.when().open(now) || !call.may(me)) {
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

	/**
	 * The call it now makes during its alert with an action of its own, null with none.
	 *
	 * @param threat  blocks to the threat it senses, infinite without one
	 * @param alarm   a neighbour's alarm was heard since this danger began
	 * @param watched ticks of this danger it has stood in its alert
	 */
	public @Nullable Call atAlert(double threat, boolean alarm, boolean inWater, int watched, int tick, Me me,
			Random random) {
		return atThreat(false, threat, alarm, () -> false, inWater, watched, tick, me, random);
	}

	/**
	 * The gesture it now calls with over whatever answers the threat, its alert or its flight; null with none. Once for
	 * each danger, as {@link #atAlert}.
	 *
	 * @param groupFlees whether a member of its group in sight flees; only asked for a call that waits for it
	 */
	public @Nullable Call gestureAt(double threat, boolean alarm, BooleanSupplier groupFlees, boolean inWater, int tick,
			Me me, Random random) {
		return atThreat(true, threat, alarm, groupFlees, inWater, 0, tick, me, random);
	}

	private @Nullable Call atThreat(boolean gesture, double threat, boolean alarm, BooleanSupplier groupFlees,
			boolean inWater, int watched, int tick, Me me, Random random) {
		for (int i = 0; i < had.length; i++) {
			Call call = calls.get(i);
			AtAlert at = call.alert();
			if (at == null || call.gesture() != gesture || had[i] || tick < again[i] || !call.may(me)) {
				continue;
			}
			if (at.after() != null) {
				if (freeze[i] < 0) {
					freeze[i] = at.after().sample(random);
				}
				if (watched < freeze[i]) {
					continue;
				}
				// The freeze is over: it calls now or not at all.
				had[i] = true;
			}
			if ((!at.inWater() || inWater)
					&& (threat <= at.within() || alarm && at.onAlarm() || at.onGroup() && groupFlees.getAsBoolean())) {
				had[i] = true;
				made(call, tick);
				return call;
			}
		}
		return null;
	}

	/**
	 * Marks its calls during an alert with this clip as had by this danger, as a flight plays the clip itself (the
	 * beaver's slap as it gets to the water). True when one was had already, so the flight leaves it out.
	 */
	public boolean spend(String clip) {
		boolean already = false;
		for (int i = 0; i < had.length; i++) {
			if (calls.get(i).alert() != null && calls.get(i).clip().equals(clip)) {
				already |= had[i];
				had[i] = true;
			}
		}
		return already;
	}

	/** The danger is over, so each call during an alert is due for the next one. */
	public void calm() {
		Arrays.fill(had, false);
		Arrays.fill(freeze, -1);
	}

	/** It makes this call now, also in answer to one. */
	public void made(Call call, int tick) {
		int i = calls.indexOf(call);
		due[i] = false;
		again[i] = tick + AGAIN;
	}

	/** Whether one of the calls this form makes waits for an urge that rises in this season. */
	public boolean urges(@Nullable Season season, String form) {
		return calls.stream().anyMatch(c -> c.only().urgeAbove() >= 0 && c.only().season().open(season)
				&& c.only().madeBy(form));
	}

	/** Its first call in plan order that answers one heard of this signal and that it may make; null with none. */
	public @Nullable Call sending(String signal, Me me) {
		return calls.stream().filter(c -> c.alert() == null && c.sends().signal().equals(signal)
				&& c.sends().reactions().containsValue(ANSWER) && c.may(me)).findFirst().orElse(null);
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
