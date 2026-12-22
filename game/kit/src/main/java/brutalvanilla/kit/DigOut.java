package brutalvanilla.kit;

import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.HuntRoutine.Selector;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Digging prey out of its burrow, the plan's {@code dig_out} template (#450): the badger takes young rabbits from their
 * nest, the sand cat rodents from theirs. Compiled once per species by {@code tools/dig_plan.py}. It never looks at the
 * world: the caller senses the prey and reports the dig's progress; {@link DigOutDriver} does both for an animal in the
 * world.
 *
 * <p>Prey in a burrow is an animal its {@code dig} diet allows that stands at a burrow, in the zone its site reports
 * there ({@code burrow}, as a lab mark does, #533). It walks to it, digs for its {@code dig} action's hold, then finishes
 * it with its {@code finish} clip, whose {@code hit} mark lands the game's own melee hit. Not here: prey in the open (a
 * {@code dig} diet's other zones), a burrow without a visible animal at it, and changing the ground it digs in.
 *
 * @param dig     the {@code dig_out} behaviour
 * @param eatKill its {@code eat_kill}: how it eats what it dug out
 * @param noisy   its digging is heard around it (the {@code noise} signal, unless its plan {@code sends} otherwise)
 */
public record DigOut(Dig dig, Action eatKill, boolean noisy) {
	public DigOut(Dig dig, Action eatKill) {
		this(dig, eatKill, false);
	}

	/** The same with its digging heard around it. */
	public DigOut heard() {
		return new DigOut(dig, eatKill, true);
	}

	/** The zone of an animal at a burrow ({@code style/places.toml}). */
	public static final String BURROW = "burrow";

	/**
	 * A {@code dig_out} behaviour.
	 *
	 * @param within blocks within which it starts on prey in a burrow
	 * @param mob    its own species, which it takes only by a diet's {@code own_species}
	 * @param go     the gait it walks to the burrow in: its {@code walk}, as {@code dig_out} names none
	 * @param diet   its {@code [[diet]]} entries taken by {@code dig} at a burrow
	 * @param dig    its {@code dig}: the clip it digs with and the hold of the dig
	 * @param finish the clip that kills, by its {@code hit} mark
	 */
	public record Dig(String behaviour, double hungerAbove, double within, String mob, Gait go, List<Diet> diet,
			Action dig, String finish) {}

	/** A {@code [[diet]]} entry with {@code how = "dig"}, of which only its burrow is played. */
	public record Diet(double least, double most, List<Selector> never, List<Selector> prefers, boolean ownSpecies) {}

	/** The prey to dig for, null for none; {@code reason} for the review either way. */
	public record Decision(@Nullable Prey prey, String reason) {}

	public enum Phase { GO, DIG, FINISH, KILLED, GIVEN_UP }

	/**
	 * A dig under way.
	 *
	 * @param alive   whether its prey still lives
	 * @param killed  whether its own finish killed it
	 * @param refused why its diet no longer allows it ({@link #refuses}, such as one that left its burrow; once dug out
	 *                {@link #refusesDugOut}), null while it does
	 * @param blocked whether no path leads to the burrow
	 * @param atIt    whether it stands at the burrow, near enough for its finish to land
	 * @param playing whether its finish's clip still plays
	 * @param dug     ticks it has dug, of {@code hold}
	 * @param ticks   since the dig began, of {@code limit}
	 */
	public record Progress(Phase phase, boolean alive, boolean killed, @Nullable String refused, boolean blocked,
			boolean atIt, boolean playing, int dug, int hold, int ticks, int limit) {}

	/** The phase to be in now, with why it changed; null while it does not. */
	public record Next(Phase phase, @Nullable String reason) {}

	/** The prey to dig for: of what its diet allows within its reach, what it prefers, then the nearest. */
	public Decision choose(double hunger, List<Prey> sensed) {
		if (!(hunger > dig.hungerAbove())) {
			return new Decision(null, "not hungry enough to dig");
		}
		var near = sensed.stream().filter(p -> p.distance() <= dig.within())
				.sorted(Comparator.comparingDouble(Prey::distance)).toList();
		var best = near.stream().filter(p -> refuses(p) == null)
				.min(Comparator.comparing((Prey p) -> !prefers(p)).thenComparingDouble(Prey::distance));
		if (best.isPresent()) {
			return new Decision(best.get(), "hungry, " + best.get().profile().mob() + " in its burrow");
		}
		return new Decision(null, near.isEmpty() ? "no prey within " + dig.within() + " blocks"
				: "leaves the " + refuses(near.getFirst()));
	}

	/** Why its diet does not allow digging this prey out where it is, null when it does. */
	public @Nullable String refuses(Prey prey) {
		if (!BURROW.equals(prey.zone())) {
			return prey.profile().mob() + " not in a burrow";
		}
		return refusesDugOut(prey);
	}

	/**
	 * Why its diet does not allow this prey once it is dug out, null when it does: wherever the prey is then, such as
	 * knocked off its burrow by a finish that did not kill.
	 */
	public @Nullable String refusesDugOut(Prey prey) {
		String why = null;
		for (Diet diet : dig.diet()) {
			String no = refuses(diet, prey.profile());
			if (no == null) {
				return null;
			}
			why = why == null ? no : why;
		}
		return prey.profile().mob() + " " + why;
	}

	/** The food web's rule for {@code dig} ({@code tools/behaviour_check.py}): mass, {@code never} and its own kind. */
	private @Nullable String refuses(Diet diet, Profile profile) {
		if (profile.mob().equals(dig.mob()) && !diet.ownSpecies()) {
			return "of its own species";
		}
		if (profile.mass() < diet.least() || profile.mass() > diet.most()) {
			return "of " + profile.mass() + " kg, outside " + diet.least() + " to " + diet.most();
		}
		if (diet.never().stream().anyMatch(s -> s.matches(profile))) {
			return "its diet never takes";
		}
		return null;
	}

	private boolean prefers(Prey prey) {
		return dig.diet().stream().anyMatch(d -> refuses(d, prey.profile()) == null
				&& d.prefers().stream().anyMatch(s -> s.matches(prey.profile())));
	}

	/**
	 * How the dig goes on: to the burrow, dig there for its hold, then the finish, played again while the prey lives,
	 * after it wherever it is once dug out. A finish under way plays out, unless its prey is dead or gone.
	 */
	public Next next(Progress now) {
		if (now.killed()) {
			return new Next(Phase.KILLED, "killed its prey");
		}
		if (!now.alive()) {
			return new Next(Phase.GIVEN_UP, "prey gone");
		}
		if (now.playing()) {
			return new Next(now.phase(), null);
		}
		String over = now.refused() != null ? now.refused()
				: now.ticks() >= now.limit() ? "dug for " + now.limit() / 20 + " s"
				: now.blocked() ? "no path to the burrow" : null;
		if (over != null) {
			return new Next(Phase.GIVEN_UP, over);
		}
		if (!now.atIt()) {
			return switch (now.phase()) {
				case GO -> new Next(Phase.GO, null);
				// Dug out, it is after the prey wherever it is now.
				case FINISH -> new Next(Phase.FINISH, null);
				default -> new Next(Phase.GO, "going to the burrow");
			};
		}
		return switch (now.phase()) {
			case GO -> new Next(Phase.DIG, "at the burrow, digging");
			case DIG -> now.dug() >= now.hold() ? new Next(Phase.FINISH, "dug it out") : new Next(Phase.DIG, null);
			default -> new Next(Phase.FINISH, null);
		};
	}

	/** The phase a dig begins in. */
	public Phase first() {
		return Phase.GO;
	}
}
