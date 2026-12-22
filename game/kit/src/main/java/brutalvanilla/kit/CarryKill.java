package brutalvanilla.kit;

import brutalvanilla.kit.FlightDriver.Gait;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * A hunter's {@code carry} (#450): it takes its kill to a place of its plan's {@code to} before it eats it, such as a cat
 * to cover. It decides only; {@link CarryDriver} walks the animal there with the kill.
 *
 * <p>Its {@code starts} are all of {@code has_food}, {@code not at_place} its {@code to}, and, in a plan that carries
 * only when disturbed (the lion), {@code threat_within}. {@code tools/carry_plan.py} refuses any other.
 *
 * @param name         the behaviour's name in its plan
 * @param to           the place it carries to, with that place's zone
 * @param gait         the gait it carries in, with its speed in blocks per second
 * @param threatWithin blocks within which a threat must be for it to carry; null when it always carries
 */
public record CarryKill(String name, GroundRestPlace to, Gait gait, @Nullable Double threatWithin) {
	public CarryKill {
		if (to.place() == null) {
			throw new IllegalArgumentException(name + ".to: expected a place");
		}
		if (gait.speed() <= 0 || threatWithin != null && !(threatWithin > 0)) {
			throw new IllegalArgumentException(name + ": expected a positive speed and distance");
		}
	}

	/**
	 * Null when it carries its kill from here, else why not, for the decision log.
	 *
	 * @param here   the place at its feet, null with none
	 * @param threat blocks to the nearest threat in sight, infinite with none
	 */
	public @Nullable String refuses(GroundRestPlace.@Nullable Observation here, double threat) {
		if (to.passes(here)) {
			return "at its " + to.place() + " already";
		}
		if (threatWithin != null && threat > threatWithin) {
			return String.format(Locale.ROOT, "no threat within %s, eats where it killed", threatWithin);
		}
		return null;
	}
}
