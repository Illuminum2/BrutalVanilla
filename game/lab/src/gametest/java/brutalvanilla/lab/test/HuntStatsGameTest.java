package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Hunt statistics, not a test of anything: each repeat is one hunt of hunters against one prey on their own plans, and
 * logs one {@code HUNT|} line. {@code experiments/2026-12-animal-review/hunts.py} starts and sums up the runs.
 *
 * <p>The environment variable {@code BV_HUNTS}, {@code <hunts each>;<pairs>;<terrains>;<traced>;<first>} with
 * comma-separated names or {@code all}, chooses them, of how many of each a {@code TRACE|} line a second is logged, and the
 * first hunt's number, 0 if left out; {@code -PgtRepeat} must be at least their product. Without it the test passes at once.
 *
 * <p>With {@code BV_COST=1} each hunt also logs {@code COST|} lines: what its first hunter's own ticks cost, by what it does
 * and how it goes, as ticks, microseconds in the mean and at most, and blocks read in the mean and at most.
 *
 * <p>A hunt's number settles all its chances, so it can be played again, and with other plans or code from the same start.
 */
public final class HuntStatsGameTest {
	private static final String ARENA = "brutalvanilla-lab-test:hunt_arena";
	/**
	 * Along the hunt and across it. Both are longer than the plans' longest chase, or the prey runs into the end wall and
	 * is caught there; a slope rises as far as it is long, and longer it would leave the world.
	 */
	private static final int LEVEL = 304, SLOPE = 272, WIDTH = 64;
	/**
	 * Between arenas. Loading them is most of a run's cost, so it is small: barrier walls close each arena, and a
	 * hunter's own prey is nearer to it than any neighbour's. A hunt that targeted another's prey is reported.
	 */
	private static final int PADDING = 24;
	private static final int FLOOR_Y = 1;
	/** Where the hunters start along the arena; a stooping eagle needs more of it in front. */
	private static final double BEHIND = 24, EAGLE_BEHIND = 16;
	private static final int SECOND = 20;
	/** No hunt takes longer than the plans' longest time and a little; a hunter that has not started by then never will. */
	private static final int CAP = 240 * SECOND, NEVER = 60 * SECOND;
	/** Ticks without a hunter hunting after which the hunt is over. */
	private static final int OVER = 5 * SECOND;
	/** Blocks of a drop that count as a fall. */
	private static final double FALL = 3;
	/** Above the ids the game gives out. */
	private static final int FIRST_ID = 1_000_000_000;
	private static final AtomicInteger NEXT = new AtomicInteger();

	/** @param start blocks from the hunters to the prey, about two thirds of the hunt's {@code within} */
	private record Pair(String name, EntityType<Grazer> hunter, int hunters, EntityType<Grazer> prey, int start) {}

	/**
	 * SHORE and EDGE have a lake beside the prey, which starts 4 to 8 or 1 to 2 blocks from it. The two of ROCK are slopes
	 * under rock in steps of two blocks, up which only the sure-footed get. WATER is one pool, wall to wall; WATER_SHORE and
	 * WATER_BANK have land beside the prey, 10 to 15 or 3 to 5 blocks from it and level with the water.
	 */
	private enum Ground {
		FLAT, PREY_ABOVE, PREY_BELOW, WOOD, SHORE, EDGE, ROCK_PREY_ABOVE, ROCK_PREY_BELOW, WATER, WATER_SHORE, WATER_BANK;

		boolean slopes() {
			return this != FLAT && this != WOOD && this != SHORE && this != EDGE && !pool();
		}

		boolean pool() {
			return this == WATER || this == WATER_SHORE || this == WATER_BANK;
		}
	}

	/** Where the rock starts along the hunt, above the prey or at the hunters' backs, and how many of its steps there are. */
	private static final int ROCK_ABOVE = 43, ROCK_BEHIND = 23, ROCK = 12;

	/** Blocks of water in the pool, and how far over its ground the animals start. */
	private static final int DEEP = 8, AFLOAT = 5;

