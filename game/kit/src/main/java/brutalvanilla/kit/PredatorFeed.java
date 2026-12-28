package brutalvanilla.kit;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.jspecify.annotations.Nullable;

/**
 * Which feed a meat eater may start at the carcasses it senses (#450): carrion through a {@code feed} behaviour whose
 * source is {@code carrion}, or its own kill through {@code eat_kill}. It never looks at the world: the caller says what
 * it senses, how far off, in which zone, and whose kill it is.
 *
 * <p>The two are kept apart. A carcass counts as carrion only once its hunter has left it ({@code style/sources.toml}),
 * and only a plan with a carrion feed eats it: a plan that takes live prey and has no such feed (the wolf) eats only
 * its own kills, and {@code carrion} in a diet without a feed behaviour naming it (the bear) is not a feed either. An own
 * kill starts {@code eat_kill} ({@code has_food}) whatever the hunger, as the hunt that made it already was hungry.
 *
 * <p>Not here: getting a kill (hunting, pursuit, the strike), whether the {@code food} signal brings it to a kill its
 * hunter still holds ({@link FoodSignal}), giving way to a heavier eater, carrying, coming back to a kill
 * ({@code returns}), and a carcass being eaten up. Which entities count as a carcass and whose kill it is are inputs the
 * integration must supply.
 */
public final class PredatorFeed {
	/** Blocks within which it stands at the food: a feed with no distance of its own eats only here. */
	public static final double AT_FOOD = 1.5;

	/**
	 * A {@code feed} behaviour on {@code carrion}: its name, its {@code hunger_above}, its {@code carcass_within} (null
	 * when it has none, so only a carcass where it stands counts: the feed template's range of 0) and the zones it eats
	 * carrion in (the source's zones as its {@code [[diet]]} narrows them).
	 */
	public record CarrionFeed(String behaviour, double hungerAbove, @Nullable Double carcassWithin, Set<String> zones) {
		public CarrionFeed {
			if (zones.isEmpty()) {
				throw new IllegalArgumentException(behaviour + ": carrion diet where leaves no zone to eat it in");
			}
			if (carcassWithin != null && !(carcassWithin >= 0)) {
				throw new IllegalArgumentException(behaviour + ".starts.carcass_within: expected blocks >= 0, got "
						+ carcassWithin);
			}
			zones = Set.copyOf(zones);
		}

		double reach() {
			return carcassWithin == null ? AT_FOOD : carcassWithin;
		}
	}

	/**
	 * A carcass it senses: how far off in blocks, the zone it lies in, whether it is this animal's own kill, and whether
	 * the hunter that killed it is still at it. {@code called}: the {@code food} signal brings it there, so neither that
	 * hunter nor the feed's own {@code carcass_within} keeps it away.
	 */
	public record Carcass(double distance, String zone, boolean own, boolean hunterAtIt, boolean called) {
		public Carcass(double distance, String zone, boolean own, boolean hunterAtIt) {
			this(distance, zone, own, hunterAtIt, false);
		}
	}

	public enum Kind { CARRION, OWN_KILL }

	/** The feed to start, null for none, with its behaviour and target; {@code reason} for the review either way. */
	public record Decision(@Nullable Kind kind, @Nullable String behaviour, @Nullable Carcass target, String reason) {
		static Decision none(String reason) {
			return new Decision(null, null, null, reason);
		}
	}

	private final @Nullable CarrionFeed carrion;
	private final @Nullable String eatKill;

	/** {@code carrion}: its carrion feed, null with none; {@code eatKill}: its eat_kill behaviour's name, null with none. */
	public PredatorFeed(@Nullable CarrionFeed carrion, @Nullable String eatKill) {
		this.carrion = carrion;
		this.eatKill = eatKill;
	}

	/** {@link #decide(double, List, double)} for one that eats within {@link #AT_FOOD}. */
	public Decision decide(double hunger, List<Carcass> sensed) {
		return decide(hunger, sensed, AT_FOOD);
	}

	/**
	 * The feed to start now at {@code hunger} (0 to 1) among the carcasses it senses. An own kill within {@code atFood}
	 * blocks comes first.
	 */
	public Decision decide(double hunger, List<Carcass> sensed, double atFood) {
		if (sensed.isEmpty()) {
			return Decision.none("no carcass sensed");
		}
		var nearest = Comparator.comparingDouble(Carcass::distance);
		var kill = sensed.stream().filter(c -> c.own() && c.distance() <= atFood).min(nearest);
		if (kill.isPresent() && eatKill != null) {
			return new Decision(Kind.OWN_KILL, eatKill, kill.get(), "at its own kill");
		}
		if (carrion == null) {
			return Decision.none(eatKill == null ? "no carrion feed and no eat_kill in its plan"
					: "no carrion feed in its plan: it eats only its own kills");
		}
		if (!(hunger > carrion.hungerAbove())) {
			return Decision.none("not hungry enough for carrion");
		}
		var others = sensed.stream().filter(c -> !c.own()).toList();
		var left = others.stream().filter(c -> !c.hunterAtIt() || c.called()).toList();
		if (left.isEmpty()) {
			return Decision.none(others.isEmpty() ? "no carrion sensed" : "its hunter is still at the kill");
		}
		var inZone = left.stream().filter(c -> carrion.zones().contains(c.zone())).toList();
		if (inZone.isEmpty()) {
			return Decision.none("eats carrion only in " + String.join(", ", new TreeSet<>(carrion.zones()))
					+ ", not in " + String.join(", ", new TreeSet<>(left.stream().map(Carcass::zone).toList())));
		}
		var target = inZone.stream().filter(c -> c.called() || c.distance() <= carrion.reach()).min(nearest);
		if (target.isEmpty()) {
			return Decision.none("no carrion within " + carrion.reach() + " blocks");
		}
		return new Decision(Kind.CARRION, carrion.behaviour(), target.get(),
				target.get().called() ? "hungry, drawn to another's kill" : "hungry, carrion in reach");
	}

	/**
	 * Hunger after {@code held} ticks of a bout of {@code hold} ticks that began at {@code start}: it falls evenly to 0
	 * at the end of the hold, where the routine's feed sets it to 0 today, so a bout cut short keeps the rest.
	 * shortcut: the rate is provisional, as the plans give a hold but no amount eaten.
	 */
	public static double hungerWhileEating(double start, int held, int hold) {
		if (hold <= 0) {
			throw new IllegalArgumentException("hold: expected ticks > 0, got " + hold);
		}
		double left = Math.max(0, hold - held) / (double) hold;
		return start * left;
	}
}
