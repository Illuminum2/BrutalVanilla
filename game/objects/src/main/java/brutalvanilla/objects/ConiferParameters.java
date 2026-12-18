package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The parameters of a conifer ({@code tree}, {@code conifer}); see the README for each field.
 *
 * @param height height in blocks by age, including the leader
 * @param radius crown radius in blocks by age
 * @param leader needle blocks at the top above the last log
 * @param clearance blocks below the lowest needles for each stand; {@code open} is the default
 * @param skirtRise the ages over which a stand's clearance rises from the open value to its own
 * @param profile fraction of the radius by fraction up the live crown
 * @param tierSpacing blocks between successive tiers
 * @param perTier boughs per tier
 * @param reach a bough's length as a fraction of the local radius
 * @param maxWidth the widest a fan gets across, in blocks (odd)
 * @param tipLift blocks a lifted tip rises
 * @param liftChance the chance a long bough's tip is lifted
 */
public record ConiferParameters(Curve height, Curve radius, int leader, Map<String, Integer> clearance,
		Range skirtRise, Curve profile, IntRange tierSpacing, IntRange perTier, Range reach, int maxWidth,
		int tipLift, double liftChance) implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";

	public ConiferParameters {
		clearance = Map.copyOf(clearance);
	}

	static ConiferParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "crown", "boughs", "needles"));

		String growthPath = Fields.at(path, "growth");
		JsonArray growth = f.array(f.required(json, "growth", path), growthPath);
		if (growth.size() < 2) {
			throw f.error(growthPath, "expected at least two growth points");
		}
		double[] ages = new double[growth.size()];
		double[] heights = new double[growth.size()];
		double[] radii = new double[growth.size()];
		for (int i = 0; i < growth.size(); i++) {
			String pointPath = Fields.at(growthPath, i);
			JsonObject point = f.object(growth.get(i), pointPath);
			f.only(point, pointPath, Set.of("age", "height", "radius"));
			ages[i] = f.number(f.required(point, "age", pointPath), Fields.at(pointPath, "age"), 0, 1);
			heights[i] = f.number(f.required(point, "height", pointPath), Fields.at(pointPath, "height"), 1, 256);
			radii[i] = f.number(f.required(point, "radius", pointPath), Fields.at(pointPath, "radius"), 0, 32);
			if (i > 0 && ages[i] <= ages[i - 1]) {
				throw f.error(Fields.at(pointPath, "age"), "growth ages must rise");
			}
			if (i > 0 && heights[i] < heights[i - 1]) {
				throw f.error(Fields.at(pointPath, "height"), "height may not fall with age: the trunk is kept");
			}
		}
		if (ages[0] != 0 || ages[ages.length - 1] != 1) {
			throw f.error(growthPath, "growth must run from age 0 to age 1");
		}

		String crownPath = Fields.at(path, "crown");
		JsonObject crown = f.object(f.required(json, "crown", path), crownPath);
		f.only(crown, crownPath, Set.of("leader", "clearance", "skirt_rise", "profile"));
		int leader = f.integer(f.required(crown, "leader", crownPath), Fields.at(crownPath, "leader"), 1, 8);
		String clearancePath = Fields.at(crownPath, "clearance");
		JsonObject stands = f.object(f.required(crown, "clearance", crownPath), clearancePath);
		Map<String, Integer> clearance = new LinkedHashMap<>();
		for (String stand : stands.keySet()) {
			clearance.put(stand, f.integer(stands.get(stand), Fields.at(clearancePath, stand), 0, 64));
		}
		if (!clearance.containsKey(OPEN)) {
			throw f.error(Fields.at(clearancePath, OPEN), "missing field open: the clearance of the open form");
		}
		String risePath = Fields.at(crownPath, "skirt_rise");
		Range skirtRise = f.range(f.required(crown, "skirt_rise", crownPath), risePath, 0, 1);
		if (skirtRise.min() >= skirtRise.max()) {
			throw f.error(risePath, "the skirt rises over a span of ages: min must be below max");
		}
		Curve profile = profile(f, f.required(crown, "profile", crownPath), Fields.at(crownPath, "profile"));

		String boughsPath = Fields.at(path, "boughs");
		JsonObject boughs = f.object(f.required(json, "boughs", path), boughsPath);
		f.only(boughs, boughsPath, Set.of("tier_spacing", "per_tier", "reach"));
		IntRange tierSpacing = f.intRange(f.required(boughs, "tier_spacing", boughsPath),
				Fields.at(boughsPath, "tier_spacing"), 1, 16);
		IntRange perTier = f.intRange(f.required(boughs, "per_tier", boughsPath), Fields.at(boughsPath, "per_tier"),
				1, 12);
		Range reach = f.range(f.required(boughs, "reach", boughsPath), Fields.at(boughsPath, "reach"), 0, 2);

		String needlesPath = Fields.at(path, "needles");
		JsonObject needles = f.object(f.required(json, "needles", path), needlesPath);
		f.only(needles, needlesPath, Set.of("shape", "max_width", "tip_lift", "lift_chance"));
		String shapePath = Fields.at(needlesPath, "shape");
		String shape = f.string(f.required(needles, "shape", needlesPath), shapePath);
		if (!shape.equals("fan")) {
			throw f.error(shapePath, "the only needle shape is fan, got " + shape);
		}
		String widthPath = Fields.at(needlesPath, "max_width");
		int maxWidth = f.integer(f.required(needles, "max_width", needlesPath), widthPath, 1, 9);
		if (maxWidth % 2 == 0) {
			throw f.error(widthPath, "a fan is symmetric about its bough: max_width must be odd");
		}
		int tipLift = f.integer(f.required(needles, "tip_lift", needlesPath), Fields.at(needlesPath, "tip_lift"), 0,
				4);
		double liftChance = f.number(f.required(needles, "lift_chance", needlesPath),
				Fields.at(needlesPath, "lift_chance"), 0, 1);

		return new ConiferParameters(new Curve(ages, heights), new Curve(ages, radii), leader, clearance, skirtRise,
				profile, tierSpacing, perTier, reach, maxWidth, tipLift, liftChance);
	}

	/** Pairs {@code [crown fraction, radius fraction]} from crown fraction 0 to 1. */
	private static Curve profile(Fields f, JsonElement json, String path) {
		JsonArray pairs = f.array(json, path);
		if (pairs.size() < 2) {
			throw f.error(path, "expected at least two [crown fraction, radius fraction] pairs");
		}
		double[] xs = new double[pairs.size()];
		double[] ys = new double[pairs.size()];
		for (int i = 0; i < pairs.size(); i++) {
			String pairPath = Fields.at(path, i);
			JsonArray pair = f.array(pairs.get(i), pairPath);
			if (pair.size() != 2) {
				throw f.error(pairPath, "expected [crown fraction, radius fraction]");
			}
			xs[i] = f.number(pair.get(0), Fields.at(pairPath, 0), 0, 1);
			ys[i] = f.number(pair.get(1), Fields.at(pairPath, 1), 0, 2);
			if (i > 0 && xs[i] <= xs[i - 1]) {
				throw f.error(Fields.at(pairPath, 0), "crown fractions must rise");
			}
		}
		if (xs[0] != 0 || xs[xs.length - 1] != 1) {
			throw f.error(path, "the profile must run from crown fraction 0 to 1");
		}
		return new Curve(xs, ys);
	}
}
