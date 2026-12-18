package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The parameters of an umbrella tree ({@code tree}, {@code umbrella}); see the README for each field.
 *
 * @param height height in blocks by age, to the top of the disc
 * @param radius the disc's least radius in blocks by age
 * @param stands the limbs' reach and the disc's radius factor for each stand; {@code open} is the default
 * @param lean the trunk's sideways offset at the fork per block of its height
 * @param fork where the trunk forks, as a fraction of the old height
 * @param limbs limbs from the fork
 * @param reach how far a limb's end lies from the fork, as a fraction of the old disc radius
 * @param pull how far the disc's centre moves from the limb ends' centroid towards the fork, 0 to 1
 * @param bays the deepest bay in the disc's rim, in blocks
 * @param tilt the chance that the disc's top steps up across one side instead of rising in the middle
 * @param hang the chance that a rim block has a single leaf hanging under it
 */
public record UmbrellaParameters(Curve height, Curve radius, Map<String, Double> stands, Range lean, Range fork,
		IntRange limbs, Range reach, double pull, double bays, double tilt, double hang) implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";

	public UmbrellaParameters {
		stands = Map.copyOf(stands);
	}

	static UmbrellaParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "stands", "trunk", "limbs", "disc"));

		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));

		String standsPath = Fields.at(path, "stands");
		JsonObject standsJson = f.object(f.required(json, "stands", path), standsPath);
		Map<String, Double> stands = new LinkedHashMap<>();
		for (String stand : standsJson.keySet()) {
			stands.put(stand, f.number(standsJson.get(stand), Fields.at(standsPath, stand), 0.25, 2));
		}
		if (!stands.containsKey(OPEN)) {
			throw f.error(Fields.at(standsPath, OPEN), "missing field open: the limbs' reach in the open");
		}

		String trunkPath = Fields.at(path, "trunk");
		JsonObject trunk = f.object(f.required(json, "trunk", path), trunkPath);
		f.only(trunk, trunkPath, Set.of("lean", "fork"));
		Range lean = f.range(f.required(trunk, "lean", trunkPath), Fields.at(trunkPath, "lean"), 0, 1);
		Range fork = f.range(f.required(trunk, "fork", trunkPath), Fields.at(trunkPath, "fork"), 0.1, 0.9);

		String limbsPath = Fields.at(path, "limbs");
		JsonObject limbs = f.object(f.required(json, "limbs", path), limbsPath);
		f.only(limbs, limbsPath, Set.of("count", "reach"));
		IntRange count = f.intRange(f.required(limbs, "count", limbsPath), Fields.at(limbsPath, "count"), 1, 6);
		Range reach = f.range(f.required(limbs, "reach", limbsPath), Fields.at(limbsPath, "reach"), 0, 1);

		String discPath = Fields.at(path, "disc");
		JsonObject disc = f.object(f.required(json, "disc", path), discPath);
		f.only(disc, discPath, Set.of("pull", "bays", "tilt", "hang"));
		double pull = f.number(f.required(disc, "pull", discPath), Fields.at(discPath, "pull"), 0, 1);
		double bays = f.number(f.required(disc, "bays", discPath), Fields.at(discPath, "bays"), 0, 3);
		double tilt = f.number(f.required(disc, "tilt", discPath), Fields.at(discPath, "tilt"), 0, 1);
		double hang = f.number(f.required(disc, "hang", discPath), Fields.at(discPath, "hang"), 0, 1);

		return new UmbrellaParameters(growth.height(), growth.radius(), stands, lean, fork, count, reach, pull, bays,
				tilt, hang);
	}
}
