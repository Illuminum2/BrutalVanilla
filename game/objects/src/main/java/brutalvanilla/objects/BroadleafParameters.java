package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The parameters of a broadleaf tree ({@code tree}, {@code broadleaf}); see the README for each field. Curves "by age"
 * are pairs {@code [age, value]} from age 0 to 1.
 *
 * @param height height in blocks by age
 * @param radius crown radius in blocks by age
 * @param leader the trunk's height as a share of the tree's height, by age
 * @param lean the most a trunk leans, in blocks sideways per block up
 * @param flareAge the age from which the trunk has root flares
 * @param flareRoots root flares around the base, of four sides
 * @param clearance blocks below the lowest limb and leaves by age, for each stand; {@code open} is the default
 * @param profile a limb's reach as a share of the crown radius by its fraction up the live crown
 * @param lowest the height of the lowest limb tier
 * @param tierSpacing blocks between limb tiers
 * @param perTier limbs per tier
 * @param reach a limb's length as a share of the local crown radius
 * @param rise a limb's angle above level where it leaves the trunk, in degrees: at the crown's base and at its top
 * @param riseJitter how far a limb's rise strays, in degrees
 * @param bend degrees a limb levels out per block of its length
 * @param splitAt the length along a limb at which it forks, in blocks
 * @param splitAngle degrees between a limb and its fork
 * @param deadAge the age from which a limb may have died
 * @param deadChance the chance that an old tree has a dead limb
 * @param stub logs a dead limb keeps once its outer part has broken off
 * @param leafRadius the horizontal radius of a leaf mass by age
 * @param flatness a leaf mass's height as a share of its width
 * @param underside how far a leaf mass reaches below its centre, as a share of its vertical radius
 * @param lift blocks a leaf mass's centre sits above its limb's tip
 * @param roughness how far the leaf mass's edge strays, as a share of its radius
 * @param inner the size of the leaf mass part-way along each main limb against the one at its end; 0 for none
 */
