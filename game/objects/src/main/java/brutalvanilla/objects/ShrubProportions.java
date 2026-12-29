package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One seed's shrub at one age: its stems and the leaves on their ends. The old shrub's stems are drawn, and a younger
 * one shows those that have come up, as far as they have grown.
 */
final class ShrubProportions implements TreeProportions {
	/** How far a stem strays from its slot's angle, in slots. */
	private static final double JITTER = 0.3;
	/** Leaves above a stem's highest log. */
	private static final int COVER = 1;
	/** How much smaller or larger than the others' a stem's leaves are. */
	private static final Range LEAF_SCALE = new Range(0.8, 1.2);

	private final ShrubParameters p;
	private final long seed;
	private final double age;
	private final ShrubParameters.Stand stand;
	private final double heightScale;
	private final double leafRadius;
	private final int height;
	private final List<Stem> stems;

	ShrubProportions(ShrubParameters p, GenerationRequest request, double age) {
		this.p = p;
		this.age = age;
		seed = request.seed();
		stand = stand(p, request);
		heightScale = 1 + Rng.of(seed, "proportions").range(-p.heightSpread(), p.heightSpread());
		height = (int) Math.max(1, Math.round(heightAt(age)));
		leafRadius = p.leafRadius().at(age);
		stems = grownStems();
	}

	/**
	 * A stem from the ground to the middle of its leaves.
	 *
	 * @param path its cells {@code [x, y, z]}, face to face; none while it has not come up
	 */
	record Stem(String id, List<int[]> path) {
		int[] end() {
			return path.getLast();
		}
	}

	/** A shoot too low for any wood: a single leaf block. */
	boolean shoot() {
		return stems.getFirst().path.isEmpty();
	}

	/** Every stem of the old shrub, the one in the middle first. */
	List<Stem> stems() {
		return stems;
	}

	/** The leaves: a tuft on each stem's end, and a small one at the foot of a stem with leaves down to the ground. */
	TuftedCrown leaves() {
		double edge = p.radius().at(age) * stand.spread() + 0.5;
		List<LeafCrown.Tip> tips = new ArrayList<>();
		for (Stem stem : stems) {
			if (stem.path.isEmpty()) {
				continue;
			}
			int[] end = stem.end();
			double room = edge - Math.sqrt(end[0] * end[0] + end[2] * end[2]);
			tips.add(new LeafCrown.Tip(end[0], end[1], end[2], stem.id,
					Math.min(room, leafRadius * leafScale(stem.id))));
			if (stem != stems.getFirst() && end[1] > 1 && Rng.of(seed, "ground " + stem.id).chance(p.ground())) {
				int[] foot = stem.path.getFirst();
				tips.add(new LeafCrown.Tip(foot[0], foot[1], foot[2], stem.id, 0));
			}
		}
		return new TuftedCrown(seed, p.flat(), p.roughness(), tips, 0);
	}

	@Override
	public int height() {
		return height;
	}

	@Override
	public int crownBase() {
		return shoot() ? 0 : leaves().lowest();
	}

	@Override
	public List<Clump> crown() {
		return shoot() ? List.of() : leaves().clumps();
	}

	@Override
	public Set<Column> foot() {
		Set<Column> foot = new HashSet<>();
		stems.stream().flatMap(stem -> stem.path.stream()).filter(cell -> cell[1] == 0)
				.forEach(cell -> foot.add(new Column(cell[0], cell[2])));
		return foot;
	}

	private double leafScale(String stem) {
		return Rng.of(seed, "leaves " + stem).range(LEAF_SCALE);
	}

	private List<Stem> grownStems() {
		List<Stem> stems = new ArrayList<>();
		stems.add(new Stem(TreeGenerator.TRUNK, column(0, 0, height - COVER)));
		Set<List<Integer>> taken = new HashSet<>();
		column(0, 0, logs(1, 1)).forEach(cell -> taken.add(key(cell)));
		int around = Rng.of(seed, "stems").range(p.stems()) - 1;
		double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
		double edge = p.radius().at(1) * stand.spread();
		for (int slot = 0; slot < around; slot++) {
			Rng rng = Rng.of(seed, "stem", slot);
			double angle = rotation + (slot + rng.range(-JITTER, JITTER)) * TreeGenerator.TAU / around;
			double distance = rng.range(p.foot());
			double share = rng.range(p.share());
			String id = "b0." + slot;
			double out = Math.max(distance, (edge - p.leafRadius().at(1) * leafScale(id)) * rng.range(p.reach()));
			int x = (int) Math.round(distance * StrictMath.cos(angle));
			int z = (int) Math.round(distance * StrictMath.sin(angle));
			// The old stem's path, so a younger one stands on the same line.
			int oldLogs = Math.max(1, logs(share, 1));
			List<int[]> path = UmbrellaProportions.stair(new int[] {x, 0, z}, new int[] {
					(int) Math.round(out * StrictMath.cos(angle)), oldLogs - 1,
					(int) Math.round(out * StrictMath.sin(angle))});
			if (path.stream().anyMatch(cell -> taken.contains(key(cell)))) {
				// No room beside the others.
				continue;
			}
			path.forEach(cell -> taken.add(key(cell)));
			int logs = height <= COVER || age < joins(slot, around) ? 0 : Math.max(1, logs(share, age));
			stems.add(new Stem(id, path.stream().takeWhile(cell -> cell[1] < logs).toList()));
		}
		return stems;
	}

	/** The age at which a stem comes up. */
	private double joins(int slot, int around) {
		return p.joining().min() + (p.joining().max() - p.joining().min()) * slot / Math.max(1, around - 1);
	}

	private int logs(double share, double age) {
		return (int) Math.round(heightAt(age) * share) - COVER;
	}

	private double heightAt(double age) {
		return p.height().at(age) * heightScale * stand.height();
	}

	private static List<Integer> key(int[] cell) {
		return List.of(cell[0], cell[1], cell[2]);
	}

	private static List<int[]> column(int x, int z, int logs) {
		List<int[]> cells = new ArrayList<>();
		for (int y = 0; y < logs; y++) {
			cells.add(new int[] {x, y, z});
		}
		return cells;
	}

	private static ShrubParameters.Stand stand(ShrubParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a shrub reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(TreeGenerator.STAND, ShrubParameters.OPEN);
		if (!p.stands().containsKey(stand)) {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ p.stands().keySet().stream().sorted().toList(), Fields.at("environment", TreeGenerator.STAND));
		}
		return p.stands().get(stand);
	}
}
