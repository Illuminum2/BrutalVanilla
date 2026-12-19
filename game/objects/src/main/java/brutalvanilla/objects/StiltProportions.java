package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleFunction;
import org.jspecify.annotations.Nullable;

/** One seed's stilt tree at one age: the courses of its trunk, roots and limbs, and the clumps its crown joins. */
final class StiltProportions implements TreeProportions {
	/** The turn between successive limbs or roots, which puts each new one into the widest gap. */
	private static final double GOLDEN = TreeGenerator.TAU * (2 - (1 + StrictMath.sqrt(5)) / 2);
	/** How far a limb strays from its golden-angle direction, in radians. */
	private static final double LIMB_JITTER = 0.35;
	/** How far a root strays from its golden-angle direction, in radians. */
	private static final double ROOT_JITTER = 0.25;
	/** How far a root turns sideways along its length, in radians. */
	private static final double ROOT_BEND = 0.2;
	/** The smallest turn between two roots, in radians. */
	private static final double ROOT_GAP = TreeGenerator.TAU / 10;
	/** How often a crook steps towards the tree's lean rather than any side. */
	private static final double LEAN_STEP = 0.65;
	/** The shortest limb in radii of its clump, so the clump stands apart from the one over the trunk. */
	private static final double APART = 2;
	/** How far the second leader of a forked trunk reaches out, as a share of the crown's radius. */
	private static final double FORK_REACH = 0.6;
	/** The stands a request may name; the tree is the same in each. */
	private static final List<String> STANDS = List.of(ConiferParameters.OPEN, "sheltered_stand");
	/** Path samples per block of a path's extent. */
	private static final int SAMPLES = 6;

	/** How far the trunk stands above the ground. */
	final int base;
	private final StiltParameters p;
	private final long seed;
	private final double age;
	private final double radius;
	private final double padRadius;
	private final int height;
	private final int trunkTop;
	/** The direction the tree leans to. */
	private final double lean;
	/**
	 * The position {x, z} of the upright log at each height from the base. It is followed above the trunk's top, so
	 * roots can be laid out before the trunk reaches their height.
	 */
	private final List<int[]> column;

	StiltProportions(StiltParameters p, GenerationRequest request, double age) {
		checkEnvironment(request);
		this.p = p;
		this.age = age;
		seed = request.seed();
		Rng proportions = Rng.of(seed, "proportions");
		radius = p.radius().at(age) * proportions.range(0.9, 1.1);
		double heightScale = proportions.range(0.9, 1.1);
		padRadius = p.padRadius().at(age);
		base = Rng.of(seed, "base").range(p.base());
		int crown = (int) Math.ceil(p.padHeight() + p.lift() - 0.5);
		height = Math.max(base + 2, (int) Math.round(p.height().at(age) * heightScale));
		trunkTop = Math.max(base, height - 1 - crown);
		int highestRoot = base;
		for (StiltParameters.RootGeneration generation : p.generations()) {
			highestRoot = Math.max(highestRoot, base + generation.emerge().max());
		}
		lean = Rng.of(seed, "lean").nextDouble() * TreeGenerator.TAU;
		column = column(Math.max(trunkTop, highestRoot));
	}

	/** One wood block of a course, lying along the axis of the step that reached it. */
	record Step(int x, int y, int z, Orientation axis) {
	}

	/** A root's course, empty while the trunk has not reached its height yet. */
	record Root(String id, List<Step> steps) {
	}

	/** A limb's course and the clump it carries; a limb that does not show has neither. */
	record Limb(String id, List<Step> steps, @Nullable Clump clump) {
		private static Limb hidden(String id) {
			return new Limb(id, List.of(), null);
		}
	}

	/** A root as drawn for a seed, before it is checked against the roots that came before it. */
	private record Draw(String id, int order, double appear, int emerge, double spread, double angle, double bend) {
	}

	@Override
	public int height() {
		return height;
	}

