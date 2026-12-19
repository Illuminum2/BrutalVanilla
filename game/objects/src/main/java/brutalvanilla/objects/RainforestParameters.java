package brutalvanilla.objects;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of a rainforest tree ({@code tree}, {@code rainforest}). In the definition they are grouped as
 * {@code growth}, {@code trunk} (lean, optional thick_from, thick_chance, giant_from and giant_chance), optional
 * {@code buttresses}, {@code crown} (depth, stands, profile, dome, optional bare, spread and sapling_until, asymmetry),
 * {@code limbs} (start, tier_spacing, per_tier, reach, fork_chance, optional elbow) and {@code foliage} (pad_radius,
 * inner_pad, depth, ragged, holes, optional hang).
 *
 * @param height height in blocks by age, including the top pad
 * @param radius crown radius in blocks by age
 * @param lean how far the trunk drifts sideways per block of height, drawn per seed
 * @param thickFrom the age from which the trunk is 2x2 up into the crown, or null for a 1x1 trunk at every age
 * @param thickChance the share of seeds whose trunk thickens at {@code thickFrom}; the rest stay 1x1
 * @param giantFrom the age from which some thick trunks get a 3x3 foot and a wider crown, or null for none
 * @param giantChance the share of seeds that become giants at {@code giantFrom}, out of the thick ones
 * @param buttresses the root fins, from two small ones to the full set, at most one per side, or null for none
 * @param crownDepth the crown's share of the height by age; the bole below it is bare
 * @param stands the crown depth factor of each stand; {@code open} is the default
 * @param profile a limb's reach factor by where it leaves the trunk, from the crown base (0) to the top (1)
 * @param dome blocks the outer pads sit lower than the top, per block of reach
 * @param bare blocks of bare limb between the crown base and the canopy's underside
 * @param spread how far a seed's height and crown radius each stray from the growth curve, as a share
 * @param saplingUntil the age below which the tree is a sapling: a short stem in a small tuft of leaves; 0 for
 *     none
 * @param asymmetry how much longer the limbs on one side of the crown are than on the other, drawn per seed
 * @param limbStart the trunk height of the lowest limb tier
 * @param tierSpacing blocks between limb tiers
 * @param perTier limbs per tier
 * @param reach a limb's horizontal reach as a share of the crown radius
 * @param forkChance the chance a long limb forks into two tips
 * @param elbowOut where a limb flattens, as a share of its reach
 * @param elbowUp where a limb flattens, as a share of its rise
 * @param padRadius the radius of a foliage pad, from the youngest crown to the widest; the pads of a crown fuse into
 *        one canopy
 * @param innerPad the radius of the lower pad at a long limb's elbow, as a share of its tip pad; 0 for none
 * @param depth the canopy's layers of leaves where the pads overlap most; it thins to one at the rim
 * @param ragged how far the canopy's rim strays in and out, as a share of a pad's reach
 * @param holes the chance a column in the thick of the canopy stays open to the sky
 * @param hang the chance a column near the canopy's rim hangs one or two blocks lower
 */
