package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The parameters of a stilt tree ({@code tree}, {@code stilt}): a wetland tree whose trunk stands on arching roots.
 *
 * @param height height in blocks by age, including the crown
 * @param radius crown radius in blocks by age
 * @param base the trunk's lowest log, in blocks above the ground; drawn once per seed
 * @param crook the chance per log that the trunk steps one block sideways
 * @param wander how far the trunk may step away from the column above its base, in blocks
 * @param fork the chance that the trunk forks into a second, rising leader
 * @param forkHeight blocks from the trunk's base to the fork
 * @param rootDepth blocks a root continues below the ground, into the bed
 * @param arch how a root bends: 1 a straight strut, 2 leaves the trunk level and drops steeply to the ground
 * @param buttress whether the space under each root is filled, making a flared base instead of free stilts
 * @param generations the roots, generation by generation
 * @param firstLimb blocks from the trunk's base to its lowest limb
 * @param limbSpacing blocks between successive limbs
 * @param limbReach a limb's horizontal length as a share of the crown radius
 * @param limbTip the height of a limb's tip as a share of the tree's height
 * @param droop blocks a limb's tip sinks below its highest point
 * @param profile a limb's length factor by fraction up the trunk from base to top
 * @param asymmetry how much longer the limbs on the leaning side reach, as a share
 * @param shed by age: the fraction of the trunk, from its base, whose limbs are lost
 * @param padRadius by age: the horizontal radius of the leaf clump at a limb's tip
 * @param crown the clump over the trunk's top, as a share of the crown radius; never smaller than a limb's clump
 * @param padHeight the most a clump rises above or sinks below its centre, which flattens the larger clumps
 * @param lift blocks a clump's centre sits above the wood that carries it
 * @param lumps how much the crown's surface bulges and dents, as a share of its radius
 * @param ragged the chance that a leaf on the crown's underside is left out
 * @param hangChance the chance that leaves hang below a leaf on the underside
 * @param hangLength how many leaves hang there
 */
