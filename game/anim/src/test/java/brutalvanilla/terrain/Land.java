package brutalvanilla.terrain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.IntBinaryOperator;

/** Made-up country for a test: ground of a given height for each column, and single blocks set into it. */
public final class Land implements Terrain {
	private record Block(int x, int y, int z) {}

	private final IntBinaryOperator height;
	private final Map<Block, Stuff> blocks = new HashMap<>();
	private final Set<Block> plants = new HashSet<>(), lows = new HashSet<>();
	private int highest = Integer.MIN_VALUE;

	/** @param height the height an animal's feet stand at in a column */
	public Land(IntBinaryOperator height) {
		this.height = height;
	}

	public Land set(int x, int y, int z, Stuff stuff) {
		blocks.put(new Block(x, y, z), stuff);
		highest = Math.max(highest, y);
		return this;
	}

	/** A plant that hides what is in it. */
	public Land plant(int x, int y, int z) {
		plants.add(new Block(x, y, z));
		return this;
	}

	/** A carpet or thin snow. */
	public Land carpet(int x, int y, int z) {
		lows.add(new Block(x, y, z));
		return set(x, y, z, Stuff.SOLID);
	}

	/** A trunk of one block with a round crown on it. */
	public Land tree(int x, int z, int trunk, int crown) {
		int foot = height.applyAsInt(x, z);
		for (int y = 0; y < trunk + crown; y++) {
			set(x, foot + y, z, Stuff.SOLID);
		}
		for (int dx = -crown; dx <= crown; dx++) {
			for (int dy = -crown; dy <= crown; dy++) {
				for (int dz = -crown; dz <= crown; dz++) {
					if (dx * dx + dy * dy + dz * dz <= crown * crown) {
						set(x + dx, foot + trunk + crown + dy, z + dz, Stuff.SOLID);
					}
				}
			}
		}
		return this;
	}

	@Override
	public Stuff at(int x, int y, int z) {
		Stuff set = blocks.get(new Block(x, y, z));
		return set != null ? set : y < height.applyAsInt(x, z) ? Stuff.SOLID : Stuff.OPEN;
	}

	@Override
	public int top(int x, int z) {
		int ground = height.applyAsInt(x, z);
		for (int y = highest; y >= ground; y--) {
			if (at(x, y, z) != Stuff.OPEN) {
				return y + 1;
			}
		}
		return ground;
	}

	@Override
	public int ground(int x, int z) {
		return height.applyAsInt(x, z);
	}

	@Override
	public boolean hides(int x, int y, int z) {
		return plants.contains(new Block(x, y, z));
	}

	@Override
	public boolean low(int x, int y, int z) {
		return lows.contains(new Block(x, y, z));
	}
}
