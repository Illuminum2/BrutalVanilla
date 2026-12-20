package brutalvanilla.objects;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * A conifer's growth habit where the wind beats it down, its {@code krummholz} block; see the README for each field.
 *
 * @param height the mat's height in blocks by age
 * @param radius half the mat's length along the wind by age
 * @param spread how far a seed's height and radius each stray from the growth, as a share
 * @param tear the share of the columns near the mat's outline that the wind has torn out
 * @param lee how far the mat's middle lies downwind of the trunk, as a share of its radius
 * @param breadth the mat's width across the wind as a share of its length
 * @param stems how many stems creep out from the trunk
 * @param leaderFrom the age from which a leader rises over the mat
 * @param leaderChance the share of seeds that get one
 * @param leaderHeight blocks the leader stands over the mat's second layer at age 1
 */
public record KrummholzParameters(Curve height, Curve radius, double spread, double tear, Range lee, double breadth,
		IntRange stems, double leaderFrom, double leaderChance, IntRange leaderHeight) {

	static KrummholzParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "spread", "tear", "lee", "breadth", "stems", "leader"));
		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));
		String leaderPath = Fields.at(path, "leader");
		JsonObject leader = f.object(f.required(json, "leader", path), leaderPath);
		f.only(leader, leaderPath, Set.of("from", "chance", "height"));
		return new KrummholzParameters(growth.height(), growth.radius(),
				f.number(f.required(json, "spread", path), Fields.at(path, "spread"), 0, 0.5),
				f.number(f.required(json, "tear", path), Fields.at(path, "tear"), 0, 0.5),
				f.range(f.required(json, "lee", path), Fields.at(path, "lee"), 0, 0.8),
				f.number(f.required(json, "breadth", path), Fields.at(path, "breadth"), 0.5, 1),
				f.intRange(f.required(json, "stems", path), Fields.at(path, "stems"), 1, 6),
				f.number(f.required(leader, "from", leaderPath), Fields.at(leaderPath, "from"), 0, 1),
				f.number(f.required(leader, "chance", leaderPath), Fields.at(leaderPath, "chance"), 0, 1),
				f.intRange(f.required(leader, "height", leaderPath), Fields.at(leaderPath, "height"), 2, 8));
	}
}
