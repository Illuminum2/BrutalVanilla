package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Young with {@code care = "carried"} (#385): the sloth's rides on its mother, whatever she does, by its own plan. */
public final class CarriedYoungGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The grass, the lowest log over it, the trunk's column and its height. */
	private static final int GRASS = 1, FOOT = 2, TRUNK = 12, LOGS = 6;
	/** On the grass beside the trunk, and on top of the crown. */
	private static final Vec3 BESIDE = new Vec3(TRUNK + 1.5, FOOT, TRUNK + 0.5);
	private static final Vec3 TOP = new Vec3(TRUNK + 0.5, FOOT + LOGS + 2, TRUNK + 0.5);

	/** Beside its mother on the grass it gets on, and stays on up the trunk, while she feeds and while she sleeps. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void itRidesUpTheTrunkAndEatsAndSleepsWithItsMother(GameTestHelper helper) {
		tree(helper);
		LabAnimal mother = sloth(helper, BESIDE, LabAnimal.MAIN, "day");
		LabAnimal young = sloth(helper, BESIDE.add(1, 0, 0), LabAnimal.YOUNG, "day");
		Set<String> seen = watch(helper, young);
		boolean[] on = {false};
		helper.onEachTick(() -> {
			on[0] |= young.getVehicle() == mother;
			if (on[0]) {
				rides(helper, young, mother, seen);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(on[0], "does not get on: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(mother.gait().equals("climb") && mother.isNoGravity(),
						"she does not climb with it: " + mother.reason()))
				.thenWaitUntil(() -> helper.assertTrue(holds(mother, "browse") && holds(young, "browse"),
						"does not eat with her: " + mother.reason() + "; " + seen))
				.thenExecute(() -> {
					helper.assertTrue(young.needs().hunger() < 0.1, "still hungry: " + young.needs());
					helper.assertTrue(mother.withYoung() && young.parent() == mother, "she does not know her young");
					mother.automatic("night");
					young.automatic("night");
				})
				.thenWaitUntil(() -> helper.assertTrue(holds(mother, "sleep") && holds(young, "sleep"),
						"does not sleep with her: " + mother.reason() + "; " + seen))
				.thenExecuteAfter(2, () -> helper.assertTrue(young.needs().tired() < 0.1, "still tired: " + young.needs()))
				.thenExecute(mother::cut)
				.thenExecute(() -> mother.automatic("morning"))
				.thenWaitUntil(() -> helper.assertTrue(young.action() == null, "sleeps on without her: " + seen))
				.thenSucceed();
	}

	/** Its mother back down under a branch, it lies on her belly, higher than on her back, and in no block. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itRidesOnTheBellyOfAMotherThatHangs(GameTestHelper helper) {
		tree(helper);
		LabAnimal mother = sloth(helper, TOP, LabAnimal.MAIN, "morning");
		LabAnimal young = sloth(helper, TOP, LabAnimal.YOUNG, "morning");
		Set<String> seen = watch(helper, young);
		double[] back = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.getVehicle() == mother, "does not get on: " + seen))
				.thenExecuteAfter(2, () -> back[0] = young.getY() - mother.getY())
				.thenWaitUntil(() -> helper.assertTrue(holds(mother, "hang"), "she does not hang: " + mother.reason()))
				.thenExecuteAfter(2, () -> {})
				.thenExecuteFor(200, () -> {
					rides(helper, young, mother, seen);
					helper.assertTrue(young.getY() - mother.getY() > back[0] + 0.1, "not on her belly: " + back[0]);
				})
				.thenSucceed();
	}

	/** Its mother dead halfway up the trunk, it holds on there, unhurt, and climbs to the crown by itself. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itHoldsOnWhenItsMotherDies(GameTestHelper helper) {
		losesHerOnTheTrunk(helper, mother -> mother.kill(helper.getLevel()));
	}

	/** The same where she is gone from one tick to the next. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itHoldsOnWhenItsMotherIsGone(GameTestHelper helper) {
		losesHerOnTheTrunk(helper, LabAnimal::discard);
	}

	/** Grown up on her under a branch it gets off, unhurt, and she is free for another. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void itGetsOffWhenItGrowsUp(GameTestHelper helper) {
		tree(helper);
		LabAnimal mother = sloth(helper, TOP, LabAnimal.MAIN, "morning");
		LabAnimal young = sloth(helper, TOP, LabAnimal.YOUNG, "morning");
		Set<String> seen = watch(helper, young);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.getVehicle() == mother && holds(mother, "hang"),
						"not on a mother that hangs: " + mother.reason() + "; " + seen))
				.thenExecute(() -> helper.assertTrue(young.growUp(), "has no room to grow up"))
				.thenExecuteAfter(2, () -> helper.assertTrue(!young.isPassenger() && !mother.isVehicle()
						&& !mother.withYoung(), "still on her: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, young) && !young.isNoGravity(), "not up: " + seen))
				.thenExecuteFor(40, () -> helper.assertTrue(!young.isPassenger()
						&& young.getHealth() == young.getMaxHealth(), "rides or was hurt: " + seen))
				.thenSucceed();
	}

	private static void losesHerOnTheTrunk(GameTestHelper helper, Consumer<LabAnimal> goes) {
		tree(helper);
		LabAnimal mother = sloth(helper, BESIDE, LabAnimal.MAIN, "morning");
		LabAnimal young = sloth(helper, BESIDE, LabAnimal.YOUNG, "morning");
		Set<String> seen = watch(helper, young);
		double[] left = {0};
		double foot = helper.absoluteVec(BESIDE).y;
		helper.onEachTick(() -> helper.assertTrue(left[0] == 0 || young.getY() >= left[0] - 0.1,
				"fell to " + (young.getY() - foot) + ": " + seen));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.getVehicle() == mother && mother.isNoGravity()
						&& mother.getY() > foot + 2, "not up the trunk: " + mother.reason() + "; " + seen))
				.thenExecute(() -> {
					left[0] = young.getY();
					goes.accept(mother);
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(!young.isPassenger() && young.parent() == null,
						"still on her: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(onLeaves(helper, young) && !young.isNoGravity(), "not up: " + seen))
				.thenExecute(() -> helper.assertTrue(young.getHealth() == young.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	/** Saved on its mother, it is on her again after the load, as a young one with its own drives. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void itIsOnItsMotherAfterAReload(GameTestHelper helper) {
		tree(helper);
		LabAnimal mother = sloth(helper, TOP, LabAnimal.MAIN, "night");
		LabAnimal young = sloth(helper, TOP, LabAnimal.YOUNG, "night");
		Set<String> seen = watch(helper, young);
		LabAnimal[] copy = {null, null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(young, "sleep"), "does not sleep on her: " + seen))
				.thenExecute(() -> {
					var level = helper.getLevel();
					var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
					mother.saveWithoutId(saved);
					young.discard();
					mother.discard();
					copy[0] = (LabAnimal) EntityType.loadEntityRecursive(mother.getType(), TagValueInput.create(
							ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()), level,
							EntitySpawnReason.LOAD, EntityProcessor.NOP);
					level.tryAddFreshEntityWithPassengers(copy[0]);
					copy[1] = (LabAnimal) copy[0].getFirstPassenger();
					helper.assertTrue(copy[1] != null && copy[1].isYoung(), "she came back alone");
					helper.assertTrue(copy[1].needs() != null, "came back without its drives");
				})
				.thenExecuteAfter(2, () -> {})
				.thenExecuteFor(100, () -> {
					rides(helper, copy[1], copy[0], seen);
					helper.assertTrue(copy[1].behaviour().equals("carried") && copy[0].withYoung(),
							copy[1].behaviour() + ": " + copy[1].reason());
				})
				.thenSucceed();
	}

	/** Across the crown it climbs to its mother and gets on. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void itClimbsOverTheCrownToItsMother(GameTestHelper helper) {
		tree(helper);
		LabAnimal mother = sloth(helper, new Vec3(TRUNK - 1.5, FOOT + LOGS, TRUNK + 0.5), LabAnimal.MAIN, "manual");
		LabAnimal young = sloth(helper, new Vec3(TRUNK + 2.5, FOOT + LOGS, TRUNK + 0.5), LabAnimal.YOUNG, "morning");
		Set<String> seen = watch(helper, young);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals("follow_parent")
						&& young.gait().equals("climb"), "does not go to her: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(young.getVehicle() == mother, "does not get on: " + seen))
				.thenSucceed();
	}

	/** She carries one: the second one, and one with only a male beside it, live on by themselves. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 40)
	public void oneMotherCarriesOneAndTheMaleNone(GameTestHelper helper) {
		tree(helper);
		LabAnimal mother = sloth(helper, TOP, LabAnimal.MAIN, "manual");
		LabAnimal first = sloth(helper, TOP, LabAnimal.YOUNG, "night");
		Set<String> seen = watch(helper, first);
		LabAnimal[] second = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(first.getVehicle() == mother, "does not get on: " + seen))
				.thenExecute(() -> {
					second[0] = sloth(helper, TOP.add(1, 0, 0), LabAnimal.YOUNG, "night");
					sloth(helper, TOP.add(1, 0, 0), "male", "manual");
				})
				.thenWaitUntil(() -> helper.assertTrue(holds(second[0], "sleep") && onLeaves(helper, second[0]),
						"does not sleep by itself: " + second[0].reason()))
				.thenExecute(() -> helper.assertTrue(!second[0].isPassenger() && mother.getPassengers().size() == 1,
						"rides too: " + second[0].reason()))
				.thenSucceed();
	}

	/** On her, within her reach across, turned as she is, and unhurt. */
	private static void rides(GameTestHelper helper, LabAnimal young, LabAnimal mother, Set<String> seen) {
		helper.assertTrue(young.getVehicle() == mother, "not on her: " + seen);
		helper.assertTrue(young.position().subtract(mother.position()).horizontalDistance() < 0.3
				&& young.getY() >= mother.getY(), "at " + young.position() + ", she at " + mother.position());
		helper.assertTrue(young.getHealth() == young.getMaxHealth() && !young.isInWall(), "was hurt: " + seen);
	}

	private static LabAnimal sloth(GameTestHelper helper, Vec3 at, String form, String setting) {
		LabAnimal sloth = helper.spawn(Species.BROWN_THROATED_SLOTH, at);
		sloth.setForm(form);
		if (!setting.equals("manual")) {
			sloth.automatic(setting);
		} else {
			sloth.manual();
		}
		return sloth;
	}

	private static Set<String> watch(GameTestHelper helper, LabAnimal animal) {
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(animal.behaviour() + ": " + animal.reason()));
		return seen;
	}

	private static boolean holds(LabAnimal animal, String clip) {
		return animal.action() != null && animal.action().name().equals(clip) && animal.phase() == Phase.HOLD;
	}

	private static boolean onLeaves(GameTestHelper helper, LabAnimal animal) {
		return helper.getLevel().getBlockState(animal.blockPosition().below()).is(BlockTags.LEAVES);
	}

	/** Grass and an oak on it, its leaves closed round the trunk: two wide layers, two narrow ones over them. */
	private static void tree(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, GRASS, z, Blocks.GRASS_BLOCK);
			}
		}
		for (int y = FOOT + LOGS - 2; y < FOOT + LOGS + 2; y++) {
			int radius = y < FOOT + LOGS ? 2 : 1;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (Math.abs(dx) + Math.abs(dz) < 2 * radius) {
						helper.setBlock(TRUNK + dx, y, TRUNK + dz,
								Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
					}
				}
			}
		}
		for (int y = 0; y < LOGS; y++) {
			helper.setBlock(TRUNK, FOOT + y, TRUNK, Blocks.OAK_LOG);
		}
	}
}
