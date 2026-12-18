package brutalvanilla.objects;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** The condition of a fallen tree (084). */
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
}
