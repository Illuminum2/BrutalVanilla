package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Only an animal that stands off the grass, such as a bird on its roost, walks to grass one block lower (#385); on grass
 * it keeps its height, or every slope would lead it down. {@link FoodAndPlaceGameTest} has the way down from a roost.
 * Where the site lets strolls climb, as a mod's may, they lead up and down a hillside of any ground it calls walkable.
 */
public final class WanderGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;

	/** On a 5 by 5 grass plateau one block above more grass, cattle walk about for a minute and never step off. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void cattleStayOnTheirPlateau(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				if (Math.abs(x - 12) <= 2 && Math.abs(z - 12) <= 2) {
					helper.setBlock(x, FLOOR_Y + 1, z, Blocks.GRASS_BLOCK);
				}
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(12.5, 3.0, 12.5));
		cow.automatic("morning");
		double top = cow.getY();
		boolean[] walked = {false};
		helper.onEachTick(() -> {
			walked[0] |= cow.behaviour().equals("wander");
			helper.assertTrue(cow.getY() > top - 0.5, "stepped off after " + cow.tickCount + " ticks: " + cow.reason());
		});
		helper.runAfterDelay(1200, () -> {
			helper.assertTrue(walked[0], "never walked: " + cow.reason());
			helper.succeed();
		});
	}

	/** In a pen three blocks wide a hen shuffles from block to block; in the open its walks lead further. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void aHenShufflesAboutInASmallPen(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, FLOOR_Y, 0, PAD_SIZE - 1, FLOOR_Y, PAD_SIZE - 1)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK);
			if (Math.max(Math.abs(pos.getX() - 6), Math.abs(pos.getZ() - 6)) == 2) {
				helper.setBlock(pos.above(), Blocks.OAK_FENCE);
			}
		}
		Grazer penned = helper.spawnWithNoFreeWill(Species.CHICKEN, new Vec3(6.5, 2.0, 6.5));
		Grazer free = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(16.5, 2.0, 16.5));
		penned.automatic("morning");
		free.automatic("morning");
		Set<BlockPos> stood = new HashSet<>();
		boolean[] walked = {false};
		helper.onEachTick(() -> {
			stood.add(penned.blockPosition());
			walked[0] |= free.reason().startsWith("wandering");
			helper.assertFalse(free.reason().startsWith("shuffling"), "tiny steps in the open");
		});
		helper.runAfterDelay(1200, () -> {
			helper.assertTrue(stood.size() >= 4, "stood on " + stood.size() + " blocks: " + penned.reason());
			helper.assertTrue(walked[0], "the cow never walked");
			helper.succeed();
		});
	}

	/** Sand to stroll on, up to three blocks up or down, and no food anywhere; it counts what is asked of it. */
	private static final class Dunes implements GroundSite {
		private int asked;

		@Override
		public boolean walkable(Level level, BlockPos feet) {
			return level.getBlockState(feet.below()).is(Blocks.SAND);
		}

		@Override
		public int strollHeight() {
			return 3;
		}

		@Override
		public int searchPause() {
			return 1000;
		}

		@Override
		public Set<String> food(Level level, BlockPos feet) {
			asked++;
			return Set.of();
		}
	}

	/** A cow run by its plan in this site, by day. */
	private static Grazer cow(GameTestHelper helper, GroundSite site, Vec3 at, long seed, double hunger) {
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, at);
		cow.manual();
		GroundRoutine routine = new GroundRoutine(CattlePlan.PLAN, cow, site, seed);
		routine.drives(hunger, 0, false);
		helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		return cow;
	}

	/** Sand where there is any, else sandstone too. */
	private static final class SandFirst implements GroundSite {
		@Override
		public boolean walkable(Level level, BlockPos feet) {
			return level.getBlockState(feet.below()).is(Blocks.SAND);
		}

		@Override
		public boolean carries(Level level, BlockPos from, BlockPos feet) {
			return walkable(level, feet) || level.getBlockState(feet.below()).is(Blocks.SANDSTONE);
		}
	}

	/** On a wide floor of what only carries them, three cows stroll all the same. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void cattleStrollWhereNoNaturalGroundIsNear(GameTestHelper helper) {
		floor(helper, x -> Blocks.SANDSTONE);
		List<Vec3> starts = Stream.of(6.5, 12.5, 18.5).map(z -> new Vec3(12.5, FLOOR_Y + 1, z)).toList();
		List<Grazer> cows = starts.stream().map(at -> cow(helper, new SandFirst(), at, (long) at.z, 0)).toList();
		var went = new HashSet<Grazer>();
		helper.succeedWhen(() -> {
			for (int i = 0; i < cows.size(); i++) {
				if (cows.get(i).position().distanceTo(helper.absoluteVec(starts.get(i))) > 3) {
					went.add(cows.get(i));
				}
			}
			helper.assertTrue(went.size() == cows.size(), went.size() + " of " + cows.size() + " strolled");
		});
	}

	/** Half sand and half sandstone: three cows on the sand keep to it. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void cattleKeepToNaturalGround(GameTestHelper helper) {
		floor(helper, x -> x < 14 ? Blocks.SAND : Blocks.SANDSTONE);
		List<Grazer> cows = Stream.of(6.5, 12.5, 18.5)
				.map(z -> cow(helper, new SandFirst(), new Vec3(8.5, FLOOR_Y + 1, z), z.longValue(), 0)).toList();
		int[] off = {0};
		helper.onEachTick(() -> off[0] += (int) cows.stream()
				.filter(cow -> helper.getLevel().getBlockState(cow.blockPosition().below()).is(Blocks.SANDSTONE)).count());
		helper.runAfterDelay(2300, () -> {
			helper.assertTrue(off[0] < 2300 * cows.size() / 10, off[0] + " ticks off the sand");
			helper.succeed();
		});
	}

	private static void floor(GameTestHelper helper, IntFunction<Block> ground) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, ground.apply(x));
			}
		}
	}

	/** On a hillside of sand, a block up every three, three cows get both above and below where they started. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void cattleWalkUpAndDownAHillside(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				for (int y = 0; y <= x / 3; y++) {
					helper.setBlock(x, FLOOR_Y + y, z, y < x / 3 ? Blocks.SANDSTONE : Blocks.SAND);
				}
			}
		}
		double start = FLOOR_Y + 5;
		List<Grazer> cows = Stream.of(6.5, 12.5, 18.5)
				.map(z -> cow(helper, new Dunes(), new Vec3(13.5, start, z), z.longValue(), 0)).toList();
		double from = helper.absoluteVec(new Vec3(0, start, 0)).y;
		boolean[] went = {false, false};
		helper.onEachTick(() -> {
			for (Grazer cow : cows) {
				went[0] |= cow.onGround() && cow.getY() > from + 0.9;
				went[1] |= cow.onGround() && cow.getY() < from - 0.9;
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(went[0] && went[1], "went up: " + went[0] + ", down: " + went[1]));
	}

	/** On a block two above the sand, a cow stays for its first strolls, as it could not come back, and leaves at last. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void aCowLeavesALedgeOnlyWhenNothingElseIsLeft(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean ledge = Math.abs(x - 12) <= 1 && Math.abs(z - 12) <= 1;
				helper.setBlock(x, FLOOR_Y, z, Blocks.SAND);
				if (ledge) {
					helper.setBlock(x, FLOOR_Y + 1, z, Blocks.SANDSTONE);
					helper.setBlock(x, FLOOR_Y + 2, z, Blocks.SAND);
				}
			}
		}
		Grazer cow = cow(helper, new Dunes(), new Vec3(12.5, FLOOR_Y + 3, 12.5), 1, 0);
		double top = helper.absoluteVec(new Vec3(0, FLOOR_Y + 3, 0)).y;
		int[] left = {0};
		helper.onEachTick(() -> {
			if (left[0] == 0 && cow.getY() < top - 1.5) {
				left[0] = cow.tickCount;
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(left[0] > 0, "still on its ledge");
			helper.assertTrue(left[0] > 400, "left its ledge after " + left[0] + " ticks");
		});
	}

	/** A hungry cow with no food in reach looks once at all the ground in reach, then not again while the site has it wait. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 32)
	public void aSearchThatFoundNothingWaits(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.SAND);
			}
		}
		Dunes site = new Dunes();
		cow(helper, site, new Vec3(12.5, FLOOR_Y + 1, 12.5), 1, 0.8);
		int ground = PAD_SIZE * PAD_SIZE;
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(site.asked >= ground && site.asked < 2 * ground, "asked " + site.asked + " blocks for food");
			helper.succeed();
		});
	}
}