	private static final List<Pair> PAIRS = List.of(
			new Pair("wolves_deer", Species.GREY_WOLF, 3, Species.RED_DEER, 21),
			new Pair("lynx_rabbit", Species.EURASIAN_LYNX, 1, Species.EUROPEAN_RABBIT, 16),
			new Pair("lion_zebra", Species.LION, 1, Species.PLAINS_ZEBRA, 16),
			new Pair("lion_sheep", Species.LION, 1, Species.DOMESTIC_SHEEP, 16),
			new Pair("tiger_deer", Species.TIGER, 1, Species.RED_DEER, 16),
			new Pair("hyenas_zebra", Species.SPOTTED_HYENA, 3, Species.PLAINS_ZEBRA, 21),
			new Pair("polarbear_seal", Species.POLAR_BEAR, 1, Species.GREY_SEAL, 16),
			new Pair("sandcat_frog", Species.SAND_CAT, 1, Species.COMMON_FROG, 11),
			new Pair("eagle_rabbit", Species.GOLDEN_EAGLE, 1, Species.EUROPEAN_RABBIT, 64),
			new Pair("wolves_ibex", Species.GREY_WOLF, 3, Species.ALPINE_IBEX, 21),
			new Pair("sabre_muskox", Species.SABRE_TOOTHED_TIGER, 1, Species.MUSK_OX, 13),
			new Pair("lynx_chamois", Species.EURASIAN_LYNX, 1, Species.ALPINE_CHAMOIS, 16),
			new Pair("croc_deer", Species.CROCODILE, 1, Species.RED_DEER, 5),
			new Pair("cat_squirrel", Species.DOMESTIC_CAT, 1, Species.RED_SQUIRREL, 11),
			new Pair("ocelot_rabbit", Species.OCELOT, 1, Species.EUROPEAN_RABBIT, 16),
			new Pair("otter_frog", Species.EURASIAN_OTTER, 1, Species.COMMON_FROG, 8),
			new Pair("seal_platypus", Species.GREY_SEAL, 1, Species.PLATYPUS, 11),
			new Pair("orcas_seal", Species.ORCA, 2, Species.GREY_SEAL, 21));

	@GameTest(structure = ARENA, maxTicks = CAP + SECOND, padding = PADDING, skyAccess = true)
	public void hunt(GameTestHelper helper) {
		String wanted = System.getenv("BV_HUNTS");
		if (wanted == null) {
			helper.succeed();
			return;
		}
		String[] parts = wanted.split(";");
		int each = Integer.parseInt(parts[0]);
		List<Pair> pairs = PAIRS.stream().filter(p -> chosen(parts[1], p.name())).toList();
		List<Ground> grounds = List.of(Ground.values()).stream()
				.filter(g -> chosen(parts[2], g.name().toLowerCase(Locale.ROOT))).toList();
		int job = NEXT.getAndIncrement();
		if (job >= each * pairs.size() * grounds.size()) {
			helper.succeed();
			return;
		}
		int rep = job % each, kind = job / each;
		int first = parts.length > 4 ? Integer.parseInt(parts[4]) : 0;
		var hunt = new Hunt(helper, pairs.get(kind / grounds.size()), grounds.get(kind % grounds.size()), first + rep,
				parts.length > 3 && rep < Integer.parseInt(parts[3]));
		helper.onEachTick(hunt::tick);
		helper.succeedWhen(() -> helper.assertTrue(hunt.over, "hunting"));
	}

	private static boolean chosen(String list, String name) {
		return list.equals("all") || List.of(list.split(",")).contains(name);
	}

	private static final class Hunt {
		private final GameTestHelper helper;
		private final Pair pair;
		private final Ground ground;
		private final int rep, length;
		private final boolean traced;
		private String said = "";
		private final List<Track> hunters = new ArrayList<>();
		private final Track prey;
		boolean over;
		/** Its first hunter's cost, and by behaviour and gait its ticks, nanoseconds, blocks read and the most of both. */
		private final @Nullable TickCost cost;
		private final Map<String, long[]> costs = new TreeMap<>();
		private int ticks, began = -1, idle;
		private String why = "";
		private boolean fled, wrong;
		/** How steeply it came down on its prey as it first struck, 1 for 45 degrees and below 0 for up. */
		private double struckFrom = Double.NaN;

