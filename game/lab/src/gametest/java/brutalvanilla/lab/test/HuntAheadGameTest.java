package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A hunter near its prey, but with lava between, goes round to it and neither steps nor leaps into the lava (#385). */
public final class HuntAheadGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int GRASS_Y = 2;
	private static final int LAVA_X = 13;
	private static final int LAVA_END = 14;

	/** From the end of the lava the zebra is already within its pounce. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 32)
	public void aLionPouncesFromBeyondTheLava(GameTestHelper helper) {
		killsBeyondLava(helper, Species.LION, Species.PLAINS_ZEBRA, 2, "day");
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void aHyenaRunsRoundLavaToItsPrey(GameTestHelper helper) {
		killsBeyondLava(helper, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, 1, "evening");
	}

	/** It kills, and eats for a while: a kill beside the lava draws it in no more than the prey did. */
	private static void killsBeyondLava(GameTestHelper helper, EntityType<Grazer> hunter, EntityType<Grazer> game, int width,
			String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				boolean lava = x >= LAVA_X && x < LAVA_X + width && z < LAVA_END;
				for (int y = 0; y <= GRASS_Y + 4; y++) {
					helper.setBlock(x, y, z, edge ? Blocks.BARRIER : y > GRASS_Y ? Blocks.AIR : y < GRASS_Y ? Blocks.STONE
							: lava ? Blocks.LAVA : Blocks.GRASS_BLOCK);
				}
			}
		}
		Grazer mob = helper.spawn(hunter, new Vec3(8.5, GRASS_Y + 1, 12.5));
		Grazer prey = helper.spawnWithNoFreeWill(game, new Vec3(LAVA_X + width + 0.5, GRASS_Y + 1, 12.5));
		prey.manual();
		Vec3 stays = prey.position();
		mob.automatic(setting);
		helper.onEachTick(() -> {
			if (prey.isAlive()) {
				prey.snapTo(stays.x, stays.y, stays.z);
			}
			helper.assertTrue(!mob.isInLava(), "in the lava: " + state(helper, mob));
		});
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> mob.drives(0.9, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(!prey.isAlive(), "no kill: " + state(helper, mob)))
				.thenIdle(150)
				.thenSucceed();
	}

	private static String state(GameTestHelper helper, Grazer mob) {
		return mob.behaviour() + ", " + mob.reason() + " at " + helper.relativeVec(mob.position());
	}
}
