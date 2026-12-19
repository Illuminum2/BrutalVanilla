package brutalvanilla.objects;

import brutalvanilla.objects.FieldstoneParameters.Outline;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Fieldstones: single stones from one block to a few across, lying turned and tilted with their lower part in the
 * ground (blocks below y = 0). The outline is a rounded stone, a flat slab, a wedge or a split stone whose halves
 * join under the ground. A second and a third stone lie in it as patches: each grows from
 * the block where a slow noise peaks to the neighbours where it runs highest, up to its share.
 */
final class FieldstoneGenerator {
	private static final double TAU = 2 * Math.PI;
	/** Blocks between the noise lattice points of the surface and of the patches. */
	private static final double SURFACE_SCALE = 2;
	private static final double PATCH_SCALE = 3;
	/** The shorter sides as a share of the longest, and the height of the outlines. */
	private static final Range BREADTH = new Range(0.65, 0.95);
	private static final Range ROUND_HEIGHT = new Range(0.65, 0.95);
	private static final Range SLAB_HEIGHT = new Range(0.3, 0.45);
	private static final Range WEDGE_HEIGHT = new Range(0.75, 1.1);
	/** How square a stone's corners are: the exponent of its superellipsoid. */
	private static final double ROUND = 2.2;
	private static final double SQUARE = 5;
	/** The steepest lean, as rise per block, of a slab and of the other outlines. */
	private static final double SLAB_TILT = 0.35;
	private static final double TILT = 0.15;
	/** A split stone is at least this long, and its gap this wide; the gap lies near the middle. */
	private static final double SPLIT_FROM = 3.5;
	private static final double GAP = 1.1;
	private static final double GAP_OFFSET = 0.15;
	/** A stone this long lies at least one block deep in the ground, also a flat one; shorter ones lie on it. */
	private static final double SUNK_FROM = 3;
	private static final double SUNK_BOTTOM = -1.2;
	/** The smallest stone that shows a second stone, and a third, in blocks. */
	private static final int TWO_STONES = 6;
	private static final int THREE_STONES = 16;

	private FieldstoneGenerator() {
	}

