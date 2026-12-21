package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.jspecify.annotations.Nullable;

/** One seed's conifer at one age: its trunk, and its tiers of boughs as they are drawn, before the fans grow. */
final class ConiferProportions implements TreeProportions {
	/** How far a tier's rotation strays from half a slot past the tier below, in slots. */
	private static final double STAGGER = 0.1;
	/** How far a bough strays from its slot's angle, in slots. */
	private static final double JITTER = 0.05;
	/** The crown radius from which boughs show. */
	private static final double LEAST_RADIUS = 0.5;

	/** The highest log, under the needle leader; negative for a shoot of needles alone. */
	final int trunkTop;
	/** The side of the last log on which the leader of a broken top stands, or null for an unbroken one. */
	final @Nullable Face shoot;
	/** The side to which the tip nods. */
	final Face nod;
	/** Blocks the grown tree's tip nods. */
	final int nodding;
	/** Whether the crown takes on the shape of an old tree. */
	private final boolean veteran;
	/** The height below which the trunk is two logs wide, towards +x and +z; 0 for a slim one. */
	final int wideTop;
	/** The columns of the root flares, each with the blocks it rises. */
	final Map<Column, Integer> flares;
	private final ConiferParameters p;
	private final long seed;
	private final double radius;
	private final int height;
	/** The seed's height when old, which fixes where its tiers sit. */
	private final double grown;
	private final int clearance;
	private final double age;

	/** The proportions of the habit that the request's stand asks for. */
	static TreeProportions of(ConiferParameters p, GenerationRequest request, double age) {
		String stand = stand(p, request);
		return stand.equals(ConiferParameters.WIND_BEATEN)
				? new KrummholzProportions(p.krummholz(), request.seed(), age)
				: new ConiferProportions(p, request.seed(), stand, age);
	}

	private ConiferProportions(ConiferParameters p, long seed, String stand, double age) {
		this.p = p;
		this.seed = seed;
		this.age = age;
		Rng proportions = Rng.of(seed, "proportions");
		radius = p.radius().at(age) * proportions.range(p.radiusSpread());
		double heightScale = proportions.range(p.heightSpread());
		double broken = brokenAt(p, seed);
		height = (int) Math.max(1, Math.round(p.height().at(Math.min(age, broken)) * heightScale));
		grown = p.height().at(1) * heightScale;
		clearance = clearance(p, stand, age);
		trunkTop = height - 1 - p.leader();
		shoot = trunkTop >= 0 && age >= broken ? Face.HORIZONTAL[Rng.of(seed, "shoot").range(new IntRange(0, 3))] : null;
		nod = Face.HORIZONTAL[Rng.of(seed, "nod").range(0, 3)];
		nodding = Rng.of(seed, "nodding").range(p.nod());
		// The same draw as the wide trunk's, so that the mightiest crowns stand on the mightiest trunks.
		veteran = p.oldProfile() != null && Rng.of(seed, "wide trunk").chance(p.oldProfile().chance());
		ConiferParameters.WideTrunk wide = p.wide();
		wideTop = wide != null && age >= wide.from() && Rng.of(seed, "wide trunk").chance(wide.chance())
				? Math.clamp((int) Math.round(wide.share() * height), 0, Math.max(0, trunkTop)) : 0;
		flares = trunkTop > 0 && p.flare() != null && age >= p.flare().from() ? flares(p.flare()) : Map.of();
	}

	/** The root flares on some sides of the trunk; on a wide trunk each is two logs wide, one of them lower. */
	private Map<Column, Integer> flares(ConiferParameters.Flare flare) {
		Map<Column, Integer> flares = new LinkedHashMap<>();
		Rng rng = Rng.of(seed, "flares");
		int count = rng.range(flare.roots());
		int first = rng.range(0, 3);
		for (int i = 0; i < count; i++) {
			Face face = Face.HORIZONTAL[(first + i) % 4];
			Rng root = Rng.of(seed, "flare", i);
			int rise = root.range(flare.height());
			int x = face.dx * out(face, 0), z = face.dz * out(face, 0);
			flares.put(new Column(x, z), rise);
			if (wideTop > 0) {
				flares.put(new Column(x + Math.abs(face.dz), z + Math.abs(face.dx)), Math.max(1, rise - 1));
			}
		}
		return flares;
	}

	/** Blocks from the origin's column to the first one outside the trunk at a height, straight out from a side. */
	int out(Face face, int y) {
		return y < wideTop && face.dx + face.dz > 0 ? 2 : 1;
	}

	/** The age at which the seed's top breaks, infinite if it never does. */
	private static double brokenAt(ConiferParameters p, long seed) {
		ConiferParameters.BrokenTop top = p.brokenTop();
		Rng rng = Rng.of(seed, "broken top");
		return top != null && rng.chance(top.chance()) ? rng.range(new Range(top.from(), 1))
				: Double.POSITIVE_INFINITY;
	}

