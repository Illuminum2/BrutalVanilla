package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Conifers (083): a straight column of bark-sided logs under a needle leader, with tiers of flat needle fans. Tiers
 * are anchored to trunk heights from the base and drawn once per seed and tier, so a tree keeps its trunk and the
 * identity of its surviving boughs as it ages; a stand sheds its low boughs as the skirt rises. Giants may have a
 * trunk two logs wide, root flares and wood in their longest boughs.
 */
final class TreeGenerator {
	/** The trunk's branch ID; boughs are {@code b<tier>.<slot>}, tiers counted from the lowest. */
	static final String TRUNK = "trunk";
	/** The environment key naming the stand, one of the definition's clearance keys. */
	static final String STAND = "stand";

	static final double TAU = 2 * Math.PI;
	/** Half a fan's width where it is narrow: one block straight out, a stair of two on a diagonal. */
	private static final double NARROW = 0.75;
	/** Fans at least this long may lift or hang their tip. */
	private static final double LONG = 2.5;

	private TreeGenerator() {
	}

	static GeneratedObject generate(Definition definition, ConiferParameters p, GenerationRequest request,
			double age) {
		return switch (ConiferProportions.of(p, request, age)) {
			case KrummholzProportions krummholz -> KrummholzGenerator.generate(definition, krummholz, request);
			case ConiferProportions upright -> upright(definition, p, upright, request);
			default -> throw new IllegalStateException("a conifer has two habits");
		};
	}

