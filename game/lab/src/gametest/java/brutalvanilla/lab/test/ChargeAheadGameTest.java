package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A charge looks at the ground before it: over no edge and into no lava at a wolf beyond (#385). */
public final class ChargeAheadGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int GRASS_Y = 6;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aLionStaysOnItsSideOfATrench(GameTestHelper helper) {
		staysOnItsSide(helper, Species.LION, Blocks.AIR);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aLionStaysOnItsSideOfLava(GameTestHelper helper) {
		staysOnItsSide(helper, Species.LION, Blocks.LAVA);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aCrocodileStaysOnItsSideOfLava(GameTestHelper helper) {
		staysOnItsSide(helper, Species.CROCODILE, Blocks.LAVA);
	}

	/** Where the lava ends short of the pad's edge, the moose charges round it and strikes. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aMooseChargesRoundLava(GameTestHelper helper) {
		Grazer moose = spawn(helper, Species.MOOSE, Blocks.LAVA, 17);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(moose.action() != null && moose.action().name().equals("attack")
						&& helper.relativeVec(moose.position()).x > 10.5, "does not strike: " + state(helper, moose)))
				.thenSucceed();
	}

	/** Through its first charge and on into the next warning. */
	private static void staysOnItsSide(GameTestHelper helper, EntityType<Grazer> type, Block between) {
		Grazer animal = spawn(helper, type, between, PAD_SIZE - 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(animal.behaviour().equals("defend"), "no charge: " + state(helper, animal)))
				.thenWaitUntil(() -> helper.assertTrue(animal.behaviour().equals("warn"), "no new warning: " + state(helper, animal)))
				.thenIdle(100)
				.thenSucceed();
	}

	/** An animal and a wolf that stays, with a strip of this between them as far as {@code end}. */
	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Block between, int end) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				boolean strip = x >= 11 && x <= 13 && z < end;
				for (int y = 0; y <= GRASS_Y + 4; y++) {
					helper.setBlock(x, y, z, edge ? Blocks.BARRIER : y > GRASS_Y ? Blocks.AIR
							: strip && y > 0 && (between == Blocks.AIR || y == GRASS_Y) ? between
							: y == GRASS_Y ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer animal = helper.spawn(type, new Vec3(8.5, GRASS_Y + 1, 12.5));
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(14.5, GRASS_Y + 1, 12.5));
		wolf.setPermanentlyInvulnerable(true);
		Vec3 stays = wolf.position();
		animal.automatic("day");
		helper.onEachTick(() -> {
			wolf.snapTo(stays.x, stays.y, stays.z);
			helper.assertTrue(!animal.isInLava() && helper.relativeVec(animal.position()).y > GRASS_Y,
					"off its ground: " + state(helper, animal));
		});
		return animal;
	}

	private static String state(GameTestHelper helper, Grazer animal) {
		return animal.behaviour() + ", " + animal.reason() + " at " + helper.relativeVec(animal.position());
	}
}
