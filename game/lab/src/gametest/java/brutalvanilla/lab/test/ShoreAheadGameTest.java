package brutalvanilla.lab.test;

import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** A swimmer ashore, with lava or a trench before its pool or its kill, goes round that or not at all (#385, #448). */
public final class ShoreAheadGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int GRASS_Y = 6;
	private static final int WAY_ROUND = 15;

	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void aSealGoesRoundLavaToItsPool(GameTestHelper helper) {
		reachesItsPool(helper, spawn(helper, Species.GREY_SEAL, Blocks.LAVA, WAY_ROUND));
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void anOtterGoesRoundATrenchToItsPool(GameTestHelper helper) {
		reachesItsPool(helper, spawn(helper, Species.EURASIAN_OTTER, Blocks.AIR, WAY_ROUND));
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void anOtterFleesRoundLavaToItsPool(GameTestHelper helper) {
		Grazer otter = spawn(helper, Species.EURASIAN_OTTER, Blocks.LAVA, WAY_ROUND);
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(3.5, GRASS_Y + 1, 11.5));
		wolf.setPermanentlyInvulnerable(true);
		reachesItsPool(helper, otter);
	}

	/** With no way round it stays ashore. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void aWalrusStaysOnItsSideOfLava(GameTestHelper helper) {
		Grazer walrus = spawn(helper, Species.WALRUS, Blocks.LAVA, PAD_SIZE - 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(walrus.behaviour().equals("back to the water"), state(helper, walrus)))
				.thenIdle(300)
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void aCrocodileGoesRoundLavaToItsKill(GameTestHelper helper) {
		eatsItsKill(helper, withKill(helper, Species.CROCODILE, Blocks.LAVA, WAY_ROUND));
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 32)
	public void anOtterGoesRoundATrenchToItsKill(GameTestHelper helper) {
		eatsItsKill(helper, withKill(helper, Species.EURASIAN_OTTER, Blocks.AIR, WAY_ROUND));
	}

	/** With no way round it leaves its kill. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void aSealLeavesItsKillBeyondLava(GameTestHelper helper) {
		Grazer seal = withKill(helper, Species.GREY_SEAL, Blocks.LAVA, PAD_SIZE - 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(seal.needs().kill() == null, state(helper, seal)))
				.thenIdle(300)
				.thenSucceed();
	}

	private static void eatsItsKill(GameTestHelper helper, Grazer animal) {
		helper.succeedWhen(() -> helper.assertTrue(animal.reason().equals("eating"), "not at its kill: " + state(helper, animal)));
	}

	/** As below, loaded with a kill that lies ashore beyond the strip. */
	private static Grazer withKill(GameTestHelper helper, EntityType<Grazer> type, Block between, int end) {
		Grazer animal = spawn(helper, type, between, end);
		Vec3 kill = helper.absoluteVec(new Vec3(14.5, GRASS_Y + 1, 11.5));
		var access = helper.getLevel().registryAccess();
		var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
		animal.saveWithoutId(saved);
		new Needs(0.9, 0, 0, new Needs.Kill(kill.x, kill.y, kill.z, "ground", 0, true)).save(saved);
		animal.load(TagValueInput.create(ProblemReporter.DISCARDING, access, saved.buildResult()));
		return animal;
	}

	private static void reachesItsPool(GameTestHelper helper, Grazer animal) {
		helper.succeedWhen(() -> helper.assertTrue(animal.isInWater(), "not in its pool: " + state(helper, animal)));
	}

	/** An animal 7 blocks from its pool, with a strip of this between as far as {@code end}. */
	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Block between, int end) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				boolean strip = x >= 11 && x <= 12 && z < end;
				boolean pool = x >= 16;
				for (int y = 0; y <= GRASS_Y + 4; y++) {
					helper.setBlock(x, y, z, edge ? Blocks.BARRIER : y > GRASS_Y ? Blocks.AIR
							: strip && y > 0 && (between == Blocks.AIR || y == GRASS_Y) ? between
							: pool && y > 2 ? Blocks.WATER : y == GRASS_Y ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer animal = helper.spawn(type, new Vec3(7.5, GRASS_Y + 1, 11.5));
		animal.automatic("day");
		helper.onEachTick(() -> {
			Vec3 at = helper.relativeVec(animal.position());
			helper.assertTrue(!animal.isInLava() && (at.x > 14 || at.y > GRASS_Y), "off its ground: " + state(helper, animal));
		});
		return animal;
	}

	private static String state(GameTestHelper helper, Grazer animal) {
		return animal.behaviour() + ", " + animal.reason() + " at " + helper.relativeVec(animal.position());
	}
}
