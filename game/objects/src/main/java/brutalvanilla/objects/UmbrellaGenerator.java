package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Umbrella trees ({@code tree}, {@code umbrella}): a leaning trunk that forks into a few limbs, each carrying a flat
 * plate of leaves at its end. The old tree's skeleton is drawn once per seed, and a younger tree shows the part of it
 * below its height, so growing keeps the trunk and every limb; the plates sit on the grown tips.
 */
final class UmbrellaGenerator {
	/** How far a limb strays from its slot's angle, in slots. */
	private static final double JITTER = 0.15;
	/** How far along its limb a spur leaves it. */
	private static final double SPUR_AT = 0.55;
	/** A spur's turn away from its limb, in radians. */
	private static final double SPUR_TURN = 0.9;
	/** A spur's reach and plate as fractions of its limb's. */
	private static final double SPUR_SCALE = 0.45;
	/** Blocks a spur climbs. */
	private static final int SPUR_RISE = 2;

	private UmbrellaGenerator() {
	}

	static GeneratedObject generate(Definition definition, UmbrellaParameters p, GenerationRequest request,
			double age) {
		long seed = request.seed();
		double standReach = p.stands().get(stand(p, request));
		Rng proportions = Rng.of(seed, "proportions");
		double heightScale = proportions.range(0.9, 1.12);
		double radiusScale = proportions.range(0.9, 1.1);
		int height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		int oldHeight = (int) Math.max(3, Math.round(p.height().at(1) * heightScale));
		double radius = p.radius().at(age) * radiusScale;
		// The highest log; the plate on it reaches one block higher.
		int front = height - 2;

		Geometry geometry = new Geometry();
		String wood = definition.role("trunk");
		String surface = definition.role("surface");
		String leaves = definition.role("leaves");
		List<Branch> branches = new ArrayList<>();
		List<Integer> foliage = new ArrayList<>();
		if (front < 0) {
			int shoot = geometry.add(0, 0, 0, leaves, Orientation.NONE, TreeGenerator.TRUNK, null);
			branches.add(new Branch(TreeGenerator.TRUNK, null, List.of(shoot)));
			return result(request, geometry, branches, List.of(shoot));
		}

		Rng trunkRng = Rng.of(seed, "trunk");
		double leanAngle = trunkRng.nextDouble() * TreeGenerator.TAU;
		double lean = trunkRng.range(p.lean());
		int fork = (int) Math.clamp(Math.round(oldHeight * trunkRng.range(p.fork())), 1, oldHeight - 3);
		List<int[]> trunkPath = trunk(lean, leanAngle, fork);
		int[] forkCell = trunkPath.getLast();

		List<Limb> limbs = limbs(p, seed, forkCell, oldHeight - 2, radiusScale * p.radius().at(1) * standReach,
				age >= p.spurAge());

		List<Integer> trunkBlocks = new ArrayList<>();
		int[] trunkTip = null;
		for (int[] cell : trunkPath) {
			// A sideways step shows once the trunk rises above it, so no knee sits right under a young plate.
			if (cell[1] < front || cell[1] == front && cell[3] == 0) {
				trunkBlocks.add(geometry.add(cell[0], cell[1], cell[2], wood, Orientation.Y, TreeGenerator.TRUNK,
						surface));
				trunkTip = cell;
			}
		}
		List<Tip> tips = new ArrayList<>();
		if (front < fork) {
			tips.add(new Tip(TreeGenerator.TRUNK, trunkTip, trunkBlocks, 1, Rng.of(seed, "plate", -1)));
		}
		for (Limb limb : limbs) {
			int[] tip = null;
			for (int[] cell : limb.path) {
				if (cell[1] > front) {
					break;
				}
				int index = geometry.add(cell[0], cell[1], cell[2], wood, limb.orientation, limb.id, surface);
				if (index >= 0) {
					limb.blocks.add(index);
				}
				tip = cell;
			}
			if (tip != null) {
				tips.add(new Tip(limb.id, tip, limb.blocks, limb.plateScale, Rng.of(seed, "plate " + limb.id)));
			}
		}
		for (Tip tip : tips) {
			plate(geometry, p, tip, radius, leaves, foliage);
		}

		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunkBlocks)));
		for (Limb limb : limbs) {
			branches.add(new Branch(limb.id, limb.parent, List.copyOf(limb.blocks)));
		}
		return result(request, geometry, branches, foliage);
	}

	private static GeneratedObject result(GenerationRequest request, Geometry geometry, List<Branch> branches,
			List<Integer> foliage) {
		Map<String, Integer> measures = geometry.measures();
		measures.put("clearance", foliage.stream().mapToInt(index -> geometry.block(index).y()).min().orElse(0));
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream().sorted()
				.toList()), geometry.attachments(), null, Geometry.frozen(measures));
	}

	/** The stand the environment names, {@code open} if none. */
	private static String stand(UmbrellaParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "an umbrella tree reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(TreeGenerator.STAND, UmbrellaParameters.OPEN);
		if (!p.stands().containsKey(stand)) {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ p.stands().keySet().stream().sorted().toList(), Fields.at("environment", TreeGenerator.STAND));
		}
		return stand;
	}

	/**
	 * The leaning trunk from the ground to the fork, face to face: where the lean moves the column over, it steps
	 * sideways before it rises (cells {@code [x, y, z, step]}, step 1 for a sideways step). It stands upright at the foot and bends over towards the fork. Each cell depends only
	 * on its height and the fork, so a taller tree keeps the shorter one's trunk.
	 */
	private static List<int[]> trunk(double lean, double angle, int fork) {
		List<int[]> path = new ArrayList<>();
		int x = 0;
		int z = 0;
		path.add(new int[] {0, 0, 0, 0});
		for (int y = 1; y <= fork; y++) {
			double offset = lean * y * y / fork;
			int nx = (int) Math.round(offset * StrictMath.cos(angle));
			int nz = (int) Math.round(offset * StrictMath.sin(angle));
			if (nx != x) {
				x = nx;
				path.add(new int[] {x, y - 1, z, 1});
			}
			if (nz != z) {
				z = nz;
				path.add(new int[] {x, y - 1, z, 1});
			}
			path.add(new int[] {x, y, z, 0});
		}
		return path;
	}

	/**
	 * The old tree's limbs: each leaves the fork sideways through its own trunk face and climbs in a face-connected
	 * stair to its end under the canopy top. A leader climbs from the top of the fork to the canopy's centre, and an
	 * old limb may send a spur sideways from its middle to a small plate of its own.
	 */
	private static List<Limb> limbs(UmbrellaParameters p, long seed, int[] fork, int top, double oldRadius,
			boolean spurs) {
		int count = Rng.of(seed, "limbs").range(p.limbs());
		double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
		List<Face> free = new ArrayList<>(List.of(Face.HORIZONTAL));
		List<Limb> limbs = new ArrayList<>();
		for (int slot = 0; slot < count; slot++) {
			Rng rng = Rng.of(seed, "limb", slot);
			double angle = rotation + (slot + rng.range(-JITTER, JITTER)) * TreeGenerator.TAU / count;
			double reach = Math.max(1, rng.range(p.reach()) * oldRadius);
			int endY = Math.max(fork[1] + 1, top - rng.range(p.drop()));
			Face start = free.getFirst();
			for (Face face : free) {
				if (TreeGenerator.angleBetween(StrictMath.atan2(face.dz, face.dx), angle) < TreeGenerator
						.angleBetween(StrictMath.atan2(start.dz, start.dx), angle)) {
					start = face;
				}
			}
			free.remove(start);
			int[] from = {fork[0] + start.dx, fork[1], fork[2] + start.dz};
			int[] to = {(int) Math.round(fork[0] + reach * StrictMath.cos(angle)), endY,
					(int) Math.round(fork[2] + reach * StrictMath.sin(angle))};
			List<int[]> path = stair(from, to);
			String id = "b0." + slot;
			limbs.add(new Limb(id, TreeGenerator.TRUNK, path, orientation(from, to), 1));
			if (spurs && rng.chance(p.spurChance())) {
				double turn = rng.chance(0.5) ? SPUR_TURN : -SPUR_TURN;
				int[] base = path.get((int) Math.round(SPUR_AT * (path.size() - 1)));
				int[] spurTo = {(int) Math.round(base[0] + SPUR_SCALE * reach * StrictMath.cos(angle + turn)),
						base[1] + SPUR_RISE,
						(int) Math.round(base[2] + SPUR_SCALE * reach * StrictMath.sin(angle + turn))};
				List<int[]> spur = stair(base, spurTo);
				limbs.add(new Limb("b1." + slot, id, spur.subList(1, spur.size()), orientation(base, spurTo),
						SPUR_SCALE));
			}
		}
		if (p.leader()) {
			int[] from = {fork[0], fork[1] + 1, fork[2]};
			int[] to = {fork[0], Math.max(from[1], top), fork[2]};
			limbs.add(new Limb("b0." + count, TreeGenerator.TRUNK, stair(from, to), Orientation.Y, 1));
		}
		return limbs;
	}

	/** A face-connected path from one cell to another, each step along the axis furthest behind the straight line. */
	private static List<int[]> stair(int[] from, int[] to) {
		int[] delta = {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
		int[] done = new int[3];
		int[] cell = from.clone();
		List<int[]> path = new ArrayList<>();
		path.add(cell.clone());
		int steps = Math.abs(delta[0]) + Math.abs(delta[1]) + Math.abs(delta[2]);
		for (int step = 0; step < steps; step++) {
			int axis = -1;
			double behind = Double.MAX_VALUE;
			// Rising first on a tie lifts the limb off the fork before it reaches out.
			for (int a : new int[] {1, 0, 2}) {
				int length = Math.abs(delta[a]);
				if (done[a] < length && (done[a] + 0.5) / length < behind) {
					behind = (done[a] + 0.5) / length;
					axis = a;
				}
			}
			done[axis]++;
			cell[axis] += Integer.signum(delta[axis]);
			path.add(cell.clone());
		}
		return path;
	}

	/** The log axis of a limb: upright when it climbs at least as much as it reaches. */
	private static Orientation orientation(int[] from, int[] to) {
		int dx = Math.abs(to[0] - from[0]);
		int dy = to[1] - from[1];
		int dz = Math.abs(to[2] - from[2]);
		if (dy >= Math.max(dx, dz)) {
			return Orientation.Y;
		}
		return dx >= dz ? Orientation.X : Orientation.Z;
	}

	/**
	 * A flat plate of leaves on a tip: its top layer one block above the tip, each lower layer wider by the dome, no
	 * more layers than the plate's radius allows. The widest layer's edge draws in and out in a few broad lobes, so the
	 * plate reads as one mass with a ragged outline.
	 */
	private static void plate(Geometry geometry, UmbrellaParameters p, Tip tip, double radius,
			String leaves, List<Integer> foliage) {
		int drawn = tip.rng.range(p.thickness());
		double plateRadius = Math.max(0.5, radius * tip.scale * tip.rng.range(p.size()));
		// A small plate stays one layer thin rather than piling up into a knob.
		int thickness = Math.min(drawn, Math.max(1, (int) (plateRadius - 0.5)));
		int reach = (int) Math.ceil(plateRadius);
		double phase2 = tip.rng.nextDouble() * TreeGenerator.TAU;
		double phase3 = tip.rng.nextDouble() * TreeGenerator.TAU;
		for (int layer = 0; layer < thickness; layer++) {
			int y = tip.cell[1] + 1 - layer;
			double r = Math.max(0.5, plateRadius - (thickness - 1 - layer) * p.dome());
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					double angle = StrictMath.atan2(dz, dx);
					double lobes = (StrictMath.cos(2 * angle + phase2) + StrictMath.cos(3 * angle + phase3)) / 2;
					// Only the widest layer is lobed; the layers above stay round so the dome does not break up.
					double cut = layer == thickness - 1 ? p.ragged() * (0.5 + 0.5 * lobes) : 0;
					double edge = Math.max(0.5, r * (1 - cut));
					if (dx * dx + dz * dz > edge * edge) {
						continue;
					}
					int index = geometry.add(tip.cell[0] + dx, y, tip.cell[2] + dz, leaves, Orientation.NONE,
							tip.branch, null);
					if (index >= 0) {
						tip.blocks.add(index);
						foliage.add(index);
					}
				}
			}
		}
	}

	private static final class Limb {
		final String id;
		final String parent;
		final List<int[]> path;
		final Orientation orientation;
		/** Its plate's size as a fraction of a full plate. */
		final double plateScale;
		final List<Integer> blocks = new ArrayList<>();

		Limb(String id, String parent, List<int[]> path, Orientation orientation, double plateScale) {
			this.id = id;
			this.parent = parent;
			this.path = path;
			this.orientation = orientation;
			this.plateScale = plateScale;
		}
	}

	/** A grown end that carries a plate, with the block list of the branch the plate's leaves join. */
	private record Tip(String branch, int[] cell, List<Integer> blocks, double scale, Rng rng) {
	}
}
