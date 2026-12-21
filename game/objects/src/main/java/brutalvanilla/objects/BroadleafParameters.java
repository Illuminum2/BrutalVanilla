package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of a broadleaf tree ({@code tree}, {@code broadleaf}); see the README for each field. Curves "by age"
 * are pairs {@code [age, value]} from age 0 to 1.
 *
 * @param height height in blocks by age
 * @param radius crown radius in blocks by age
 * @param leader the trunk's height as a share of the tree's height, by age
 * @param heightSpread how far a tree's height strays from the species', as a share of it
 * @param lean the most a trunk leans, in blocks sideways per block up
 * @param flareAge the age from which the trunk has root flares
 * @param flareRoots root flares around the base, of four sides
 * @param flareHeight blocks each root flare of an old tree rises against the trunk; a younger one's are lower
 * @param smooth the share of the old trunk's height from which its bark is smooth like the limbs', drawn per seed, or
 *        null for a trunk of one bark
 * @param clearance blocks below the lowest limb and leaves by age, for each stand; {@code open} is the default
 * @param spread the factor on the crown's width in each stand; 1 in a stand it leaves out
 * @param gap blocks the leaves keep above the clearance once it is high enough to walk under, so the lowest limbs show
 * @param profile a limb's reach as a share of the crown radius by its fraction up the live crown
 * @param envelope the leaf crown's radius as a share of its widest, by its fraction up the leaf crown
 * @param proportion the leaf crown's height as a share of its width
 * @param fusion how closed the leaf crown is: 1 one closed shell, 0 loose clumps with sky between
 * @param clefts deep clefts between the leaf crown's lobes on a wide crown
 * @param round how round, closed leaf crowns differ, or null for a crown lobed at its limb ends and hollow
 * @param tufts for an open crown of separate tufts at the limb ends, a tuft's height as a share of its width; null for
 *        one crown over all of them, which the envelope, proportion, fusion, clefts, round and under shape
 * @param under the leaf masses in the hollow under the leaf crown's shell, or null for an empty hollow
 * @param lowest the height of the lowest limb tier
 * @param tierSpacing blocks between limb tiers
 * @param perTier limbs per tier
 * @param reach a limb's length as a share of the local crown radius
 * @param rise a limb's angle above level where it leaves the trunk, in degrees: at the crown's base and at its top
 * @param riseJitter how far a limb's rise strays, in degrees
 * @param bend degrees a limb levels out per block of its length
 * @param climb the angle in degrees at which a limb that leaves the trunk below the leaves climbs until it is among
 *        them, or 0 for a limb that keeps its own rise
 * @param overtop blocks limbs may climb over the old tree's top log before they level out
 * @param splitAt the length along a limb at which it forks, in blocks
 * @param splitAngle degrees between a limb and its fork
 * @param deadAge the age from which a limb may have died
 * @param deadChance the chance that an old tree has a dead limb
 * @param stub logs a dead limb keeps once its outer part has broken off
 * @param leafRadius blocks the leaf crown reaches past a limb's end, by age
 * @param roughness the share of a leaf crown's outermost leaves that are missing
 */
