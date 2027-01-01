package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.Childhoods;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;

/** The elephant's generated plan on the lab's ordinary food, herd and threat observations. */
public final class AfricanBushElephantGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final BlockPos START = new BlockPos(12, 2, 8);

	@GameTest(structure = PAD, maxTicks = 600, padding = 18)
	public void aCalfGoesToTheCowPastANearerBull(GameTestHelper helper) {
		stone(helper);
		var cow = elephant(helper, START.south(10), "female");
		var bull = elephant(helper, START.east(4), "main");
		var calf = elephant(helper, START, "young");
		calf.automatic("morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(calf.behaviour().equals("follow_parent"), calf.reason()))
				.thenExecute(() -> {
					helper.assertTrue(calf.parent() == cow && cow.withYoung(), "did not choose the cow");
					helper.assertFalse(bull.withYoung(), "also adopted by the bull");
				})
				.thenWaitUntil(() -> helper.assertTrue(calf.distanceTo(cow) <= 3.5
						&& !calf.behaviour().equals("follow_parent"), "did not regroup, " + calf.reason()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 18)
	public void aCalmBullTurnsBeforeWalkingAway(GameTestHelper helper) {
		stone(helper);
		// The lab permits strolling on grass. All destinations lie behind the bull.
		for (int x = -3; x <= 3; x++) {
			for (int z = -5; z <= -3; z++) {
				helper.setBlock(START.offset(x, -1, z), Blocks.GRASS_BLOCK);
			}
		}
		var bull = elephant(helper, START, "main");
		bull.setYRot(0);
		bull.setYBodyRot(0);
		bull.setYHeadRot(0);
		bull.automatic("morning", 1);
		Vec3 start = bull.position();
		helper.onEachTick(new Runnable() {
			private float last = bull.getYRot();
			private float body = bull.yBodyRot;
			private float turned;

			@Override
			public void run() {
				float angle = Math.abs(Mth.wrapDegrees(bull.getYRot() - last));
				float swing = Math.abs(Mth.wrapDegrees(bull.yBodyRot - body));
				if (bull.progress() != null) {
					helper.assertTrue(angle <= 15.01, "calm turn of " + angle + " degrees, " + bull.progress());
					helper.assertTrue(swing <= 15.01, "body caught up by " + swing + " degrees, " + bull.progress());
				}
				turned += angle;
				last = bull.getYRot();
				body = bull.yBodyRot;
				if (turned >= 90 && bull.getZ() < start.z - 1) {
					helper.succeed();
				}
			}
		});
	}

	/** With no grass for strolling or feeding, a glance down and back up is the only head movement. */
	@GameTest(structure = PAD, maxTicks = 650, padding = 18)
	public void aRestingBullLowersAndRaisesItsHeadGradually(GameTestHelper helper) {
		stone(helper);
		var bull = elephant(helper, START, "main");
		bull.automatic("morning", 1);
		helper.onEachTick(new Runnable() {
			private float previous;
			private boolean lowered;

			@Override
			public void run() {
				float pitch = bull.getXRot();
				if (bull.progress() != null) {
					helper.assertTrue(Math.abs(pitch - previous) <= 2.01,
							"jump in quiet head pitch from " + previous + " to " + pitch + ", " + bull.reason());
				}
				previous = pitch;
				lowered |= pitch >= 10;
				if (lowered && Math.abs(pitch) < 0.01) {
					helper.succeed();
				}
			}
		});
	}

	/** The sole tuft starts under the body. The ground trial must first make room for the trunk. */
	@GameTest(structure = PAD, maxTicks = 1100, padding = 18)
	public void aBullCanTakeOneTuftOnlyFromTheProperStand(GameTestHelper helper) {
		stone(helper);
		helper.setBlock(START.below(), Blocks.GRASS_BLOCK);
		var bull = elephant(helper, START, "main");
		bull.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(bull, "graze"), bull.reason()))
				.thenWaitUntil(() -> helper.assertTrue(bull.needs().hunger() < 0.3, "never finished grazing"))
				.thenExecute(() -> {
					Vec3 at = bull.position();
					boolean trial = "trial".equals(System.getenv("BV_MOVEMENT"));
					helper.assertTrue(trial == (bull.progress() != null), "wrong movement controller");
					if (trial) {
						var mouth = bull.shape().mouth("graze");
						at = at.add(bull.heading().scale(mouth.lowAhead()));
					}
					helper.assertTrue(BlockPos.containing(helper.relativeVec(at)).equals(START),
							"credited a meal away from the grass");
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1500, padding = 18)
	public void leavesLostDuringABrowseDoNotFeedIt(GameTestHelper helper) {
		stone(helper);
		var leaf = START.south(8).above(3);
		var leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		helper.setBlock(START.south(7).east(3), Blocks.CARPET.lightGray());
		helper.setBlock(leaf, leaves);
		var bull = elephant(helper, START, "main");
		bull.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(bull, "browse"), bull.reason()))
				.thenExecute(() -> helper.setBlock(leaf, Blocks.AIR))
				.thenWaitUntil(() -> helper.assertTrue(bull.action() == null, "never released the missing food"))
				.thenExecute(() -> {
					helper.assertTrue(bull.needs().hunger() > 0.3, "credited a missing leaf");
					helper.setBlock(leaf, leaves);
				})
				.thenWaitUntil(() -> helper.assertTrue(holds(bull, "browse"), "no new approach, " + bull.reason()))
				.thenWaitUntil(() -> helper.assertTrue(bull.needs().hunger() < 0.3, "a sound leaf gave no meal"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 18)
	public void aWarningCanEndWithoutACharge(GameTestHelper helper) {
		stone(helper);
		var bull = elephant(helper, START, "main");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, START.south(8));
		bull.automatic("morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(bull, "warn"), bull.reason()))
				.thenExecute(wolf::discard)
				.thenExecuteFor(250, () -> helper.assertFalse(bull.behaviour().equals("defend"), bull.reason()))
				.thenWaitUntil(() -> helper.assertTrue(bull.action() == null && !bull.behaviour().equals("alert"),
						"never settled, " + bull.reason()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 18)
	public void aDistantWolfLetsItSleepButANearOneWakesIt(GameTestHelper helper) {
		stone(helper);
		var cow = elephant(helper, START, "female");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, START.south(12));
		cow.automatic("night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(cow, "sleep"), cow.reason()))
				.thenExecute(() -> wolf.snapTo(cow.position().add(0, 0, 7)))
				.thenExecuteFor(30, () -> helper.assertTrue(holds(cow, "sleep"), "woken below threshold"))
				.thenExecute(() -> wolf.snapTo(cow.position().add(0, 0, 4)))
				.thenWaitUntil(() -> helper.assertTrue(!holds(cow, "sleep") && cow.getBbHeight() > 3
						&& (cow.action() == null || !cow.action().name().equals("sleep")), "never stood up"))
				.thenSucceed();
	}

	/** A low ceiling can outlast the wake animation and a save. Watch the body until it has room. */
	@GameTest(structure = PAD, maxTicks = 1100, padding = 18)
	public void aCowWaitsForHeadroomAcrossAReload(GameTestHelper helper) {
		stone(helper);
		LabAnimal[] cow = {elephant(helper, START, "female")};
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, START.south(12));
		cow[0].automatic("night");
		boolean trial = "trial".equals(System.getenv("BV_MOVEMENT"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(holds(cow[0], "sleep"), cow[0].reason()))
				.thenExecute(() -> {
					roof(helper, true);
					wolf.snapTo(cow[0].position().add(0, 0, 4));
				})
				.thenExecuteFor(120, () -> checkClearance(helper, cow[0], trial))
				.thenExecute(() -> {
					var original = cow[0];
					cow[0] = NeedsGameTest.reload(helper, original);
					cow[0].automatic("live");
					helper.assertTrue(cow[0].getUUID().equals(original.getUUID()), "lost the cow on reload");
					checkClearance(helper, cow[0], trial);
				})
				.thenExecuteFor(350, () -> checkClearance(helper, cow[0], trial))
				.thenExecute(() -> roof(helper, false))
				.thenWaitUntil(() -> helper.assertTrue(cow[0].getBbHeight() > 3 && !cow[0].isInWall(),
						"did not stand clear, " + cow[0].reason()))
				.thenSucceed();
	}

	private static void checkClearance(GameTestHelper helper, LabAnimal cow, boolean trial) {
		helper.assertTrue(cow.isAlive(), "lost the cow");
		if (trial) {
			helper.assertTrue(cow.getBbHeight() < 2 && !cow.isInWall(), "stood up under the roof");
			helper.assertTrue(cow.action() == null || cow.action().name().equals("sleep"), "acted under the roof");
			helper.assertTrue(!cow.isMoving() && cow.getNavigation().isDone() && cow.gait().equals("stand"),
					"walked without headroom, " + cow.reason());
		}
	}

	private static void roof(GameTestHelper helper, boolean present) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				helper.setBlock(START.offset(x, 2, z), present ? Blocks.STONE : Blocks.AIR);
			}
		}
	}

	@GameTest(structure = PAD, maxTicks = 160, padding = 18)
	public void anAdultNeedsRoomToGrow(GameTestHelper helper) {
		stone(helper);
		var calf = elephant(helper, START, "young");
		helper.assertTrue(Childhoods.TICKS.get(calf.name()) == 64 * 24_000, "expected the one-year cap");
		helper.setBlock(START.above(2), Blocks.OAK_LOG);
		helper.runAfterDelay(5, () -> {
			helper.assertFalse(calf.growUp(), "grew through the roof");
			helper.assertTrue(calf.isYoung(), "lost its calf form");
			helper.setBlock(START.above(2), Blocks.AIR);
			helper.assertTrue(calf.growUp() && !calf.isYoung(), "still a calf with room");
			helper.succeed();
		});
	}

	private static boolean holds(LabAnimal animal, String clip) {
		return animal.phase() == Phase.HOLD && animal.action() != null && animal.action().name().equals(clip);
	}

	private static LabAnimal elephant(GameTestHelper helper, BlockPos feet, String form) {
		var animal = helper.spawnWithNoFreeWill(Species.AFRICAN_BUSH_ELEPHANT, Vec3.atBottomCenterOf(feet));
		animal.manual();
		animal.setForm(form);
		animal.asInGame();
		return animal;
	}

	private static void stone(GameTestHelper helper) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}
}
