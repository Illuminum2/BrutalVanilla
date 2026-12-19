package brutalvanilla.objects;

import java.util.List;
import java.util.Set;

/**
 * The proportions of one standing tree, worked out from its request before any block is placed; its generator builds
 * the tree from the same figures. {@link Generator#proportions} gives them. The crown and the foot are worked out at
 * each call, so a caller pays only for what it asks.
 */
public interface TreeProportions {
	/**
	 * The height the tree grows to, in blocks. A conifer is exactly as high; the top leaves of another shape can end
	 * a block or two above or below it.
	 */
	int height();

	/** The height above the ground at which the crown starts: where a conifer's boughs, or another tree's limbs, begin. */
	int crownBase();

	/**
	 * The clumps that make up the crown, at the figures the leaves are grown around. Ragged rims, bays and holes are
	 * left to the leaves.
	 */
	List<Clump> crown();

	/** The columns the tree stands on: exactly those with wood, root or trunk, in the layer at y = 0. */
	Set<Column> foot();

	/** Leaves around a centre, in block positions (a block's centre is a whole number), and how far out they reach. */
	record Clump(double x, double y, double z, double radius) {
	}

	/** A column of blocks beside the object's origin. */
	record Column(int x, int z) {
	}
}
