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
		if (p.nod() > 0 && tree.shoot == null && tree.boughsShow()) {
			nod(geometry, tree, p.nod(), needles, trunk, foliage);
		}
		List<Fan> boughs = new ArrayList<>();
		for (ConiferProportions.Tier tier : tree.tiers()) {
			List<Fan> fans = tier.boughs().stream().map(Fan::new).toList();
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
				collar(geometry, y, needles, trunk, foliage);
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
			List<int[]> cells = new ArrayList<>();
			for (int index : fan.blocks) {
				Block block = geometry.block(index);
				cells.add(new int[] {block.x(), block.z()});
			}
			grow(geometry, fan, cells, y, definition, true);
		}
		for (Fan fan : fans) {
			if (fan.lift && fan.length >= LONG && !fan.blocks.isEmpty()) {
				Block tip = null;
				for (int index : fan.blocks) {
					Block block = geometry.block(index);
					if (tip == null || fan.along(block.x(), block.z()) > fan.along(tip.x(), tip.z())) {
						tip = block;
					}
				}
				for (int up = 1; up <= p.tipLift() && !geometry.occupied(tip.x(), y + up, tip.z()); up++) {
					fan.blocks.add(geometry.add(tip.x(), y + up, tip.z(), role, Orientation.NONE, fan.id,
							null));
				}
			}
		}
		for (Fan fan : fans) {
			droop(geometry, fan, y, role);
		}
	}

	/** Hang a long drooping fan's outer edge: the tip by the full droop, each block further in by one less. */
	private static void droop(Geometry geometry, Fan fan, int y, String role) {
		if (fan.droop == 0 || fan.length < LONG) {
			return;
		}
		for (int index : List.copyOf(fan.blocks)) {
			Block block = geometry.block(index);
			int hang = block.y() != y ? 0 : fan.droop - (int) (fan.length - fan.along(block.x(), block.z()));
			for (int down = 1; down <= hang && y - down >= 0 && !geometry.occupied(block.x(), y - down, block.z()); down++) {
				fan.blocks.add(geometry.add(block.x(), y - down, block.z(), role, Orientation.NONE, fan.id,
						null));
			}
		}
	}

	/**
	 * Grow from the trunk faces first, then from the spine through the rest of the fan. */
	private static void grow(Geometry geometry, Fan fan, List<int[]> starts, int y, Definition definition,
			boolean widening) {
		ArrayDeque<int[]> open = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		for (int[] start : starts) {
			seen.add(Geometry.key(start[0], 0, start[1]));
			if (widening) {
				open.add(start);
			} else if (!geometry.occupied(start[0], y, start[1])) {
				place(geometry, fan, start, y, definition, widening);
				open.add(start);
			}
		}
		while (!open.isEmpty()) {
			int[] cell = open.poll();
			for (Face face : Face.HORIZONTAL) {
				int[] next = {cell[0] + face.dx, cell[1] + face.dz};
				if (!seen.add(Geometry.key(next[0], 0, next[1])) || geometry.occupied(next[0], y, next[1])) {
					continue;
				}
				if (fan.fits(next[0], next[1], widening ? fan.wide : NARROW)) {
					place(geometry, fan, next, y, definition, widening);
					open.add(next);
				}
			}
		}
	}

	/** Places a block of a fan: a log on the inner part of its spine where the bough has wood, needles elsewhere. */
	private static void place(Geometry geometry, Fan fan, int[] cell, int y, Definition definition, boolean widening) {
		if (!widening && fan.along(cell[0], cell[1]) <= fan.bough.wood()) {
			int log = geometry.add(cell[0], y, cell[1], definition.role("branch"), fan.grain, fan.id,
					definition.role("surface"));
			fan.blocks.add(log);
			fan.wood.add(log);
		} else {
			fan.blocks.add(geometry.add(cell[0], y, cell[1], definition.role("needles"), Orientation.NONE, fan.id,
					null));
		}
	}

	/** The angle between two directions, in [0, pi]. */
	static double angleBetween(double a, double b) {
		return Math.abs(Math.IEEEremainder(a - b, TAU));
	}

	/** A bough's fan of needles as it grows. */
	private static final class Fan {
		final ConiferProportions.Bough bough;
		final String id;
		final double length;
		final boolean lift;
		final double wide;
		/** Blocks its outer edge hangs. */
		final int droop;
		/** Its block indices as they are placed. */
		final List<Integer> blocks = new ArrayList<>();
		/** Those of them that are wood, and the way its grain runs. */
		final List<Integer> wood = new ArrayList<>();
		final Orientation grain;
		private final double ux;
		private final double uz;

		Fan(ConiferProportions.Bough bough) {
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

		boolean fits(int x, int z, double halfWidth) {
			// Leave all four trunk faces to their assigned boughs.
			return Math.abs(x) + Math.abs(z) > 1 && x * x + z * z <= length * length
					&& along(x, z) > 0 && across(x, z) <= halfWidth;
		}
	}
}
