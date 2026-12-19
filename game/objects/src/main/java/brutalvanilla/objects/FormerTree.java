package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The standing tree that a stump, a broken trunk or a fallen tree once was, taken apart into its trunk, its roots and
 * its limbs, for every tree shape. The dead forms are cut out of it, so they keep the species' thickness, foot and
 * limbs.
 */
final class FormerTree {
	/** Trees from this age on count as old. */
	static final double OLD = 0.85;
	/** A younger tree has no wood to leave behind: its remains are those of a tree of this age. */
	private static final double LEAST_AGE = 0.25;
	/** The ages of dead trees whose request gives none; an exponent below 1 makes the old ones more frequent. */
	private static final Range AGE = new Range(0.6, 1);
	private static final double AGE_EXPONENT = 0.6;
	/** A limb that starts at most this far above the trunk's end belongs to its fork. */
	private static final int FORK = 3;
	/** More root columns than this are a wide foot. */
	private static final int WIDE_FOOT = 4;

	/** The trunk's logs and the root blocks by position, each in the order they were placed. */
	final Map<Long, Block> trunk = new LinkedHashMap<>();
	final Map<Long, Block> roots = new LinkedHashMap<>();
	/** The limbs that leave the trunk, in the tree's order. */
	final List<Limb> limbs = new ArrayList<>();
	/** The age it had reached. */
	final double age;
	/** The standing tree's height, and the height of its topmost log plus one. */
	final int height;
	final int logs;
	/** How far from its origin the standing tree reaches. */
	final int reach;

	/**
	 * A limb or a bough where it leaves the trunk.
	 *
	 * @param base its first block beside the trunk
	 * @param side the trunk's side it leaves from
	 * @param reach how far out it reaches in blocks
	 * @param wood its wood, the nearest to the trunk first; empty for a bough of needles alone
	 */
	record Limb(Block base, Face side, int reach, List<Block> wood) {
		int y() {
			return base.y();
		}

		/** Its wood, or for a bough of needles the one block of wood it can leave on the trunk. */
		List<Block> stub() {
			return !wood.isEmpty() ? wood : List.of(new Block(base.x(), base.y(), base.z(), base.role(),
					side.dx != 0 ? Orientation.X : Orientation.Z));
		}
	}

	FormerTree(Definition definition, GeneratedObject standing) {
		age = standing.request().age();
		height = standing.measures().get("height");
		reach = standing.blocks().stream().mapToInt(block -> Math.max(Math.abs(block.x()), Math.abs(block.z())))
				.max().orElse(0);
		String root = definition.role("root");
		Set<Integer> foliage = new HashSet<>(standing.tree().foliage());
		List<Branch> branches = standing.tree().branches();
		for (int index : branches.getFirst().blocks()) {
			Block block = standing.blocks().get(index);
			if (block.role().equals(root)) {
				roots.put(key(block), block);
			} else if (!foliage.contains(index)) {
				trunk.put(key(block), block);
			}
		}
		logs = trunk.values().stream().mapToInt(Block::y).max().orElse(-1) + 1;
		for (Branch branch : branches.subList(1, branches.size())) {
			List<Block> wood = new ArrayList<>();
			List<Block> leaves = new ArrayList<>();
			for (int index : branch.blocks()) {
				Block block = standing.blocks().get(index);
				if (block.role().equals(root)) {
					roots.put(key(block), block);
				} else {
					(foliage.contains(index) ? leaves : wood).add(block);
				}
			}
			if (TreeGenerator.TRUNK.equals(branch.parent())) {
				Limb limb = limb(wood.isEmpty() ? leaves : wood, !wood.isEmpty());
				if (limb != null) {
					limbs.add(limb);
				}
			}
		}
	}

	/** The seed of the remains: two species break differently from the same seed. */
	static long seed(GenerationRequest request) {
		return Rng.of(request.seed(), request.definition()).nextLong();
	}

	/** The request for the standing tree that the remains {@code request} asks for were. */
	static GenerationRequest standing(GenerationRequest request) {
		Double age = request.age();
		if (age == null) {
			double draw = StrictMath.pow(Rng.of(seed(request), "dead age").nextDouble(), AGE_EXPONENT);
			age = AGE.min() + (AGE.max() - AGE.min()) * draw;
		}
		return GenerationRequest.of(request.definition(), request.seed(), Math.max(age, LEAST_AGE));
	}

	static long key(Block block) {
		return Geometry.key(block.x(), block.y(), block.z());
	}

	/** Whether the trunk is more than one log wide at its foot. */
	boolean thick() {
		int foot = trunk.values().stream().mapToInt(Block::y).min().orElse(0);
		return trunk.values().stream().filter(block -> block.y() == foot).count() > 1;
	}

