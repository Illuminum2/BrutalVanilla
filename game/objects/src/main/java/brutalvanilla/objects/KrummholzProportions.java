package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * One seed's krummholz at one age: creeping stems, the dense mat of needles that hides them and now and then a leader.
 * The wind blows from the west: the mat is a wedge, low and narrow at -x, and rises and spreads towards +x.
 */
final class KrummholzProportions implements TreeProportions {
	/** The mat's radius from which it has wood. */
	private static final double LEAST_RADIUS = 1;
	/** How far the mat's outline bulges and sinks, as a share of its radius. */
	private static final double BULGE = 0.35;
	/** How much narrower than its middle the mat is at its windward end, and wider at its lee end, as a share. */
	private static final double FLARE = 0.4;
	/** The share of its radius from the middle within which the wind tears no holes into the mat. */
	private static final double WHOLE = 0.6;
	/** Where along the wind, in radii from the mat's middle, the wedge has risen to its full height. */
	private static final double CREST = 0.35;
	/** How steeply the mat falls to its outline, in shares of its height per share of its radius. */
	private static final double FALL = 2.2;
	/** How far a column's height strays from the wedge, in blocks. */
	private static final double RAGGED = 0.75;
	/** The share of rows along the wind that trail a tongue of needles past the mat's lee edge. */
	private static final double TONGUES = 0.4;
	/** The steepest ground the mat's skirt reaches down to, in blocks per block from the trunk. */
	private static final double SLOPE = 0.4;
	/** How far the stems creep, as a share of the mat's radius. */
	private static final double CREEP = 0.55;
	/** Half the arc downwind over which the stems leave the trunk. */
	private static final double ARC = 0.28 * TreeGenerator.TAU;
	/** The blocks over which the wind bends a stem to a third of its first heading. */
	private static final double BEND = 3;
	private static final Column TRUNK = new Column(0, 0);

	/** The blocks a leader stands over the mat's second layer, 0 without one. */
	final int leader;
	private final KrummholzParameters p;
	private final long seed;
	/** The most layers of the mat. */
	private final int mat;
	private final double radius;
	private final double lee;
	private final double[] phases;
	private final List<List<Column>> stems = new ArrayList<>();
	/** The blocks on every column of the mat, its stems included. */
	private final Map<Column, Integer> tops = new LinkedHashMap<>();

	KrummholzProportions(KrummholzParameters p, long seed, double age) {
		this.p = p;
		this.seed = seed;
		Rng rng = Rng.of(seed, "krummholz");
		Range spread = new Range(1 - p.spread(), 1 + p.spread());
		mat = (int) Math.max(1, Math.round(p.height().at(age) * rng.range(spread)));
		radius = p.radius().at(age) * rng.range(spread);
		lee = rng.range(p.lee());
		phases = new double[] {rng.nextDouble() * TreeGenerator.TAU, rng.nextDouble() * TreeGenerator.TAU};

		Rng shoot = Rng.of(seed, "krummholz leader");
		boolean rises = shoot.chance(p.leaderChance()) && age >= p.leaderFrom() && hasWood();
		int over = shoot.range(p.leaderHeight());
		double risen = over * (age - p.leaderFrom() + 0.2) / (1 - p.leaderFrom() + 0.2);
		leader = rises ? (int) Math.max(1, Math.round(risen)) : 0;

		if (hasWood()) {
			Rng creep = Rng.of(seed, "krummholz stems");
			int count = creep.range(p.stems());
			for (int stem = 0; stem < count; stem++) {
				stems.add(stem(ARC * (2 * (stem + creep.range(0.25, 0.75)) / count - 1)));
			}
		}
		lay(ground());
	}

	@Override
	public int height() {
		int top = tops.values().stream().max(Integer::compare).orElseThrow();
		return leader > 0 ? Math.max(top, 2 + leader) : top;
	}

	/** The mat lies on the ground. */
	@Override
	public int crownBase() {
		return 0;
	}

	/** One clump to a layer of the mat, around all its columns. */
	@Override
	public List<Clump> crown() {
		List<Clump> clumps = new ArrayList<>();
		for (int y = 0; y < mat; y++) {
			int layer = y;
			List<Column> columns = tops.keySet().stream().filter(column -> tops.get(column) > layer).toList();
			if (!columns.isEmpty()) {
				double x = columns.stream().mapToInt(Column::x).average().orElseThrow();
				double z = columns.stream().mapToInt(Column::z).average().orElseThrow();
				clumps.add(new Clump(x, y, z, columns.stream().mapToDouble(column -> StrictMath.hypot(column.x() - x,
						column.z() - z)).max().orElseThrow() + 0.5));
			}
		}
		return clumps;
	}

