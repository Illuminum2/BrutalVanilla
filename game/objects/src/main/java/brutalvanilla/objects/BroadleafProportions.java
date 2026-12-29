package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** One seed's broadleaf tree at one age: its trunk, root flares, limbs and crown. */
final class BroadleafProportions implements TreeProportions {
	/** The golden angle: limb tiers turn by it so the limbs spread around the trunk. */
	private static final double GOLDEN = TreeGenerator.TAU * (1 - 1 / 1.618033988749895);
	/** How far a tier strays from the golden turn, and a limb from its slot, in slots. */
	private static final double JITTER = 0.12;
	/** Blocks a limb's walk advances per step. */
	private static final double STEP = 0.5;
	/** The age resolution at which a limb's longest past length is found. */
	private static final double AGE_STEP = 0.05;
	/** A fork's length as a share of the limb past the fork. */
	private static final double FORK_LENGTH = 0.8;
	/** The limb past a fork turns away from it by this share of the fork's angle. */
	private static final double FORK_TURN = 0.35;
	/** A dead limb is one of the main limbs this many tiers above the lowest living one. */
	private static final int DEAD_TIERS = 2;
	/** The fewest limbs from the trunk a tree has when it loses one, so that the crown does not shrink to a side. */
	private static final int DEAD_FEWEST_LIMBS = 4;
	/** Once a crown is high enough to walk under, its leaves keep the species' gap above the lowest limbs. */
	private static final int WALK_HEIGHT = 3;
	/** The highest clearance as a share of the leader's height, so that a short old tree keeps a crown. */
	private static final double MAX_CLEARANCE = 0.8;
	/** The fewest layers of leaves left at and below the top log once the gap is kept. */
	private static final int GAP_LAYERS = 2;
	/** Blocks of leaves a round crown has past a limb's end at least. */
	private static final double LIMB_COVER = 1;
	/**
	 * Blocks above the lowest leaves that a climbing limb reaches before it turns to its own rise. Each limb draws its
	 * own, so that they do not all spread at one height.
	 */
	private static final Range AMONG_LEAVES = new Range(1, 5);
	/** Up to this many blocks above the lowest leaves, the limbs of a tree whose limbs climb leave it one by one. */
	private static final int ONE_BY_ONE = 4;
	/** The age from which a crown has clefts between its lobes; a younger crown is one compact ball. */
	private static final double CLEFT_AGE = 0.5;

	/**
	 * The lowest height a leaf may have: the clearance, or the species' gap above it. The gap never squeezes the crown
	 * below its fewest layers on a short tree.
	 */
	private final int floor;
	private final BroadleafParameters p;
	private final long seed;
	private final double age;
	private final Curve clearanceCurve;
	/** The stand's factor on the crown's width. */
	private final double spread;
	private final double heightScale;
	private final double radiusScale;
	private final double leaderScale;
	private final double clearanceScale;
	/** The factor on the leaf radius and the height of the widest part of a round crown; see the parameters. */
	private final double roundWidth;
	private final double roundMiddle;
	private final double leanX;
	private final double leanZ;
	/** The height the lean starts from: the old tree's clearance, so a trunk's step hides in the crown. */
	private final int leanFrom;
	/** The height the species' growth gives; the crown over the limb ends can rise above it. */
	private final int grown;
	/** The highest log. */
	private final int top;
	private final int clearance;

	BroadleafProportions(BroadleafParameters p, GenerationRequest request, double age) {
		this.p = p;
		this.age = age;
		seed = request.seed();
		String stand = stand(p, request);
		clearanceCurve = p.clearance().get(stand);
		spread = p.spread().getOrDefault(stand, 1.0);
		Rng proportions = Rng.of(seed, "proportions");
		heightScale = proportions.range(1 - p.heightSpread(), 1 + p.heightSpread());
		radiusScale = proportions.range(0.88, 1.1);
		leaderScale = proportions.range(0.9, 1.1);
		Rng round = Rng.of(seed, "round");
		roundWidth = p.round() == null ? 1 : round.range(p.round().width());
		roundMiddle = p.round() == null ? 0.5 : round.range(p.round().middle());
		clearanceScale = p.round() == null ? 1 : round.range(p.round().clearance());
		Rng lean = Rng.of(seed, "lean");
		double direction = lean.nextDouble() * TreeGenerator.TAU;
		double slope = lean.nextDouble() * p.lean();
		leanX = slope * StrictMath.cos(direction);
		leanZ = slope * StrictMath.sin(direction);
		leanFrom = clearanceAt(1);
		grown = heightAt(age);
		top = topAt(age);
		clearance = clearanceAt(age, top);
		floor = floorOver(clearance, top);
	}

