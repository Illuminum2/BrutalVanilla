package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** An animal turns to what it is alert to before the clip that holds its body, and again once that has gone round it. */
public final class AlertFacingGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** In the middle, and from there to a corner: 15 blocks, out of the distance they flee from. */
	private static final Vec3 SPOT = new Vec3(12.5, 2, 12.5);
	private static final Vec3 CORNER = new Vec3(11, 0, 11);
	/** Degrees off the threat that still count as facing it, as the kit's own. */
	private static final float FACING = 20;

	@GameTest(structure = PAD, maxTicks = 180, padding = 32)
	public void theSquirrelFacesTheWolf(GameTestHelper helper) {
		faces(helper, Species.RED_SQUIRREL);
	}

	@GameTest(structure = PAD, maxTicks = 180, padding = 32)
	public void theFennecFacesTheWolf(GameTestHelper helper) {
		faces(helper, Species.FENNEC_FOX);
	}

	@GameTest(structure = PAD, maxTicks = 180, padding = 32)
	public void theOcelotFacesTheWolf(GameTestHelper helper) {
		faces(helper, Species.OCELOT);
	}

	private static void faces(GameTestHelper helper, EntityType<? extends LabAnimal> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		LabAnimal animal = helper.spawn(type, SPOT);
		animal.automatic("morning");
		// Away from the wolf, which stands to its south-east.
		animal.setYRot(135);
		animal.setYBodyRot(135);
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, SPOT.add(CORNER));
		helper.startSequence()
				.thenWaitUntil(() -> watches(helper, animal, wolf))
				.thenExecute(() -> {
					Vec3 behind = helper.absoluteVec(SPOT.subtract(CORNER));
					wolf.snapTo(behind.x, behind.y, behind.z);
				})
				.thenExecuteAfter(1, () -> {})
				.thenWaitUntil(() -> watches(helper, animal, wolf))
				.thenSucceed();
	}

	private static void watches(GameTestHelper helper, LabAnimal animal, Mob wolf) {
		Vec3 to = wolf.position().subtract(animal.position());
		float want = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
		float turned = Math.abs(Mth.wrapDegrees(want - animal.yBodyRot));
		helper.assertTrue(animal.action() != null && animal.action().name().equals("alert") && turned <= FACING,
				"in " + (animal.action() == null ? "no action" : animal.action().name()) + ", " + turned + " degrees off: " + animal.behaviour() + ", " + animal.reason());
	}
}
