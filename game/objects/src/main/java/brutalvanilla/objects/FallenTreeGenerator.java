package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * A species' fallen tree (084): a section of its own standing tree lying on the ground along x or z. The section keeps
 * the trunk's thickness, and its stubs sit where the tree had limbs, as strong as those were. From the ground up it
 * starts at a root plate or a clean break, higher up it is the top that snapped off. A fresh log keeps its bark and
 * sometimes a few leaves, a weathered one has patches of exposed wood and shorter bare stubs, and a decayed one is
 * rotten and broken into fragments; a missing fragment offers no support.
 */
final class FallenTreeGenerator {
	/** The least length of the section as a share of the trunk's. */
	private static final double SECTION = 0.45;
	/** The chance that the section starts at the ground, and that such a log lifted its root plate. */
	private static final double FROM_GROUND = 0.5;
	private static final double ROOT_PLATE = 0.55;
	/** How far the log of a forked tree can run on into one of the fork's limbs. */
	private static final int LEADER = 3;
	/** The chance that a fork's limb leaves a stub. */
	private static final double FORK_STUB = 0.75;
	/** The least distance along the log between two stubs on one side, and the most stubs per block of the log. */
	private static final int STUB_SPACING = 3;
	private static final double MOST_STUBS = 0.5;
	/** The longest stub that stands up from the log. */
	private static final int UPRIGHT_STUB = 2;
	/** A trunk wider than this is round, and each place around its end keeps a root with this chance. */
	private static final int ROUND_FROM = 3;
	private static final double ROUND_ROOT = 0.6;
	/** The least length of a log that shows a larger root plate. */
	private static final int LARGE_PLATE = 8;
	/** The chance that the log broke in two in the fall, and the least length for it. */
	private static final double TWO_PIECES = 0.3;
	private static final int TWO_PIECES_LENGTH = 5;
	/** The chance that a limb leaves a stub, for limbs of wood and for boughs of needles. */
	private static final double LIMB_STUB = 0.6;
	private static final double BOUGH_STUB = 0.2;
	/** How much of a limb's reach its stub keeps at most, and the longest stub, fresh and weathered. */
	private static final double STUB_SHARE = 0.5;
	private static final int FRESH_STUB = 3;
	private static final int WEATHERED_STUB = 2;
	/** The chance that a log without a stub of the tree's limbs stays plain. The others get stubs where it had none. */
	private static final double PLAIN = 0.55;
	/** Below 1 more of the stubs without a limb sit towards the crown; how often they are two blocks long. */
	private static final double TOWARDS_CROWN = 0.7;
	private static final double LONG_STUB = 0.3;
	/** How often a place for one is drawn at most. */
	private static final int STUB_TRIES = 16;
	/** How far the buttresses of a wide foot run along the log at most, behind its root plate. */
	private static final int BUTT = 3;
	/** The chance that a stub runs on along the log instead of out from it, block by block. */
	private static final double STUB_BEND = 0.35;
	/** The chance that a fresh log has kept leaves, that a stub near its crown end bears them, and for each block. */
	private static final double LEAFY = 0.6;
	private static final double LEAFY_STUB = 0.6;
	private static final double LEAF = 0.45;
	/** The chance that the open end of a log that is not decayed has lost its bark. */
	private static final double BARE_END = 0.5;
	/** The share of a weathered log's blocks that have lost their bark; each log draws its own. */
	private static final Range EXPOSED = new Range(0.15, 0.6);

	private final Definition definition;
	private final FallenParameters parameters;
	private final FormerTree tree;
	private final GenerationRequest request;
	private final long seed;
	private final Geometry geometry = new Geometry();
	private final List<Branch> branches = new ArrayList<>();
	private final List<Integer> foliage = new ArrayList<>();
	private final Condition condition;
	private final boolean alongX;
	/** The log's length, the height in the tree its first block comes from, and that block's place along its axis. */
	private final int length;
	private final int from;
	private final int start;
	/** The quarter turns the tree rolled around its axis. */
	private final int roll;
	/** The index from which the log lies offset sideways, and by how much. */
	private final int split;
	private final int offset;