public record StiltParameters(Curve height, Curve radius, IntRange base, double crook, int wander, double fork,
		IntRange forkHeight, int rootDepth,
		double arch, boolean buttress, List<RootGeneration> generations, IntRange firstLimb, IntRange limbSpacing,
		Range limbReach, Range limbTip, double droop, Curve profile, double asymmetry, Curve shed, Curve padRadius,
		double crown, double padHeight, double lift, double lumps, double ragged, double hangChance, IntRange hangLength) implements ShapeParameters {

	public StiltParameters {
		generations = List.copyOf(generations);
	}

	/**
	 * Roots that appear together as the tree ages.
	 *
	 * @param age the ages over which the generation's roots appear, one by one
	 * @param count how many roots it has
	 * @param emerge where they leave the trunk, in blocks above its base
	 * @param spread how far out they reach the ground, in blocks from the trunk
	 */
	public record RootGeneration(Range age, IntRange count, IntRange emerge, Range spread) {
	}

	static StiltParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "trunk", "roots", "limbs", "leaves"));

		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));

		String trunkPath = Fields.at(path, "trunk");
		JsonObject trunk = f.object(f.required(json, "trunk", path), trunkPath);
		f.only(trunk, trunkPath, Set.of("base", "crook", "wander", "fork", "fork_height"));
		IntRange base = f.intRange(f.required(trunk, "base", trunkPath), Fields.at(trunkPath, "base"), 0, 16);
		double crook = f.number(f.required(trunk, "crook", trunkPath), Fields.at(trunkPath, "crook"), 0, 1);
		int wander = f.integer(f.required(trunk, "wander", trunkPath), Fields.at(trunkPath, "wander"), 0, 4);
		double fork = f.number(f.required(trunk, "fork", trunkPath), Fields.at(trunkPath, "fork"), 0, 1);
		IntRange forkHeight = f.intRange(f.required(trunk, "fork_height", trunkPath),
				Fields.at(trunkPath, "fork_height"), 1, 32);

		String rootsPath = Fields.at(path, "roots");
		JsonObject roots = f.object(f.required(json, "roots", path), rootsPath);
		f.only(roots, rootsPath, Set.of("depth", "arch", "buttress", "generations"));
		int rootDepth = f.integer(f.required(roots, "depth", rootsPath), Fields.at(rootsPath, "depth"), 0, 8);
		double arch = f.number(f.required(roots, "arch", rootsPath), Fields.at(rootsPath, "arch"), 1, 4);
		boolean buttress = f.bool(f.required(roots, "buttress", rootsPath), Fields.at(rootsPath, "buttress"));
		String generationsPath = Fields.at(rootsPath, "generations");
		JsonArray generationsJson = f.array(f.required(roots, "generations", rootsPath), generationsPath);
		List<RootGeneration> generations = new ArrayList<>();
		for (int i = 0; i < generationsJson.size(); i++) {
			generations.add(generation(f, generationsJson.get(i), Fields.at(generationsPath, i)));
		}

		String limbsPath = Fields.at(path, "limbs");
		JsonObject limbs = f.object(f.required(json, "limbs", path), limbsPath);
		f.only(limbs, limbsPath, Set.of("first", "spacing", "reach", "tip", "droop", "profile", "asymmetry",
				"shed"));
		IntRange firstLimb = f.intRange(f.required(limbs, "first", limbsPath), Fields.at(limbsPath, "first"), 0, 32);
		IntRange limbSpacing = f.intRange(f.required(limbs, "spacing", limbsPath), Fields.at(limbsPath, "spacing"),
				1, 16);
		Range limbReach = f.range(f.required(limbs, "reach", limbsPath), Fields.at(limbsPath, "reach"), 0, 2);
		Range limbTip = f.range(f.required(limbs, "tip", limbsPath), Fields.at(limbsPath, "tip"), 0, 1);
		double droop = f.number(f.required(limbs, "droop", limbsPath), Fields.at(limbsPath, "droop"), 0, 8);
		Curve profile = ConiferParameters.profile(f, f.required(limbs, "profile", limbsPath),
				Fields.at(limbsPath, "profile"));
		double asymmetry = f.number(f.required(limbs, "asymmetry", limbsPath), Fields.at(limbsPath, "asymmetry"), 0,
				1);
		Curve shed = byAge(f, f.required(limbs, "shed", limbsPath), Fields.at(limbsPath, "shed"), 0, 1);

		String leavesPath = Fields.at(path, "leaves");
		JsonObject leaves = f.object(f.required(json, "leaves", path), leavesPath);
		f.only(leaves, leavesPath, Set.of("radius", "crown", "height", "lift", "lumps", "ragged", "hang_chance",
				"hang_length"));
		Curve padRadius = byAge(f, f.required(leaves, "radius", leavesPath), Fields.at(leavesPath, "radius"), 0, 8);
		double crown = f.number(f.required(leaves, "crown", leavesPath), Fields.at(leavesPath, "crown"), 0, 1);
		double padHeight = f.number(f.required(leaves, "height", leavesPath), Fields.at(leavesPath, "height"), 0.5,
				6);
		double lift = f.number(f.required(leaves, "lift", leavesPath), Fields.at(leavesPath, "lift"), 0, 3);
		double lumps = f.number(f.required(leaves, "lumps", leavesPath), Fields.at(leavesPath, "lumps"), 0, 1);
		double ragged = f.number(f.required(leaves, "ragged", leavesPath), Fields.at(leavesPath, "ragged"), 0, 1);
		double hangChance = f.number(f.required(leaves, "hang_chance", leavesPath),
				Fields.at(leavesPath, "hang_chance"), 0, 1);
		IntRange hangLength = f.intRange(f.required(leaves, "hang_length", leavesPath),
				Fields.at(leavesPath, "hang_length"), 1, 8);

		return new StiltParameters(growth.height(), growth.radius(), base, crook, wander, fork, forkHeight, rootDepth,
				arch, buttress, generations, firstLimb, limbSpacing, limbReach, limbTip, droop, profile, asymmetry, shed,
				padRadius, crown, padHeight, lift, lumps, ragged, hangChance, hangLength);
	}

	private static RootGeneration generation(Fields f, JsonElement json, String path) {
		JsonObject generation = f.object(json, path);
		f.only(generation, path, Set.of("age", "count", "emerge", "spread"));
		Range age = f.range(f.required(generation, "age", path), Fields.at(path, "age"), 0, 1);
		IntRange count = f.intRange(f.required(generation, "count", path), Fields.at(path, "count"), 0, 16);
		IntRange emerge = f.intRange(f.required(generation, "emerge", path), Fields.at(path, "emerge"), 0, 32);
		Range spread = f.range(f.required(generation, "spread", path), Fields.at(path, "spread"), 1, 16);
		return new RootGeneration(age, count, emerge, spread);
	}

	/** Pairs {@code [age, value]} from age 0 to 1, values in [{@code min}, {@code max}]. */
	private static Curve byAge(Fields f, JsonElement json, String path, double min, double max) {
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
		}
		if (ages[0] != 0 || ages[ages.length - 1] != 1) {
			throw f.error(path, "the curve must run from age 0 to 1");
		}
		return new Curve(ages, values);
	}
}
