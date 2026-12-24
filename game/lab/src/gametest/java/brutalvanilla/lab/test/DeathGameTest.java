package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A dead animal does nothing any more (#385): the game keeps it for a second after it dies. */
public final class DeathGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;
	/** Ticks of that second to look at, short of the last, when the entity goes. */
	private static final int LYING = 18;
	private static final Vec3 PREY = new Vec3(12.5, 2.0, 12.5), HUNTER = new Vec3(10.5, 2.0, 12.5);

	/** Killed in one blow, a sheep that would run from any hit does not, and it lies where it fell. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void deadPreyDoesNotFlee(GameTestHelper helper) {
		Grazer sheep = spawn(helper, Species.DOMESTIC_SHEEP, PREY);
		sheep.automatic("day");
		Grazer wolf = spawn(helper, Species.GREY_WOLF, HUNTER);
		wolf.manual();
		List<Vec3> path = new ArrayList<>();
		helper.startSequence()
				.thenIdle(SECOND)
				.thenExecute(() -> bite(helper, wolf, sheep))
				.thenExecuteFor(LYING, () -> {
					path.add(sheep.position());
					helper.assertTrue(!sheep.behaviour().equals("flee") && !sheep.isMoving() && sheep.action() == null,
							"lives on: " + sheep.behaviour() + ", " + sheep.reason());
				})
				// The blow itself throws it back about 2 blocks; at its flee's 6.9 blocks a second it would be 6 off.
				.thenExecute(() -> helper.assertTrue(path.getFirst().distanceTo(path.getLast()) < 3, "went " + path))
				.thenSucceed();
	}

	/** Killed in its own strike, a wolf does not land it any more. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aDyingHuntersStrikeIsCut(GameTestHelper helper) {
		Grazer wolf = spawn(helper, Species.GREY_WOLF, HUNTER);
		wolf.manual();
		Grazer lion = spawn(helper, Species.LION, PREY);
		lion.manual();
		helper.startSequence()
				.thenIdle(SECOND)
				.thenExecute(() -> wolf.play("attack"))
				.thenIdle(2)
				.thenExecute(() -> {
					helper.assertTrue(wolf.action() != null, "does not strike");
					bite(helper, lion, wolf);
				})
				.thenExecuteFor(LYING, () -> helper.assertTrue(wolf.action() == null, "strikes on"))
				.thenSucceed();
	}

	/** A vulture that dies in the air falls. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 48, skyAccess = true)
	public void aDeadFlierFalls(GameTestHelper helper) {
		Walls.open(helper);
		// It gets away from the lion before it soars, and needs country for both.
		BlockPos middle = helper.absolutePos(BlockPos.containing(PREY));
		for (int x = (middle.getX() >> 4) - 5; x <= (middle.getX() >> 4) + 5; x++) {
			for (int z = (middle.getZ() >> 4) - 5; z <= (middle.getZ() >> 4) + 5; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		Grazer vulture = spawn(helper, Species.GRIFFON_VULTURE, PREY);
		vulture.automatic("day");
		Grazer lion = spawn(helper, Species.LION, HUNTER);
		lion.manual();
		double[] height = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(vulture.isNoGravity()
						&& vulture.getY() > helper.absoluteVec(PREY).y + 8, "does not soar: " + vulture.reason()))
				.thenExecute(() -> {
					bite(helper, lion, vulture);
					height[0] = vulture.getY();
				})
				.thenIdle(LYING)
				.thenExecute(() -> helper.assertTrue(vulture.getY() < height[0] - 2, "hangs in the air at "
						+ vulture.getY() + ", from " + height[0]))
				.thenSucceed();
	}

	private static void bite(GameTestHelper helper, Grazer by, Grazer of) {
		of.hurtServer(helper.getLevel(), of.damageSources().mobAttack(by), 1000);
		helper.assertFalse(of.isAlive(), "survived");
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		return helper.spawnWithNoFreeWill(type, at);
	}
}
