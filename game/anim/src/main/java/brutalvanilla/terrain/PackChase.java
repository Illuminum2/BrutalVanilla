package brutalvanilla.terrain;

import brutalvanilla.terrain.Footway.Gait;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Where each of a pack runs as it chases one prey. The one nearest to it drives it, straight from behind; the others fan
 * out to both sides and ahead, so that the prey cannot turn without coming nearer to one of them, which then is the
 * nearest and goes in. As a runner no faster than its prey gains only by cutting its corners, that is what a pack is for.
 * On a slope the highest of those stays above the prey, so that it cannot get away uphill.
 *
 * <p>All of them reckon the same from what they see, so nothing is told between them. One place reads the ground along two
 * straight ways at most.
 */
public final class PackChase {
	/** How far aside the outermost runs, as a share of its way to the prey and in blocks at most: it closes in as it gains. */
	private static final double ASIDE = 0.8, WIDEST = 8;
	/** How far ahead of running prey, as a share of its way to it. */
	private static final double AHEAD = 0.5;
	/** The slope from which on one stays above the prey, how far, and how near in line with it it turns down on it. */
	private static final double STEEP = 0.4, ABOVE = 5, IN_LINE = 3;
	/** Blocks from the prey within which none looks for a higher place any more. */
	private static final double CLOSE = 3;

	/** A place on the ground, its {@code y} the height of the feet there. */
	public record Point(double x, double y, double z) {
		private double to(Point other) {
			return Math.hypot(x - other.x, z - other.z);
		}
	}

	/** The prey, and the unit vector of the way it runs, 0 for one that stands. */
	public record Prey(Point at, double wayX, double wayZ) {}

	private PackChase() {
	}

	/**
	 * Where one of a pack runs.
	 *
	 * @param pack  where all of them are, in the same order for each that asks
	 * @param own   which of them asks
	 * @param apart blocks between two of them at the least, where they are at the prey
	 */
	public static Point place(Terrain terrain, Gait gait, List<Point> pack, int own, Prey prey, double apart) {
		Point me = pack.get(own), at = prey.at;
		int driver = 0;
		double middleX = 0, middleZ = 0;
		for (int i = 0; i < pack.size(); i++) {
			driver = pack.get(i).to(at) < pack.get(driver).to(at) ? i : driver;
			middleX += pack.get(i).x / pack.size();
			middleZ += pack.get(i).z / pack.size();
		}
		boolean runs = prey.wayX != 0 || prey.wayZ != 0;
		double far = Math.max(0.01, Math.hypot(at.x - middleX, at.z - middleZ));
		double wayX = runs ? prey.wayX : (at.x - middleX) / far, wayZ = runs ? prey.wayZ : (at.z - middleZ) / far;
		double off = me.to(at);
		if (own == driver) {
			return at;
		}
		if (off > CLOSE && isHighest(pack, own, driver)) {
			Point above = above(terrain, me, at);
			if (above != null) {
				return above;
			}
		}
		double share = share(pack, own, driver, at, wayX, wayZ);
		double aside = Math.signum(share) * Math.max(apart, Math.abs(share) * Math.min(WIDEST, ASIDE * off));
		double ahead = runs ? AHEAD * off : 0;
		for (double part = 1; part >= 0.5; part /= 2) {
			double x = at.x + part * (ahead * wayX + aside * wayZ), z = at.z + part * (ahead * wayZ - aside * wayX);
			Footway way = Footway.follow(terrain, me.x, me.y, me.z, x, z, gait);
			if (way.arrives()) {
				return new Point(x, way.y(), z);
			}
		}
		// Something stands in its way: past it on its own side.
		return new Point(at.x + aside / 2 * wayZ, at.y, at.z - aside / 2 * wayX);
	}

	/**
	 * Its share of the fan, from -1 for the outermost on one side to 1 on the other: those that do not drive take both
	 * sides by halves, each the side it is nearer to.
	 */
	private static double share(List<Point> pack, int own, int driver, Point at, double wayX, double wayZ) {
		List<Integer> fan = new ArrayList<>();
		for (int i = 0; i < pack.size(); i++) {
			if (i != driver) {
				fan.add(i);
			}
		}
		fan.sort(Comparator.comparingDouble(i -> side(pack.get(i), at, wayX, wayZ)));
		int order = fan.indexOf(own), size = fan.size(), half = size / 2;
		if (size % 2 == 1 && order == half) {
			// The odd one goes on the side it is on.
			return (side(pack.get(own), at, wayX, wayZ) < 0 ? -1.0 : 1.0) / (half + 1);
		}
		return order < half ? (double) (order - half) / half : (double) (order - (size - half) + 1) / half;
	}

	/** Blocks beside the prey's way, below 0 on its one side. */
	private static double side(Point of, Point at, double wayX, double wayZ) {
		return (of.x - at.x) * wayZ - (of.z - at.z) * wayX;
	}

	private static boolean isHighest(List<Point> pack, int own, int driver) {
		for (int i = 0; i < pack.size(); i++) {
			if (i != own && i != driver && pack.get(i).y >= pack.get(own).y) {
				return false;
			}
		}
		return true;
	}

	/** The place above the prey; null where the ground is not steep, or once it is in line above it and may come down. */
	private static @Nullable Point above(Terrain terrain, Point me, Point at) {
		int x = Sight.floor(at.x), z = Sight.floor(at.z);
		double upX = (terrain.ground(x + 2, z) - terrain.ground(x - 2, z)) / 4.0;
		double upZ = (terrain.ground(x, z + 2) - terrain.ground(x, z - 2)) / 4.0;
		double steep = Math.hypot(upX, upZ);
		if (steep < STEEP) {
			return null;
		}
		upX /= steep;
		upZ /= steep;
		if (Math.abs(upX * (me.z - at.z) - upZ * (me.x - at.x)) < IN_LINE) {
			return null;
		}
		double toX = at.x + ABOVE * upX, toZ = at.z + ABOVE * upZ;
		return new Point(toX, terrain.ground(Sight.floor(toX), Sight.floor(toZ)), toZ);
	}
}
