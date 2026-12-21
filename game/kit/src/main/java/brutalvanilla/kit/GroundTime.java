package brutalvanilla.kit;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * The four times of day of the {@code time_is} condition ({@code style/conditions.toml}: day, dusk, night, dawn) and
 * the gate a behaviour's {@code starts} makes of them (#447). It never looks at the world: the caller passes the day
 * time in ticks, as the dimension's clock gives it ({@code Level.getDefaultClockTime()}).
 *
 * <p>The phases follow vanilla's clock and its {@code /time set} names: dawn from 23000 (the sun comes up) to 1000
 * ({@code day}), day to 12000 (the sun goes down), dusk to 13000 ({@code night}) and night to 23000. Night here is
 * close to, but not the same as, {@code Level.isDarkOutside()}, which {@link GroundRoutine#tick} read before: that one
 * also turns with the weather and at slightly different ticks.
 *
 * <p>A gate is the set of phases in which a behaviour's time conditions hold. {@code time_is = "night"} is
 * {@code Gate.is(NIGHT)}; {@code not} takes the other three phases, so {@code not time_is = "day"} is dusk, night and
 * dawn, not night alone. {@code all} and {@code any} over time conditions are {@link Gate#and} and {@link Gate#or}.
 * Other tests in the same {@code starts} (hunger, idle) stay with the selector: only a combination whose time part
 * can be separated from them reduces to a gate.
 */
public final class GroundTime {
	public static final int DAY_TICKS = 24000;

	private GroundTime() {}

	/** A {@code time_of_day} of the vocabulary. */
	public enum Phase {
		DAWN, DAY, DUSK, NIGHT;

		/** The phase of a {@code time_is} value; anything else names the key it came from. */
		public static Phase named(String name) {
			for (Phase phase : values()) {
				if (phase.name().toLowerCase(Locale.ROOT).equals(name)) {
					return phase;
				}
			}
			throw new IllegalArgumentException("time_is: unknown time of day '" + name
					+ "', expected one of day, dusk, night, dawn");
		}
	}

	/** The phase at a day time in ticks; later days repeat it every {@value #DAY_TICKS} ticks. */
	public static Phase phase(long dayTime) {
		long tick = Math.floorMod(dayTime, DAY_TICKS);
		if (tick < 1000 || tick >= 23000) {
			return Phase.DAWN;
		}
		if (tick < 12000) {
			return Phase.DAY;
		}
		return tick < 13000 ? Phase.DUSK : Phase.NIGHT;
	}

	/** The phases in which a behaviour may start; {@link #ANY} for one with no time condition. */
	public record Gate(Set<Phase> open) {
		public static final Gate ANY = new Gate(EnumSet.allOf(Phase.class));

		public Gate {
			open = open.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(open));
		}

		/** {@code time_is = <phase>}. */
		public static Gate is(Phase phase) {
			return new Gate(EnumSet.of(phase));
		}

		/** A gate from phase names as the compiler writes them, such as {@code ["dawn", "dusk", "night"]}. */
		public static Gate of(Collection<String> names) {
			var phases = EnumSet.noneOf(Phase.class);
			names.forEach(name -> phases.add(Phase.named(name)));
			return new Gate(phases);
		}

		/** {@code not}: the other phases. */
		public Gate not() {
			return new Gate(EnumSet.complementOf(phases()));
		}

		/** {@code all}: both hold. */
		public Gate and(Gate other) {
			var phases = phases();
			phases.retainAll(other.open);
			return new Gate(phases);
		}

		/** {@code any}: either holds. */
		public Gate or(Gate other) {
			var phases = phases();
			phases.addAll(other.open);
			return new Gate(phases);
		}

		public boolean open(Phase phase) {
			return open.contains(phase);
		}

		public boolean openAt(long dayTime) {
			return open(phase(dayTime));
		}

		private EnumSet<Phase> phases() {
			return open.isEmpty() ? EnumSet.noneOf(Phase.class) : EnumSet.copyOf(open);
		}
	}
}
