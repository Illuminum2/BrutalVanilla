package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * One seed's krummholz at one age: creeping stems, the ragged mat of needles over them and now and then a leader.
 * The wind blows from the west: the mat is short at -x and trails towards +x.
 */
final class KrummholzProportions implements TreeProportions {
	/** The mat's radius from which it has wood. */
	private static final double LEAST_RADIUS = 1;
	/** How far the mat's outline bulges and sinks, as a share of its radius. */
	private static final double BULGE = 0.25;
	/** The reach of the mat's second layer and of the few columns over it, as a share of the radius. */
	private static final double[] RISE = {1, 0.75, 0.6};
	/** How far the upper layers lie downwind of the mat's middle, as a share of its radius. */
	private static final double SWEEP = 0.2;
	/** The share of columns within reach that rise to the second layer. */
	private static final double RISING = 0.6;
	/** The share of those downwind that rise to the third. */
	private static final double PEAKS = 0.3;
	/** The share of stem logs upwind of the trunk, or beside it, that the wind leaves bare. */
	private static final double BARE = 0.5;
	/** The share of rows along the wind that trail a tongue of needles past the mat's lee edge. */
	private static final double TONGUES = 0.45;
	private static final int LONGEST_TONGUE = 2;
	/** How far the stems creep, as a share of the mat's radius. */
	private static final double CREEP = 0.75;
	/** Half the arc downwind over which the stems leave the trunk. */
	private static final double ARC = 0.36 * TreeGenerator.TAU;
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
	private final Map<Column, Integer> tops = new HashMap<>();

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
		Set<Column> wood = new LinkedHashSet<>(Set.of(TRUNK));
		stems.forEach(wood::addAll);
		Set<Column> ground = new LinkedHashSet<>(wood);
		ArrayDeque<Column> open = new ArrayDeque<>(ground);
		while (!open.isEmpty()) {
			Column column = open.poll();
			for (Face face : Face.HORIZONTAL) {
				Column next = new Column(column.x() + face.dx, column.z() + face.dz);
				if (inside(next, 0) && !chance("krummholz tear", next, p.tear()) && ground.add(next)) {
					open.add(next);
				}
			}
		}
		Map<Integer, Integer> edges = new HashMap<>();
		ground.forEach(column -> edges.merge(column.z(), column.x(), Math::max));
		for (var edge : edges.entrySet()) {
			Rng tongue = Rng.of(seed, "krummholz tongue", edge.getKey());
			if (edge.getValue() > 0 && tongue.chance(TONGUES)) {
				int length = tongue.range(1, LONGEST_TONGUE);
				for (int past = 1; past <= length; past++) {
					ground.add(new Column(edge.getValue() + past, edge.getKey()));
				}
			}
		}
		return ground;
	}

	/** Gives every column its height: one or two blocks, so that no flat patch grows, and here and there three. */
	private void lay(Set<Column> ground) {
		Set<Column> wood = foot();
		if (hasWood()) {
			tops.put(TRUNK, 2);
		}
		List<Column> columns = ground.stream().sorted(Comparator.comparingInt(Column::x)
				.thenComparingInt(Column::z)).toList();
		for (Column column : columns) {
			boolean rises = wood.contains(column)
					? column.x() > 0 || !chance("krummholz bare", column, BARE)
					: inside(column, 1) && chance("krummholz rise", column, RISING);
			int top = mat > 1 && rises ? 2 : 1;
			tops.putIfAbsent(column, mat > 1 && flat(column, top) ? 3 - top : top);
		}
		if (mat > 2) {
			for (Column column : columns) {
				if (tops.get(column) == 2 && column.x() > 1 && inside(column, 2) && chance("krummholz peak", column,
						PEAKS) && !besidePeak(column)) {
					tops.put(column, 3);
				}
			}
		}
	}

	private boolean besidePeak(Column column) {
		return Stream.of(Face.HORIZONTAL).anyMatch(face -> tops.getOrDefault(new Column(column.x() + face.dx,
				column.z() + face.dz), 0) == 3);
	}

	/** Whether {@code top} would finish a patch of two by three columns of one height. */
	private boolean flat(Column column, int top) {
		return level(column, top, 2, 3) || level(column, top, 3, 2);
	}

	/** Whether the other columns of a patch of this size around {@code column} all have the height {@code top}. */
	private boolean level(Column column, int top, int length, int breadth) {
		for (int cell = 0; cell < length * breadth; cell++) {
			int x = column.x() - cell / breadth;
			int z = column.z() - cell % breadth;
			boolean level = true;
			for (int other = 0; other < length * breadth; other++) {
				Column beside = new Column(x + other / breadth, z + other % breadth);
				level &= beside.equals(column) || tops.getOrDefault(beside, 0) == top;
			}
			if (level) {
				return true;
			}
		}
		return false;
	}

	/** A draw of its own for every column, the same at every age. */
	private boolean chance(String name, Column column, double probability) {
		return Rng.of(seed, name, column.x(), column.z()).chance(probability);
	}

	private boolean inside(Column column, int y) {
		double dx = column.x() - radius * (lee + (y > 0 ? SWEEP : 0));
		double dz = column.z() / p.breadth();
		double angle = StrictMath.atan2(dz, dx);
		double bulge = 1 + BULGE * (StrictMath.sin(2 * angle + phases[0]) + StrictMath.sin(3 * angle + phases[1])) / 2;
		return StrictMath.hypot(dx, dz) <= (radius * RISE[y] + 0.5) * bulge;
	}
}