	static GeneratedObject generate(Definition definition, FieldstoneParameters p, GenerationRequest request) {
		long seed = request.seed();
		Rng rng = Rng.of(seed, "fieldstone");
		double drawn = rng.nextDouble();
		double size = p.size().min() + (p.size().max() - p.size().min()) * drawn * (1 + drawn) / 2;
		Outline outline = outline(p.outlines(), rng.nextDouble());
		if (outline == Outline.SPLIT && size < SPLIT_FROM) {
			outline = Outline.ROUNDED;
		}
		double breadth = size * rng.range(BREADTH);
		double height = size * rng.range(switch (outline) {
			case SLAB -> SLAB_HEIGHT;
			case WEDGE -> WEDGE_HEIGHT;
			case ROUNDED, SPLIT -> ROUND_HEIGHT;
		});
		double power = outline == Outline.SLAB || outline == Outline.WEDGE ? SQUARE : ROUND;
		double bearing = rng.nextDouble() * TAU;
		double cos = StrictMath.cos(bearing), sin = StrictMath.sin(bearing);
		double steepest = outline == Outline.SLAB ? SLAB_TILT : TILT;
		double tilt = rng.range(-steepest, steepest);
		double gap = rng.range(-GAP_OFFSET, GAP_OFFSET) * size;
		// The middle of an even side lies between two blocks.
		double middle = Math.round(size) % 2 == 0 ? 0.5 : 0;
		double bottom = -0.5 - height * rng.range(p.sunk());
		if (size >= SUNK_FROM) {
			bottom = Math.min(bottom, SUNK_BOTTOM);
		}
		double centre = bottom + height / 2;

		int reach = (int) Math.ceil(size / 2 * (1 + p.roughness())) + 1;
		List<int[]> cells = new ArrayList<>();
		for (int y = size < SUNK_FROM ? 0 : -reach; y <= 2 * reach; y++) {
			for (int z = -reach; z <= reach; z++) {
				for (int x = -reach; x <= reach; x++) {
					double along = (x - middle) * cos + (z - middle) * sin;
					double across = (z - middle) * cos - (x - middle) * sin;
					double u = along / (size / 2), v = across / (breadth / 2);
					double w = (y - centre - tilt * along) / (height / 2);
					double distance = StrictMath.pow(StrictMath.pow(Math.abs(u), power)
							+ StrictMath.pow(Math.abs(v), power) + StrictMath.pow(Math.abs(w), power), 1 / power);
					boolean inside = distance <= 1 + p.roughness() * BoulderGenerator.noise(seed, "rough",
							x / SURFACE_SCALE, y / SURFACE_SCALE, z / SURFACE_SCALE);
					boolean cut = outline == Outline.WEDGE && w > u
							|| outline == Outline.SPLIT && y >= 0 && Math.abs(along - gap) < GAP / 2;
					if (inside && !cut || x == 0 && y == 0 && z == 0 && outline != Outline.SPLIT) {
						cells.add(new int[] {x, y, z});
					}
				}
			}
		}

		Map<Long, String> roles = new HashMap<>();
		cells.forEach(cell -> roles.put(Geometry.key(cell[0], cell[1], cell[2]), definition.role("mass")));
		List<int[]> kept = BoulderGenerator.largestPiece(cells, roles);
		if (kept.size() >= TWO_STONES) {
			patch(seed, "vein", kept, rng.range(p.vein()), definition.role("vein"), roles);
		}
		if (kept.size() >= THREE_STONES) {
			patch(seed, "inclusion", kept, rng.range(p.inclusion()), definition.role("inclusion"), roles);
		}
		Geometry geometry = new Geometry();
		for (int[] cell : kept) {
			String role = roles.get(Geometry.key(cell[0], cell[1], cell[2]));
			geometry.add(cell[0], cell[1], cell[2], role, Orientation.NONE, null, role);
		}
		return new GeneratedObject(request, geometry.blocks(), null, geometry.attachments(), null,
				Geometry.frozen(geometry.measures()));
	}

	/** Grows one patch of {@code role} over a {@code share} of the cells, along the ridge of the noise {@code name}. */
	private static void patch(long seed, String name, List<int[]> cells, double share, String role,
			Map<Long, String> roles) {
		Map<Long, int[]> left = new HashMap<>();
		Map<int[], Double> level = new HashMap<>();
		for (int[] cell : cells) {
			left.put(Geometry.key(cell[0], cell[1], cell[2]), cell);
			level.put(cell, BoulderGenerator.noise(seed, name, cell[0] / PATCH_SCALE, cell[1] / PATCH_SCALE,
					cell[2] / PATCH_SCALE));
		}
		Comparator<int[]> highest = Comparator.<int[]>comparingDouble(level::get).reversed()
				.thenComparing(Arrays::compare);
		PriorityQueue<int[]> edge = new PriorityQueue<>(highest);
		int[] peak = cells.stream().min(highest).orElseThrow();
		left.remove(Geometry.key(peak[0], peak[1], peak[2]));
		edge.add(peak);
		for (int i = 0; i < Math.round(cells.size() * share); i++) {
			int[] cell = edge.remove();
			roles.put(Geometry.key(cell[0], cell[1], cell[2]), role);
			for (Face face : Face.values()) {
				int[] next = left.remove(Geometry.key(cell[0] + face.dx, cell[1] + face.dy, cell[2] + face.dz));
				if (next != null) {
					edge.add(next);
				}
			}
		}
	}

	private static Outline outline(Map<Outline, Double> weights, double draw) {
		double left = draw * weights.values().stream().sorted().mapToDouble(Double::doubleValue).sum();
		Outline last = null;
		for (Outline outline : Outline.values()) {
			double weight = weights.getOrDefault(outline, 0.0);
			if (weight > 0) {
				last = outline;
				left -= weight;
				if (left < 0) {
					return outline;
				}
			}
		}
		return last;
	}
}
