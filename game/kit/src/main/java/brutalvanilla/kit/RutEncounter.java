package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Duration;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * One encounter between two animals (design.md#9), such as the bison's fight_rival and its clash. Both animals share
 * this object and it holds both until it ends. The caller owns the clock, the senses and the movement: each tick it
 * reports what it saw and asks each animal's {@link #order}.
 */
public final class RutEncounter {
	/**
	 * The starting behaviour's tests, {@code season}, {@code sex_is} and {@code urge_above}, passed by each animal: any
	 * of {@code seasons} and any of {@code forms}, the card's forms that have that sex.
	 */
	public record Starts(Set<String> seasons, Set<String> forms, double urgeAbove) {
		/** With one season and one form. */
		public Starts(String season, String form, double urgeAbove) {
			this(Set.of(season), Set.of(form), urgeAbove);
		}

		/** Of these forms in every season, whatever the urge: a bout in play ({@link RutDriver.Play}). */
		public static Starts anyTime(Set<String> forms) {
			Set<String> every = new java.util.HashSet<>();
			for (GroundSeason.Season season : GroundSeason.Season.values()) {
				every.add(season.name().toLowerCase(java.util.Locale.ROOT));
			}
			return new Starts(Set.copyOf(every), forms, -1);
		}

		boolean pass(String now, Animal animal) {
			return seasons.contains(now) && forms.contains(animal.form) && animal.urge > urgeAbove;
		}
	}

	/** Who the other may be; {@code forms} as in {@link Starts}, {@code massWithin} a fraction of the heavier mass. */
	public record Other(boolean sameSpecies, Set<String> forms, double massWithin) {
		/** With one form. */
		public Other(boolean sameSpecies, String form, double massWithin) {
			this(sameSpecies, Set.of(form), massWithin);
		}

		boolean fits(Animal self, Animal other) {
			return (!sameSpecies || self.species.equals(other.species)) && forms.contains(other.form)
					&& Math.abs(self.mass - other.mass) <= massWithin * Math.max(self.mass, other.mass);
		}
	}

	public enum Role { SELF, OTHER, BOTH, LIGHTER, HEAVIER }
	public record Slot(boolean action, String clip) {}

	public sealed interface Until {
		record ActionDone() implements Until {}
		record Within(double blocks) implements Until {}
		record Beyond(double blocks) implements Until {}
		record Time(Duration ticks) implements Until {}
		record Moved(double blocks) implements Until {}
	}

	public record Step(Role role, Slot slot, Until until) {}
	/** {@code limitTicks} is the longest one step may take; the plan has no value for it yet. */
	public record Plan(Starts starts, Other other, List<Step> steps, int limitTicks) {}

	public record Animal(Object id, String species, String form, double mass, double urge) {}
	/** One animal this tick: still there, its action finished, blocks moved since the step began. */
	public record Seen(boolean present, boolean actionDone, double moved) {}
	/** {@code toward}: face or approach the other; otherwise go away from it. */
	public record Order(Slot slot, boolean toward) {}
	public enum End { DONE, TIE, INTERRUPTED, PARTNER_LOST, TIMED_OUT }

	private final Plan plan;
	private final Animal self, other;
	private final Map<Object, RutEncounter> engaged;
	private final Random random;
	private int step = -1, ticks, timeTicks;
	private @Nullable End end;

	private RutEncounter(Plan plan, Animal self, Animal other, Map<Object, RutEncounter> engaged, Random random) {
		this.plan = plan;
		this.self = self;
		this.other = other;
		this.engaged = engaged;
		this.random = random;
	}

	/**
	 * Starts when both pass the starting tests (the other joins only if its own selector agrees), the other fits and
	 * neither is held by another encounter; null otherwise. {@code engaged} maps each held animal's id to its encounter.
	 */
	public static @Nullable RutEncounter start(Plan plan, String season, Animal self, Animal other,
			Map<Object, RutEncounter> engaged, Random random) {
		if (self.id.equals(other.id) || engaged.containsKey(self.id) || engaged.containsKey(other.id)
				|| !plan.starts.pass(season, self) || !plan.starts.pass(season, other) || !plan.other.fits(self, other)) {
			return null;
		}
		var encounter = new RutEncounter(plan, self, other, engaged, random);
		engaged.put(self.id, encounter);
		engaged.put(other.id, encounter);
		encounter.next();
		return encounter;
	}

	/** Advances one tick; the end once it has ended, null while it runs. */
	public @Nullable End tick(double distance, Seen selfSeen, Seen otherSeen) {
		if (end != null) {
			return end;
		}
		if (!selfSeen.present || !otherSeen.present) {
			return finish(End.PARTNER_LOST);
		}
		ticks++;
		if (reached(distance, selfSeen, otherSeen)) {
			next();
		} else if (ticks >= plan.limitTicks) {
			finish(End.TIMED_OUT);
		}
		return end;
	}

	/** Either animal was called away (a threat, a hit): both are released. */
	public End interrupt() {
		return end != null ? end : finish(End.INTERRUPTED);
	}

	/** What this animal does now; null when the step is not its or the encounter has ended. */
	public @Nullable Order order(Object id) {
		if (end != null) {
			return null;
		}
		Step current = plan.steps.get(step);
		boolean away = current.until instanceof Until.Moved || current.until instanceof Until.Beyond;
		return acts(self.id.equals(id) ? self : other) ? new Order(current.slot, !away) : null;
	}

	public int step() {
		return step;
	}

	public @Nullable End end() {
		return end;
	}

	private boolean reached(double distance, Seen selfSeen, Seen otherSeen) {
		return switch (plan.steps.get(step).until) {
			case Until.ActionDone u -> (!acts(self) || selfSeen.actionDone) && (!acts(other) || otherSeen.actionDone);
			case Until.Within u -> distance <= u.blocks;
			case Until.Beyond u -> distance > u.blocks;
			case Until.Time u -> ticks >= timeTicks;
			case Until.Moved u -> (!acts(self) || selfSeen.moved >= u.blocks) && (!acts(other) || otherSeen.moved >= u.blocks);
		};
	}

	private void next() {
		step++;
		ticks = 0;
		if (step == plan.steps.size()) {
			finish(End.DONE);
			return;
		}
		Step current = plan.steps.get(step);
		// equal mass: nobody is lighter or heavier, so the encounter ends before that step
		if ((current.role == Role.LIGHTER || current.role == Role.HEAVIER) && self.mass == other.mass) {
			finish(End.TIE);
		} else if (current.until instanceof Until.Time time) {
			timeTicks = time.ticks.sample(random);
		}
	}

	private boolean acts(Animal animal) {
		Animal lighter = self.mass < other.mass ? self : other;
		return switch (plan.steps.get(step).role) {
			case BOTH -> true;
			case SELF -> animal == self;
			case OTHER -> animal == other;
			case LIGHTER -> animal == lighter;
			case HEAVIER -> animal != lighter;
		};
	}

	private End finish(End reason) {
		end = reason;
		engaged.remove(self.id, this);
		engaged.remove(other.id, this);
		return reason;
	}
}
