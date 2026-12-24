package brutalvanilla.flight;

import java.util.Random;

/**
 * Where a soaring bird goes: it rises in one patch of warm air for some rounds and glides straight over to the next, so
 * its circles change in place, width and height. Only goals change, and seldom; the {@link Pilot} makes the way of them.
 * Blocks and seconds; places are offsets from the middle of its area.
 */
public final class Roaming {
	/** A patch's distance from the middle, its circle and how far its top lies off the height, as shares of the area's. */
	private static final double[] AWAY = {0.3, 1.4}, WIDE = {0.8, 1.4}, TOP = {-0.1, 0.35};
	/** How far it sinks below a patch's top before it beats its wings to stay up, as a share of the area's radius. */
	private static final double DEEP = 0.45;
	/** Seconds in one patch. */
	private static final double[] STAYS = {20, 45};
	/** The air rises to so many times the circle's radius. */
	private static final double EDGE = 1.3;

	/** A patch swells and shrinks, and its top sinks and rises: by such shares, once in so many seconds. */
	private static final double SWELLS = 0.18, HEAVES = 0.15;
	private static final double[] BREATHES = {25, 45};

	private final Random random;
	private final double area;

	private double x;
	private double z;
	private double radius;
	private double top;
	private double left;
	private double breath;
	private double breathing;

	/** @param area radius of a circle of common width */
	public Roaming(Random random, double area) {
		this.random = random;
		this.area = area;
		next();
	}

	/**
	 * @param dx blocks east from the bird to the middle of its area, {@code dz} south
	 * @return whether it has just turned to another patch
	 */
	public boolean step(double dx, double dz, double dt) {
		if (inside(dx, dz)) {
			left -= dt;
		}
		breath += breathing * dt;
		if (left > 0) {
			return false;
		}
		next();
		return true;
	}

	/** Whether the bird is in the patch, rather than on its way there. */
	public boolean inside(double dx, double dz) {
		return Math.hypot(dx + x, dz + z) < EDGE * radius();
	}

	private void next() {
		double angle = random.nextDouble() * 2 * Math.PI;
		double away = area * within(AWAY);
		x = away * Math.cos(angle);
		z = away * Math.sin(angle);
		radius = area * within(WIDE);
		top = area * within(TOP);
		left = within(STAYS);
		breathing = 2 * Math.PI / within(BREATHES);
		breath = 0;
	}

	private double within(double[] range) {
		return range[0] + random.nextDouble() * (range[1] - range[0]);
	}

	public double x() {
		return x;
	}

	public double z() {
		return z;
	}

	public double radius() {
		return radius * (1 + SWELLS * Math.sin(breath));
	}

	/** Blocks its highest and lowest lie over the area's height. */
	public double top() {
		return top - HEAVES * area * Math.sin(breath);
	}

	public double bottom() {
		return top() - DEEP * area;
	}
}
