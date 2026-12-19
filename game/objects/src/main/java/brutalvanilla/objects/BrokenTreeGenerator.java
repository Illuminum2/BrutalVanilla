package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What is left standing of a broken tree, for every tree shape: the {@code stump} broken off near the ground and the
 * {@code broken} trunk that snapped higher up. Both are cut out of the species' own standing tree, so they are as wide
 * as its trunk and foot, and only where it had limbs do stubs remain. One column of the trunk, the spine, reaches the
 * break; a thick trunk's other columns end lower, slanted or jagged. Fresh wood is bare only at the break, weathered
 * wood loses its bark from the top down, and decayed wood is rotten.
 */
final class BrokenTreeGenerator {
	/** The weight of a stump of 1, 2, 3 and 4 blocks, from a slim trunk and from a thick one or a wide foot. */
	private static final double[] STUMP = {0.35, 0.4, 0.2, 0.05};
	private static final double[] THICK_STUMP = {0.1, 0.35, 0.35, 0.2};
	/** The least height of a broken trunk, and the most as a share of the standing tree's height. */
	private static final int BROKEN_MIN = 3;
	private static final double BROKEN_MOST = 0.6;
	/** The same share for decayed wood, which does not carry a tall trunk. */
	private static final double DECAYED_MOST = 0.35;
	/** How high a thick trunk's outer columns reach at least, as a share of the height of the break. */
	private static final double OUTER_FROM = 0.35;
	/** How many blocks must touch the ground where the species stands on a foot of its own. */
	private static final int FOOTING = 3;
	/** The chance that a slim stump or broken trunk shows a root spur, and that a spurred one shows a second. */
	private static final double STUMP_SPUR = 0.25;
	private static final double BROKEN_SPUR = 0.12;
	private static final double SECOND_SPUR = 0.35;
	/** The chance that a stump has lost one of the few roots beside its slim trunk. */
	private static final double LOST_ROOT = 0.45;
	/** The chance that a slim stump of an old tree is wider than its trunk. */
	private static final double WIDENED = 0.25;
	/** The chance that a decayed stump with root columns around its heart is hollow. */
	private static final double HOLLOW = 0.5;
	/** The chance that the heart of a weathered stump has begun to rot. */
	private static final double ROTTEN_HEART = 0.3;
	/** The chance that a broadleaf stump that is not decayed puts out a shoot. */
	private static final double SHOOT = 0.15;
	/** The chance that a limb below the break leaves a stub, for limbs of wood and for boughs of needles. */
	private static final double LIMB_STUB = 0.55;
	private static final double BOUGH_STUB = 0.12;
	/** The chance that a broken trunk has shed every limb. The others show a stub, where the tree had no limb too. */
	private static final double PLAIN = 0.32;
	/** Below 1 more of the stubs without a limb sit near the break; how often they are two blocks long or turn up. */
	private static final double NEAR_BREAK = 0.6;
	private static final double LONG_STUB = 0.3;
	private static final double UPTURNED = 0.35;
	/** Two such stubs on one side are at least this far apart. */
	private static final int STUB_SPACING = 3;
	/** How often a place for one is drawn at most. */
	private static final int STUB_TRIES = 16;
	/** The chance that the broken-off top still hangs on the break, and that a slim trunk has a splinter beside it. */
	private static final double HANGING_TOP = 0.12;
	private static final double SPLINTER = 0.3;
	/** The least height of a trunk with either. */
	private static final int HANGING_FROM = 5;
	private static final int SPLINTER_FROM = 4;
	/** Stubs stay within this distance of the origin and within the tree's reach, or within the trunk's if it leans. */
	private static final int STUB_REACH = 2;
	/** The chance a weathered log is bare at the ground and at the break. */
	private static final Range EXPOSED = new Range(0.1, 0.8);

	private final Definition definition;
	private final FormerTree tree;
	private final GenerationRequest request;
	private final long seed;
	private final boolean stump;
	private final Condition condition;
	private final boolean wideFoot;
	private final Geometry geometry = new Geometry();
	private final List<Integer> foliage = new ArrayList<>();

	private BrokenTreeGenerator(Definition definition, FormerTree tree, GenerationRequest request) {
		this.definition = definition;
		this.tree = tree;
		this.request = request;
		seed = FormerTree.seed(request);
		stump = request.form() == Form.STUMP;
		condition = request.condition() != null ? request.condition()
				: Condition.draw(definition.conditions(), Rng.of(seed, "broken condition").nextDouble());
		wideFoot = tree.wideFoot();
	}

