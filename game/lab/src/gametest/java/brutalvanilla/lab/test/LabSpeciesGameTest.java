package brutalvanilla.lab.test;

import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The registered swimmers, soaring birds and bat (#448, #449, #385), each the real species with its compiled plan, run
 * by its own tick on the lab's settings.
 */
public final class LabSpeciesGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	/** The pool: 11 by 11 blocks in the middle of the pad, 3 deep, with grass round it. */
	private static final int POOL_FROM = 7, POOL_TO = 17, POOL_DEPTH = 3;
	private static final Vec3 IN_POOL = new Vec3(12.5, FLOOR_Y, 12.5);
	private static final Vec3 ON_GROUND = new Vec3(6.5, FLOOR_Y + 1.0, 12.5);
	/** The ledge: a gray mark on a stone pillar; the roost: a purple mark on a log. */
	private static final BlockPos LEDGE = new BlockPos(18, FLOOR_Y + 4, 12);
	private static final BlockPos ROOST = new BlockPos(12, FLOOR_Y + 4, 12);
	/** Blocks round the pad kept loaded: more than a circle or a flit reaches past it. */
	private static final int AROUND = 40;

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreenSeaTurtleSwimsAndRests(GameTestHelper helper) {
		pool(helper);
		Grazer turtle = helper.spawnWithNoFreeWill(Species.GREEN_SEA_TURTLE, IN_POOL);
		turtle.automatic("idle");
		Vec3 start = turtle.position();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turtle.behaviour().equals("wander") && turtle.isInWater()
						&& turtle.position().distanceTo(start) > 2, "does not swim: " + state(turtle)))
				.thenExecute(() -> turtle.automatic("night"))
				.thenWaitUntil(() -> helper.assertTrue(turtle.behaviour().equals("sleep") && turtle.action() != null,
						"does not rest: " + state(turtle)))
				.thenExecute(() -> helper.assertTrue(turtle.isInWater(), "rests out of the water: " + state(turtle)))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreenSeaTurtleReturnsToTheWater(GameTestHelper helper) {
		pool(helper);
		Grazer turtle = helper.spawnWithNoFreeWill(Species.GREEN_SEA_TURTLE,
				new Vec3(POOL_FROM - 1.5, FLOOR_Y + 1.0, 12.5));
		turtle.automatic("idle");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turtle.behaviour().equals("back to the water"),
						"does not head back: " + state(turtle)))
				.thenWaitUntil(() -> helper.assertTrue(turtle.isInWater(), "not in the water: " + state(turtle)))
				.thenSucceed();
	}

	/** The lab's bank mark is its place on land. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreySealSleepsOnTheBankMark(GameTestHelper helper) {
		pool(helper);
		for (int x = 3; x < POOL_FROM; x++) {
			for (int z = 10; z <= 14; z++) {
				helper.setBlock(x, FLOOR_Y + 1, z, Blocks.CARPET.cyan());
			}
		}
		Grazer seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, IN_POOL);
		seal.automatic("tired");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(seal.behaviour().equals("sleep") && seal.action() != null,
						"does not sleep: " + state(seal)))
				.thenExecute(() -> helper.assertTrue(!seal.isInWater()
						&& helper.getLevel().getBlockState(seal.blockPosition()).is(Blocks.CARPET.cyan()),
						"not on the bank: " + state(seal)))
				.thenSucceed();
	}

	/** It soars by day, then flies to the ledge mark and rests there. A reload aloft does not drop it. */
	// It may start with a watch from a perch, which takes up to 6000 ticks.
	@GameTest(structure = PAD, maxTicks = 8500, padding = 48, skyAccess = true)
	public void theGoldenEagleSoarsAndRestsAtItsLedge(GameTestHelper helper) {
		ground(helper);
		for (int y = FLOOR_Y + 1; y < LEDGE.getY(); y++) {
			helper.setBlock(LEDGE.getX(), y, LEDGE.getZ(), Blocks.STONE);
		}
		helper.setBlock(LEDGE, Blocks.CARPET.gray());
		Walls.open(helper);
		Grazer eagle = helper.spawnWithNoFreeWill(Species.GOLDEN_EAGLE, ON_GROUND);
		eagle.automatic("day");
		// Hungry enough to soar, and not to hunt what lives in the rooms next to this one.
		eagle.drives(0.4, 0, false);
		double soaring = helper.absoluteVec(ON_GROUND).y + 20;
		Vec3 ledge = Vec3.atBottomCenterOf(helper.absolutePos(LEDGE));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(eagle.behaviour().equals("soar") && eagle.getY() > soaring,
						"does not soar: " + state(eagle)))
				.thenExecute(() -> {
					Grazer copy = (Grazer) Species.GOLDEN_EAGLE.create(helper.getLevel(),
							EntitySpawnReason.LOAD);
					copy.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
							save(helper, eagle).buildResult()));
					copy.automatic("idle");
					// What it does next is ReloadAloftGameTest's.
					helper.assertTrue(copy.isNoGravity(), "a reloaded eagle falls");
					eagle.automatic("tired");
				})
				.thenWaitUntil(() -> helper.assertTrue(eagle.behaviour().equals("sleep") && eagle.action() != null,
						"does not rest: " + state(eagle)))
				.thenExecute(() -> helper.assertTrue(eagle.position().distanceTo(ledge) < 1.5,
						"not at its ledge: " + state(eagle)))
				.thenSucceed();
	}

	/** A carrion mark is its carcass, seen from the air. */
	@GameTest(structure = PAD, maxTicks = 5000, padding = 48, skyAccess = true)
	public void theGriffonVultureComesDownToACarrionMark(GameTestHelper helper) {
		ground(helper);
		// It soars so high over whatever stands round it, and from over the walls it would not see the ground.
		Walls.open(helper);
		Grazer vulture = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, ON_GROUND);
		vulture.automatic("day");
		double soaring = helper.absoluteVec(ON_GROUND).y + 20;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(vulture.behaviour().equals("soar") && vulture.getY() > soaring,
						"does not soar: " + state(vulture)))
				.thenExecute(() -> helper.setBlock(6, FLOOR_Y + 1, 16, Blocks.CARPET.pink()))
				.thenWaitUntil(() -> helper.assertTrue(vulture.action() != null
						&& vulture.action().name().equals("eat_ground"), "does not eat: " + state(vulture)))
				.thenSucceed();
	}

	/** Its points lie over the low ground behind a dam, so the straight way there leads through the water. */
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 2100, padding = 48, skyAccess = true)
	public void aBatRisesOutOfWaterInsteadOfDrowning(GameTestHelper helper) {
		for (int x = 11; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean dam = x == 11 || x == 24 || z == 0 || z == 24;
				for (int y = 1; y < 9; y++) {
					helper.setBlock(x, y, z, dam ? Blocks.STONE : Blocks.WATER);
				}
			}
		}
		Grazer bat = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, new Vec3(13.5, 4, 12.5));
		bat.setNoGravity(true);
		bat.automatic("dusk");
		helper.onEachTick(() -> helper.assertTrue(bat.getAirSupply() > 0, "drowns: " + bat.reason()));
		helper.runAtTickTime(2000, helper::succeed);
	}

	/**
	 * Tired at night it hangs at the roost mark; rested drives, loaded as from a save, send it flitting; tired again, it
	 * flies back and hangs.
	 */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 48, skyAccess = true)
	public void thePipistrelleHangsAtItsRoostAndFlits(GameTestHelper helper) {
		ground(helper);
		helper.setBlock(ROOST.below(), Blocks.OAK_LOG);
		helper.setBlock(ROOST, Blocks.CARPET.purple());
		Grazer bat = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, Vec3.atBottomCenterOf(ROOST).add(0, 0.1, 0));
		bat.automatic("night");
		BlockPos roost = helper.absolutePos(ROOST);
		Vec3 hung = Vec3.atBottomCenterOf(roost);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.behaviour().equals("sleep") && bat.action() != null,
						"does not hang: " + state(bat)))
				.thenExecute(() -> drives(helper, bat, new Needs(0, 0)))
				.thenWaitUntil(() -> helper.assertTrue(bat.behaviour().equals("wander") && !bat.onGround()
						&& bat.position().distanceTo(hung) > 4, "does not flit: " + state(bat)))
				.thenExecute(() -> drives(helper, bat, new Needs(0, 0.9)))
				.thenWaitUntil(() -> helper.assertTrue(bat.behaviour().equals("sleep") && bat.action() != null
						&& bat.blockPosition().equals(roost), "does not come back: " + state(bat)))
				.thenSucceed();
	}

	/** A ground plan still runs the ground routine. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theDonkeyStillGrazes(GameTestHelper helper) {
		ground(helper);
		Grazer donkey = helper.spawnWithNoFreeWill(Species.DONKEY, ON_GROUND);
		donkey.automatic("day");
		helper.succeedWhen(() -> helper.assertTrue(donkey.action() != null && donkey.action().name().equals("graze"),
				"does not graze: " + state(donkey)));
	}

	/** Gives a running animal other drives, as loading a save does; no lab setting has a rested night. */
	private static void drives(GameTestHelper helper, Grazer animal, Needs needs) {
		TagValueOutput output = save(helper, animal);
		needs.save(output);
		animal.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
				output.buildResult()));
	}

	private static TagValueOutput save(GameTestHelper helper, Grazer animal) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
				helper.getLevel().registryAccess());
		animal.saveWithoutId(output);
		return output;
	}

	private static String state(Grazer animal) {
		return animal.behaviour() + ", " + animal.reason() + " at " + animal.position();
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		BlockPos low = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
		BlockPos high = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
		int lowX = Math.min(low.getX(), high.getX()) >> 4, highX = Math.max(low.getX(), high.getX()) >> 4;
		int lowZ = Math.min(low.getZ(), high.getZ()) >> 4, highZ = Math.max(low.getZ(), high.getZ()) >> 4;
		for (int cx = lowX; cx <= highX; cx++) {
			for (int cz = lowZ; cz <= highZ; cz++) {
				helper.getLevel().setChunkForced(cx, cz, true);
			}
		}
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				for (int y = FLOOR_Y; y > FLOOR_Y - POOL_DEPTH; y--) {
					helper.setBlock(x, y, z, pool ? Blocks.WATER : y == FLOOR_Y ? Blocks.GRASS_BLOCK : Blocks.DIRT);
				}
				helper.setBlock(x, FLOOR_Y - POOL_DEPTH, z, Blocks.DIRT);
			}
		}
	}
}