		Hunt(GameTestHelper helper, Pair pair, Ground ground, int rep, boolean traced) {
			this.helper = helper;
			this.pair = pair;
			this.ground = ground;
			this.rep = rep;
			this.length = ground.slopes() ? SLOPE : LEVEL;
			this.traced = traced;
			double behind = pair.hunter() == Species.GOLDEN_EAGLE ? EAGLE_BEHIND : BEHIND;
			double middle = WIDTH / 2.0 + 0.5;
			// Each repeat stands a little elsewhere: the same scene twice tells little.
			double aside = (rep % 7) - 3;
			// The start distance is meant along the ground, so on a slope it is less on the map.
			double apart = ground.slopes() ? pair.start() / Math.sqrt(2) : pair.start();
			float wide = pair.hunter().getWidth();
			Vec3 from = at(behind + 0.5, middle, wide);
			Vec3 to = at(behind + apart + 0.5, middle + aside, pair.prey().getWidth());
			build(new Random(31L * rep + 7), from, to);
			int number = (ground.ordinal() * 100 + PAIRS.indexOf(pair)) * 10_000 + rep;
			var chances = new Random(1_000_003L * number + 11);
			if (ground.pool()) {
				from = from.add(0, AFLOAT, 0);
				to = to.add(0, AFLOAT, 0);
			}
			int bank = -1;
			if (ground == Ground.SHORE || ground == Ground.EDGE) {
				bank = (int) Math.round(to.z) + (ground == Ground.SHORE ? 4 + rep % 5 : 1 + rep % 2);
				lake(bank);
				// A seal rests on a marked bank only; the arena's is the strip from the water to it.
				if (pair.prey() == Species.GREY_SEAL) {
					haulOut((int) to.x, (int) to.z - 2, bank);
					// On the carpet: started inside it, it hops up to get off its place, and flees most of a second later.
					to = to.add(0, 1 / 16.0, 0);
				}
				// The crocodile lies in wait in the water, off the prey.
				if (pair.hunter() == Species.CROCODILE) {
					from = new Vec3(to.x - 3, FLOOR_Y + 0.2, bank + 1.5);
				}
			}
			// So near the bank the hunter would else start inside it.
			if (ground == Ground.WATER_BANK) {
				from = new Vec3(from.x, from.y, Math.min(from.z, to.z));
			}
			for (int i = 0; i < pair.hunters(); i++) {
				double z = from.z + 3 * (i - pair.hunters() / 2);
				var hunter = new Track(helper, pair.hunter(), new Vec3(from.x, from.y, z), FIRST_ID + 8 * number + i,
						chances);
				hunter.mob.automatic("day", chances.nextLong());
				hunter.mob.drives(0.9, 0, false);
				hunters.add(hunter);
			}
			cost = System.getenv("BV_COST") == null ? null : TickCost.watch(hunters.getFirst().mob);
			prey = new Track(helper, pair.prey(), to, FIRST_ID + 8 * number + pair.hunters(), chances);
			prey.mob.automatic("morning", chances.nextLong());
			prey.turn(chances.nextFloat() * 360);
			// A seal beside the lake is tired, so that it rests ashore and does not walk straight back in.
			if (pair.prey() == Species.GREY_SEAL && bank >= 0) {
				prey.mob.drives(0.1, 0.9, false);
			}
		}

		/**
		 * Where an animal stands this far along the hunt and across: on the highest step under its width, so that none
		 * starts inside the slope.
		 */
		private Vec3 at(double along, double across, float wide) {
			int step = Math.max(height((int) (along - wide / 2)), height((int) (along + wide / 2)));
			return new Vec3(along, FLOOR_Y + step + 1, across);
		}

		/** Blocks the ground stands above the floor: on a slope one more with every block, 45 degrees. */
		private int height(int x) {
			int along = Math.max(0, Math.min(length - 1, x));
			return switch (ground) {
				case PREY_ABOVE -> along;
				case PREY_BELOW -> length - 1 - along;
				case ROCK_PREY_ABOVE -> along + Math.clamp(along - ROCK_ABOVE + 1, 0, ROCK);
				case ROCK_PREY_BELOW -> length - 1 - along + Math.clamp(ROCK_BEHIND - along, 0, ROCK);
				default -> 0;
			};
		}

