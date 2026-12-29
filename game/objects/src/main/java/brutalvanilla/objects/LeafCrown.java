package brutalvanilla.objects;

import java.util.List;

/** The leaves of a broadleaf tree: one body ({@link BroadleafCrown}) or a tuft at every limb's end ({@link TuftedCrown}). */
interface LeafCrown {
	/** A place the crown must cover: a limb's end or the leader's top, and how far the crown reaches past it. */
	record Tip(int x, int y, int z, String branch, double reach) {
	}

	/** A leaf the crown places, owned by the branch whose tip is nearest. */
	record Leaf(int x, int y, int z, String branch) {
	}

	List<Leaf> leaves();

	/** The crown's masses and the places they stand at. */
	List<TreeProportions.Clump> clumps();

	/** The highest the crown reaches over the places it covers. */
	int highest();

	/** Whether a cell lies within a few blocks of a cleft, where the cleft and the thinning after it cut leaves off. */
	boolean nearCleft(int x, int y, int z);

	/** The branch whose tip is nearest to a cell. */
	static String nearest(List<Tip> tips, int x, int y, int z) {
		String branch = null;
		double best = Double.MAX_VALUE;
		for (Tip tip : tips) {
			double dx = x - tip.x();
			double dy = y - tip.y();
			double dz = z - tip.z();
			double d = dx * dx + dy * dy + dz * dz;
			if (d < best) {
				best = d;
				branch = tip.branch();
			}
		}
		return branch;
	}
}