	/**
	 * A bough as drawn: its direction, how far its fan reaches, half the fan's width, what its tip does and how far out
	 * it is wood, and how many blocks it climbs for each block out.
	 */
	record Bough(int tier, int slot, double angle, double length, boolean lift, double halfWidth, int droop,
			double wood, double slope) {
	}

	/** The boughs leaving the trunk at one height. */
	record Tier(int y, List<Bough> boughs) {
		/**
		 * The bough that starts at a face of the trunk, or null: the nearest in angle that shows, with {@code own}
		 * only one within an eighth turn of the face.
		 */
		@Nullable Bough at(Face face, boolean own) {
			Bough nearest = null;
			double best = Double.MAX_VALUE;
			for (Bough bough : boughs) {
				double gap = TreeGenerator.angleBetween(StrictMath.atan2(face.dz, face.dx), bough.angle);
				if (bough.length > 0 && gap < best) {
					nearest = bough;
					best = gap;
				}
			}
			return !own || best <= TreeGenerator.TAU / 8 + 1e-9 ? nearest : null;
		}
	}

	@Override
	public int height() {
		return height;
	}

	/** Blocks below the lowest needles. */
	@Override
	public int crownBase() {
		return clearance;
	}

	@Override
	public List<Clump> crown() {
		List<Clump> clumps = new ArrayList<>();
		if (boughsShow()) {
			for (Tier tier : tiers()) {
				// A bough that starts at no face shows nothing.
				double reach = 0;
				for (Face face : Face.HORIZONTAL) {
					Bough bough = tier.at(face, p.ownRoots());
					if (bough != null) {
						// Even the shortest shows one block beside the trunk.
						int beside = out(face, tier.y);
						reach = Math.max(reach, beside > 1 ? Math.max(beside, bough.length()) : bough.length());
					}
				}
				clumps.add(new Clump(0, tier.y, 0, reach));
			}
		}
		return clumps;
	}

	@Override
	public Set<Column> foot() {
		if (trunkTop < 0) {
			return Set.of();
		}
		Set<Column> foot = new HashSet<>(flares.keySet());
		foot.add(new Column(0, 0));
		if (wideTop > 0) {
			foot.addAll(List.of(new Column(1, 0), new Column(0, 1), new Column(1, 1)));
		}
		return foot;
	}

	boolean boughsShow() {
		return radius >= LEAST_RADIUS;
	}

	/**
	 * The tiers above the clearance, from the lowest. Each is drawn from the seed and its number alone, so the tiers
	 * below the clearance count too.
	 */
	List<Tier> tiers() {
		List<Tier> tiers = new ArrayList<>();
		// The seed's weak side, where boughs fall short of the profile.
		double weak = Rng.of(seed, "asymmetry").range(p.asymmetry());
		double weakSide = Rng.of(seed, "asymmetry side").nextDouble() * TreeGenerator.TAU;
		double taper = Rng.of(seed, "taper").range(p.taperSpread());
		double slopes = Rng.of(seed, "slope").range(p.slopeSpread());
		double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
		// A small tree's boughs are plain: no wood, no raised tips, and none hangs below the crown.
		boolean small = youth() >= 0.5;
		int nextWide = 1;
		int y = p.clearance().get(ConiferParameters.OPEN);
		for (int tier = 0; y <= trunkTop; tier++) {
			Rng tierRng = Rng.of(seed, "tier", tier);
			int count = tierRng.range(p.perTier());
			int spacing = tierRng.range(p.tierSpacing());
			if (p.spacing() != null) {
				spacing = (int) Math.max(1, Math.round(spacing * p.spacing().at(y / grown)));
			}
			rotation += (0.5 + tierRng.range(-STAGGER, STAGGER)) * TreeGenerator.TAU / count;
			boolean wide = tier == nextWide;
			if (wide) {
				nextWide += tier == 1 ? p.broadGap().min() : tierRng.range(p.broadGap());
			}
			if (y >= clearance) {
				double crown = (double) (y - clearance) / Math.max(1, height - 1 - clearance);
				double local = radius * StrictMath.pow(profile(crown), taper);
				double slope = p.slope() == null ? 0 : slopes * p.slope().at(crown);
				double steepest = -(y - 1) / (2 * radius);
				double width = width(crown);
				// Short fans between the broad ones keep the trunk covered without closing the outer gaps.
				if (y == trunkTop) {
					// Only the four roots touch the leader, leaving its corners open.
					local = 0;
				} else {
					double share = wide ? 1 : nextWide - tier == 2 ? p.betweenReach() : tierRng.range(p.shortReach());
					if (p.young() != null) {
						share += ((tier % 2 == 0 ? 1 : p.young().step()) - share) * youth();
					}
					local *= share;
				}
				List<Bough> boughs = new ArrayList<>();
				for (int slot = 0; slot < count; slot++) {
					Rng rng = Rng.of(seed, "bough", tier, slot);
					double reach = rng.range(p.reach());
					double angle = rotation + (slot + rng.range(-JITTER, JITTER)) * TreeGenerator.TAU / count;
					boolean lift = rng.chance(p.liftChance()) && !small;
					double shortfall = weak * (1 + StrictMath.cos(angle - weakSide)) / 2;
					double length = boughsShow() ? reach * local * (1 - shortfall) + 0.5 : 0;
					double stray = Rng.of(seed, "slope", tier, slot).range(-p.slopeStray(), p.slopeStray()) * (1 - youth());
					// Near the ground a bough hangs less, so the lowest ones do not pile up on it; none climbs over the
					// tree's top.
					double climb = Math.clamp(slope + stray, steepest, (height - 2 - y) / Math.max(1, length));
					// A deep droop ends above the clearance.
					int room = (int) Math.floor(y + climb * length) - clearance;
					int droop = Math.max(p.droop().min(), Math.min(room,
							Rng.of(seed, "droop depth", tier, slot).range(p.droop())));
					if (!Rng.of(seed, "droop", tier, slot).chance(p.droopChance()) || small && y - droop < clearance) {
						droop = 0;
					}
					boughs.add(new Bough(tier, slot, angle, length, lift, (width - 1) / 2.0 + 0.25, droop,
							p.limb() != null && !small && length >= p.limb().from() ? p.limb().share() * length : 0,
							climb));
				}
				tiers.add(new Tier(y, boughs));
			}
			y += spacing;
		}
		return tiers;
	}

