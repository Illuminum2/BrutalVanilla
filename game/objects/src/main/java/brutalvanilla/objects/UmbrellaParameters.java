package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The parameters of an umbrella tree ({@code tree}, {@code umbrella}); see the README for each field.
 *
 * @param height height in blocks by age, to the top of the highest plate
 * @param radius a plate's radius in blocks by age
 * @param stands the limbs' reach factor for each stand; {@code open} is the default
 * @param lean the trunk's sideways offset at the fork per block of its height
 * @param fork where the trunk forks, as a fraction of the old height
 * @param limbs limbs from the fork
 * @param reach how far a limb's end lies from the fork, as a fraction of the old plate radius
 * @param drop blocks a limb's end sits below the highest one
 * @param leader whether a leader climbs from the fork to a plate at the canopy's centre
 * @param spurAge the age from which a limb may carry a spur to a second, smaller plate
 * @param spurChance the chance that a limb carries a spur
 * @param thickness a plate's layers
 * @param size a plate's radius as a fraction of the radius by age
 * @param dome blocks each layer of a plate draws in from the layer below
 * @param ragged how far a plate's edge draws in between its lobes, as a fraction of its radius
 */
public record UmbrellaParameters(Curve height, Curve radius, Map<String, Double> stands, Range lean, Range fork,
		IntRange limbs, Range reach, IntRange drop, boolean leader, double spurAge, double spurChance,
		IntRange thickness, Range size, double dome, double ragged)
		implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";

	public UmbrellaParameters {
		stands = Map.copyOf(stands);
	}

	static UmbrellaParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "stands", "trunk", "limbs", "plates"));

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
		f.only(limbs, limbsPath, Set.of("count", "reach", "drop", "leader", "spur_age", "spur_chance"));
		// Each limb leaves the fork through its own trunk face, so there are at most four.
		IntRange count = f.intRange(f.required(limbs, "count", limbsPath), Fields.at(limbsPath, "count"), 1, 4);
		Range reach = f.range(f.required(limbs, "reach", limbsPath), Fields.at(limbsPath, "reach"), 0, 3);
		IntRange drop = f.intRange(f.required(limbs, "drop", limbsPath), Fields.at(limbsPath, "drop"), 0, 8);
		boolean leader = f.bool(f.required(limbs, "leader", limbsPath), Fields.at(limbsPath, "leader"));
		double spurAge = f.number(f.required(limbs, "spur_age", limbsPath), Fields.at(limbsPath, "spur_age"), 0, 1);
		double spurChance = f.number(f.required(limbs, "spur_chance", limbsPath), Fields.at(limbsPath,
				"spur_chance"), 0, 1);

		String platesPath = Fields.at(path, "plates");
		JsonObject plates = f.object(f.required(json, "plates", path), platesPath);
		f.only(plates, platesPath, Set.of("thickness", "size", "dome", "ragged"));
		IntRange thickness = f.intRange(f.required(plates, "thickness", platesPath),
				Fields.at(platesPath, "thickness"), 1, 3);
		Range size = f.range(f.required(plates, "size", platesPath), Fields.at(platesPath, "size"), 0.25, 2);
		double dome = f.number(f.required(plates, "dome", platesPath), Fields.at(platesPath, "dome"), 0, 3);
		double ragged = f.number(f.required(plates, "ragged", platesPath), Fields.at(platesPath, "ragged"), 0, 1);

		return new UmbrellaParameters(growth.height(), growth.radius(), stands, lean, fork, count, reach, drop,
				leader, spurAge, spurChance, thickness, size, dome, ragged);
	}
}
