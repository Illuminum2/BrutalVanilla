package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One seed's umbrella tree at one age: its trunk, limbs and twigs, and the disc over them. The old tree's skeleton is
 * drawn, and the tree shows the part of it under its disc.
 */
final class UmbrellaProportions implements TreeProportions {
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
	/** The layers the leaves take at the top of the tree: the disc's two, or a small tuft and its cap. */
	private static final int LEAVES = 2;

	private final UmbrellaParameters p;
	private final long seed;
	private final int height;
	/** The highest log, right under the disc; negative for a shoot of leaves alone. */
	private final int top;
	private final int oldTop;
	private final double radius;
	private final double oldRadius;
	/** The old tree's trunk from the ground to the fork, as {@link #oldTrunk(double, double, int)} gives it. */
	private final List<int[]> oldTrunk;

	UmbrellaProportions(UmbrellaParameters p, GenerationRequest request, double age) {
		this.p = p;
		seed = request.seed();
		double standReach = p.stands().get(stand(p, request));
		Rng proportions = Rng.of(seed, "proportions");
		double heightScale = proportions.range(0.95, 1.08);
		double radiusScale = proportions.range(0.9, 1.1);
		height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		int oldHeight = (int) Math.max(4, Math.round(p.height().at(1) * heightScale));
		top = height - LEAVES - 1;
		oldTop = oldHeight - LEAVES - 1;
		radius = p.radius().at(age) * radiusScale * standReach;
		oldRadius = p.radius().at(1) * radiusScale * standReach;
		Rng trunk = Rng.of(seed, "trunk");
		double leanAngle = trunk.nextDouble() * TreeGenerator.TAU;
		double lean = trunk.range(p.lean());
		int fork = (int) Math.clamp(Math.round(oldHeight * trunk.range(p.fork())), 1, Math.max(1, oldTop - 2));
		oldTrunk = oldTrunk(lean, leanAngle, fork);
	}

	/**
	 * A limb from the fork, or a twig forking off one, with the cells {@code [x, y, z]} of it that show; none while
	 * the tree has not reached it.
	 */
	record Limb(String id, String parent, List<int[]> path, Orientation orientation, boolean twig) {
	}

	/** A shoot too low for any wood: a single leaf block. */
	boolean shoot() {
		return top < 0;
	}

	@Override
	public int height() {
		return height;
	}

	/** The disc's underside; pads and single leaves hang a block or two below it. */
	@Override
	public int crownBase() {
		return Math.max(0, top + 1);
	}

	/** The disc, at the height of its underside. */
	@Override
	public List<Clump> crown() {
		return shoot() ? List.of() : List.of(disc(limbs()));
	}

	/** The limbs rise from the fork, so only the trunk stands on the ground. */
	@Override
	public Set<Column> foot() {
		Set<Column> foot = new HashSet<>();
		for (int[] cell : trunk()) {
			if (cell[1] == 0) {
				foot.add(new Column(cell[0], cell[2]));
			}
		}
		return foot;
	}

	/** The trunk's cells {@code [x, y, z]} that show, from the ground up. */
	List<int[]> trunk() {
		// A sideways step shows once the trunk rises above it, so no knee sits right under a young disc.
		return oldTrunk.stream().filter(cell -> cell[1] < top || cell[1] == top && cell[3] == 0)
				.toList();
	}

	/** Every limb of the old tree, then every twig, each with the part of it that shows. */
	List<Limb> limbs() {
		return oldLimbs().stream().map(limb -> new Limb(limb.id, limb.parent,
				limb.path.stream().takeWhile(cell -> cell[1] <= top).toList(), limb.orientation, limb.twig))
				.toList();
	}

	/**
	 * The disc over the limbs' grown ends: it is centred on them, pulled towards the fork, and reaches a little past
	 * them, at least to the radius by age. One end alone, a limb's or the trunk's, carries it over itself.
	 */
	Clump disc(List<Limb> limbs) {
		List<int[]> ends = limbs.stream().filter(limb -> !limb.twig && !limb.path.isEmpty())
				.map(limb -> limb.path.getLast()).toList();
		if (ends.isEmpty()) {
			ends = List.of(trunk().getLast());
		}
		double sumX = 0;
		double sumZ = 0;
		for (int[] end : ends) {
			sumX += end[0];
			sumZ += end[2];
		}
		int[] anchor = ends.size() == 1 ? ends.getFirst() : oldTrunk.getLast();
		double x = anchor[0] + (sumX / ends.size() - anchor[0]) * (1 - p.pull());
		double z = anchor[2] + (sumZ / ends.size() - anchor[2]) * (1 - p.pull());
		double reach = 0;
		for (int[] end : ends) {
			reach += Math.hypot(end[0] - x, end[2] - z) / ends.size();
		}
		return new Clump(x, crownBase(), z, Math.max(radius, ends.size() == 1 ? 0 : reach + MARGIN));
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
	private static List<int[]> oldTrunk(double lean, double angle, int fork) {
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
	private List<Limb> oldLimbs() {
		int[] fork = oldTrunk.getLast();
		int count = Rng.of(seed, "limbs").range(p.limbs());
		double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
		List<Limb> limbs = new ArrayList<>();
		List<Limb> twigs = new ArrayList<>();
		for (int slot = 0; slot < count; slot++) {
			Rng rng = Rng.of(seed, "limb", slot);
			double angle = rotation + (slot + rng.range(-JITTER, JITTER)) * TreeGenerator.TAU / count;
			double reach = Math.max(1, rng.range(p.reach()) * oldRadius);
			int[] end = toward(fork, angle, reach, Math.max(fork[1] + 2, oldTop));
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
}