	/** The fraction of the radius at a fraction up the live crown, between the small, the grown and the old tree's. */
	private double profile(double crown) {
		double profile = p.profile().at(crown);
		if (p.young() != null) {
			profile += (p.young().profile().at(crown) - profile) * youth();
		}
		ConiferParameters.OldProfile old = p.oldProfile();
		if (veteran && age > old.from()) {
			profile += (old.profile().at(crown) - profile) * (age - old.from()) / (1 - old.from());
		}
		return profile;
	}

	/** The width in blocks of the fans at a fraction up the live crown. */
	private double width(double crown) {
		double width = p.width() == null ? p.maxWidth() : p.width().at(crown);
		return p.young() == null ? width : width + (p.young().width().at(crown) - width) * youth();
	}

	/** Whether a row of needles around the leader is left out, so that a small tree's tip is stepped like its crown. */
	boolean stepsIn(int y) {
		return trunkTop > clearance && youth() >= 0.5 && p.young().step() < 1 && (y - trunkTop) % 2 != 0;
	}

	/** How much of the small tree's shape the crown has: 1 while small, 0 once grown out of it. */
	private double youth() {
		if (p.young() == null) {
			return 0;
		}
		Range ages = p.young().ages();
		return Math.clamp((ages.max() - age) / (ages.max() - ages.min()), 0.0, 1.0);
	}

	/** The stand the environment names, {@code open} if none. */
	private static String stand(ConiferParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a conifer reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(TreeGenerator.STAND, ConiferParameters.OPEN);
		if (stand.equals(ConiferParameters.WIND_BEATEN)) {
			if (p.krummholz() == null) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, request.definition()
						+ " does not grow as krummholz: its definition has no krummholz block", Fields.at(
						"environment", TreeGenerator.STAND));
			}
			return stand;
		}
		if (!p.clearance().containsKey(stand)) {
			Set<String> stands = new TreeSet<>(p.clearance().keySet());
			if (p.krummholz() != null) {
				stands.add(ConiferParameters.WIND_BEATEN);
			}
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ stands, Fields.at("environment", TreeGenerator.STAND));
		}
		return stand;
	}

	/**
	 * Blocks below the lowest needles: young trees keep the open skirt, which rises in a stand as they mature and,
	 * with {@code prune}, in the open as they age.
	 */
	private static int clearance(ConiferParameters p, String stand, double age) {
		int open = p.clearance().get(ConiferParameters.OPEN);
		double t = (age - p.skirtRise().min()) / (p.skirtRise().max() - p.skirtRise().min());
		t = Math.clamp(t, 0.0, 1.0);
		int clearance = (int) Math.round(open + (p.clearance().get(stand) - open) * t);
		if (p.prune() != null) {
			// Old trees shed their lowest boughs in the open too.
			clearance = Math.max(clearance, open + (int) Math.round(p.prune().at(age)));
		}
		return clearance;
	}
}
