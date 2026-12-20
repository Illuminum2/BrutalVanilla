package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * A conifer's growth habit where the wind beats it down, its {@code krummholz} block; see the README for each field.
 *
 * @param height the height in blocks by age, with the needle over the stem
 * @param reach how far downwind of the root the stem's tip lies, by age
 * @param spread how far a seed's height and reach each stray from the growth, as a share
 * @param stems how many stems rise from the root
 * @param fan how far the further stems drift across the wind, in blocks per block downwind
 * @param flag blocks of needles that trail past a stem's tip
 * @param tear the share of the needles beside the stems that the wind has torn out
 */
public record KrummholzParameters(Curve height, Curve reach, double spread, IntRange stems, Range fan, IntRange flag,
		double tear) {

	static KrummholzParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "spread", "stems", "fan", "flag", "tear"));
		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));
		return new KrummholzParameters(growth.height(), growth.radius(),
				f.number(f.required(json, "spread", path), Fields.at(path, "spread"), 0, 0.5),
				f.intRange(f.required(json, "stems", path), Fields.at(path, "stems"), 1, 4),
				f.range(f.required(json, "fan", path), Fields.at(path, "fan"), 0, 1),
				f.intRange(f.required(json, "flag", path), Fields.at(path, "flag"), 1, 4),
				f.number(f.required(json, "tear", path), Fields.at(path, "tear"), 0, 0.5));
	}
}