		private void build(Random random, Vec3 from, Vec3 to) {
			int shore = switch (ground) {
				case WATER_SHORE -> (int) Math.floor(to.z) + 10 + rep % 6;
				case WATER_BANK -> (int) Math.floor(to.z) + 3 + rep % 3;
				default -> WIDTH;
			};
			for (int x = -1; x <= length; x++) {
				for (int z = -1; z <= WIDTH; z++) {
					int y = FLOOR_Y + height(x);
					if (x < 0 || x == length || z < 0 || z == WIDTH) {
						for (int up = -1; up <= DEEP + 4; up++) {
							set(x, y + up, z, Blocks.BARRIER.defaultBlockState());
						}
					} else {
						set(x, y - 1, z, Blocks.DIRT.defaultBlockState());
						set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
						for (int up = 1; ground.pool() && up <= DEEP; up++) {
							set(x, y + up, z, (z < shore ? Blocks.WATER : Blocks.GRASS_BLOCK).defaultBlockState());
						}
					}
				}
			}
			if (ground == Ground.WOOD) {
				wood(random, from, to);
			}
		}

		/** Water from the bank to the far wall: one block deep for three blocks out, then three. */
		private void lake(int bank) {
			for (int x = 2; x < length - 2; x++) {
				for (int z = bank; z < WIDTH - 2; z++) {
					for (int down = 0; down < 3; down++) {
						set(x, FLOOR_Y - down, z, down == 0 || z >= bank + 3 ? Blocks.WATER.defaultBlockState()
								: Blocks.DIRT.defaultBlockState());
					}
					set(x, FLOOR_Y - 3, z, Blocks.DIRT.defaultBlockState());
				}
			}
		}

		private void haulOut(int middle, int from, int bank) {
			for (int x = middle - 2; x <= middle + 2; x++) {
				for (int z = from; z < bank; z++) {
					set(x, FLOOR_Y + 1, z, Blocks.CARPET.cyan().defaultBlockState());
				}
			}
		}

