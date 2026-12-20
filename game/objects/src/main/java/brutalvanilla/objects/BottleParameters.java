package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The parameters of a bottle tree ({@code tree}, {@code bottle}); see the README for each field.
 *
 * @param height height in blocks by age, to the top of the flat crown
 * @param radius the crown's radius in blocks by age; while the tree has no limbs, that of its one tuft
 * @param stands the factor on the old crown's radius for each stand; {@code open} is the default
 * @param girth the trunk's radius at the ground in blocks by age
 * @param profile the trunk's radius by the share of its height, as a fraction of the girth
 * @param bole where the old trunk ends in its limbs, as a fraction of the old height
 * @param flutes grooves around the trunk
 * @param fluteDepth how deep a groove is, as a fraction of the trunk's radius
 * @param limbs limbs around the trunk's end, besides the one in the middle
 * @param reach how far out a limb ends, as a fraction of the way to the old crown's edge
 * @param tufts the radius of the tuft of leaves on each end, in blocks
 */
public record BottleParameters(Curve height, Curve radius, Map<String, Double> stands, Curve girth, Curve profile,
		Range bole, IntRange flutes, double fluteDepth, IntRange limbs, Range reach, Range tufts)
		implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";

	public BottleParameters {
		stands = Map.copyOf(stands);
	}

	static BottleParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "stands", "trunk", "limbs", "tufts"));

		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));

		String standsPath = Fields.at(path, "stands");
		JsonObject standsJson = f.object(f.required(json, "stands", path), standsPath);
		Map<String, Double> stands = new LinkedHashMap<>();
		for (String stand : standsJson.keySet()) {
			stands.put(stand, f.number(standsJson.get(stand), Fields.at(standsPath, stand), 0.25, 2));
		}
		if (!stands.containsKey(OPEN)) {
			throw f.error(Fields.at(standsPath, OPEN), "missing field open: the crown's radius in the open");
		}

		String trunkPath = Fields.at(path, "trunk");
		JsonObject trunk = f.object(f.required(json, "trunk", path), trunkPath);
		f.only(trunk, trunkPath, Set.of("girth", "profile", "bole", "flutes", "flute_depth"));
		Curve girth = curve(f, f.required(trunk, "girth", trunkPath), Fields.at(trunkPath, "girth"), 5, 1);
		Curve profile = curve(f, f.required(trunk, "profile", trunkPath), Fields.at(trunkPath, "profile"), 1, -1);
		Range bole = f.range(f.required(trunk, "bole", trunkPath), Fields.at(trunkPath, "bole"), 0.3, 0.8);
		IntRange flutes = f.intRange(f.required(trunk, "flutes", trunkPath), Fields.at(trunkPath, "flutes"), 3, 9);
		double fluteDepth = f.number(f.required(trunk, "flute_depth", trunkPath), Fields.at(trunkPath, "flute_depth"),
				0, 0.3);

		String limbsPath = Fields.at(path, "limbs");
		JsonObject limbs = f.object(f.required(json, "limbs", path), limbsPath);
		f.only(limbs, limbsPath, Set.of("count", "reach"));
		IntRange count = f.intRange(f.required(limbs, "count", limbsPath), Fields.at(limbsPath, "count"), 3, 8);
		Range reach = f.range(f.required(limbs, "reach", limbsPath), Fields.at(limbsPath, "reach"), 0.4, 1);

		String tuftsPath = Fields.at(path, "tufts");
		JsonObject tufts = f.object(f.required(json, "tufts", path), tuftsPath);
		f.only(tufts, tuftsPath, Set.of("radius"));
		Range radius = f.range(f.required(tufts, "radius", tuftsPath), Fields.at(tuftsPath, "radius"), 1, 5);

		return new BottleParameters(growth.height(), growth.radius(), stands, girth, profile, bole, flutes, fluteDepth,
				count, reach, radius);
	}

	/**
	 * A curve from 0 to 1 that only rises ({@code direction} 1) or only falls (-1): the trunk may grow nowhere thinner
	 * with age, so every log of a young tree is in the old one.
	 */
	private static Curve curve(Fields f, JsonElement json, String path, double most, int direction) {
		JsonArray points = f.array(json, path);
		if (points.size() < 2) {
			throw f.error(path, "expected at least two [position, radius] pairs");
		}
		double[] xs = new double[points.size()];
		double[] ys = new double[points.size()];
		for (int i = 0; i < points.size(); i++) {
			String pointPath = Fields.at(path, i);
			JsonArray point = f.array(points.get(i), pointPath);
			if (point.size() != 2) {
				throw f.error(pointPath, "expected [position, radius]");
			}
			xs[i] = f.number(point.get(0), Fields.at(pointPath, 0), 0, 1);
			ys[i] = f.number(point.get(1), Fields.at(pointPath, 1), 0, most);
			if (i > 0 && xs[i] <= xs[i - 1]) {
				throw f.error(Fields.at(pointPath, 0), "positions must rise");
			}
			if (i > 0 && direction * (ys[i] - ys[i - 1]) < 0) {
				throw f.error(Fields.at(pointPath, 1), direction > 0 ? "the girth may not fall with age"
						: "the trunk may not widen with height");
			}
		}
		if (xs[0] != 0 || xs[xs.length - 1] != 1) {
			throw f.error(path, "positions must run from 0 to 1");
		}
		return new Curve(xs, ys);
	}
}