	private FallenTreeGenerator(Definition definition, FallenParameters parameters, FormerTree tree,
			GenerationRequest request) {
		this.definition = definition;
		this.parameters = parameters;
		this.tree = tree;
		this.request = request;
		seed = FormerTree.seed(request);
		Rng rng = Rng.of(seed, "fallen");
		double draw = rng.nextDouble();
		condition = request.condition() != null ? request.condition() : Condition.draw(parameters.conditions(), draw);
		alongX = rng.chance(0.5);
		int wood = tree.logs + (tree.forked() ? LEADER : 0);
		int most = Math.max(1, Math.min(parameters.length().max(), wood));
		int least = Math.min(most, Math.max(parameters.length().min(), (int) Math.round(wood * SECTION)));
		length = rng.range(least, most);
		from = rng.chance(FROM_GROUND) ? 0 : rng.range(0, wood - length);
		start = -(length / 2);
		roll = rng.range(0, 3);
		boolean broke = rng.chance(TWO_PIECES) && length >= TWO_PIECES_LENGTH;
		split = broke ? rng.range(2, length - 2) : length;
		offset = rng.chance(0.5) ? 1 : -1;
	}

	/** The section of {@code tree} that lies on the ground. */
	static GeneratedObject generate(Definition definition, FallenParameters parameters, FormerTree tree,
			GenerationRequest request) {
		return new FallenTreeGenerator(definition, parameters, tree, request).build();
	}

