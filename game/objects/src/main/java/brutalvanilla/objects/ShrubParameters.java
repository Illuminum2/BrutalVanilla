package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The parameters of a shrub tree ({@code tree}, {@code shrub}); see the README for each field.
 *
 * @param height height in blocks by age, to the top of the tallest stem's leaves
 * @param radius how far out the thicket reaches in blocks by age
 * @param heightSpread a seed's height varies by this share up and down
 * @param stands each stand's factors; {@code open} is the default
 * @param stems how many stems, the first one in the middle included
 * @param joining the ages at which the second and the last stem have come up
 * @param share a stem's height as a share of the first one's
 * @param foot how far from the middle a stem stands, in blocks
 * @param reach how far out a stem's leaves reach, as a share of the radius
 * @param ground the chance that a stem around the first one has leaves down to the ground
 * @param leafRadius the radius of a stem's leaves in blocks by age
 * @param flat the height of a stem's leaves as a share of their width
 * @param roughness the chance that a leaf at the rim is missing
 */
public record ShrubParameters(Curve height, Curve radius, double heightSpread, Map<String, Stand> stands,
		IntRange stems, Range joining, Range share, Range foot, Range reach, double ground, Curve leafRadius,
		Range flat, double roughness) implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";

	/**
	 * What growing in a stand does to the open form.
	 *
	 * @param height the factor on the height
	 * @param spread the factor on the radius
	 */
	public record Stand(double height, double spread) {
	}

	public ShrubParameters {
		stands = Map.copyOf(stands);
	}

	static ShrubParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "height_spread", "stands", "stems", "leaves"));
		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));
		double heightSpread = f.number(f.required(json, "height_spread", path), Fields.at(path, "height_spread"), 0, 0.3);

		String standsPath = Fields.at(path, "stands");
		JsonObject standsJson = f.object(f.required(json, "stands", path), standsPath);
		Map<String, Stand> stands = new LinkedHashMap<>();
		for (String key : standsJson.keySet()) {
			String standPath = Fields.at(standsPath, key);
			JsonObject stand = f.object(standsJson.get(key), standPath);
			f.only(stand, standPath, Set.of("height", "spread"));
			stands.put(key, new Stand(
					f.number(f.required(stand, "height", standPath), Fields.at(standPath, "height"), 0.25, 2),
					f.number(f.required(stand, "spread", standPath), Fields.at(standPath, "spread"), 0.25, 2)));
		}
		if (!stands.containsKey(OPEN)) {
			throw f.error(Fields.at(standsPath, OPEN), "missing field open: the thicket in the open");
		}

		String stemsPath = Fields.at(path, "stems");
		JsonObject stems = f.object(f.required(json, "stems", path), stemsPath);
		f.only(stems, stemsPath, Set.of("count", "joining", "height", "foot", "reach"));
		IntRange count = f.intRange(f.required(stems, "count", stemsPath), Fields.at(stemsPath, "count"), 2, 8);
		Range joining = f.range(f.required(stems, "joining", stemsPath), Fields.at(stemsPath, "joining"), 0, 1);
		Range share = f.range(f.required(stems, "height", stemsPath), Fields.at(stemsPath, "height"), 0.3, 1);
		Range foot = f.range(f.required(stems, "foot", stemsPath), Fields.at(stemsPath, "foot"), 1, 4);
		Range reach = f.range(f.required(stems, "reach", stemsPath), Fields.at(stemsPath, "reach"), 0.4, 1);

		String leavesPath = Fields.at(path, "leaves");
		JsonObject leaves = f.object(f.required(json, "leaves", path), leavesPath);
		f.only(leaves, leavesPath, Set.of("ground", "radius", "flat", "roughness"));
		double ground = leaves.has("ground") ? f.number(leaves.get("ground"), Fields.at(leavesPath, "ground"), 0, 1) : 0;
		Curve leafRadius = BroadleafParameters.byAge(f, f.required(leaves, "radius", leavesPath),
				Fields.at(leavesPath, "radius"), 0.5, 4, true);
		Range flat = f.range(f.required(leaves, "flat", leavesPath), Fields.at(leavesPath, "flat"), 0.2, 1.5);
		double roughness = f.number(f.required(leaves, "roughness", leavesPath), Fields.at(leavesPath, "roughness"), 0, 1);

		return new ShrubParameters(growth.height(), growth.radius(), heightSpread, stands, count, joining, share, foot,
				reach, ground, leafRadius, flat, roughness);
	}
}
