package brutalvanilla.objects;

import brutalvanilla.objects.TreeProportions.Clump;
import brutalvanilla.objects.UmbrellaProportions.Limb;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Umbrella trees ({@code tree}, {@code umbrella}): a short leaning trunk forks low into limbs that fan up and out
 * under one thin, nearly round disc of leaves, high enough that the fan of limbs shows below it. The old tree's
 * skeleton is drawn once per seed, and a younger tree shows the part of it below its height, so growing keeps the trunk
 * and every limb; the disc is laid over the grown tips ({@link UmbrellaProportions}).
 */
final class UmbrellaGenerator {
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
		UmbrellaProportions tree = new UmbrellaProportions(p, request, age);
		Geometry geometry = new Geometry();
		String wood = definition.role("trunk");
		String surface = definition.role("surface");
		String leaves = definition.role("leaves");
		List<Branch> branches = new ArrayList<>();
		List<Integer> foliage = new ArrayList<>();
		if (tree.shoot()) {
			int shoot = geometry.add(0, 0, 0, leaves, Orientation.NONE, TreeGenerator.TRUNK, null);
			branches.add(new Branch(TreeGenerator.TRUNK, null, List.of(shoot)));
			return result(request, geometry, branches, List.of(shoot));
		}

		Map<String, List<Integer>> owned = new HashMap<>();
		List<Integer> trunkBlocks = new ArrayList<>();
		List<int[]> trunk = tree.trunk();
		for (int[] cell : trunk) {
			trunkBlocks.add(geometry.add(cell[0], cell[1], cell[2], wood, Orientation.Y, TreeGenerator.TRUNK, surface));
		}
		owned.put(TreeGenerator.TRUNK, trunkBlocks);
		List<Limb> limbs = tree.limbs();
		List<int[]> upper = new ArrayList<>();
		List<Tip> tips = new ArrayList<>();
		for (Limb limb : limbs) {
			List<Integer> blocks = new ArrayList<>();
			for (int[] cell : limb.path()) {
				int index = geometry.add(cell[0], cell[1], cell[2], wood, limb.orientation(), limb.id(), surface);
				if (index >= 0) {
					blocks.add(index);
				}
				if (cell[1] >= tree.crownBase() - PAD_REACH.length) {
					upper.add(cell);
				}
			}
			owned.put(limb.id(), blocks);
			if (!limb.path().isEmpty()) {
				tips.add(new Tip(limb.id(), limb.path().getLast()));
			}
		}
		if (tips.isEmpty()) {
			tips.add(new Tip(TreeGenerator.TRUNK, trunk.getLast()));
		}
		disc(geometry, p, request.seed(), tree.disc(limbs), tips, upper, leaves, owned, foliage);

		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunkBlocks)));
		for (Limb limb : limbs) {
			branches.add(new Branch(limb.id(), limb.parent(), List.copyOf(owned.get(limb.id()))));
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

	/**
	 * The disc's leaves, its underside flat at the crown's base. The rim is round with a few shallow bays, thins to one
	 * layer and has, here and there, a single hanging leaf; inside it the disc is two layers thick, and a broad one has
	 * a smaller, uneven third layer off its centre. A small tuft is one layer with a cap. Under a broad disc, pads of
	 * leaves hang along the limbs' upper ends, narrower lower down and clear of the rim, so the crown's underside
	 * steps down towards the fork. Each leaf joins the branch of the nearest tip.
	 */
	private static void disc(Geometry geometry, UmbrellaParameters p, long seed, Clump disc, List<Tip> tips,
			List<int[]> upper, String leaves, Map<String, List<Integer>> owned, List<Integer> foliage) {
		double centreX = disc.x();
		double centreZ = disc.z();
		double discRadius = disc.radius();
		int underside = (int) disc.y();

		Rng rng = Rng.of(seed, "disc");
		double[] phases = {rng.nextDouble() * TreeGenerator.TAU, rng.nextDouble() * TreeGenerator.TAU,
				rng.nextDouble() * TreeGenerator.TAU};
		double bays = p.bays() * Math.min(1, discRadius / FULL_BAYS_FROM);
		int base = layers(discRadius);
		Crest crest = discRadius < CREST_FROM ? null : Crest.of(p, seed, centreX, centreZ, discRadius);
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
				if (distance > edge && !overTip(tips, x, z)) {
					continue;
				}
				String owner = nearest(tips, x, z).branch;
				// The outermost ring is a single layer, so the rim reads thin.
				boolean rim = base > 1 && distance > edge - 1;
				int layers = rim ? 1 : base + (crest != null && crest.covers(x, z) ? 1 : 0);
				for (int y = underside; y < underside + layers; y++) {
					leaf(geometry, owned, owner, x, y, z, leaves, foliage);
				}
				if (base == 1 && distance < 1) {
					leaf(geometry, owned, owner, x, underside + 1, z, leaves, foliage);
				}
				for (int depth = 1; discRadius >= PADS_FROM && depth <= PAD_REACH.length; depth++) {
					if (distance < edge - PAD_CLEAR && padded(upper, x, underside - depth, z, PAD_REACH[depth - 1])) {
						leaf(geometry, owned, owner, x, underside - depth, z, leaves, foliage);
					}
				}
				if (discRadius >= FULL_BAYS_FROM && distance > edge - 1
						&& Rng.of(seed, "hang", x, z).chance(p.hang())) {
					leaf(geometry, owned, owner, x, underside - 1, z, leaves, foliage);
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

	private static void leaf(Geometry geometry, Map<String, List<Integer>> owned, String branch, int x, int y, int z,
			String leaves, List<Integer> foliage) {
		int index = geometry.add(x, y, z, leaves, Orientation.NONE, branch, null);
		if (index >= 0) {
			owned.get(branch).add(index);
			foliage.add(index);
		}
	}

	/** A grown end under the disc and the branch whose leaves it carries. */
	private record Tip(String branch, int[] cell) {
	}
}
