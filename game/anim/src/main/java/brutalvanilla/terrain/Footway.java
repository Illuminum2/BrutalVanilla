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
 * @param deepest  its deepest single step down
 * @param stop     what stops it, null where it gets there: {@link Stuff#SOLID} a step too high, {@link Stuff#OPEN} a drop
 *                 too deep
 */
public record Footway(double far, int y, int climbs, int drops, int deepest, @Nullable Stuff stop) {
	/** No place to stand in reach of a step. */
	public static final int NOWHERE = Integer.MIN_VALUE;

	/** How an animal goes: blocks it steps or hops up, lets itself down, and is tall. */
	public record Gait(int up, int down, int tall) {}

	public boolean arrives() {
		return stop == null;
	}

	/** Follows the ground from a point its feet stand at to a column. */
	public static Footway follow(Terrain terrain, double fromX, double fromY, double fromZ, double toX, double toZ, Gait gait) {
		double wayX = toX - fromX, wayZ = toZ - fromZ, far = Math.hypot(wayX, wayZ);
		int x = Sight.floor(fromX), z = Sight.floor(fromZ), y = Sight.floor(fromY + 0.01);
		int climbs = 0, drops = 0, deepest = 0;
		int steps = Math.max(1, (int) Math.ceil(far * 2));
		for (int i = 1; i <= steps; i++) {
			double part = (double) i / steps;
			int nextX = Sight.floor(fromX + part * wayX), nextZ = Sight.floor(fromZ + part * wayZ);
			if (nextX == x && nextZ == z) {
				continue;
			}
			int next = standing(terrain, nextX, y, nextZ, gait);
			if (next == NOWHERE) {
				return new Footway(far * (i - 1) / steps, y, climbs, drops, deepest, stops(terrain, nextX, y, nextZ, gait));
			}
			climbs += Math.max(0, next - y);
			drops += Math.max(0, y - next);
			deepest = Math.max(deepest, y - next);
			x = nextX;
			y = next;
			z = nextZ;
		}
		return new Footway(far, y, climbs, drops, deepest, null);
	}

	/** The height its feet stand at in a column, coming from {@code y} beside it: the highest it gets to, or {@link #NOWHERE}. */
	public static int standing(Terrain terrain, int x, int y, int z, Gait gait) {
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
			} else if (at < y + gait.tall) {
				return NOWHERE;
			} else {
				free = 0;
			}
		}
		return NOWHERE;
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
