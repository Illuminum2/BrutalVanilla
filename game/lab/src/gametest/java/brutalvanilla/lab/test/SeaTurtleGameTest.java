package brutalvanilla.lab.test;

import brutalvanilla.kit.SwimDriver;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The green sea turtle, the first swimmer the lab runs from its own compiled plan (#448): it swims in its water at its
 * {@code swim} gait, sleeps there at night and heads back to it from land. Its seagrass has no stand-in in the lab yet,
 * so it never feeds here.
 */
public final class SeaTurtleGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	/** The pool: 13 by 13 blocks in the middle of the pad, 3 deep, with grass round it. */
	private static final int POOL_FROM = 6, POOL_TO = 18, POOL_DEPTH = 3;
	private static final Vec3 IN_POOL = new Vec3(12.5, FLOOR_Y, 12.5);
	private static final Vec3 ON_LAND = new Vec3(POOL_FROM - 3.5, FLOOR_Y + 1.0, 12.5);

	/** Fed and rested, by day: it swims about, stays in its water and keeps its breath. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void swimsInItsWater(GameTestHelper helper) {
		var turtle = new Turtle(helper, IN_POOL, "morning");
		Vec3 start = turtle.mob.position();
		boolean[] swam = {false};
		helper.onEachTick(() -> {
			if (turtle.mob.tickCount > SECOND) {
				helper.assertTrue(turtle.zone().equals("water"), "left the water: " + turtle.trace);
			}
			swam[0] |= turtle.mob.behaviour().equals("wander") && turtle.mob.gait().equals("swim");
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swam[0] && turtle.mob.position().distanceTo(start) > 3,
						"did not swim off: " + turtle.trace))
				.thenIdle(20 * SECOND)
				.thenExecute(() -> helper.assertTrue(turtle.mob.getAirSupply() == turtle.mob.getMaxAirSupply()
						&& turtle.mob.getHealth() == turtle.mob.getMaxHealth(), "out of breath: "
						+ turtle.mob.getAirSupply() + ", health " + turtle.mob.getHealth()))
				.thenSucceed();
	}

	/** Tired at night it sleeps in the water; by day, rested, it wakes and swims on. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void sleepsInTheWaterAndWakes(GameTestHelper helper) {
		var turtle = new Turtle(helper, IN_POOL, "night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turtle.mob.behaviour().equals("sleep") && turtle.mob.isHeld(),
						"not asleep: " + turtle.trace))
				.thenExecute(() -> helper.assertTrue(turtle.zone().equals("water"), "sleeps out of the water"))
				.thenIdle(2 * SECOND)
				.thenExecute(() -> turtle.mob.automatic("morning"))
				.thenWaitUntil(() -> helper.assertTrue(turtle.mob.behaviour().equals("wander"),
						"did not wake and swim: " + turtle.trace))
				.thenSucceed();
	}

	/** On land, three blocks from its water: it goes back in and swims. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void goesBackToItsWaterFromLand(GameTestHelper helper) {
		var turtle = new Turtle(helper, ON_LAND, "morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turtle.mob.behaviour().equals("back to the water"),
						"did not head back: " + turtle.trace))
				.thenWaitUntil(() -> helper.assertTrue(turtle.zone().equals("water")
						&& turtle.mob.behaviour().equals("wander"), "not swimming: " + turtle.trace))
				.thenSucceed();
	}

	/** Hungry with no seagrass in sight: it does not feed on anything else, and swims on. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void doesNotFeedWithoutSeagrass(GameTestHelper helper) {
		var turtle = new Turtle(helper, IN_POOL, "day");
		helper.onEachTick(() -> helper.assertTrue(!turtle.mob.behaviour().equals("feed"), "fed: " + turtle.trace));
		helper.startSequence()
				.thenIdle(10 * SECOND)
				.thenExecute(() -> helper.assertTrue(turtle.mob.behaviour().equals("wander")
						|| turtle.trace.stream().anyMatch(t -> t.contains(" wander")), "did not swim on: " + turtle.trace))
				.thenSucceed();
	}

	/** A turtle in or beside the pool, running its own routine on a scene's setting. */
	private static final class Turtle {
		final Grazer mob;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();

		Turtle(GameTestHelper helper, Vec3 at, String setting) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
					for (int y = FLOOR_Y; y > FLOOR_Y - POOL_DEPTH; y--) {
						helper.setBlock(x, y, z, pool ? Blocks.WATER : y == FLOOR_Y ? Blocks.GRASS_BLOCK : Blocks.DIRT);
					}
					helper.setBlock(x, FLOOR_Y - POOL_DEPTH, z, Blocks.DIRT);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.GREEN_SEA_TURTLE, at);
			mob.automatic(setting);
			helper.onEachTick(() -> {
				String now = mob.behaviour() + " " + mob.gait() + ": " + mob.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		String zone() {
			return SwimDriver.zoneAt(mob.level(), mob.position(), mob.getBbHeight(), brutalvanilla.kit.GroundSite.GRASS);
		}
	}
}
