package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rounded boulders: a squashed ellipsoid with a roughened surface, partly sunk so its base is flat. A fractured one
 * loses a cap to a flat broken face and has a crack through its upper part; a planar vein of a contrasting role runs
 * through the mass, with scattered inclusions.
 */
final class BoulderGenerator {
	private static final double TAU = 2 * Math.PI;
	/** The share of the vertical semi-axis below ground. */
	private static final double BURIED = 0.35;
	/** Blocks between the noise lattice points that roughen the surface. */
	private static final double NOISE_SCALE = 2.0;

	private BoulderGenerator() {
	}

	static GeneratedObject generate(Definition definition, BoulderParameters p, GenerationRequest request) {
		long seed = request.seed();
		Rng rng = Rng.of(seed, "boulder");
		double rx = rng.range(p.radius());
		double rz = rng.range(p.radius());
		double ry = rng.range(p.squash()) * Math.max(rx, rz);
		double yaw = rng.nextDouble() * TAU;
		double[] facet = direction(rng, -0.3, 0.6);
		double facetCut = rng.range(0.55, 0.8);
		double[] crack = direction(rng, 0, 0);
		double crackOffset = rng.range(-0.4, 0.4) * Math.min(rx, rz);
		double crackFloor = rng.range(0.2, 0.5) * ry;
		double[] vein = direction(rng, -0.8, 0.8);
		double veinOffset = rng.range(-0.35, 0.35) * Math.min(rx, rz);
		double veinHalf = p.veinWidth() * (Math.abs(vein[0]) + Math.abs(vein[1]) + Math.abs(vein[2])) / 2;

		double cos = StrictMath.cos(yaw), sin = StrictMath.sin(yaw);
		double centre = ry * (1 - BURIED);
		int reach = (int) Math.ceil(Math.max(rx, rz) * (1 + p.roughness())) + 1;
		int top = (int) Math.ceil(centre + ry * (1 + p.roughness())) + 1;
		List<int[]> cells = new ArrayList<>();
		Map<Long, String> roles = new HashMap<>();
		for (int y = 0; y <= top; y++) {
			for (int z = -reach; z <= reach; z++) {
				for (int x = -reach; x <= reach; x++) {
					double lx = x * cos + z * sin, ly = y - centre, lz = -x * sin + z * cos;
					double distance = Math.sqrt(sq(lx / rx) + sq(ly / ry) + sq(lz / rz));
					if (distance > 1 + p.roughness() * noise(seed, "rough", x / NOISE_SCALE, y / NOISE_SCALE,
							z / NOISE_SCALE)) {
						continue;
					}
					if (p.fractured() && (dot(facet, lx / rx, ly / ry, lz / rz) > facetCut
							|| ly > crackFloor && Math.abs(dot(crack, lx, ly, lz) - crackOffset) < 0.5)) {
						continue;
					}
					String role;
					if (Math.abs(dot(vein, lx, ly, lz) - veinOffset) < veinHalf) {
						role = definition.role("vein");
					} else if (Rng.of(seed, "inclusion", x, y, z).chance(p.inclusions())) {
						role = definition.role("inclusion");
					} else {
						role = definition.role("mass");
					}
					cells.add(new int[] {x, y, z});
					roles.put(Geometry.key(x, y, z), role);
				}
			}
		}

		Geometry geometry = new Geometry();
		List<int[]> kept = largestPiece(cells, roles);
		for (int[] cell : kept) {
			String role = roles.get(Geometry.key(cell[0], cell[1], cell[2]));
			geometry.add(cell[0], cell[1], cell[2], role, Orientation.NONE, null, role);
		}
		return new GeneratedObject(request, geometry.blocks(), null, geometry.attachments(), null,
				Geometry.frozen(geometry.measures()));
	}

	/** The largest face-connected piece, the first found on a tie, in scan order. */
	static List<int[]> largestPiece(List<int[]> cells, Map<Long, String> filled) {
		Map<Long, Integer> piece = new HashMap<>();
		List<Integer> sizes = new ArrayList<>();
		for (int[] start : cells) {
			if (piece.containsKey(Geometry.key(start[0], start[1], start[2]))) {
				continue;
			}
			int id = sizes.size();
			int size = 0;
			ArrayDeque<int[]> open = new ArrayDeque<>();
			open.add(start);
			piece.put(Geometry.key(start[0], start[1], start[2]), id);
			while (!open.isEmpty()) {
				int[] cell = open.poll();
				size++;
				for (Face face : Face.values()) {
					int[] next = {cell[0] + face.dx, cell[1] + face.dy, cell[2] + face.dz};
					long key = Geometry.key(next[0], next[1], next[2]);
					if (filled.containsKey(key) && piece.putIfAbsent(key, id) == null) {
						open.add(next);
					}
				}
			}
			sizes.add(size);
		}
		int largest = 0;
		for (int i = 1; i < sizes.size(); i++) {
			if (sizes.get(i) > sizes.get(largest)) {
				largest = i;
			}
		}
		int keep = largest;
		return cells.stream().filter(cell -> piece.get(Geometry.key(cell[0], cell[1], cell[2])) == keep).toList();
	}

	/** A unit vector at a random bearing with its y component in [{@code minY}, {@code maxY}]. */
	private static double[] direction(Rng rng, double minY, double maxY) {
		double bearing = rng.nextDouble() * TAU;
		double y = rng.range(minY, maxY);
		double horizontal = Math.sqrt(1 - y * y);
		return new double[] {horizontal * StrictMath.cos(bearing), y, horizontal * StrictMath.sin(bearing)};
	}

	/** Smooth value noise in [-1, 1] over a unit lattice, one field per {@code name}. */
	static double noise(long seed, String name, double x, double y, double z) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
		double fx = smooth(x - ix), fy = smooth(y - iy), fz = smooth(z - iz);
		double sum = 0;
		for (int corner = 0; corner < 8; corner++) {
			int cx = corner & 1, cy = (corner >> 1) & 1, cz = (corner >> 2) & 1;
			double weight = (cx == 1 ? fx : 1 - fx) * (cy == 1 ? fy : 1 - fy) * (cz == 1 ? fz : 1 - fz);
			sum += weight * (Rng.of(seed, name, ix + cx, iy + cy, iz + cz).nextDouble() * 2 - 1);
		}
		return sum;
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	private static double dot(double[] v, double x, double y, double z) {
		return v[0] * x + v[1] * y + v[2] * z;
	}

	private static double sq(double v) {
		return v * v;
	}
}
