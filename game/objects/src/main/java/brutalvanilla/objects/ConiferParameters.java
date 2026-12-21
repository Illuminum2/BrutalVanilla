package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The parameters of a conifer ({@code tree}, {@code conifer}); see the README for each field.
 *
 * @param height height in blocks by age, including the leader
 * @param radius crown radius in blocks by age
 * @param leader needle blocks at the top above the last log
 * @param clearance blocks below the lowest needles for each stand; {@code open} is the default
 * @param skirtRise the ages over which a stand's clearance rises from the open value to its own
 * @param profile fraction of the radius by fraction up the live crown
 * @param young the crown of a small tree, or null where age keeps the crown's shape
 * @param oldProfile the profile of an old tree, or null where age keeps the crown's shape
 * @param tierSpacing blocks between successive tiers
 * @param perTier boughs per tier
 * @param reach a bough's length as a fraction of the local radius
 * @param maxWidth the widest a fan gets across, in blocks (odd)
 * @param tipLift blocks a lifted tip rises
 * @param liftChance the chance a long bough's tip is lifted
 * @param prune blocks of open-ground clearance added by age, or null for none
 * @param collar whether the sides of the top log that no tier reaches get needles
 * @param tipCover blocks of the leader, from below, that get four needles too
 * @param nod blocks a seed's tip bends over to one side, each hanging one lower; 0 for an upright one
 * @param brokenTop how old trees lose their top, or null where none do
 * @param spacing a factor on the tier spacing by fraction of the grown tree's height, or null for none
 * @param broadGap tiers between broad tiers; the first gap is the shortest
 * @param shortReach reach of the short fans between broad tiers
 * @param betweenReach reach of the fan just below a broad tier after a three-tier gap
 * @param limb the wood in the longest boughs, or null where every bough is needles alone
 * @param ownRoots whether a trunk face starts only a bough within an eighth turn of it, instead of the nearest
 * @param width the widest fan in blocks by fraction up the live crown, or null for {@code maxWidth}
 * @param droop blocks the outer edge of a drooping fan hangs, drawn per bough
 * @param droopChance the chance a long fan droops
 * @param slope blocks a bough climbs for each block out by fraction up the live crown, negative where it hangs, or
 *     null for level boughs
 * @param slopeStray how far a bough's slope strays up or down from that of its height
 * @param heightSpread a seed's height scale
 * @param radiusSpread a seed's radius scale
 * @param asymmetry how much shorter the boughs are on a seed's weak side, as a fraction of their length
 * @param taperSpread a seed's exponent on the profile: above 1 a slimmer crown, below 1 a fuller one
 * @param slopeSpread a seed's scale on the slope
 * @param wide the trunk of the oldest giants, or null where every trunk is one log wide
 * @param flare the root flares of an old trunk, or null for none
 * @param krummholz the habit in a wind-beaten place, or null for a species that does not grow there
 */
