package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Umbrella trees ({@code tree}, {@code umbrella}): a short leaning trunk forks low into limbs that fan up and out
 * under one thin, nearly round disc of leaves, high enough that the fan of limbs shows below it. The old tree's skeleton is drawn once per seed, and a younger tree shows
 * the part of it below its height, so growing keeps the trunk and every limb; the disc is laid over the grown tips.
 */
final class UmbrellaGenerator {
	/** How far a limb strays from its slot's angle, in slots. */
	private static final double JITTER = 0.15;
	/** Where along its limb a twig forks off, as a share of the limb's length from the fork. */
	private static final double TWIG_FROM = 0.55;
	/** Where a twig ends, as a share of the old disc radius from the fork. */
	private static final double TWIG_REACH = 0.72;
	/** A twig's turn away from its limb, as a share of the angle between neighbouring limbs. */
	private static final double TWIG_TURN = 0.35;
	/** Blocks the disc reaches past the mean distance of the grown tips from its centre. */
	private static final double MARGIN = 1.5;
	/** The disc radius from which the disc is two layers thick inside a one-layer rim. */
	private static final double TWO_LAYERS_FROM = 2.5;
	/** The disc radius from which a smaller third layer lies on top. */
	private static final double CREST_FROM = 6;
	/** How far the third layer's centre lies from the disc's, as a share of the disc's radius. */
	private static final Range CREST_OFFSET = new Range(0.2, 0.35);
	/** How far the third layer's edge strays in and out, as a share of its radius. */
	private static final double CREST_UNEVEN = 0.35;
	/** The disc radius from which leaf pads hang along the limbs' upper ends, below the disc. */
	private static final double PADS_FROM = 5;
	/** The reach of a pad around its limb in the layer just under the disc, and in the layer below that. */
	private static final double[] PAD_REACH = {1.5, 1};
	/** How far the pads stay inside the rim, in blocks. */
	private static final double PAD_CLEAR = 2.5;
	/** The disc radius at which its bays reach their full depth and leaves begin to hang from its rim. */
	private static final double FULL_BAYS_FROM = 6;

	private UmbrellaGenerator() {
	}

