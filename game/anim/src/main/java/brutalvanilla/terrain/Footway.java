package brutalvanilla.terrain;

import brutalvanilla.terrain.Terrain.Stuff;
import org.jspecify.annotations.Nullable;

/**
 * A straight walk over the ground as it lies, followed block by block from where the animal stands: also under trees and
 * overhangs, where a column's height says nothing. For whoever has to know what a run, a leap or a flight would lead
 * over, without a search for a path.
 *
 * @param far      blocks it goes, up to the goal or to what stops it
 * @param y        the height of its feet there
 * @param climbs   blocks it goes up on the way, all together
 * @param drops    the same down
 * @param highest  its highest single step up
 * @param deepest  its deepest single step down
 * @param stop     what stops it, null where it gets there: {@link Stuff#SOLID} a step too high, {@link Stuff#OPEN} a drop
 *                 too deep
 */
public record Footway(double far, int y, int climbs, int drops, int highest, int deepest,
		@Nullable Stuff stop) {
	/** No place to stand in reach of a step. */
	public static final int NOWHERE = Integer.MIN_VALUE;

	/** Blocks a body that only touches something stays clear of it. */
	private static final double EDGE = 1.0E-4;

	/** Blocks before what stops it at which its way ends. */
	private static final double SHORT = 0.25;

	/** How an animal goes: blocks it steps or hops up, lets itself down, and is tall. */
	public record Gait(int up, int down, int tall) {}

	/** Where an animal's feet are. */
	public record Feet(double x, double y, double z) {}

	public boolean arrives() {
		return stop == null;
	}

	/** Follows the ground from a point its feet stand at to a column. */
	public static Footway follow(Terrain terrain, double fromX, double fromY, double fromZ, double toX, double toZ, Gait gait) {
		double wayX = toX - fromX, wayZ = toZ - fromZ, far = Math.hypot(wayX, wayZ);
		int x = Sight.floor(fromX), z = Sight.floor(fromZ), y = Sight.floor(fromY + 0.01);
		int toBlockX = Sight.floor(toX), toBlockZ = Sight.floor(toZ);
		int climbs = 0, drops = 0, highest = 0, deepest = 0;
		while (x != toBlockX || z != toBlockZ) {
			// Into the next column, over a corner into the one diagonally across.
			double partX = leaves(x, toBlockX, fromX, wayX), partZ = leaves(z, toBlockZ, fromZ, wayZ);
			double part = Math.min(partX, partZ);
			int nextX = partX - part < EDGE ? x + (toBlockX > x ? 1 : -1) : x;
			int nextZ = partZ - part < EDGE ? z + (toBlockZ > z ? 1 : -1) : z;
			int next = standing(terrain, nextX, y, nextZ, gait);
			if (next == NOWHERE || next > y && !rises(terrain, x, y, z, next - y, gait.tall)) {
				return new Footway(Math.max(0, far * part - SHORT), y, climbs, drops, highest, deepest,
						stops(terrain, nextX, y, nextZ, gait));
			}
			climbs += Math.max(0, next - y);
			drops += Math.max(0, y - next);
			highest = Math.max(highest, next - y);
			deepest = Math.max(deepest, y - next);
			x = nextX;
			y = next;
			z = nextZ;
		}
		return new Footway(far, y, climbs, drops, highest, deepest, null);
	}

	/** The part of a way after which it leaves a block along one axis, infinite in its last. */
	private static double leaves(int block, int last, double from, double way) {
		return block == last ? Double.POSITIVE_INFINITY : ((last > block ? block + 1 : block) - from) / way;
	}

	/**
	 * How far to the side of its middle the lines lie on which a body goes this way, from one side to the other and a block
	 * apart at most. The body's box does not turn with it: on a diagonal it is wider than its width.
	 */
	public static double[] lines(double width, double wayX, double wayZ) {
		double reach = width / 2 * (Math.abs(wayX) + Math.abs(wayZ)) / Math.hypot(wayX, wayZ) - EDGE;
		int gaps = (int) Math.ceil(2 * reach);
		double[] lines = new double[gaps + 1];
		for (int i = 0; i <= gaps; i++) {
			lines[i] = reach * (2.0 * i / gaps - 1);
		}
		return lines;
	}

	/** Whether a body this wide runs against nothing on a way its middle can go. Its sides may hang over an edge. */
	public static boolean wideEnough(Terrain terrain, Feet from, double toX, double toZ, double width, Gait gait) {
		double far = Math.hypot(toX - from.x, toZ - from.z);
		if (far < EDGE) {
			return true;
		}
		double wayX = (toX - from.x) / far, wayZ = (toZ - from.z) / far, on = Math.min(width, far);
		for (double aside : lines(width, wayX, wayZ)) {
			// From its middle, as its side may touch a trunk that it runs away from.
			double atX = from.x + on * wayX - aside * wayZ, atZ = from.z + on * wayZ + aside * wayX;
			Footway way = follow(terrain, from.x, from.y, from.z, atX, atZ, gait);
			if (way.arrives()) {
				way = follow(terrain, atX, way.y, atZ, toX - aside * wayZ, toZ + aside * wayX, gait);
			}
			if (!way.arrives() && way.stop != Stuff.WATER && way.stop != Stuff.OPEN) {
				return false;
			}
		}
		return true;
	}

	/** Whether there is room over its head to go up so many blocks where it stands. */
	private static boolean rises(Terrain terrain, int x, int y, int z, int up, int tall) {
		for (int at = y + tall; at < y + tall + up; at++) {
			if (terrain.at(x, at, z) != Stuff.OPEN) {
				return false;
			}
		}
		return true;
	}

	/** The height its feet stand at in a column, coming from {@code y} beside it: the highest it gets to, or {@link #NOWHERE}. */
	public static int standing(Terrain terrain, int x, int y, int z, Gait gait) {
		return standing(terrain, x, y, z, gait, false);
	}

	/** @param swims whether the top of water carries it as well, with its feet in that */
	private static int standing(Terrain terrain, int x, int y, int z, Gait gait, boolean swims) {
		return !swims && gait.up <= gait.tall && level(terrain, x, y, z, gait.tall) ? y : highest(terrain, x, y, z, gait, swims);
	}

	/** The full look, from the highest step it takes down to the deepest. */
	static int highest(Terrain terrain, int x, int y, int z, Gait gait, boolean swims) {
		int free = 0;
		for (int at = y + gait.up + gait.tall - 1; at >= y - gait.down - 1; at--) {
			Stuff stuff = terrain.at(x, at, z);
			if (stuff == Stuff.OPEN) {
				free++;
			} else if (stuff == Stuff.SOLID) {
				// On its way down it passes at the height it comes from.
				if (free >= Math.max(gait.tall, y + gait.tall - at - 1) && at < y + gait.up) {
					return at >= y && terrain.fence(x, at, z) ? NOWHERE : at + 1;
				}
				if (at < y) {
					return NOWHERE;
				}
				free = 0;
			} else if (swims && stuff == Stuff.WATER && at <= y + gait.up && at >= y - gait.down
					&& free >= Math.max(gait.tall, y + gait.tall - at) - 1) {
				return at;
			} else if (at < y + gait.tall) {
				return NOWHERE;
			} else {
				free = 0;
			}
		}
		return NOWHERE;
	}

	/**
	 * Whether the ground goes on at this height with room above it, as it mostly does: a look at few blocks. There is no
	 * step up then that it takes, as that would lie in this room.
	 */
	private static boolean level(Terrain terrain, int x, int y, int z, int tall) {
		if (terrain.at(x, y - 1, z) != Stuff.SOLID) {
			return false;
		}
		for (int at = y; at < y + tall; at++) {
			if (terrain.at(x, at, z) != Stuff.OPEN) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Whether what goes in this way gets from where it is to a place only by a way round of {@code far} columns or more, or
	 * by none. It goes back from the place over ground and water from column to column, and gives up after {@code most} of
	 * them, as on open ground. One further off than {@code far} is not cut off where that leads on towards it, as along a
	 * ledge.
	 */
	public static boolean cutOff(Terrain terrain, Feet place, Feet from, Gait gait, int far, int most) {
		// What it steps up on its way there is a step down on the way back.
		Gait back = new Gait(gait.down, gait.up, gait.tall);
		int fromX = Sight.floor(from.x), fromZ = Sight.floor(from.z);
		int[][] found = new int[most][];
		found[0] = new int[] {Sight.floor(place.x), Sight.floor(place.y + 0.01), Sight.floor(place.z), 0};
		int straight = Math.abs(found[0][0] - fromX) + Math.abs(found[0][2] - fromZ);
		int count = 1;
		for (int i = 0; i < count; i++) {
			int[] at = found[i];
			int rest = Math.abs(at[0] - fromX) + Math.abs(at[2] - fromZ);
			if (rest == 0 && Math.abs(at[1] - from.y) < 2) {
				return false;
			}
			if (at[3] >= far) {
				if (straight > far && straight - rest >= far / 2) {
					return false;
				}
				continue;
			}
			for (int side = 0; side < 4; side++) {
				int nextX = at[0] + (side == 0 ? 1 : side == 1 ? -1 : 0);
				int nextZ = at[2] + (side == 2 ? 1 : side == 3 ? -1 : 0);
				int nextY = standing(terrain, nextX, at[1], nextZ, back, true);
				if (nextY == NOWHERE || known(found, count, nextX, nextY, nextZ)) {
					continue;
				}
				if (count == most) {
					return false;
				}
				found[count++] = new int[] {nextX, nextY, nextZ, at[3] + 1};
			}
		}
		return true;
	}

	private static boolean known(int[][] found, int count, int x, int y, int z) {
		for (int i = count - 1; i >= 0; i--) {
			if (found[i][0] == x && found[i][2] == z && found[i][1] == y) {
				return true;
			}
		}
		return false;
	}

	private static Stuff stops(Terrain terrain, int x, int y, int z, Gait gait) {
		for (int at = y + gait.tall - 1; at >= y - gait.down - 1; at--) {
			Stuff stuff = terrain.at(x, at, z);
			if (stuff != Stuff.OPEN) {
				return stuff;
			}
		}
		return Stuff.OPEN;
	}
}