	private static GeneratedObject upright(Definition definition, ConiferParameters p, ConiferProportions tree,
			GenerationRequest request) {
		int trunkTop = tree.trunkTop;
		String needles = definition.role("needles");

		Geometry geometry = new Geometry();
		List<Integer> trunk = new ArrayList<>();
		List<Integer> foliage = new ArrayList<>();
		for (int y = 0; y <= trunkTop; y++) {
			trunk.add(geometry.add(0, y, 0, definition.role("trunk"), Orientation.Y, TRUNK,
					definition.role("surface")));
		}
		for (TreeProportions.Column column : tree.foot()) {
			boolean root = tree.flares.containsKey(column);
			int top = root ? tree.flares.get(column) : tree.wideTop;
			for (int y = 0; y < top; y++) {
				if (column.x() != 0 || column.z() != 0) {
					trunk.add(geometry.add(column.x(), y, column.z(), definition.role(root ? "root" : "trunk"),
							Orientation.Y, TRUNK, definition.role("surface")));
				}
			}
		}
		for (int y = Math.max(0, trunkTop + 1); y < tree.height(); y++) {
			if (tree.shoot == null || y == trunkTop + 1) {
				leader(geometry, 0, y, 0, needles, trunk, foliage);
			}
			if (tree.shoot != null) {
				leader(geometry, tree.shoot.dx, y, tree.shoot.dz, needles, trunk, foliage);
			}
		}
		if (tree.nodding > 0 && tree.shoot == null && tree.boughsShow()) {
			// A small tree bends less of its tip.
			nod(geometry, tree, Math.clamp(tree.height() / 4, 1, tree.nodding), needles, trunk, foliage);
		}
		List<Fan> boughs = new ArrayList<>();
		for (ConiferProportions.Tier tier : tree.tiers()) {
			int out = tree.wideTop > tier.y() ? 2 : 1;
			List<Fan> fans = tier.boughs().stream().map(bough -> new Fan(tier.y(), out, bough)).toList();
			addTier(geometry, definition, p, tree, tier, fans);
			boughs.addAll(fans);
		}
		List<Branch> branches = new ArrayList<>();
		for (Fan fan : boughs) {
			coverWood(geometry, fan, needles);
			branches.add(new Branch(fan.id, TRUNK, List.copyOf(fan.blocks)));
			foliage.addAll(fan.blocks.stream().filter(index -> !fan.wood.contains(index)).toList());
		}
		if (p.collar() && trunkTop >= tree.crownBase() && tree.boughsShow()) {
			// Cover the sides of the top log that no tier reached, so no bare log shows under the leader.
			collar(geometry, trunkTop, needles, trunk, foliage);
		}
		if (tree.boughsShow()) {
			for (int y = Math.max(0, trunkTop) + 1; y <= trunkTop + p.tipCover(); y++) {
				if (!tree.stepsIn(y)) {
					collar(geometry, y, needles, trunk, foliage);
				}
			}
		}
		branches.addFirst(new Branch(TRUNK, null, List.copyOf(trunk)));

		Map<String, Integer> measures = geometry.measures();
		measures.put("clearance", tree.crownBase());
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream().sorted()
				.toList()), geometry.attachments(), null, Geometry.frozen(measures));
	}

	private static void leader(Geometry geometry, int x, int y, int z, String needles, List<Integer> trunk,
			List<Integer> foliage) {
		int leader = geometry.add(x, y, z, needles, Orientation.NONE, TRUNK, null);
		trunk.add(leader);
		foliage.add(leader);
	}

	/** Bends the leader's end over to one side; each block further out hangs one lower. */
	private static void nod(Geometry geometry, ConiferProportions tree, int blocks, String needles,
			List<Integer> trunk, List<Integer> foliage) {
		int y = tree.height() - 1;
		for (int out = 1; out <= blocks; out++, y--) {
			leader(geometry, tree.nod.dx * out, y, tree.nod.dz * out, needles, trunk, foliage);
			if (out < blocks) {
				leader(geometry, tree.nod.dx * out, y - 1, tree.nod.dz * out, needles, trunk, foliage);
			}
		}
	}

	/** Lays needles over a bough's wood, once every tier has its place; next to the trunk its tiers cover it. */
	private static void coverWood(Geometry geometry, Fan fan, String needles) {
		for (int index : fan.wood) {
			Block log = geometry.block(index);
			if (Math.abs(log.x()) + Math.abs(log.z()) > 1 && !geometry.occupied(log.x(), log.y() + 1, log.z())) {
				fan.blocks.add(geometry.add(log.x(), log.y() + 1, log.z(), needles, Orientation.NONE, fan.id, null));
			}
		}
	}

	/** Puts needles on the four sides of the trunk's column at a height. */
	private static void collar(Geometry geometry, int y, String needles, List<Integer> trunk, List<Integer> foliage) {
		for (Face face : Face.HORIZONTAL) {
			int needle = geometry.add(face.dx, y, face.dz, needles, Orientation.NONE, TRUNK, null);
			if (needle >= 0) {
				trunk.add(needle);
				foliage.add(needle);
			}
		}
	}

	/**
	 * Grow all spines before widening the fans so a neighbour cannot take a bough's centre line.
	 * Each of the four blocks beside the trunk starts the bough nearest in angle, so every block has a face-connected
	 * path through its own fan to the trunk. A bough that gets none of them keeps its identity but shows nothing.
	 */
	private static void addTier(Geometry geometry, Definition definition, ConiferParameters p, ConiferProportions tree,
			ConiferProportions.Tier tier, List<Fan> fans) {
		String role = definition.role("needles");
		int y = tier.y();
		Map<ConiferProportions.Bough, List<int[]>> roots = new HashMap<>();
		for (Face face : Face.HORIZONTAL) {
			ConiferProportions.Bough bough = tier.at(face, p.ownRoots());
			if (bough != null) {
				roots.computeIfAbsent(bough, key -> new ArrayList<>()).add(new int[] {face.dx * tree.out(face, y),
						face.dz * tree.out(face, y)});
			}
		}
		for (Fan fan : fans) {
			grow(geometry, fan, roots.getOrDefault(fan.bough, List.of()), y, definition, false);
		}
		for (Fan fan : fans) {
			grow(geometry, fan, List.copyOf(fan.cells), y, definition, true);
		}
		for (Fan fan : fans) {
			if (fan.lift && fan.length >= LONG && !fan.cells.isEmpty()) {
				int[] tip = null;
				for (int[] cell : fan.cells) {
					if (tip == null || fan.along(cell[0], cell[1]) > fan.along(tip[0], tip[1])) {
						tip = cell;
					}
				}
				for (int up = 1; up <= p.tipLift() && !geometry.occupied(tip[0], tip[2] + up, tip[1]); up++) {
					fan.blocks.add(geometry.add(tip[0], tip[2] + up, tip[1], role, Orientation.NONE, fan.id,
							null));
				}
			}
		}
		for (Fan fan : fans) {
			droop(geometry, fan, role);
		}
	}

	/** Hang a long drooping fan's outer edge: the tip by the full droop, each block further in by one less. */
	private static void droop(Geometry geometry, Fan fan, String role) {
		if (fan.droop == 0 || fan.length < LONG) {
			return;
		}
		for (int[] cell : fan.cells) {
			int hang = fan.droop - (int) (fan.length - fan.along(cell[0], cell[1]));
			for (int y = cell[2] - 1; y >= Math.max(0, cell[2] - hang) && !geometry.occupied(cell[0], y, cell[1]); y--) {
				fan.blocks.add(geometry.add(cell[0], y, cell[1], role, Orientation.NONE, fan.id, null));
			}
		}
	}

	/**
	 * Grow from the trunk faces first, then from the spine through the rest of the fan. A sloping fan steps up or down
	 * on its way out, with a block at both heights where it steps.
	 */
	private static void grow(Geometry geometry, Fan fan, List<int[]> starts, int y, Definition definition,
			boolean widening) {
		ArrayDeque<int[]> open = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		for (int[] start : starts) {
			seen.add(Geometry.key(start[0], 0, start[1]));
			if (widening) {
				open.add(start);
			} else if (!geometry.occupied(start[0], y, start[1])) {
				open.add(place(geometry, fan, start[0], y, start[1], definition, widening));
			}
		}
		while (!open.isEmpty()) {
			int[] cell = open.poll();
			for (Face face : Face.HORIZONTAL) {
				int x = cell[0] + face.dx, z = cell[1] + face.dz;
				if (!seen.add(Geometry.key(x, 0, z)) || geometry.occupied(x, cell[2], z)) {
					continue;
				}
				if (fan.fits(x, z, widening ? fan.wide : NARROW)) {
					open.add(place(geometry, fan, x, cell[2], z, definition, widening));
				}
			}
		}
	}

	/**
	 * Places a column of a fan, reached at a height, and returns it as {x, z, height at which the fan goes on}: logs on
	 * the inner part of its spine where the bough has wood, needles elsewhere.
	 */
	private static int[] place(Geometry geometry, Fan fan, int x, int y, int z, Definition definition,
			boolean widening) {
		boolean wood = !widening && fan.along(x, z) <= fan.bough.wood();
		int level = Math.max(0, y + Integer.signum(fan.rise(x, z) - (y - fan.root)));
		if (geometry.occupied(x, level, z)) {
			level = y;
		}
		for (int at = Math.min(y, level); at <= Math.max(y, level); at++) {
			int block = wood ? geometry.add(x, at, z, definition.role("branch"), fan.grain, fan.id,
					definition.role("surface"))
					: geometry.add(x, at, z, definition.role("needles"), Orientation.NONE, fan.id, null);
			fan.blocks.add(block);
			if (wood) {
				fan.wood.add(block);
			}
		}
		int[] cell = {x, z, level};
		fan.cells.add(cell);
		return cell;
	}

	/** The angle between two directions, in [0, pi]. */
	static double angleBetween(double a, double b) {
		return Math.abs(Math.IEEEremainder(a - b, TAU));
	}

	/** A bough's fan of needles as it grows. */
	private static final class Fan {
		/** The height at which it leaves the trunk. */
		final int root;
		/** Blocks from the origin's column to where it starts, level with its root. */
		final int out;
		final ConiferProportions.Bough bough;
		final String id;
		final double length;
		final boolean lift;
		final double wide;
		/** Blocks its outer edge hangs. */
		final int droop;
		/** Its block indices as they are placed. */
		final List<Integer> blocks = new ArrayList<>();
		/** Its columns {x, z, height} as they are placed, without what its tip lifts or hangs. */
		final List<int[]> cells = new ArrayList<>();
		/** Those of the blocks that are wood, and the way its grain runs. */
		final List<Integer> wood = new ArrayList<>();
		final Orientation grain;
		private final double ux;
		private final double uz;

		Fan(int root, int out, ConiferProportions.Bough bough) {
			this.root = root;
			this.out = out;
			this.bough = bough;
			id = "b" + bough.tier() + "." + bough.slot();
			length = bough.length();
			lift = bough.lift();
			wide = bough.halfWidth();
			droop = bough.droop();
			ux = StrictMath.cos(bough.angle());
			uz = StrictMath.sin(bough.angle());
			grain = Math.abs(ux) > Math.abs(uz) ? Orientation.X : Orientation.Z;
		}

		double along(int x, int z) {
			return x * ux + z * uz;
		}

		private double across(int x, int z) {
			return Math.abs(z * ux - x * uz);
		}

		/** Blocks the fan has climbed, or fallen if negative, by a column. */
		int rise(int x, int z) {
			return (int) Math.round(bough.slope() * Math.max(0, along(x, z) - out));
		}

		boolean fits(int x, int z, double halfWidth) {
			// Leave all four trunk faces to their assigned boughs.
			return Math.abs(x) + Math.abs(z) > 1 && x * x + z * z <= length * length
					&& along(x, z) > 0 && across(x, z) <= halfWidth;
		}
	}
}