	@Override
	public Set<Column> foot() {
		Set<Column> foot = new HashSet<>();
		if (hasWood()) {
			foot.add(TRUNK);
			stems.forEach(foot::addAll);
		}
		return foot;
	}

	/** The columns each stem creeps through from beside the trunk; it only gets longer as the mat grows. */
	List<List<Column>> stems() {
		return stems;
	}

	/** The blocks on every column of the mat, its stems included. */
	Map<Column, Integer> tops() {
		return tops;
	}

	/** The blocks the mat's skirt reaches below the ground layer, to close the gap where the ground falls away. */
	static int skirt(Column column) {
		return (int) StrictMath.ceil(SLOPE * StrictMath.hypot(column.x(), column.z()));
	}

	/** Whether the mat has grown past a cushion of needles alone. */
	boolean hasWood() {
		return mat > 1 && radius >= LEAST_RADIUS;
	}

	/** A stem that leaves the trunk at {@code heading} and that the wind bends downwind. */
	private List<Column> stem(double heading) {
		double length = CREEP * radius * (1 + lee * StrictMath.cos(heading));
		List<Column> stem = new ArrayList<>();
		int x = 0;
		int z = 0;
		double dueX = 0;
		double dueZ = 0;
		while (true) {
			double bent = heading * StrictMath.exp(-stem.size() / BEND);
			dueX += Math.abs(StrictMath.cos(bent));
			dueZ += Math.abs(StrictMath.sin(bent));
			if (dueX >= dueZ) {
				dueX -= 1;
				x += StrictMath.cos(bent) < 0 ? -1 : 1;
			} else {
				dueZ -= 1;
				z += bent < 0 ? -1 : 1;
			}
			if (stem.size() >= length) {
				return stem;
			}
			stem.add(new Column(x, z));
		}
	}

	/** The columns of the lowest layer: what the wind has left of the mat, as far as it hangs together, and tongues. */
	private Set<Column> ground() {
		Set<Column> ground = new LinkedHashSet<>();
		for (Column wood : foot()) {
			ground.add(wood);
			ground.addAll(beside(wood));
		}
		ground.add(TRUNK);
		ArrayDeque<Column> open = new ArrayDeque<>(ground);
		while (!open.isEmpty()) {
			for (Column next : beside(open.poll())) {
				double out = out(next);
				boolean torn = out > WHOLE && chance("krummholz tear", next, p.tear());
				if (out <= 1 && !torn && ground.add(next)) {
					open.add(next);
				}
			}
		}
		Map<Integer, Integer> edges = new HashMap<>();
		ground.forEach(column -> edges.merge(column.z(), column.x(), Math::max));
		for (var edge : edges.entrySet()) {
			Column past = new Column(edge.getValue() + 1, edge.getKey());
			if (edge.getValue() > 0 && chance("krummholz tongue", new Column(0, edge.getKey()), TONGUES)) {
				ground.add(past);
			}
		}
		return ground;
	}

	/** Gives every column its height: the wedge's, ragged, and over a stem at least the needle that hides it. */
	private void lay(Set<Column> ground) {
		Set<Column> wood = foot();
		ground.stream().sorted(Comparator.comparingInt(Column::x).thenComparingInt(Column::z)).forEach(column -> {
			double along = (column.x() - radius * lee) / (radius + 0.5);
			double wedge = Math.min(1, (along + 1) / (CREST + 1));
			double fall = Math.min(1, FALL * (1 - out(column)));
			double stray = Rng.of(seed, "krummholz height", column.x(), column.z()).range(-RAGGED, RAGGED);
			int top = (int) Math.round(mat * Math.min(wedge, fall) + stray);
			tops.put(column, Math.clamp(top, wood.contains(column) ? 2 : 1, mat));
		});
	}

	private static List<Column> beside(Column column) {
		return Stream.of(Face.HORIZONTAL).map(face -> new Column(column.x() + face.dx, column.z() + face.dz)).toList();
	}

	/** A draw of its own for every column, the same at every age. */
	private boolean chance(String name, Column column, double probability) {
		return Rng.of(seed, name, column.x(), column.z()).chance(probability);
	}

	/** How far out a column lies: 0 in the mat's middle, 1 on its outline. */
	private double out(Column column) {
		double dx = column.x() - radius * lee;
		double flare = 1 + FLARE * Math.clamp(dx / (radius + 0.5), -1, 1);
		double dz = column.z() / (p.breadth() * flare);
		double angle = StrictMath.atan2(dz, dx);
		double bulge = 1 + BULGE * (StrictMath.sin(2 * angle + phases[0]) + StrictMath.sin(3 * angle + phases[1])) / 2;
		return StrictMath.hypot(dx, dz) / ((radius + 0.5) * bulge);
	}
}
