package brutalvanilla.objects;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * What a request builds from a definition: the definition's own shape, a species' fallen tree (084), its stump
 * or its broken, still standing trunk. */
public enum Form {
	STANDING, FALLEN, STUMP, BROKEN;

	/** The name in JSON, such as {@code fallen}. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The form named {@code id}, or null. */
	public static @Nullable Form byId(String id) {
		for (Form value : values()) {
			if (value.id().equals(id)) {
				return value;
			}
		}
		return null;
	}
}
