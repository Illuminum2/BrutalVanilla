package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A warning drives off a swimmer as it does a ground animal (#385, {@code give_way_or_answer}), in the water and on
 * land, and ends a hunt that only lurks.
 */
public final class SwimmerGivesWayGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int TOP = 5, FROM = 5, TO = 19;
	private static final Vec3 AFLOAT = new Vec3(10.5, TOP, 12.5);

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aWalrusDrivesAnOtterOffInTheWater(GameTestHelper helper) {
		pool(helper);
		givesWay(helper, AFLOAT);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aWalrusDrivesAnOtterOffOnLand(GameTestHelper helper) {
		// No water on the pad, or it would be back in it before the warning.
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		givesWay(helper, new Vec3(10.5, 2, 12.5));
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void anOtterDoesNotDriveAWalrusOff(GameTestHelper helper) {
		pool(helper);
		var walrus = new Animal(helper, Species.WALRUS, AFLOAT);
		var otter = helper.spawnWithNoFreeWill(Species.EURASIAN_OTTER, AFLOAT.add(5, 0, 0));
		otter.manual();
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					otter.earTarget(walrus.mob);
					walrus.mob.hear("threat", otter);
				})
				.thenExecuteFor(100, () -> helper.assertFalse(walrus.said("warned off"), "gave way: " + walrus.trace))
				.thenSucceed();
	}

	/** Lurking beside its frog, held where it is by the test. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 40)
	public void aWarningEndsALurk(GameTestHelper helper) {
		pool(helper);
		var pike = new Animal(helper, Species.NORTHERN_PIKE, new Vec3(8.5, TOP, 12.5));
		var at = new Vec3(14.5, TOP, 12.5);
		LabAnimal frog = helper.spawnWithNoFreeWill(Species.COMMON_FROG, at);
		frog.manual();
		var held = helper.absoluteVec(at);
		helper.onEachTick(() -> {
			frog.snapTo(held.x, held.y, held.z);
			if (!pike.said("warned off")) {
				pike.mob.drives(0.9, 0, false);
			}
		});
		var walrus = helper.spawnWithNoFreeWill(Species.WALRUS, new Vec3(TO + 3.5, TOP + 1, 12.5));
		walrus.manual();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pike.mob.action() != null
						&& pike.mob.action().name().equals("lurk"), "does not lurk: " + pike.trace))
				.thenExecute(() -> {
					walrus.earTarget(pike.mob);
					pike.mob.hear("threat", walrus);
					helper.assertTrue(pike.mob.reason().equals("warned off by the walrus"), "goes on: " + pike.mob.reason());
				})
				.thenExecuteFor(100, () -> helper.assertTrue(frog.getHealth() == frog.getMaxHealth(), "struck: " + pike.trace))
				.thenSucceed();
	}

	/** Not hungry, it walks or swims off from the walrus that warns it. */
	private static void givesWay(GameTestHelper helper, Vec3 at) {
		var otter = new Animal(helper, Species.EURASIAN_OTTER, at);
		var walrus = helper.spawnWithNoFreeWill(Species.WALRUS, at.add(3, 0, 0));
		walrus.manual();
		helper.onEachTick(() -> otter.mob.drives(0, 0, false));
		var from = new double[1];
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					from[0] = otter.mob.distanceTo(walrus);
					walrus.earTarget(otter.mob);
					otter.mob.hear("threat", walrus);
				})
				.thenWaitUntil(() -> helper.assertTrue(otter.said("warned off by the walrus")
						&& otter.mob.distanceTo(walrus) > from[0] + 3,
						"stays at " + otter.mob.distanceTo(walrus) + ": " + otter.trace))
				.thenSucceed();
	}

	/** Water 5 deep, the middle 15 by 15 blocks of the pad. */
	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean water = x >= FROM && x <= TO && z >= FROM && z <= TO;
				helper.setBlock(x, 0, z, Blocks.DIRT);
				for (int y = 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, water ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}

	/** One of the lab's animals and what it did, each new reason once. */
	private static final class Animal {
		final LabAnimal mob;
		final List<String> trace = new ArrayList<>();

		Animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
			mob = helper.spawn(type, at);
			mob.automatic("morning");
			helper.onEachTick(() -> {
				String now = mob.behaviour() + ": " + mob.reason();
				if (trace.isEmpty() || !trace.getLast().equals(now)) {
					trace.add(now);
				}
			});
		}

		boolean said(String part) {
			return trace.stream().anyMatch(t -> t.contains(part));
		}
	}
}
