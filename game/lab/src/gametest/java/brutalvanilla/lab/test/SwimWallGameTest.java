package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A swimmer beside other water it cannot get to does not push at the wall between them. */
public final class SwimWallGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, PAD_SIZE = 25, TOP = 5;
	/** The wall's first and last column. */
	private static final int WALL = 11, WALL_TO = 13;
	/** Seconds it may push at one spot, and for which it is watched. */
	private static final int PUSHES = 5, WATCHED = 90;

	@GameTest(structure = PAD, maxTicks = (WATCHED + 5) * SECOND, padding = 32)
	public void theSharkLeavesTheWall(GameTestHelper helper) {
		pools(helper);
		leavesTheWall(helper, animal(helper, Species.GREAT_WHITE_SHARK, new Vec3(6, 2, 8)));
	}

	@GameTest(structure = PAD, maxTicks = (WATCHED + 5) * SECOND, padding = 32)
	public void theOrcaLeavesTheWall(GameTestHelper helper) {
		pools(helper);
		leavesTheWall(helper, animal(helper, Species.ORCA, new Vec3(6, 2, 16)));
	}

	@GameTest(structure = PAD, maxTicks = (WATCHED + 5) * SECOND, padding = 32)
	public void thePikeLeavesTheWall(GameTestHelper helper) {
		pools(helper);
		leavesTheWall(helper, animal(helper, Species.NORTHERN_PIKE, new Vec3(8, 3, 12)));
	}

	@GameTest(structure = PAD, maxTicks = (WATCHED + 5) * SECOND, padding = 32)
	public void theCrocodileLeavesTheWall(GameTestHelper helper) {
		pools(helper);
		leavesTheWall(helper, animal(helper, Species.CROCODILE, new Vec3(6, 4, 5)));
	}

	/** Its mother is on the other side, so it is no wander's target that takes it there. */
	@GameTest(structure = PAD, maxTicks = (WATCHED + 5) * SECOND, padding = 32)
	public void theCalfLeavesTheWallToItsMother(GameTestHelper helper) {
		pools(helper);
		LabAnimal mother = animal(helper, Species.ORCA, new Vec3(21, 2, 12));
		mother.setForm("female");
		Vec3 held = mother.position();
		helper.onEachTick(() -> mother.snapTo(held));
		LabAnimal calf = helper.spawn(Species.ORCA, new Vec3(4, 2, 12));
		calf.setForm(AnimatedMob.YOUNG);
		calf.automatic("morning");
		calf.drives(0, 0, false);
		calf.setBornTo(mother);
		leavesTheWall(helper, calf);
	}

	private static void leavesTheWall(GameTestHelper helper, LabAnimal mob) {
		Vec3[] at = {mob.position()};
		int[] since = {0};
		helper.onEachTick(() -> {
			if (!mob.isInWater() || !mob.horizontalCollision || mob.position().distanceTo(at[0]) > 0.5) {
				at[0] = mob.position();
				since[0] = mob.tickCount;
			}
			helper.assertTrue(mob.tickCount - since[0] <= PUSHES * SECOND, "pushes at " + helper.relativeVec(at[0])
					+ ": " + mob.behaviour() + ": " + mob.reason());
		});
		helper.runAfterDelay(WATCHED * SECOND, helper::succeed);
	}

	private static LabAnimal animal(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		LabAnimal animal = helper.spawn(species, at);
		animal.automatic("morning");
		animal.drives(0, 0, false);
		return animal;
	}

	/** Two pools side by side, level with the land around. */
	private static void pools(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, PAD_SIZE - 1, TOP - 1, PAD_SIZE - 1)) {
			boolean land = pos.getX() == 0 || pos.getX() == PAD_SIZE - 1 || pos.getZ() == 0 || pos.getZ() == PAD_SIZE - 1
					|| pos.getX() >= WALL && pos.getX() <= WALL_TO;
			helper.setBlock(pos, pos.getY() == 0 || land ? Blocks.STONE : Blocks.WATER);
		}
	}
}
