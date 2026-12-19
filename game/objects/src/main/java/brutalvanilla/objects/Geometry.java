package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** An object's blocks while a generator builds them: one block per position, each with its branch and surface. */
final class Geometry {
	private final List<Block> blocks = new ArrayList<>();
	private final List<@Nullable String> branches = new ArrayList<>();
	private final List<@Nullable String> surfaces = new ArrayList<>();
	private final PositionSet positions = new PositionSet();

	/**
	 * Adds a block unless the position is taken.
	 *
	 * @param branch the tree branch it belongs to, or null
	 * @param surface the material role its exposed faces offer growths, or null if it hosts none
	 * @return its index, or -1 if the position was taken
	 */
	int add(int x, int y, int z, String role, Orientation orientation, @Nullable String branch,
			@Nullable String surface) {
		if (!positions.add(key(x, y, z))) {
			return -1;
		}
		blocks.add(new Block(x, y, z, role, orientation));
		branches.add(branch);
		surfaces.add(surface);
		return blocks.size() - 1;
	}

	boolean occupied(int x, int y, int z) {
		return positions.contains(key(x, y, z));
	}

	int size() {
		return blocks.size();
	}

	Block block(int index) {
		return blocks.get(index);
	}

	/** The branch a block was added for, or null. */
	@Nullable String branch(int index) {
		return branches.get(index);
	}

	List<Block> blocks() {
		return List.copyOf(blocks);
	}

	/**
	 * Every exposed face of a block with a surface, block by block in face order. The ground below the object is not
	 * exposed: down faces at y = 0 are left out.
	 */
	List<Attachment> attachments() {
		List<Attachment> attachments = new ArrayList<>();
		for (int i = 0; i < blocks.size(); i++) {
			String surface = surfaces.get(i);
			if (surface == null) {
				continue;
			}
			Block block = blocks.get(i);
			for (Face face : Face.values()) {
				boolean ground = face == Face.DOWN && block.y() == 0;
				if (!ground && !occupied(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz)) {
					attachments.add(new Attachment(block.x(), block.y(), block.z(), face, surface, branches.get(i)));
				}
			}
		}
		return List.copyOf(attachments);
	}

	/** Height (top block above the origin plus one) and width (the larger horizontal extent), in blocks. */
	Map<String, Integer> measures() {
		Map<String, Integer> measures = new LinkedHashMap<>();
		if (blocks.isEmpty()) {
			measures.put("height", 0);
			measures.put("width", 0);
			return measures;
		}
		int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		for (Block block : blocks) {
			minX = Math.min(minX, block.x());
			maxX = Math.max(maxX, block.x());
			minZ = Math.min(minZ, block.z());
			maxZ = Math.max(maxZ, block.z());
			maxY = Math.max(maxY, block.y());
		}
		measures.put("height", maxY + 1);
		measures.put("width", Math.max(maxX - minX, maxZ - minZ) + 1);
		return measures;
	}

	static Map<String, Integer> frozen(Map<String, Integer> measures) {
		return Collections.unmodifiableMap(new LinkedHashMap<>(measures));
	}

	/** A position packed into one long, 21 bits per axis. */
	static long key(int x, int y, int z) {
		return ((long) (x & 0x1FFFFF) << 42) | ((long) (y & 0x1FFFFF) << 21) | (z & 0x1FFFFF);
	}
}