	private GeneratedObject build() {
		Map<Integer, List<int[]>> section = section();
		Set<Integer> gaps = condition == Condition.DECAYED ? gaps() : Set.of();
		List<Integer> trunk = new ArrayList<>();
		int wide = 1;
		for (int i = 0; i < length; i++) {
			if (!gaps.contains(i)) {
				for (int[] cell : section.get(i)) {
					trunk.add(log(i, cell[0], cell[1]));
					wide = Math.max(wide, 1 + Math.max(cell[0], cell[1]));
				}
			}
		}
		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunk)));
		if (from == 0 && Rng.of(seed, "plate").chance(ROOT_PLATE)) {
			plate(wide, section);
		}
		if (parameters.brokenBranches() && condition != Condition.DECAYED) {
			stubs(section);
		}
		Map<String, Integer> measures = geometry.measures();
		measures.put("length", length);
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage),
				geometry.attachments(), condition, Geometry.frozen(measures));
	}

	/** The trunk's cross-section at each index of the log, as places {@code [across, y]} from its lowest corner. */
	private Map<Integer, List<int[]>> section() {
		Map<Integer, List<Block>> levels = new HashMap<>();
		if (tree.thick()) {
			for (Block block : tree.trunk.values()) {
				levels.computeIfAbsent(block.y(), y -> new ArrayList<>()).add(block);
			}
		}
		if (levels.values().stream().anyMatch(level -> extent(level) > ROUND_FROM)) {
			return round(levels);
		}
		Map<Integer, List<int[]>> section = new HashMap<>();
		for (int i = 0; i < length; i++) {
			// Where a slim trunk leans it steps sideways; on the ground it lies straight.
			List<Block> level = levels.getOrDefault(from + i, List.of());
			int minX = level.stream().mapToInt(Block::x).min().orElse(0);
			int minZ = level.stream().mapToInt(Block::z).min().orElse(0);
			List<int[]> cells = new ArrayList<>();
			for (Block block : level) {
				cells.add(new int[] {block.x() - minX, block.z() - minZ});
			}
			section.put(i, cells.isEmpty() ? List.of(new int[] {0, 0}) : cells);
		}
		return section;
	}

	/**
	 * The cross-sections of a round trunk: its levels stay in line, on the lowest log of the one at the origin. What
	 * would reach deeper is pressed into the ground, and a log longer than the trunk goes on like the trunk's end.
	 */
	private Map<Integer, List<int[]>> round(Map<Integer, List<Block>> levels) {
		Block lowest = levels.get(from - start).stream()
				.min(Comparator.comparingInt(Block::z).thenComparingInt(block -> Math.abs(block.x()))).orElseThrow();
		int end = Collections.max(levels.keySet());
		Map<Integer, List<int[]>> section = new HashMap<>();
		for (int i = 0; i < length; i++) {
			section.put(i, levels.get(Math.min(from + i, end)).stream().filter(block -> block.z() >= lowest.z())
					.map(block -> new int[] {block.x() - lowest.x(), block.z() - lowest.z()}).toList());
		}
		return section;
	}

	/** How many blocks wide a level of the trunk is. */
	private static int extent(List<Block> level) {
		return 1 + level.stream().mapToInt(Block::x).max().orElse(0) - level.stream().mapToInt(Block::x).min().orElse(0);
	}

	/** Places a log of the trunk and returns its index. */
	private int log(int i, int across, int y) {
		boolean open = i == length - 1 || i == 0 || i == split || i == split - 1;
		Rng rng = Rng.of(seed, "bark", i);
		double share = Rng.of(seed, "exposed").range(EXPOSED);
		boolean bare = condition == Condition.WEATHERED ? rng.chance(share) : open && rng.chance(BARE_END);
		String role = definition.role(condition == Condition.DECAYED ? "rotten" : bare ? "exposed" : "trunk");
		return add(i, across + shift(i), y, role, alongX ? Orientation.X : Orientation.Z, TreeGenerator.TRUNK);
	}

	/** How far the log lies off its axis at index {@code i}: of two pieces, the one away from the origin is offset. */
	private int shift(int i) {
		return (i >= split) == (-start >= split) ? 0 : offset;
	}

	/**
	 * Adds a block at {@code across} from the log's axis beside its index {@code i}.
	 *
	 * @return its index, or -1 where the place is taken or too far out for the species' longest log
	 */
	private int add(int i, int across, int y, String role, Orientation orientation, String branch) {
		int along = start + i;
		int reach = parameters.length().max() / 2 + 1;
		if (Math.abs(along) > reach || Math.abs(across) > reach) {
			return -1;
		}
		boolean leaves = orientation == Orientation.NONE;
		boolean bark = role.equals(definition.role("trunk")) || role.equals(definition.role("branch"))
				|| role.equals(definition.role("root"));
		return geometry.add(alongX ? along : across, y, alongX ? across : along, role, orientation, branch,
				leaves ? null : bark ? definition.role("surface") : role);
	}

	/** The roots that came out of the ground with the trunk: an uneven upright fan around the log's first block. */
	private void plate(int wide, Map<Integer, List<int[]>> section) {
		Rng rng = Rng.of(seed, "plate blocks");
		boolean large = length >= LARGE_PLATE && tree.age >= FormerTree.OLD && rng.chance(0.5);
		List<int[]> cells = new ArrayList<>();
		// Beside the log and above it, then the corners and what sticks out beyond them, which hang on the first ones.
		boolean left = rng.chance(0.7), right = !left || rng.chance(0.6);
		for (int y = 0; y < wide; y++) {
			if (left) {
				cells.add(new int[] {-1, y});
			}
			if (right) {
				cells.add(new int[] {wide, y});
			}
		}
		for (int across = 0; across < wide; across++) {
			cells.add(new int[] {across, wide});
		}
		if (left && rng.chance(0.5)) {
			cells.add(new int[] {-1, wide});
		}
		if (right && rng.chance(0.5)) {
			cells.add(new int[] {wide, wide});
		}
		if (large) {
			cells.add(new int[] {rng.range(0, wide - 1), wide + 1});
			if (rng.chance(0.5)) {
				cells.add(left ? new int[] {-2, 0} : new int[] {wide + 1, 0});
			}
		}
		if (wide > ROUND_FROM) {
			cells = around(section.get(0));
		}
		List<Integer> blocks = new ArrayList<>();
		for (int[] cell : cells) {
			String role = definition.role(condition == Condition.DECAYED ? "rotten"
					: condition == Condition.WEATHERED && rng.chance(0.5) ? "exposed" : "root");
			int index = add(0, cell[0] + shift(0), cell[1], role, alongX ? Orientation.X : Orientation.Z, "roots");
			if (index >= 0) {
				blocks.add(index);
			}
		}
		if (tree.wideFoot() && wide <= ROUND_FROM) {
			butt(wide, section, left, right, blocks);
		}
		branches.add(new Branch("roots", TreeGenerator.TRUNK, blocks));
	}

	/** Places beside and on top of a round trunk's end, each touching one of its {@code cells}. */
	private List<int[]> around(List<int[]> cells) {
		Set<List<Integer>> taken = new HashSet<>();
		cells.forEach(cell -> taken.add(List.of(cell[0], cell[1])));
		List<int[]> around = new ArrayList<>();
		for (int[] cell : cells) {
			for (int[] place : new int[][] {{cell[0] - 1, cell[1]}, {cell[0] + 1, cell[1]}, {cell[0], cell[1] + 1}}) {
				if (taken.add(List.of(place[0], place[1]))
						&& Rng.of(seed, "round plate", place[0], place[1]).chance(ROUND_ROOT)) {
					around.add(place);
				}
			}
		}
		return around;
	}

	/** The buttresses of a wide foot run on along the log from its root plate, each side as far as the seed wants. */
	private void butt(int wide, Map<Integer, List<int[]>> section, boolean left, boolean right, List<Integer> blocks) {
		Rng rng = Rng.of(seed, "butt");
		int[] run = {left ? rng.range(0, BUTT) : 0, rng.range(1, BUTT), right ? rng.range(0, BUTT) : 0};
		String role = definition.role(condition == Condition.DECAYED ? "rotten" : "root");
		for (int side = 0; side < run.length; side++) {
			// Not past the break of a log in two pieces, nor over the first place where a decayed one may have a gap.
			for (int i = 1; i <= run[side] && i < split && (i < 2 || condition != Condition.DECAYED); i++) {
				for (int[] cell : section.get(i)) {
					boolean outermost = side == 1 ? cell[1] == wide - 1 : cell[0] == (side == 0 ? 0 : wide - 1);
					if (outermost) {
						int index = add(i, cell[0] + side - 1 + shift(i), cell[1] + (side == 1 ? 1 : 0), role,
								alongX ? Orientation.X : Orientation.Z, "roots");
						if (index >= 0) {
							blocks.add(index);
						}
					}
				}
			}
		}
	}

	/**
	 * The stubs of some of the limbs that the section had on its sides and on top; those below it were crushed. A log
	 * that keeps none of them mostly gets a few of its own, so that bare trunks do not all make the same beam.
	 */
	private void stubs(Map<Integer, List<int[]>> section) {
		Rng own = Rng.of(seed, "stubs");
		// Some logs have shed nearly all their limbs, others hardly any.
		double share = own.range(0.4, 1.4);
		boolean leafy = condition == Condition.FRESH && own.chance(LEAFY);
		int most = (int) Math.ceil(length * own.range(0.1, MOST_STUBS));
		List<int[]> taken = new ArrayList<>();
		List<Integer> order = new ArrayList<>(IntStream.range(0, tree.limbs.size()).boxed().toList());
		order.sort(Comparator.comparingDouble(n -> Rng.of(seed, "stub order", n).nextDouble()));
		for (int n : order) {
			FormerTree.Limb limb = tree.limbs.get(n);
			int i = limb.y() - from;
			Rng rng = Rng.of(seed, "stub", n);
			if (i < 1 || i >= length
					|| !rng.chance(tree.fromFork(limb) ? FORK_STUB
							: share * (limb.wood().isEmpty() ? BOUGH_STUB : LIMB_STUB))) {
				continue;
			}
			int turn = switch (limb.side()) {
				case NORTH -> 0;
				case EAST -> 1;
				case SOUTH -> 2;
				default -> 3;
			};
			// 0 sticks out to one side, 1 up, 2 to the other side and 3 into the ground.
			int side = (turn + roll) % 4;
			if (side == 3 || taken.size() >= most
					|| taken.stream().anyMatch(at -> at[1] == side && Math.abs(at[0] - i) < STUB_SPACING)) {
				continue;
			}
			taken.add(new int[] {i, side});
			int longest = limb.wood().isEmpty() ? rng.chance(0.2) ? 2 : 1
					: Math.clamp(Math.round(limb.reach() * STUB_SHARE), 1,
							condition == Condition.FRESH ? FRESH_STUB : WEATHERED_STUB);
			longest = side == 1 ? Math.min(longest, UPRIGHT_STUB) : longest;
			boolean crown = i >= length * 0.5;
			stub("stub" + n, i, side, section.get(i),
					rng.range(1, longest), leafy && crown && rng.chance(LEAFY_STUB), rng);
		}
		if (!taken.isEmpty() || Rng.of(seed, "plain").chance(PLAIN)) {
			return;
		}
		// Stubs where the tree had no limb, more of them towards the crown.
		Rng more = Rng.of(seed, "more stubs");
		int wanted = more.range(1, 1 + length / 5);
		for (int n = 0; n < STUB_TRIES && taken.size() < wanted; n++) {
			int i = 1 + (int) ((length - 1) * StrictMath.pow(more.nextDouble(), TOWARDS_CROWN));
			int side = more.range(0, 2);
			if (i >= length || taken.stream().anyMatch(
					at -> Math.abs(at[0] - i) < (at[1] == side ? STUB_SPACING : 2))) {
				continue;
			}
			taken.add(new int[] {i, side});
			stub("stub" + (tree.limbs.size() + n), i, side, section.get(i), more.chance(LONG_STUB) ? 2 : 1,
					leafy && more.chance(LEAFY_STUB), more);
		}
	}

	private void stub(String id, int i, int side, List<int[]> cells, int blocksLong, boolean leafy, Rng rng) {
		int outAcross = side == 0 ? -1 : side == 2 ? 1 : 0;
		int outUp = side == 1 ? 1 : 0;
		// The block of the trunk's section it grows from: the outermost on its side, and the lowest of those.
		int[] base = Collections.min(cells, Comparator
				.<int[]>comparingInt(cell -> -cell[0] * outAcross - cell[1] * outUp)
				.thenComparingInt(cell -> cell[1]));
		int along = i, across = shift(i) + base[0], y = base[1];
		String role = definition.role(condition == Condition.FRESH ? "branch" : "exposed");
		Orientation out = outUp != 0 ? Orientation.Y : alongX ? Orientation.Z : Orientation.X;
		List<Integer> blocks = new ArrayList<>();
		for (int step = 0; step < blocksLong; step++) {
			boolean bend = step > 0 && rng.chance(STUB_BEND);
			along += bend ? 1 : 0;
			across += bend ? 0 : outAcross;
			y += bend ? 0 : outUp;
			int index = add(along, across, y, role, bend ? alongX ? Orientation.X : Orientation.Z : out, id);
			if (index < 0) {
				break;
			}
			blocks.add(index);
		}
		if (blocks.isEmpty()) {
			return;
		}
		if (leafy && blocks.size() == blocksLong) {
			leaves(id, along, across, y, outAcross, outUp, blocks, rng);
		}
		branches.add(new Branch(id, TreeGenerator.TRUNK, blocks));
	}

	/** The leaves a fresh stub has kept: one beyond its end and some around it. */
	private void leaves(String id, int along, int across, int y, int outAcross, int outUp, List<Integer> blocks,
			Rng rng) {
		int[][] around = {{0, outAcross, outUp}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {1, outAcross, outUp}};
		boolean tip = false;
		for (int n = 0; n < around.length; n++) {
			int[] to = around[n];
			// The last one hangs on the first, which may have found its place taken.
			if (n > 0 && !rng.chance(LEAF) || n == around.length - 1 && !tip) {
				continue;
			}
			int index = add(along + to[0], across + to[1], y + to[2],
					definition.role(definition.parameters() instanceof ConiferParameters ? "needles" : "leaves"),
					Orientation.NONE, id);
			if (index >= 0) {
				tip |= n == 0;
				blocks.add(index);
				foliage.add(index);
			}
		}
	}

	/** One or two missing fragments inside a decayed log, not at its ends or, unless it is short, behind its roots. */
	private Set<Integer> gaps() {
		Set<Integer> gaps = new HashSet<>();
		if (length < 3) {
			return gaps;
		}
		Rng rng = Rng.of(seed, "gaps");
		int count = length >= 8 ? rng.range(1, 2) : 1;
		while (gaps.size() < count) {
			gaps.add(rng.range(Math.min(2, length - 2), length - 2));
		}
		return gaps;
	}
}