public record BroadleafParameters(Curve height, Curve radius, Curve leader, double heightSpread, double lean,
		double flareAge, IntRange flareRoots, IntRange flareHeight, @Nullable Range smooth,
		Map<String, Curve> clearance,
		Map<String, Double> spread, int gap,
		Curve profile, Curve envelope, double proportion, double fusion, IntRange clefts, @Nullable Round round,
		@Nullable Range tufts, @Nullable Under under, int lowest, IntRange tierSpacing, IntRange perTier, Range reach, Range rise,
		double riseJitter, double bend, double climb, int overtop, Range splitAt, Range splitAngle, double deadAge,
		double deadChance, IntRange stub, Curve leafRadius, double roughness) implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";

	/**
	 * A crown that is closed and as wide on every side of the trunk; each seed draws one value from each range.
	 *
	 * @param width a factor on the leaf radius
	 * @param middle the share of the crown's height at which the envelope's middle lies
	 * @param clearance a factor on the clearance
	 */
	public record Round(Range width, Range middle, Range clearance) {
	}

	/**
	 * Leaf masses under the shell, where one also wraps every living limb's end.
	 *
	 * @param chance the chance of a mass at a place right under the shell
	 * @param depth blocks below the shell at which the chance has fallen to nothing
	 */
	public record Under(double chance, double depth) {
	}

	public BroadleafParameters {
		clearance = Map.copyOf(clearance);
		spread = Map.copyOf(spread);
	}

	static BroadleafParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "trunk", "crown", "limbs", "dead", "leaves"));

		String growthPath = Fields.at(path, "growth");
		Growth growth = Growth.read(f, f.required(json, "growth", path), growthPath);

		String trunkPath = Fields.at(path, "trunk");
		JsonObject trunk = f.object(f.required(json, "trunk", path), trunkPath);
		f.only(trunk, trunkPath, Set.of("leader", "height_spread", "lean", "flare_age", "flare_roots",
				"flare_height", "smooth"));
		Curve leader = byAge(f, f.required(trunk, "leader", trunkPath), Fields.at(trunkPath, "leader"), 0.1, 1,
				false);
		double heightSpread = f.number(f.required(trunk, "height_spread", trunkPath),
				Fields.at(trunkPath, "height_spread"), 0, 0.4);
		double lean = f.number(f.required(trunk, "lean", trunkPath), Fields.at(trunkPath, "lean"), 0, 0.3);
		double flareAge = f.number(f.required(trunk, "flare_age", trunkPath), Fields.at(trunkPath, "flare_age"), 0,
				1);
		IntRange flareRoots = f.intRange(f.required(trunk, "flare_roots", trunkPath),
				Fields.at(trunkPath, "flare_roots"), 0, 4);
		IntRange flareHeight = trunk.has("flare_height") ? f.intRange(trunk.get("flare_height"),
				Fields.at(trunkPath, "flare_height"), 1, 8) : new IntRange(1, 1);
		Range smooth = trunk.has("smooth") ? f.range(trunk.get("smooth"), Fields.at(trunkPath, "smooth"), 0, 1) : null;

		String crownPath = Fields.at(path, "crown");
		JsonObject crown = f.object(f.required(json, "crown", path), crownPath);
		f.only(crown, crownPath, Set.of("clearance", "spread", "gap", "profile", "envelope", "proportion", "fusion",
				"clefts", "round", "tufts", "under"));
		String clearancePath = Fields.at(crownPath, "clearance");
		JsonObject stands = f.object(f.required(crown, "clearance", crownPath), clearancePath);
		Map<String, Curve> clearance = new LinkedHashMap<>();
		for (String stand : stands.keySet()) {
			clearance.put(stand, byAge(f, stands.get(stand), Fields.at(clearancePath, stand), 0, 64, true));
		}
		if (!clearance.containsKey(OPEN)) {
			throw f.error(Fields.at(clearancePath, OPEN), "missing field open: the clearance of the open form");
		}
		Map<String, Double> spread = new LinkedHashMap<>();
		if (crown.has("spread")) {
			String spreadPath = Fields.at(crownPath, "spread");
			JsonObject factors = f.object(crown.get("spread"), spreadPath);
			for (String stand : factors.keySet()) {
				String standPath = Fields.at(spreadPath, stand);
				if (!clearance.containsKey(stand)) {
					throw f.error(standPath, "unknown stand " + stand + ": it has no clearance");
				}
				spread.put(stand, f.number(factors.get(stand), standPath, 0.25, 2));
			}
		}
		int gap = f.integer(f.required(crown, "gap", crownPath), Fields.at(crownPath, "gap"), 0, 8);
		Curve profile = ConiferParameters.profile(f, f.required(crown, "profile", crownPath),
				Fields.at(crownPath, "profile"));
		Curve envelope = ConiferParameters.profile(f, f.required(crown, "envelope", crownPath),
				Fields.at(crownPath, "envelope"));
		double proportion = f.number(f.required(crown, "proportion", crownPath), Fields.at(crownPath, "proportion"),
				0.2, 4);
		double fusion = f.number(f.required(crown, "fusion", crownPath), Fields.at(crownPath, "fusion"), 0, 1);
		IntRange clefts = f.intRange(f.required(crown, "clefts", crownPath), Fields.at(crownPath, "clefts"), 0, 6);
		Round round = null;
		if (crown.has("round")) {
			String roundPath = Fields.at(crownPath, "round");
			JsonObject seeds = f.object(crown.get("round"), roundPath);
			f.only(seeds, roundPath, Set.of("width", "middle", "clearance"));
			round = new Round(f.range(f.required(seeds, "width", roundPath), Fields.at(roundPath, "width"), 0.5, 2),
					f.range(f.required(seeds, "middle", roundPath), Fields.at(roundPath, "middle"), 0.2, 0.8),
					f.range(f.required(seeds, "clearance", roundPath), Fields.at(roundPath, "clearance"), 0, 2));
		}
		Range tufts = crown.has("tufts") ? f.range(crown.get("tufts"), Fields.at(crownPath, "tufts"), 0.2, 1.5) : null;
		Under under = null;
		if (crown.has("under")) {
			String underPath = Fields.at(crownPath, "under");
			JsonObject masses = f.object(crown.get("under"), underPath);
			f.only(masses, underPath, Set.of("chance", "depth"));
			under = new Under(f.number(f.required(masses, "chance", underPath), Fields.at(underPath, "chance"), 0, 1),
					f.number(f.required(masses, "depth", underPath), Fields.at(underPath, "depth"), 1, 16));
		}

		String limbsPath = Fields.at(path, "limbs");
		JsonObject limbs = f.object(f.required(json, "limbs", path), limbsPath);
		f.only(limbs, limbsPath, Set.of("lowest", "tier_spacing", "per_tier", "reach", "rise", "rise_jitter", "bend",
				"climb", "overtop", "split_at", "split_angle"));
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
		double climb = limbs.has("climb") ? f.number(limbs.get("climb"), Fields.at(limbsPath, "climb"), 0, 80) : 0;
		int overtop = limbs.has("overtop") ? f.integer(limbs.get("overtop"), Fields.at(limbsPath, "overtop"), 0, 8) : 1;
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
		f.only(leaves, leavesPath, Set.of("radius", "roughness"));
		Curve leafRadius = byAge(f, f.required(leaves, "radius", leavesPath), Fields.at(leavesPath, "radius"), 0, 8,
				false);
		double roughness = f.number(f.required(leaves, "roughness", leavesPath), Fields.at(leavesPath, "roughness"),
				0, 0.8);

		return new BroadleafParameters(growth.height(), growth.radius(), leader, heightSpread, lean, flareAge,
				flareRoots, flareHeight, smooth, clearance, spread, gap, profile, envelope, proportion, fusion, clefts, round, tufts,
				under,
				lowest, tierSpacing, perTier, reach, rise, riseJitter, bend, climb, overtop, splitAt, splitAngle, deadAge,
				deadChance, stub, leafRadius, roughness);
	}

	/** Pairs {@code [age, value]} from age 0 to 1, values in [{@code min}, {@code max}], never falling if asked. */
	static Curve byAge(Fields f, JsonElement json, String path, double min, double max, boolean rising) {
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
