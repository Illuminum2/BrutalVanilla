package brutalvanilla.terrain;

/** What stands between two points. */
public final class Sight {
	private Sight() {
	}

	/** Whether nothing solid lies on the straight line between two points, the blocks at its ends left out. */
	public static boolean clear(Terrain terrain, double fromX, double fromY, double fromZ, double toX, double toY,
			double toZ) {
		int x = floor(fromX), y = floor(fromY), z = floor(fromZ);
		int endX = floor(toX), endY = floor(toY), endZ = floor(toZ);
		double wayX = toX - fromX, wayY = toY - fromY, wayZ = toZ - fromZ;
		int stepX = wayX < 0 ? -1 : 1, stepY = wayY < 0 ? -1 : 1, stepZ = wayZ < 0 ? -1 : 1;
		// The share of the line to the next block's side on each axis, and from one side to the next.
		double eachX = Math.abs(1 / wayX), eachY = Math.abs(1 / wayY), eachZ = Math.abs(1 / wayZ);
		double nextX = first(fromX, x, wayX, eachX), nextY = first(fromY, y, wayY, eachY),
				nextZ = first(fromZ, z, wayZ, eachZ);
		for (int left = Math.abs(endX - x) + Math.abs(endY - y) + Math.abs(endZ - z); left > 1; left--) {
			if (nextX <= nextY && nextX <= nextZ) {
				x += stepX;
				nextX += eachX;
			} else if (nextY <= nextZ) {
				y += stepY;
				nextY += eachY;
			} else {
				z += stepZ;
				nextZ += eachZ;
			}
			if (terrain.solid(x, y, z)) {
				return false;
			}
		}
		return true;
	}

	private static double first(double from, int block, double way, double each) {
		return way == 0 ? Double.POSITIVE_INFINITY : (way > 0 ? block + 1 - from : from - block) * each;
	}

	static int floor(double value) {
		return (int) Math.floor(value);
	}
}
