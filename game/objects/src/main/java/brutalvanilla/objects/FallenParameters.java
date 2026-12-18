package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A species' fallen tree (084), built by its own generator with the species' materials. How often one appears is the
 * land type's business, not the library's.
 *
 * @param length the log's length in blocks
 * @param brokenBranches whether broken branches leave stubs ({@code "broken"}) or none show ({@code "none"})
 * @param conditions the weight of each condition
 * @param attachments the growths the placer may put on it, passed on to the placer
 */
public record FallenParameters(IntRange length, boolean brokenBranches, Map<Condition, Double> conditions,
		List<String> attachments) {

	public FallenParameters {
		conditions = Map.copyOf(conditions);
		attachments = List.copyOf(attachments);
	}

	static FallenParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("length", "branches", "variants", "attachments"));
		IntRange length = f.intRange(f.required(json, "length", path), Fields.at(path, "length"), 1, 64);

		String branchesPath = Fields.at(path, "branches");
		String branches = f.string(f.required(json, "branches", path), branchesPath);
		if (!branches.equals("broken") && !branches.equals("none")) {
			throw f.error(branchesPath, "branches is broken or none, got " + branches);
		}

		String variantsPath = Fields.at(path, "variants");
		JsonObject variants = f.object(f.required(json, "variants", path), variantsPath);
		Map<Condition, Double> conditions = new EnumMap<>(Condition.class);
		double total = 0;
		for (String name : variants.keySet()) {
			Condition condition = Condition.byId(name);
			if (condition == null) {
				throw f.error(Fields.at(variantsPath, name), "unknown condition " + name
						+ "; conditions: fresh, weathered, decayed");
			}
			double weight = f.number(variants.get(name), Fields.at(variantsPath, name), 0, 1000);
			conditions.put(condition, weight);
			total += weight;
		}
		if (total <= 0) {
			throw f.error(variantsPath, "at least one condition needs a weight above 0");
		}

		List<String> attachments = new ArrayList<>();
		if (json.has("attachments")) {
			String attachmentsPath = Fields.at(path, "attachments");
			JsonArray list = f.array(json.get("attachments"), attachmentsPath);
			for (int i = 0; i < list.size(); i++) {
				attachments.add(f.string(list.get(i), Fields.at(attachmentsPath, i)));
			}
		}
		return new FallenParameters(length, branches.equals("broken"), conditions, attachments);
	}

	/** The weight of {@code condition}, 0 if the species leaves it out. */
	public double weight(Condition condition) {
		return conditions.getOrDefault(condition, 0.0);
	}

}
