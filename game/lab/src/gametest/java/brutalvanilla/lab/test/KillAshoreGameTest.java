package brutalvanilla.lab.test;

import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Measuring only. */
public final class KillAshoreGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int GRASS_Y = 6;

	private static void run(GameTestHelper helper, String name, EntityType<Grazer> type, Block between, int end) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				boolean strip = x >= 11 && x <= 12 && z < end;
				boolean pool = x >= 20;
				for (int y = 0; y <= GRASS_Y + 4; y++) {
					helper.setBlock(x, y, z, edge ? Blocks.BARRIER : strip && between == Blocks.STONE && y > GRASS_Y && y <= GRASS_Y + 2 ? Blocks.STONE : y > GRASS_Y ? Blocks.AIR
							: strip && between != Blocks.STONE && y > 0 && (between == Blocks.AIR || y == GRASS_Y) ? between
							: pool && y > 2 ? Blocks.WATER : y == GRASS_Y ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer animal = helper.spawn(type, new Vec3(15.5, GRASS_Y + 1, 11.5));
		Vec3 kill = helper.absoluteVec(new Vec3(8.5, GRASS_Y + 1, 11.5));
		var access = helper.getLevel().registryAccess();
		var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
		animal.saveWithoutId(out);
		new Needs(0.9, 0, 0, new Needs.Kill(kill.x, kill.y, kill.z, "ground", 0, true)).save(out);
		animal.load(TagValueInput.create(ProblemReporter.DISCARDING, access, out.buildResult()));
		animal.automatic("day");
		StringBuilder log = new StringBuilder();
		String[] last = {""};
		helper.onEachTick(() -> {
			Vec3 at = helper.relativeVec(animal.position());
			String now = animal.behaviour() + ", " + animal.reason() + (animal.isInLava() ? " LAVA" : "")
					+ (at.y < GRASS_Y && at.x < 14 ? " TRENCH" : "") + (animal.isAlive() ? "" : " DEAD");
			if (!now.equals(last[0])) {
				last[0] = now;
				log.append(String.format(java.util.Locale.ROOT, " | %d %s at %.1f %.1f %.1f", animal.tickCount, now, at.x, at.y, at.z));
			}
		});
		helper.runAfterDelay(1000, () -> {
			System.out.println("KILLASHORE " + name + " hunger " + (animal.needs() == null ? "-" : animal.needs().hunger()) + log);
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void crocodileLavaRound(GameTestHelper helper) {
		run(helper, "crocodileLavaRound", Species.CROCODILE, Blocks.LAVA, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void crocodileLavaNone(GameTestHelper helper) {
		run(helper, "crocodileLavaNone", Species.CROCODILE, Blocks.LAVA, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void crocodileTrenchRound(GameTestHelper helper) {
		run(helper, "crocodileTrenchRound", Species.CROCODILE, Blocks.AIR, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void crocodileTrenchNone(GameTestHelper helper) {
		run(helper, "crocodileTrenchNone", Species.CROCODILE, Blocks.AIR, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void crocodileFlatRound(GameTestHelper helper) {
		run(helper, "crocodileFlatRound", Species.CROCODILE, Blocks.GRASS_BLOCK, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void crocodileWallRound(GameTestHelper helper) {
		run(helper, "crocodileWallRound", Species.CROCODILE, Blocks.STONE, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void crocodileWallNone(GameTestHelper helper) {
		run(helper, "crocodileWallNone", Species.CROCODILE, Blocks.STONE, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void eurasianotterLavaRound(GameTestHelper helper) {
		run(helper, "eurasianotterLavaRound", Species.EURASIAN_OTTER, Blocks.LAVA, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void eurasianotterLavaNone(GameTestHelper helper) {
		run(helper, "eurasianotterLavaNone", Species.EURASIAN_OTTER, Blocks.LAVA, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void eurasianotterTrenchRound(GameTestHelper helper) {
		run(helper, "eurasianotterTrenchRound", Species.EURASIAN_OTTER, Blocks.AIR, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void eurasianotterTrenchNone(GameTestHelper helper) {
		run(helper, "eurasianotterTrenchNone", Species.EURASIAN_OTTER, Blocks.AIR, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void eurasianotterFlatRound(GameTestHelper helper) {
		run(helper, "eurasianotterFlatRound", Species.EURASIAN_OTTER, Blocks.GRASS_BLOCK, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void eurasianotterWallRound(GameTestHelper helper) {
		run(helper, "eurasianotterWallRound", Species.EURASIAN_OTTER, Blocks.STONE, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void eurasianotterWallNone(GameTestHelper helper) {
		run(helper, "eurasianotterWallNone", Species.EURASIAN_OTTER, Blocks.STONE, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void greysealLavaRound(GameTestHelper helper) {
		run(helper, "greysealLavaRound", Species.GREY_SEAL, Blocks.LAVA, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void greysealLavaNone(GameTestHelper helper) {
		run(helper, "greysealLavaNone", Species.GREY_SEAL, Blocks.LAVA, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void greysealTrenchRound(GameTestHelper helper) {
		run(helper, "greysealTrenchRound", Species.GREY_SEAL, Blocks.AIR, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void greysealTrenchNone(GameTestHelper helper) {
		run(helper, "greysealTrenchNone", Species.GREY_SEAL, Blocks.AIR, 24);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void greysealFlatRound(GameTestHelper helper) {
		run(helper, "greysealFlatRound", Species.GREY_SEAL, Blocks.GRASS_BLOCK, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void greysealWallRound(GameTestHelper helper) {
		run(helper, "greysealWallRound", Species.GREY_SEAL, Blocks.STONE, 15);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void greysealWallNone(GameTestHelper helper) {
		run(helper, "greysealWallNone", Species.GREY_SEAL, Blocks.STONE, 24);
	}
}
