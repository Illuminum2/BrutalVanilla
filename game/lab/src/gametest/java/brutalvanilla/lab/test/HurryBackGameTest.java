package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A saiga left behind by its herd (#327): it sees 48 blocks, walks back from within 20 and trots from further away. The
 * herdmate stands still under manual control, on stone, so nothing but regrouping moves the other.
 */
public final class HurryBackGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** In a corner: the walls round the pad block its sight, and only corner to corner is there room for a hurry. */
	private static final Vec3 LEFT_BEHIND = new Vec3(1.5, 2, 1.5);
	private static final String FOLLOW = "follow_herd";
	private static final double KEEP_WITHIN = 12;

	/** Still in its hurry at 16 blocks, inside the 20 it began beyond. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void aSaigaFarBehindTrotsUntilItIsBack(GameTestHelper helper) {
		Grazer saiga = leftBehind(helper, Species.SAIGA_ANTELOPE);
		Grazer mate = mate(helper, Species.SAIGA_ANTELOPE, 22);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(goes(saiga, "trot"), "does not hurry: " + state(saiga, mate)))
				.thenWaitUntil(() -> helper.assertTrue(saiga.distanceTo(mate) < 16, "gets no nearer: " + state(saiga, mate)))
				.thenExecute(() -> helper.assertTrue(goes(saiga, "trot"), "slowed down: " + state(saiga, mate)))
				.thenWaitUntil(() -> helper.assertFalse(saiga.behaviour().equals(FOLLOW), "still on its way: " + state(saiga, mate)))
				.thenExecute(() -> helper.assertTrue(saiga.distanceTo(mate) <= KEEP_WITHIN + 1, "stopped: " + state(saiga, mate)))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aSaigaNotSoFarBehindWalks(GameTestHelper helper) {
		Grazer saiga = leftBehind(helper, Species.SAIGA_ANTELOPE);
		Grazer mate = mate(helper, Species.SAIGA_ANTELOPE, 13);
		helper.onEachTick(() -> helper.assertFalse(goes(saiga, "trot"), "hurries: " + state(saiga, mate)));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(goes(saiga, "walk"), "does not follow: " + state(saiga, mate)))
				.thenIdle(60)
				.thenSucceed();
	}

	/** As tired as can be it stays up by day, and lies down once it is night. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aTiredSaigaWaitsForTheNight(GameTestHelper helper) {
		Grazer saiga = leftBehind(helper, Species.SAIGA_ANTELOPE);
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

	/** A marmot is of a colony, which stays closer together. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void aMarmotGoesBackToItsColony(GameTestHelper helper) {
		Grazer marmot = leftBehind(helper, Species.ALPINE_MARMOT);
		Grazer mate = mate(helper, Species.ALPINE_MARMOT, 13);
		helper.succeedWhen(() -> helper.assertTrue(marmot.distanceTo(mate) <= 7, "stays apart: " + state(marmot, mate)));
	}

	private static boolean goes(Grazer saiga, String gait) {
		return saiga.behaviour().equals(FOLLOW) && saiga.gait().equals(gait);
	}

	private static String state(Grazer saiga, Grazer mate) {
		return saiga.behaviour() + ", " + saiga.gait() + ", " + saiga.reason() + ", " + saiga.distanceTo(mate) + " off";
	}

	private static Grazer leftBehind(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		Grazer animal = helper.spawnWithNoFreeWill(type, LEFT_BEHIND);
		animal.automatic("morning");
		return animal;
	}

	/** This many blocks off along both sides of the pad: 22 are 31 blocks away, 13 are 18. */
	private static Grazer mate(GameTestHelper helper, EntityType<Grazer> type, double blocks) {
		Grazer mate = helper.spawnWithNoFreeWill(type, LEFT_BEHIND.add(blocks, 0, blocks));
		mate.manual();
		return mate;
	}
}