public record ConiferParameters(Curve height, Curve radius, int leader, Map<String, Integer> clearance,
		Range skirtRise, Curve profile, @Nullable Young young, @Nullable OldProfile oldProfile, IntRange tierSpacing,
		IntRange perTier, Range reach, int maxWidth, int tipLift, double liftChance,
		@Nullable Curve prune, boolean collar, int tipCover, IntRange nod,
		@Nullable BrokenTop brokenTop, @Nullable Curve spacing, IntRange broadGap, Range shortReach,
		double betweenReach, @Nullable Limb limb, boolean ownRoots, @Nullable Curve width, IntRange droop,
		double droopChance, @Nullable Curve slope, double slopeStray, Range heightSpread, Range radiusSpread,
		Range asymmetry, Range taperSpread, Range slopeSpread, @Nullable WideTrunk wide, @Nullable Flare flare,
		@Nullable KrummholzParameters krummholz)
		implements ShapeParameters {

	/** The stand of the open form, used for an empty environment. */
	public static final String OPEN = "open";
	/** The stand in which a species with a {@code krummholz} block grows as krummholz. */
	public static final String WIND_BEATEN = "wind_beaten";

	/**
	 * The crown of a small tree, which has too few blocks for the shape of a grown one.
	 *
	 * @param ages up to the first age the crown has this shape, from the second on that of {@code profile} and {@code
	 *     width}, and in between it changes
	 * @param profile fraction of the radius by fraction up the live crown
	 * @param width the fans' width in blocks by fraction up the live crown
	 * @param step reach of every second tier, instead of the short fans; below 1 the crown is stepped up to its tip
	 */
	public record Young(Range ages, Curve profile, Curve width, double step) {
	}

	/**
	 * The profile a crown takes on as it grows old.
	 *
	 * @param chance the share of trees that change at all; those with a wide trunk come first
	 * @param from the youngest age at which it begins to change; at age 1 it has its old shape
	 * @param profile fraction of the radius by fraction up the live crown at age 1
	 */
	public record OldProfile(double chance, double from, Curve profile) {
	}

	/**
	 * The top of an old tree breaks off: it grows no higher, and a side shoot becomes its leader.
	 *
	 * @param from the youngest age at which a top breaks
	 * @param chance the share of trees whose top has broken by age 1
	 */
	public record BrokenTop(double from, double chance) {
	}

	/**
	 * Boughs as strong as a stem: logs along the inner part of a long one, with needles over them.
	 *
	 * @param from the length in blocks from which a bough has wood
	 * @param share the share of its length that is wood
	 */
	public record Limb(double from, double share) {
	}

	/**
	 * A trunk two logs wide each way from the ground up, one log wide above.
	 *
	 * @param from the age from which it is wide
	 * @param chance the share of trees that widen
	 * @param share how high it stays wide, as a share of the tree's height
	 */
	public record WideTrunk(double from, double chance, double share) {
	}

	/**
	 * Root flares that rise against the trunk.
	 *
	 * @param from the age from which they show
	 * @param roots how many of the trunk's four sides have one
	 * @param height blocks each rises
	 */
	public record Flare(double from, IntRange roots, IntRange height) {
	}

	public ConiferParameters {
		clearance = Map.copyOf(clearance);
	}

	static ConiferParameters read(Fields f, JsonObject json, String path) {
		f.only(json, path, Set.of("growth", "trunk", "crown", "boughs", "needles", "variation", "krummholz"));

		Growth growth = Growth.read(f, f.required(json, "growth", path), Fields.at(path, "growth"));

		String crownPath = Fields.at(path, "crown");
		JsonObject crown = f.object(f.required(json, "crown", path), crownPath);
		f.only(crown, crownPath, Set.of("leader", "clearance", "skirt_rise", "profile", "prune", "collar",
				"tip_cover", "broken_top", "nod", "young", "old_profile"));
		int leader = f.integer(f.required(crown, "leader", crownPath), Fields.at(crownPath, "leader"), 1, 8);
		String clearancePath = Fields.at(crownPath, "clearance");
		JsonObject stands = f.object(f.required(crown, "clearance", crownPath), clearancePath);
		Map<String, Integer> clearance = new LinkedHashMap<>();
		for (String stand : stands.keySet()) {
			clearance.put(stand, f.integer(stands.get(stand), Fields.at(clearancePath, stand), 0, 64));
		}
		if (clearance.containsKey(WIND_BEATEN)) {
			throw f.error(Fields.at(clearancePath, WIND_BEATEN), "a wind-beaten tree is described by the krummholz "
					+ "block, not by a clearance");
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
		Young young = null;
		if (crown.has("young")) {
			String youngPath = Fields.at(crownPath, "young");
			JsonObject small = f.object(crown.get("young"), youngPath);
			f.only(small, youngPath, Set.of("ages", "profile", "width", "step"));
			String agesPath = Fields.at(youngPath, "ages");
			Range ages = f.range(f.required(small, "ages", youngPath), agesPath, 0, 1);
			if (ages.min() >= ages.max()) {
				throw f.error(agesPath, "the crown changes over a span of ages: min must be below max");
			}
			young = new Young(ages,
					profile(f, f.required(small, "profile", youngPath), Fields.at(youngPath, "profile")),
					curve(f, f.required(small, "width", youngPath), Fields.at(youngPath, "width"), 1, 9),
					f.number(f.required(small, "step", youngPath), Fields.at(youngPath, "step"), 0, 1));
		}
		OldProfile oldProfile = null;
		if (crown.has("old_profile")) {
			String oldPath = Fields.at(crownPath, "old_profile");
			JsonObject old = f.object(crown.get("old_profile"), oldPath);
			f.only(old, oldPath, Set.of("chance", "from", "profile"));
			oldProfile = new OldProfile(old.has("chance") ? f.number(old.get("chance"), Fields.at(oldPath, "chance"), 0, 1)
					: 1, f.number(f.required(old, "from", oldPath), Fields.at(oldPath, "from"), 0, 0.99),
					profile(f, f.required(old, "profile", oldPath), Fields.at(oldPath, "profile")));
		}
		Curve prune = crown.has("prune") ? curve(f, crown.get("prune"), Fields.at(crownPath, "prune"), 0, 32) : null;
		boolean collar = crown.has("collar") && f.bool(crown.get("collar"), Fields.at(crownPath, "collar"));
		int tipCover = crown.has("tip_cover") ? f.integer(crown.get("tip_cover"), Fields.at(crownPath, "tip_cover"), 0,
				leader) : 0;
		IntRange nod = crown.has("nod") ? f.intRange(crown.get("nod"), Fields.at(crownPath, "nod"), 0, 5)
				: new IntRange(0, 0);
		BrokenTop brokenTop = null;
		if (crown.has("broken_top")) {
			String brokenPath = Fields.at(crownPath, "broken_top");
			JsonObject broken = f.object(crown.get("broken_top"), brokenPath);
			f.only(broken, brokenPath, Set.of("from", "chance"));
			brokenTop = new BrokenTop(f.number(f.required(broken, "from", brokenPath), Fields.at(brokenPath, "from"),
					0, 1), f.number(f.required(broken, "chance", brokenPath), Fields.at(brokenPath, "chance"), 0, 1));
		}

		String boughsPath = Fields.at(path, "boughs");
		JsonObject boughs = f.object(f.required(json, "boughs", path), boughsPath);
		f.only(boughs, boughsPath, Set.of("tier_spacing", "per_tier", "reach", "spacing", "broad_gap", "short_reach",
				"between_reach", "limb", "roots", "slope", "slope_stray"));
		IntRange tierSpacing = f.intRange(f.required(boughs, "tier_spacing", boughsPath),
				Fields.at(boughsPath, "tier_spacing"), 1, 16);
		IntRange perTier = f.intRange(f.required(boughs, "per_tier", boughsPath), Fields.at(boughsPath, "per_tier"),
				1, 12);
		Range reach = f.range(f.required(boughs, "reach", boughsPath), Fields.at(boughsPath, "reach"), 0, 2);
		Curve spacing = boughs.has("spacing") ? curve(f, boughs.get("spacing"), Fields.at(boughsPath, "spacing"), 0,
				4) : null;
		IntRange broadGap = boughs.has("broad_gap") ? f.intRange(boughs.get("broad_gap"), Fields.at(boughsPath,
				"broad_gap"), 1, 8) : new IntRange(2, 3);
		Range shortReach = boughs.has("short_reach") ? f.range(boughs.get("short_reach"), Fields.at(boughsPath,
				"short_reach"), 0, 2) : new Range(0.55, 0.65);
		double betweenReach = boughs.has("between_reach") ? f.number(boughs.get("between_reach"), Fields.at(
				boughsPath, "between_reach"), 0, 2) : 0.8;
		Curve slope = boughs.has("slope") ? curve(f, boughs.get("slope"), Fields.at(boughsPath, "slope"), -1, 1) : null;
		double slopeStray = boughs.has("slope_stray") ? f.number(boughs.get("slope_stray"), Fields.at(boughsPath,
				"slope_stray"), 0, 1) : 0;
		Limb limb = null;
		if (boughs.has("limb")) {
			String limbPath = Fields.at(boughsPath, "limb");
			JsonObject wood = f.object(boughs.get("limb"), limbPath);
			f.only(wood, limbPath, Set.of("from", "share"));
			limb = new Limb(f.number(f.required(wood, "from", limbPath), Fields.at(limbPath, "from"), 2, 16),
					f.number(f.required(wood, "share", limbPath), Fields.at(limbPath, "share"), 0, 0.8));
		}
		boolean ownRoots = false;
		if (boughs.has("roots")) {
			String rootsPath = Fields.at(boughsPath, "roots");
			String roots = f.string(boughs.get("roots"), rootsPath);
			if (!roots.equals("nearest") && !roots.equals("own")) {
				throw f.error(rootsPath, "roots is nearest or own, got " + roots);
			}
			ownRoots = roots.equals("own");
		}

		String needlesPath = Fields.at(path, "needles");
		JsonObject needles = f.object(f.required(json, "needles", path), needlesPath);
		f.only(needles, needlesPath, Set.of("shape", "max_width", "tip_lift", "lift_chance", "width", "droop",
				"droop_least", "droop_chance"));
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
		Curve width = needles.has("width") ? curve(f, needles.get("width"), Fields.at(needlesPath, "width"), 1, 9)
				: null;
		int most = needles.has("droop") ? f.integer(needles.get("droop"), Fields.at(needlesPath, "droop"), 0, 5) : 0;
		IntRange droop = new IntRange(needles.has("droop_least") ? f.integer(needles.get("droop_least"),
				Fields.at(needlesPath, "droop_least"), 0, most) : most, most);
		double droopChance = needles.has("droop_chance") ? f.number(needles.get("droop_chance"), Fields.at(
				needlesPath, "droop_chance"), 0, 1) : 0;

		Range heightSpread = new Range(0.86, 1.14);
		Range radiusSpread = new Range(0.9, 1.08);
		Range asymmetry = new Range(0, 0);
		Range taperSpread = new Range(1, 1);
		Range slopeSpread = new Range(1, 1);
		if (json.has("variation")) {
			String variationPath = Fields.at(path, "variation");
			JsonObject variation = f.object(json.get("variation"), variationPath);
			f.only(variation, variationPath, Set.of("height", "radius", "asymmetry", "taper", "slope"));
			if (variation.has("height")) {
				heightSpread = f.range(variation.get("height"), Fields.at(variationPath, "height"), 0.25, 2);
			}
			if (variation.has("radius")) {
				radiusSpread = f.range(variation.get("radius"), Fields.at(variationPath, "radius"), 0.25, 2);
			}
			if (variation.has("asymmetry")) {
				asymmetry = f.range(variation.get("asymmetry"), Fields.at(variationPath, "asymmetry"), 0, 0.9);
			}
			if (variation.has("taper")) {
				taperSpread = f.range(variation.get("taper"), Fields.at(variationPath, "taper"), 0.25, 4);
			}
			if (variation.has("slope")) {
				slopeSpread = f.range(variation.get("slope"), Fields.at(variationPath, "slope"), 0, 2);
			}
		}

		WideTrunk wide = null;
		Flare flare = null;
		if (json.has("trunk")) {
			String trunkPath = Fields.at(path, "trunk");
			JsonObject trunk = f.object(json.get("trunk"), trunkPath);
			f.only(trunk, trunkPath, Set.of("wide", "flare"));
			wide = trunk.has("wide") ? wideTrunk(f, trunk.get("wide"), Fields.at(trunkPath, "wide")) : null;
			flare = trunk.has("flare") ? flare(f, trunk.get("flare"), Fields.at(trunkPath, "flare")) : null;
		}

		KrummholzParameters krummholz = null;
		if (json.has("krummholz")) {
			String krummholzPath = Fields.at(path, "krummholz");
			krummholz = KrummholzParameters.read(f, f.object(json.get("krummholz"), krummholzPath), krummholzPath);
		}

		return new ConiferParameters(growth.height(), growth.radius(), leader, clearance, skirtRise,
				profile, young, oldProfile, tierSpacing, perTier, reach, maxWidth, tipLift, liftChance, prune, collar,
				tipCover, nod, brokenTop, spacing, broadGap, shortReach, betweenReach, limb, ownRoots, width, droop,
				droopChance, slope, slopeStray, heightSpread, radiusSpread, asymmetry, taperSpread, slopeSpread,
				wide, flare, krummholz);
	}

	private static WideTrunk wideTrunk(Fields f, JsonElement json, String path) {
		JsonObject wide = f.object(json, path);
		f.only(wide, path, Set.of("from", "chance", "share"));
		return new WideTrunk(f.number(f.required(wide, "from", path), Fields.at(path, "from"), 0, 1),
				f.number(f.required(wide, "chance", path), Fields.at(path, "chance"), 0, 1),
				f.number(f.required(wide, "share", path), Fields.at(path, "share"), 0, 0.8));
	}

	private static Flare flare(Fields f, JsonElement json, String path) {
		JsonObject flare = f.object(json, path);
		f.only(flare, path, Set.of("from", "roots", "height"));
		return new Flare(f.number(f.required(flare, "from", path), Fields.at(path, "from"), 0, 1),
				f.intRange(f.required(flare, "roots", path), Fields.at(path, "roots"), 0, 4),
				f.intRange(f.required(flare, "height", path), Fields.at(path, "height"), 1, 4));
	}

	/** Pairs {@code [x, y]} with x rising within [0, 1] and y within [low, high]. */
	private static Curve curve(Fields f, JsonElement json, String path, double low, double high) {
		JsonArray pairs = f.array(json, path);
		if (pairs.isEmpty()) {
			throw f.error(path, "expected at least one [x, y] pair");
		}
		double[] xs = new double[pairs.size()];
		double[] ys = new double[pairs.size()];
		for (int i = 0; i < pairs.size(); i++) {
			String pairPath = Fields.at(path, i);
			JsonArray pair = f.array(pairs.get(i), pairPath);
			if (pair.size() != 2) {
				throw f.error(pairPath, "expected [x, y]");
			}
			xs[i] = f.number(pair.get(0), Fields.at(pairPath, 0), 0, 1);
			ys[i] = f.number(pair.get(1), Fields.at(pairPath, 1), low, high);
			if (i > 0 && xs[i] <= xs[i - 1]) {
				throw f.error(Fields.at(pairPath, 0), "x must rise");
			}
		}
		return new Curve(xs, ys);
	}

	/** Pairs {@code [crown fraction, radius fraction]} from crown fraction 0 to 1. */
	static Curve profile(Fields f, JsonElement json, String path) {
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
