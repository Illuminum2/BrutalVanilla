package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A wide animal on a path goes where all of its body has room, as round the corner of a trench without falling in (#385). */
public final class WideCornerGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int GRASS_Y = 6;

	@GameTest(structure = PAD, maxTicks = 400, padding = 16)
	public void aRhinoTurnsBeyondTheCorner(GameTestHelper helper) {
		walksRound(helper, Species.WHITE_RHINOCEROS);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 16)
	public void aCrocodileTurnsBeyondTheCorner(GameTestHelper helper) {
		walksRound(helper, Species.CROCODILE);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 16)
	public void aWalrusTurnsBeyondTheCorner(GameTestHelper helper) {
		walksRound(helper, Species.WALRUS);
	}

	/** Slowly from one side of the trench to right behind it: the way leads a body one block wide diagonally over its corner. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 16)
	public void aSlowCrocodileGoesRoundTheCorner(GameTestHelper helper) {
		crawlsRound(helper, false);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 16)
	public void aSlowCrocodileGoesRoundTheOtherCorner(GameTestHelper helper) {
		crawlsRound(helper, true);
	}

	/** The straight way leads over a row of leaves, which it cannot jump on from under the branches before it. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 16)
	public void aDeerGoesRoundABushUnderALowBranch(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean across = z >= 9 && z <= 16;
				helper.setBlock(x, GRASS_Y, z, Blocks.GRASS_BLOCK);
				if (across && x == 13) {
					helper.setBlock(x, GRASS_Y + 1, z, Blocks.MOSS_BLOCK);
				} else if (across && x >= 10 && x < 13) {
					helper.setBlock(x, GRASS_Y + 3, z, Blocks.MOSS_BLOCK);
				}
			}
		}
		Grazer deer = helper.spawnWithNoFreeWill(Species.RED_DEER, new Vec3(6.5, GRASS_Y + 1, 12.5));
		deer.manual();
		Vec3 to = helper.absoluteVec(new Vec3(18.5, GRASS_Y + 1, 12.5));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.assertTrue(
						deer.getNavigation().moveTo(to.x, to.y, to.z, deer.speedModifier(3)), "no way"))
				.thenWaitUntil(() -> helper.assertTrue(deer.distanceToSqr(to) < 4,
						"not there: " + helper.relativeVec(deer.position())))
				.thenSucceed();
	}

	private static void crawlsRound(GameTestHelper helper, boolean mirrored) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean trench = x >= 11 && x <= 12 && (mirrored ? z > 9 : z < 15);
				for (int y = 0; y <= GRASS_Y; y++) {
					helper.setBlock(x, y, z, trench && y > 0 ? Blocks.AIR : y == GRASS_Y ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer crocodile = helper.spawnWithNoFreeWill(Species.CROCODILE, new Vec3(10.5, GRASS_Y + 1, 12.5));
		crocodile.manual();
		Vec3 to = helper.absoluteVec(new Vec3(13.5, GRASS_Y + 1, 12.5));
		helper.onEachTick(() -> helper.assertTrue(helper.relativeVec(crocodile.position()).y > GRASS_Y,
				"fell in at " + helper.relativeVec(crocodile.position())));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.assertTrue(
						crocodile.getNavigation().moveTo(to.x, to.y, to.z, crocodile.speedModifier(0.5F)), "no way"))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.distanceToSqr(to) < 3 && helper.relativeVec(crocodile.position()).x > 13,
						"not there: " + helper.relativeVec(crocodile.position())))
				.thenSucceed();
	}

	private static void walksRound(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean trench = x >= 11 && x <= 12 && z < 15;
				for (int y = 0; y <= GRASS_Y; y++) {
					helper.setBlock(x, y, z, trench && y > 0 ? Blocks.AIR : y == GRASS_Y ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer animal = helper.spawnWithNoFreeWill(type, new Vec3(6.5, GRASS_Y + 1, 11.5));
		animal.manual();
		Vec3 to = helper.absoluteVec(new Vec3(18.5, GRASS_Y + 1, 11.5));
		helper.onEachTick(() -> helper.assertTrue(helper.relativeVec(animal.position()).y > GRASS_Y,
				"fell in at " + helper.relativeVec(animal.position())));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.assertTrue(
						animal.getNavigation().moveTo(to.x, to.y, to.z, animal.speedModifier(3)), "no way"))
				.thenWaitUntil(() -> helper.assertTrue(animal.distanceToSqr(to) < 6,
						"not there: " + helper.relativeVec(animal.position())))
				.thenSucceed();
	}
}
