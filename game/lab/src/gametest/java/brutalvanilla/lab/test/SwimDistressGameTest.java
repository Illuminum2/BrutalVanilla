package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A water hunter comes to a hurt animal it hears (#385), on the crocodile's compiled plan: it notices prey only within 8
 * blocks, and the call comes from 12.
 */
public final class SwimDistressGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, POOL_FROM = 5, POOL_TO = 19, TOP = 4;
	private static final Vec3 NEAR = new Vec3(6.5, TOP, 12.5), FAR = new Vec3(18.5, TOP, 12.5);
	private static final String COMES = "come: comes to a hurt animal";

	/** Hungry, it swims to the seal's call, and once it is near its own hunt starts. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 64)
	public void aHungryCrocodileComesToAHurtSealAndHuntsIt(GameTestHelper helper) {
		LabAnimal crocodile = crocodile(helper, 0.9);
		LabAnimal seal = held(helper);
		Set<String> seen = trace(helper, crocodile);
		double[] cameTo = {Double.POSITIVE_INFINITY};
		helper.onEachTick(() -> {
			if (crocodile.behaviour().equals("come")) {
				cameTo[0] = crocodile.distanceTo(seal);
			}
		});
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> crocodile.hear("distress", seal))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.behaviour().equals("hunt"), "no hunt: " + seen))
				.thenExecute(() -> helper.assertTrue(seen.contains(COMES) && cameTo[0] < 9,
						"came to " + cameTo[0] + ": " + seen))
				.thenSucceed();
	}

	/** Not hungry enough to hunt, it goes on as before. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aFedCrocodileStaysAway(GameTestHelper helper) {
		ignores(helper, crocodile(helper, 0.3), held(helper));
	}

	/** It does not come for one of its own kind. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aCrocodileDoesNotComeToItsOwnKind(GameTestHelper helper) {
		LabAnimal crocodile = crocodile(helper, 0.9);
		LabAnimal other = helper.spawnWithNoFreeWill(Species.CROCODILE, FAR);
		other.manual();
		ignores(helper, crocodile, other);
	}

	private static void ignores(GameTestHelper helper, LabAnimal crocodile, LabAnimal hurt) {
		Set<String> seen = trace(helper, crocodile);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> crocodile.hear("distress", hurt))
				.thenExecuteFor(60, () -> helper.assertFalse(seen.contains(COMES), "came: " + seen))
				.thenSucceed();
	}

	private static Set<String> trace(GameTestHelper helper, LabAnimal animal) {
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(animal.behaviour() + ": " + animal.reason()));
		return seen;
	}

	/** In a pool 4 deep over the middle 15 by 15 blocks. */
	private static LabAnimal crocodile(GameTestHelper helper, double hunger) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				for (int y = 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
		LabAnimal crocodile = helper.spawnWithNoFreeWill(Species.CROCODILE, NEAR);
		crocodile.automatic("day");
		crocodile.drives(hunger, 0, false);
		return crocodile;
	}

	/** A seal that stays where it is put. */
	private static LabAnimal held(GameTestHelper helper) {
		LabAnimal seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, FAR);
		seal.manual();
		Vec3 put = seal.position();
		helper.onEachTick(() -> {
			if (seal.isAlive()) {
				seal.snapTo(put.x, put.y, put.z);
			}
		});
		return seal;
	}
}
