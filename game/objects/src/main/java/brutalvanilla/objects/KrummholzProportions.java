package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One seed's krummholz at one age: stems that rise from one root and that the wind has bent over, and the flagged
 * crown of needles on their lee side. The wind blows from the west, so every stem leans towards +x.
 */
final class KrummholzProportions implements TreeProportions {
	/** The steps from age 0 to 1 in which a stem's tip is followed. */
	private static final int STEPS = 256;
	/** The share of a stem, from its root, that the wind keeps free of needles: at least the root, once it has grown. */
	private static final double BARE = 0.25;
	/** The size of the further stems, as a share of the first one's. */
	private static final Range LESSER = new Range(0.55, 0.85);
	/** How far the first stem drifts across the wind, as a share of the fan of the others. */
	private static final double STRAIGHT = 0.4;
	/** The chance that the needles beside a stem's block reach a second block out, and that they reach over it. */
	private static final double BROAD = 0.3;
	/** The chance that needles hang in the lee of a stem's block. */
	private static final double HANGING = 0.75;

	/** A block's position. */
	record Cell(int x, int y, int z) {
		private Cell to(int dx, int dy, int dz) {
			return new Cell(x + dx, y + dy, z + dz);
		}
	}

	private final KrummholzParameters p;
	private final long seed;
	private final List<List<Cell>> stems = new ArrayList<>();
	private final Set<Cell> needles = new LinkedHashSet<>();

	KrummholzProportions(KrummholzParameters p, long seed, double age) {
		this.p = p;
		this.seed = seed;
		Rng rng = Rng.of(seed, "krummholz");
		Range spread = new Range(1 - p.spread(), 1 + p.spread());
		double high = rng.range(spread);
		double far = rng.range(spread);
		int count = rng.range(p.stems());
		int side = rng.chance(0.5) ? 1 : -1;
		for (int stem = 0; stem < count; stem++) {
			Rng own = Rng.of(seed, "krummholz stem", stem);
			double size = stem == 0 ? 1 : own.range(LESSER);
			double fan = own.range(p.fan()) * (stem == 0 ? STRAIGHT : 1) * (stem % 2 == 0 ? side : -side);
			List<Cell> cells = stem(age, high * size, far * size, fan);
			// A further stem counts once it has left the root.
			if (cells.size() > (stem == 0 ? 0 : 1)) {
				stems.add(cells);
			}
		}
		grow();
	}

	@Override
	public int height() {
		return needles.stream().mapToInt(Cell::y).max().orElseThrow() + 1;
	}

	@Override
	public int crownBase() {
		return needles.stream().mapToInt(Cell::y).min().orElseThrow();
	}

	/** One clump to a layer of the crown, around all its needles. */
	@Override
	public List<Clump> crown() {
		List<Clump> clumps = new ArrayList<>();
		for (int y = crownBase(); y < height(); y++) {
			int layer = y;
			List<Cell> cells = needles.stream().filter(cell -> cell.y() == layer).toList();
			if (!cells.isEmpty()) {
				double x = cells.stream().mapToInt(Cell::x).average().orElseThrow();
				double z = cells.stream().mapToInt(Cell::z).average().orElseThrow();
				clumps.add(new Clump(x, y, z, cells.stream().mapToDouble(cell -> StrictMath.hypot(cell.x() - x,
						cell.z() - z)).max().orElseThrow() + 0.5));
			}
		}
		return clumps;
	}

	@Override
	public Set<Column> foot() {
		return stems.isEmpty() ? Set.of() : Set.of(new Column(0, 0));
	}

	/** The blocks of every stem from the root to its tip; they share the root. Empty for a seedling. */
	List<List<Cell>> stems() {
		return stems;
	}

	/** The needles, all of them joined to a stem. */
	Set<Cell> needles() {
		return needles;
	}

	/**
	 * A stem is the path its tip has taken since the tree was a seedling, so it only gets longer with age. It leaves
	 * the ground before it leans.
	 */
	private List<Cell> stem(double age, double high, double far, double fan) {
		List<Cell> stem = new ArrayList<>();
		for (int step = 0; step <= (int) (age * STEPS); step++) {
			double then = (double) step / STEPS;
			long rise = Math.round(p.height().at(then) * high) - 2;
			if (rise < 0) {
				continue;
			}
			if (stem.isEmpty()) {
				stem.add(new Cell(0, 0, 0));
			}
			while (stem.getLast().y() < rise) {
				stem.add(stem.getLast().to(0, 1, 0));
			}
			double reach = p.reach().at(then) * far;
			while (stem.getLast().y() > 0 && stem.getLast().x() < Math.round(reach)) {
				stem.add(stem.getLast().to(1, 0, 0));
			}
			while (stem.getLast().y() > 0 && Math.abs(stem.getLast().z()) < Math.round(reach * Math.abs(fan))) {
				stem.add(stem.getLast().to(0, 0, fan < 0 ? -1 : 1));
			}
		}
		return stem;
	}

	/** Grows needles over and in the lee of the stems, and drops those that hang on nothing. */
	private void grow() {
		Set<Cell> wood = new LinkedHashSet<>();
		stems.forEach(wood::addAll);
		Set<Cell> grown = new LinkedHashSet<>();
		for (int stem = 0; stem < stems.size(); stem++) {
			List<Cell> cells = stems.get(stem);
			int last = cells.size() - 1;
			for (int i = Math.min(last, (int) Math.max(1, Math.round(BARE * last))); i <= last; i++) {
				coat(cells.get(i), grown);
			}
			flag(cells.getLast(), Rng.of(seed, "krummholz flag", stem).range(p.flag()), grown);
		}
		if (stems.isEmpty()) {
			needles.add(new Cell(0, 0, 0));
		}
		ArrayDeque<Cell> open = new ArrayDeque<>(wood);
		while (!open.isEmpty()) {
			Cell from = open.poll();
			for (Face face : Face.values()) {
				Cell next = from.to(face.dx, face.dy, face.dz);
				if (grown.contains(next) && !wood.contains(next) && needles.add(next)) {
					open.add(next);
				}
			}
		}
	}

	/** Needles over, beside and downwind of one block of a stem; its upwind side stays bare. */
	private void coat(Cell cell, Set<Cell> grown) {
		grown.add(cell.to(0, 1, 0));
		grown.add(cell.to(1, 0, 0));
		Rng rng = Rng.of(seed, "krummholz needles", cell.x(), cell.y(), cell.z());
		boolean hanging = cell.y() > 0 && rng.chance(HANGING);
		if (hanging) {
			grown.add(cell.to(1, -1, 0));
		}
		for (int side = -1; side <= 1; side += 2) {
			if (!rng.chance(p.tear())) {
				grown.add(cell.to(0, 0, side));
				if (rng.chance(BROAD)) {
					grown.add(cell.to(0, 0, 2 * side));
				}
				if (rng.chance(BROAD)) {
					grown.add(cell.to(0, 1, side));
				}
			}
			if (!rng.chance(p.tear())) {
				grown.add(cell.to(1, 0, side));
				if (hanging && rng.chance(BROAD)) {
					grown.add(cell.to(1, -1, side));
				}
			}
		}
	}

	/** The needles that trail past a stem's tip, sinking towards their end. */
	private static void flag(Cell tip, int length, Set<Cell> grown) {
		grown.add(tip.to(1, 1, 0));
		for (int x = 1; x <= length; x++) {
			grown.add(tip.to(x, 0, 0));
			if (tip.y() > 0) {
				grown.add(tip.to(x, -1, 0));
			}
		}
	}
}
