package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.Wings;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.ParrotPlan;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.phys.Vec3;

/** Birds of all sizes fly to and fro through a wood of the game's own trees, and over a cliff of one-block steps. */
public final class WoodFlightGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FLOOR_Y = 1, SECOND = 20, AROUND = 40;
	private static final int FLIES = 40 * SECOND;
	private static final long NOON = 6000;
	/** Blocks of grass round the wood: the ground beyond lies far below. */
	private static final int GRASS = 24;
	/** Blocks of way it takes at most from a crown to the ground. */
	private static final double DOWN = 55;
	/** Ticks it may touch something at a stretch: a brush past a leaf, and not a bird that pushes against a trunk. */
	private static final int BRUSH = 2 * SECOND;

	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void aParrotFliesThroughAWood(GameTestHelper helper) {
		wood(helper);
		toAndFro(helper, Species.PARROT, 2.5, 5);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void aBatFliesThroughAWood(GameTestHelper helper) {
		wood(helper);
		toAndFro(helper, Species.COMMON_PIPISTRELLE, 2.5, 5);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void aCapercaillieFliesThroughAWood(GameTestHelper helper) {
		wood(helper);
		toAndFro(helper, Species.WESTERN_CAPERCAILLIE, 2.5, 3);
	}

	/** Its goals lie beside the wood on the ground's height: too wide for the gaps, it goes over or round. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void anEagleGetsPastAWood(GameTestHelper helper) {
		wood(helper);
		toAndFro(helper, Species.GOLDEN_EAGLE, 4, 2);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void aParrotFliesOverSteps(GameTestHelper helper) {
		steps(helper);
		toAndFro(helper, Species.PARROT, 2, 4);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void aHeronFliesOverSteps(GameTestHelper helper) {
		steps(helper);
		toAndFro(helper, Species.HERON, 2, 2);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void anEagleFliesOverSteps(GameTestHelper helper) {
		steps(helper);
		toAndFro(helper, Species.GOLDEN_EAGLE, 2, 2);
	}

	/** Hungry on a crown, it comes down between the trees, and not by a tour of the wood. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aHungryParrotComesDownAmongTrees(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(-GRASS, FLOOR_Y, -GRASS, PAD_SIZE + GRASS, FLOOR_Y, PAD_SIZE + GRASS)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK);
		}
		wood(helper);
		tickAround(helper);
		RandomSource random = helper.getLevel().getRandom();
		List<BlockPos> crowns = BlockPos.betweenClosedStream(6, 0, 6, PAD_SIZE - 6, 0, PAD_SIZE - 6)
				.map(pos -> top(helper, pos.getX(), pos.getZ())).filter(pos -> pos.getY() > FLOOR_Y + 5).toList();
		Vec3 crown = Vec3.atBottomCenterOf(crowns.get(random.nextInt(crowns.size())));
		Grazer parrot = helper.spawnWithNoFreeWill(Species.PARROT, crown);
		parrot.manual();
		parrot.getRandom().setSeed(random.nextLong());
		parrot.setYRot(random.nextInt(360));
		GroundRoutine routine = new GroundRoutine(ParrotPlan.PLAN, parrot, Marks.SITE, random.nextLong());
		double[] flew = {0};
		int[] aloft = {0}, flights = {0};
		helper.onEachTick(() -> {
			routine.drives(0.9, 0, false);
			routine.tick(NOON);
			flights[0] += parrot.isNoGravity() && aloft[0] == 0 ? 1 : 0;
			aloft[0] = parrot.isNoGravity() ? aloft[0] + 1 : 0;
			flew[0] += parrot.isNoGravity() ? parrot.getDeltaMovement().length() : 0;
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(parrot.onGround() && !parrot.isNoGravity() && helper.relativeVec(parrot.position()).y < FLOOR_Y + 2.1,
					"not down at " + helper.relativeVec(parrot.position()) + " from " + crown + ", flew " + flew[0] + " blocks: "
							+ routine.reason());
			helper.assertTrue(flew[0] <= DOWN, "flew " + flew[0] + " blocks to come down from " + crown);
			System.out.printf(Locale.ROOT, "DOWN from %s to %s, %.0f blocks of way in %d flights%n", crown,
					helper.relativeVec(parrot.position()), flew[0], flights[0]);
		});
	}

	/** The free block over whatever stands highest in a column. */
	private static BlockPos top(GameTestHelper helper, int x, int z) {
		BlockPos at = new BlockPos(x, FLOOR_Y + 30, z);
		while (at.getY() > FLOOR_Y && helper.getBlockState(at.below()).isAir()) {
			at = at.below();
		}
		return at;
	}

	/**
	 * Flies between two goals on either side of the pad, a little above what lies there.
	 *
	 * @param above blocks its goals lie over the ground
	 * @param least goals it reaches at least
	 */
	private static <T extends LabAnimal> void toAndFro(GameTestHelper helper, EntityType<T> species, double above, int least) {
		tickAround(helper);
		List<Vec3> goals = List.of(over(helper, -4, above), over(helper, PAD_SIZE + 4, above));
		T bird = helper.spawnWithNoFreeWill(species, new Vec3(-4, FLOOR_Y + above, PAD_SIZE / 2.0));
		bird.manual();
		bird.setNoGravity(true);
		bird.setDeltaMovement(goals.get(1).subtract(goals.get(0)).normalize().scale(bird.wings().cruise() / SECOND));
		bird.setYRot((float) Math.toDegrees(Math.atan2(-bird.getDeltaMovement().x, bird.getDeltaMovement().z)));
		int[] reached = {0}, touches = {0}, touching = {0}, longest = {0};
		long[] nanos = {0};
		helper.onEachTick(() -> {
			Vec3 goal = goals.get((reached[0] + 1) % 2);
			if (bird.position().distanceTo(goal) < 2.5) {
				reached[0]++;
			}
			long from = System.nanoTime();
			bird.wings().toward(goal, bird.wings().cruise(), Wings.CALM);
			nanos[0] += System.nanoTime() - from;
			boolean touch = bird.horizontalCollision || bird.verticalCollision;
			touches[0] += touch && touching[0] == 0 ? 1 : 0;
			touching[0] = touch ? touching[0] + 1 : 0;
			longest[0] = Math.max(longest[0], touching[0]);
		});
		helper.runAfterDelay(FLIES, () -> {
			String flight = reached[0] + " goals, touched something " + touches[0] + " times, " + longest[0]
					+ " ticks at most, last at " + helper.relativeVec(bird.position());
			System.out.println("Wood flight, " + species.toShortString() + ": " + flight + ", "
					+ nanos[0] / FLIES + " ns a tick");
			helper.assertTrue(reached[0] >= least && touches[0] <= 3 && longest[0] <= BRUSH, flight);
			helper.succeed();
		});
	}

	/** A place on the pad's middle line, so far over the ground there. */
	private static Vec3 over(GameTestHelper helper, double x, double above) {
		int ground = 0;
		BlockPos at = BlockPos.containing(Math.clamp(x, 0, PAD_SIZE - 1), FLOOR_Y, PAD_SIZE / 2.0);
		while (!helper.getBlockState(at.above(ground)).isAir()) {
			ground++;
		}
		return helper.absoluteVec(new Vec3(x, FLOOR_Y + ground + above, PAD_SIZE / 2.0));
	}

	/** Oaks, birches and spruces, 6 blocks apart and each a little off its place. */
	private static void wood(GameTestHelper helper) {
		Walls.open(helper);
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(7);
		List<TreeGrower> kinds = List.of(TreeGrower.OAK, TreeGrower.BIRCH, TreeGrower.SPRUCE);
		for (int x = 3; x < PAD_SIZE; x += 6) {
			for (int z = 3; z < PAD_SIZE; z += 6) {
				BlockPos at = new BlockPos(x + random.nextInt(3) - 1, FLOOR_Y + 1, z + random.nextInt(3) - 1);
				helper.setBlock(at.below(), Blocks.DIRT);
				helper.setBlock(at, Blocks.OAK_SAPLING);
				BlockPos root = helper.absolutePos(at);
				boolean grew = kinds.get(random.nextInt(kinds.size())).growTree(level, level.getChunkSource().getGenerator(), root,
						level.getBlockState(root), random);
				helper.assertTrue(grew, "no tree at " + at);
			}
		}
	}

	/** A step up at each block from the middle of the pad on, 10 in all. */
	private static void steps(GameTestHelper helper) {
		Walls.open(helper);
		for (int x = 8; x < PAD_SIZE; x++) {
			for (BlockPos pos : BlockPos.betweenClosed(x, FLOOR_Y + 1, 0, x, FLOOR_Y + Math.min(x - 7, 10), PAD_SIZE - 1)) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
	}

	private static void tickAround(GameTestHelper helper) {
		BlockPos one = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
		BlockPos other = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
		for (int x = Math.min(one.getX(), other.getX()) >> 4; x <= Math.max(one.getX(), other.getX()) >> 4; x++) {
			for (int z = Math.min(one.getZ(), other.getZ()) >> 4; z <= Math.max(one.getZ(), other.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
	}
}