	/** The height the lowest limb starts at; it may climb a block inside the trunk. Without limbs, the trunk's top. */
	@Override
	public int crownBase() {
		int lowest = trunkTop;
		for (Limb limb : limbs()) {
			if (!limb.steps.isEmpty()) {
				lowest = Math.min(lowest, limb.steps.getFirst().y);
			}
		}
		return lowest;
	}

	@Override
	public List<Clump> crown() {
		List<Clump> clumps = new ArrayList<>();
		clumps.add(trunkClump());
		for (Limb limb : limbs()) {
			if (limb.clump != null) {
				clumps.add(limb.clump);
			}
		}
		return clumps;
	}

	@Override
	public Set<Column> foot() {
		List<Step> trunk = trunk();
		List<Step> wood = new ArrayList<>(trunk);
		for (Limb limb : limbs()) {
			wood.addAll(limb.steps);
		}
		Set<Column> foot = new HashSet<>();
		for (Root root : roots()) {
			wood.addAll(root.steps);
			if (p.buttress()) {
				// Every root block is filled under, down to the ground, but for those that are the trunk's own.
				for (Step step : root.steps) {
					if (step.y > 0 && trunk.stream().noneMatch(log -> log.x == step.x && log.y == step.y
							&& log.z == step.z)) {
						foot.add(new Column(step.x, step.z));
					}
				}
			}
		}
		for (Step step : wood) {
			if (step.y == 0) {
				foot.add(new Column(step.x, step.z));
			}
		}
		return foot;
	}

	/** The trunk from its base up: an upright log at each height and a lying log where a crook steps sideways. */
	List<Step> trunk() {
		List<Step> logs = new ArrayList<>();
		for (int y = base; y <= trunkTop; y++) {
			int[] at = column.get(y - base);
			logs.add(new Step(at[0], y, at[1], Orientation.Y));
			if (y < trunkTop) {
				int[] next = column.get(y + 1 - base);
				if (next[0] != at[0] || next[1] != at[1]) {
					logs.add(new Step(next[0], y, next[1], next[0] != at[0] ? Orientation.X : Orientation.Z));
				}
			}
		}
		return logs;
	}

	/** The clump over the trunk. */
	Clump trunkClump() {
		int[] top = column.get(trunkTop - base);
		return new Clump(top[0], trunkTop + p.lift(), top[1], Math.max(padRadius, p.crown() * radius));
	}

	/**
	 * The trunk's column: a crook steps one block sideways, mostly towards the lean. Each crook is drawn for its
	 * height alone, so a taller tree keeps the trunk below.
	 */
	private List<int[]> column(int limit) {
		Face leanFace = nearest(lean);
		List<int[]> column = new ArrayList<>();
		int x = 0;
		int z = 0;
		for (int y = base; y <= limit; y++) {
			column.add(new int[] {x, z});
			Rng rng = Rng.of(seed, "crook", y);
			if (y > base && rng.chance(p.crook())) {
				Face face = rng.chance(LEAN_STEP) ? leanFace : Face.HORIZONTAL[rng.range(0, 3)];
				int nx = x + face.dx;
				int nz = z + face.dz;
				if (Math.abs(nx) <= p.wander() && Math.abs(nz) <= p.wander()) {
					x = nx;
					z = nz;
				}
			}
		}
		return column;
	}

