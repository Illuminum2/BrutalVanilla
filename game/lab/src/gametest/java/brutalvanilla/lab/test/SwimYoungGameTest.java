package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A swimmer's young that falls behind a parent in flight is back beside it 20 seconds after. */
public final class SwimYoungGameTest {
	private static final String ARENA = "brutalvanilla-lab-test:hunt_arena";
	private static final int SECOND = 20, LENGTH = 300, WIDTH = 24, DEPTH = 6, BOTTOM = 2;

	@GameTest(structure = ARENA, maxTicks = 120 * SECOND, padding = 24)
	public void anOrcaCalfKeepsAFleeingMother(GameTestHelper helper) {
		keepsAFleeingParent(helper, Species.ORCA);
	}

	@GameTest(structure = ARENA, maxTicks = 120 * SECOND, padding = 24)
	public void anOtterCubKeepsAFleeingMother(GameTestHelper helper) {
		keepsAFleeingParent(helper, Species.EURASIAN_OTTER);
	}

	private static void keepsAFleeingParent(GameTestHelper helper, EntityType<Grazer> type) {
		channel(helper);
		double middle = WIDTH / 2.0;
		Grazer parent = helper.spawnWithNoFreeWill(type, new Vec3(12.5, BOTTOM + DEPTH - 2, middle));
		Grazer young = helper.spawnWithNoFreeWill(type, new Vec3(9.5, BOTTOM + DEPTH - 2, middle));
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, new Vec3(3.5, BOTTOM + DEPTH - 2, middle));
		wolf.setNoAi(true);
		parent.setForm("female");
		parent.automatic("morning");
		young.setForm(AnimatedMob.YOUNG);
		young.automatic("morning");
		young.setBornTo(parent);
		double[] far = {0, 0};
		boolean[] fled = {false};
		helper.onEachTick(() -> {
			parent.drives(0, 0, false);
			young.drives(0, 0, false);
			fled[0] |= parent.behaviour().equals("flee");
			far[0] = Math.max(far[0], young.distanceTo(parent));
			far[1] = Math.max(far[1], helper.relativeVec(parent.position()).x);
		});
		helper.startSequence()
				.thenIdle(2 * SECOND)
				.thenExecute(() -> parent.hurtServer(helper.getLevel(), parent.damageSources().mobAttack(wolf), 1))
				.thenWaitUntil(() -> helper.assertTrue(fled[0], "never fled: " + parent.behaviour() + ", " + parent.reason()))
				.thenIdle(3 * SECOND)
				.thenWaitUntil(() -> helper.assertFalse(parent.behaviour().equals("flee"), "flees on"))
				.thenIdle(20 * SECOND)
				.thenExecute(() -> helper.assertTrue(far[1] > 30 && young.distanceTo(parent) <= 12, "parent got to " + far[1]
						+ ", the young is " + young.distanceTo(parent) + " off, " + far[0] + " at most: " + young.behaviour() + ", "
						+ young.reason()))
				.thenSucceed();
	}

	/** Deep water the length of the arena between barriers. */
	private static void channel(GameTestHelper helper) {
		for (int x = 0; x <= LENGTH; x++) {
			for (int z = 0; z <= WIDTH; z++) {
				boolean wall = x == 0 || x == LENGTH || z == 0 || z == WIDTH;
				for (int y = BOTTOM - 1; y <= BOTTOM + DEPTH; y++) {
					Block block = wall ? Blocks.BARRIER : y < BOTTOM ? Blocks.STONE : y < BOTTOM + DEPTH ? Blocks.WATER : Blocks.AIR;
					helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)), block.defaultBlockState(),
							Block.UPDATE_CLIENTS);
				}
			}
		}
	}
}
