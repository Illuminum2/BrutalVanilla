package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One seed's bottle tree at one age: its trunk, its limbs and twigs, and the tufts on their ends. The old tree's
 * skeleton is drawn, and the tree shows the part of it below its own crown.
 */
final class BottleProportions implements TreeProportions {
	/** How far a limb strays from its slot's angle, in slots. */
	private static final double JITTER = 0.15;
	/** Where a limb forks: its share of the way out and of the way up, flat at first and steep at the end. */
	private static final double ELBOW_OUT = 0.65;
	private static final double ELBOW_UP = 0.4;
	/** How far out the limb in the middle ends, as a fraction of the way to the crown's edge. */
	private static final double MIDDLE_REACH = 0.35;
	/** How far out the twigs of a limb end, as a share of its reach: one fills the rim, the other the middle. */
	private static final Range OUTER_TWIG = new Range(0.85, 1);
	private static final Range INNER_TWIG = new Range(0.5, 0.65);
	/** Their turns away from the limb, to either side, as a share of the angle between neighbouring limbs. */
	private static final Range OUTER_TURN = new Range(0.4, 0.55);
	private static final Range INNER_TURN = new Range(0.15, 0.35);
	/** The chance that a tuft sits a block below the crown's flat top. */
	private static final double LOWER = 0.35;
	/** The girth from which limbs are two blocks thick up to their fork. */
	private static final double THICK_FROM = 2.4;
	/** The girth from which the trunk's ridges end in roots. */
	private static final double ROOTS_FROM = 1.6;
	/** How far the roots reach past the trunk, in blocks. */
	private static final double ROOTS = 1.3;
	/** The layers of leaves above the highest log. */
	private static final int LEAVES = 1;
	/** The least height of the highest log for a layer of leaves around the stem below it. */
	private static final int SKIRT_FROM = 2;

	private final BottleParameters p;
	private final long seed;
	private final int height;
	/** The highest log; negative for a shoot of leaves alone. */
	private final int top;
	private final int oldTop;
	/** Blocks of the old trunk from the ground to its limbs. */
	private final int oldBole;
	private final double radius;
	private final double oldRadius;
	private final double girth;
	private final int flutes;
	private final double flutePhase;

	BottleProportions(BottleParameters p, GenerationRequest request, double age) {
		this.p = p;
		seed = request.seed();
		double standFactor = p.stands().get(stand(p, request));
		Rng proportions = Rng.of(seed, "proportions");
		double heightScale = proportions.range(0.93, 1.07);
		double radiusScale = proportions.range(0.92, 1.08);
		height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		top = height - LEAVES - 1;
		int oldHeight = (int) Math.max(6, Math.round(p.height().at(1) * heightScale));
		oldTop = oldHeight - LEAVES - 1;
		radius = p.radius().at(age) * radiusScale;
		oldRadius = p.radius().at(1) * radiusScale * standFactor;
		Rng trunk = Rng.of(seed, "trunk");
		oldBole = (int) Math.clamp(Math.round(oldHeight * trunk.range(p.bole())), 1, oldTop - 2);
		girth = p.girth().at(age) * trunk.range(0.95, 1.05);
		flutes = trunk.range(p.flutes());
		flutePhase = trunk.nextDouble() * TreeGenerator.TAU;
	}

	/**
	 * A limb from the trunk's end, or a twig from a limb's fork, with the cells {@code [x, y, z]} of it that show; none
	 * while the tree has not reached it.
	 *
	 * @param thick how many of its first cells are two blocks thick
	 */
	record Limb(String id, String parent, List<int[]> path, int thick, Orientation orientation) {
	}

	/** The leaves around one end: a limb's or the trunk's. {@code skirt} adds a layer below it, around a young stem. */
	record Tuft(String branch, Clump clump, int[] end, boolean skirt) {
		int underside() {
			return skirt ? end[1] - 1 : end[1];
		}
	}

	/** A shoot too low for any wood: a single leaf block. */
	boolean shoot() {
		return top < 0;
	}

	@Override
	public int height() {
		return height;
	}

	/** The underside of the lowest tuft. */
	@Override
	public int crownBase() {
		return shoot() ? 0 : tufts(limbs()).stream().mapToInt(Tuft::underside).min().orElseThrow();
	}

	/** One clump for each tuft, around the end that carries it. */
	@Override
	public List<Clump> crown() {
		return shoot() ? List.of() : tufts(limbs()).stream().map(Tuft::clump).toList();
	}

	@Override
	public Set<Column> foot() {
		Set<Column> foot = new HashSet<>();
		if (!shoot()) {
			layer(0).forEach(cell -> foot.add(new Column(cell[0], cell[1])));
			roots().forEach(cell -> foot.add(new Column(cell[0], cell[1])));
		}
		return foot;
	}

	/** The trunk's height in blocks: up to its limbs, or up into the crown of a tree without any. */
	int bole() {
		return Math.min(oldBole, top + 1);
	}

	/**
	 * The trunk's cells {@code [x, z]} at height {@code y}: a full disc with its grooves cut in. It narrows upwards and
	 * widens with age, so every layer rests on the one below and an older trunk holds the younger one.
	 */
	List<int[]> layer(int y) {
		return cells(girth * p.profile().at((double) y / Math.max(1, bole() - 1)), 0);
	}