	/** A block of wood along a path. */
	record Cell(int x, int y, int z, Orientation axis) {
	}

	/**
	 * A limb from the trunk, or a limb's fork. A bare one is dead: the limb keeps a stub, and its fork has broken off
	 * and keeps only its ID.
	 */
	record Limb(String id, String parent, int tier, int slot, List<Cell> cells, double massScale, boolean bare) {
		private boolean main() {
			return parent.equals(TreeGenerator.TRUNK);
		}

		private Limb dead(List<Cell> left) {
			return new Limb(id, parent, tier, slot, left, massScale, true);
		}
	}

	/** A tree's proportions at one age; {@code top} is its highest log, reached then or before. */
	private record Stage(int height, double radius, int clearance, int top) {
	}

	/** A shoot too low for any wood: a single leaf block. */
	boolean shoot() {
		return grown <= 1;
	}

	/** The crown's top over its highest lobe; ragged leaves can end below it, and a closing layer lie over it. */
	@Override
	public int height() {
		return shoot() ? 1 : crown(limbs()).highest() + 1;
	}

	/** The height below which the tree has shed its limbs. */
	@Override
	public int crownBase() {
		return clearance;
	}

	/** The crown's body, and a lobe at each living limb's end and at the leader's top. */
	@Override
	public List<Clump> crown() {
		return shoot() ? List.of() : crown(limbs()).clumps();
	}

	/** Limbs start above the ground and never sink, so only the trunk and its flares stand on it. */
	@Override
	public Set<Column> foot() {
		Set<Column> foot = new HashSet<>();
		if (!shoot()) {
			foot.add(new Column(trunkX(0), trunkZ(0)));
			for (Cell root : flares()) {
				foot.add(new Column(root.x, root.z));
			}
		}
		return foot;
	}

	/** The trunk's logs from the ground to the top; a lean steps sideways through face-connected logs. */
	List<Cell> trunk() {
		List<Cell> logs = new ArrayList<>();
		int px = 0;
		int pz = 0;
		for (int y = 0; y <= top; y++) {
			int x = trunkX(y);
			int z = trunkZ(y);
			if (x != px || z != pz) {
				logs.add(new Cell(px, y, pz, Orientation.Y));
				if (x != px && z != pz) {
					logs.add(new Cell(x, y, pz, Orientation.Y));
				}
			}
			logs.add(new Cell(x, y, z, Orientation.Y));
			px = x;
			pz = z;
		}
		return logs;
	}

	/** The height from which the trunk's bark is smooth; it stays there while the tree grows. */
	int smoothFrom() {
		return p.smooth() == null ? Integer.MAX_VALUE
				: (int) Math.round(Rng.of(seed, "smooth").range(p.smooth()) * topAt(1));
	}

	/**
	 * Root flares on a few sides of the base, drawn once per seed; none on a young tree. Each rises against the trunk
	 * from one block when it first shows to its full height on the oldest tree.
	 */
	List<Cell> flares() {
		List<Cell> flares = new ArrayList<>();
		if (age >= p.flareAge()) {
			Rng rng = Rng.of(seed, "flare");
			int roots = rng.range(p.flareRoots());
			List<Face> faces = new ArrayList<>(List.of(Face.HORIZONTAL));
			for (int i = 0; i < roots; i++) {
				Face face = faces.remove(rng.range(0, faces.size() - 1));
				int full = Rng.of(seed, "flare height", face.ordinal()).range(p.flareHeight());
				// A flare that only lies on the ground points away from the trunk.
				Orientation axis = full > 1 ? Orientation.Y : face.dx != 0 ? Orientation.X : Orientation.Z;
				double share = p.flareAge() < 1 ? (age - p.flareAge()) / (1 - p.flareAge()) : 1;
				int height = 1 + (int) Math.round((full - 1) * share);
				for (int y = 0; y < height; y++) {
					flares.add(new Cell(face.dx, y, face.dz, axis));
				}
			}
		}
		return flares;
	}

	/** The limbs, tier by tier from the lowest, each fork after its limb, with one of them dead on some old trees. */
	List<Limb> limbs() {
		List<Limb> limbs = grownLimbs();
		Limb dead = age >= p.deadAge() ? deadLimb(limbs) : null;
		if (dead != null) {
			limbs.replaceAll(limb -> limb == dead ? limb.dead(stub(dead))
					: limb.parent.equals(dead.id) ? limb.dead(List.of()) : limb);
		}
		return limbs;
	}