	/** The remains of {@code tree}. */
	static GeneratedObject generate(Definition definition, FormerTree tree, GenerationRequest request) {
		return new BrokenTreeGenerator(definition, tree, request).build();
	}

	private GeneratedObject build() {
		Rng rng = Rng.of(seed, stump ? "stump" : "broken");
		double most = condition == Condition.DECAYED ? DECAYED_MOST : BROKEN_MOST;
		int height = stump ? 1 + pick(rng.nextDouble(), tree.thick() || wideFoot ? THICK_STUMP : STUMP)
				: rng.range(BROKEN_MIN, Math.max(BROKEN_MIN, (int) (tree.height * most)));

		Map<Long, Block> kept = cut(height);
		// Stilt roots carry the trunk above the ground: the break lies above enough of them to stand on.
		while (grounded(kept) < (wideFoot ? FOOTING : 1) && height < tree.height) {
			height++;
			kept = cut(height);
		}
		if (tree.roots.isEmpty() && !tree.thick()) {
			foot(kept, height);
		}
		if (stump && condition == Condition.DECAYED) {
			hollow(kept);
		}
		List<Branch> branches = new ArrayList<>();
		branches.add(new Branch(TreeGenerator.TRUNK, null, place(kept, height)));
		if (stump) {
			shoot(branches);
		} else {
			boolean plain = condition == Condition.DECAYED || Rng.of(seed, "plain").chance(PLAIN);
			int reach = reach();
			if (plain || !hangingTop(height, reach, branches)) {
				splinter(height, reach, branches);
			}
			if (!plain) {
				stubs(kept, height, reach, branches);
			}
		}
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage),
				geometry.attachments(), condition, Geometry.frozen(geometry.measures()));
	}

	/** The index {@code draw} falls on among {@code weights}, which sum to 1. */
	private static int pick(double draw, double[] weights) {
		int index = 0;
		while (index < weights.length - 1 && draw >= weights[index]) {
			draw -= weights[index];
			index++;
		}
		return index;
	}

	private static long grounded(Map<Long, Block> blocks) {
		return blocks.values().stream().filter(block -> block.y() <= 0).count();
	}

	/**
	 * The wood below a break at {@code height}: the spine up to it, the trunk's other columns each to its own height,
	 * and the roots, as far as they still hang together with the spine.
	 */
	private Map<Long, Block> cut(int height) {
		Map<Long, Block> below = new LinkedHashMap<>();
		List<int[]> spine = tree.spine(height);
		for (int[] cell : spine) {
			below.put(Geometry.key(cell[0], cell[1], cell[2]),
					new Block(cell[0], cell[1], cell[2], definition.role("trunk"), Orientation.Y));
		}
		int[] top = spine.getLast();
		// On stilts the roots carry the trunk, so all of them stay.
		boolean stilted = spine.getFirst()[1] > 0;
		Rng rng = Rng.of(seed, "break");
		boolean slanted = rng.chance(0.5);
		double slope = rng.range(0.5, 2);
		for (Map.Entry<Long, Block> entry : tree.trunk.entrySet()) {
			Block block = entry.getValue();
			int least = Math.max(1, (int) Math.round(height * OUTER_FROM));
			int most = Math.max(least, height - 1);
			int away = Math.abs(block.x() - top[0]) + Math.abs(block.z() - top[2]);
			int end = slanted ? Math.clamp(height - Math.round(away * slope), least, most)
					: Rng.of(seed, "column", block.x(), block.z()).range(least, most);
			if (block.y() < end) {
				below.putIfAbsent(entry.getKey(), block);
			}
		}
		for (Map.Entry<Long, Block> entry : tree.roots.entrySet()) {
			Block block = entry.getValue();
			boolean lost = stump && !wideFoot && !stilted
					&& Rng.of(seed, "root", block.x(), block.z()).chance(LOST_ROOT);
			if (!lost && block.y() < Math.max(1, height - 1)) {
				below.putIfAbsent(entry.getKey(), entry.getValue());
			}
		}
		Map<Long, Block> kept = new LinkedHashMap<>();
		ArrayDeque<Block> open = new ArrayDeque<>();
		int[] start = spine.getFirst();
		long startKey = Geometry.key(start[0], start[1], start[2]);
		kept.put(startKey, below.get(startKey));
		open.add(below.get(startKey));
		while (!open.isEmpty()) {
			Block block = open.poll();
			for (Face face : Face.values()) {
				long next = Geometry.key(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz);
				if (below.containsKey(next) && kept.putIfAbsent(next, below.get(next)) == null) {
					open.add(below.get(next));
				}
			}
		}
		return kept;
	}

	/**
	 * What shows of the roots of a slim trunk without a foot: mostly nothing, sometimes a spur or two, and an old
	 * stump is now and then wider, with a low step around one corner.
	 */
	private void foot(Map<Long, Block> kept, int height) {
		Rng rng = Rng.of(seed, "foot");
		Face[] sides = Face.HORIZONTAL;
		int first = rng.range(0, sides.length - 1);
		if (stump && tree.age >= FormerTree.OLD && rng.chance(WIDENED)) {
			// One side in north and south, one in west and east: together with the corner a foot of two by two.
			Face along = sides[first % 2];
			Face across = sides[2 + rng.range(0, 1)];
			root(kept, along.dx, along.dz, rng.range(1, Math.max(1, height - 1)));
			root(kept, across.dx, across.dz, 1);
			if (rng.chance(0.5)) {
				root(kept, along.dx + across.dx, along.dz + across.dz, 1);
			}
		} else if (rng.chance(stump ? STUMP_SPUR : BROKEN_SPUR)) {
			root(kept, sides[first].dx, sides[first].dz, 1);
			if (rng.chance(SECOND_SPUR)) {
				Face second = sides[(first + rng.range(1, sides.length - 1)) % sides.length];
				root(kept, second.dx, second.dz, 1);
			}
		}
	}

	/** A root of {@code rise} blocks standing at {@code dx, dz} from the trunk's foot. */
	private void root(Map<Long, Block> kept, int dx, int dz, int rise) {
		int[] foot = tree.spine(1).getFirst();
		for (int y = 0; y < rise; y++) {
			int x = foot[0] + dx, z = foot[2] + dz;
			kept.putIfAbsent(Geometry.key(x, y, z), new Block(x, y, z, definition.role("root"), Orientation.Y));
		}
	}

	/** Rots the heart of a stump down to the ground where root columns around it hold up as its wall. */
	private void hollow(Map<Long, Block> kept) {
		String root = definition.role("root");
		long wall = kept.values().stream().filter(block -> block.y() == 1 && block.role().equals(root)).count();
		int[] foot = tree.spine(1).getFirst();
		// On stilts the heart holds the roots together, so it stays.
		if (wall >= 2 && foot[1] <= 0 && Rng.of(seed, "hollow").chance(HOLLOW)) {
			kept.values().removeIf(block -> block.y() > 0 && !block.role().equals(root));
		}
	}

	/** Places the remains in the condition's materials; where nothing stands on a trunk log, its broken end is bare. */
	private List<Integer> place(Map<Long, Block> kept, int height) {
		String root = definition.role("root");
		// A trunk shatters over up to three blocks; a stump breaks off short.
		int shattered = stump ? 1 : Rng.of(seed, "shattered").range(1, Math.min(3, height - 2));
		boolean rottenHeart = stump && condition == Condition.WEATHERED && Rng.of(seed, "heart").chance(ROTTEN_HEART);
		List<Integer> blocks = new ArrayList<>();
		for (Block block : kept.values()) {
			boolean wood = !block.role().equals(root);
			boolean end = wood && !kept.containsKey(Geometry.key(block.x(), block.y() + 1, block.z()));
			double share = Math.clamp((double) block.y() / Math.max(1, height - 1), 0, 1);
			boolean bare = end || wood && block.y() >= height - shattered || condition == Condition.WEATHERED
					&& Rng.of(seed, "bark", block.x(), block.y(), block.z())
							.chance(EXPOSED.min() + (EXPOSED.max() - EXPOSED.min()) * share);
			String role = condition == Condition.DECAYED || end && rottenHeart ? definition.role("rotten")
					: bare ? definition.role("exposed") : block.role();
			blocks.add(geometry.add(block.x(), block.y(), block.z(), role, block.orientation(), TreeGenerator.TRUNK,
					role.equals(block.role()) ? definition.role("surface") : role));
		}
		return List.copyOf(blocks);
	}

	/** Sometimes a young shoot of one or two leaf blocks beside a broadleaf stump; conifers do not sprout again. */
	private void shoot(List<Branch> branches) {
		Rng rng = Rng.of(seed, "shoot");
		if (condition == Condition.DECAYED || definition.parameters() instanceof ConiferParameters
				|| !rng.chance(SHOOT)) {
			return;
		}
		int[] foot = tree.spine(1).getFirst();
		Face face = Face.HORIZONTAL[rng.range(0, Face.HORIZONTAL.length - 1)];
		int rise = rng.range(1, 2);
		List<Integer> blocks = new ArrayList<>();
		for (int y = 0; y < rise && foot[1] == 0; y++) {
			int index = geometry.add(foot[0] + face.dx, y, foot[2] + face.dz, definition.role("leaves"),
					Orientation.NONE, "shoot", null);
			if (index >= 0) {
				blocks.add(index);
			}
		}
		if (!blocks.isEmpty()) {
			foliage.addAll(blocks);
			branches.add(new Branch("shoot", TreeGenerator.TRUNK, blocks));
		}
	}

	/** Whether something of the trunk or of a stub is beside {@code block}. */
	private boolean touches(Block block) {
		for (Face face : Face.values()) {
			if (geometry.occupied(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz)) {
				return true;
			}
		}
		return false;
	}

	/** How far out stubs may reach. */
	private int reach() {
		return geometry.blocks().stream().mapToInt(block -> Math.max(Math.abs(block.x()), Math.abs(block.z())))
				.reduce(Math.min(STUB_REACH, tree.reach), Math::max);
	}

	/** Sometimes the broken-off top has not come down: it bends over from the break and hangs beside the trunk. */
	private boolean hangingTop(int height, int reach, List<Branch> branches) {
		Rng rng = Rng.of(seed, "hanging top");
		int[] top = tree.spine(height).getLast();
		Face out = Face.HORIZONTAL[rng.range(0, Face.HORIZONTAL.length - 1)];
		int x = top[0] + 2 * out.dx, z = top[2] + 2 * out.dz;
		if (tree.thick() || height < HANGING_FROM || Math.max(Math.abs(x), Math.abs(z)) > reach
				|| !rng.chance(HANGING_TOP)) {
			return false;
		}
		Orientation over = out.dx != 0 ? Orientation.X : Orientation.Z;
		List<Integer> blocks = new ArrayList<>();
		blocks.add(wood(x - out.dx, height - 1, z - out.dz, "exposed", over, "top"));
		int hanging = rng.range(2, 3);
		for (int i = 0; i < hanging; i++) {
			String slot = i == hanging - 1 || condition == Condition.WEATHERED && rng.chance(0.5) ? "exposed" : "trunk";
			blocks.add(wood(x, height - 1 - i, z, slot, i == 0 ? over : Orientation.Y, "top"));
		}
		branches.add(new Branch("top", TreeGenerator.TRUNK, blocks));
		return true;
	}

	/** Sometimes a slim trunk splits where it breaks: a splinter one or two blocks long beside it, ending lower. */
	private void splinter(int height, int reach, List<Branch> branches) {
		Rng rng = Rng.of(seed, "splinter");
		int[] top = tree.spine(height).getLast();
		Face side = Face.HORIZONTAL[rng.range(0, Face.HORIZONTAL.length - 1)];
		int x = top[0] + side.dx, z = top[2] + side.dz;
		if (tree.thick() || height < SPLINTER_FROM || Math.max(Math.abs(x), Math.abs(z)) > reach
				|| geometry.occupied(x, height - 2, z) || !rng.chance(SPLINTER)) {
			return;
		}
		String slot = condition == Condition.DECAYED ? "rotten" : "exposed";
		List<Integer> blocks = new ArrayList<>();
		blocks.add(wood(x, height - 2, z, slot, Orientation.Y, "splinter"));
		if (height > SPLINTER_FROM && !geometry.occupied(x, height - 3, z) && rng.chance(0.5)) {
			blocks.add(wood(x, height - 3, z, slot, Orientation.Y, "splinter"));
		}
		branches.add(new Branch("splinter", TreeGenerator.TRUNK, blocks));
	}

	/** Adds a block of the role {@code slot}, with the tree's surface where it keeps its bark. */
	private int wood(int x, int y, int z, String slot, Orientation orientation, String branch) {
		String role = definition.role(slot);
		boolean bark = slot.equals("trunk") || slot.equals("branch");
		return geometry.add(x, y, z, role, orientation, branch, bark ? definition.role("surface") : role);
	}

	/**
	 * The stubs of some of the limbs the tree had below the break, the first blocks of their own wood, and further ones
	 * where it had none, until the trunk has as many as the seed wants.
	 */
	private void stubs(Map<Long, Block> kept, int height, int reach, List<Branch> branches) {
		int before = branches.size();
		List<int[]> taken = new ArrayList<>();
		// Some trunks have shed nearly all their limbs, others hardly any.
		double share = Rng.of(seed, "stubs").range(0.4, 1.4);
		for (int i = 0; i < tree.limbs.size(); i++) {
			FormerTree.Limb limb = tree.limbs.get(i);
			Rng rng = Rng.of(seed, "stub", i);
			if (limb.y() >= height - 1 || !rng.chance(share * (limb.wood().isEmpty() ? BOUGH_STUB : LIMB_STUB))) {
				continue;
			}
			String id = "stub" + i;
			List<Integer> blocks = new ArrayList<>();
			int length = rng.range(1, 2);
			for (Block block : limb.stub()) {
				if (blocks.size() == length || block.y() >= height
						|| Math.max(Math.abs(block.x()), Math.abs(block.z())) > reach) {
					break;
				}
				if (!touches(block)) {
					continue;
				}
				int index = wood(block.x(), block.y(), block.z(), stubSlot(), block.orientation(), id);
				// The break's own column can run through the first blocks of a fork.
				if (index >= 0) {
					blocks.add(index);
				}
			}
			if (!blocks.isEmpty()) {
				branches.add(new Branch(id, TreeGenerator.TRUNK, blocks));
				taken.add(new int[] {limb.y(), limb.side().ordinal()});
			}
		}
		Rng rng = Rng.of(seed, "more stubs");
		String root = definition.role("root");
		List<Block> trunk = kept.values().stream().filter(block -> !block.role().equals(root)).toList();
		int wanted = rng.range(1, 1 + height / 4);
		// Below the break itself, where a stub would look like the trunk's own bent end.
		int highest = Math.max(2, height - 2);
		for (int n = 0; n < STUB_TRIES && branches.size() - before < wanted; n++) {
			int y = 1 + (int) (highest * StrictMath.pow(rng.nextDouble(), NEAR_BREAK));
			List<Block> level = trunk.stream().filter(block -> block.y() == y).toList();
			Face side = Face.HORIZONTAL[rng.range(0, Face.HORIZONTAL.length - 1)];
			if (level.isEmpty() || taken.stream().anyMatch(
					at -> at[1] == side.ordinal() && Math.abs(at[0] - y) < STUB_SPACING)) {
				continue;
			}
			Block base = level.get(rng.range(0, level.size() - 1));
			if (stub("stub" + (tree.limbs.size() + n), base, side, height, reach, rng, branches)) {
				taken.add(new int[] {y, side.ordinal()});
			}
		}
	}

	private String stubSlot() {
		return condition == Condition.FRESH ? "branch" : "exposed";
	}

	/** A stub of one or two blocks on {@code side} of the trunk's block {@code base}, if it has the room. */
	private boolean stub(String id, Block base, Face side, int height, int reach, Rng rng, List<Branch> branches) {
		int x = base.x() + side.dx, y = base.y(), z = base.z() + side.dz;
		if (Math.max(Math.abs(x), Math.abs(z)) > reach || geometry.occupied(x, y, z)
				|| geometry.occupied(x, y + 1, z) || geometry.occupied(x, y - 1, z)) {
			return false;
		}
		Orientation out = side.dx != 0 ? Orientation.X : Orientation.Z;
		List<Integer> blocks = new ArrayList<>();
		blocks.add(wood(x, y, z, stubSlot(), out, id));
		if (rng.chance(LONG_STUB)) {
			boolean up = rng.chance(UPTURNED);
			int endX = up ? x : x + side.dx, endY = up ? y + 1 : y, endZ = up ? z : z + side.dz;
			if (endY < height && Math.max(Math.abs(endX), Math.abs(endZ)) <= reach
					&& !geometry.occupied(endX, endY, endZ)) {
				blocks.add(wood(endX, endY, endZ, stubSlot(), up ? Orientation.Y : out, id));
			}
		}
		branches.add(new Branch(id, TreeGenerator.TRUNK, blocks));
		return true;
	}
}