	/**
	 * Each root leaves the trunk at its height, arches out and down to the ground at its spread and goes on into
	 * the bed. Roots are taken in the order they appear; one that would turn too close to an earlier root or lie
	 * against it away from the trunk is never grown, so the roots stay single arches with air between them. A
	 * root that has appeared but whose height the trunk has not reached yet shows nothing.
	 */
	List<Root> roots() {
		double angle0 = Rng.of(seed, "roots").nextDouble() * TreeGenerator.TAU;
		List<Draw> drawn = new ArrayList<>();
		for (int k = 0, n = 0; k < p.generations().size(); k++) {
			StiltParameters.RootGeneration generation = p.generations().get(k);
			int count = Rng.of(seed, "generation", k).range(generation.count());
			for (int j = 0; j < count; j++, n++) {
				Rng rng = Rng.of(seed, "root", k, j);
				double appear = rng.range(generation.age());
				int emerge = base + rng.range(generation.emerge());
				double spread = rng.range(generation.spread());
				double angle = angle0 + n * GOLDEN + rng.range(-ROOT_JITTER, ROOT_JITTER);
				double bend = rng.range(-ROOT_BEND, ROOT_BEND);
				drawn.add(new Draw("r" + k + "." + j, n, appear, emerge, spread, angle, bend));
			}
		}
		drawn.sort(Comparator.comparingDouble(Draw::appear).thenComparingInt(Draw::order));
		List<Root> roots = new ArrayList<>();
		List<Draw> grown = new ArrayList<>();
		List<Step> apart = new ArrayList<>();
		for (Draw root : drawn) {
			if (root.appear > age) {
				break;
			}
			if (grown.stream().anyMatch(other -> TreeGenerator.angleBetween(other.angle, root.angle) < ROOT_GAP)) {
				continue;
			}
			int[] start = column.get(root.emerge - base);
			List<Step> steps = trace(new int[] {start[0], root.emerge, start[1]}, t -> {
				double a = root.angle + root.bend * t;
				return new double[] {start[0] + StrictMath.cos(a) * root.spread * t,
						root.emerge * (1 - StrictMath.pow(t, p.arch())),
						start[1] + StrictMath.sin(a) * root.spread * t};
			}, root.spread + root.emerge);
			Step end = steps.getLast();
			for (int down = 1; down <= p.rootDepth(); down++) {
				steps.add(new Step(end.x, -down, end.z, Orientation.Y));
			}
			List<Step> free = steps.stream()
					.filter(s -> Math.max(Math.abs(s.x - start[0]), Math.abs(s.z - start[1])) > 1).toList();
			if (free.stream().anyMatch(s -> apart.stream().anyMatch(other -> touch(s, other)))) {
				continue;
			}
			grown.add(root);
			apart.addAll(free);
			roots.add(new Root(root.id, root.emerge <= trunkTop ? steps : List.of()));
		}
		return roots;
	}

	private static boolean touch(Step a, Step b) {
		return Math.abs(a.x - b.x) <= 1 && Math.abs(a.y - b.y) <= 1 && Math.abs(a.z - b.z) <= 1;
	}

	/**
	 * The second leader of a forked trunk, if the seed has one, and the limbs from the lowest up, one per height,
	 * turning by the golden angle.
	 */
	List<Limb> limbs() {
		List<Limb> limbs = new ArrayList<>();
		Rng fork = Rng.of(seed, "fork");
		if (fork.chance(p.fork())) {
			limbs.add(fork(fork));
		}
		double rotation = Rng.of(seed, "limbs").nextDouble() * TreeGenerator.TAU;
		double shed = base + p.shed().at(age) * (trunkTop - base);
		int y = base + Rng.of(seed, "first limb").range(p.firstLimb());
		for (int i = 0; y < trunkTop; i++) {
			Rng rng = Rng.of(seed, "limb", i);
			int spacing = rng.range(p.limbSpacing());
			limbs.add(y < shed ? Limb.hidden("b" + i) : limb("b" + i, y, rotation + i * GOLDEN, rng));
			y += spacing;
		}
		return limbs;
	}

	/**
	 * A forked trunk sends a second leader up and away from the lean, from a height drawn once per seed, to the
	 * trunk's top, where it carries its own clump. The fork shows once the trunk has grown past it.
	 */
	private Limb fork(Rng rng) {
		int y0 = base + rng.range(p.forkHeight());
		double angle = lean + TreeGenerator.TAU / 2 + rng.range(-LIMB_JITTER, LIMB_JITTER);
		if (y0 >= trunkTop - 1) {
			return Limb.hidden("fork");
		}
		int[] start = column.get(y0 - base);
		double length = FORK_REACH * radius;
		int rise = trunkTop - y0;
		List<Step> steps = trace(new int[] {start[0], y0, start[1]}, t -> new double[] {
				start[0] + StrictMath.cos(angle) * length * t, y0 + rise * t,
				start[1] + StrictMath.sin(angle) * length * t}, length + rise);
		return new Limb("fork", steps, clumpOn(steps.getLast(), padRadius));
	}

