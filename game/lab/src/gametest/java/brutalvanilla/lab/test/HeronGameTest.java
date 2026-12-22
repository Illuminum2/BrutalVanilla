package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.HeronPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The heron's own generated plan (#450): hungry on land it flies to the shallows with the {@code water_catch} mark,
 * fishes there, wades ashore and rests at its roost. Its flight is left cleanly on a hit and on stop, and it does not
 * take off without room to land.
 */
public final class HeronGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	private static final long DAY = 6000;
	/** The shallows: a pool one block deep, 5 by 5 from here, sunk into the floor over light blue wool. */
	private static final int POOL_X = 14, POOL_Z = 10, POOL_SIZE = 5;
	private static final Vec3 ON_LAND = new Vec3(8.5, FLOOR_Y + 1.0, 12.5);

	@GameTest(structure = PAD, maxTicks = 2400, padding = 32, skyAccess = true)
	public void aHungryHeronFliesToTheShallowsFishesAndLaterRests(GameTestHelper helper) {
		pool(helper);
		// Its roost: a mark one block up, on a log.
		helper.setBlock(8, FLOOR_Y + 1, 18, Blocks.OAK_LOG);
		helper.setBlock(8, FLOOR_Y + 2, 18, Blocks.CARPET.purple());
		Heron heron = new Heron(helper, ON_LAND, 0.9, 0);
		double ground = heron.mob.getY();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(heron.routine.behaviour().equals("fly_to_water")
						&& heron.mob.isNoGravity() && heron.mob.getY() > ground + 0.5, "does not fly: " + heron.trace))
				.thenWaitUntil(() -> helper.assertTrue(heron.acts("strike"), "does not fish: " + heron.trace))
				.thenExecute(() -> {
					helper.assertTrue(heron.mob.isInWater() && !heron.mob.isNoGravity(), "not standing in the water: "
							+ heron.trace);
					helper.assertTrue(heron.routine.behaviour().equals("feed"), "chose " + heron.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(heron.routine.needs().hunger() < 0.1, "still hungry: "
						+ heron.trace))
				.thenWaitUntil(() -> helper.assertTrue(!heron.mob.isInWater() && heron.mob.onGround()
						&& heron.mob.action() == null, "does not wade ashore: " + heron.trace))
				.thenExecute(() -> heron.routine.drives(0, 0.9, false))
				.thenWaitUntil(() -> helper.assertTrue(heron.acts("sleep")
						&& heron.mob.blockPosition().equals(helper.absolutePos(new net.minecraft.core.BlockPos(8,
								FLOOR_Y + 2, 18))), "does not rest at its roost: " + heron.trace))
				.thenSucceed();
	}

	/** Hit on its way: it drops out of the flight with its gravity back and no clip of it left, and flies again later. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32, skyAccess = true)
	public void aHitEndsItsFlightCleanly(GameTestHelper helper) {
		pool(helper);
		Heron heron = new Heron(helper, ON_LAND, 0.9, 0);
		double ground = heron.mob.getY();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(heron.mob.isNoGravity() && heron.mob.getY() > ground + 0.5,
						"does not fly: " + heron.trace))
				.thenExecute(() -> {
					Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(2.5, FLOOR_Y + 1.0, 2.5));
					heron.mob.hurtServer(helper.getLevel(), heron.mob.damageSources().mobAttack(wolf), 1.0F);
				})
				.thenIdle(2)
				.thenExecute(() -> {
					helper.assertFalse(heron.mob.isNoGravity(), "floats: " + heron.trace);
					helper.assertFalse(heron.acts("take_off") || heron.acts("land"), "still in its flight: " + heron.trace);
					helper.assertFalse(heron.routine.behaviour().equals("fly_to_water"), "flies on: " + heron.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(heron.acts("strike"), "does not try again: " + heron.trace))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32, skyAccess = true)
	public void stoppingItsRoutineInTheAirLeavesNothingBehind(GameTestHelper helper) {
		pool(helper);
		Heron heron = new Heron(helper, ON_LAND, 0.9, 0);
		double ground = heron.mob.getY();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(heron.mob.isNoGravity() && heron.mob.getY() > ground + 0.5,
						"does not fly: " + heron.trace))
				.thenExecute(() -> {
					heron.stopped = true;
					heron.routine.stop();
				})
				.thenWaitUntil(() -> helper.assertTrue(heron.mob.onGround() || heron.mob.isInWater(), "never came down"))
				.thenExecute(() -> {
					helper.assertFalse(heron.mob.isNoGravity(), "floats");
					helper.assertTrue(heron.mob.action() == null, "still acting: " + heron.mob.action());
				})
				.thenSucceed();
	}

	/** A lid just over the water leaves no room to land: it stays on the ground and goes on with its life. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32, skyAccess = true)
	public void itDoesNotTakeOffWithoutRoomToLand(GameTestHelper helper) {
		pool(helper);
		for (int x = POOL_X; x < POOL_X + POOL_SIZE; x++) {
			for (int z = POOL_Z; z < POOL_Z + POOL_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y + 1, z, Blocks.STONE);
			}
		}
		Heron heron = new Heron(helper, ON_LAND, 0.9, 0);
		helper.onEachTick(() -> helper.assertFalse(heron.mob.isNoGravity(), "took off: " + heron.trace));
		helper.startSequence()
				.thenIdle(15 * SECOND)
				.thenExecute(() -> helper.assertTrue(heron.trace.stream().anyMatch(t -> t.contains("wandering")),
						"stands still: " + heron.trace))
				.thenSucceed();
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_X && x < POOL_X + POOL_SIZE && z >= POOL_Z && z < POOL_Z + POOL_SIZE;
				helper.setBlock(x, FLOOR_Y - 1, z, pool ? Blocks.WOOL.lightBlue() : Blocks.DIRT);
				helper.setBlock(x, FLOOR_Y, z, pool ? Blocks.WATER : Blocks.GRASS_BLOCK);
			}
		}
	}

	/** The lab's generated heron, its routine ticked here by day. */
	private static final class Heron {
		final Grazer mob;
		final GroundRoutine routine;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();
		boolean stopped;

		Heron(GameTestHelper helper, Vec3 at, double hunger, double tired) {
			mob = helper.spawnWithNoFreeWill(Species.HERON, at);
			mob.manual();
			routine = new GroundRoutine(HeronPlan.PLAN, mob, Marks.SITE, 1);
			routine.drives(hunger, tired, false);
			helper.onEachTick(() -> {
				if (stopped) {
					return;
				}
				routine.tick(DAY);
				String now = routine.behaviour() + ": " + routine.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean acts(String clip) {
			return mob.action() != null && mob.action().name().equals(clip);
		}
	}
}
