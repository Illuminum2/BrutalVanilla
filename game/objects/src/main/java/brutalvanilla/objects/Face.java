package brutalvanilla.objects;

import java.util.Locale;

/** A block face by its outward direction, named as in Minecraft: north is -z, east is +x. */
public enum Face {
	DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), WEST(-1, 0, 0), EAST(1, 0, 0);

	/** The four sideways faces. */
	public static final Face[] HORIZONTAL = {NORTH, SOUTH, WEST, EAST};

	public final int dx;
	public final int dy;
	public final int dz;

	Face(int dx, int dy, int dz) {
		this.dx = dx;
		this.dy = dy;
		this.dz = dz;
	}

	/** The name in JSON, such as {@code north}. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