	/** The crown around the leader's top and the living limbs' ends. */
	LeafCrown crown(List<Limb> limbs) {
		double leafRadius = p.leafRadius().at(age) * roundWidth * spread;
		List<LeafCrown.Tip> tips = new ArrayList<>();
		for (Limb limb : limbs) {
			if (!limb.bare) {
				Cell tip = limb.cells.getLast();
				tips.add(new LeafCrown.Tip(tip.x, tip.y, tip.z, limb.id,
						p.round() != null ? LIMB_COVER : leafRadius * limb.massScale));
			}
		}
		LeafCrown.Tip leader = new LeafCrown.Tip(trunkX(top), top, trunkZ(top), TreeGenerator.TRUNK,
				leafRadius);
		if (p.tufts() != null) {
			tips.add(leader);
			return new TuftedCrown(seed, p.tufts(), p.roughness(), tips, floor);
		}
		return new BroadleafCrown(p, seed, tips, leader, floor, age >= CLEFT_AGE, roundMiddle);
	}

	/** The stand the environment names, {@code open} if none. */
	private static String stand(BroadleafParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a broadleaf tree reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(TreeGenerator.STAND, BroadleafParameters.OPEN);
		if (!p.clearance().containsKey(stand)) {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ p.clearance().keySet().stream().sorted().toList(), Fields.at("environment", TreeGenerator.STAND));
		}
		return stand;
	}

	/** The lowest height a leaf may have on a tree with this clearance and top log. */
	private int floorOver(int clearance, int top) {
		return clearance >= WALK_HEIGHT ? Math.max(clearance, Math.min(clearance + p.gap(), top - GAP_LAYERS))
				: clearance;
	}

	private int heightAt(double age) {
		return (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
	}

	private double radiusAt(double age) {
		return p.radius().at(age) * radiusScale * spread;
	}

	private int clearanceAt(double age) {
		return clearanceAt(age, topAt(age));
	}

	/** The clearance at an age where {@link #topAt} is {@code top}: a short tree's crown starts lower. */
	private int clearanceAt(double age, int top) {
		return (int) Math.min(Math.round(clearanceCurve.at(age) * clearanceScale), Math.round(top * MAX_CLEARANCE));
	}

	/** The top log: the highest the leader reached at any age so far, so the trunk never shrinks. */
	private int topAt(double age) {
		int top = 0;
		for (double a : agesUpTo(age)) {
			top = Math.max(top, leaderAt(a));
		}
		return top;
	}

	/** How high the leader reaches at an age, apart from younger ages. */
	private int leaderAt(double age) {
		int height = heightAt(age);
		int leader = (int) Math.round(height * Math.min(1, p.leader().at(age) * leaderScale)) - 1;
		return Math.clamp(leader, 0, Math.max(0, height - 2));
	}

	private int trunkX(int y) {
		return (int) Math.round(leanX * Math.max(0, y - leanFrom));
	}

	private int trunkZ(int y) {
		return (int) Math.round(leanZ * Math.max(0, y - leanFrom));
	}

	/**
	 * A limb's length at the last of the {@code stages}: its reach of the local crown radius, never less than it was at
	 * a younger age, so a limb only grows.
	 */
	private double limbLength(int y, double reach, List<Stage> stages) {
		double length = 0;
		for (Stage stage : stages) {
			if (y > stage.top) {
				continue;
			}
			double crown = Math.clamp((double) (y - stage.clearance)
					/ Math.max(1, stage.height - stage.clearance), 0, 1);
			length = Math.max(length, reach * stage.radius * p.profile().at(crown));
		}
		return length;
	}

	/** The tree's figures at every age step up to its own. */
	private List<Stage> stages() {
		List<Stage> stages = new ArrayList<>();
		int top = 0;
		for (double a : agesUpTo(age)) {
			top = Math.max(top, leaderAt(a));
			stages.add(new Stage(heightAt(a), radiusAt(a), clearanceAt(a, top), top));
		}
		return stages;
	}

	/** The limbs above the clearance, tier by tier from the lowest, each fork after its limb. */
	private List<Limb> grownLimbs() {
		List<Limb> limbs = new ArrayList<>();
		double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
		int finalClearance = clearanceAt(1);
		int finalTop = Math.max(finalClearance + 1, topAt(1));
		// Limbs level out just above the old tree's top log; the old tree's figure keeps a limb's path the same at
		// every age.
		double ceiling = topAt(1) + p.overtop();
		// The old tree's figure here too.
		double leaves = p.climb() > 0 ? floorOver(finalClearance, topAt(1)) : 0;
		List<Stage> stages = stages();
		int y = p.lowest();
		int index = 0;
		for (int tier = 0; y <= top; tier++) {
			Rng tierRng = Rng.of(seed, "tier", tier);
			int count = tierRng.range(p.perTier());
			int spacing = tierRng.range(p.tierSpacing());
			if (p.climb() > 0 && y < leaves + ONE_BY_ONE) {
				// Seen from below, the trunk forks instead of ending in a block of limbs.
				count = Math.min(count, 1);
				spacing = 1;
			}
			if (y >= clearance) {
				// Where the limb sits in the old tree's crown sets how steeply it rises, for good.
				double crown = Math.clamp((double) (y - finalClearance) / (finalTop - finalClearance), 0, 1);
				List<Face> free = new ArrayList<>(List.of(Face.HORIZONTAL));
				for (int slot = 0; slot < count; slot++) {
					Rng rng = Rng.of(seed, "limb", tier, slot);
					// Each limb turns a golden angle on from the one before, so no limb stands over another.
					double theta = rotation + (index + slot + rng.range(-JITTER, JITTER)) * GOLDEN;
					double rise = p.rise().min() + (p.rise().max() - p.rise().min()) * crown
							+ rng.range(-p.riseJitter(), p.riseJitter());
					double length = limbLength(y, rng.range(p.reach()), stages);
					double splitAt = rng.range(p.splitAt());
					double splitAngle = StrictMath.toRadians(rng.range(p.splitAngle()))
							* (rng.chance(0.5) ? 1 : -1);
					double massScale = rng.range(0.85, 1.15);
					double climbTo = leaves > 0 ? leaves + Rng.of(seed, "climb", tier, slot).range(AMONG_LEAVES) : 0;
					Face face = nearest(free, theta);
					if (length < 1 || face == null) {
						continue;
					}
					free.remove(face);
					String id = "b" + tier + "." + slot;
					Walker walker = new Walker(trunkX(y) + face.dx, y, trunkZ(y) + face.dz, theta,
							StrictMath.toRadians(Math.clamp(rise, 0, 80)), StrictMath.toRadians(p.bend()), ceiling,
							StrictMath.toRadians(p.climb()), climbTo);
					walker.to(Math.min(length, splitAt));
					limbs.add(new Limb(id, TreeGenerator.TRUNK, tier, slot, walker.cells, massScale, false));
					if (length > splitAt) {
						Walker fork = walker.fork(theta + splitAngle);
						walker.theta -= splitAngle * FORK_TURN;
						walker.to(length);
						fork.to(splitAt + (length - splitAt) * FORK_LENGTH);
						if (!fork.cells.isEmpty()) {
							limbs.add(new Limb(id + ".1", id, tier, slot, fork.cells, massScale, false));
						}
					}
				}
			}
			y += spacing;
			index += count;
		}
		return limbs;
	}

	/** The face nearest in angle to {@code theta} among those left, or null if none. */
	private static @Nullable Face nearest(List<Face> faces, double theta) {
		Face nearest = null;
		double best = Double.MAX_VALUE;
		for (Face face : faces) {
			double gap = TreeGenerator.angleBetween(StrictMath.atan2(face.dz, face.dx), theta);
			if (gap < best) {
				nearest = face;
				best = gap;
			}
		}
		return nearest;
	}

	/** The limb an old tree has lost, if the seed gives it one and the crown has limbs to spare. */
	private @Nullable Limb deadLimb(List<Limb> limbs) {
		long main = limbs.stream().filter(Limb::main).count();
		if (main < DEAD_FEWEST_LIMBS || !Rng.of(seed, "dead").chance(p.deadChance())) {
			return null;
		}
		// A low limb, in the shade of the crown above it, leaving the trunk below the crown.
		int lowestTier = limbs.stream().mapToInt(limb -> limb.tier).min().orElse(0);
		Limb dead = null;
		double best = -1;
		for (Limb limb : limbs) {
			if (!limb.main() || limb.tier > lowestTier + DEAD_TIERS || limb.cells.getFirst().y >= floor) {
				continue;
			}
			double draw = Rng.of(seed, "dead", limb.tier, limb.slot).nextDouble();
			if (draw > best) {
				dead = limb;
				best = draw;
			}
		}
		return dead;
	}

	/**
	 * What is left of a dead limb: a straight stub of a few logs out from the trunk face it grew from. Its
	 * crooked outer part has broken off.
	 */
	private List<Cell> stub(Limb dead) {
		Cell base = dead.cells.getFirst();
		int dx = base.x - trunkX(base.y);
		int dz = base.z - trunkZ(base.y);
		int length = Rng.of(seed, "stub").range(p.stub());
		List<Cell> cells = new ArrayList<>();
		for (int i = 0; i < length; i++) {
			cells.add(new Cell(base.x + i * dx, base.y, base.z + i * dz, dx != 0 ? Orientation.X : Orientation.Z));
		}
		return cells;
	}

	/** Ages from 0 in steps up to {@code age}, ending with {@code age} itself. */
	private static List<Double> agesUpTo(double age) {
		List<Double> ages = new ArrayList<>();
		for (int k = 0; k * AGE_STEP < age; k++) {
			ages.add(k * AGE_STEP);
		}
		ages.add(age);
		return ages;
	}

	/**
	 * Walks a limb out in half-block steps from a trunk face, levelling out by {@code bend} per block and flat at
	 * the ceiling, and lays a face-connected path of log cells. Below {@code climbTo} it climbs at {@code climb} at
	 * least. The path depends only on where it starts and its angles, so a longer walk extends a shorter one.
	 */
	private static final class Walker {
		double x;
		double y;
		double z;
		double theta;
		double phi;
		double length;
		final double bend;
		final double ceiling;
		final double climb;
		final double climbTo;
		int cx;
		int cy;
		int cz;
		final List<Cell> cells;

		Walker(int x, int y, int z, double theta, double phi, double bend, double ceiling, double climb,
				double climbTo) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.theta = theta;
			this.phi = phi;
			this.bend = bend;
			this.ceiling = ceiling;
			this.climb = climb;
			this.climbTo = climbTo;
			this.cx = x;
			this.cy = y;
			this.cz = z;
			this.length = 1;
			this.cells = new ArrayList<>(List.of(new Cell(x, y, z, axis())));
		}

		private Walker(Walker from, double theta) {
			x = from.x;
			y = from.y;
			z = from.z;
			this.theta = theta;
			phi = from.phi;
			length = from.length;
			bend = from.bend;
			ceiling = from.ceiling;
			climb = from.climb;
			climbTo = from.climbTo;
			cx = from.cx;
			cy = from.cy;
			cz = from.cz;
			cells = new ArrayList<>();
		}

		/** A walker leaving this one's position in direction {@code theta}, with no cells yet. */
		Walker fork(double theta) {
			return new Walker(this, theta);
		}

		/** Walks on until the limb is {@code length} long. */
		void to(double target) {
			while (length + STEP <= target + 1e-9) {
				if (y + STEP * StrictMath.sin(phi) > ceiling) {
					phi = 0;
				}
				double slope = slope();
				double level = StrictMath.cos(slope);
				x += STEP * level * StrictMath.cos(theta);
				y += STEP * StrictMath.sin(slope);
				z += STEP * level * StrictMath.sin(theta);
				// A climb costs no reach: the limb gets as far out as its own rise would take it.
				length += STEP * level / StrictMath.cos(phi);
				phi = Math.max(0, phi - bend * STEP);
				connect((int) Math.round(x), (int) Math.round(y), (int) Math.round(z));
			}
		}

		/** Steps to the cell one axis at a time, the axis furthest off first. */
		private void connect(int nx, int ny, int nz) {
			while (cx != nx || cy != ny || cz != nz) {
				int ax = Math.abs(nx - cx);
				int ay = Math.abs(ny - cy);
				int az = Math.abs(nz - cz);
				if (ax >= ay && ax >= az) {
					cx += Integer.signum(nx - cx);
				} else if (az >= ay) {
					cz += Integer.signum(nz - cz);
				} else {
					cy += Integer.signum(ny - cy);
				}
				cells.add(new Cell(cx, cy, cz, axis()));
			}
		}

		/** The angle above level at which the limb goes on from where it is. */
		private double slope() {
			return y < climbTo ? Math.max(phi, climb) : phi;
		}

		/** The log axis along the limb's present direction. */
		private Orientation axis() {
			if (slope() > Math.PI / 4) {
				return Orientation.Y;
			}
			return Math.abs(StrictMath.cos(theta)) >= Math.abs(StrictMath.sin(theta)) ? Orientation.X : Orientation.Z;
		}
	}
}