	/** Whether the tree stands on buttresses or on a ring of roots, not on a few roots beside its trunk. */
	boolean wideFoot() {
		return roots.values().stream().map(block -> Geometry.key(block.x(), 0, block.z())).distinct().count()
				> WIDE_FOOT;
	}

	/** Whether the trunk ends in a fork of limbs instead of running on through the crown. */
	boolean forked() {
		return limbs.stream().filter(this::fromFork).count() > 1;
	}

	/** Whether {@code limb} leaves the end of the trunk, not its side. */
	boolean fromFork(Limb limb) {
		return limb.y() >= logs;
	}

	/** The limb that {@code blocks} form, as far as they hang together with the trunk; null where none touches it. */
	private @Nullable Limb limb(List<Block> blocks, boolean wooden) {
		Map<Long, Block> left = new LinkedHashMap<>();
		blocks.forEach(block -> left.put(key(block), block));
		ArrayDeque<Block> open = new ArrayDeque<>();
		Face side = null;
		for (Block block : blocks) {
			for (Face face : Face.HORIZONTAL) {
				if (trunk.containsKey(Geometry.key(block.x() - face.dx, block.y(), block.z() - face.dz))
						&& left.remove(key(block)) != null) {
					side = side == null ? face : side;
					open.add(block);
				}
			}
		}
		if (side == null && wooden) {
			Block fork = fork(blocks);
			if (fork != null) {
				left.remove(key(fork));
				open.add(fork);
				side = heading(fork, blocks.getLast());
			}
		}
		if (side == null) {
			return null;
		}
		Block base = open.getFirst();
		int reach = 0;
		List<Block> ordered = new ArrayList<>();
		while (!open.isEmpty()) {
			Block block = open.poll();
			ordered.add(block);
			reach = Math.max(reach, 1 + Math.max(Math.abs(block.x() - base.x()), Math.abs(block.z() - base.z())));
			for (Face face : Face.values()) {
				Block next = left.remove(Geometry.key(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz));
				if (next != null) {
					open.add(next);
				}
			}
		}
		return new Limb(base, side, reach, wooden ? List.copyOf(ordered) : List.of());
	}

	/** The first of {@code blocks} close to the trunk's end, or null where the limb starts elsewhere. */
	private @Nullable Block fork(List<Block> blocks) {
		for (Block block : blocks) {
			for (Block log : trunk.values()) {
				if (log.y() == logs - 1 && block.y() >= logs && block.y() <= log.y() + FORK
						&& Math.abs(block.x() - log.x()) < FORK && Math.abs(block.z() - log.z()) < FORK) {
					return block;
				}
			}
		}
		return null;
	}

	/** The side that {@code to} lies on as seen from {@code from}. */
	private static Face heading(Block from, Block to) {
		int dx = to.x() - from.x(), dz = to.z() - from.z();
		if (Math.abs(dx) > Math.abs(dz)) {
			return dx < 0 ? Face.WEST : Face.EAST;
		}
		return dz < 0 ? Face.NORTH : Face.SOUTH;
	}

	/**
	 * The shortest way up through the trunk from its foot to the block below {@code height}, as positions
	 * {@code [x, y, z]}. Above a low fork one leader carries on straight up.
	 */
	List<int[]> spine(int height) {
		Block foot = null;
		for (Block block : trunk.values()) {
			if (foot == null || block.y() < foot.y() || block.y() == foot.y()
					&& Math.abs(block.x()) + Math.abs(block.z()) < Math.abs(foot.x()) + Math.abs(foot.z())) {
				foot = block;
			}
		}
		Map<Long, Block> from = new HashMap<>();
		ArrayDeque<Block> open = new ArrayDeque<>(List.of(foot));
		from.put(key(foot), foot);
		Block top = foot;
		while (!open.isEmpty() && top.y() < height - 1) {
			Block block = open.poll();
			if (block.y() > top.y()) {
				top = block;
			}
			for (Face face : Face.values()) {
				Block next = trunk.get(Geometry.key(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz));
				if (next != null && from.putIfAbsent(key(next), block) == null) {
					open.add(next);
				}
			}
		}
		List<int[]> spine = new ArrayList<>();
		for (Block at = top; ; at = from.get(key(at))) {
			spine.addFirst(new int[] {at.x(), at.y(), at.z()});
			if (at == foot) {
				break;
			}
		}
		for (int y = top.y() + 1; y < height; y++) {
			spine.add(new int[] {top.x(), y, top.z()});
		}
		return spine;
	}
}
