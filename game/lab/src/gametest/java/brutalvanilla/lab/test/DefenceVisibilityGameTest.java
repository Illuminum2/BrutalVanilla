package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Same provocation and cover, opposite hidden sidesteps. A wound does not reveal the attacker's next move. */
public final class DefenceVisibilityGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 130, padding = 32)
	public void elephantLeft(GameTestHelper helper) {
		covered(helper, Species.AFRICAN_BUSH_ELEPHANT, -3);
	}

	@GameTest(structure = PAD, maxTicks = 130, padding = 32)
	public void elephantRight(GameTestHelper helper) {
		covered(helper, Species.AFRICAN_BUSH_ELEPHANT, 3);
	}

	@GameTest(structure = PAD, maxTicks = 130, padding = 32)
	public void woollyLeft(GameTestHelper helper) {
		covered(helper, Species.WOOLLY_RHINOCEROS, -3);
	}

	@GameTest(structure = PAD, maxTicks = 130, padding = 32)
	public void woollyRight(GameTestHelper helper) {
		covered(helper, Species.WOOLLY_RHINOCEROS, 3);
	}

	private static void covered(GameTestHelper helper, EntityType<Grazer> type, int side) {
		for (int x = 0; x <= 24; x++) {
			for (int z = 0; z <= 24; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		var actor = helper.spawnWithNoFreeWill(type, new Vec3(8.5, 2, 12.5));
		actor.setYRot(-90);
		actor.setYHeadRot(-90);
		actor.setYBodyRot(-90);
		actor.automatic("morning", 5826179);
		actor.drives(0.1, 0.1, false);
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 start = helper.absoluteVec(new Vec3(17.5, 2, 12.5));
		player.snapTo(start);
		helper.assertTrue(helper.getLevel().addFreshEntity(player), "attacker absent");
		float health = player.getHealth();
		boolean trial = "trial".equalsIgnoreCase(System.getProperty("brutalvanilla.defence", System.getenv("BV_DEFENCE")));
		helper.onEachTick(() -> {
			long after = helper.getTick() - 9;
			player.setPos(after >= 10 ? start.add(0, 0, side) : start);
			player.setDeltaMovement(Vec3.ZERO);
			if (after == 0) {
				helper.assertTrue(actor.hurtServer(helper.getLevel(), actor.damageSources().playerAttack(player), 1),
						"the attack did not land");
			}
			if (after == 8) {
				for (int z = 0; z <= 24; z++) {
					for (int y = 2; y <= 8; y++) {
						helper.setBlock(14, y, z, Blocks.STONE);
					}
				}
			}
			if (after > 8) {
				helper.assertTrue(player.getHealth() == health, "damage through cover");
				if (trial) {
					helper.assertFalse(actor.earTargetId() == player.getId(), "still tracking a hidden player");
					helper.assertFalse(actor.behaviour().equals("defend") && (actor.isMoving() || !actor.getNavigation().isDone()),
							"charging the hidden attacker at +" + after + ": " + actor.reason());
					helper.assertFalse(actor.horizontalCollision, "hit the new wall at +" + after);
				}
			}
			if (after == 100) {
				helper.succeed();
			}
		});
	}
}