public record BroadleafParameters(Curve height, Curve radius, Curve leader, double lean, double flareAge,
		IntRange flareRoots, Map<String, Curve> clearance, Curve profile, int lowest, IntRange tierSpacing,
		IntRange perTier, Range reach, Range rise, double riseJitter, double bend, Range splitAt, Range splitAngle,
		double deadAge, double deadChance, IntRange stub, Curve leafRadius, double flatness, double underside,
		double lift, double roughness, double inner) implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";

	public BroadleafParameters {
		clearance = Map.copyOf(clearance);
	}

	static BroadleafParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "trunk", "crown", "limbs", "dead", "leaves"));

		String growthPath = Fields.at(path, "growth");
		Growth growth = Growth.read(f, f.required(json, "growth", path), growthPath);

		String trunkPath = Fields.at(path, "trunk");
		JsonObject trunk = f.object(f.required(json, "trunk", path), trunkPath);
		f.only(trunk, trunkPath, Set.of("leader", "lean", "flare_age", "flare_roots"));
		Curve leader = byAge(f, f.required(trunk, "leader", trunkPath), Fields.at(trunkPath, "leader"), 0.1, 1,
				false);
		double lean = f.number(f.required(trunk, "lean", trunkPath), Fields.at(trunkPath, "lean"), 0, 0.3);
		double flareAge = f.number(f.required(trunk, "flare_age", trunkPath), Fields.at(trunkPath, "flare_age"), 0,
				1);
		IntRange flareRoots = f.intRange(f.required(trunk, "flare_roots", trunkPath),
				Fields.at(trunkPath, "flare_roots"), 0, 4);

		String crownPath = Fields.at(path, "crown");
		JsonObject crown = f.object(f.required(json, "crown", path), crownPath);
		f.only(crown, crownPath, Set.of("clearance", "profile"));
		String clearancePath = Fields.at(crownPath, "clearance");
		JsonObject stands = f.object(f.required(crown, "clearance", crownPath), clearancePath);
		Map<String, Curve> clearance = new LinkedHashMap<>();
		for (String stand : stands.keySet()) {
			clearance.put(stand, byAge(f, stands.get(stand), Fields.at(clearancePath, stand), 0, 64, true));
		}
		if (!clearance.containsKey(OPEN)) {
			throw f.error(Fields.at(clearancePath, OPEN), "missing field open: the clearance of the open form");
		}
		Curve profile = ConiferParameters.profile(f, f.required(crown, "profile", crownPath),
				Fields.at(crownPath, "profile"));

		String limbsPath = Fields.at(path, "limbs");
		JsonObject limbs = f.object(f.required(json, "limbs", path), limbsPath);
		f.only(limbs, limbsPath, Set.of("lowest", "tier_spacing", "per_tier", "reach", "rise", "rise_jitter", "bend",
				"split_at", "split_angle"));
		int lowest = f.integer(f.required(limbs, "lowest", limbsPath), Fields.at(limbsPath, "lowest"), 1, 32);
		IntRange tierSpacing = f.intRange(f.required(limbs, "tier_spacing", limbsPath),
				Fields.at(limbsPath, "tier_spacing"), 1, 16);
		IntRange perTier = f.intRange(f.required(limbs, "per_tier", limbsPath), Fields.at(limbsPath, "per_tier"), 1,
				4);
		Range reach = f.range(f.required(limbs, "reach", limbsPath), Fields.at(limbsPath, "reach"), 0, 2);
		Range rise = f.range(f.required(limbs, "rise", limbsPath), Fields.at(limbsPath, "rise"), 0, 80);
		double riseJitter = f.number(f.required(limbs, "rise_jitter", limbsPath), Fields.at(limbsPath, "rise_jitter"),
				0, 45);
		double bend = f.number(f.required(limbs, "bend", limbsPath), Fields.at(limbsPath, "bend"), 0, 30);
		Range splitAt = f.range(f.required(limbs, "split_at", limbsPath), Fields.at(limbsPath, "split_at"), 1, 64);
		Range splitAngle = f.range(f.required(limbs, "split_angle", limbsPath), Fields.at(limbsPath, "split_angle"),
				0, 90);

		String deadPath = Fields.at(path, "dead");
		JsonObject dead = f.object(f.required(json, "dead", path), deadPath);
		f.only(dead, deadPath, Set.of("age", "chance", "stub"));
		double deadAge = f.number(f.required(dead, "age", deadPath), Fields.at(deadPath, "age"), 0, 1);
		double deadChance = f.number(f.required(dead, "chance", deadPath), Fields.at(deadPath, "chance"), 0, 1);
		IntRange stub = f.intRange(f.required(dead, "stub", deadPath), Fields.at(deadPath, "stub"), 1, 6);

		String leavesPath = Fields.at(path, "leaves");
		JsonObject leaves = f.object(f.required(json, "leaves", path), leavesPath);
		f.only(leaves, leavesPath, Set.of("radius", "flatness", "underside", "lift", "roughness", "inner"));
		Curve leafRadius = byAge(f, f.required(leaves, "radius", leavesPath), Fields.at(leavesPath, "radius"), 0, 8,
				false);
		double flatness = f.number(f.required(leaves, "flatness", leavesPath), Fields.at(leavesPath, "flatness"), 0.2,
				2);
		double underside = f.number(f.required(leaves, "underside", leavesPath), Fields.at(leavesPath, "underside"),
				0, 1);
		double lift = f.number(f.required(leaves, "lift", leavesPath), Fields.at(leavesPath, "lift"), -2, 4);
		double roughness = f.number(f.required(leaves, "roughness", leavesPath), Fields.at(leavesPath, "roughness"),
				0, 0.8);
		double inner = f.number(f.required(leaves, "inner", leavesPath), Fields.at(leavesPath, "inner"), 0, 1.5);

		return new BroadleafParameters(growth.height(), growth.radius(), leader, lean, flareAge, flareRoots,
				clearance, profile, lowest, tierSpacing, perTier, reach, rise, riseJitter, bend, splitAt, splitAngle,
				deadAge, deadChance, stub, leafRadius, flatness, underside, lift, roughness, inner);
	}

	/** Pairs {@code [age, value]} from age 0 to 1, values in [{@code min}, {@code max}], never falling if asked. */
	private static Curve byAge(Fields f, JsonElement json, String path, double min, double max, boolean rising) {
		JsonArray pairs = f.array(json, path);
		if (pairs.size() < 2) {
			throw f.error(path, "expected at least two [age, value] pairs");
		}
		double[] ages = new double[pairs.size()];
		double[] values = new double[pairs.size()];
		for (int i = 0; i < pairs.size(); i++) {
			String pairPath = Fields.at(path, i);
			JsonArray pair = f.array(pairs.get(i), pairPath);
			if (pair.size() != 2) {
				throw f.error(pairPath, "expected [age, value]");
			}
			ages[i] = f.number(pair.get(0), Fields.at(pairPath, 0), 0, 1);
			values[i] = f.number(pair.get(1), Fields.at(pairPath, 1), min, max);
			if (i > 0 && ages[i] <= ages[i - 1]) {
				throw f.error(Fields.at(pairPath, 0), "ages must rise");
			}
			if (rising && i > 0 && values[i] < values[i - 1]) {
				throw f.error(Fields.at(pairPath, 1), "may not fall with age: shed limbs do not grow back");
			}
		}
		if (ages[0] != 0 || ages[ages.length - 1] != 1) {
			throw f.error(path, "the curve must run from age 0 to age 1");
		}
		return new Curve(ages, values);
	}
}
