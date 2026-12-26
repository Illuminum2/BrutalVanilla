package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A warning drives off the one it is aimed at (#385, {@code give_way_or_answer}): the lighter one walks away unless it is
 * as bold and armed, and a hunter past its stalk goes on. Each animal lives by its own plan in the lab's routine.
 */
public final class WarnedOffGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 HUNTER = new Vec3(6.5, 2, 12.5), WARNER = new Vec3(15.5, 2, 12.5);

	/** From the stalk to the way off: 220 kg and bold 0.7 against the 350 kg and 0.8 of the musk ox. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aMuskOxDrivesAStalkingTigerOff(GameTestHelper helper) {
		var tiger = new Animal(helper, Species.TIGER, HUNTER);
		// It holds still for its own prey only: another animal beside its way sees it creep.
		var deer = new Animal(helper, Species.RED_DEER, new Vec3(20.5, 2, 12.5));
		var ox = new Animal(helper, Species.MUSK_OX, new Vec3(13.5, 2, 16.5));
		tiger.mob.drives(0.9, 0, false);
		helper.onEachTick(() -> {
			deer.mob.drives(1, 0, false);
			// It would else graze, head down, look away or walk to the tiger.
			ox.mob.drives(0, 0, false);
			if (!ox.said("tiger at ")) {
				ox.mob.getNavigation().stop();
				ox.mob.setYRot(135);
				ox.mob.setYBodyRot(135);
				ox.mob.setYHeadRot(135);
				// With its head lowered it would let the tiger walk past; any clip that claims the head stops that.
				SpottedGameTest.keepHeadUp(ox.mob, "graze");
			}
		});
		var from = new double[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(tiger.said("red_deer in reach"), "no hunt: " + tiger.trace))
				.thenWaitUntil(() -> helper.assertTrue(tiger.said("warned off by the musk_ox"),
						"not warned off: " + tiger.trace + ox.trace))
				.thenExecute(() -> from[0] = tiger.mob.distanceTo(ox.mob))
				.thenWaitUntil(() -> helper.assertTrue(tiger.mob.distanceTo(ox.mob) > from[0] + 3,
						"stays at " + tiger.mob.distanceTo(ox.mob) + ": " + tiger.trace))
				.thenSucceed();
	}

	/** Warned again and again from beside it, the tiger gets out of the way each time, not just a step aside. */
	@GameTest(structure = PAD, maxTicks = 4000, padding = 40)
	public void aWarnedTigerGoesFarEnoughEachTime(GameTestHelper helper) {
		int rounds = 15, each = 240;
		var tiger = new Animal(helper, Species.TIGER, WARNER);
		var ox = helper.spawnWithNoFreeWill(Species.MUSK_OX, WARNER.add(-3, 0, 0));
		ox.manual();
		Vec3 start = helper.absoluteVec(WARNER);
		var farthest = new double[rounds];
		helper.onEachTick(() -> {
			tiger.mob.drives(0, 0, false);
			int tick = (int) helper.getTick() - 20, round = Math.floorDiv(tick, each);
			if (round < 0 || round >= rounds) {
				return;
			}
			if (tick % each == 0) {
				tiger.mob.getNavigation().stop();
				tiger.mob.snapTo(start.x, start.y, start.z);
				ox.earTarget(tiger.mob);
				tiger.mob.hear("threat", ox);
				helper.assertTrue(tiger.mob.reason().equals("warned off by the musk_ox"), "not warned: " + tiger.mob.reason());
			}
			farthest[round] = Math.max(farthest[round], tiger.mob.distanceTo(ox));
		});
		helper.runAfterDelay(20 + rounds * each, () -> {
			helper.assertTrue(Arrays.stream(farthest).allMatch(blocks -> blocks >= 6),
					"from 3 blocks it got to " + Arrays.toString(farthest));
			helper.succeed();
		});
	}

	/** As bold as the ox, with claws, the lion stands its ground. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 40)
	public void aLionIsNotDrivenOff(GameTestHelper helper) {
		staysWhenWarned(helper, Species.LION, Species.MUSK_OX, true);
	}

	/** With its pack in sight a wolf stands its ground, also while the others rest and hunt nothing. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 40)
	public void aWolfBesideItsRestingPackIsNotDrivenOff(GameTestHelper helper) {
		helper.spawnWithNoFreeWill(Species.GREY_WOLF, HUNTER.add(-3, 0, 0)).manual();
		staysWhenWarned(helper, Species.GREY_WOLF, Species.MUSK_OX, true);
	}

	/** Warned again until it hears it on its feet: a sitting one does not mind. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aLoneWolfIsDrivenOff(GameTestHelper helper) {
		var wolf = new Animal(helper, Species.GREY_WOLF, HUNTER);
		var ox = helper.spawnWithNoFreeWill(Species.MUSK_OX, WARNER);
		ox.manual();
		helper.onEachTick(() -> {
			wolf.mob.drives(0, 0, false);
			if (helper.getTick() % 20 == 0) {
				ox.earTarget(wolf.mob);
				wolf.mob.hear("threat", ox);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(wolf.said("warned off by the musk_ox"), "stays: " + wolf.trace));
	}

	/** A warning at another is none of its business. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 40)
	public void aWarningAtAnotherDrivesNobodyOff(GameTestHelper helper) {
		staysWhenWarned(helper, Species.TIGER, Species.MUSK_OX, false);
	}

	private static void staysWhenWarned(GameTestHelper helper, EntityType<Grazer> warned, EntityType<Grazer> warner,
			boolean atIt) {
		var animal = new Animal(helper, warned, HUNTER);
		var other = helper.spawnWithNoFreeWill(warner, WARNER);
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					other.earTarget(atIt ? animal.mob : null);
					animal.mob.hear("threat", other);
				})
				.thenExecuteFor(100, () -> helper.assertFalse(animal.said("warned off"), "gave way: " + animal.trace))
				.thenSucceed();
	}

	/** Already chasing, it does not mind the warning. The rabbit never notices it, or the lynx would give up some hunts. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aChasingLynxGoesOn(GameTestHelper helper) {
		var lynx = new Animal(helper, Species.EURASIAN_LYNX, HUNTER);
		helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, HUNTER.add(4, 0, 0)).manual();
		var ox = helper.spawnWithNoFreeWill(Species.MUSK_OX, WARNER.add(0, 0, 8));
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> lynx.mob.drives(0.9, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(lynx.said("close enough to strike"), "no strike: " + lynx.trace))
				.thenExecute(() -> {
					ox.earTarget(lynx.mob);
					lynx.mob.hear("threat", ox);
					helper.assertTrue(lynx.mob.behaviour().equals("hunt"), "gave its hunt up: " + lynx.trace);
				})
				.thenSucceed();
	}

	/** One of the lab's animals and what it did, each new reason once. */
	private static final class Animal {
		final LabAnimal mob;
		final List<String> trace = new ArrayList<>();

		Animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
			if (helper.getTick() == 0) {
				for (int x = 0; x < PAD_SIZE; x++) {
					for (int z = 0; z < PAD_SIZE; z++) {
						helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
					}
				}
			}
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