	/**
	 * A limb rises as it reaches out and levels off, or sinks at its tip by the droop; its clump sits on the tip,
	 * clear of the one over the trunk.
	 */
	private Limb limb(String id, int y0, double direction, Rng rng) {
		double angle = direction + rng.range(-LIMB_JITTER, LIMB_JITTER);
		double reach = rng.range(p.limbReach()) * (1 + p.asymmetry() * StrictMath.cos(angle - lean));
		double tipY = rng.range(p.limbTip()) * height;
		double pad = padRadius * rng.range(0.8, 1.15);
		double length = Math.max(APART * pad,
				reach * radius * p.profile().at((double) (y0 - base) / Math.max(1, trunkTop - base)));
		int[] start = column.get(y0 - base);
		double gain = Math.clamp(tipY - y0, 0, trunkTop - y0);
		List<Step> steps = trace(new int[] {start[0], y0, start[1]}, t -> {
			double out = length * t;
			return new double[] {start[0] + StrictMath.cos(angle) * out,
					y0 + gain * (1 - (1 - t) * (1 - t)) - p.droop() * t * t * t,
					start[1] + StrictMath.sin(angle) * out};
		}, length + gain + p.droop());
		return new Limb(id, steps, clumpOn(steps.getLast(), pad));
	}

	private Clump clumpOn(Step tip, double radius) {
		return new Clump(tip.x, tip.y + p.lift(), tip.z, radius);
	}

	/**
	 * The blocks along a curve from the block {@code from}, sampled finely and joined face to face. Each step goes
	 * along one axis: sideways first on the way down, so a root bows outwards, and upwards first on the way up,
	 * so a limb climbs before it levels.
	 *
	 * @param extent the curve's rough length in blocks, which sets the sampling
	 */
	private static List<Step> trace(int[] from, DoubleFunction<double[]> curve, double extent) {
		List<Step> steps = new ArrayList<>();
		int[] at = from.clone();
		int samples = (int) Math.ceil(extent * SAMPLES) + 1;
		for (int s = 1; s <= samples; s++) {
			double[] point = curve.apply((double) s / samples);
			int[] target = {(int) Math.round(point[0]), (int) Math.round(point[1]), (int) Math.round(point[2])};
			while (at[0] != target[0] || at[1] != target[1] || at[2] != target[2]) {
				int dx = target[0] - at[0];
				int dy = target[1] - at[1];
				int dz = target[2] - at[2];
				Orientation axis;
				if (dy > 0 || (dy < 0 && dx == 0 && dz == 0)) {
					at[1] += Integer.signum(dy);
					axis = Orientation.Y;
				} else if (Math.abs(dx) >= Math.abs(dz) && dx != 0) {
					at[0] += Integer.signum(dx);
					axis = Orientation.X;
				} else {
					at[2] += Integer.signum(dz);
					axis = Orientation.Z;
				}
				steps.add(new Step(at[0], at[1], at[2], axis));
			}
		}
		return steps;
	}

	private static Face nearest(double angle) {
		Face best = Face.EAST;
		for (Face face : Face.HORIZONTAL) {
			if (TreeGenerator.angleBetween(StrictMath.atan2(face.dz, face.dx), angle)
					< TreeGenerator.angleBetween(StrictMath.atan2(best.dz, best.dx), angle)) {
				best = face;
			}
		}
		return best;
	}

	/**
	 * A stilt tree takes the conifer's {@code stand} key so tools can ask every tree alike, but grows the same in
	 * either stand.
	 */
	private static void checkEnvironment(GenerationRequest request) {
		for (Map.Entry<String, String> entry : request.environment().entrySet()) {
			if (!entry.getKey().equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a stilt tree reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", entry.getKey()));
			}
			if (!STANDS.contains(entry.getValue())) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + entry.getValue()
						+ "; stands: " + STANDS, Fields.at("environment", TreeGenerator.STAND));
			}
		}
	}
}
