package brutalvanilla.objects;

import java.util.Locale;

/** A block's axis: logs along x, y or z, {@code none} for blocks without one (needles, stone). */
public enum Orientation {
	X, Y, Z, NONE;

	/** The name in JSON: {@code x}, {@code y}, {@code z} or {@code none}. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