public record RainforestParameters(Curve height, Curve radius, Range lean, @Nullable Double thickFrom,
		double thickChance, @Nullable Double giantFrom, double giantChance, @Nullable Buttresses buttresses,
		Curve crownDepth, Map<String, Double> stands, Curve profile, double dome, int bare, double spread,
		double saplingUntil, Range asymmetry, int limbStart, IntRange tierSpacing, IntRange perTier, Range reach, double forkChance,
		double elbowOut, double elbowUp, Range padRadius, double innerPad, int depth, double ragged, double holes,
		double hang) implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";
	/** Where a limb flattens, as shares of its reach and rise, unless the definition says. */
	private static final double ELBOW_OUT = 0.45;
	private static final double ELBOW_UP = 0.7;
	/** The rim's chance to hang unless the definition gives one. */
	private static final double HANG = 0.3;
	/** How far a seed's size strays unless the definition says. */
	private static final double SPREAD = 0.1;

	public RainforestParameters {
		stands = Map.copyOf(stands);
	}

	/**
	 * Root fins at the foot of the trunk, growing from {@code fromAge} to their full size at {@code fullAge}.
	 *
	 * @param fromAge the age at which the first fins show
	 * @param fullAge the age from which every fin shows at full size; 1 unless given
	 * @param count fins of an old tree; the first fins show two
	 * @param length blocks a full fin reaches out from the trunk
	 * @param height blocks a full fin rises against the trunk
	 * @param small the share of trees that never thicken whose foot stays a low collar with a stub or two
	 * @param medium the share of trees that never thicken whose fins stay shorter and lower
	 */
	public record Buttresses(double fromAge, double fullAge, IntRange count, IntRange length, IntRange height,
			double small, double medium) {
	}

	static RainforestParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "trunk", "buttresses", "crown", "limbs", "foliage"));

		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));

		String trunkPath = Fields.at(path, "trunk");
		JsonObject trunk = f.object(f.required(json, "trunk", path), trunkPath);
		f.only(trunk, trunkPath, Set.of("lean", "thick_from", "thick_chance", "giant_from", "giant_chance"));
		Range lean = f.range(f.required(trunk, "lean", trunkPath), Fields.at(trunkPath, "lean"), 0, 0.5);
		Double thickFrom = trunk.has("thick_from")
				? f.number(trunk.get("thick_from"), Fields.at(trunkPath, "thick_from"), 0, 1) : null;
		double thickChance = trunk.has("thick_chance")
				? f.number(trunk.get("thick_chance"), Fields.at(trunkPath, "thick_chance"), 0, 1) : 1;
		Double giantFrom = null;
		double giantChance = 0;
		if (trunk.has("giant_from")) {
			if (thickFrom == null) {
				throw f.error(Fields.at(trunkPath, "giant_from"), "a giant needs thick_from: it grows from a thick trunk");
			}
			giantFrom = f.number(trunk.get("giant_from"), Fields.at(trunkPath, "giant_from"), thickFrom, 1);
			giantChance = f.number(f.required(trunk, "giant_chance", trunkPath), Fields.at(trunkPath, "giant_chance"), 0,
					thickChance);
		}

		Buttresses buttresses = null;
		if (json.has("buttresses")) {
			buttresses = buttresses(f, json.get("buttresses"), Fields.at(path, "buttresses"));
		}

		String crownPath = Fields.at(path, "crown");
		JsonObject crown = f.object(f.required(json, "crown", path), crownPath);
		f.only(crown, crownPath,
				Set.of("depth", "stands", "profile", "dome", "bare", "spread", "sapling_until", "asymmetry"));
		Curve crownDepth = ConiferParameters.profile(f, f.required(crown, "depth", crownPath),
				Fields.at(crownPath, "depth"));
		String standsPath = Fields.at(crownPath, "stands");
		JsonObject standsJson = f.object(f.required(crown, "stands", crownPath), standsPath);
		Map<String, Double> stands = new LinkedHashMap<>();
		for (String stand : standsJson.keySet()) {
			stands.put(stand, f.number(standsJson.get(stand), Fields.at(standsPath, stand), 0.1, 2));
		}
		if (!stands.containsKey(OPEN)) {
			throw f.error(Fields.at(standsPath, OPEN), "missing field open: the crown depth factor of the open form");
		}
		Curve profile = ConiferParameters.profile(f, f.required(crown, "profile", crownPath),
				Fields.at(crownPath, "profile"));
		double dome = f.number(f.required(crown, "dome", crownPath), Fields.at(crownPath, "dome"), 0, 1);
		int bare = crown.has("bare") ? f.integer(crown.get("bare"), Fields.at(crownPath, "bare"), 0, 16) : 0;
		double spread = crown.has("spread") ? f.number(crown.get("spread"), Fields.at(crownPath, "spread"), 0, 0.4)
				: SPREAD;
		double saplingUntil = crown.has("sapling_until")
				? f.number(crown.get("sapling_until"), Fields.at(crownPath, "sapling_until"), 0, 1) : 0;
		Range asymmetry = f.range(f.required(crown, "asymmetry", crownPath), Fields.at(crownPath, "asymmetry"), 0,
				0.6);

		String limbsPath = Fields.at(path, "limbs");
		JsonObject limbs = f.object(f.required(json, "limbs", path), limbsPath);
		f.only(limbs, limbsPath, Set.of("start", "tier_spacing", "per_tier", "reach", "fork_chance", "elbow"));
		int limbStart = f.integer(f.required(limbs, "start", limbsPath), Fields.at(limbsPath, "start"), 1, 64);
		IntRange tierSpacing = f.intRange(f.required(limbs, "tier_spacing", limbsPath),
				Fields.at(limbsPath, "tier_spacing"), 1, 16);
		IntRange perTier = f.intRange(f.required(limbs, "per_tier", limbsPath), Fields.at(limbsPath, "per_tier"), 1,
				6);
		Range reach = f.range(f.required(limbs, "reach", limbsPath), Fields.at(limbsPath, "reach"), 0, 2);
		double forkChance = f.number(f.required(limbs, "fork_chance", limbsPath), Fields.at(limbsPath, "fork_chance"),
				0, 1);
		double elbowOut = ELBOW_OUT;
		double elbowUp = ELBOW_UP;
		if (limbs.has("elbow")) {
			String elbowPath = Fields.at(limbsPath, "elbow");
			JsonObject elbow = f.object(limbs.get("elbow"), elbowPath);
			f.only(elbow, elbowPath, Set.of("out", "up"));
			elbowOut = f.number(f.required(elbow, "out", elbowPath), Fields.at(elbowPath, "out"), 0.1, 0.9);
			elbowUp = f.number(f.required(elbow, "up", elbowPath), Fields.at(elbowPath, "up"), 0, 1);
		}

		String foliagePath = Fields.at(path, "foliage");
		JsonObject foliage = f.object(f.required(json, "foliage", path), foliagePath);
		f.only(foliage, foliagePath, Set.of("pad_radius", "inner_pad", "depth", "ragged", "holes", "hang"));
		Range padRadius = f.range(f.required(foliage, "pad_radius", foliagePath), Fields.at(foliagePath, "pad_radius"),
				0.5, 6);
		double innerPad = f.number(f.required(foliage, "inner_pad", foliagePath), Fields.at(foliagePath, "inner_pad"),
				0, 1);
		int depth = f.integer(f.required(foliage, "depth", foliagePath), Fields.at(foliagePath, "depth"), 1, 6);
		double ragged = f.number(f.required(foliage, "ragged", foliagePath), Fields.at(foliagePath, "ragged"), 0, 1);
		double holes = f.number(f.required(foliage, "holes", foliagePath), Fields.at(foliagePath, "holes"), 0, 0.5);
		double hang = foliage.has("hang") ? f.number(foliage.get("hang"), Fields.at(foliagePath, "hang"), 0, 1) : HANG;

		return new RainforestParameters(growth.height(), growth.radius(), lean, thickFrom, thickChance, giantFrom,
				giantChance, buttresses, crownDepth, stands, profile, dome, bare, spread, saplingUntil, asymmetry, limbStart,
				tierSpacing, perTier, reach, forkChance, elbowOut, elbowUp, padRadius, innerPad, depth, ragged, holes, hang);
	}

	private static Buttresses buttresses(Fields f, JsonElement json, String path) {
		JsonObject fins = f.object(json, path);
		f.only(fins, path, Set.of("from_age", "full_age", "count", "length", "height", "small", "medium"));
		double fromAge = f.number(f.required(fins, "from_age", path), Fields.at(path, "from_age"), 0, 1);
		double fullAge = fins.has("full_age")
				? f.number(fins.get("full_age"), Fields.at(path, "full_age"), fromAge, 1) : 1;
		double small = fins.has("small") ? f.number(fins.get("small"), Fields.at(path, "small"), 0, 1) : 0;
		double medium = fins.has("medium") ? f.number(fins.get("medium"), Fields.at(path, "medium"), 0, 1 - small) : 0;
		return new Buttresses(fromAge, fullAge,
				f.intRange(f.required(fins, "count", path), Fields.at(path, "count"), 1, 4),
				f.intRange(f.required(fins, "length", path), Fields.at(path, "length"), 1, 6),
				f.intRange(f.required(fins, "height", path), Fields.at(path, "height"), 1, 12), small, medium);
	}
}
