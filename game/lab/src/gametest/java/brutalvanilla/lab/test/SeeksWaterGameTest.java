package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Swimmers farther from any water than they look for it: they walk on until they are back in some, unless they rest. */
public final class SeeksWaterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, PAD_SIZE = 25, GROUND = 2;
	/** The pool lies in one corner of the walled pad. */
	private static final int POOL_FROM = 1, POOL_TO = 5;
	private static final Vec3 POOL = new Vec3(3.5, GROUND - 0.5, 3.5);
	private static final Vec3 FAR = new Vec3(21.5, GROUND + 1, 21.5);

	@GameTest(structure = PAD, maxTicks = 180 * SECOND, padding = 32)
	public void aWalrusFindsWaterItNeverSaw(GameTestHelper helper) {
		finds(helper, Species.WALRUS, FAR);
	}

	@GameTest(structure = PAD, maxTicks = 180 * SECOND, padding = 32)
	public void aWalrusFindsWaterFromTheSide(GameTestHelper helper) {
		finds(helper, Species.WALRUS, new Vec3(3.5, GROUND + 1, 22.5));
	}

	@GameTest(structure = PAD, maxTicks = 180 * SECOND, padding = 32)
	public void anOtterFindsWaterItNeverSaw(GameTestHelper helper) {
		finds(helper, Species.EURASIAN_OTTER, FAR);
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void aWalrusGoesBackToTheWaterItLeft(GameTestHelper helper) {
		ground(helper);
		Grazer mob = helper.spawnWithNoFreeWill(Species.WALRUS, POOL);
		mob.automatic("day");
		helper.startSequence().thenIdle(3 * SECOND).thenExecute(() -> {
			Vec3 far = helper.absoluteVec(FAR);
			mob.stopMove();
			mob.snapTo(far.x, far.y, far.z);
			returns(helper, mob);
		});
	}

	/** Tied up it does not look for water: each tick has the one path search of the lead that holds it there. */
	@GameTest(structure = PAD, maxTicks = 100 * SECOND, padding = 32)
	public void aTiedWalrusStaysAtItsPost(GameTestHelper helper) {
		stays(helper, Species.WALRUS);
	}

	@GameTest(structure = PAD, maxTicks = 100 * SECOND, padding = 32)
	public void aTiedOtterStaysAtItsPost(GameTestHelper helper) {
		stays(helper, Species.EURASIAN_OTTER);
	}

	private static void stays(GameTestHelper helper, EntityType<Grazer> species) {
		ground(helper);
		BlockPos post = new BlockPos(20, GROUND + 1, 20);
		helper.setBlock(post, Blocks.OAK_FENCE);
		Grazer mob = helper.spawnWithNoFreeWill(species, new Vec3(18.5, GROUND + 1, 18.5));
		mob.automatic("day");
		mob.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(helper.getLevel(), helper.absolutePos(post)), true);
		int[] before = {PathCount.of(mob)}, own = {0};
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			helper.assertTrue(mob.isLeashed(), "its lead broke: " + trace);
			own[0] += Math.max(0, PathCount.of(mob) - before[0] - 1);
			before[0] = PathCount.of(mob);
			if (mob.tickCount % (2 * SECOND) == 0) {
				trace.add(helper.relativeVec(mob.position()) + " " + mob.behaviour() + ", " + mob.reason());
			}
		});
		helper.runAfterDelay(90 * SECOND, () -> {
			helper.assertTrue(own[0] < 10, own[0] + " path searches of its own: " + trace);
			helper.succeed();
		});
	}

	/** Its search for water is not to go too far: ashore to sleep it stays, though it could not say where water is. */
	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 32)
	public void aTiredWalrusStaysAshore(GameTestHelper helper) {
		ground(helper);
		Grazer mob = helper.spawnWithNoFreeWill(Species.WALRUS, FAR);
		mob.automatic("tired");
		helper.runAfterDelay(30 * SECOND, () -> {
			helper.assertTrue(helper.relativeVec(mob.position()).distanceTo(FAR) < 3, "went off to "
					+ helper.relativeVec(mob.position()) + ": " + mob.behaviour() + ", " + mob.reason());
			helper.succeed();
		});
	}

	private static void finds(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		ground(helper);
		Grazer mob = helper.spawnWithNoFreeWill(species, at);
		mob.automatic("day");
		returns(helper, mob);
	}

	private static void returns(GameTestHelper helper, Grazer mob) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (mob.tickCount % (2 * SECOND) == 0) {
				trace.add(helper.relativeVec(mob.position()) + " " + mob.behaviour() + ", " + mob.reason());
			}
		});
		helper.succeedWhen(() -> {
			Vec3 at = helper.relativeVec(mob.position());
			helper.assertTrue(mob.isInWater() && at.x < POOL_TO + 1 && at.z < POOL_TO + 1, "not in the pool: " + trace);
		});
	}

	private static void ground(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, PAD_SIZE - 1, GROUND + 3, PAD_SIZE - 1)) {
			int x = pos.getX(), y = pos.getY(), z = pos.getZ();
			boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
			boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO && y > 0;
			Block block = edge ? Blocks.STONE : y > GROUND ? Blocks.AIR : pool ? Blocks.WATER : Blocks.STONE;
			helper.setBlock(pos, block);
		}
	}
}
