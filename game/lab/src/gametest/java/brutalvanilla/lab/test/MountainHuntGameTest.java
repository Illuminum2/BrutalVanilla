package brutalvanilla.lab.test;

import brutalvanilla.kit.WorldTerrain;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.terrain.Approach;
import brutalvanilla.terrain.Escape;
import brutalvanilla.terrain.Footway;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.IntBinaryOperator;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Whole hunts on a mountain, on the prey's own plan. Each prints a line of figures ({@code Hunt: ...}), as whether prey
 * is caught is a matter of chance: play them with {@code -PgtRepeat} to compare two versions.
 */
public final class MountainHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;
	/** Blocks from the middle to the end of the built land, and those of its shell. */
	private static final int HALF = 34, SHELL = 3;
	private static final int LONGEST = 150 * SECOND, MEAL = 30 * SECOND;
	/** Blocks above which a fall hurts. */
	private static final double UNHURT = 3;

	private static final IntBinaryOperator FLAT = (x, z) -> 0;
	/** A step up on each block over 28 blocks, with level ground above and below. */
	private static final IntBinaryOperator SLOPE = (x, z) -> Math.clamp(-x, -14, 14) + 14;
	/** Five blocks wide under a wall of three, above a cliff of twelve; far off to both sides it rises to the top. */
	private static final IntBinaryOperator LEDGE = (x, z) -> x < -2 ? 15 : x > 2 ? 0 : 12 + Math.clamp(Math.abs(z) - 16, 0, 3);

	@GameTest(structure = PAD, maxTicks = LONGEST + MEAL + 10, padding = 40, skyAccess = true)
	public void aLynxHuntsOnFlatGround(GameTestHelper helper) {
		around(helper, "flat", FLAT, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS);
	}

	@GameTest(structure = PAD, maxTicks = LONGEST + MEAL + 10, padding = 40, skyAccess = true)
	public void aLynxHuntsOnASlope(GameTestHelper helper) {
		around(helper, "slope", SLOPE, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS);
	}

	@GameTest(structure = PAD, maxTicks = LONGEST + MEAL + 10, padding = 40, skyAccess = true)
	public void aSabreToothedTigerHuntsOnASlope(GameTestHelper helper) {
		around(helper, "slope", SLOPE, Species.SABRE_TOOTHED_TIGER, Species.RED_DEER);
	}

	/** From along the ledge, or from the top above it. */
	@GameTest(structure = PAD, maxTicks = LONGEST + MEAL + 10, padding = 40, skyAccess = true)
	public void aLynxHuntsOnALedge(GameTestHelper helper) {
		RandomSource random = helper.getLevel().getRandom();
		int side = random.nextBoolean() ? 1 : -1;
		new Scene(helper, "ledge", LEDGE, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS,
				random.nextBoolean() ? new Vec3(0, 0, 13 * side) : new Vec3(-10, 0, 9 * side));
	}

	/** Three wolves that run along the slope at a deer which stands there: one comes down on it from above. */
	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 40, skyAccess = true)
	public void oneOfThePackComesFromAbove(GameTestHelper helper) {
		Walls.open(helper);
		Vec3 middle = helper.absoluteVec(new Vec3(12.5, 2, 12.5));
		build(helper, middle, SLOPE);
		Grazer deer = spawn(helper, middle, SLOPE, Species.RED_DEER, Vec3.ZERO);
		deer.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
		List<Grazer> pack = List.of(spawn(helper, middle, SLOPE, Species.GREY_WOLF, new Vec3(-2, 0, 16)),
				spawn(helper, middle, SLOPE, Species.GREY_WOLF, new Vec3(0, 0, 16)),
				spawn(helper, middle, SLOPE, Species.GREY_WOLF, new Vec3(2, 0, 16)));
		pack.forEach(wolf -> {
			wolf.automatic("day");
			wolf.drives(0.95, 0, false);
		});
		double[] above = new double[1];
		helper.onEachTick(() -> pack.stream().filter(wolf -> deer.isAlive() && wolf.distanceTo(deer) < 8)
				.forEach(wolf -> above[0] = Math.max(above[0], wolf.getY() - deer.getY())));
		helper.succeedWhen(() -> {
			helper.assertTrue(deer.isDeadOrDying(), "the deer lives, " + pack.stream().map(Grazer::reason).toList());
			helper.assertTrue(above[0] >= 2.9, "none came from above, but from " + above[0]);
		});
	}

	/** What a look for the best side costs on real ground; printed, as a loaded machine is no measure. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 40, skyAccess = true)
	public void looksForTheBestSide(GameTestHelper helper) {
		Vec3 middle = helper.absoluteVec(new Vec3(12.5, 2, 12.5));
		build(helper, middle, SLOPE);
		var terrain = WorldTerrain.of(helper.getLevel());
		var random = new Random(1);
		for (int round = 0; round < 6; round++) {
			int looks = 2000, found = 0;
			long start = System.nanoTime();
			for (int i = 0; i < looks; i++) {
				double x = middle.x + random.nextInt(-8, 9), z = middle.z + random.nextInt(-8, 9), angle = random.nextDouble() * 6.3;
				double fromX = x + 12 * Math.cos(angle), fromZ = z + 12 * Math.sin(angle);
				var hunter = new Approach.Hunter(fromX, terrain.ground((int) Math.floor(fromX), (int) Math.floor(fromZ)), fromZ,
						new Footway.Gait(1, 3, 1), 4, 0.4, 0.015);
				found += Approach.plan(terrain, hunter, new Approach.Prey(x, terrain.ground((int) Math.floor(x), (int) Math.floor(z)),
						z, 0.8, 0, 1, false, new Escape.Kind(new Footway.Gait(2, 3, 1), 0.6, 16, false, 2.5, false, false), 0.1), null) == null ? 0 : 1;
			}
			System.out.printf("Approach: %.1f us a look (%d of %d found a better side)%n",
					(System.nanoTime() - start) / 1000.0 / looks, found, looks);
		}
		helper.succeed();
	}

	private static void around(GameTestHelper helper, String name, IntBinaryOperator land, EntityType<Grazer> hunter,
			EntityType<Grazer> prey) {
		double angle = helper.getLevel().getRandom().nextDouble() * 2 * Math.PI;
		new Scene(helper, name, land, hunter, prey, new Vec3(13 * Math.cos(angle), 0, 13 * Math.sin(angle)));
	}

	private static void build(GameTestHelper helper, Vec3 middle, IntBinaryOperator land) {
		var level = helper.getLevel();
		for (int x = -HALF; x <= HALF; x++) {
			for (int z = -HALF; z <= HALF; z++) {
				int top = land.applyAsInt(x, z);
				int foot = Math.min(top - SHELL, Math.max(0, land.applyAsInt(Math.min(HALF, x + 1), z) - 1));
				for (int y = foot; y < top + 1; y++) {
					level.setBlock(BlockPos.containing(middle.add(x, y - 1, z)),
							(y == top ? Blocks.GRASS_BLOCK : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	private static Grazer spawn(GameTestHelper helper, Vec3 middle, IntBinaryOperator land, EntityType<Grazer> type,
			Vec3 from) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(12.5, 3, 12.5));
		CombatStats.apply(mob);
		Vec3 at = middle.add(from);
		mob.snapTo(at.x, middle.y + land.applyAsInt((int) Math.floor(from.x + 0.5), (int) Math.floor(from.z + 0.5)) + 1, at.z,
				helper.getLevel().getRandom().nextFloat() * 360, 0);
		return mob;
	}

	private static final class Scene {
		private final GameTestHelper helper;
		private final Grazer hunter;
		private final Grazer prey;
		private final List<String> trace = new ArrayList<>();
		private String last = "";
		private String struck = "never";
		private int ended = -1;
		private int falls;
		private int preyFalls;
		private int searches;
		private boolean hunted;
		private double fell;
		private double preyFell;

		Scene(GameTestHelper helper, String name, IntBinaryOperator land, EntityType<Grazer> hunts, EntityType<Grazer> hunted,
				Vec3 from) {
			this.helper = helper;
			Walls.open(helper);
			Vec3 middle = helper.absoluteVec(new Vec3(12.5, 2, 12.5));
			build(helper, middle, land);
			hunter = spawn(helper, middle, land, hunts, from);
			prey = spawn(helper, middle, land, hunted, Vec3.ZERO);
			prey.automatic("morning");
			hunter.automatic("day");
			hunter.drives(0.95, 0, false);
			helper.onEachTick(this::tick);
			helper.succeedWhen(() -> {
				boolean caught = ended >= 0 && prey.isDeadOrDying();
				boolean ate = caught && hunter.behaviour().equals("eat_kill") && hunter.action() != null;
				helper.assertTrue(ended >= 0 && (!caught || ate || hunter.tickCount > ended + MEAL - SECOND), "hunts on: " + trace);
				System.out.printf("Hunt: %s %s caught=%d ate=%d own=%d ticks=%d paths=%d falls=%d preyfalls=%d struck=%s why=%s%n",
						name, hunter.name(), caught ? 1 : 0, ate ? 1 : 0, prey.getLastHurtByMob() == hunter ? 1 : 0, ended,
						searches, falls, preyFalls, struck, trace);
				helper.assertTrue(hunter.isAlive(), "the hunter died: " + trace);
			});
		}

		private void tick() {
			fell = Math.max(fell, hunter.fallDistance);
			preyFell = Math.max(preyFell, prey.fallDistance);
			if (hunter.onGround()) {
				falls += fell > UNHURT ? 1 : 0;
				fell = 0;
			}
			if (prey.onGround()) {
				preyFalls += preyFell > UNHURT ? 1 : 0;
				preyFell = 0;
			}
			String now = hunter.behaviour() + ": " + hunter.reason();
			if (!last.equals(now)) {
				trace.add(hunter.tickCount + " " + now);
				last = now;
				if (now.contains("close enough to strike") && struck.equals("never")) {
					Vec3 way = hunter.position().subtract(prey.position());
					struck = String.format("%.1f/%.1f/%.1f", way.x, way.y, way.z);
				}
			}
			hunted |= hunter.behaviour().equals("hunt");
			if (ended < 0) {
				searches = PathCount.of(hunter);
				if (!prey.isAlive() || !hunter.isAlive() || hunted && !hunter.behaviour().equals("hunt")
						|| hunter.tickCount > LONGEST - SECOND) {
					ended = hunter.tickCount;
				}
			}
		}
	}
}
