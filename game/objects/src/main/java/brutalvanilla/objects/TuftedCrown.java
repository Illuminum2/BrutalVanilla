package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An open leaf crown: a flattened tuft around each place it covers, flat underneath, with nothing between them, so the
 * forks and the sky show. Tufts that touch grow into one.
 */
final class TuftedCrown implements LeafCrown {
	/** How far out in a tuft its rim starts, where roughness takes leaves, as a share of its radius squared. */
	private static final double RIM = 0.7;
	/** The least half axis: a tuft is at least three blocks across, and one layer lies over its wood. */
	private static final double LEAST = 1.5;

	/** One tuft: the place it covers and its half axes across and up. */
	private record Tuft(Tip tip, double across, double up) {
		/** Blocks of leaves below the limb's end: a tuft is flatter below, and a thin one lies on its wood. */
		private int under() {
			return (int) (up / 2);
		}

		/** How far out a block is, 1 at the rim. */
		private double out(int dx, int dz) {
			return (dx * dx + dz * dz) / (across * across);
		}

		private double share(int dx, int dy, int dz) {
			return out(dx, dz) + dy * dy / (up * up);
		}
	}

	/** The radius from which a tuft's rim is ragged; a smaller one would fall apart. */
	private static final double RAGGED = 2;

	private final long seed;
	private final double roughness;
	private final int floor;
	private final List<Tip> tips;
	private final List<Tuft> tufts;

	/**
	 * @param flat a tuft's height as a share of its width
	 * @param roughness the chance that a leaf at a tuft's rim is missing
	 * @param tips the places the crown covers
	 * @param floor the lowest height a leaf may have
	 */
	TuftedCrown(long seed, Range flat, double roughness, List<Tip> tips, int floor) {
		this.seed = seed;
		this.roughness = roughness;
		this.tips = tips;
		this.floor = floor;
		tufts = tips.stream().map(tip -> {
			double across = Math.max(LEAST, tip.reach());
			return new Tuft(tip, across, Math.max(LEAST, across * Rng.of(seed, "tuft " + tip.branch()).range(flat)));
		}).toList();
	}

	@Override
	public List<Leaf> leaves() {
		List<Leaf> leaves = new ArrayList<>();
		Set<Long> taken = new HashSet<>();
		for (Tuft tuft : tufts) {
			Tip tip = tuft.tip;
			int across = (int) tuft.across;
			// Wood is never left bare, even that below the floor.
			int lowest = Math.min(floor, tip.y() + 1);
			double missing = tuft.across < RAGGED ? 0 : roughness;
			for (int dy = -tuft.under(); dy <= (int) tuft.up; dy++) {
				for (int dx = -across; dx <= across; dx++) {
					for (int dz = -across; dz <= across; dz++) {
						int x = tip.x() + dx, y = tip.y() + dy, z = tip.z() + dz;
						boolean ragged = tuft.out(dx, dz) > RIM
								&& Rng.of(seed, "leaf", x, y, z).nextDouble() < missing;
						if (y >= lowest && tuft.share(dx, dy, dz) <= 1 && !ragged && taken.add(Geometry.key(x, y, z))) {
							leaves.add(new Leaf(x, y, z, LeafCrown.nearest(tips, x, y, z)));
						}
					}
				}
			}
		}
		return leaves;
	}

	@Override
	public List<TreeProportions.Clump> clumps() {
		return tufts.stream().map(tuft -> new TreeProportions.Clump(tuft.tip.x(), tuft.tip.y(), tuft.tip.z(),
				tuft.across)).toList();
	}

	@Override
	public int highest() {
		return tufts.stream().mapToInt(tuft -> tuft.tip.y() + (int) tuft.up).max().orElseThrow();
	}

	/** The lowest leaf's height. */
	int lowest() {
		return tufts.stream().mapToInt(tuft -> Math.max(Math.min(floor, tuft.tip.y() + 1),
				tuft.tip.y() - tuft.under())).min().orElseThrow();
	}

	@Override
	public boolean nearCleft(int x, int y, int z) {
		return false;
	}
}
