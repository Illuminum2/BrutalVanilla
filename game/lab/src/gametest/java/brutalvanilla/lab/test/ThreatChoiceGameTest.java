package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Plans with a flee beside a warn or defend, with two flees, and a charge that is bluffed (#385). */
public final class ThreatChoiceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 EDGE = new Vec3(12.5, 2.0, 19.5);

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void aRhinoWarnsAWolf(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WHITE_RHINOCEROS);
		wolf(helper, 8, 1);
		helper.succeedWhen(() -> becomes(helper, rhino, "warn"));
	}

	/** At five times its size the wolf outweighs the rhino's 2000 kg. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void aRhinoRunsFromSomethingHeavier(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WHITE_RHINOCEROS);
		wolf(helper, 8, 5);
		helper.succeedWhen(() -> becomes(helper, rhino, "flee"));
	}

	/** Half its charges stop short: at a wolf that stays, it both bluffs and strikes. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aRhinoBluffsSomeCharges(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Species.WHITE_RHINOCEROS);
		Mob wolf = wolf(helper, 9, 1);
		Vec3 at = wolf.position();
		boolean[] seen = {false, false};
		helper.onEachTick(() -> {
			wolf.snapTo(at.x, at.y, at.z);
			seen[0] |= rhino.reason().startsWith("bluffed");
			seen[1] |= rhino.action() != null && rhino.action().name().equals("attack");
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(seen[0], "never bluffed: " + rhino.reason());
			helper.assertTrue(seen[1], "never struck: " + rhino.reason());
		});
	}

	/** Warned off by nothing, the ostrich waits, then kicks the wolf that stays. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void anOstrichWarnsThenKicksAWolfThatStays(GameTestHelper helper) {
		Grazer ostrich = spawn(helper, Species.COMMON_OSTRICH);
		wolf(helper, 5, 1);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, ostrich, "warn"))
				.thenWaitUntil(() -> {
					helper.assertFalse(ostrich.behaviour().equals("flee"), "fled: " + ostrich.reason());
					becomes(helper, ostrich, "kick");
				})
				.thenSucceed();
	}

	/** Bitten from beside it, the horse rears and kicks once, then runs. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aHorseBitesBackThenRuns(GameTestHelper helper) {
		Grazer horse = spawn(helper, Species.HORSE);
		Mob wolf = wolf(helper, 1.5, 1);
		horse.hurtServer(helper.getLevel(), horse.damageSources().mobAttack(wolf), 1.0F);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, horse, "buck"))
				.thenWaitUntil(() -> helper.assertTrue(horse.action() != null && horse.action().name().equals("rear"),
						"did not rear: " + horse.reason()))
				.thenWaitUntil(() -> becomes(helper, horse, "flee"))
				.thenSucceed();
	}

	/** It trots off from a wolf 10 blocks away, and gallops once the wolf is at its heels. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void cattleTrotOffAndGallopWhenPressed(GameTestHelper helper) {
		Grazer cattle = spawn(helper, Species.CATTLE);
		Mob wolf = wolf(helper, 10, 1);
		helper.startSequence()
				.thenWaitUntil(() -> {
					becomes(helper, cattle, "flee");
					helper.assertTrue(cattle.gait().equals("trot"), "gait " + cattle.gait());
				})
				.thenExecute(() -> wolf.snapTo(cattle.getX(), cattle.getY(), cattle.getZ() - 3))
				.thenWaitUntil(() -> {
					becomes(helper, cattle, "panic");
					helper.assertTrue(cattle.gait().equals("run"), "gait " + cattle.gait());
				})
				.thenSucceed();
	}

	private static void becomes(GameTestHelper helper, Grazer mob, String behaviour) {
		helper.assertTrue(mob.behaviour().equals(behaviour),
				"not " + behaviour + ": " + mob.behaviour() + ", " + mob.reason());
	}

	/** Rested and fed on stone, so it does nothing by itself. */
	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(type, EDGE);
		mob.automatic("morning");
		return mob;
	}

	/** Stands still, cannot be hurt, and is {@code scale} times its size. */
	private static Mob wolf(GameTestHelper helper, double blocks, double scale) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, EDGE.add(0, 0, -blocks));
		wolf.setPermanentlyInvulnerable(true);
		wolf.getAttribute(Attributes.SCALE).setBaseValue(scale);
		return wolf;
	}
}