	/** The cells {@code [x, z]} of the roots at the ground: the ridges between the grooves run out into them. */
	List<int[]> roots() {
		if (girth < ROOTS_FROM) {
			return List.of();
		}
		double foot = girth * p.profile().at(0);
		return cells(foot, ROOTS).stream().filter(cell -> !covers(foot, 0, cell[0], cell[1])
				&& Arrays.stream(Face.HORIZONTAL).anyMatch(face -> covers(foot, 0, cell[0] + face.dx, cell[1] + face.dz)))
				.toList();
	}

	private List<int[]> cells(double across, double ridge) {
		int span = (int) Math.ceil(across + ridge);
		List<int[]> cells = new ArrayList<>();
		for (int x = -span; x <= span; x++) {
			for (int z = -span; z <= span; z++) {
				if (covers(across, ridge, x, z)) {
					cells.add(new int[] {x, z});
				}
			}
		}
		return cells;
	}

	/** Whether a disc of radius {@code across}, longer by {@code ridge} on its ridges, covers a cell. */
	private boolean covers(double across, double ridge, int x, int z) {
		if (x == 0 && z == 0) {
			return true;
		}
		double wave = StrictMath.cos(flutes * StrictMath.atan2(z, x) + flutePhase);
		return Math.hypot(x, z) <= across * (1 - p.fluteDepth() * (1 - wave) / 2) + ridge * Math.max(0, wave);
	}

	/** Every limb of the old tree, each followed by its twigs, with the part of it that shows. */
	List<Limb> limbs() {
		List<Limb> limbs = new ArrayList<>();
		int count = Rng.of(seed, "limbs").range(p.limbs());
		double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
		for (int slot = 0; slot <= count; slot++) {
			Rng rng = Rng.of(seed, "limb", slot);
			double angle = rotation + (slot + rng.range(-JITTER, JITTER)) * TreeGenerator.TAU / count;
			// The last one rises from the middle, over the trunk's end.
			boolean middle = slot == count;
			double edge = oldRadius - p.tufts().max();
			double reach = edge * (middle ? MIDDLE_REACH : rng.range(p.reach()));
			// From the trunk's heart, so a limb hangs on the thin trunk of a young tree as well.
			int[] start = {0, oldBole - 1, 0};
			int[] elbow = at(angle, reach * ELBOW_OUT, (int) Math.round(start[1] + (oldTop - start[1]) * ELBOW_UP));
			int[] end = at(angle, reach, oldTop - (!middle && rng.chance(LOWER) ? 1 : 0));
			String id = "b0." + slot;
			List<int[]> path = new ArrayList<>(UmbrellaProportions.stair(start, elbow));
			int fork = path.size();
			path.addAll(after(elbow, end));
			limbs.add(limb(id, TreeGenerator.TRUNK, path, fork, UmbrellaProportions.orientation(start, end)));
			// The middle one's twigs spread all around, so its tufts close over the trunk's end.
			double side = (rng.chance(0.5) ? 1 : -1) * TreeGenerator.TAU / (middle ? 1 : count);
			int[] outer = at(angle + side * rng.range(OUTER_TURN), reach * rng.range(OUTER_TWIG), end[1]);
			int[] inner = at(angle - side * rng.range(INNER_TURN), reach * rng.range(INNER_TWIG), oldTop);
			limbs.add(twig(slot, 0, elbow, outer));
			limbs.add(twig(slot, 1, elbow, inner));
		}
		return limbs;
	}

	private Limb twig(int slot, int twig, int[] fork, int[] end) {
		return limb("b1." + slot + "." + twig, "b0." + slot, after(fork, end), 0,
				UmbrellaProportions.orientation(fork, end));
	}

	private Limb limb(String id, String parent, List<int[]> path, int thick, Orientation orientation) {
		List<int[]> shown = path.stream().takeWhile(cell -> cell[1] <= top).toList();
		return new Limb(id, parent, shown, girth < THICK_FROM ? 0 : Math.min(thick, shown.size()), orientation);
	}

	/** The tufts on the grown ends of {@code limbs}, or the one on a trunk that has no limbs yet. */
	List<Tuft> tufts(List<Limb> limbs) {
		List<Tuft> tufts = new ArrayList<>();
		for (Limb limb : limbs) {
			if (!limb.path.isEmpty()) {
				Rng rng = Rng.of(seed, "tuft " + limb.id);
				int[] end = limb.path.getLast();
				double reach = Math.min(radius, rng.range(p.tufts()));
				tufts.add(new Tuft(limb.id, new Clump(end[0] + rng.range(-0.4, 0.4), end[1], end[2]
						+ rng.range(-0.4, 0.4), reach), end, false));
			}
		}
		if (tufts.isEmpty()) {
			tufts.add(new Tuft(TreeGenerator.TRUNK, new Clump(0, top, 0, radius), new int[] {0, top, 0},
					top >= SKIRT_FROM));
		}
		return tufts;
	}

	private static int[] at(double angle, double distance, int y) {
		return new int[] {(int) Math.round(distance * StrictMath.cos(angle)), y,
				(int) Math.round(distance * StrictMath.sin(angle))};
	}

	/** The stair from one cell to another without its first cell, which belongs to what it leaves. */
	private static List<int[]> after(int[] from, int[] to) {
		List<int[]> stair = UmbrellaProportions.stair(from, to);
		return stair.subList(1, stair.size());
	}

	private static String stand(BottleParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a bottle tree reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(TreeGenerator.STAND, BottleParameters.OPEN);
		if (!p.stands().containsKey(stand)) {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ p.stands().keySet().stream().sorted().toList(), Fields.at("environment", TreeGenerator.STAND));
		}
		return stand;
	}
}
