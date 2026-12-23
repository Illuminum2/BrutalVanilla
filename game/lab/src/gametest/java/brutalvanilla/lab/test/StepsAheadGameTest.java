package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The last straight steps to food or a foe look at the ground too: into no lava on the way (#385). */
public final class StepsAheadGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int LAVA = 12;
	/** Near enough for a straight step. */
	private static final Vec3 START = new Vec3(LAVA - 0.4, 2, 12.5);
	/** Right behind the lava. */
	private static final BlockPos BEYOND = new BlockPos(LAVA + 2, 2, 12);

	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void aHyenaLeavesACarcassBeyondLava(GameTestHelper helper) {
		hyena(helper, PAD_SIZE);
		helper.startSequence().thenIdle(1200).thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void aHyenaGoesRoundLavaToACarcass(GameTestHelper helper) {
		Grazer hyena = hyena(helper, 15);
		helper.succeedWhen(() -> helper.assertTrue(hyena.needs().hunger() < 0.1, "not fed: " + state(helper, hyena)));
	}

	@GameTest(structure = PAD, maxTicks = 2600, padding = 32)
	public void aBadgerLeavesABurrowBeyondLava(GameTestHelper helper) {
		badger(helper, PAD_SIZE);
		helper.startSequence().thenIdle(2400).thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 32)
	public void aBadgerGoesRoundLavaToABurrow(GameTestHelper helper) {
		Grazer rabbit = badger(helper, 15);
		helper.succeedWhen(() -> helper.assertTrue(!rabbit.isAlive(), "not dug out: " + state(helper, rabbit)));
	}

	private static Grazer hyena(GameTestHelper helper, int end) {
		ground(helper, end);
		// The lab's mark for a carcass.
		helper.setBlock(BEYOND, Blocks.CARPET.pink());
		Grazer hyena = hungry(helper, Species.SPOTTED_HYENA, "day");
		staysOut(helper, hyena);
		return hyena;
	}

	/** Returns the rabbit asleep in its burrow, which the badger smells. */
	private static Grazer badger(GameTestHelper helper, int end) {
		ground(helper, end);
		// The lab's mark for a burrow.
		helper.setBlock(BEYOND, Blocks.CARPET.brown());
		Grazer rabbit = helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, Vec3.atBottomCenterOf(BEYOND));
		rabbit.getAttribute(Attributes.MAX_HEALTH).setBaseValue(3);
		rabbit.setHealth(3);
		rabbit.automatic("tired");
		rabbit.drives(0, 0.9, false);
		List<Grazer> badger = new ArrayList<>();
		helper.onEachTick(() -> badger.forEach(b -> assertOut(helper, b)));
		helper.runAfterDelay(200, () -> badger.add(hungry(helper, Species.BADGER, "evening")));
		return rabbit;
	}

	private static Grazer hungry(GameTestHelper helper, EntityType<Grazer> type, String setting) {
		Grazer mob = helper.spawnWithNoFreeWill(type, START);
		mob.automatic(setting);
		mob.drives(0.95, 0, false);
		return mob;
	}

	private static void staysOut(GameTestHelper helper, LabAnimal mob) {
		helper.onEachTick(() -> assertOut(helper, mob));
	}

	private static void assertOut(GameTestHelper helper, LabAnimal mob) {
		helper.assertTrue(!mob.isInLava() && mob.isAlive(), "in the lava: " + state(helper, mob));
	}

	/** Grass with a strip of lava two wide across it as far as {@code end}. */
	private static void ground(GameTestHelper helper, int end) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, (x == LAVA || x == LAVA + 1) && z < end ? Blocks.LAVA : Blocks.GRASS_BLOCK);
				for (int y = 2; edge && y < 5; y++) {
					helper.setBlock(x, y, z, Blocks.BARRIER);
				}
			}
		}
	}

	private static String state(GameTestHelper helper, LabAnimal mob) {
		return mob.name() + " " + mob.behaviour() + ", " + mob.reason() + " at " + helper.relativeVec(mob.position()) + " " + mob.needs();
	}
}