	static GeneratedObject generate(Definition definition, UmbrellaParameters p, GenerationRequest request,
			double age) {
		long seed = request.seed();
		double standReach = p.stands().get(stand(p, request));
		Rng proportions = Rng.of(seed, "proportions");
		double heightScale = proportions.range(0.95, 1.08);
		double radiusScale = proportions.range(0.9, 1.1);
		int height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		int oldHeight = (int) Math.max(4, Math.round(p.height().at(1) * heightScale));
		double radius = p.radius().at(age) * radiusScale * standReach;
		double oldRadius = p.radius().at(1) * radiusScale * standReach;
		// The disc's underside rests on the highest log, and its two layers (or a small tuft and its cap) reach the top
		// of the tree; the third layer of a broad disc rises a block above it.
		int front = height - 3;
		int oldFront = oldHeight - 3;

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
		int fork = (int) Math.clamp(Math.round(oldHeight * trunkRng.range(p.fork())), 1, Math.max(1, oldFront - 2));
		List<int[]> trunkPath = trunk(lean, leanAngle, fork);
		int[] forkCell = trunkPath.getLast();
		List<Limb> limbs = limbs(p, seed, forkCell, oldFront, oldRadius);

		List<Integer> trunkBlocks = new ArrayList<>();
		int[] trunkTip = null;
		for (int[] cell : trunkPath) {
			// A sideways step shows once the trunk rises above it, so no knee sits right under a young disc.
			if (cell[1] < front || cell[1] == front && cell[3] == 0) {
				trunkBlocks.add(geometry.add(cell[0], cell[1], cell[2], wood, Orientation.Y, TreeGenerator.TRUNK,
						surface));
				trunkTip = cell;
			}
		}
		List<Tip> tips = new ArrayList<>();
		List<Tip> twigTips = new ArrayList<>();
		List<int[]> upper = new ArrayList<>();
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
				if (cell[1] > front - PAD_REACH.length) {
					upper.add(cell);
				}
				tip = cell;
			}
			if (tip != null) {
				(limb.twig ? twigTips : tips).add(new Tip(limb.id, tip, limb.blocks));
			}
		}
		if (tips.isEmpty()) {
			tips.add(new Tip(TreeGenerator.TRUNK, trunkTip, trunkBlocks));
		}
		disc(geometry, p, seed, forkCell, tips, twigTips, upper, radius, front + 1, leaves, foliage);

		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunkBlocks)));
		for (Limb limb : limbs) {
			branches.add(new Branch(limb.id, limb.parent, List.copyOf(limb.blocks)));
		}
		return result(request, geometry, branches, foliage);
	}

	/** The disc's layers inside its rim: one for a small tuft, which gets a cap instead, two from a moderate radius. */
	private static int layers(double radius) {
		return radius >= TWO_LAYERS_FROM ? 2 : 1;
	}

	private static GeneratedObject result(GenerationRequest request, Geometry geometry, List<Branch> branches,
			List<Integer> foliage) {
		Map<String, Integer> measures = geometry.measures();
		measures.put("clearance", foliage.stream().mapToInt(index -> geometry.block(index).y()).min().orElse(0));
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream().sorted()
				.toList()), geometry.attachments(), null, Geometry.frozen(measures));
	}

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
	 * sideways before it rises (cells {@code [x, y, z, step]}, step 1 for a sideways step). It stands upright at the
	 * foot and bends over towards the fork. Each cell depends only on its height and the fork, so a taller tree keeps
	 * the shorter one's trunk.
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
	 * The old tree's limbs, spread evenly around the fork: each climbs in a face-connected stair to its end under the
	 * disc and forks once in its outer half, where a twig turns off to one side and climbs to the disc as well.
	 */
	private static List<Limb> limbs(UmbrellaParameters p, long seed, int[] fork, int top, double oldRadius) {
		int count = Rng.of(seed, "limbs").range(p.limbs());
		double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
		List<Limb> limbs = new ArrayList<>();
		List<Limb> twigs = new ArrayList<>();
		for (int slot = 0; slot < count; slot++) {
			Rng rng = Rng.of(seed, "limb", slot);
			double angle = rotation + (slot + rng.range(-JITTER, JITTER)) * TreeGenerator.TAU / count;
			double reach = Math.max(1, rng.range(p.reach()) * oldRadius);
			int[] end = toward(fork, angle, reach, Math.max(fork[1] + 2, top));
			String id = "b0." + slot;
			// Every limb rises a block off the fork before it leans out, so the limbs fan from one crotch.
			int[] crotch = {fork[0], fork[1] + 1, fork[2]};
			List<int[]> path = new ArrayList<>(List.of(crotch));
			path.addAll(path(crotch, end));
			limbs.add(new Limb(id, TreeGenerator.TRUNK, path, orientation(fork, end), false));
			int[] start = path.get((int) (path.size() * TWIG_FROM));
			double turn = (rng.chance(0.5) ? 1 : -1) * TWIG_TURN * TreeGenerator.TAU / count;
			int[] twigEnd = toward(fork, angle + turn, TWIG_REACH * oldRadius, end[1]);
			twigs.add(new Limb("b1." + slot, id, path(start, twigEnd), orientation(start, twigEnd), true));
		}
		limbs.addAll(twigs);
		return limbs;
	}

	private static int[] toward(int[] from, double angle, double distance, int y) {
		return new int[] {(int) Math.round(from[0] + distance * StrictMath.cos(angle)), y,
				(int) Math.round(from[2] + distance * StrictMath.sin(angle))};
	}

	/** The stair from one cell to another without its first cell, which belongs to the branch it leaves. */
	private static List<int[]> path(int[] from, int[] to) {
		List<int[]> stair = stair(from, to);
		return stair.subList(1, stair.size());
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
	 * One disc of leaves over the grown tips, its underside flat on {@code underside}. It is centred on the tips,
	 * pulled towards the fork, and reaches a little past them, at least to the radius by age. The rim is round with
	 * a few shallow bays, thins to one layer and has, here and there, a single hanging leaf; inside it the disc is two
	 * layers thick, and a broad one has a smaller, uneven third layer off its centre. A small tuft is one layer with a cap. Under a broad disc, pads of
	 * leaves hang along the limbs' upper ends, narrower lower down and clear of the rim, so the crown's underside
	 * steps down towards the fork. Each leaf joins the branch of the nearest tip.
	 */
	private static void disc(Geometry geometry, UmbrellaParameters p, long seed, int[] fork, List<Tip> tips,
			List<Tip> twigTips, List<int[]> upper, double radius, int underside, String leaves,
			List<Integer> foliage) {
		double sumX = 0;
		double sumZ = 0;
		for (Tip tip : tips) {
			sumX += tip.cell[0];
			sumZ += tip.cell[2];
		}
		double anchorX = tips.size() == 1 ? tips.getFirst().cell[0] : fork[0];
		double anchorZ = tips.size() == 1 ? tips.getFirst().cell[2] : fork[2];
		double centreX = anchorX + (sumX / tips.size() - anchorX) * (1 - p.pull());
		double centreZ = anchorZ + (sumZ / tips.size() - anchorZ) * (1 - p.pull());
		double reach = 0;
		for (Tip tip : tips) {
			reach += Math.hypot(tip.cell[0] - centreX, tip.cell[2] - centreZ) / tips.size();
		}
		double discRadius = Math.max(radius, tips.size() == 1 ? 0 : reach + MARGIN);

		Rng rng = Rng.of(seed, "disc");
		double[] phases = {rng.nextDouble() * TreeGenerator.TAU, rng.nextDouble() * TreeGenerator.TAU,
				rng.nextDouble() * TreeGenerator.TAU};
		double bays = p.bays() * Math.min(1, discRadius / FULL_BAYS_FROM);
		int base = layers(discRadius);
		Crest crest = discRadius < CREST_FROM ? null : Crest.of(p, seed, centreX, centreZ, discRadius);
		List<Tip> all = new ArrayList<>(tips);
		all.addAll(twigTips);
		int span = (int) Math.ceil(discRadius) + 1;
		int originX = (int) Math.round(centreX);
		int originZ = (int) Math.round(centreZ);
		for (int x = originX - span; x <= originX + span; x++) {
			for (int z = originZ - span; z <= originZ + span; z++) {
				double dx = x - centreX;
				double dz = z - centreZ;
				double distance = Math.hypot(dx, dz);
				double angle = StrictMath.atan2(dz, dx);
				double wave = (StrictMath.cos(5 * angle + phases[0]) + StrictMath.cos(7 * angle + phases[1])
						+ StrictMath.cos(11 * angle + phases[2])) / 3;
				// Only the crests of the wave cut in, so the rim stays round between a few shallow bays.
				double edge = discRadius - bays * Math.max(0, (wave - 0.2) / 0.8);
				// A bay never bares a grown end.
				if (distance > edge && !overTip(all, x, z)) {
					continue;
				}
				Tip owner = nearest(all, x, z);
				// The outermost ring is a single layer, so the rim reads thin.
				boolean rim = base > 1 && distance > edge - 1;
				int layers = rim ? 1 : base + (crest != null && crest.covers(x, z) ? 1 : 0);
				for (int y = underside; y < underside + layers; y++) {
					leaf(geometry, owner, x, y, z, leaves, foliage);
				}
				if (base == 1 && distance < 1) {
					leaf(geometry, owner, x, underside + 1, z, leaves, foliage);
				}
				for (int depth = 1; discRadius >= PADS_FROM && depth <= PAD_REACH.length; depth++) {
					if (distance < edge - PAD_CLEAR && padded(upper, x, underside - depth, z, PAD_REACH[depth - 1])) {
						leaf(geometry, owner, x, underside - depth, z, leaves, foliage);
					}
				}
				if (discRadius >= FULL_BAYS_FROM && distance > edge - 1
						&& Rng.of(seed, "hang", x, z).chance(p.hang())) {
					leaf(geometry, owner, x, underside - 1, z, leaves, foliage);
				}
			}
		}
	}

	private static boolean overTip(List<Tip> tips, int x, int z) {
		for (Tip tip : tips) {
			if (tip.cell[0] == x && tip.cell[2] == z) {
				return true;
			}
		}
		return false;
	}

	private static boolean padded(List<int[]> upper, int x, int y, int z, double reach) {
		for (int[] cell : upper) {
			if (cell[1] == y && Math.hypot(x - cell[0], z - cell[2]) <= reach) {
				return true;
			}
		}
		return false;
	}

	/** The third layer on a broad disc: one patch with an edge of two and three uneven waves. */
	private record Crest(double x, double z, double radius, double two, double three) {
		static Crest of(UmbrellaParameters p, long seed, double centreX, double centreZ, double discRadius) {
			Rng rng = Rng.of(seed, "crest");
			double radius = discRadius * rng.range(p.crest());
			double offset = discRadius * rng.range(CREST_OFFSET);
			double angle = rng.nextDouble() * TreeGenerator.TAU;
			return new Crest(centreX + offset * StrictMath.cos(angle), centreZ + offset * StrictMath.sin(angle), radius,
					rng.nextDouble() * TreeGenerator.TAU, rng.nextDouble() * TreeGenerator.TAU);
		}

		boolean covers(int cellX, int cellZ) {
			double angle = StrictMath.atan2(cellZ - z, cellX - x);
			double wave = (StrictMath.cos(2 * angle + two) + StrictMath.cos(3 * angle + three)) / 2;
			return Math.hypot(cellX - x, cellZ - z) <= radius * (1 + CREST_UNEVEN * wave);
		}
	}

	private static Tip nearest(List<Tip> tips, int x, int z) {
		Tip best = tips.getFirst();
		long bestDistance = Long.MAX_VALUE;
		for (Tip tip : tips) {
			long dx = tip.cell[0] - x;
			long dz = tip.cell[2] - z;
			if (dx * dx + dz * dz < bestDistance) {
				bestDistance = dx * dx + dz * dz;
				best = tip;
			}
		}
		return best;
	}

	private static void leaf(Geometry geometry, Tip owner, int x, int y, int z, String leaves,
			List<Integer> foliage) {
		int index = geometry.add(x, y, z, leaves, Orientation.NONE, owner.branch, null);
		if (index >= 0) {
			owner.blocks.add(index);
			foliage.add(index);
		}
	}

	private static final class Limb {
		final String id;
		final String parent;
		final List<int[]> path;
		final Orientation orientation;
		/** Whether this is a twig forking off a limb rather than a limb from the fork. */
		final boolean twig;
		final List<Integer> blocks = new ArrayList<>();

		Limb(String id, String parent, List<int[]> path, Orientation orientation, boolean twig) {
			this.id = id;
			this.parent = parent;
			this.path = path;
			this.orientation = orientation;
			this.twig = twig;
		}
	}

	/** A grown end under the disc, with the block list of the branch its leaves join. */
	private record Tip(String branch, int[] cell, List<Integer> blocks) {
	}
}
