package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A saiga left behind by its herd (#327): it sees 48 blocks, walks back from within 40 and trots from further away. The
 * herdmate stands still under manual control, on stone, so nothing but regrouping moves the other.
 */
public final class HurryBackGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int LENGTH = 52;
	private static final int WIDTH = 25;
	private static final Vec3 LEFT_BEHIND = new Vec3(2.5, 2, 12.5);
	private static final String FOLLOW = "follow_herd";
	private static final double KEEP_WITHIN = 12;

	/** Still in its hurry at 30 blocks, well inside the 40 it began beyond. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 64)
	public void aSaigaFarBehindTrotsUntilItIsBack(GameTestHelper helper) {
		Grazer saiga = leftBehind(helper);
		Grazer mate = mate(helper, 45);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(goes(saiga, "trot"), "does not hurry: " + state(saiga, mate)))
				.thenWaitUntil(() -> helper.assertTrue(saiga.distanceTo(mate) < 30, "gets no nearer: " + state(saiga, mate)))
				.thenExecute(() -> helper.assertTrue(goes(saiga, "trot"), "slowed down: " + state(saiga, mate)))
				.thenWaitUntil(() -> helper.assertFalse(saiga.behaviour().equals(FOLLOW), "still on its way: " + state(saiga, mate)))
				.thenExecute(() -> helper.assertTrue(saiga.distanceTo(mate) <= KEEP_WITHIN + 1, "stopped: " + state(saiga, mate)))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 64)
	public void aSaigaNotSoFarBehindWalks(GameTestHelper helper) {
		Grazer saiga = leftBehind(helper);
		Grazer mate = mate(helper, 35);
		helper.onEachTick(() -> helper.assertFalse(goes(saiga, "trot"), "hurries: " + state(saiga, mate)));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(goes(saiga, "walk"), "does not follow: " + state(saiga, mate)))
				.thenIdle(200)
				.thenSucceed();
	}

	/** As tired as can be it stays up by day, and lies down once it is night. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aTiredSaigaWaitsForTheNight(GameTestHelper helper) {
		Grazer saiga = leftBehind(helper);
		saiga.drives(0, 0.95, false);
		boolean[] night = {false};
		helper.onEachTick(() -> helper.assertTrue(night[0] || !saiga.behaviour().equals("sleep"), "sleeps by day"));
		helper.startSequence()
				.thenIdle(300)
				.thenExecute(() -> {
					night[0] = true;
					saiga.automatic("night");
					saiga.drives(0, 0.95, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(saiga.behaviour().equals("sleep"), "stays up: " + saiga.reason()))
				.thenSucceed();
	}

	private static boolean goes(Grazer saiga, String gait) {
		return saiga.behaviour().equals(FOLLOW) && saiga.gait().equals(gait);
	}

	private static String state(Grazer saiga, Grazer mate) {
		return saiga.behaviour() + ", " + saiga.gait() + ", " + saiga.reason() + ", " + saiga.distanceTo(mate) + " off";
	}

	private static Grazer leftBehind(GameTestHelper helper) {
		BlockPos one = helper.absolutePos(new BlockPos(0, 0, 0));
		BlockPos two = helper.absolutePos(new BlockPos(LENGTH, 0, WIDTH));
		for (int x = Math.min(one.getX(), two.getX()) >> 4; x <= Math.max(one.getX(), two.getX()) >> 4; x++) {
			for (int z = Math.min(one.getZ(), two.getZ()) >> 4; z <= Math.max(one.getZ(), two.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		Grazer saiga = helper.spawnWithNoFreeWill(Species.SAIGA_ANTELOPE, LEFT_BEHIND);
		saiga.automatic("morning");
		return saiga;
	}

	private static Grazer mate(GameTestHelper helper, double blocks) {
		Grazer mate = helper.spawnWithNoFreeWill(Species.SAIGA_ANTELOPE, LEFT_BEHIND.add(blocks, 0, 0));
		mate.manual();
		return mate;
	}
}
