package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Pastime;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Which of a plan's pastimes a ground animal starts. It decides only; {@link GroundRoutine} walks, plays and keeps the
 * per-pastime due flags. A pastime never delays a need: the routine asks only where threats, feeding and rest have
 * nothing to do.
 *
 * <p>A pastime with its own pacing, {@code now_and_then} or {@code after}, is {@link #eventful}: it is due when its
 * flag was rolled or the behaviour it follows just ended. One without, such as {@code idle} alone or only gates like
 * {@code hunger_below} and {@code time_is}, would hold the animal for ever if it won every time, so it competes with
 * the idle wander walk: {@link #pickIdle} takes evenly at random among that walk and the pastimes open then. No number
 * is made up for it.
 */
public final class GroundPastimes {
	private GroundPastimes() {}

	/** A pastime's {@code starts}. */
	public sealed interface Cond {}

	/** {@code idle}: holds wherever the routine asks, as it asks only when nothing else wants to run. */
	public record Idle() implements Cond {}

	/** {@code now_and_then}: holds while the pastime's due flag is set; {@link Pastime#minutes} paces the flag. */
	public record Paced() implements Cond {}

	public record Time(Gate when) implements Cond {}

	public record HungerAbove(double value) implements Cond {}

	public record HungerBelow(double value) implements Cond {}

	/** {@code not = { prey_within }}: no prey of its hunt is within {@code blocks}. */
	public record NoPrey(double blocks) implements Cond {}

	public record TiredAbove(double value) implements Cond {}

	/** {@code after}: holds at the first decision after the named behaviour ended. */
	public record After(String behaviour) implements Cond {}

	/** {@code place_within}: a place of this kind within {@code blocks} (as far as {@link Inputs#near} looks). */
	public record Near(String place, double blocks) implements Cond {}

	/** {@code none_running}: no member of its group in sight runs this behaviour, so one at a time keeps watch. */
	public record NoneRunning(String behaviour, double sight) implements Cond {}

	/** {@code group_state = "feeding"}: a member of its group in sight feeds. */
	public record GroupFeeds(double sight) implements Cond {}

	/** {@code sex_is} and {@code form_is}: it is one of these forms ({@link AnimatedMob#form()}). */
	public record FormIs(Set<String> forms) implements Cond {
		public FormIs {
			forms = Set.copyOf(forms);
		}
	}

	/** What a member of its group shows of its routine. */
	public record Doing(String behaviour, boolean feeding) {}

	/** {@code not = { in_zone = "water" }} of a swimmer: it is out of the water. */
	public record OnLand() implements Cond {}

	public record Any(List<Cond> of) implements Cond {
		public Any {
			of = List.copyOf(of);
		}
	}

	public record All(List<Cond> of) implements Cond {
		public All {
			of = List.copyOf(of);
		}
	}

	/**
	 * What a decision knows; {@code ended} is the behaviour that ended since the last decision, null for none.
	 * {@code onLand} is a swimmer's: only its plans test it. {@code form} is the animal's ({@link AnimatedMob#form()}).
	 */
	public record Inputs(Phase now, double hunger, double tired, @Nullable String ended, NearPlace near, Group group,
			boolean onLand, String form, NearPrey prey) {
		public Inputs(Phase now, double hunger, double tired, @Nullable String ended, NearPlace near, Group group,
				boolean onLand, String form) {
			this(now, hunger, tired, ended, near, group, onLand, form, blocks -> false);
		}

		public Inputs(Phase now, double hunger, double tired, @Nullable String ended, NearPlace near, Group group,
				boolean onLand) {
			this(now, hunger, tired, ended, near, group, onLand, AnimatedMob.MAIN);
		}

		public Inputs(Phase now, double hunger, double tired, @Nullable String ended, NearPlace near, Group group,
				String form) {
			this(now, hunger, tired, ended, near, group, false, form);
		}

		/** Of a grown animal of the main form. */
		public Inputs(Phase now, double hunger, double tired, @Nullable String ended, NearPlace near, Group group) {
			this(now, hunger, tired, ended, near, group, false, AnimatedMob.MAIN);
		}

		/** Without a group. */
		public Inputs(Phase now, double hunger, double tired, @Nullable String ended, NearPlace near) {
			this(now, hunger, tired, ended, near, sight -> List.of());
		}
	}

	/** The members of its group it sees within these blocks. */
	public interface Group {
		List<Doing> within(double sight);
	}

	/** Whether prey of its hunt is within this many blocks. */
	public interface NearPrey {
		boolean within(double blocks);
	}

	/** Whether a place of this kind is within this many blocks. */
	public interface NearPlace {
		boolean within(String place, double blocks);
	}

	/** The pacing of a pastime that has one: it gets a due flag, rolled every think tick. */
	public static boolean eventful(Cond cond) {
		return switch (cond) {
			case Paced p -> true;
			case After a -> true;
			case Any any -> any.of.stream().anyMatch(GroundPastimes::eventful);
			case All all -> all.of.stream().anyMatch(GroundPastimes::eventful);
			default -> false;
		};
	}

	/**
	 * Whether a hungry animal with no prey to go for may still play it: its {@code starts} asks for hunger, or prey that
	 * comes near ends it ({@link Pastime#untilPrey}).
	 */
	public static boolean awaitsPrey(Pastime pastime) {
		return pastime.untilPrey() > 0 || asksHunger(pastime.starts());
	}

	private static boolean asksHunger(Cond cond) {
		return switch (cond) {
			case HungerAbove h -> true;
			case Any any -> any.of.stream().anyMatch(GroundPastimes::asksHunger);
			case All all -> all.of.stream().anyMatch(GroundPastimes::asksHunger);
			default -> false;
		};
	}

	public static boolean holds(Cond cond, Inputs in, boolean due) {
		return switch (cond) {
			case Idle i -> true;
			case Paced p -> due;
			case Time t -> t.when.open(in.now);
			case HungerAbove h -> in.hunger > h.value;
			case HungerBelow h -> in.hunger < h.value;
			case NoPrey n -> !in.prey.within(n.blocks);
			case TiredAbove t -> in.tired > t.value;
			case After a -> a.behaviour.equals(in.ended);
			case Near n -> in.near.within(n.place, n.blocks);
			case NoneRunning n -> in.group.within(n.sight).stream().noneMatch(o -> o.behaviour.equals(n.behaviour));
			case GroupFeeds g -> in.group.within(g.sight).stream().anyMatch(Doing::feeding);
			case OnLand l -> in.onLand;
			case FormIs f -> f.forms.contains(in.form);
			case Any any -> any.of.stream().anyMatch(c -> holds(c, in, due));
			case All all -> all.of.stream().allMatch(c -> holds(c, in, due));
		};
	}

	/** Whether the condition can hold for an animal of this form at all. */
	static boolean openTo(String form, Cond cond) {
		return switch (cond) {
			case FormIs f -> f.forms.contains(form);
			case Any any -> any.of.stream().anyMatch(c -> openTo(form, c));
			case All all -> all.of.stream().allMatch(c -> openTo(form, c));
			default -> true;
		};
	}

	/** Sets the due flag of each pastime with a {@code now_and_then} by its rate, once per {@code thinkTicks}. */
	public static void roll(List<Pastime> pastimes, boolean[] due, int thinkTicks, int ticksPerSecond, Random random) {
		for (int i = 0; i < due.length; i++) {
			if (pastimes.get(i).minutes() > 0 && random.nextDouble() < thinkTicks / (pastimes.get(i).minutes() * 60 * ticksPerSecond)) {
				due[i] = true;
			}
		}
	}

	/** An eventful pastime that is open, at random among them; null for none. */
	public static @Nullable Pastime pickDue(List<Pastime> pastimes, boolean[] due, Inputs in, Random random) {
		List<Pastime> open = new ArrayList<>();
		for (int i = 0; i < due.length; i++) {
			if (eventful(pastimes.get(i).starts()) && holds(pastimes.get(i).starts(), in, due[i])) {
				open.add(pastimes.get(i));
			}
		}
		return open.isEmpty() ? null : open.get(random.nextInt(open.size()));
	}

	/**
	 * A pastime without pacing that is open, or null for the walk: evenly at random among the walk and these. With
	 * {@code forced} (the lab's "pastime due") never the walk.
	 */
	public static @Nullable Pastime pickIdle(List<Pastime> pastimes, Inputs in, boolean forced, Random random) {
		List<Pastime> open = new ArrayList<>();
		for (Pastime pastime : pastimes) {
			if (!eventful(pastime.starts()) && holds(pastime.starts(), in, false)) {
				open.add(pastime);
			}
		}
		if (open.isEmpty()) {
			return null;
		}
		int pick = random.nextInt(open.size() + (forced ? 0 : 1));
		return pick < open.size() ? open.get(pick) : null;
	}
}
