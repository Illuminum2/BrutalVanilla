package brutalvanilla.objects;

import brutalvanilla.objects.BroadleafProportions.Cell;
import brutalvanilla.objects.BroadleafProportions.Limb;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Broadleaf trees: a trunk of logs up to a leader height, with tiers of limbs anchored to trunk heights from the
 * base. Each limb walks out from a trunk face along a fixed path that levels out as it goes and may fork once; one
 * leaf crown ({@link LeafCrown}) covers the leader's top and every living limb's end. A limb's path depends only
 * on the seed and its tier, and grows longer with age, so an older tree keeps the trunk and every surviving limb; limbs
 * below the rising clearance are shed ({@link BroadleafProportions}).
 */
final class BroadleafGenerator {
	/** Fewest face neighbours a leaf block needs: lone leaves read as noise. */
	private static final int LEAF_NEIGHBOURS = 2;

	private BroadleafGenerator() {
	}

	static GeneratedObject generate(Definition definition, BroadleafParameters p, GenerationRequest request,
			double age) {
		BroadleafProportions tree = new BroadleafProportions(p, request, age);
		Geometry geometry = new Geometry();
		String leaves = definition.role("leaves");
		if (tree.shoot()) {
			int shoot = geometry.add(0, 0, 0, leaves, Orientation.NONE, TreeGenerator.TRUNK, null);
			return result(request, geometry, List.of(new Branch(TreeGenerator.TRUNK, null, List.of(shoot))),
					List.of(shoot), tree.crownBase());
		}

		String surface = definition.role("surface");
		Map<String, List<Integer>> owned = new LinkedHashMap<>();
		List<Integer> trunk = new ArrayList<>();
		int smooth = tree.smoothFrom();
		for (Cell log : tree.trunk()) {
			place(geometry, trunk, List.of(log), definition.role(log.y() < smooth ? "trunk" : "branch"),
					TreeGenerator.TRUNK, surface);
		}
		place(geometry, trunk, tree.flares(), definition.role("root"), TreeGenerator.TRUNK, surface);
		owned.put(TreeGenerator.TRUNK, trunk);
		List<Limb> limbs = tree.limbs();
		List<Cell> stub = new ArrayList<>();
		for (Limb limb : limbs) {
			List<Integer> blocks = new ArrayList<>();
			if (limb.bare()) {
				// A dead limb is bare weathered wood.
				String exposed = definition.role("exposed");
				place(geometry, blocks, limb.cells(), exposed, limb.id(), exposed);
				stub.addAll(limb.cells());
			} else {
				place(geometry, blocks, limb.cells(), definition.role("branch"), limb.id(), surface);
			}
			owned.put(limb.id(), blocks);
		}

		LeafCrown crown = tree.crown(limbs);
		LeafBox box = new LeafBox(crown.leaves(), geometry);
		box.keepSupported(stub);
		box.keepAttached();
		box.dropCutOff(crown);
		List<Integer> foliage = new ArrayList<>();
		for (LeafCrown.Leaf leaf : box.kept()) {
			int index = geometry.add(leaf.x(), leaf.y(), leaf.z(), leaves, Orientation.NONE, leaf.branch(), null);
			owned.get(leaf.branch()).add(index);
			foliage.add(index);
		}
		// No living log shows from straight above: a living branch's block whose column is open gets a leaf on top, the
		// leaves at the crown's surface among them. Flare roots lie on the ground and stay as they are.
		List<Integer> living = new ArrayList<>(trunk);
		for (Limb limb : limbs) {
			if (!limb.bare()) {
				living.addAll(owned.get(limb.id()));
			}
		}
		int crownHeight = geometry.measures().get("height");
		for (int i : living) {
			Block block = geometry.block(i);
			if (block.y() == 0 || !open(geometry, block.x(), block.y() + 1, block.z(), crownHeight)) {
				continue;
			}
			String branch = geometry.branch(i);
			int index = geometry.add(block.x(), block.y() + 1, block.z(), leaves, Orientation.NONE, branch, null);
			owned.get(branch).add(index);
			foliage.add(index);
		}

		List<Branch> branches = new ArrayList<>();
		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunk)));
		for (Limb limb : limbs) {
			branches.add(new Branch(limb.id(), limb.parent(), List.copyOf(owned.get(limb.id()))));
		}
		return result(request, geometry, branches, foliage, tree.crownBase());
	}

	/** Whether nothing stands in the column at or above {@code y}, up to the object's height. */
	private static boolean open(Geometry geometry, int x, int y, int z, int height) {
		for (int above = y; above <= height; above++) {
			if (geometry.occupied(x, above, z)) {
				return false;
			}
		}
		return true;
	}

	private static GeneratedObject result(GenerationRequest request, Geometry geometry, List<Branch> branches,
			List<Integer> foliage, int clearance) {
		Map<String, Integer> measures = geometry.measures();
		measures.put("clearance", clearance);
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream()
				.sorted().toList()), geometry.attachments(), null, Geometry.frozen(measures));
	}

	/** Places a branch's wood where no other wood is, and adds it to {@code blocks}. */
	private static void place(Geometry geometry, List<Integer> blocks, List<Cell> cells, String role, String branch,
			String surface) {
		for (Cell cell : cells) {
			int index = geometry.add(cell.x(), cell.y(), cell.z(), role, cell.axis(), branch, surface);
			if (index >= 0) {
				blocks.add(index);
			}
		}
	}

	/**
	 * The leaves a crown would place, on a grid with the wood among them, so that their neighbours are found fast;
	 * each step takes some away.
	 */
	private static final class LeafBox {
		private static final int EMPTY = 0;
		private static final int WOOD = -1;

		private final List<LeafCrown.Leaf> leaves = new ArrayList<>();
		private final boolean[] kept;
		/** Per cell {@link #EMPTY}, {@link #WOOD} or a leaf's number plus one; the outermost layer is empty or wood. */
		private final int[] cells;
		/** Each leaf's cell. */
		private final int[] at;
		/** The step from a cell to its neighbour at each face. */
		private final int[] steps = new int[Face.values().length];
		private int minX = Integer.MAX_VALUE;
		private int minY = Integer.MAX_VALUE;
		private int minZ = Integer.MAX_VALUE;
		private int maxX = Integer.MIN_VALUE;
		private int maxY = Integer.MIN_VALUE;
		private int maxZ = Integer.MIN_VALUE;
		private final int depth;
		private final int layer;

		LeafBox(List<LeafCrown.Leaf> crown, Geometry geometry) {
			for (LeafCrown.Leaf leaf : crown) {
				if (geometry.occupied(leaf.x(), leaf.y(), leaf.z())) {
					continue;
				}
				leaves.add(leaf);
				minX = Math.min(minX, leaf.x() - 1);
				minY = Math.min(minY, leaf.y() - 1);
				minZ = Math.min(minZ, leaf.z() - 1);
				maxX = Math.max(maxX, leaf.x() + 1);
				maxY = Math.max(maxY, leaf.y() + 1);
				maxZ = Math.max(maxZ, leaf.z() + 1);
			}
			kept = new boolean[leaves.size()];
			at = new int[leaves.size()];
			depth = leaves.isEmpty() ? 0 : maxZ - minZ + 1;
			layer = leaves.isEmpty() ? 0 : depth * (maxX - minX + 1);
			cells = new int[leaves.isEmpty() ? 0 : layer * (maxY - minY + 1)];
			for (Face face : Face.values()) {
				steps[face.ordinal()] = face.dy * layer + face.dx * depth + face.dz;
			}
			for (int i = 0; i < geometry.size(); i++) {
				Block wood = geometry.block(i);
				if (contains(wood.x(), wood.y(), wood.z())) {
					cells[cell(wood.x(), wood.y(), wood.z())] = WOOD;
				}
			}
			for (int i = 0; i < at.length; i++) {
				LeafCrown.Leaf leaf = leaves.get(i);
				at[i] = cell(leaf.x(), leaf.y(), leaf.z());
				cells[at[i]] = i + 1;
			}
		}

		private boolean contains(int x, int y, int z) {
			return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
		}

		private int cell(int x, int y, int z) {
			return (y - minY) * layer + (x - minX) * depth + z - minZ;
		}

		/** Keeps the leaves with enough neighbours, and none on a dead stub, which stays bare. */
		void keepSupported(List<Cell> stub) {
			for (int i = 0; i < at.length; i++) {
				int count = 0;
				for (int step : steps) {
					count += cells[at[i] + step] == EMPTY ? 0 : 1;
				}
				kept[i] = count >= LEAF_NEIGHBOURS;
			}
			for (Cell log : stub) {
				if (contains(log.x(), log.y() + 1, log.z()) && cells[cell(log.x(), log.y() + 1, log.z())] > EMPTY) {
					kept[cells[cell(log.x(), log.y() + 1, log.z())] - 1] = false;
				}
			}
		}

		/** Keeps the leaves that touch the wood, directly or through other kept leaves. */
		void keepAttached() {
			boolean[] reached = new boolean[at.length];
			int[] queue = new int[at.length];
			int count = 0;
			for (int i = 0; i < at.length; i++) {
				for (int step : steps) {
					if (kept[i] && !reached[i] && cells[at[i] + step] == WOOD) {
						reached[i] = true;
						queue[count++] = i;
					}
				}
			}
			spread(queue, 0, count, reached);
			System.arraycopy(reached, 0, kept, 0, kept.length);
		}

		/** Drops the pieces a cleft cut off from the crown's main mass, which is the largest piece. */
		void dropCutOff(LeafCrown crown) {
			boolean[] seen = new boolean[at.length];
			// The pieces one after the other, each from its start to the next one's.
			int[] order = new int[at.length];
			List<Integer> starts = new ArrayList<>();
			int count = 0;
			for (int i = 0; i < at.length; i++) {
				if (kept[i] && !seen[i]) {
					starts.add(count);
					seen[i] = true;
					order[count] = i;
					count = spread(order, count, count + 1, seen);
				}
			}
			starts.add(count);
			int main = 0;
			for (int piece = 1; piece + 1 < starts.size(); piece++) {
				if (starts.get(piece + 1) - starts.get(piece) > starts.get(main + 1) - starts.get(main)) {
					main = piece;
				}
			}
			for (int piece = 0; piece + 1 < starts.size(); piece++) {
				int[] members = Arrays.copyOfRange(order, starts.get(piece), starts.get(piece + 1));
				if (piece != main && Arrays.stream(members).mapToObj(leaves::get)
						.anyMatch(leaf -> crown.nearCleft(leaf.x(), leaf.y(), leaf.z()))) {
					for (int member : members) {
						kept[member] = false;
					}
				}
			}
		}

		/**
		 * Spreads through touching kept leaves from those in {@code queue} between {@code from} and {@code count},
		 * appending and marking each leaf met; returns the new count.
		 */
		private int spread(int[] queue, int from, int count, boolean[] met) {
			int end = count;
			for (int next = from; next < end; next++) {
				for (int step : steps) {
					int leaf = cells[at[queue[next]] + step] - 1;
					if (leaf >= 0 && kept[leaf] && !met[leaf]) {
						met[leaf] = true;
						queue[end++] = leaf;
					}
				}
			}
			return end;
		}

		/** The leaves still there, in the crown's order. */
		List<LeafCrown.Leaf> kept() {
			List<LeafCrown.Leaf> left = new ArrayList<>();
			for (int i = 0; i < kept.length; i++) {
				if (kept[i]) {
					left.add(leaves.get(i));
				}
			}
			return left;
		}
	}
}
