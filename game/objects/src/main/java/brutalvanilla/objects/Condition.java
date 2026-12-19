package brutalvanilla.objects;

import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** The condition of a fallen tree (084), a stump or a broken trunk. */
public enum Condition {
	FRESH, WEATHERED, DECAYED;

	/** The name in JSON, such as {@code weathered}. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The condition named {@code id}, or null. */
	public static @Nullable Condition byId(String id) {
		for (Condition value : values()) {
			if (value.id().equals(id)) {
				return value;
			}
		}
		return null;
	}

	/** The condition {@code draw} in [0, 1) falls on, conditions in order with their {@code weights}. */
	static Condition draw(Map<Condition, Double> weights, double draw) {
		double total = 0;
		for (Condition condition : values()) {
			total += weights.getOrDefault(condition, 0.0);
		}
		double position = draw * total;
		Condition last = null;
		for (Condition condition : values()) {
			double weight = weights.getOrDefault(condition, 0.0);
			if (weight <= 0) {
				continue;
			}
			last = condition;
			position -= weight;
			if (position < 0) {
				return condition;
			}
		}
		return last;
	}
}