		/** Trees of three kinds 5 to 8 blocks apart, short grass and bushes between them, room round the starts. */
		private void wood(Random random, Vec3 from, Vec3 to) {
			for (int x = 3; x < length - 2; x += 6) {
				for (int z = 3; z < WIDTH - 2; z += 6) {
					int tx = x + random.nextInt(3) - 1, tz = z + random.nextInt(3) - 1;
					if (near(tx, tz, from, 4) || near(tx, tz, to, 4)) {
						continue;
					}
					tree(tx, tz, random.nextInt(3), random);
				}
			}
			for (int x = 0; x < length; x++) {
				for (int z = 0; z < WIDTH; z++) {
					int roll = random.nextInt(100);
					BlockPos pos = helper.absolutePos(new BlockPos(x, FLOOR_Y + 1, z));
					if (roll < 22 && helper.getLevel().getBlockState(pos).isAir() && !near(x, z, from, 2)
							&& !near(x, z, to, 2)) {
						set(x, FLOOR_Y + 1, z, roll < 2 ? leaves(Blocks.OAK_LEAVES)
								: (roll < 6 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState());
					}
				}
			}
		}

		private static boolean near(int x, int z, Vec3 at, double blocks) {
			return Math.hypot(x + 0.5 - at.x, z + 0.5 - at.z) < blocks;
		}

		/** An oak, a birch or a spruce, the spruce with its boughs from two blocks up. */
		private void tree(int x, int z, int kind, Random random) {
			Block log = kind == 0 ? Blocks.OAK_LOG : kind == 1 ? Blocks.BIRCH_LOG : Blocks.SPRUCE_LOG;
			BlockState leaf = leaves(kind == 0 ? Blocks.OAK_LEAVES : kind == 1 ? Blocks.BIRCH_LEAVES
					: Blocks.SPRUCE_LEAVES);
			int height = (kind == 2 ? 6 : 4) + random.nextInt(2);
			int top = FLOOR_Y + height;
			for (int y = kind == 2 ? FLOOR_Y + 3 : top - 1; y <= top + 1; y++) {
				int radius = y > top ? 1 : kind == 2 ? (top - y) % 2 + 1 : 2;
				for (int dx = -radius; dx <= radius; dx++) {
					for (int dz = -radius; dz <= radius; dz++) {
						if (Math.abs(dx) + Math.abs(dz) < 2 * radius || radius == 0) {
							set(x + dx, y, z + dz, leaf);
						}
					}
				}
			}
			for (int y = FLOOR_Y + 1; y <= top; y++) {
				set(x, y, z, log.defaultBlockState());
			}
		}

		private static BlockState leaves(Block block) {
			return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		}

		private void set(int x, int y, int z, BlockState state) {
			helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)), state, Block.UPDATE_CLIENTS);
		}

		void tick() {
			if (over) {
				return;
			}
			ticks++;
			boolean hunting = false;
			for (Track hunter : hunters) {
				hunter.tick();
				boolean now = hunter.mob.isAlive() && hunter.mob.behaviour().equals("hunt");
				hunting |= now;
				if (now && hunter.mob.action() != null && Double.isNaN(struckFrom)) {
					Vec3 off = hunter.mob.position().subtract(prey.mob.position());
					struckFrom = off.y / Math.max(1, off.horizontalDistance());
				}
				if (hunter.hunted && !now) {
					String reason = hunter.mob.reason();
					why = reason.contains("gave up") || reason.startsWith("hit by") ? reason
							: hunter.mob.behaviour() + ": " + reason;
				}
				hunter.hunted = now;
				Entity target = hunter.mob.getTarget();
				wrong |= target != null && target != prey.mob;
			}
			prey.tick();
			if (cost != null) {
				count(hunters.getFirst().mob, cost);
			}
			if (traced) {
				trace(hunters.stream().map(h -> h.mob).min(Comparator.comparingDouble(prey.mob::distanceTo)).orElseThrow(), prey.mob);
			}
			fled |= prey.mob.behaviour().equals("flee");
			if (hunting && began < 0) {
				began = ticks;
			}
			idle = hunting ? 0 : idle + 1;
			if (!prey.mob.isAlive()) {
				boolean killed = hunters.stream().anyMatch(h -> h.mob == prey.mob.getLastHurtByMob());
				end(killed ? "kill" : "prey_died", killed ? "" : String.valueOf(prey.mob.getLastDamageSource() == null
						? "?" : prey.mob.getLastDamageSource().getMsgId()));
			} else if (hunters.stream().noneMatch(h -> h.mob.isAlive())) {
				end("hunters_died", why);
			} else if (began >= 0 && idle >= OVER) {
				end("gave_up", why);
			} else if (began < 0 && ticks >= NEVER) {
				end("never", hunters.getFirst().mob.behaviour() + ": " + hunters.getFirst().mob.reason());
			} else if (ticks >= CAP - SECOND) {
				end("timeout", hunters.getFirst().mob.reason());
			}
		}

		private void count(Grazer hunter, TickCost cost) {
			long[] sum = costs.computeIfAbsent(hunter.behaviour() + "/" + hunter.gait(), key -> new long[5]);
			sum[0]++;
			sum[1] += cost.nanos;
			sum[2] += cost.reads;
			sum[3] = Math.max(sum[3], cost.nanos);
			sum[4] = Math.max(sum[4], cost.reads);
		}

		/** Every second, and when what one of the two does changes: the nearest hunter, the prey and how they stand. */
		private void trace(Grazer hunter, Grazer hunted) {
			String says = hunter.behaviour() + "/" + hunter.gait() + "/" + (hunter.action() == null ? "-" : hunter.action().name())
					+ ": " + hunter.reason() + " | " + hunted.behaviour() + "/" + hunted.gait() + ": " + hunted.reason();
			if (ticks % SECOND != 0 && says.equals(said)) {
				return;
			}
			said = says;
			Vec3 to = hunter.position().subtract(hunted.position());
			double off = Math.abs(Mth.wrapDegrees(Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG - 90 - hunted.getYHeadRot()));
			LabMod.LOGGER.info("TRACE|{}|{}|{}|{}", pair.name(), ground.name().toLowerCase(Locale.ROOT), rep,
					String.format(Locale.ROOT, "%.1f s, %.1f off, %.1f up, %.1f and %.1f blocks a second, %.0f deg off its head%s%s, "
									+ "health %.0f and %.0f | %s",
							ticks / (double) SECOND, to.length(), to.y, speed(hunter), speed(hunted), off,
							hunted.headUp() ? " up" : " down", hunted.watches(hunter) ? " watches" : "", hunter.getHealth(), hunted.getHealth(), says));
		}

		private static double speed(Grazer mob) {
			return SECOND * Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo);
		}

		private void end(String outcome, String reason) {
			over = true;
			Vec3 last = helper.relativeVec(prey.mob.position());
			boolean wall = last.x < 4 || last.x > length - 4 || last.z < 4 || last.z > WIDTH - 4;
			LabMod.LOGGER.info("HUNT|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}|{}", pair.name(),
					ground.name().toLowerCase(Locale.ROOT), rep, outcome, reason.replace('|', '/'),
					String.format(Locale.ROOT, "%.1f", (ticks - Math.max(began, 0)) / (double) SECOND),
					String.format(Locale.ROOT, "%.0f", prey.farthest),
					String.format(Locale.ROOT, "%.0f", hunters.stream().mapToDouble(h -> h.farthest).max().orElse(0)),
					fled ? 1 : 0, hunters.stream().mapToInt(h -> h.falls).sum(),
					hunters.stream().anyMatch(h -> h.fallHurt) ? 1 : 0, wall ? 1 : 0, wrong ? 1 : 0,
					Double.isNaN(struckFrom) ? "-" : String.format(Locale.ROOT, "%.2f", struckFrom));
			costs.forEach((what, sum) -> LabMod.LOGGER.info("COST|{}|{}|{}|{}|{}|{}|{}|{}|{}", pair.name(),
					ground.name().toLowerCase(Locale.ROOT), rep, what, sum[0],
					String.format(Locale.ROOT, "%.1f", sum[1] / 1e3 / sum[0]), sum[3] / 1000, sum[2] / sum[0], sum[4]));
			TickCost.forget(hunters.stream().map(h -> h.mob).toList());
			hunters.forEach(h -> h.mob.discard());
			prey.mob.discard();
		}
	}

	/** One animal: how far it got from where it started, and its falls. */
	private static final class Track {
		final Grazer mob;
		boolean hunted, fallHurt;
		double farthest;
		int falls;
		private final Vec3 start;
		private double peak = Double.NEGATIVE_INFINITY;
		private float health;

		/** Its id, UUID and chances are set before it joins the level, as its timing, build and turns come from them. */
		Track(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, int id, Random chances) {
			mob = type.create(helper.getLevel(), EntitySpawnReason.STRUCTURE);
			mob.setId(id);
			mob.setUUID(new UUID(chances.nextLong(), chances.nextLong()));
			mob.getRandom().setSeed(chances.nextLong());
			mob.setPersistenceRequired();
			mob.snapTo(helper.absoluteVec(at));
			helper.getLevel().addFreshEntity(mob);
			mob.removeFreeWill();
			mob.asInGame();
			health = mob.getHealth();
			start = mob.position();
		}

		void turn(float yaw) {
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}

		void tick() {
			if (mob.isAlive()) {
				farthest = Math.max(farthest, mob.position().distanceTo(start));
			}
			// A flier's height is not a fall.
			if (mob.getType() != Species.GOLDEN_EAGLE) {
				if (mob.onGround() || mob.isInWater()) {
					if (peak - mob.getY() >= FALL) {
						falls++;
					}
					peak = mob.getY();
				} else {
					peak = Math.max(peak, mob.getY());
				}
			}
			if (mob.getHealth() < health && mob.getLastDamageSource() != null
					&& mob.getLastDamageSource().is(DamageTypeTags.IS_FALL)) {
				fallHurt = true;
			}
			health = mob.getHealth();
		}
	}
}
